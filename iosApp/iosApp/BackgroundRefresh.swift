import BackgroundTasks
import UserNotifications
import Shared

/// The new-post check on iPhone. iOS decides when it runs (usually a few times a day,
/// more often for apps that are opened often), so alerts can arrive later than on Android.
enum BackgroundRefresh {
    static let taskId = "ca.rosebankgospelhall.app.newposts"

    static func register() {
        BGTaskScheduler.shared.register(forTaskWithIdentifier: taskId, using: nil) { task in
            guard let refresh = task as? BGAppRefreshTask else {
                task.setTaskCompleted(success: false)
                return
            }
            handle(refresh)
        }
    }

    static func schedule() {
        let request = BGAppRefreshTaskRequest(identifier: taskId)
        request.earliestBeginDate = Date(timeIntervalSinceNow: 8 * 60 * 60)
        do {
            try BGTaskScheduler.shared.submit(request)
        } catch {
            // Not available in the simulator or when Background App Refresh is off; nothing else to do.
        }
    }

    static func cancel() {
        BGTaskScheduler.shared.cancel(taskRequestWithIdentifier: taskId)
    }

    private static func handle(_ task: BGAppRefreshTask) {
        schedule()
        var finished = false
        func finish(_ success: Bool) {
            if finished { return }
            finished = true
            task.setTaskCompleted(success: success)
        }
        task.expirationHandler = {
            DispatchQueue.main.async { finish(false) }
        }
        DispatchQueue.main.async {
            IosApp.shared.checkForNewPost { info in
                if let info = info { postNotification(info) }
                finish(true)
            }
        }
    }

    private static func postNotification(_ info: NewPostInfo) {
        let content = UNMutableNotificationContent()
        content.title = info.title
        content.body = info.text
        content.sound = .default
        content.userInfo = ["postId": Int(info.postId)]
        let request = UNNotificationRequest(identifier: "post-\(info.postId)", content: content, trigger: nil)
        UNUserNotificationCenter.current().add(request, withCompletionHandler: nil)
    }
}
