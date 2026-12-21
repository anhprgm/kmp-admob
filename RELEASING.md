# Releasing to Maven Central

The libraries are published with the [vanniktech Gradle Maven Publish plugin](https://vanniktech.github.io/gradle-maven-publish-plugin/)
to the [Central Portal](https://central.sonatype.com) under the `io.github.anhprgm` namespace:

- `io.github.anhprgm:kmp-admob` (`:KmpAdMob`)
- `io.github.anhprgm:kmp-admob-compose` (`:KmpAdMobCompose`)

Each one has a Kotlin Multiplatform metadata artifact plus `-android`, `-iosarm64` and `-iossimulatorarm64` artifacts.
The iOS klibs are cross-compiled, so a release can be made from Linux or macOS.

## One-time setup

1. Sign in to <https://central.sonatype.com> with the GitHub account `anhprgm`. The `io.github.anhprgm` namespace is
   verified automatically for GitHub logins.
2. In the portal, generate a user token from your account page.
3. Create a GPG key and publish its public part to a key server:
   ```bash
   gpg --full-generate-key
   ```
   ```bash
   gpg --keyserver keyserver.ubuntu.com --send-keys <KEY_ID>
   ```
4. Put the credentials in `~/.gradle/gradle.properties` (never in this repo):
   ```properties
   mavenCentralUsername=<token username>
   mavenCentralPassword=<token password>
   signing.keyId=<last 8 characters of the key id>
   signing.password=<key passphrase>
   signing.secretKeyRingFile=/home/<you>/.gnupg/secring.gpg
   ```
   Export the key ring once with `gpg --export-secret-keys -o ~/.gnupg/secring.gpg`. Instead of a key ring file you can
   use `signingInMemoryKey`, `signingInMemoryKeyId` and `signingInMemoryKeyPassword` (ASCII-armored key).

## Release

1. Set `VERSION_NAME` in `gradle.properties` and update the version in the READMEs.
2. Check the build: `./gradlew :KmpAdMob:testAndroidHostTest :KmpAdMobCompose:testAndroidHostTest :sample:androidApp:assembleRelease`.
3. Upload:
   ```bash
   ./gradlew publishToMavenCentral
   ```
   This creates a deployment on the Central Portal but does not release it (`automaticRelease = false` in
   `build.gradle.kts`).
4. Review the deployment at <https://central.sonatype.com/publishing/deployments> and press **Publish**. A release on
   Maven Central is permanent: a published version can never be changed or deleted.
5. Tag the commit: `git tag v<version> && git push origin v<version>`.
