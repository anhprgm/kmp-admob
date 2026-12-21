import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// Compose Multiplatform UI of the sample app, shared by Android and iOS.
// Structured after Google's examples:
// - Android: https://github.com/googleads/gma-next-gen-sdk-android-examples (kotlin/NextGenExample)
// - iOS: https://github.com/googleads/googleads-mobile-ios-examples (Swift/advanced/SwiftUIDemo, APIDemo)
plugins {
    id("org.jetbrains.kotlin.multiplatform")
    id("com.android.kotlin.multiplatform.library")
    id("org.jetbrains.kotlin.plugin.compose")
}

// Same version as :KmpAdMobCompose
val composeVersion = "1.11.1"

kotlin {
    android {
        namespace = "com.teh.software.tehkmpadmob.sample.shared"
        compileSdk = 37
        minSdk = 24

        compilerOptions {
            jvmTarget = JvmTarget.JVM_17
        }
    }

    // iOS: framework "Shared" for Xcode (sample/iosApp). The library's Swift files import exactly this name.
    // Linking the framework needs macOS; on Linux Gradle still compiles the iOS klibs.
    listOf(iosArm64(), iosSimulatorArm64()).forEach { target ->
        target.binaries.framework {
            baseName = "Shared"
            isStatic = true
            export(project(":KmpAdMob"))
        }
    }

    compilerOptions {
        optIn.add("com.teh.software.tehkmpadmob.ExperimentalAdMobApi")
    }

    sourceSets {
        commonMain.dependencies {
            api(project(":KmpAdMob"))
            implementation(project(":KmpAdMobCompose"))
            implementation("org.jetbrains.compose.runtime:runtime:$composeVersion")
            implementation("org.jetbrains.compose.ui:ui:$composeVersion")
            implementation("org.jetbrains.compose.foundation:foundation:$composeVersion")
            implementation("org.jetbrains.androidx.lifecycle:lifecycle-runtime-compose:2.10.0")
            implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.11.0")
        }
        androidMain.dependencies {
            implementation("androidx.activity:activity-compose:1.13.0")
            // ProcessLifecycleOwner: app open ad when the app returns to the foreground (like MyApplication in Google's example)
            implementation("androidx.lifecycle:lifecycle-process:2.10.0")
        }
    }
}
