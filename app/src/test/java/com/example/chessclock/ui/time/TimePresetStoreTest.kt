package com.example.chessclock.ui.time

import android.content.SharedPreferences
import android.test.mock.MockContext
import com.example.chessclock.data.model.TimePreset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.ConcurrentHashMap

/**
 * Unit tests for TimePresetStore advanced flag persistence.
 */
class TimePresetStoreTest {

    private class InMemorySharedPrefs : SharedPreferences {
        private val data = ConcurrentHashMap<String, String?>()
        private val listeners = mutableSetOf<SharedPreferences.OnSharedPreferenceChangeListener>()
        override fun getAll(): MutableMap<String, *> = data
        override fun getString(key: String?, defValue: String?): String? = data[key] ?: defValue
        override fun getStringSet(key: String?, defValues: MutableSet<String>?): MutableSet<String>? = throw UnsupportedOperationException()
        override fun getInt(key: String?, defValue: Int): Int = getString(key, null)?.toIntOrNull() ?: defValue
        override fun getLong(key: String?, defValue: Long): Long = getString(key, null)?.toLongOrNull() ?: defValue
        override fun getFloat(key: String?, defValue: Float): Float = getString(key, null)?.toFloatOrNull() ?: defValue
        override fun getBoolean(key: String?, defValue: Boolean): Boolean = getString(key, null)?.toBooleanStrictOrNull() ?: defValue
        override fun contains(key: String?): Boolean = data.containsKey(key)
        override fun edit(): SharedPreferences.Editor = Editor()
        override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) { listener?.let { listeners.add(it) } }
        override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) { listener?.let { listeners.remove(it) } }
        inner class Editor : SharedPreferences.Editor {
            private val pending = mutableMapOf<String, String?>()
            override fun putString(key: String?, value: String?): SharedPreferences.Editor { if (key!=null) pending[key] = value; return this }
            override fun putStringSet(key: String?, values: MutableSet<String>?): SharedPreferences.Editor = throw UnsupportedOperationException()
            override fun putInt(key: String?, value: Int): SharedPreferences.Editor = putString(key, value.toString())
            override fun putLong(key: String?, value: Long): SharedPreferences.Editor = putString(key, value.toString())
            override fun putFloat(key: String?, value: Float): SharedPreferences.Editor = putString(key, value.toString())
            override fun putBoolean(key: String?, value: Boolean): SharedPreferences.Editor = putString(key, value.toString())
            override fun remove(key: String?): SharedPreferences.Editor { if (key!=null) pending[key] = null; return this }
            override fun clear(): SharedPreferences.Editor { data.keys.forEach { pending[it] = null }; return this }
            override fun commit(): Boolean { apply(); return true }
            override fun apply() {
                pending.forEach { (k,v) -> if (v==null) data.remove(k) else data[k]=v }
                pending.clear()
                listeners.forEach { l -> l.onSharedPreferenceChanged(this@InMemorySharedPrefs, null) }
            }
        }
    }

    private class TestContext : MockContext() {
        private val prefs = InMemorySharedPrefs()
        override fun getSharedPreferences(name: String?, mode: Int): SharedPreferences = prefs
    }

    @Test
    fun saveLoadAdvancedFlag() {
        val ctx = TestContext()
        val store = TimePresetStore(ctx)
        val list = listOf(
            TimePreset(name="Basic", minutes=5, incrementSeconds=0, advanced=false),
            TimePreset(name="Adv", minutes=3, incrementSeconds=2, advanced=true)
        )
        store.savePresets(list)
        val loaded = store.loadPresets()
        assertEquals(2, loaded.size)
        val basic = loaded.first { it.name == "Basic" }
        val adv = loaded.first { it.name == "Adv" }
        assertFalse(basic.advanced)
        assertTrue(adv.advanced)
    }

    @Test
    fun loadLegacyWithoutAdvancedDefaultsFalse() {
        val ctx = TestContext()
        // Manually inject legacy JSON without advanced
        val legacyJson = """[
            {"id":"1","name":"Legacy","minutes":10,"incrementSeconds":0}
        ]""".trimIndent()
        val prefs = ctx.getSharedPreferences("time_presets", 0)
        prefs.edit().putString("presets", legacyJson).commit()
        val store = TimePresetStore(ctx)
        val loaded = store.loadPresets()
        assertEquals(1, loaded.size)
        val legacy = loaded[0]
        assertEquals("Legacy", legacy.name)
        assertFalse(legacy.advanced) // should default to false
    }
}

