import java.util.Properties

plugins { id("com.android.application") }

// Upload key: path and passwords come from a file outside the repository (RAMJI_KEY=/path/key.properties).
val key = System.getenv("RAMJI_KEY")?.let { p -> Properties().apply { file(p).inputStream().use { load(it) } } }

android {
    namespace = "net.hoshmand.ramji"
    compileSdk = 36
    defaultConfig {
        applicationId = "net.hoshmand.ramji"
        minSdk = 24
        targetSdk = 36
        versionCode = 2
        versionName = "1.0.1"
    }
    androidResources { localeFilters += listOf("en", "fa") }
    signingConfigs {
        if (key != null) create("upload") {
            storeFile = file(key.getProperty("file"))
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
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    lint { warningsAsErrors = false; abortOnError = true }
}

dependencies { implementation("com.google.androidbrowserhelper:androidbrowserhelper:2.8.0") }
