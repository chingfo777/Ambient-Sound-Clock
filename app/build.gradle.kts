plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    // Change "com.ambientclock.tv" to your own unique id before you publish
    // (for example com.yourname.ambientclock). It can't be changed after release.
    namespace = "com.ambientclock.tv"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.ambientclock.tv"
        minSdk = 22          // Fire OS 5 and newer
        targetSdk = 34
        versionCode = 1      // raise by 1 for every update you upload
        versionName = "1.0"
    }

    buildTypes {
        release {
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
}
