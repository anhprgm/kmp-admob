// iOS app of the sample: it only hosts the shared Compose UI (framework "Shared" produced by :sample:shared).
// How to create the Xcode project: sample/iosApp/README.md.

import SwiftUI
import Shared

@main
struct iOSApp: App {
    init() {
        // Install the Swift implementation (KmpAdMob/ios/KmpAdMob/*.swift) into the library before Kotlin code uses AdMob.
        KmpAdMobSdk.install()
    }

    var body: some Scene {
        WindowGroup {
            ComposeView().ignoresSafeArea()
        }
    }
}

struct ComposeView: UIViewControllerRepresentable {
    func makeUIViewController(context: Context) -> UIViewController {
        MainViewControllerKt.MainViewController()
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {}
}
