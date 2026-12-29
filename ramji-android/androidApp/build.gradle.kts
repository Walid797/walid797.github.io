import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

// کلید امضا هرگز در مخزن نیست؛ نشانی فایل ویژگی‌هایش از متغیر RAMJI_KEY می‌آید
val keyFile = System.getenv("RAMJI_KEY")?.let(::file)
val key = Properties().apply { keyFile?.inputStream()?.use(::load) }

android {
    namespace = "net.hoshmand.ramji"
    compileSdk {
        version = release(37) { minorApiLevel = 1 }
    }
    defaultConfig {
        applicationId = "net.hoshmand.ramji"
        minSdk = 24
        targetSdk = 36
        versionCode = 11
        versionName = "1.0.0-beta2"
    }
    signingConfigs {
        if (keyFile != null) create("upload") {
            storeFile = keyFile.parentFile.resolve(key.getProperty("file"))
            storePassword = key.getProperty("password")
            keyAlias = key.getProperty("alias")
            keyPassword = key.getProperty("password")
        }
    }
    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            signingConfig = signingConfigs.findByName("upload")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation(project(":shared"))
    implementation("androidx.activity:activity-compose:1.13.1")
    implementation("org.jetbrains.compose.foundation:foundation:1.13.0")
}

// بدون امولاتور: برنامه در محیط اندروید Robolectric روی همین کمپیوتر اجرا می‌شود
android.testOptions.unitTests.isIncludeAndroidResources = true

dependencies {
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.16.1")
    testImplementation("org.jetbrains.compose.ui:ui-test-junit4:1.13.0")
}
