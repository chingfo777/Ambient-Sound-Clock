plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// The release key comes from GitHub secrets (see .github/workflows/build.yml)
val keystoreFile: String? = System.getenv("KEYSTORE_FILE")

android {
    namespace = "com.ambientclock.tv"
    compileSdk = 36

    defaultConfig {
        // Your app's permanent id on the Amazon Appstore. It can't be changed after release.
        applicationId = "com.chingfo777.ambientclock"
        minSdk = 22          // Fire OS 5 and newer
        targetSdk = 36      // Amazon requires 36 for Fire OS 16 devices
        versionCode = 2      // raise by 1 for every update you upload to Amazon
        versionName = "2.0"
    }

    signingConfigs {
        create("release") {
            if (keystoreFile != null) {
                storeFile = file(keystoreFile)
                storePassword = System.getenv("KEYSTORE_PASSWORD")
                keyAlias = "ambient"
                keyPassword = System.getenv("KEYSTORE_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            if (keystoreFile != null) {
                signingConfig = signingConfigs.getByName("release")
            }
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

dependencies {
    // Amazon Appstore SDK (In-App Purchasing)
    implementation("com.amazon.device:amazon-appstore-sdk:3.0.9")
}
