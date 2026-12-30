import SwiftUI
import RamjiShared

@main
struct RamjiApp: App {
    var body: some Scene {
        WindowGroup {
            ComposeScreen()
                .ignoresSafeArea()
                .onOpenURL { url in MainViewControllerKt.openLink(link: url.absoluteString) }
        }
    }
}

struct ComposeScreen: UIViewControllerRepresentable {
    func makeUIViewController(context: Context) -> UIViewController {
        MainViewControllerKt.MainViewController()
    }

    func updateUIViewController(_ controller: UIViewController, context: Context) {}
}
