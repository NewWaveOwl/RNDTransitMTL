import UIKit
import SwiftUI
import Shared

struct ComposeView: UIViewControllerRepresentable {
    func makeUIViewController(context: Self.Context) -> UIViewController {
        let endpoint = Bundle.main.object(forInfoDictionaryKey: "RNDGenerationEndpoint") as? String ?? ""
        #if DEBUG
        let authSetting = Bundle.main.object(forInfoDictionaryKey: "RNDGenerationRequiresAuth") as? String
        let requiresAuth = authSetting?.uppercased() != "NO"
        #else
        let requiresAuth = true
        #endif
        return MainViewControllerKt.MainViewController(
            generationEndpoint: endpoint,
            generationRequiresAuth: requiresAuth,
            showStartup: !UIAccessibility.isReduceMotionEnabled
        )
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Self.Context) {}
}

struct ContentView: View {
    var body: some View {
        ComposeView()
            .ignoresSafeArea()
    }
}