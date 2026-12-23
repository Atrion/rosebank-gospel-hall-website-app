package ca.rosebankgospelhall.app.platform

/** Small saved settings (SharedPreferences on Android, UserDefaults on iPhone). */
interface KeyValueStore {
    fun getInt(key: String, default: Int): Int
    fun putInt(key: String, value: Int)
    fun getFloat(key: String, default: Float): Float
    fun putFloat(key: String, value: Float)
    fun getBoolean(key: String, default: Boolean): Boolean
    fun putBoolean(key: String, value: Boolean)
    fun getLong(key: String, default: Long): Long
    fun putLong(key: String, value: Long)
    fun getStringSet(key: String): Set<String>
    fun putStringSet(key: String, value: Set<String>)
}

/** Text files kept in the app's private storage (saved posts and pages for offline use). */
interface TextFileStore {
    fun read(name: String): String?
    fun write(name: String, text: String)

    /** How long ago the file was written, in milliseconds (very large if it does not exist). */
    fun ageMs(name: String): Long
}
