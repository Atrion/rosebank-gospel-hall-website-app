import UIKit
import SafariServices
import UserNotifications
import Shared

/// The iPhone pieces the shared Kotlin code asks for: video player, Safari view,
/// share sheet, notification permission, background checks and the theme.
final class IosHostImpl: NSObject, IosHost {
    static let shared = IosHostImpl()

    let audioEngine: AudioEngine = AudioEngineImpl()

    var appVersion: String {
        Bundle.main.infoDictionary?["CFBundleShortVersionString"] as? String ?? ""
    }

    func openVideo(url: String) {
        DispatchQueue.main.async {
            guard let u = URL(string: url), u.scheme == "https" else { return }
            guard VideoViewController.canPlay(u) else {
                self.openExternal(url: url)
                return
            }
            // A message that is playing pauses while a video is watched.
            self.audioEngine.pause()
            UIHelpers.topViewController()?.present(VideoViewController(url: u), animated: true)
        }
    }

    func openInAppBrowser(url: String) {
        DispatchQueue.main.async {
            guard let u = URL(string: url), u.scheme == "https" || u.scheme == "http" else { return }
            let safari = SFSafariViewController(url: u)
            safari.preferredControlTintColor = UIColor(named: "AccentColor")
            UIHelpers.topViewController()?.present(safari, animated: true)
        }
    }

    func openExternal(url: String) {
        DispatchQueue.main.async {
            guard let u = URL(string: url) else { return }
            UIApplication.shared.open(u, options: [:]) { opened in
                if !opened && u.scheme == "tel" { UIHelpers.showNumber(String(url.dropFirst(4))) }
            }
        }
    }

    func share(text: String) {
        DispatchQueue.main.async {
            guard let top = UIHelpers.topViewController() else { return }
            let sheet = UIActivityViewController(activityItems: [text], applicationActivities: nil)
            if let pop = sheet.popoverPresentationController {
                pop.sourceView = top.view
                pop.sourceRect = CGRect(x: top.view.bounds.midX, y: top.view.bounds.midY, width: 1, height: 1)
                pop.permittedArrowDirections = []
            }
            top.present(sheet, animated: true)
        }
    }

    func requestNotificationPermission(callback: PermissionCallback) {
        UNUserNotificationCenter.current().requestAuthorization(options: [.alert, .sound, .badge]) { granted, _ in
            DispatchQueue.main.async { callback.onResult(granted: granted) }
        }
    }

    func setNewPostChecks(enabled: Bool) {
        if enabled { BackgroundRefresh.schedule() } else { BackgroundRefresh.cancel() }
    }

    func applyTheme(mode: Int32) {
        let style: UIUserInterfaceStyle
        switch mode {
        case 1: style = .light
        case 2: style = .dark
        default: style = .unspecified
        }
        DispatchQueue.main.async {
            for window in UIHelpers.windows() where window.overrideUserInterfaceStyle != style {
                window.overrideUserInterfaceStyle = style
            }
        }
    }
}

enum UIHelpers {
    static func windows() -> [UIWindow] {
        UIApplication.shared.connectedScenes
            .compactMap { $0 as? UIWindowScene }
            .flatMap { $0.windows }
    }

    /// Shows a phone number on an iPad that can't place calls.
    static func showNumber(_ number: String) {
        let alert = UIAlertController(title: "Call us", message: number, preferredStyle: .alert)
        alert.addAction(UIAlertAction(title: "Copy number", style: .default) { _ in
            UIPasteboard.general.string = number
        })
        alert.addAction(UIAlertAction(title: "Close", style: .cancel))
        topViewController()?.present(alert, animated: true)
    }

    /// The screen currently on top, so new screens open above it.
    static func topViewController() -> UIViewController? {
        let all = windows()
        var top = (all.first { $0.isKeyWindow } ?? all.first)?.rootViewController
        while let presented = top?.presentedViewController {
            top = presented
        }
        return top
    }
}
