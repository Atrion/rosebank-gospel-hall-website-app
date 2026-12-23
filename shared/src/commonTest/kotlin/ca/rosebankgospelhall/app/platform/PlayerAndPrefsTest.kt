package ca.rosebankgospelhall.app.platform

import ca.rosebankgospelhall.app.data.Prefs
import ca.rosebankgospelhall.app.ui.formatTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MemoryStore : KeyValueStore {
    val map = HashMap<String, Any>()
    override fun getInt(key: String, default: Int) = map[key] as? Int ?: default
    override fun putInt(key: String, value: Int) { map[key] = value }
    override fun getFloat(key: String, default: Float) = map[key] as? Float ?: default
    override fun putFloat(key: String, value: Float) { map[key] = value }
    override fun getBoolean(key: String, default: Boolean) = map[key] as? Boolean ?: default
    override fun putBoolean(key: String, value: Boolean) { map[key] = value }
    override fun getLong(key: String, default: Long) = map[key] as? Long ?: default
    override fun putLong(key: String, value: Long) { map[key] = value }
    @Suppress("UNCHECKED_CAST")
    override fun getStringSet(key: String) = map[key] as? Set<String> ?: emptySet()
    override fun putStringSet(key: String, value: Set<String>) { map[key] = value }
}

class PlayerAndPrefsTest {
    @Test
    fun speedsCycle() {
        assertEquals(listOf(1.25f, 1.5f, 2f, 1f), generateSequence(1f) { nextSpeed(it) }.drop(1).take(4).toList())
    }

    @Test
    fun timesFormat() {
        assertEquals("1:05", formatTime(65_000))
        assertEquals("1:02:05", formatTime(3_725_000))
        assertEquals("0:00", formatTime(0))
    }

    @Test
    fun prefsRemember() {
        val prefs = Prefs(MemoryStore())
        assertFalse(prefs.notify)
        assertEquals(1f, prefs.textScale)
        prefs.bookmarks = setOf(3, 7)
        prefs.notify = true
        assertEquals(setOf(3, 7), prefs.bookmarks)
        assertTrue(prefs.notify)
    }
}
