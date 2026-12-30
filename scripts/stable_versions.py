#!/usr/bin/env python3
"""列出候选库的全部稳定版本，用于挑选不踩 alpha 的版本。"""
import re
import urllib.request

TARGETS = [
    ("google", "androidx.compose.material3:material3"),
    ("google", "androidx.graphics:graphics-shapes"),
    ("google", "androidx.dynamicanimation:dynamicanimation-ktx"),
    ("central", "io.coil-kt.coil3:coil-compose"),
]
BASES = {
    "google": "https://maven.google.com",
    "central": "https://repo.maven.apache.org/maven2",
}


def versions(repo, coord):
    g, a = coord.split(":")
    url = f"{BASES[repo]}/{g.replace('.', '/')}/{a}/maven-metadata.xml"
    try:
        with urllib.request.urlopen(url, timeout=20) as r:
            xml = r.read().decode("utf-8", "ignore")
    except Exception as e:
        return [f"ERR {e}"]
    vs = re.findall(r"<version>([^<]+)</version>", xml)
    # 只要稳定版：不含 alpha/beta/rc/dev/M
    stable = [v for v in vs if not re.search(r"alpha|beta|rc|dev|-M|SNAPSHOT", v, re.I)]
    return stable[-6:]


for repo, coord in TARGETS:
    print(f"--- {coord} ---")
    for v in versions(repo, coord):
        print("   ", v)
