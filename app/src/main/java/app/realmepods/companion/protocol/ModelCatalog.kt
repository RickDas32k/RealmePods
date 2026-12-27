package app.realmepods.companion.protocol

import android.content.Context
import org.json.JSONObject

/**
 * Capability definition for a realme / DIZO headset model loaded from `assets/realme_models.json`.
 */
data class RealmeModelProfile(
    val id: String,
    val name: String,
    val statusQueryIds: List<Int>,
    val ancModes: List<AncModeSlot>,
    val eqPresets: List<BuiltInEqPreset>,
    val customEqBands: List<Int>,
    val gestureRows: List<GestureRowSpec>,
    val holdMask: Int,
    val minHoldSelected: Int,
    val sharedHold: Boolean,
    val codecs: List<String>,
    val windMode: Boolean,
    val bassEngine: Boolean,
    val bassBands: Int,
    val voiceBoost: Boolean,
    val autoAnswer: Boolean,
    val findPhone: Boolean,
    val spatialToggle: Boolean,
    val personalAnc: Boolean,
    val volumeEnhancer: Boolean,
    val virtualBass: Boolean,
    val noFind: Boolean,
    val deviceAction: Boolean,
    val seqless: Boolean,
    val confirmed: List<String>
) {
    /** Maps SET slot bit -> [AncMode] for top-level modes & variants. */
    fun slotForMode(mode: AncMode): Int? {
        for (top in ancModes) {
            if (top.mode == mode) return top.slot
            for (v in top.variants) {
                if (v.mode == mode) return v.slot
            }
        }
        return null
    }

    /** Maps a raw bitmask from `0x810C` / push `0x03` to the corresponding [AncMode]. */
    fun modeForMask(rawMask: Int): AncMode? {
        if (rawMask == 0) return null
        val bit = Integer.numberOfTrailingZeros(rawMask)
        // Prefer specific child variant over generic parent when both share a slot bit (e.g. Deep=3, ANC=3).
        for (top in ancModes) {
            for (v in top.variants) {
                if (v.slot == bit) return v.mode
            }
        }
        for (top in ancModes) {
            if (top.slot == bit) return top.mode
        }
        return null
    }

    val topLevelAncModes: List<AncMode>
        get() = ancModes.map { it.mode }

    val ancLevels: List<AncMode>
        get() = ancModes.flatMap { it.variants }.map { it.mode }.filter { it.isAncLevel }

    val hasAnc: Boolean get() = ancModes.isNotEmpty()
    val hasSmartAnc: Boolean get() = slotForMode(AncMode.ANC_SMART) != null
    val hasEq: Boolean get() = eqPresets.isNotEmpty()
    val hasHiRes: Boolean get() = codecs.any { it == "lhdc5" || it == "lhdc" || it == "ldac" } || (0x18 in statusQueryIds)
    val hasDual: Boolean get() = 0x11 in statusQueryIds || "dual" in confirmed
    val hasWearDetection: Boolean get() = 0x04 in statusQueryIds || "wear" in confirmed
    val hasFind: Boolean get() = !noFind
    val hasSpatial: Boolean get() = spatialToggle || 0x1B in statusQueryIds || "spatial" in confirmed
    val hasHearingProfile: Boolean get() = 0x0B in statusQueryIds || "golden" in confirmed

    val holdActions: List<GestureAction>
        get() = listOf(
            GestureAction.NONE,
            GestureAction.ANC_CYCLE,
            GestureAction.VOICE_ASSISTANT,
            GestureAction.GAME_MODE
        ).filter { (holdMask and it.supportBit) != 0 }

    val askFeatureIds: List<Int>
        get() {
            val ids = LinkedHashSet(statusQueryIds)
            if (ids.isEmpty()) ids.addAll(DEFAULT_STATUS_IDS)
            if (windMode) ids.add(FeatureIds.WIND_NOISE)
            if (voiceBoost) ids.add(FeatureIds.VOICE_BOOST)
            if (findPhone) ids.add(FeatureIds.FIND_PHONE)
            if (personalAnc) ids.add(FeatureIds.PERSONAL_ANC)
            if (virtualBass) ids.add(FeatureIds.VIRTUAL_BASS)
            if (bassEngine || bassBands == 3) ids.add(FeatureIds.BASS_WAVE)
            return ids.toList()
        }

    companion object {
        val DEFAULT_STATUS_IDS = listOf(0x05, 0x04, 0x06, 0x09, 0x11, 0x18, 0x1B, 0x1D)
    }
}

data class AncModeSlot(
    val mode: AncMode,
    val slot: Int,
    val variants: List<AncModeSlot> = emptyList()
)

data class GestureRowSpec(
    val type: GestureType,
    val optionsMask: Int
) {
    val allowedActions: List<GestureAction>
        get() = listOf(
            GestureAction.NONE,
            GestureAction.PLAY_PAUSE,
            GestureAction.PREV_TRACK,
            GestureAction.NEXT_TRACK,
            GestureAction.VOLUME_UP,
            GestureAction.VOLUME_DOWN,
            GestureAction.VOICE_ASSISTANT,
            GestureAction.SWITCH_DEVICE,
            GestureAction.GAME_MODE
        ).filter { (optionsMask and it.supportBit) != 0 }
}

object ModelCatalog {
    private val REALME_EQ_NAMES = mapOf(
        101 to ("Nature Balance" to "Balanced signature tuned by realme"),
        102 to ("Bass Boost" to "Punchier sub-bass and warmth"),
        103 to ("Clear Vocals" to "Crisp mids for podcasts and voices"),
        104 to ("Clear Bass" to "Deep low end without muddiness")
    )

    val DEFAULT_CUSTOM_EQ_BANDS = listOf(62, 250, 1000, 4000, 8000, 16000)

    /** Built-in realme Buds Air 6 fallback profile used before connect and in unit tests. */
    val REALME_BUDS_AIR_6 = RealmeModelProfile(
        id = "063412",
        name = "realme Buds Air6",
        statusQueryIds = listOf(0x05, 0x04, 0x06, 0x09, 0x18),
        ancModes = listOf(
            AncModeSlot(
                mode = AncMode.ANC,
                slot = 3,
                variants = listOf(
                    AncModeSlot(AncMode.ANC_SMART, 5),
                    AncModeSlot(AncMode.ANC_DEEP, 3),
                    AncModeSlot(AncMode.ANC_MEDIUM, 4),
                    AncModeSlot(AncMode.ANC_LIGHT, 2)
                )
            ),
            AncModeSlot(AncMode.OFF, 0),
            AncModeSlot(AncMode.TRANSPARENCY, 1)
        ),
        eqPresets = listOf(
            BuiltInEqPreset(101, 0, "Nature Balance", "Balanced signature tuned by realme"),
            BuiltInEqPreset(102, 1, "Bass Boost", "Punchier sub-bass and warmth"),
            BuiltInEqPreset(103, 2, "Clear Vocals", "Crisp mids for podcasts and voices"),
            BuiltInEqPreset(104, 3, "Clear Bass", "Deep low end without muddiness")
        ),
        customEqBands = DEFAULT_CUSTOM_EQ_BANDS,
        gestureRows = listOf(
            GestureRowSpec(GestureType.DOUBLE_TAP, 581),
            GestureRowSpec(GestureType.TRIPLE_TAP, 12921),
            GestureRowSpec(GestureType.PRESS_AND_HOLD, 8833)
        ),
        holdMask = 8833,
        minHoldSelected = 2,
        sharedHold = true,
        codecs = listOf("lhdc5", "aac", "sbc"),
        windMode = true,
        bassEngine = true,
        bassBands = 0,
        voiceBoost = true,
        autoAnswer = true,
        findPhone = true,
        spatialToggle = false,
        personalAnc = false,
        volumeEnhancer = false,
        virtualBass = false,
        noFind = false,
        deviceAction = false,
        seqless = false,
        confirmed = listOf("battery", "anc", "wind", "game", "hires", "eq", "dual", "gestures", "wear", "find")
    )

    @Volatile
    private var cachedModels: List<RealmeModelProfile>? = null

    fun loadModels(context: Context): List<RealmeModelProfile> {
        cachedModels?.let { return it }
        val jsonText = context.assets.open("realme_models.json").bufferedReader().use { it.readText() }
        return parseCatalogJson(jsonText).also { cachedModels = it }
    }

    fun parseCatalogJson(jsonText: String): List<RealmeModelProfile> {
        val root = JSONObject(jsonText)
        val arr = root.getJSONArray("models")
        val list = mutableListOf<RealmeModelProfile>()
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            list.add(parseModel(obj))
        }
        return list.sortedBy { it.name.lowercase() }
    }

    /**
     * Exact vendor lookup order:
     * 1. Bluetooth name AND product ID
     * 2. Exact Bluetooth name
     * 3. Product ID (case-insensitive)
     */
    fun findModel(
        models: List<RealmeModelProfile>,
        productIdHex: String?,
        bluetoothName: String?
    ): RealmeModelProfile? {
        val cleanName = bluetoothName?.trim()
        val cleanId = productIdHex?.trim()?.uppercase()
        val byName = { m: RealmeModelProfile -> !cleanName.isNullOrEmpty() && m.name.equals(cleanName, ignoreCase = true) }
        val byId = { m: RealmeModelProfile -> !cleanId.isNullOrEmpty() && m.id.equals(cleanId, ignoreCase = true) }
        return models.firstOrNull { byName(it) && byId(it) }
            ?: models.firstOrNull { byName(it) }
            ?: models.firstOrNull { byId(it) }
    }

    fun isLikelyRealmeDevice(name: String?): Boolean {
        if (name.isNullOrBlank()) return false
        val lower = name.lowercase()
        return lower.contains("realme") || lower.contains("dizo") || lower.contains("buds air") || lower.contains("buds t")
    }

    private fun parseModel(obj: JSONObject): RealmeModelProfile {
        val statusIds = obj.optString("statusQuery", "")
            .trim()
            .split(Regex("\\s+"))
            .mapNotNull { it.toIntOrNull(16) }

        val ancModes = mutableListOf<AncModeSlot>()
        obj.optJSONArray("ancModes")?.let { arr ->
            for (i in 0 until arr.length()) {
                val m = arr.getJSONObject(i)
                val mode = AncMode.fromModeId(m.optInt("mode", -1)) ?: continue
                val slot = m.optInt("slot", 0)
                val variants = mutableListOf<AncModeSlot>()
                m.optJSONArray("variants")?.let { varArr ->
                    for (j in 0 until varArr.length()) {
                        val v = varArr.getJSONObject(j)
                        val vMode = AncMode.fromModeId(v.optInt("mode", -1)) ?: continue
                        variants.add(AncModeSlot(vMode, v.optInt("slot", 0)))
                    }
                }
                ancModes.add(AncModeSlot(mode, slot, variants))
            }
        }

        val eqPresets = mutableListOf<BuiltInEqPreset>()
        obj.optJSONArray("eqPresets")?.let { arr ->
            for (i in 0 until arr.length()) {
                val e = arr.getJSONObject(i)
                val modeId = e.optInt("mode", 0)
                val slot = e.optInt("slot", 0)
                val (label, desc) = REALME_EQ_NAMES[modeId] ?: ("Preset ${slot + 1}" to "Built-in EQ preset")
                eqPresets.add(BuiltInEqPreset(modeId, slot, label, desc))
            }
        }
        eqPresets.sortBy { it.slot }

        val gestureRows = mutableListOf<GestureRowSpec>()
        var minHoldSelected = 2
        obj.optJSONArray("gestures")?.let { arr ->
            for (i in 0 until arr.length()) {
                val g = arr.getJSONObject(i)
                val type = GestureType.fromJsonId(g.optInt("gesture", -1)) ?: continue
                if (g.has("minSelected")) minHoldSelected = g.optInt("minSelected", 2)
                gestureRows.add(GestureRowSpec(type, g.optInt("options", 0)))
            }
        }

        val codecs = mutableListOf<String>()
        obj.optJSONArray("codecs")?.let { arr ->
            for (i in 0 until arr.length()) codecs.add(arr.getString(i))
        }

        val confirmed = mutableListOf<String>()
        obj.optJSONArray("confirmed")?.let { arr ->
            for (i in 0 until arr.length()) confirmed.add(arr.getString(i))
        }

        val customBands = mutableListOf<Int>()
        obj.optJSONArray("customEqBands")?.let { arr ->
            for (i in 0 until arr.length()) customBands.add(arr.getInt(i))
        }

        return RealmeModelProfile(
            id = obj.optString("id", ""),
            name = obj.optString("name", "realme Buds"),
            statusQueryIds = statusIds,
            ancModes = ancModes,
            eqPresets = eqPresets,
            customEqBands = if (customBands.isNotEmpty()) customBands else DEFAULT_CUSTOM_EQ_BANDS,
            gestureRows = gestureRows,
            holdMask = obj.optInt("holdMask", 0),
            minHoldSelected = minHoldSelected,
            sharedHold = obj.optInt("sharedHold", 1) == 1,
            codecs = codecs,
            windMode = obj.optInt("windMode", 0) == 1,
            bassEngine = obj.optInt("bassEngine", 0) == 1,
            bassBands = obj.optInt("bassBands", 0),
            voiceBoost = obj.optInt("voiceBoost", 0) == 1,
            autoAnswer = obj.optInt("autoAnswer", 0) == 1,
            findPhone = obj.optInt("findPhone", 0) == 1,
            spatialToggle = obj.optInt("spatialToggle", 0) == 1,
            personalAnc = obj.optInt("personalAnc", 0) == 1,
            volumeEnhancer = obj.optInt("volumeEnhancer", 0) == 1,
            virtualBass = obj.optInt("virtualBass", 0) == 1,
            noFind = obj.optInt("noFind", 0) == 1,
            deviceAction = obj.optInt("deviceAction", 0) == 1,
            seqless = obj.optInt("seqless", 0) == 1,
            confirmed = confirmed
        )
    }
}
