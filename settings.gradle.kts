pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}
plugins {
    // Downloads the JDK for the Gradle daemon declared in gradle/gradle-daemon-jvm.properties
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "kmp-admob"

// Libraries (published to Maven Central)
include(":KmpAdMob")
include(":KmpAdMobCompose")

// Sample app: shared Compose Multiplatform UI + Android app (iOS: sample/iosApp, needs Xcode)
include(":sample:shared")
include(":sample:androidApp")
