import com.vanniktech.maven.publish.JavadocJar
import com.vanniktech.maven.publish.KotlinMultiplatform
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// Shared Android + iOS composables for :KmpAdMob (AdMobBanner, AdMobNativeAd, NativeAdTemplate).
// Guide: KmpAdMob/README.md. Sample app: sample/. Published as io.github.anhprgm:kmp-admob-compose.
plugins {
    id("org.jetbrains.kotlin.multiplatform")
    id("com.android.kotlin.multiplatform.library")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.vanniktech.maven.publish")
}

// Compose Multiplatform 1.11.x (androidx Compose 1.11). 1.13.0 requires compileSdk 37.1, above the 37 used here.
val composeVersion = "1.11.1"

kotlin {
    android {
        namespace = "com.teh.software.tehkmpadmob.compose"
        compileSdk = 37
        minSdk = 24

        compilerOptions {
            jvmTarget = JvmTarget.JVM_17
        }

        // Compose smoke test on the JVM with Robolectric: ./gradlew :KmpAdMobCompose:testAndroidHostTest
        withHostTest {
            isIncludeAndroidResources = true
        }
    }

    iosArm64()
    iosSimulatorArm64()

    sourceSets {
        commonMain.dependencies {
            api(project(":KmpAdMob"))
            api("org.jetbrains.compose.runtime:runtime:$composeVersion")
            api("org.jetbrains.compose.ui:ui:$composeVersion")
            implementation("org.jetbrains.compose.foundation:foundation:$composeVersion")
            implementation("org.jetbrains.androidx.lifecycle:lifecycle-runtime-compose:2.10.0")
            implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.11.0")
        }
        getByName("androidHostTest").dependencies {
            implementation("junit:junit:4.13.2")
            implementation("org.robolectric:robolectric:4.18.1")
            implementation("androidx.compose.ui:ui-test-junit4:1.11.4")
            implementation("androidx.compose.ui:ui-test-manifest:1.11.4")
        }
    }
}

mavenPublishing {
    configure(KotlinMultiplatform(javadocJar = JavadocJar.Empty()))
    coordinates(artifactId = "kmp-admob-compose")
    pom {
        name.set("KMP AdMob Compose")
        description.set("Compose Multiplatform composables for KMP AdMob: banner, native ad layout and native ad templates.")
    }
}
