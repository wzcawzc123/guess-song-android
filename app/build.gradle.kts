import java.io.StringReader
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

val localProperties = Properties().apply {
    providers.fileContents(rootProject.layout.projectDirectory.file("local.properties"))
        .asText
        .orNull
        ?.let { load(StringReader(it)) }
}

// 版本号单一源头：根目录 version.properties（CI 读同一份文件）
val versionProperties = Properties().apply {
    val content = providers.fileContents(rootProject.layout.projectDirectory.file("version.properties"))
        .asText
        .orNull
        ?: error("缺少根目录 version.properties")
    load(StringReader(content))
}
val appVersionCode = versionProperties.getProperty("versionCode")?.trim()?.toIntOrNull()
    ?: error("version.properties 缺少有效的整数 versionCode")
val appVersionName = versionProperties.getProperty("versionName")?.trim()?.takeIf { it.isNotEmpty() }
    ?: error("version.properties 缺少有效的 versionName")

fun signingOption(name: String): String? =
    providers.environmentVariable(name).orNull?.takeIf { it.isNotBlank() }
        ?: localProperties.getProperty(name)?.takeIf { it.isNotBlank() }

val releaseStoreFile = signingOption("GUESS_RELEASE_STORE_FILE")
val releaseStorePassword = signingOption("GUESS_RELEASE_STORE_PASSWORD")
val releaseKeyAlias = signingOption("GUESS_RELEASE_KEY_ALIAS")
val releaseKeyPassword = signingOption("GUESS_RELEASE_KEY_PASSWORD")
val hasReleaseSigning = listOf(
    releaseStoreFile,
    releaseStorePassword,
    releaseKeyAlias,
    releaseKeyPassword,
).all { !it.isNullOrBlank() }

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
}

android {
    namespace = "com.xune.guesssong"
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }

    defaultConfig {
        applicationId = "com.xune.guesssong"
        minSdk = 34
        targetSdk = 37
        versionCode = appVersionCode
        versionName = appVersionName
    }

    signingConfigs {
        if (hasReleaseSigning) {
            val rawStorePath = requireNotNull(releaseStoreFile)
            val resolvedStoreFile = file(rawStorePath).takeIf { it.exists() }
                ?: rootProject.file(rawStorePath)
            create("release") {
                storeFile = resolvedStoreFile
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
            isMinifyEnabled = false
        }
        release {
            // 开启 R8 代码压缩 + 资源裁剪（serialization keep 规则见 proguard-rules.pro）
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            signingConfig = signingConfigs.findByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_25
        targetCompatibility = JavaVersion.VERSION_25
    }

    buildFeatures {
        buildConfig = true
        compose = true
    }

    lint {
        abortOnError = true
        checkReleaseBuilds = false
        disable += "AndroidGradlePluginVersion"
    }
}

androidComponents {
    onVariants { variant ->
        variant.outputs.forEach { output ->
            output.outputFileName.set(output.versionName.map { "XianYin-v$it.apk" })
        }
    }
}

dependencies {
    implementation(libs.miuix.ui)
    implementation(libs.miuix.icons.symbol)
    implementation(libs.miuix.glass)
    implementation(libs.miuix.blur)
    implementation(libs.miuix.preference)
    implementation(libs.coui)
    implementation(libs.coui.material3)
    implementation(libs.coui.icons)
    implementation(libs.lottie.compose)
    implementation(libs.confettikit)
    implementation(libs.koreography)
    implementation(libs.coil.compose)
    implementation(libs.coil.network.okhttp)
    implementation(libs.palette.ktx)
    implementation(libs.graphics.shapes)
    implementation(libs.dynamicanimation.ktx)
    implementation(libs.material3)
    implementation(libs.material.icons.extended)
    implementation(libs.constraintlayout.compose)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.activity.compose)
    // 显式对齐 navigationevent 版本（activity 1.13.0 传递依赖 1.0.0，本机缓存为 1.2.0）
    implementation(libs.androidx.navigationevent)
    implementation(libs.okhttp)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)

    testImplementation(libs.junit)
}
