plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.google.services)   // Firebase - uses app/google-services.json
}

android {
    namespace = "ie.setu.gymtracker"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "ie.setu.gymtracker"
        minSdk = 30
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            optimization {
                enable = false
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation(libs.androidx.activity.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.recyclerview)
    implementation(libs.material)
    implementation(libs.timber)
    implementation(libs.gson)
    implementation(libs.osmdroid.android)
    implementation(libs.androidx.core.splashscreen)
    // Firebase Cloud Firestore (cloud database). platform() = use the BoM's versions
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.firestore)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
}