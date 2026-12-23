package ca.rosebankgospelhall.app.ios

import ca.rosebankgospelhall.app.platform.KeyValueStore
import ca.rosebankgospelhall.app.platform.TextFileStore
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSDate
import platform.Foundation.NSFileManager
import platform.Foundation.NSFileModificationDate
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSString
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.NSUserDefaults
import platform.Foundation.NSUserDomainMask
import platform.Foundation.create
import platform.Foundation.stringWithContentsOfFile
import platform.Foundation.timeIntervalSinceNow
import platform.Foundation.writeToFile

/** Settings kept in the app's UserDefaults. */
class IosKeyValueStore : KeyValueStore {
    private val d = NSUserDefaults.standardUserDefaults

    private fun has(key: String) = d.objectForKey(key) != null

    override fun getInt(key: String, default: Int) = if (has(key)) d.integerForKey(key).toInt() else default
    override fun putInt(key: String, value: Int) = d.setInteger(value.toLong(), forKey = key)
    override fun getFloat(key: String, default: Float) = if (has(key)) d.floatForKey(key) else default
    override fun putFloat(key: String, value: Float) = d.setFloat(value, forKey = key)
    override fun getBoolean(key: String, default: Boolean) = if (has(key)) d.boolForKey(key) else default
    override fun putBoolean(key: String, value: Boolean) = d.setBool(value, forKey = key)
    override fun getLong(key: String, default: Long) = if (has(key)) d.integerForKey(key) else default
    override fun putLong(key: String, value: Long) = d.setInteger(value, forKey = key)

    // Saved as one comma-separated string, for example "12,40,57".
    override fun getStringSet(key: String): Set<String> =
        d.stringForKey(key)?.split(',')?.filter { it.isNotBlank() }?.toSet() ?: emptySet()

    override fun putStringSet(key: String, value: Set<String>) = d.setObject(value.joinToString(","), forKey = key)
}

/** Files kept in the app's Application Support folder, which the system does not clear. */
@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
class IosTextFileStore : TextFileStore {
    private val dir: String by lazy {
        val base = NSSearchPathForDirectoriesInDomains(NSApplicationSupportDirectory, NSUserDomainMask, true)
            .firstOrNull() as? String ?: NSTemporaryDirectory()
        val folder = "$base/RosebankData"
        NSFileManager.defaultManager.createDirectoryAtPath(
            folder, withIntermediateDirectories = true, attributes = null, error = null,
        )
        folder
    }

    private fun path(name: String) = "$dir/$name"

    override fun read(name: String): String? =
        NSString.stringWithContentsOfFile(path(name), encoding = NSUTF8StringEncoding, error = null)

    override fun write(name: String, text: String) {
        NSString.create(string = text).writeToFile(path(name), atomically = true, encoding = NSUTF8StringEncoding, error = null)
    }

    override fun ageMs(name: String): Long {
        val attrs = NSFileManager.defaultManager.attributesOfItemAtPath(path(name), error = null) ?: return Long.MAX_VALUE
        val modified = attrs[NSFileModificationDate] as? NSDate ?: return Long.MAX_VALUE
        return (-modified.timeIntervalSinceNow * 1000.0).toLong().coerceAtLeast(0L)
    }
}
