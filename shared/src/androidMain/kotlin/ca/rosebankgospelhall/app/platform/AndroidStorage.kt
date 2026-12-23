package ca.rosebankgospelhall.app.platform

import android.content.Context
import java.io.File

/** Settings kept in the same SharedPreferences file as earlier versions ("rgh_prefs"). */
class AndroidKeyValueStore(ctx: Context) : KeyValueStore {
    private val sp = ctx.applicationContext.getSharedPreferences("rgh_prefs", Context.MODE_PRIVATE)

    override fun getInt(key: String, default: Int) = sp.getInt(key, default)
    override fun putInt(key: String, value: Int) = sp.edit().putInt(key, value).apply()
    override fun getFloat(key: String, default: Float) = sp.getFloat(key, default)
    override fun putFloat(key: String, value: Float) = sp.edit().putFloat(key, value).apply()
    override fun getBoolean(key: String, default: Boolean) = sp.getBoolean(key, default)
    override fun putBoolean(key: String, value: Boolean) = sp.edit().putBoolean(key, value).apply()
    override fun getLong(key: String, default: Long) = sp.getLong(key, default)
    override fun putLong(key: String, value: Long) = sp.edit().putLong(key, value).apply()
    override fun getStringSet(key: String): Set<String> = sp.getStringSet(key, emptySet())?.toSet() ?: emptySet()
    override fun putStringSet(key: String, value: Set<String>) = sp.edit().putStringSet(key, value).apply()
}

/** Files kept in the app's private files folder, as in earlier versions. */
class AndroidTextFileStore(ctx: Context) : TextFileStore {
    private val dir = ctx.applicationContext.filesDir

    override fun read(name: String): String? = File(dir, name).takeIf { it.exists() }?.readText()

    override fun write(name: String, text: String) = File(dir, name).writeText(text)

    override fun ageMs(name: String): Long {
        val f = File(dir, name)
        return if (f.exists()) System.currentTimeMillis() - f.lastModified() else Long.MAX_VALUE
    }
}
