import AVKit
import UIKit
import WebKit

/// Full-screen in-app video player (YouTube, Vimeo, Rumble and direct video files),
/// matching the Android app's video screen.
final class VideoViewController: UIViewController, WKNavigationDelegate, WKUIDelegate, WKScriptMessageHandler {
    private static let siteBase = URL(string: "https://rosebankgospelhall.ca/")!
    private static let allowedHosts = [
        "youtube.com", "youtu.be", "youtube-nocookie.com", "google.com", "gstatic.com",
        "googlevideo.com", "ytimg.com", "vimeo.com", "vimeocdn.com", "rumble.com",
    ]

    static func youtubeId(_ s: String) -> String? {
        firstMatch(
            #"(?:youtube(?:-nocookie)?\.com/(?:embed/|watch\?(?:.*&)?v=|shorts/|live/)|youtu\.be/)([A-Za-z0-9_-]{11})"#, in: s
        )
    }

    static func vimeoId(_ s: String) -> String? {
        firstMatch(#"vimeo\.com/(?:video/)?(\d+)"#, in: s)
    }

    static func isFile(_ s: String) -> Bool {
        s.range(of: #"\.(mp4|mov|m3u8)(\?.*)?$"#, options: [.regularExpression, .caseInsensitive]) != nil
    }

    /// True when the in-app player can show this address; anything else opens outside the app.
    static func canPlay(_ url: URL) -> Bool {
        let s = url.absoluteString
        return youtubeId(s) != nil || vimeoId(s) != nil || isFile(s) || s.contains("rumble.com/embed/")
    }

    private static func firstMatch(_ pattern: String, in s: String) -> String? {
        guard let re = try? NSRegularExpression(pattern: pattern),
              let m = re.firstMatch(in: s, range: NSRange(s.startIndex..., in: s)), m.numberOfRanges > 1,
              let r = Range(m.range(at: 1), in: s) else { return nil }
        return String(s[r])
    }

    private let url: URL
    private let content = UIView()
    private var web: WKWebView?
    private var playerController: AVPlayerViewController?
    private var youtube: String?
    private var backgroundObserver: NSObjectProtocol?

    init(url: URL) {
        self.url = url
        super.init(nibName: nil, bundle: nil)
        modalPresentationStyle = .fullScreen
    }

    required init?(coder: NSCoder) { fatalError("Not used") }

    override var preferredStatusBarStyle: UIStatusBarStyle { .lightContent }

    override func viewDidLoad() {
        super.viewDidLoad()
        view.backgroundColor = .black
        // Like the Android app, video stops when the app leaves the screen.
        backgroundObserver = NotificationCenter.default.addObserver(
            forName: UIApplication.didEnterBackgroundNotification, object: nil, queue: .main
        ) { [weak self] _ in
            self?.pausePlayback()
        }
        youtube = Self.youtubeId(url.absoluteString)

        let bar = UIStackView()
        bar.axis = .horizontal
        bar.alignment = .center
        bar.translatesAutoresizingMaskIntoConstraints = false
        bar.addArrangedSubview(barButton("Close", #selector(close)))
        bar.addArrangedSubview(UIView())
        bar.addArrangedSubview(barButton(youtube != nil ? "Open in YouTube" : "Open in browser", #selector(openOutside)))
        view.addSubview(bar)

        content.translatesAutoresizingMaskIntoConstraints = false
        content.backgroundColor = .black
        view.addSubview(content)

        let safe = view.safeAreaLayoutGuide
        NSLayoutConstraint.activate([
            bar.topAnchor.constraint(equalTo: safe.topAnchor),
            bar.leadingAnchor.constraint(equalTo: safe.leadingAnchor, constant: 4),
            bar.trailingAnchor.constraint(equalTo: safe.trailingAnchor, constant: -4),
            bar.heightAnchor.constraint(equalToConstant: 52),
            content.topAnchor.constraint(equalTo: bar.bottomAnchor),
            content.leadingAnchor.constraint(equalTo: safe.leadingAnchor),
            content.trailingAnchor.constraint(equalTo: safe.trailingAnchor),
            content.bottomAnchor.constraint(equalTo: safe.bottomAnchor),
        ])

        let s = url.absoluteString
        if let id = youtube {
            startYouTube(id)
        } else if Self.isFile(s) {
            startFile()
        } else if let v = Self.vimeoId(s) {
            newWebView().load(URLRequest(url: URL(string: "https://player.vimeo.com/video/\(v)?autoplay=1")!))
        } else {
            newWebView().load(URLRequest(url: url))
        }
    }

    private func barButton(_ title: String, _ action: Selector) -> UIButton {
        let b = UIButton(type: .system)
        b.setTitle(title, for: .normal)
        b.setTitleColor(.white, for: .normal)
        b.titleLabel?.font = .systemFont(ofSize: 17)
        b.contentEdgeInsets = UIEdgeInsets(top: 12, left: 14, bottom: 12, right: 14)
        b.addTarget(self, action: action, for: .touchUpInside)
        return b
    }

    @objc private func close() {
        dismiss(animated: true)
    }

    @objc private func openOutside() {
        openExternal(url)
    }

    private func openExternal(_ target: URL) {
        guard target.scheme == "https" else { return }
        UIApplication.shared.open(target, options: [:], completionHandler: nil)
    }

    private func newWebView() -> WKWebView {
        let config = WKWebViewConfiguration()
        config.allowsInlineMediaPlayback = true
        config.mediaTypesRequiringUserActionForPlayback = []
        if #available(iOS 15.4, *) {
            config.preferences.isElementFullscreenEnabled = true
        }
        // Lets the YouTube page tell the app about errors and play state.
        config.userContentController.add(WeakMessageHandler(self), name: "rgh")
        let w = WKWebView(frame: .zero, configuration: config)
        w.isOpaque = false
        w.backgroundColor = .black
        w.scrollView.backgroundColor = .black
        w.scrollView.isScrollEnabled = false
        w.navigationDelegate = self
        w.uiDelegate = self
        w.translatesAutoresizingMaskIntoConstraints = false
        content.addSubview(w)
        NSLayoutConstraint.activate([
            w.topAnchor.constraint(equalTo: content.topAnchor),
            w.bottomAnchor.constraint(equalTo: content.bottomAnchor),
            w.leadingAnchor.constraint(equalTo: content.leadingAnchor),
            w.trailingAnchor.constraint(equalTo: content.trailingAnchor),
        ])
        web = w
        return w
    }

    private func startYouTube(_ id: String) {
        // If the embedded player refuses (embedding disabled, error 153, no connection),
        // fall back to YouTube's own mobile page, which plays any public video.
        let html = """
        <!DOCTYPE html><html><head>
        <meta name="viewport" content="width=device-width,initial-scale=1">
        <style>html,body{margin:0;height:100%;background:#000;overflow:hidden}
        #p{position:absolute;top:0;left:0;width:100%;height:100%}</style></head>
        <body><div id="p"></div>
        <script>
        var ready=false;
        function send(t,v){try{window.webkit.messageHandlers.rgh.postMessage({t:t,v:v});}catch(e){}}
        var tag=document.createElement('script');
        tag.src='https://www.youtube.com/iframe_api';
        document.head.appendChild(tag);
        function onYouTubeIframeAPIReady(){
          new YT.Player('p',{videoId:'VIDEO_ID',width:'100%',height:'100%',
            playerVars:{autoplay:1,playsinline:1,rel:0,origin:'ORIGIN'},
            events:{onReady:function(e){ready=true;window.ytp=e.target;e.target.playVideo();},
                    onStateChange:function(e){send('state',e.data);},
                    onError:function(e){send('error',e.data);}}});
        }
        setTimeout(function(){if(!ready){send('error',-1);}},9000);
        </script></body></html>
        """
        .replacingOccurrences(of: "VIDEO_ID", with: id)
        .replacingOccurrences(of: "ORIGIN", with: "https://rosebankgospelhall.ca")
        newWebView().loadHTMLString(html, baseURL: Self.siteBase)
    }

    private func startFile() {
        let player = AVPlayer(url: url)
        let pc = AVPlayerViewController()
        pc.player = player
        addChild(pc)
        pc.view.translatesAutoresizingMaskIntoConstraints = false
        content.addSubview(pc.view)
        NSLayoutConstraint.activate([
            pc.view.topAnchor.constraint(equalTo: content.topAnchor),
            pc.view.bottomAnchor.constraint(equalTo: content.bottomAnchor),
            pc.view.leadingAnchor.constraint(equalTo: content.leadingAnchor),
            pc.view.trailingAnchor.constraint(equalTo: content.trailingAnchor),
        ])
        pc.didMove(toParent: self)
        playerController = pc
        try? AVAudioSession.sharedInstance().setCategory(.playback, mode: .moviePlayback)
        player.play()
    }

    // Messages from the YouTube page.
    func userContentController(_ userContentController: WKUserContentController, didReceive message: WKScriptMessage) {
        guard let body = message.body as? [String: Any], let type = body["t"] as? String else { return }
        let value = (body["v"] as? NSNumber)?.intValue ?? 0
        if type == "error", let id = youtube, let w = web {
            youtube = nil
            w.load(URLRequest(url: URL(string: "https://m.youtube.com/watch?v=\(id)")!))
        } else if type == "state" {
            // The screen stays awake only while the video is playing or buffering.
            UIApplication.shared.isIdleTimerDisabled = (value == 1 || value == 3)
        }
    }

    // The player may only navigate within known video hosts; anything else opens outside the app.
    func webView(
        _ webView: WKWebView,
        decidePolicyFor navigationAction: WKNavigationAction,
        decisionHandler: @escaping @MainActor (WKNavigationActionPolicy) -> Void
    ) {
        guard let target = navigationAction.request.url else {
            decisionHandler(.cancel)
            return
        }
        // Frames inside the page (the YouTube player itself) and the page we loaded are fine.
        if navigationAction.targetFrame?.isMainFrame == false || target == Self.siteBase || target.scheme == "about" {
            decisionHandler(.allow)
            return
        }
        let host = (target.host ?? "").lowercased()
        let allowed = target.scheme == "https" &&
            Self.allowedHosts.contains { host == $0 || host.hasSuffix("." + $0) }
        if !allowed && navigationAction.navigationType == .linkActivated {
            openExternal(target)
        }
        decisionHandler(allowed ? .allow : .cancel)
    }

    // Links that ask for a new window open outside the app.
    func webView(
        _ webView: WKWebView,
        createWebViewWith configuration: WKWebViewConfiguration,
        for navigationAction: WKNavigationAction,
        windowFeatures: WKWindowFeatures
    ) -> WKWebView? {
        if let target = navigationAction.request.url { openExternal(target) }
        return nil
    }

    override func viewWillDisappear(_ animated: Bool) {
        super.viewWillDisappear(animated)
        // Only when the screen is closing. The system's own full-screen video also
        // covers this screen, and playback must carry on then.
        if isBeingDismissed {
            pausePlayback()
        }
    }

    /// Stops playback so sound and the web page don't keep running unseen.
    private func pausePlayback() {
        web?.evaluateJavaScript(
            "if(window.ytp){ytp.pauseVideo();}document.querySelectorAll('video,audio').forEach(function(v){v.pause();});",
            completionHandler: nil
        )
        playerController?.player?.pause()
        UIApplication.shared.isIdleTimerDisabled = false
    }

    deinit {
        if let observer = backgroundObserver { NotificationCenter.default.removeObserver(observer) }
        web?.configuration.userContentController.removeScriptMessageHandler(forName: "rgh")
    }
}

/// Avoids a retain cycle between the web view and the screen.
private final class WeakMessageHandler: NSObject, WKScriptMessageHandler {
    weak var target: WKScriptMessageHandler?

    init(_ target: WKScriptMessageHandler) {
        self.target = target
    }

    func userContentController(_ userContentController: WKUserContentController, didReceive message: WKScriptMessage) {
        target?.userContentController(userContentController, didReceive: message)
    }
}
