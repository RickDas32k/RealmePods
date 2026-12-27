package app.realmepods.companion.protocol

/**
 * Raw message at the framing layer.
 * [rawPayload] preserves trailing bytes past PayLen for commands like `0x8100` where
 * realme Buds Air 5 / Air 6 declare PayLen=5 but emit 6-7 bitmap bytes.
 */
data class ProtocolMessage(
    val cmd: Int,
    val seq: Int,
    val payload: ByteArray,
    val rawPayload: ByteArray = payload
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is ProtocolMessage) return false
        return cmd == other.cmd && seq == other.seq && payload.contentEquals(other.payload)
    }

    override fun hashCode(): Int {
        var result = cmd
        result = 31 * result + seq
        result = 31 * result + payload.contentHashCode()
        return result
    }

    fun toHexSummary(): String {
        val hexPayload = rawPayload.joinToString(" ") { "%02X".format(it) }
        return "cmd=0x%04X seq=0x%02X len=%d [%s]".format(cmd, seq, rawPayload.size, hexPayload)
    }
}

/** One battery cell: part 1=Left, 2=Right, 3=Case. */
data class BatteryCell(
    val part: Int,
    val level: Int,
    val charging: Boolean
) {
    val isKnown: Boolean get() = level in 1..100
}

/** Wear bitmask decoded from `0x8109` or push `0x02`. */
data class WearPartState(
    val part: Int,
    val rawState: Int
) {
    val outOfCase: Boolean get() = (rawState and 1) != 0
    val inEar: Boolean get() = (rawState and 2) != 0
    val lidOpen: Boolean get() = (rawState and 4) != 0
    val isClosedInCase: Boolean get() = rawState == 0
    val isOpenInCase: Boolean get() = rawState == 4
}

/** Friendly listening mode categories mapped per-model from protocol slots. */
enum class AncMode(val modeId: Int, val label: String, val shortLabel: String) {
    OFF(1, "Off", "Off"),
    TRANSPARENCY(2, "Transparency", "Ambient"),
    ANC_LIGHT(3, "Mild", "Mild"),
    ANC_DEEP(4, "Max", "Max"),
    ANC(5, "Noise Cancellation", "ANC"),
    VOICE(6, "Voice Enhance", "Voice"),
    ANC_SMART(7, "Smart", "Smart"),
    ANC_MEDIUM(8, "Moderate", "Moderate"),
    ADAPTIVE(10, "Adaptive", "Adaptive");

    val isAncLevel: Boolean
        get() = this == ANC_LIGHT || this == ANC_MEDIUM || this == ANC_DEEP || this == ANC_SMART

    val isAnyAnc: Boolean
        get() = this == ANC || isAncLevel

    companion object {
        fun fromModeId(id: Int): AncMode? = entries.firstOrNull { it.modeId == id }
    }
}

/** Decoded ANC payloads from `0x810C` or push `0x03`. */
sealed interface AncEvent {
    data class ModeMask(val rawMask: Int) : AncEvent
    data class HoldCycle(val kind: Int, val mask: Int) : AncEvent
    data class SmartLevel(val setMask: Int) : AncEvent
    data class Level(val level: Int) : AncEvent
}

/** One gesture table entry from `0x8108` / written with `0x0401`. */
data class GestureBinding(
    val dev: Int,     // 1=Left, 2=Right, 4=Both
    val button: Int,  // 1=Main, 6=On-call
    val act: Int,     // 1=Single, 2=Double, 3=Triple, 4=Hold, 5=Slide, 6=Long hold
    val func: Int
)

enum class GestureType(val jsonId: Int, val actByte: Int, val label: String) {
    SINGLE_TAP(1, 1, "Single Tap"),
    DOUBLE_TAP(2, 2, "Double Tap"),
    TRIPLE_TAP(3, 3, "Triple Tap"),
    PRESS_AND_HOLD(11, 4, "Press and Hold"),
    SLIDE(5, 5, "Slide"),
    LONG_HOLD(6, 6, "Long Hold");

    companion object {
        fun fromJsonId(id: Int): GestureType? = entries.firstOrNull { it.jsonId == id }
    }
}

enum class GestureAction(
    val label: String,
    val shortLabel: String,
    val funcByte: Int,
    val supportBit: Int
) {
    NONE("None", "None", 0x00, 512),
    PLAY_PAUSE("Play / Pause", "Play/Pause", 0x01, 4),
    PREV_TRACK("Previous Track", "Previous", 0x05, 32),
    NEXT_TRACK("Next Track", "Next", 0x06, 64),
    VOICE_ASSISTANT("Voice Assistant", "Assistant", 0x03, 1),
    VOLUME_UP("Volume Up", "Vol +", 0x0B, 8),
    VOLUME_DOWN("Volume Down", "Vol −", 0x0C, 16),
    VOLUME_SLIDE("Volume Control", "Volume", 0x07, 1024),
    TRACK_SLIDE("Switch Track", "Track", 0x0A, 2048),
    SWITCH_DEVICE("Switch Devices", "Switch Dev", 0x0D, 4096),
    GAME_MODE("Game Mode", "Game Mode", 0x11, 8192),
    ANC_CYCLE("Noise Control Cycle", "Noise Mode", 0x08, 128),
    CALL_DECLINE("Decline Call", "Decline", 0x1C, 262144),
    CALL_ANSWER_END("Answer / End Call", "Answer/End", 0x1D, 524288);

    companion object {
        fun fromFuncByte(func: Int): GestureAction =
            entries.firstOrNull { it.funcByte == func } ?: NONE
    }
}

/** Custom EQ preset from `0x8122` / saved with `0x0418`. */
data class EqPreset(
    val id: Int,
    val name: String,
    val selected: Boolean,
    val minGain: Int = -6,
    val maxGain: Int = 6,
    val bands: List<Pair<Int, Int>> // (frequency Hz, gain dB)
)

/** One paired device from `0x8112` / push `0x06`. */
data class DualDeviceEntry(
    val macBytesWrittenOrder: ByteArray,
    val name: String,
    val connected: Boolean,
    val flags: Int
) {
    val macString: String
        get() = macBytesWrittenOrder.joinToString(":") { "%02X".format(it) }

    val isThisPhone: Boolean
        get() = (flags and 1) != 0

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is DualDeviceEntry) return false
        return macBytesWrittenOrder.contentEquals(other.macBytesWrittenOrder) &&
            name == other.name &&
            connected == other.connected &&
            flags == other.flags
    }

    override fun hashCode(): Int = macBytesWrittenOrder.contentHashCode()
}

enum class DeviceAction { CONNECT, DISCONNECT, FORGET }

/** Codec identifiers returned by `0x8114` and `0x8123`. */
enum class AudioCodec(val wireId: Int, val label: String) {
    SBC(1, "SBC"),
    AAC(2, "AAC"),
    LDAC(3, "LDAC"),
    APTX(4, "aptX"),
    APTX_HD(5, "aptX HD"),
    APTX_ADAPTIVE(6, "aptX Adaptive"),
    LHDC(7, "LHDC"),
    LHDC_V5(8, "LHDC 5.0");

    val isHiResCapable: Boolean get() = this == LDAC || this == LHDC || this == LHDC_V5

    companion object {
        fun fromWireId(id: Int): AudioCodec? = entries.firstOrNull { it.wireId == id }
        fun decodeMask(mask: Int): List<AudioCodec> {
            val all = entries.filter { (mask and (1 shl (it.wireId - 1))) != 0 }
            // Per protocol spec, drop LHDC (7) when LHDC V5 (8) is present.
            return if (all.contains(LHDC_V5)) all.filter { it != LHDC } else all
        }
    }
}

/** Command capability bitmap decoded from `0x8100`. */
class CapabilityBitmap(private val supportedCommands: Set<Int>?) {
    val isKnown: Boolean get() = supportedCommands != null

    fun allows(cmd: Int): Boolean = supportedCommands?.contains(cmd) ?: true

    fun commands(): Set<Int> = supportedCommands ?: emptySet()

    companion object {
        val UNKNOWN = CapabilityBitmap(null)

        private val ALWAYS_ENABLED = setOf(
            0x0100, 0x0101, 0x0102, 0x0103, 0x0104, 0x0106, 0x010B, 0x010D, 0x0F00, 0x0F03, 0x0F04
        )

        private val BIT_TABLE: Array<IntArray> = arrayOf(
            intArrayOf(0x0105), intArrayOf(0x0106), intArrayOf(0x0107), intArrayOf(0x0108, 0x0401, 0x0416),
            intArrayOf(0x0109), intArrayOf(0x0400), intArrayOf(0x0402), intArrayOf(0x0403),
            intArrayOf(0x010C, 0x0404), intArrayOf(0x0405), intArrayOf(0x0406, 0x010F), intArrayOf(0x0407, 0x0110),
            intArrayOf(), intArrayOf(0x0408), intArrayOf(0x0409), intArrayOf(),
            intArrayOf(), intArrayOf(0x0114), intArrayOf(), intArrayOf(0x040E, 0x040D, 0x0115, 0x0116),
            intArrayOf(0x040F), intArrayOf(0x0410, 0x0119), intArrayOf(0x0205), intArrayOf(0x0F00),
            intArrayOf(), intArrayOf(0x0118, 0x0411), intArrayOf(0x011A, 0x0412), intArrayOf(0x011C, 0x0413),
            intArrayOf(), intArrayOf(0x0112, 0x040B), intArrayOf(0x011E, 0x011F, 0x0415), intArrayOf(0x040D),
            intArrayOf(), intArrayOf(0x0121, 0x0417), intArrayOf(0x0122, 0x0418), intArrayOf(0x0419),
            intArrayOf(0x011D, 0x0414), intArrayOf(0x0123, 0x041A), intArrayOf(0x0124, 0x041B), intArrayOf(0x0125, 0x041C, 0x0127, 0x041D, 0x041F),
            intArrayOf(0x0421, 0x0023, 0x0024, 0x0022, 0x0126, 0x0129), intArrayOf(0xEF01), intArrayOf(0xEF02), intArrayOf(0xEF03, 0x041E),
            intArrayOf(0x0420), intArrayOf(0x001C), intArrayOf(), intArrayOf(0x0422, 0x012A),
            intArrayOf(0xEF04), intArrayOf(0x0423, 0x012B), intArrayOf(), intArrayOf(0x0424),
            intArrayOf(0xEF06), intArrayOf(), intArrayOf(0x012C), intArrayOf(0x0425, 0x012E, 0x0426),
            intArrayOf(0x012F), intArrayOf(0x0427, 0x0130), intArrayOf(0x0131, 0x0428), intArrayOf(0x0429, 0x0132),
            intArrayOf(0x0014), intArrayOf(0x042D, 0x0133), intArrayOf(0x042E), intArrayOf(0xEF07),
            intArrayOf(0xEF08, 0x0136, 0x0433), intArrayOf(0xEF09), intArrayOf(0x0431, 0x0134), intArrayOf(0x0432, 0x0135, 0x0435),
            intArrayOf(0x0117)
        )

        fun parse(payload: ByteArray): CapabilityBitmap? {
            if (payload.size < 2 || payload[0].toInt() != 0) return null
            val cmds = ALWAYS_ENABLED.toMutableSet()
            for (bit in BIT_TABLE.indices) {
                val byteIdx = 1 + (bit / 8)
                if (byteIdx < payload.size) {
                    val b = payload[byteIdx].toInt() and 0xFF
                    if (((b ushr (bit % 8)) and 1) == 1) {
                        for (c in BIT_TABLE[bit]) cmds.add(c)
                    }
                }
            }
            return CapabilityBitmap(cmds)
        }
    }
}

/** Well-known feature switch IDs used in `0x010D` / `0x0403` / `0x0503`. */
object FeatureIds {
    const val WEAR_DETECTION = 0x04
    const val GAME_MODE = 0x06
    const val AUTO_ANSWER = 0x08
    const val VOICE_BOOST = 0x09
    const val HEARING_PROFILE = 0x0B
    const val PERSONAL_ANC = 0x0C
    const val DUAL_CONNECTION = 0x11
    const val LOST_REMINDER = 0x16
    const val POWER_SAVING = 0x17
    const val HI_RES = 0x18
    const val WIND_NOISE = 0x1A
    const val SPATIAL_AUDIO = 0x1B
    const val SMART_VOLUME = 0x1C
    const val BASS_WAVE = 0x1D
    const val GAME_EQ = 0x21
    const val FIND_PHONE = 0x26
    const val GAME_SOUND_FX = 0x27
    const val GAME_MODE_MAIN = 0x28
    const val VIRTUAL_BASS = 0x36
    const val SWIFT_PAIR = 0x37
}

/** Built-in realme EQ preset definition. */
data class BuiltInEqPreset(
    val modeId: Int,
    val slot: Int,
    val name: String,
    val description: String
)

/** Decoded inbound protocol event. */
sealed interface DecodedEvent {
    data class BitmapReply(val bitmap: CapabilityBitmap) : DecodedEvent
    data class ProductIdReply(val productIdHex: String, val rawId: Int) : DecodedEvent
    data class FirmwareReply(val parts: List<Triple<Int, Int, String>>, val displayVersion: String?) : DecodedEvent
    data class OfferedCodesReply(val codes: List<Int>) : DecodedEvent
    data object RegisteredReply : DecodedEvent
    data class AckReply(val cmd: Int, val status: Int, val data: ByteArray) : DecodedEvent
    data class BatteryUpdate(val cells: List<BatteryCell>) : DecodedEvent
    data class WearUpdate(val parts: List<WearPartState>, val fallenReminder: Boolean) : DecodedEvent
    data class AncUpdate(val event: AncEvent) : DecodedEvent
    data class GesturesReply(val bindings: List<GestureBinding>) : DecodedEvent
    data class FeaturesUpdate(val features: Map<Int, Int>) : DecodedEvent
    data class EqCurrentUpdate(val presetId: Int) : DecodedEvent
    data class EqCustomUpdate(val presets: List<EqPreset>) : DecodedEvent
    data class BassLevelUpdate(val level: Int) : DecodedEvent
    data class BassBandsUpdate(val bands: Map<Int, Int>) : DecodedEvent
    data class AlertVolumeUpdate(val level: Int) : DecodedEvent
    data class VolumeEnhancerUpdate(val enabled: Boolean) : DecodedEvent
    data class TapLevelUpdate(val level: Int, val defaultLevel: Int?) : DecodedEvent
    data class SpatialTypeUpdate(val type: Int) : DecodedEvent // 0=Off, 1=Fixed, 2=HeadTracking
    data class CodecUpdate(val codecId: Int) : DecodedEvent
    data class CodecMaskUpdate(val mask: Int) : DecodedEvent
    data class DevicesUpdate(val devices: List<DualDeviceEntry>) : DecodedEvent
    data class GameModePush(val stateAt1: Int?, val stateAt3: Int?) : DecodedEvent
    data class FitTestResult(val left: Int?, val right: Int?) : DecodedEvent
    data class PersonalAncStored(val exists: Boolean) : DecodedEvent
    data class PersonalAncResult(val result: Int) : DecodedEvent
    data class GesturePush(val side: Int, val act: Int, val func: Int) : DecodedEvent
    data class TimeRequest(val seq: Int) : DecodedEvent
    data class FindPhoneRequest(val action: Int) : DecodedEvent
}
