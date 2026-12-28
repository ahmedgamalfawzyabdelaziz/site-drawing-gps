import java.net.URI
import java.security.MessageDigest
import java.util.zip.GZIPInputStream

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

// LibreDWG (GPL-3.0) WASM engine for local DWG -> DXF conversion.
// The pinned npm tarball is downloaded at build time and verified by
// SHA-256; only the three runtime files are packaged as app assets.
// Nothing is fetched at runtime: conversion happens fully on-device.
val libreDwgVersion = "0.9.17"
val libreDwgTarballSha256 =
    "be2e512e9287ebb82fe372ae73fb473c304641abc692bf34633af6a7bec0b680"
val libreDwgAssetsDir = layout.buildDirectory.dir("generated/libredwgAssets")

val fetchLibreDwg = tasks.register("fetchLibreDwg") {
    description = "Downloads and verifies the pinned LibreDWG WASM engine assets."
    outputs.dir(libreDwgAssetsDir)
    doLast {
        val outRoot = libreDwgAssetsDir.get().asFile
        val wanted = mapOf(
            "package/dist/libredwg-web.js" to "dwg/libredwg-web.js",
            "package/wasm/libredwg-web.js" to "wasm/libredwg-web.js",
            "package/wasm/libredwg-web.wasm" to "wasm/libredwg-web.wasm",
        )
        if (wanted.values.all { File(outRoot, it).exists() }) return@doLast
        val url = "https://registry.npmjs.org/@mlightcad/libredwg-web/-/" +
            "libredwg-web-$libreDwgVersion.tgz"
        val bytes = URI(url).toURL().openStream().use { it.readBytes() }
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
            .joinToString("") { "%02x".format(it) }
        check(digest == libreDwgTarballSha256) {
            "LibreDWG tarball SHA-256 mismatch: $digest"
        }
        // Minimal tar reader (512-byte headers) to avoid extra deps.
        val tarBytes = GZIPInputStream(bytes.inputStream()).use { it.readBytes() }
        var offset = 0
        while (offset + 512 <= tarBytes.size) {
            val header = tarBytes.copyOfRange(offset, offset + 512)
            if (header.all { it == 0.toByte() }) break
            val name = String(header, 0, 100, Charsets.UTF_8).trimEnd('\u0000', ' ')
            val prefix = String(header, 345, 155, Charsets.UTF_8).trimEnd('\u0000', ' ')
            val fullName = if (prefix.isEmpty()) name else "$prefix/$name"
            val sizeText = String(header, 124, 12, Charsets.UTF_8).trim().trimEnd('\u0000')
            val size = sizeText.toLongOrNull(8) ?: 0L
            val dataStart = offset + 512
            val target = wanted[fullName]
            if (target != null && size > 0) {
                val out = File(outRoot, target)
                out.parentFile.mkdirs()
                out.writeBytes(tarBytes.copyOfRange(dataStart, dataStart + size.toInt()))
            }
            offset = dataStart + ((size + 511) / 512 * 512).toInt()
        }
        check(wanted.values.all { File(outRoot, it).exists() }) {
            "LibreDWG assets missing after extraction"
        }
    }
}

android {
    namespace = "io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps"
    compileSdk = 35
    testBuildType = "debug"

    defaultConfig {
        applicationId = "io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps"
        minSdk = 26
        targetSdk = 35
        versionCode = 20
        versionName = "0.2.9"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    // Release signing via environment variables (CI secrets or a local
    // private keystore outside the repo). No keystore is ever committed.
    val keystorePath = System.getenv("SITE_GPS_KEYSTORE_PATH")
    val keystorePassword = System.getenv("SITE_GPS_KEYSTORE_PASSWORD")
    val keyAlias = System.getenv("SITE_GPS_KEY_ALIAS")
    val keyPassword = System.getenv("SITE_GPS_KEY_PASSWORD")
    val hasReleaseSigning = listOf(keystorePath, keystorePassword, keyAlias, keyPassword)
        .all { !it.isNullOrBlank() }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = file(keystorePath!!)
                storePassword = keystorePassword
                this.keyAlias = keyAlias
                this.keyPassword = keyPassword
            }
        }
    }

    buildTypes {
        release {
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
            isDebuggable = false
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            testProguardFiles("test-proguard-rules.pro")
        }
        debug {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        compose = true
    }
    sourceSets {
        getByName("main") {
            assets.srcDir(libreDwgAssetsDir)
        }
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

tasks.configureEach {
    if ((name.startsWith("merge") && name.contains("Assets")) || name.lowercase().contains("lint")) {
        dependsOn(fetchLibreDwg)
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.webkit)
    implementation(libs.androidx.tracing)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.material3)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.errorprone.annotations)
    androidTestImplementation(libs.androidx.test.core)
    androidTestImplementation(libs.androidx.tracing)
    androidTestImplementation(libs.androidx.uiautomator)
}
