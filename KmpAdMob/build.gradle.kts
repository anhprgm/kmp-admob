import com.vanniktech.maven.publish.JavadocJar
import com.vanniktech.maven.publish.KotlinMultiplatform
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// AdMob for Kotlin Multiplatform (Android + iOS), shared API in commonMain. Guide: README.md. Sample app: sample/.
// Published as io.github.anhprgm:kmp-admob.
plugins {
    id("org.jetbrains.kotlin.multiplatform")
    id("com.android.kotlin.multiplatform.library")
    id("com.vanniktech.maven.publish")
}

kotlin {
    android {
        namespace = "com.teh.software.tehkmpadmob"
        compileSdk = 37
        minSdk = 24 // lowest level supported by ads-mobile-sdk

        compilerOptions {
            jvmTarget = JvmTarget.JVM_17
        }

        // R8 rules shipped in the AAR for apps that use the library.
        optimization {
            consumerKeepRules.apply {
                publish = true
                file("consumer-rules.pro")
            }
        }

        // ./gradlew :KmpAdMob:testAndroidHostTest
        withHostTest {
            isIncludeAndroidResources = true
        }
    }

    iosArm64()
    iosSimulatorArm64()

    compilerOptions {
        // expect class PlatformActivity
        freeCompilerArgs.add("-Xexpect-actual-classes")
        // The library itself uses its experimental (preload) API without @OptIn at every call site
        optIn.add("com.teh.software.tehkmpadmob.ExperimentalAdMobApi")
    }

    sourceSets {
        commonMain.dependencies {
            implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.11.0")
        }
        androidMain.dependencies {
            api("com.google.android.libraries.ads.mobile.sdk:ads-mobile-sdk:1.7.0")
            api("com.google.android.ump:user-messaging-platform:4.0.0")
            implementation("androidx.startup:startup-runtime:1.2.0")
        }
        getByName("androidHostTest").dependencies {
            implementation("junit:junit:4.13.2")
            implementation("org.robolectric:robolectric:4.18.1")
        }
    }
}

mavenPublishing {
    configure(KotlinMultiplatform(javadocJar = JavadocJar.Empty()))
    coordinates(artifactId = "kmp-admob")
    pom {
        name.set("KMP AdMob")
        description.set("Kotlin Multiplatform wrapper for Google Mobile Ads (AdMob) and UMP consent on Android and iOS.")
    }
}
