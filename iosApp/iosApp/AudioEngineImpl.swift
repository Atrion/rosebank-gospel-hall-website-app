import AVFoundation
import MediaPlayer
import UIKit
import Shared

/// Plays audio messages with the system player. Keeps playing in the background and
/// shows the message on the lock screen and in Control Center, like the Android app's
/// media notification.
final class AudioEngineImpl: NSObject, AudioEngine {
    private var player: AVPlayer?
    private var listener: AudioEngineListener?
    private var statusObservation: NSKeyValueObservation?
    private var endObserver: NSObjectProtocol?
    private var interruptionObserver: NSObjectProtocol?
    private var rate: Float = 1
    private var info: [String: Any] = [:]

    override init() {
        super.init()
        setUpRemoteCommands()
        interruptionObserver = NotificationCenter.default.addObserver(
            forName: AVAudioSession.interruptionNotification, object: nil, queue: .main
        ) { [weak self] _ in
            self?.stateChanged()
        }
    }

    func setListener(listener: AudioEngineListener?) {
        self.listener = listener
    }

    func load(url: String, title: String, artist: String, artworkUrl: String?, rate: Float) {
        guard let address = URL(string: url) else { return }
        stop()
        let session = AVAudioSession.sharedInstance()
        try? session.setCategory(.playback, mode: .spokenAudio)
        try? session.setActive(true)

        let item = AVPlayerItem(url: address)
        let p = AVPlayer(playerItem: item)
        player = p
        self.rate = rate
        statusObservation = p.observe(\.timeControlStatus, options: [.new]) { [weak self] _, _ in
            DispatchQueue.main.async { self?.stateChanged() }
        }
        endObserver = NotificationCenter.default.addObserver(
            forName: .AVPlayerItemDidPlayToEndTime, object: item, queue: .main
        ) { [weak self] _ in
            self?.player?.pause()
            self?.stateChanged()
        }
        info = [
            MPMediaItemPropertyTitle: title,
            MPMediaItemPropertyArtist: artist,
            MPNowPlayingInfoPropertyMediaType: MPNowPlayingInfoMediaType.audio.rawValue,
        ]
        loadArtwork(artworkUrl)
        play()
    }

    func play() {
        guard let p = player else { return }
        if let item = p.currentItem, item.duration.isNumeric, item.currentTime() >= item.duration {
            p.seek(to: .zero)
        }
        p.play()
        p.rate = rate
        stateChanged()
    }

    func pause() {
        player?.pause()
        stateChanged()
    }

    func stop() {
        player?.pause()
        statusObservation?.invalidate()
        statusObservation = nil
        if let o = endObserver { NotificationCenter.default.removeObserver(o) }
        endObserver = nil
        player = nil
        info = [:]
        MPNowPlayingInfoCenter.default().nowPlayingInfo = nil
        try? AVAudioSession.sharedInstance().setActive(false, options: .notifyOthersOnDeactivation)
    }

    func seek(seconds: Double) {
        guard let p = player else { return }
        p.seek(to: CMTime(seconds: max(0, seconds), preferredTimescale: 600)) { [weak self] _ in
            DispatchQueue.main.async { self?.stateChanged() }
        }
    }

    func setRate(rate: Float) {
        self.rate = rate
        if isPlaying() { player?.rate = rate }
        updateNowPlaying()
    }

    func isPlaying() -> Bool {
        guard let p = player else { return false }
        return p.timeControlStatus != .paused
    }

    func positionSeconds() -> Double {
        let t = player?.currentTime().seconds ?? 0
        return t.isFinite ? t : 0
    }

    func durationSeconds() -> Double {
        let d = player?.currentItem?.duration.seconds ?? 0
        return d.isFinite ? d : 0
    }

    private func stateChanged() {
        updateNowPlaying()
        listener?.onStateChanged()
    }

    private func updateNowPlaying() {
        guard player != nil else { return }
        info[MPNowPlayingInfoPropertyElapsedPlaybackTime] = positionSeconds()
        let d = durationSeconds()
        if d > 0 { info[MPMediaItemPropertyPlaybackDuration] = d }
        info[MPNowPlayingInfoPropertyPlaybackRate] = isPlaying() ? Double(rate) : 0.0
        info[MPNowPlayingInfoPropertyDefaultPlaybackRate] = Double(rate)
        MPNowPlayingInfoCenter.default().nowPlayingInfo = info
    }

    private func loadArtwork(_ address: String?) {
        guard let address = address, let u = URL(string: address), u.scheme == "https" else { return }
        URLSession.shared.dataTask(with: u) { [weak self] data, _, _ in
            guard let data = data, let image = UIImage(data: data) else { return }
            DispatchQueue.main.async {
                guard let self = self, self.player != nil else { return }
                self.info[MPMediaItemPropertyArtwork] = MPMediaItemArtwork(boundsSize: image.size) { _ in image }
                self.updateNowPlaying()
            }
        }.resume()
    }

    // Lock screen, Control Center, headphone and car controls.
    private func setUpRemoteCommands() {
        let c = MPRemoteCommandCenter.shared()
        c.playCommand.addTarget { [weak self] _ in
            guard let self = self, self.player != nil else { return .noActionableNowPlayingItem }
            self.play()
            return .success
        }
        c.pauseCommand.addTarget { [weak self] _ in
            guard let self = self, self.player != nil else { return .noActionableNowPlayingItem }
            self.pause()
            return .success
        }
        c.togglePlayPauseCommand.addTarget { [weak self] _ in
            guard let self = self, self.player != nil else { return .noActionableNowPlayingItem }
            if self.isPlaying() { self.pause() } else { self.play() }
            return .success
        }
        c.skipForwardCommand.preferredIntervals = [30]
        c.skipForwardCommand.addTarget { [weak self] _ in
            guard let self = self, self.player != nil else { return .noActionableNowPlayingItem }
            self.seek(seconds: self.positionSeconds() + 30)
            return .success
        }
        c.skipBackwardCommand.preferredIntervals = [10]
        c.skipBackwardCommand.addTarget { [weak self] _ in
            guard let self = self, self.player != nil else { return .noActionableNowPlayingItem }
            self.seek(seconds: self.positionSeconds() - 10)
            return .success
        }
        c.changePlaybackPositionCommand.addTarget { [weak self] event in
            guard let self = self, self.player != nil,
                  let e = event as? MPChangePlaybackPositionCommandEvent else { return .commandFailed }
            self.seek(seconds: e.positionTime)
            return .success
        }
    }
}
