// Android app of the sample: just a MainActivity that shows the shared UI from :sample:shared.
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.teh.software.tehkmpadmob.sample"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.teh.software.tehkmpadmob.sample"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
    }

    buildTypes {
        release {
            // R8 on, to exercise :KmpAdMob's consumer-rules.pro. Signed with the debug key so it installs easily on test devices.
            isMinifyEnabled = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            signingConfig = signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(project(":sample:shared"))
    implementation("androidx.activity:activity-compose:1.13.0")
}
