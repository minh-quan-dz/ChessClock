package com.example.chessclock.ui.time

import android.content.Context
import android.content.SharedPreferences
import com.example.chessclock.data.model.TimePreset
import com.example.chessclock.data.model.TimeStage
import com.example.chessclock.data.model.IncrementType
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.util.UUID
import android.util.Log
import org.json.JSONArray
import org.json.JSONObject
import kotlin.jvm.JvmName

// Public helper for tests & migration
fun upgradeLegacyPreset(p: TimePreset): TimePreset {
    // If preset already has stage data consistent with its flags, just return.
    val hasStageData = (p.sharedStages != null) || (p.stagesA != null) || (p.stagesB != null)

    // Helper to derive final (minutes, inc) from any existing stage lists when original minutes == 0
    fun deriveFromStages(): Pair<Int, Int> {
        val lastStage = p.sharedStages?.lastOrNull()
            ?: p.stagesA?.lastOrNull()
            ?: p.stagesB?.lastOrNull()
        if (lastStage == null) return p.minutes to p.incrementSeconds
        val inc = when (lastStage.incrementType) {
            IncrementType.FISCHER, IncrementType.BRONSTEIN, IncrementType.DELAY -> lastStage.incrementSeconds
            else -> 0
        }
        return (if (p.minutes > 0) p.minutes else lastStage.baseMinutes) to (if (p.incrementSeconds > 0) p.incrementSeconds else inc)
    }

    // Build a synthetic single stage from primitive fields / stage data
    fun synthesizeSingleStage(): TimeStage {
        val (mins, inc) = deriveFromStages()
        return TimeStage(
            id = java.util.UUID.randomUUID().toString(),
            moves = null,
            baseMinutes = mins,
            baseSeconds = 0,
            incrementType = if (inc > 0) IncrementType.FISCHER else IncrementType.NONE,
            incrementSeconds = inc
        )
    }

    if (!hasStageData) {
        val singleStage = synthesizeSingleStage()
        return p.copy(
            advanced = false,
            sharedStages = listOf(singleStage),
            stagesA = null,
            stagesB = null
        )
    }

    // Only downgrade advanced -> simple if required stage list is actually missing.
    // Valid cases:
    //  - advanced && sameAsPlayerOne: only stagesA required
    //  - advanced && !sameAsPlayerOne: both stagesA and stagesB required
    val needsDowngrade = p.advanced && (
        (p.sameAsPlayerOne && p.stagesA == null) ||
            (!p.sameAsPlayerOne && (p.stagesA == null || p.stagesB == null))
        )

    return if (needsDowngrade) {
        // Try to reuse any existing list (shared -> stagesA) when downgrading
        val existing = p.sharedStages ?: p.stagesA ?: p.stagesB
        val list = if (!existing.isNullOrEmpty()) existing else listOf(synthesizeSingleStage())
        p.copy(
            advanced = false,
            sharedStages = list,
            stagesA = null,
            stagesB = null
        )
    } else p
}

class TimePresetStore {
    companion object {
        private const val PREFS_NAME = "presets" // UNIFY this across app
        private const val KEY_PRESETS = "presets" // existing list key left as-is
        private const val MAX_PRESETS = 10
        private const val CUSTOM_KEY_PREFIX = "custom_config_"
        private const val KEY_ACTIVE_ID = "active_preset_id"
        private const val KEY_ACTIVE_INDEX = "active_preset_index"
        private const val KEY_ORDER = "preset_order"
    }

    // Replaced sharedPreferences with unified sp reference
    private val sp: SharedPreferences
    private val gson = Gson()
    private val appContext: Context?

    constructor(context: Context) {
        appContext = context.applicationContext
        sp = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }
    constructor(prefs: SharedPreferences) {
        sp = prefs
        appContext = null
    }

    fun debugDumpAll(): String {
        val ctx = appContext ?: return "<no-context>"
        val spLocal = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val map = spLocal.all
        return buildString {
            append("PREFS_NAME=").append(PREFS_NAME).append('\n')
            for ((k,v) in map) append(k).append('=').append(v).append('\n')
        }
    }

    fun loadPresets(): List<TimePreset> {
        val json = sp.getString(KEY_PRESETS, null)
        if (json.isNullOrEmpty()) {
            val defaults = defaultPresets()
            savePresets(defaults)
            return defaults
        }
        val type = object : TypeToken<List<TimePreset>>() {}.type
        val raw = runCatching { gson.fromJson<List<TimePreset>>(json, type) }.getOrElse { emptyList() }
        return raw.map { upgradeLegacyPreset(it) }
    }

    // Provide 7 default presets as requested (each with a single shared stage)
    private fun defaultPresets(): List<TimePreset> {
        val pairs = listOf(
            1 to 0,   // 1 min
            1 to 1,   // 1|1
            2 to 2,   // 2|2
            3 to 2,   // 3|2
            5 to 0,   // 5 min
            5 to 5,   // 5|5
            10 to 0   // 10 min
        )
        return pairs.map { (m, inc) ->
            val stage = TimeStage(
                id = UUID.randomUUID().toString(),
                moves = null,
                baseMinutes = m,
                baseSeconds = 0,
                incrementType = if (inc > 0) IncrementType.FISCHER else IncrementType.NONE,
                incrementSeconds = inc
            )
            TimePreset(name = "$m|$inc", minutes = m, incrementSeconds = inc, sharedStages = listOf(stage))
        }
    }

    fun savePresets(presets: List<TimePreset>) {
        sp.edit().putString(KEY_PRESETS, gson.toJson(presets)).apply()
        updateOrder(presets)
    }

    fun upsertPreset(newPreset: TimePreset): List<TimePreset> {
        val presets = loadPresets().toMutableList()
        presets.removeAll { it.minutes == newPreset.minutes && it.incrementSeconds == newPreset.incrementSeconds && it.name == newPreset.name }
        presets.add(0, newPreset)
        if (presets.size > MAX_PRESETS) presets.removeAt(presets.lastIndex)
        savePresets(presets)
        return presets
    }

    fun deleteIndices(indices: Set<Int>) {
        if (indices.isEmpty()) return
        val list = loadPresets().toMutableList()
        val sorted = indices.filter { it in list.indices }.sortedDescending()
        sorted.forEach { list.removeAt(it) }
        savePresets(list)
    }

    fun restoreDefaults() { savePresets(defaultPresets()) }

    // -----------------------------
    // Custom single-config persistence (new API)
    // -----------------------------

    fun saveCustomConfig(index: Int, p: TimePreset) {
        Log.d("PRESET", "save: idx=$index id=${p.id} adv=${p.advanced} sameAs=${p.sameAsPlayerOne} shared=${p.sharedStages?.size} A=${p.stagesA?.size} B=${p.stagesB?.size}")
        val obj = JSONObject()
        obj.put("advanced", p.advanced)
        obj.put("sameAsPlayerOne", p.sameAsPlayerOne)
        val sharedArray = if (!p.advanced) encodeStageArray(p.sharedStages) else null
        val arrayA = if (p.advanced) encodeStageArray(p.stagesA) else null
        val arrayB = if (p.advanced && !p.sameAsPlayerOne) encodeStageArray(p.stagesB) else null
        obj.put("shared", sharedArray)
        obj.put("A", arrayA)
        obj.put("B", arrayB)
        sp.edit().putString(CUSTOM_KEY_PREFIX + index, obj.toString()).apply()
        // legacy log kept for backward diff context (optional)
        // Log.d("PRESET", "save id=${p.id} adv=${p.advanced} sameAs=${p.sameAsPlayerOne} shared=${p.sharedStages?.size} A=${p.stagesA?.size} B=${p.stagesB?.size}")
    }

    fun loadCustomConfig(index: Int): TimePreset? {
        val raw = sp.getString(CUSTOM_KEY_PREFIX + index, null) ?: run {
            Log.d("PRESET", "load: idx=$index id=null adv=null sameAs=null shared=null A=null B=null")
            return null
        }
        val result: TimePreset? = if (raw.trim().startsWith("[")) {
            val arr = JSONArray(raw)
            val shared = decodeStageArray(arr)
            synthesizePreset(advanced = false, sameAs = true, shared = shared, a = null, b = null)
        } else {
            try {
                val obj = JSONObject(raw)
                val advanced = obj.optBoolean("advanced", false)
                val sameAs = obj.optBoolean("sameAsPlayerOne", true)
                val sharedArr = obj.optJSONArray("shared")
                val aArr = obj.optJSONArray("A")
                val bArr = obj.optJSONArray("B")
                val shared = if (!advanced) decodeStageArray(sharedArr) else null
                val a = if (advanced) decodeStageArray(aArr) else null
                val b = if (advanced && !sameAs) decodeStageArray(bArr) else null
                synthesizePreset(advanced, sameAs, shared, a, b)
            } catch (e: Exception) {
                null
            }
        }
        Log.d(
            "PRESET",
            "load: idx=$index id=${result?.id} adv=${result?.advanced} sameAs=${result?.sameAsPlayerOne} shared=${result?.sharedStages?.size} A=${result?.stagesA?.size} B=${result?.stagesB?.size}"
        )
        return result
    }

    fun dumpPresetRaw(index: Int): String {
        // Returns exact raw string stored for this custom config index, or "null" if absent.
        return sp.getString(CUSTOM_KEY_PREFIX + index, null) ?: "null"
    }

    // New API additions
    private var cachedActiveId: String? = null
    fun setActivePresetId(id: String) {
        cachedActiveId = id
        sp.edit().putString(KEY_ACTIVE_ID, id).commit() // synchronous
        Log.d("PRESET", "setActive id=" + id + " index=" + findIndexById(id))
    }
    fun getActivePresetId(): String? {
        val c = cachedActiveId
        if (c != null) return c
        val loaded = sp.getString(KEY_ACTIVE_ID, null)
        cachedActiveId = loaded
        return loaded
    }

    fun setActivePresetIndex(index: Int) { sp.edit().putInt(KEY_ACTIVE_INDEX, index).apply() }
    fun getActivePresetIndex(): Int = sp.getInt(KEY_ACTIVE_INDEX, -1)

    fun dumpPresetRawById(id: String): String {
        val arrStr = sp.getString(KEY_PRESETS, null) ?: return "null"
        return try {
            val arr = JSONArray(arrStr)
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                if (obj.optString("id") == id) return obj.toString()
            }
            "null"
        } catch (e: Exception) { "null" }
    }

    fun dumpPresetRawByIndex(index: Int): String {
        // Resolve stable id via KEY_ORDER then delegate to dumpPresetRawById for exact JSON.
        if (index < 0) return "null"
        val orderRaw = sp.getString(KEY_ORDER, null)
        if (!orderRaw.isNullOrEmpty()) {
            try {
                val arrOrder = JSONArray(orderRaw)
                if (index in 0 until arrOrder.length()) {
                    val id = arrOrder.optString(index, null)
                    if (!id.isNullOrEmpty()) return dumpPresetRawById(id)
                }
            } catch (_: Exception) { /* fallback below */ }
        }
        // Fallback: direct array index (legacy behavior)
        val arrStr = sp.getString(KEY_PRESETS, null) ?: return "null"
        return try {
            val arr = JSONArray(arrStr)
            if (index !in 0 until arr.length()) "null" else arr.getJSONObject(index).toString()
        } catch (e: Exception) { "null" }
    }

    fun findIndexById(id: String): Int? {
        val orderRaw = sp.getString(KEY_ORDER, null)
        // Prefer KEY_ORDER for stable mapping
        if (!orderRaw.isNullOrEmpty()) {
            try {
                val arr = JSONArray(orderRaw)
                for (i in 0 until arr.length()) if (arr.optString(i) == id) return i
            } catch (_: Exception) { /* fall back */ }
        }
        // Fallback: derive from presets array order, then refresh KEY_ORDER
        val arrStr = sp.getString(KEY_PRESETS, null) ?: return null
        return try {
            val arr = JSONArray(arrStr)
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                if (obj.optString("id") == id) {
                    // rebuild order cache if missing
                    if (orderRaw.isNullOrEmpty()) {
                        val presets = loadPresets()
                        updateOrder(presets)
                    }
                    return i
                }
            }
            null
        } catch (e: Exception) { null }
    }

    fun loadByIndex(index: Int): TimePreset? {
        val list = loadPresets()
        return list.getOrNull(index)
    }

    fun loadById(id: String): TimePreset? {
        return loadPresets().firstOrNull { it.id == id }
    }

    private fun encodeStageArray(list: List<TimeStage>?): JSONArray? {
        if (list == null) return null
        val arr = JSONArray()
        list.forEach { st ->
            val o = JSONObject()
            o.put("moves", st.moves?.toLong() ?: JSONObject.NULL)
            val baseMs = st.baseMinutes * 60_000L + st.baseSeconds * 1000L
            o.put("baseMs", baseMs)
            o.put("incMs", st.incrementSeconds * 1000L)
            o.put("type", st.incrementType.name)
            arr.put(o)
        }
        return arr
    }

    private fun decodeStageArray(arr: JSONArray?): List<TimeStage> {
        if (arr == null) return emptyList()
        val out = mutableListOf<TimeStage>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val movesVal = if (o.isNull("moves")) null else o.optLong("moves").toInt()
            val baseMs = o.optLong("baseMs", 0L)
            val baseMinutes = (baseMs / 60000L).toInt()
            val baseSeconds = ((baseMs % 60000L) / 1000L).toInt()
            val incMs = o.optLong("incMs", 0L)
            val incSeconds = (incMs / 1000L).toInt()
            val typeStr = o.optString("type", "NONE")
            val type = runCatching { IncrementType.valueOf(typeStr) }.getOrElse { IncrementType.NONE }
            out += TimeStage(
                id = UUID.randomUUID().toString(),
                moves = movesVal,
                baseMinutes = baseMinutes,
                baseSeconds = baseSeconds,
                incrementType = type,
                incrementSeconds = incSeconds
            )
        }
        return out
    }

    private fun synthesizePreset(
        advanced: Boolean,
        sameAs: Boolean,
        shared: List<TimeStage>?,
        a: List<TimeStage>?,
        b: List<TimeStage>?
    ): TimePreset {
        // Derive minutes/increment from final stage of whichever list is active
        val sourceList = when {
            !advanced -> shared
            advanced && sameAs -> a
            else -> a // minutes from A list regardless
        }
        val finalStage = sourceList?.lastOrNull()
        val minutes = finalStage?.baseMinutes ?: 0
        val incSeconds = when (finalStage?.incrementType) {
            IncrementType.FISCHER, IncrementType.BRONSTEIN, IncrementType.DELAY -> finalStage.incrementSeconds
            else -> 0
        }
        return TimePreset(
            name = "Custom",
            minutes = minutes,
            incrementSeconds = incSeconds,
            advanced = advanced,
            sameAsPlayerOne = sameAs,
            sharedStages = if (!advanced) shared else null,
            stagesA = if (advanced) a else null,
            stagesB = if (advanced && !sameAs) b else null
        )
    }

    // ------------------------------------------------------------
    // Backward-compatible active preset loader (ID first, then index)
    // ------------------------------------------------------------
    private fun loadRawById(id: String): String? {
        val arrStr = sp.getString(KEY_PRESETS, null) ?: return null
        return try {
            val arr = JSONArray(arrStr)
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                if (obj.optString("id") == id) return obj.toString()
            }
            null
        } catch (_: Exception) { null }
    }
    private fun loadRawByIndex(index: Int): String? {
        if (index < 0) return null
        val arrStr = sp.getString(KEY_PRESETS, null) ?: return null
        return try {
            val arr = JSONArray(arrStr)
            if (index !in 0 until arr.length()) null else arr.getJSONObject(index).toString()
        } catch (_: Exception) { null }
    }

    private fun parseStageCompat(obj: JSONObject): TimeStage {
        // New form fields
        val hasNew = obj.has("baseMinutes") || obj.has("baseSeconds") || obj.has("incrementSeconds") || obj.has("incrementType")
        return if (hasNew) {
            val baseMinutes = obj.optInt("baseMinutes", 0)
            val baseSeconds = obj.optInt("baseSeconds", 0).coerceIn(0, 59)
            val incSeconds = obj.optInt("incrementSeconds", 0)
            val incTypeStr = obj.optString("incrementType", "NONE")
            val type = runCatching { IncrementType.valueOf(incTypeStr) }.getOrElse { IncrementType.NONE }
            val movesVal = if (obj.isNull("moves")) null else obj.optInt("moves")
            TimeStage(
                id = UUID.randomUUID().toString(),
                moves = movesVal,
                baseMinutes = baseMinutes,
                baseSeconds = baseSeconds,
                incrementType = type,
                incrementSeconds = incSeconds
            )
        } else {
            // Legacy form
            val movesVal = if (obj.isNull("moves")) null else obj.optInt("moves")
            val baseMs = obj.optLong("baseMs", 0L)
            val incMs = obj.optLong("incMs", 0L)
            val baseMinutes = (baseMs / 60000L).toInt()
            val baseSeconds = ((baseMs % 60000L) / 1000L).toInt().coerceIn(0, 59)
            val incSeconds = (incMs / 1000L).toInt()
            val typeStr = obj.optString("type", "NONE")
            val type = runCatching { IncrementType.valueOf(typeStr) }.getOrElse { IncrementType.NONE }
            TimeStage(
                id = UUID.randomUUID().toString(),
                moves = movesVal,
                baseMinutes = baseMinutes,
                baseSeconds = baseSeconds,
                incrementType = type,
                incrementSeconds = incSeconds
            )
        }
    }

    private fun parseStageArrayCompat(arr: JSONArray?): List<TimeStage>? {
        if (arr == null) return null
        if (arr.length() == 0) return emptyList()
        val out = mutableListOf<TimeStage>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val stage = try { parseStageCompat(o) } catch (_: Exception) { null }
            if (stage != null) out += stage
        }
        return out
    }

    fun loadActivePreset(): TimePreset? {
        val id = getActivePresetId()
        val raw = if (id != null) loadRawById(id) else loadRawByIndex(getActivePresetIndex())
        Log.d("PRESET_RAW", raw ?: "null")
        if (raw == null) return null
        return try {
            val obj = JSONObject(raw)
            // Accept both naming styles (prefer new keys; fallback old)
            var advanced = obj.optBoolean("advanced", false)
            val sameAs = obj.optBoolean("sameAsPlayerOne", true)
            val sharedArr = obj.optJSONArray("shared") ?: obj.optJSONArray("sharedStages")
            val aArr = obj.optJSONArray("A") ?: obj.optJSONArray("stagesA")
            val bArr = obj.optJSONArray("B") ?: obj.optJSONArray("stagesB")
            val shared = parseStageArrayCompat(sharedArr)
            val a = parseStageArrayCompat(aArr)
            val b = parseStageArrayCompat(bArr)

            // Rule: if both A/B null and shared present -> advanced = false
            if ((a == null && b == null) && shared != null) advanced = false

            // Determine minutes & increment from final stage of primary list
            val sourceList = when {
                !advanced -> shared
                advanced && sameAs -> a
                else -> a // derive from A for split
            }
            val lastStage = sourceList?.lastOrNull()
            val minutes = lastStage?.baseMinutes ?: obj.optInt("minutes", 0)
            val incSeconds = when (lastStage?.incrementType) {
                IncrementType.FISCHER, IncrementType.BRONSTEIN, IncrementType.DELAY -> lastStage.incrementSeconds
                else -> obj.optInt("incrementSeconds", 0)
            }
            val name = obj.optString("name", "Custom")
            val presetId = obj.optString("id", UUID.randomUUID().toString())

            // Log immediately after parsing raw structures
            Log.d("START", "parsed advanced=$advanced sameAs=$sameAs counts: shared=${shared?.size} A=${a?.size} B=${b?.size}")

            val preset = TimePreset(
                id = presetId,
                name = name,
                minutes = minutes,
                incrementSeconds = incSeconds,
                advanced = advanced,
                sameAsPlayerOne = sameAs,
                sharedStages = if (!advanced) shared else null,
                stagesA = if (advanced) a else null,
                stagesB = if (advanced && !sameAs) b else null
            )
            preset
        } catch (e: Exception) {
            Log.d("START", "parsed advanced=? sameAs=? counts: shared=null A=null B=null (error=${e.message})")
            null
        }
    }

    private fun updateOrder(presets: List<TimePreset>) {
        val arr = JSONArray()
        presets.forEach { arr.put(it.id) }
        sp.edit().putString(KEY_ORDER, arr.toString()).apply()
    }
}
