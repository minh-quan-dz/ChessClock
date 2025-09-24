package com.example.chessclock.ui.time

import android.content.SharedPreferences
import com.example.chessclock.data.model.IncrementType
import com.example.chessclock.data.model.TimePreset
import com.example.chessclock.data.model.TimeStage
import org.junit.Assert.*
import org.junit.Test
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

class TimePresetSameAsPlayerOneTest {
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

    @Test
    fun saveLoadSameAsPlayerOneFalse() {
        val prefs = InMemorySharedPrefs()
        val store = TimePresetStore(prefs)
        val aStages = listOf(
            TimeStage(id=UUID.randomUUID().toString(), moves=40, baseMinutes=5, baseSeconds=0, incrementType=IncrementType.FISCHER, incrementSeconds=3),
            TimeStage(id=UUID.randomUUID().toString(), moves=null, baseMinutes=5, baseSeconds=0, incrementType=IncrementType.FISCHER, incrementSeconds=3)
        )
        val bStages = listOf(
            TimeStage(id=UUID.randomUUID().toString(), moves=50, baseMinutes=5, baseSeconds=0, incrementType=IncrementType.FISCHER, incrementSeconds=3),
            TimeStage(id=UUID.randomUUID().toString(), moves=null, baseMinutes=5, baseSeconds=0, incrementType=IncrementType.FISCHER, incrementSeconds=3)
        )
        val preset = TimePreset(
            name="AdvDiff",
            minutes=5,
            incrementSeconds=3,
            advanced=true,
            sameAsPlayerOne=false,
            stagesA=aStages,
            stagesB=bStages
        )
        store.savePresets(listOf(preset))
        val loaded = store.loadPresets()
        assertEquals(1, loaded.size)
        val p = loaded[0]
        assertTrue(p.advanced)
        assertFalse(p.sameAsPlayerOne)
        assertNotNull(p.stagesA)
        assertNotNull(p.stagesB)
        assertEquals(2, p.stagesA!!.size)
        assertEquals(2, p.stagesB!!.size)
    }

    @Test
    fun legacyDefaultSameAsPlayerOneTrue() {
        val prefs = InMemorySharedPrefs()
        val legacyJson = """[
            {"id":"LEG","name":"3|0","minutes":3,"incrementSeconds":0,"advanced":false}
        ]""".trimIndent()
        prefs.edit().putString("presets", legacyJson).commit()
        val store = TimePresetStore(prefs)
        val loaded = store.loadPresets()
        assertEquals(1, loaded.size)
        val p = loaded[0]
        // Absent flag should default to true
        assertTrue(p.sameAsPlayerOne)
        assertFalse(p.advanced)
    }
}

