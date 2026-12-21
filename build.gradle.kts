import com.vanniktech.maven.publish.MavenPublishBaseExtension

// Kotlin 2.4.10 and AGP 9.2.1. When bumping Kotlin, bump all Kotlin plugins together; same for the two Android plugins.
plugins {
    id("com.android.application") version "9.2.1" apply false
    id("com.android.kotlin.multiplatform.library") version "9.2.1" apply false
    id("org.jetbrains.kotlin.multiplatform") version "2.4.10" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.4.10" apply false
    id("com.vanniktech.maven.publish") version "0.37.0" apply false
}

// Maven Central settings shared by the published modules (:KmpAdMob, :KmpAdMobCompose).
// Group and version come from gradle.properties; each module sets its artifact id, name and description.
subprojects {
    plugins.withId("com.vanniktech.maven.publish") {
        extensions.configure<MavenPublishBaseExtension> {
            // Uploads a deployment to the Central Portal; it goes live only after "Publish" is pressed there.
            publishToMavenCentral(automaticRelease = false)
            // The key lives in ~/.gradle/gradle.properties (see RELEASING.md). Without it only publishToMavenLocal
            // works; Maven Central rejects unsigned uploads.
            if (providers.gradleProperty("signing.keyId").isPresent ||
                providers.gradleProperty("signingInMemoryKey").isPresent
            ) {
                signAllPublications()
            }
            pom {
                url.set("https://github.com/anhprgm/kmp-admob")
                inceptionYear.set("2026")
                licenses {
                    license {
                        name.set("The Apache License, Version 2.0")
                        url.set("https://www.apache.org/licenses/LICENSE-2.0.txt")
                        distribution.set("repo")
                    }
                }
                developers {
                    developer {
                        id.set("anhprgm")
                        name.set("anhprgm")
                        url.set("https://github.com/anhprgm")
                    }
                }
                scm {
                    url.set("https://github.com/anhprgm/kmp-admob")
                    connection.set("scm:git:https://github.com/anhprgm/kmp-admob.git")
                    developerConnection.set("scm:git:ssh://git@github.com/anhprgm/kmp-admob.git")
                }
            }
        }
    }
}
