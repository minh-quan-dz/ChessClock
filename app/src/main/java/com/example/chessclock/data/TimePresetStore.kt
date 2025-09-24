package com.example.chessclock.data

import android.content.Context
import android.content.SharedPreferences
import com.example.chessclock.data.model.TimePreset
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

class TimePresetStore(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val gson = Gson()
    private val listType = object : TypeToken<List<TimePreset>>() {}.type

    fun getPresets(): List<TimePreset> {
        val json = prefs.getString(KEY_TIME_PRESETS, null)
        if (json.isNullOrBlank()) return emptyList()
        return runCatching {
            gson.fromJson<List<TimePreset>>(json, listType)
        }.getOrElse { emptyList() }
    }

    fun savePresets(list: List<TimePreset>) {
        val json = gson.toJson(list)
        prefs.edit().putString(KEY_TIME_PRESETS, json).apply()
    }

    fun upsert(p: TimePreset) {
        val list = getPresets().toMutableList()
        val idx = list.indexOfFirst { it.id == p.id }
        if (idx >= 0) list[idx] = p else list.add(p)
        savePresets(list)
    }

    fun delete(ids: List<String>) {
        if (ids.isEmpty()) return
        val set = ids.toHashSet()
        val list = getPresets().filterNot { it.id in set }
        savePresets(list)
    }

    fun move(from: Int, to: Int) {
        val list = getPresets().toMutableList()
        if (list.isEmpty()) return
        if (from !in list.indices || to !in list.indices) return
        if (from == to) return
        val item = list.removeAt(from)
        val target = if (to <= list.size) to else list.size
        list.add(target, item)
        savePresets(list)
    }

    fun ensureDefaults(reset: Boolean = false) {
        val existing = getPresets()
        if (!reset && existing.isNotEmpty()) return
        val defaults = defaultPresets()
        savePresets(defaults)
    }

    private fun defaultPresets(): List<TimePreset> {
        // seed: 1|0, 1|1, 2|1, 3|0, 3|2, 5|0, 5|5, 10|0, 15|10, 20|0
        val pairs = listOf(
            1 to 0,
            1 to 1,
            2 to 1,
            3 to 0,
            3 to 2,
            5 to 0,
            5 to 5,
            10 to 0,
            15 to 10,
            20 to 0,
        )
        return pairs.map { (m, inc) ->
            TimePreset(
                name = "$m|$inc",
                minutes = m,
                incrementSeconds = inc,
            )
        }
    }

    companion object {
        private const val PREFS_NAME = "chess_prefs"
        private const val KEY_TIME_PRESETS = "time_presets"
    }
}
