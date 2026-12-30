plugins {
    kotlin("multiplatform")
    id("com.android.kotlin.multiplatform.library")
    id("org.jetbrains.compose")
    id("org.jetbrains.kotlin.plugin.compose")
}

val cmp = "1.13.0"

kotlin {
    android {
        namespace = "net.hoshmand.ramji.shared"
        compileSdk {
        version = release(37) { minorApiLevel = 1 }
    }
        minSdk = 24
        androidResources.enable = true
    }
    jvm("desktop")
    listOf(iosArm64(), iosSimulatorArm64()).forEach {
        it.binaries.framework { baseName = "RamjiShared"; isStatic = true }
    }
    sourceSets {
        commonMain.dependencies {
            api(project(":engine"))
            implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.13.0")
            implementation("org.jetbrains.compose.runtime:runtime:$cmp")
            implementation("org.jetbrains.compose.foundation:foundation:$cmp")
            implementation("org.jetbrains.compose.ui:ui:$cmp")
            implementation("org.jetbrains.compose.components:components-resources:$cmp")
        }
        val desktopTest by getting {
            dependencies {
                implementation(kotlin("test"))
                implementation("org.jetbrains.compose.desktop:desktop-jvm-linux-x64:$cmp")
                implementation("org.jetbrains.compose.ui:ui-test:$cmp")
                // گپ صوتی در آزمون: همان WebRTC، برای کمپیوتر. در اپ نیست
                implementation("dev.onvoid.webrtc:webrtc-java:1.0.2")
                runtimeOnly("dev.onvoid.webrtc:webrtc-java:1.0.2:linux-x86_64")
                // خواندن و ساختن کد QR در آزمون؛ همان کتابخانه‌ای که اپ اندروید دارد
                implementation("com.google.zxing:core:3.5.4")
            }
        }
    }
}

compose { resources { packageOfResClass = "net.hoshmand.ramji.res" } }
tasks.withType<Test>().configureEach { useJUnitPlatform(); testLogging { showStandardStreams = true; exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL } }

// هر کلاس آزمون در پروسه خودش؛ سه تا همزمان
tasks.withType<Test>().configureEach {
    maxParallelForks = 3
    setForkEvery(1)
    systemProperty("kotlinx.coroutines.test.default_timeout", "30m")
}
