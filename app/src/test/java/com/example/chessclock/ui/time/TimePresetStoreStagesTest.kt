package com.example.chessclock.ui.time

import android.content.SharedPreferences
import com.example.chessclock.data.model.IncrementType
import com.example.chessclock.data.model.TimePreset
import com.example.chessclock.data.model.TimeStage
import org.junit.Assert.*
import org.junit.Test
import java.util.concurrent.ConcurrentHashMap
import java.util.UUID

class TimePresetStoreStagesTest {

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
    fun legacyArrayUpgradesToShared() {
        val prefs = InMemorySharedPrefs()
        val legacyJson = """[
            {"id":"L1","name":"5|0","minutes":5,"incrementSeconds":0}
        ]""".trimIndent()
        prefs.edit().putString("presets", legacyJson).commit()
        val store = TimePresetStore(prefs)
        val loaded = store.loadPresets()
        assertEquals(1, loaded.size)
        val p = loaded[0]
        assertFalse(p.advanced)
        assertNotNull(p.sharedStages)
        assertEquals(1, p.sharedStages!!.size)
        val st = p.sharedStages!![0]
        assertNull(st.moves)
        assertEquals(5, st.baseMinutes)
        assertEquals(0, st.incrementSeconds)
    }

    @Test
    fun saveLoadSimpleSharedStages() {
        val prefs = InMemorySharedPrefs()
        val store = TimePresetStore(prefs)
        val shared = listOf(
            TimeStage(id=UUID.randomUUID().toString(), moves=40, baseMinutes=5, baseSeconds=0, incrementType=IncrementType.FISCHER, incrementSeconds=3),
            TimeStage(id=UUID.randomUUID().toString(), moves=null, baseMinutes=5, baseSeconds=0, incrementType=IncrementType.FISCHER, incrementSeconds=3)
        )
        val preset = TimePreset(name="Custom", minutes=5, incrementSeconds=3, advanced=false, sharedStages=shared)
        store.savePresets(listOf(preset))
        val loaded = store.loadPresets()
        assertEquals(1, loaded.size)
        val p = loaded[0]
        assertFalse(p.advanced)
        assertNotNull(p.sharedStages)
        assertEquals(2, p.sharedStages!!.size)
        assertTrue(p.stagesA == null && p.stagesB == null)
    }

    @Test
    fun saveLoadAdvancedStages() {
        val prefs = InMemorySharedPrefs()
        val store = TimePresetStore(prefs)
        val a = listOf(
            TimeStage(id=UUID.randomUUID().toString(), moves=30, baseMinutes=10, baseSeconds=0, incrementType=IncrementType.FISCHER, incrementSeconds=5),
            TimeStage(id=UUID.randomUUID().toString(), moves=null, baseMinutes=10, baseSeconds=0, incrementType=IncrementType.FISCHER, incrementSeconds=5)
        )
        val b = listOf(
            TimeStage(id=UUID.randomUUID().toString(), moves=50, baseMinutes=10, baseSeconds=0, incrementType=IncrementType.BRONSTEIN, incrementSeconds=4),
            TimeStage(id=UUID.randomUUID().toString(), moves=null, baseMinutes=10, baseSeconds=0, incrementType=IncrementType.BRONSTEIN, incrementSeconds=4)
        )
        val preset = TimePreset(name="Adv", minutes=10, incrementSeconds=5, advanced=true, sharedStages=null, stagesA=a, stagesB=b)
        store.savePresets(listOf(preset))
        val loaded = store.loadPresets()
        assertEquals(1, loaded.size)
        val p = loaded[0]
        assertTrue(p.advanced)
        assertNull(p.sharedStages)
        assertEquals(2, p.stagesA!!.size)
        assertEquals(2, p.stagesB!!.size)
        assertEquals(30, p.stagesA!![0].moves)
        assertEquals(50, p.stagesB!![0].moves)
    }
}
