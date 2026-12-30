import SwiftUI
import UIKit

@MainActor
final class PrimeProFastAppDelegate: NSObject, UIApplicationDelegate {
    private static var orientation: UIInterfaceOrientationMask = .portrait

    func application(_ application: UIApplication,
                     supportedInterfaceOrientationsFor window: UIWindow?) -> UIInterfaceOrientationMask {
        Self.orientation
    }

    static func setRaceOrientation(_ racing: Bool, in window: UIWindow) {
        let mask: UIInterfaceOrientationMask = racing ? .landscape : .portrait
        orientation = mask
        DispatchQueue.main.async { [weak window] in
            guard orientation == mask, let window, let scene = window.windowScene else { return }
            var controller = window.rootViewController
            while let current = controller {
                current.setNeedsUpdateOfSupportedInterfaceOrientations()
                controller = current.presentedViewController
            }
            scene.requestGeometryUpdate(.iOS(interfaceOrientations: mask))
        }
    }
}

@main
struct PrimeProFastApp: App {
    @UIApplicationDelegateAdaptor(PrimeProFastAppDelegate.self) private var appDelegate
    @StateObject private var appState = AppState()

    init() {
        // Preserve the previous TestFlight reports before any cleanup.
        // The history screen retries if the protected files are unavailable.
        try? PPFResultFiles.recoverRandomPrimeReports()
        try? PPFResultFiles.clearPreviews()
    }

    var body: some Scene {
        WindowGroup {
            ContentView()
                .environmentObject(appState)
        }
    }
}
