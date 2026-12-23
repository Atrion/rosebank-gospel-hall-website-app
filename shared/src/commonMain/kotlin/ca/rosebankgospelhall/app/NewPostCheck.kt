package ca.rosebankgospelhall.app

import ca.rosebankgospelhall.app.data.Post
import ca.rosebankgospelhall.app.data.Prefs
import ca.rosebankgospelhall.app.data.Repository

/**
 * The background new-post check shared by Android and iPhone.
 * Returns the post to announce, or null when there is nothing new (or alerts are off).
 */
object NewPostCheck {
    suspend fun run(repo: Repository, prefs: Prefs): Post? {
        if (!prefs.notify) return null
        return try {
            val newest = repo.latestPost() ?: return null
            val last = prefs.lastSeenMillis
            if (newest.dateMillis > last) prefs.lastSeenMillis = newest.dateMillis
            if (last > 0L && newest.dateMillis > last) newest else null
        } catch (e: Exception) {
            // Try again at the next scheduled check instead of retrying in a tight loop.
            null
        }
    }
}
