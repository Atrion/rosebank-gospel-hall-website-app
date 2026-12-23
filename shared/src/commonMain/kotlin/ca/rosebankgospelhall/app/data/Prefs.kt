package ca.rosebankgospelhall.app.data

import ca.rosebankgospelhall.app.platform.KeyValueStore

// The keys are the same as in earlier versions, so settings and saved posts carry over on Android.
class Prefs(private val sp: KeyValueStore) {
    var themeMode: Int
        get() = sp.getInt("theme", 0)
        set(v) = sp.putInt("theme", v)

    var textScale: Float
        get() = sp.getFloat("text_scale", 1f)
        set(v) = sp.putFloat("text_scale", v)

    var notify: Boolean
        get() = sp.getBoolean("notify", false)
        set(v) = sp.putBoolean("notify", v)

    var promptDismissed: Boolean
        get() = sp.getBoolean("prompt_dismissed", false)
        set(v) = sp.putBoolean("prompt_dismissed", v)

    var welcomeDismissed: Boolean
        get() = sp.getBoolean("welcome_dismissed", false)
        set(v) = sp.putBoolean("welcome_dismissed", v)

    var lastSeenMillis: Long
        get() = sp.getLong("last_seen", 0L)
        set(v) = sp.putLong("last_seen", v)

    var bookmarks: Set<Int>
        get() = sp.getStringSet("bookmarks").mapNotNull { it.toIntOrNull() }.toSet()
        set(v) = sp.putStringSet("bookmarks", v.map { it.toString() }.toSet())
}
