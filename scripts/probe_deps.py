#!/usr/bin/env python3
"""探测候选依赖在 maven 仓库的可获取性与最新版本。"""
import urllib.request

TARGETS = [
    "io.coil-kt.coil3:coil-compose",
    "io.coil-kt.coil3:coil-network-okhttp",
    "androidx.compose.material3:material3",
    "androidx.compose.material:material-icons-extended",
    "androidx.palette:palette-ktx",
    "androidx.dynamicanimation:dynamicanimation-ktx",
    "androidx.graphics:graphics-shapes",
    "androidx.compose.animation:animation",
    "androidx.constraintlayout:constraintlayout-compose",
]

REPOS = [
    ("google", "https://maven.google.com"),
    ("central", "https://repo.maven.apache.org/maven2"),
    ("jitpack", "https://jitpack.io"),
]


def probe(group, artifact):
    for name, base in REPOS:
        path = f"{base}/{group.replace('.', '/')}/{artifact}/maven-metadata.xml"
        try:
            with urllib.request.urlopen(path, timeout=15) as r:
                xml = r.read().decode("utf-8", "ignore")
            latest = ""
            for tag in ("<latest>", "<release>"):
                i = xml.find(tag)
                if i >= 0:
                    latest = xml[i + len(tag): xml.find("<", i)]
                    break
            if not latest:
                vs = xml.split("<version>")
                if len(vs) > 1:
                    latest = vs[-1].split("</version>")[0]
            return name, latest
        except Exception:
            continue
    return None, ""


for t in TARGETS:
    g, a = t.split(":")
    repo, ver = probe(g, a)
    flag = "OK " if repo else "MISS"
    print(f"{flag} {t:55s} {ver:20s} [{repo or '-'}]")
