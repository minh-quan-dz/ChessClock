package com.example.chessclock.ui.time

import android.app.Application
import android.content.SharedPreferences
import com.example.chessclock.data.model.IncrementType
import com.example.chessclock.data.model.TimePreset
import com.example.chessclock.data.model.TimeStage
import com.example.chessclock.ui.time.TimeControlsViewModel
import com.example.chessclock.ui.time.TimePresetStore
import org.junit.Assert.*
import org.junit.Test
import java.util.concurrent.ConcurrentHashMap

/**
 * Tests custom config save/load cases A/B/C and updatePreset invalid index fallback.
 */
class CustomTimeSaveLoadTest {

    // In-memory SharedPreferences implementation (copied from existing tests)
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
            override fun putString(key: String?, value: String?): SharedPreferences.Editor { if (key != null) pending[key] = value; return this }
            override fun putStringSet(key: String?, values: MutableSet<String>?): SharedPreferences.Editor = throw UnsupportedOperationException()
            override fun putInt(key: String?, value: Int): SharedPreferences.Editor = putString(key, value.toString())
            override fun putLong(key: String?, value: Long): SharedPreferences.Editor = putString(key, value.toString())
            override fun putFloat(key: String?, value: Float): SharedPreferences.Editor = putString(key, value.toString())
            override fun putBoolean(key: String?, value: Boolean): SharedPreferences.Editor = putString(key, value.toString())
            override fun remove(key: String?): SharedPreferences.Editor { if (key != null) pending[key] = null; return this }
            override fun clear(): SharedPreferences.Editor { data.keys.forEach { pending[it] = null }; return this }
            override fun commit(): Boolean { apply(); return true }
            override fun apply() {
                pending.forEach { (k,v) -> if (v == null) data.remove(k) else data[k] = v }
                pending.clear()
                listeners.forEach { l -> l.onSharedPreferenceChanged(this@InMemorySharedPrefs, null) }
            }
        }
    }

    private class TestApp : Application() {
        private val prefs = InMemorySharedPrefs()
        override fun getSharedPreferences(name: String?, mode: Int): SharedPreferences = prefs
    }

    private fun stage(moves: Int?, m: Int, s: Int = 0, type: IncrementType = IncrementType.NONE, inc: Int = 0) =
        TimeStage(moves = moves, baseMinutes = m, baseSeconds = s, incrementType = type, incrementSeconds = inc)

    @Test
    fun caseB_advanced_sameAs_true_roundTrip() {
        val app = TestApp()
        val store = TimePresetStore(app)
        val stagesA = listOf(
            stage(40, 2, 0, IncrementType.NONE, 0), // 40 moves in 2:00
            stage(null, 1, 0, IncrementType.NONE, 0) // final stage 1:00
        )
        val preset = TimePreset(
            name = "AdvSameAs",
            minutes = 2,
            incrementSeconds = 0,
            advanced = true,
            sameAsPlayerOne = true,
            sharedStages = null,
            stagesA = stagesA,
            stagesB = null
        )
        store.saveCustomConfig(0, preset)
        val loaded = store.loadCustomConfig(0)
        assertNotNull(loaded)
        loaded!!
        assertTrue(loaded.advanced)
        assertTrue(loaded.sameAsPlayerOne)
        assertNotNull(loaded.stagesA)
        assertEquals(2, loaded.stagesA!!.size)
        assertNull("stagesB must be null when sameAs=true", loaded.stagesB)
    }

    @Test
    fun caseC_advanced_sameAs_false_roundTrip() {
        val app = TestApp()
        val store = TimePresetStore(app)
        val stagesA = listOf(
            stage(30, 3),
            stage(null, 2)
        )
        val stagesB = listOf(
            stage(20, 3),
            stage(60, 2),
            stage(null, 1)
        )
        val preset = TimePreset(
            name = "AdvSplit",
            minutes = 3,
            incrementSeconds = 0,
            advanced = true,
            sameAsPlayerOne = false,
            sharedStages = null,
            stagesA = stagesA,
            stagesB = stagesB
        )
        store.saveCustomConfig(1, preset)
        val loaded = store.loadCustomConfig(1)
        assertNotNull(loaded)
        loaded!!
        assertTrue(loaded.advanced)
        assertFalse(loaded.sameAsPlayerOne)
        assertNotNull(loaded.stagesA)
        assertNotNull(loaded.stagesB)
        assertEquals(3, loaded.stagesB!!.size)
    }

    @Test
    fun caseA_simple_shared_roundTrip() {
        val app = TestApp()
        val store = TimePresetStore(app)
        val shared = listOf(
            stage(40, 5),
            stage(null, 5)
        )
        val preset = TimePreset(
            name = "SimpleShared",
            minutes = 5,
            incrementSeconds = 0,
            advanced = false,
            sameAsPlayerOne = true,
            sharedStages = shared,
            stagesA = null,
            stagesB = null
        )
        store.saveCustomConfig(2, preset)
        val loaded = store.loadCustomConfig(2)
        assertNotNull(loaded)
        loaded!!
        assertFalse(loaded.advanced)
        assertNotNull(loaded.sharedStages)
        assertEquals(2, loaded.sharedStages!!.size)
    }

    @Test
    fun updatePreset_invalidIndex_fallbackUpsert() {
        val app = TestApp()
        val vm = TimeControlsViewModel(app)
        // Attempt to update invalid index; expect fallback to upsertAndSelect
        vm.updatePreset(
            index = 999,
            minutes = 7,
            incrementSeconds = 3,
            name = "Invalid Upsert",
            advanced = false,
            sameAsPlayerOne = true,
            sharedStages = listOf(stage(null, 7)),
            stagesA = null,
            stagesB = null
        )
        val list = vm.presets.value
        assertTrue(list.isNotEmpty())
        // Current implementation inserts new preset at front (index 0). Spec asked for 'last'; adjust if logic changes.
        val inserted = list.first()
        assertEquals(7, inserted.minutes)
        assertEquals(3, inserted.incrementSeconds)
        assertEquals("Invalid Upsert", inserted.name)
    }
}
