package app.realmepods.companion.protocol

/**
 * Decodes inbound RFCOMM messages from OPPO / OnePlus / realme earbuds.
 * Mirrors docs/OPPO-PROTOCOL.md strictly, including realme-specific quirks.
 */
object OppoDecoder {
    const val CMD_PUSH = 0x0204

    fun decode(message: ProtocolMessage): DecodedEvent? {
        val p = message.payload
        if (message.cmd == CMD_PUSH) return decodePush(p)

        return when (message.cmd) {
            0x8100 -> CapabilityBitmap.parse(message.rawPayload)?.let { DecodedEvent.BitmapReply(it) }
            0x8103 -> decodeProductId(p)
            0x8105 -> decodeFirmware(p)
            0x8200 -> decodeOfferedCodes(p)
            0x8205 -> DecodedEvent.RegisteredReply
            0x8106 -> okSlice(p)?.let { decodeBattery(it) }?.let { DecodedEvent.BatteryUpdate(it) }
            0x8109 -> decodeWearReply(p)
            0x810C -> okSlice(p)?.let { decodeAnc(it) }?.let { DecodedEvent.AncUpdate(it) }
            0x8108 -> decodeGestures(p)
            0x810D -> okSlice(p)?.let { decodePairs(it) }?.let { pairs ->
                DecodedEvent.FeaturesUpdate(pairs.toMap())
            }
            0x810F -> okSlice(p)?.firstOrNull()?.let { DecodedEvent.EqCurrentUpdate(it.toInt() and 0xFF) }
            0x8122 -> okSlice(p)?.let { decodePresets(it) }?.let { DecodedEvent.EqCustomUpdate(it) }
            0x8124 -> okSlice(p)?.takeIf { it.size >= 3 }?.let { DecodedEvent.BassLevelUpdate(it[2].toInt()) }
            0x812C -> okSlice(p)?.let { decodeBassBands(it) }?.let { DecodedEvent.BassBandsUpdate(it) }
            0x8110 -> okSlice(p)?.firstOrNull()?.let { DecodedEvent.VolumeEnhancerUpdate((it.toInt() and 0xFF) == 1) }
            0x8130 -> okSlice(p)?.firstOrNull()?.let { DecodedEvent.AlertVolumeUpdate(it.toInt() and 0xFF) }
            0x8133 -> okSlice(p)?.takeIf { it.size >= 2 }?.let {
                DecodedEvent.TapLevelUpdate(it[0].toInt() and 0xFF, it[1].toInt() and 0xFF)
            }
            0x812A -> okSlice(p)?.firstOrNull()?.let { DecodedEvent.SpatialTypeUpdate(it.toInt() and 0xFF) }
            0x8114 -> okSlice(p)?.firstOrNull()?.let { DecodedEvent.CodecUpdate(it.toInt() and 0xFF) }
            0x8123 -> okSlice(p)?.takeIf { it.size >= 2 }?.let {
                DecodedEvent.CodecMaskUpdate(le16(it, 0))
            }
            0x811A -> okSlice(p)?.firstOrNull()?.let { DecodedEvent.PersonalAncStored((it.toInt() and 0xFF) != 0) }
            0x8112 -> okSlice(p)?.let { decodeDevices(it) }?.let { DecodedEvent.DevicesUpdate(it) }
            0x0500 -> DecodedEvent.TimeRequest(message.seq)
            0x0502 -> if (p.isNotEmpty()) DecodedEvent.FindPhoneRequest(p[0].toInt() and 0xFF) else null
            0x0503 -> decodeFeaturePush(p)?.let { DecodedEvent.FeaturesUpdate(it) }
            0x0504 -> if (p.isNotEmpty()) DecodedEvent.EqCurrentUpdate(p[0].toInt() and 0xFF) else null
            0x0506 -> decodePresets(p)?.let { DecodedEvent.EqCustomUpdate(it) }
            0x0508 -> if (p.size >= 4) {
                DecodedEvent.BassBandsUpdate(mapOf((p[3].toInt() and 0xFF) to p[2].toInt()))
            } else null
            0x0510 -> if (p.isNotEmpty()) DecodedEvent.SpatialTypeUpdate(p[0].toInt() and 0xFF) else null
            else -> {
                if ((message.cmd and 0xFF00) == 0x8400 && p.isNotEmpty()) {
                    val status = p[0].toInt() and 0xFF
                    val data = if (p.size > 1) p.copyOfRange(1, p.size) else ByteArray(0)
                    DecodedEvent.AckReply(cmd = message.cmd and 0x7FFF, status = status, data = data)
                } else {
                    null
                }
            }
        }
    }

    private fun decodePush(p: ByteArray): DecodedEvent? {
        if (p.isEmpty()) return null
        val code = p[0].toInt() and 0xFF
        val rest = if (p.size > 1) p.copyOfRange(1, p.size) else ByteArray(0)
        return when (code) {
            0x01 -> decodeBattery(rest)?.let { DecodedEvent.BatteryUpdate(it) }
            0x02 -> decodePairs(rest)?.takeIf { list -> list.all { it.first in 1..3 } }?.let { toWearEvent(it) }
            0x03 -> decodeAnc(rest)?.let { DecodedEvent.AncUpdate(it) }
            0x04 -> decodeFitTest(rest)
            0x05 -> if (rest.isNotEmpty()) DecodedEvent.GameModePush(
                stateAt1 = rest.getOrNull(0)?.let { it.toInt() and 0xFF },
                stateAt3 = rest.getOrNull(2)?.let { it.toInt() and 0xFF }
            ) else null
            0x06 -> decodeDevices(rest)?.let { DecodedEvent.DevicesUpdate(it) }
            0x0B -> rest.firstOrNull()?.let { DecodedEvent.PersonalAncResult(it.toInt() and 0xFF) }
            0x0F -> {
                // Public property push; tap sensitivity is flag bit 4 (0x10).
                if (rest.size >= 3 && (rest[0].toInt() and 0x10) != 0) {
                    DecodedEvent.TapLevelUpdate(rest[2].toInt() and 0xFF, null)
                } else null
            }
            0xF1 -> if (rest.size >= 4) {
                DecodedEvent.GesturePush(
                    side = rest[0].toInt() and 0xFF,
                    act = rest[2].toInt() and 0xFF,
                    func = rest[3].toInt() and 0xFF
                )
            } else null
            else -> null
        }
    }

    private fun decodeProductId(p: ByteArray): DecodedEvent.ProductIdReply? {
        if (p.size < 4 || p[0].toInt() != 0) return null
        val raw = (p[1].toInt() and 0xFF) or
            ((p[2].toInt() and 0xFF) shl 8) or
            ((p[3].toInt() and 0xFF) shl 16)
        return DecodedEvent.ProductIdReply(OppoCommands.formatProductId(raw), raw)
    }

    private fun decodeFirmware(p: ByteArray): DecodedEvent.FirmwareReply? {
        if (p.size < 3 || p[0].toInt() != 0) return null
        val text = String(p, 2, p.size - 2, Charsets.UTF_8)
        val tokens = text.split(',').map { it.trim() }
        val parts = mutableListOf<Triple<Int, Int, String>>()
        var i = 0
        while (i + 2 < tokens.size) {
            val dev = tokens[i].toIntOrNull()
            val verType = tokens[i + 1].toIntOrNull()
            val ver = tokens[i + 2]
            if (dev != null && verType != null) {
                parts.add(Triple(dev, verType, ver))
            }
            i += 3
        }
        if (parts.isEmpty()) return null
        val display = parts.filter { it.second == 2 }.map { it.third }.takeIf { it.isNotEmpty() }?.joinToString(".")
        return DecodedEvent.FirmwareReply(parts, display)
    }

    private fun decodeOfferedCodes(p: ByteArray): DecodedEvent.OfferedCodesReply? {
        if (p.size < 2 || p[0].toInt() != 0) return null
        val count = p[1].toInt() and 0xFF
        if (p.size < 2 + count) return null
        val codes = (0 until count).map { p[2 + it].toInt() and 0xFF }
        return DecodedEvent.OfferedCodesReply(codes)
    }

    private fun decodeBattery(p: ByteArray): List<BatteryCell>? {
        val pairs = decodePairs(p) ?: return null
        return pairs.map { (part, raw) ->
            val levelBits = raw and 0x7F
            // Levels > 100 (e.g. 0xFF) or 0 mean "unknown" (closed case).
            if (levelBits > 100) {
                BatteryCell(part = part, level = 0, charging = false)
            } else {
                BatteryCell(part = part, level = levelBits, charging = (raw and 0x80) != 0)
            }
        }
    }

    private fun decodeWearReply(p: ByteArray): DecodedEvent.WearUpdate? {
        val direct = decodePairs(p)?.takeIf { list -> list.all { it.first in 1..3 } }
        val list = direct ?: if (p.isNotEmpty()) {
            decodePairs(p.copyOfRange(1, p.size))?.takeIf { l -> l.all { it.first in 1..3 } }
        } else null
        return list?.let { toWearEvent(it) }
    }

    private fun toWearEvent(list: List<Pair<Int, Int>>): DecodedEvent.WearUpdate {
        val fallen = list.any { (_, state) -> (state and 8) != 0 }
        val parts = list.map { (part, state) -> WearPartState(part, state and 7) }
        return DecodedEvent.WearUpdate(parts, fallen)
    }

    private fun decodeAnc(d: ByteArray): AncEvent? {
        if (d.size < 3) return null
        val what = d[0].toInt() and 0xFF
        val arg = d[1].toInt() and 0xFF
        return when {
            what == 1 && arg == 1 -> AncEvent.ModeMask(leN(d, 2))
            what == 1 && arg == 2 -> AncEvent.Level(d[2].toInt() and 0xFF)
            what == 2 -> AncEvent.HoldCycle(kind = arg, mask = leN(d, 2))
            what == 4 && arg == 1 -> AncEvent.SmartLevel(leN(d, 2))
            else -> null
        }
    }

    private fun decodeGestures(p: ByteArray): DecodedEvent.GesturesReply? {
        if (p.size < 2 || p[0].toInt() != 0) return null
        val count = p[1].toInt() and 0xFF
        val bindings = mutableListOf<GestureBinding>()
        var idx = 0
        while (idx < count && 2 + (idx + 1) * 4 <= p.size) {
            val off = 2 + idx * 4
            bindings.add(
                GestureBinding(
                    dev = p[off].toInt() and 0xFF,
                    button = p[off + 1].toInt() and 0xFF,
                    act = p[off + 2].toInt() and 0xFF,
                    func = p[off + 3].toInt() and 0xFF
                )
            )
            idx++
        }
        if (bindings.isEmpty()) return null
        return DecodedEvent.GesturesReply(bindings)
    }

    private fun decodePresets(p: ByteArray): List<EqPreset>? {
        if (p.isEmpty()) return null
        val count = p[0].toInt() and 0xFF
        val out = mutableListOf<EqPreset>()
        var off = 1
        repeat(count) {
            if (off + 5 > p.size) return null
            val selected = (p[off].toInt() and 0xFF) == 1
            val minGain = p[off + 1].toInt() // signed byte
            val maxGain = p[off + 2].toInt() // signed byte
            val id = p[off + 3].toInt() and 0xFF
            val nameLen = p[off + 4].toInt() and 0xFF
            off += 5
            if (off + nameLen + 1 > p.size) return null
            val name = String(p, off, nameLen, Charsets.UTF_8)
            off += nameLen
            val bandCount = p[off++].toInt() and 0xFF
            if (off + bandCount * 3 > p.size) return null
            val bands = mutableListOf<Pair<Int, Int>>()
            repeat(bandCount) {
                val freq = le16(p, off)
                val gain = p[off + 2].toInt() // signed byte
                bands.add(freq to gain)
                off += 3
            }
            out.add(EqPreset(id = id, name = name, selected = selected, minGain = minGain, maxGain = maxGain, bands = bands))
        }
        return out
    }

    private fun decodeBassBands(p: ByteArray): Map<Int, Int>? {
        if (p.isEmpty()) return null
        val count = p[0].toInt() and 0xFF
        if (count == 0 || p.size < 1 + count * 4) return null
        val map = linkedMapOf<Int, Int>()
        for (i in 0 until count) {
            val off = 1 + i * 4
            val level = p[off + 2].toInt() // signed byte
            val band = p[off + 3].toInt() and 0xFF
            map[band] = level
        }
        return map
    }

    private fun decodeDevices(p: ByteArray): List<DualDeviceEntry>? {
        if (p.isEmpty()) return null
        val count = p[0].toInt() and 0xFF
        val out = mutableListOf<DualDeviceEntry>()
        var off = 1
        repeat(count) {
            if (off + 10 > p.size) return null
            val mac = ByteArray(6)
            // Wire MAC order is reversed relative to standard AA:BB:CC:DD:EE:FF order.
            for (i in 0 until 6) mac[i] = p[off + 5 - i]
            val state = p[off + 7].toInt() and 0xFF
            val flags = p[off + 8].toInt() and 0xFF
            val nameLen = p[off + 9].toInt() and 0xFF
            off += 10
            if (off + nameLen > p.size) return null
            val name = String(p, off, nameLen, Charsets.UTF_8)
            off += nameLen
            out.add(DualDeviceEntry(macBytesWrittenOrder = mac, name = name, connected = state == 2, flags = flags))
        }
        return out
    }

    private fun decodeFeaturePush(p: ByteArray): Map<Int, Int>? {
        if (p.isEmpty()) return null
        val count = p[0].toInt() and 0xFF
        if (p.size < 1 + count * 2) return null
        val map = linkedMapOf<Int, Int>()
        for (i in 0 until count) {
            val id = p[1 + i * 2].toInt() and 0xFF
            val value = p[2 + i * 2].toInt() and 0xFF
            map[id] = value
        }
        return map
    }

    private fun decodeFitTest(p: ByteArray): DecodedEvent.FitTestResult? {
        if (p.size < 2) return null
        var left: Int? = null
        var right: Int? = null
        var off = 0
        while (off + 1 < p.size) {
            val side = p[off].toInt() and 0xFF
            val status = p[off + 1].toInt() and 0xFF
            if (side == 1) left = status
            if (side == 2) right = status
            off += 2
        }
        return DecodedEvent.FitTestResult(left, right)
    }

    private fun decodePairs(p: ByteArray): List<Pair<Int, Int>>? {
        if (p.isEmpty()) return null
        val count = p[0].toInt() and 0xFF
        if (count == 0 || p.size < 1 + count * 2) return null
        return (0 until count).map { i ->
            (p[1 + i * 2].toInt() and 0xFF) to (p[2 + i * 2].toInt() and 0xFF)
        }
    }

    private fun okSlice(p: ByteArray): ByteArray? =
        if (p.isNotEmpty() && p[0].toInt() == 0) p.copyOfRange(1, p.size) else null

    private fun le16(b: ByteArray, off: Int): Int =
        (b[off].toInt() and 0xFF) or ((b[off + 1].toInt() and 0xFF) shl 8)

    private fun leN(b: ByteArray, off: Int): Int {
        var v = 0
        val count = minOf(4, b.size - off)
        for (i in 0 until count) {
            v = v or ((b[off + i].toInt() and 0xFF) shl (8 * i))
        }
        return v
    }
}
