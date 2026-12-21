# iOS sample app

**Not built, not run yet:** this repo was set up on Linux without Xcode. Only the Kotlin code has been compiled for
`iosArm64` / `iosSimulatorArm64` (klibs). This directory contains just the Swift code and `Info.plist`; there is no
Xcode project yet.

## Creating the Xcode project (on macOS)

1. Xcode → File → New → Project → iOS App, Interface SwiftUI, Language Swift. Save the project in `sample/iosApp`
   with the target name `iosApp`. Delete the `iosAppApp.swift` / `ContentView.swift` files Xcode generates.
2. Drag `sample/iosApp/iosApp/iOSApp.swift` and all of `KmpAdMob/ios/KmpAdMob/*.swift` into the target
   (leave "Copy items if needed" unchecked so the files stay shared with the repo). The KMP framework is named
   `Shared`, matching `import Shared` in `KmpAdMobTypes.swift`.
3. Target → Info: use `sample/iosApp/iosApp/Info.plist` (Build Settings → `INFOPLIST_FILE`). It contains Google's iOS
   test App ID `ca-app-pub-3940256099942544~1458002511`.
4. File → Add Package Dependencies: `https://github.com/googleads/swift-package-manager-google-mobile-ads`,
   **Exact Version 13.11.0** (includes UserMessagingPlatform).
5. Build Phases → add a Run Script phase **before** "Compile Sources":
   ```sh
   cd "$SRCROOT/../.."
   ./gradlew :sample:shared:embedAndSignAppleFrameworkForXcode
   ```
   Uncheck "Based on dependency analysis" for that script. Build Settings → `ENABLE_USER_SCRIPT_SANDBOXING` = `NO`.
6. Build Settings:
   - `FRAMEWORK_SEARCH_PATHS`: add `$(SRCROOT)/../shared/build/xcode-frameworks/$(CONFIGURATION)/$(SDK_NAME)`
   - `OTHER_LDFLAGS`: add `-framework Shared`
   - `SWIFT_VERSION` = `5` (Swift 6 reports isolation errors with GoogleMobileAds' `@MainActor` delegates)
7. Run on a simulator (simulators are always Google test devices).

The iOS test ad units are in `sample/shared/src/iosMain/.../Platform.ios.kt` (taken from
https://developers.google.com/admob/ios/test-ads, and from APIDemo for the collapsible banner).

If Xcode cannot find a nested type (e.g. `AdSize.Fixed`), fix the alias in `KmpAdMobTypes.swift` as described in
`KmpAdMob/README.md`.
