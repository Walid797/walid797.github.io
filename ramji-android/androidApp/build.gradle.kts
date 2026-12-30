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
        versionCode = 22
        versionName = "1.0.0-beta12"
        // کتابخانه گپ صوتی: همه گوشی‌های اندروید؛ x86 تنها شبیه‌ساز است
        ndk { abiFilters += (findProperty("abi") as String?)?.split(",") ?: listOf("arm64-v8a", "armeabi-v7a") }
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
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "voice.pro")
            signingConfig = signingConfigs.findByName("upload")
        }
    }
    // APK مستقیم کوچک‌تر بارگیری می‌شود؛ گوگل پلی (AAB) خودش فشرده می‌کند و فایل باز را می‌خواهد
    packaging { jniLibs { useLegacyPackaging = gradle.startParameter.taskNames.none { "bundle" in it.lowercase() } } }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    // ورود داخلی با گوگل
    implementation("androidx.credentials:credentials:1.6.0")
    implementation("androidx.credentials:credentials-play-services-auth:1.6.0")
    implementation("com.google.android.libraries.identity.googleid:googleid:1.2.1")
    // کتابخانه‌های گوگل fragment کهنه را می‌آورند که پرسیدن اجازه میکروفون را خراب می‌کند
    constraints { implementation("androidx.fragment:fragment:1.8.9") }
    // گپ صوتی مستقیم گوشی به گوشی
    implementation("io.github.webrtc-sdk:android:150.7871.10")
    // بازی بدون انترنت: دوربین و کد QR
    val camera = "1.7.0"
    implementation("androidx.camera:camera-camera2:$camera")
    implementation("androidx.camera:camera-lifecycle:$camera")
    implementation("androidx.camera:camera-view:$camera")
    implementation("com.google.zxing:core:3.5.4")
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
