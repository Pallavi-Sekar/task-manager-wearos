plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "com.pallavi.assignment2"
    compileSdk {
        version = release(36)
    }

    defaultConfig {
        applicationId = "com.pallavi.assignment2"
        minSdk = 30  // Android 11 (API 30)
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    useLibrary("wear-sdk")
    buildFeatures {
        viewBinding = true
    }
}

dependencies {
    // Wear OS support
    implementation(libs.play.services.wearable)
    
    // Wearable RecyclerView (included in wear library)
    implementation("androidx.wear:wear:1.3.0")
    
    // Core Android libraries
    implementation("androidx.core:core:1.12.0")
    implementation("androidx.appcompat:appcompat:1.6.1")
    implementation("androidx.constraintlayout:constraintlayout:2.1.4")
    
    // WorkManager for background notifications
    implementation("androidx.work:work-runtime:2.9.0")
    
    // Gson for JSON serialization
    implementation("com.google.code.gson:gson:2.10.1")
    
    // Material Design for Wear
    implementation("com.google.android.material:material:1.11.0")
    
    // Splash screen
    implementation(libs.core.splashscreen)
}