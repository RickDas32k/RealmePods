package app.realmepods.companion.protocol

/**
 * Typed outgoing message builders following docs/OPPO-PROTOCOL.md.
 */
object OppoCommands {
    const val CMD_HANDSHAKE = 0x0100
    const val CMD_QUERY_PRODUCT_ID = 0x0103
    const val CMD_QUERY_FIRMWARE = 0x0105
    const val CMD_QUERY_BATTERY = 0x0106
    const val CMD_QUERY_GESTURES = 0x0108
    const val CMD_QUERY_WEARING = 0x0109
    const val CMD_QUERY_ANC = 0x010C
    const val CMD_QUERY_FEATURES = 0x010D
    const val CMD_QUERY_EQ = 0x010F
    const val CMD_QUERY_VOLUME_ENHANCER = 0x0110
    const val CMD_QUERY_DEVICES = 0x0112
    const val CMD_QUERY_CODEC = 0x0114
    const val CMD_QUERY_PERSONAL_ANC_STORED = 0x011A
    const val CMD_QUERY_EQ_CUSTOM = 0x0122
    const val CMD_QUERY_CODEC_LIST = 0x0123
    const val CMD_QUERY_BASS_LEVEL = 0x0124
    const val CMD_QUERY_SPATIAL_TYPE = 0x012A
    const val CMD_QUERY_GAME_SOUND = 0x012B
    const val CMD_QUERY_BASS_BANDS = 0x012C
    const val CMD_BATCH = 0x012F
    const val CMD_QUERY_ALERT_VOLUME = 0x0130
    const val CMD_QUERY_TAP_LEVEL = 0x0133

    const val CMD_QUERY_BROADCAST = 0x0200
    const val CMD_REGISTER_ONE = 0x0201
    const val CMD_REGISTER_NOTIFY = 0x0205

    const val CMD_FIND_BUDS = 0x0400
    const val CMD_SET_GESTURES = 0x0401
    const val CMD_SET_FEATURE = 0x0403
    const val CMD_SET_ANC = 0x0404
    const val CMD_FIT_TEST = 0x0405
    const val CMD_SET_EQ = 0x0406
    const val CMD_SET_VOLUME_ENHANCER = 0x0407
    const val CMD_DEVICE_ACTION_REALME = 0x040B
    const val CMD_PERSONAL_ANC = 0x0412
    const val CMD_DUAL_FOLLOWUP = 0x0413
    const val CMD_SAVE_CUSTOM_EQ = 0x0418
    const val CMD_SET_CODEC = 0x041A
    const val CMD_SET_BASS_WAVE = 0x041B
    const val CMD_SET_SPATIAL_SOURCE = 0x041E
    const val CMD_SET_SPATIAL_TYPE = 0x0422
    const val CMD_SET_ALERT_VOLUME = 0x0427
    const val CMD_MULTI_CONNECT = 0x0429
    const val CMD_SET_TAP_LEVEL = 0x042D

    const val EQ_ACTION_CREATE = 1
    const val EQ_ACTION_SAVE = 2
    const val EQ_ACTION_DELETE = 3

    const val SEQ_BATTERY = 0xF0
    const val SEQ_WEARING = 0xF2

    /** Color-variant product ID folding per vendor table. */
    fun foldProductId(rawId: Int): Int = when (rawId) {
        in 0x100100..0x100102 -> 0x060414
        in 0x100200..0x100202 -> 0x060814
        in 0x108100..0x108102 -> 0x068414
        in 0x108200..0x108202 -> 0x068814
        else -> rawId
    }

    fun formatProductId(rawId: Int): String = "%06X".format(foldProductId(rawId))

    fun handshake(seq: Int): ProtocolMessage = ProtocolMessage(CMD_HANDSHAKE, seq, ByteArray(0))
    fun queryProductId(seq: Int): ProtocolMessage = ProtocolMessage(CMD_QUERY_PRODUCT_ID, seq, ByteArray(0))
    fun queryBroadcastCodes(seq: Int): ProtocolMessage = ProtocolMessage(CMD_QUERY_BROADCAST, seq, ByteArray(0))

    /** Fixed seq 0xF0 matches legacy realme Link & QuickBuds captures. */
    fun queryBattery(): ProtocolMessage = ProtocolMessage(CMD_QUERY_BATTERY, SEQ_BATTERY, ByteArray(0))

    /** Fixed seq 0xF2 matches legacy realme Link & QuickBuds captures. */
    fun queryWearing(): ProtocolMessage = ProtocolMessage(CMD_QUERY_WEARING, SEQ_WEARING, ByteArray(0))

    fun queryFirmware(seq: Int): ProtocolMessage = ProtocolMessage(CMD_QUERY_FIRMWARE, seq, ByteArray(0))
    fun queryGestures(seq: Int): ProtocolMessage = ProtocolMessage(CMD_QUERY_GESTURES, seq, ByteArray(0))
    fun queryEqCurrent(seq: Int): ProtocolMessage = ProtocolMessage(CMD_QUERY_EQ, seq, ByteArray(0))
    fun queryEqCustom(seq: Int): ProtocolMessage = ProtocolMessage(CMD_QUERY_EQ_CUSTOM, seq, ByteArray(0))
    fun queryBassLevel(seq: Int): ProtocolMessage = ProtocolMessage(CMD_QUERY_BASS_LEVEL, seq, ByteArray(0))
    fun queryBassBands(seq: Int): ProtocolMessage = ProtocolMessage(CMD_QUERY_BASS_BANDS, seq, ByteArray(0))
    fun queryAlertVolume(seq: Int): ProtocolMessage = ProtocolMessage(CMD_QUERY_ALERT_VOLUME, seq, ByteArray(0))
    fun queryTapLevel(seq: Int): ProtocolMessage = ProtocolMessage(CMD_QUERY_TAP_LEVEL, seq, ByteArray(0))
    fun queryVolumeEnhancer(seq: Int): ProtocolMessage = ProtocolMessage(CMD_QUERY_VOLUME_ENHANCER, seq, ByteArray(0))
    fun querySpatialType(seq: Int): ProtocolMessage = ProtocolMessage(CMD_QUERY_SPATIAL_TYPE, seq, ByteArray(0))
    fun queryCodec(seq: Int): ProtocolMessage = ProtocolMessage(CMD_QUERY_CODEC, seq, ByteArray(0))
    fun queryCodecList(seq: Int): ProtocolMessage = ProtocolMessage(CMD_QUERY_CODEC_LIST, seq, ByteArray(0))
    fun queryDevices(seq: Int): ProtocolMessage = ProtocolMessage(CMD_QUERY_DEVICES, seq, ByteArray(0))
    fun queryPersonalAncStored(seq: Int): ProtocolMessage = ProtocolMessage(CMD_QUERY_PERSONAL_ANC_STORED, seq, ByteArray(0))

    /** `0x0205 <count> <codes...>` — count always comes first! */
    fun registerNotify(seq: Int, codes: List<Int>): ProtocolMessage {
        val payload = ByteArray(1 + codes.size)
        payload[0] = codes.size.toByte()
        codes.forEachIndexed { i, code -> payload[i + 1] = code.toByte() }
        return ProtocolMessage(CMD_REGISTER_NOTIFY, seq, payload)
    }

    /** Fallback for older buds without `0x0205` in bitmap. */
    fun registerOne(seq: Int, code: Int): ProtocolMessage =
        ProtocolMessage(CMD_REGISTER_ONE, seq, byteArrayOf(code.toByte()))

    fun notifyCodesFor(bitmap: CapabilityBitmap, offered: List<Int>?): List<Int> {
        val desired = mutableListOf(0x01, 0x02, 0x03)
        if (bitmap.allows(CMD_FIT_TEST)) desired.add(0x04)
        if (bitmap.allows(0x040D)) desired.add(0x08)
        if (bitmap.allows(CMD_PERSONAL_ANC)) desired.add(0x0B)
        return if (offered != null) desired.filter { it in offered } else desired
    }

    /** `0x010C <what> <arg>`: 01 01 current mode, 02 01 hold cycle, 04 01 Smart level. */
    fun queryAnc(seq: Int, what: Int = 1, arg: Int = 1): ProtocolMessage =
        ProtocolMessage(CMD_QUERY_ANC, seq, byteArrayOf(what.toByte(), arg.toByte()))

    /** `0x0404 01 01 <mask LE>` using the model's SET slot bit. */
    fun setAncSlot(seq: Int, slotBit: Int): ProtocolMessage {
        val maskBytes = (slotBit / 8) + 1
        val payload = ByteArray(2 + maskBytes)
        payload[0] = 1
        payload[1] = 1
        payload[2 + (slotBit / 8)] = (1 shl (slotBit % 8)).toByte()
        return ProtocolMessage(CMD_SET_ANC, seq, payload)
    }

    /** `0x0404 02 <kind> <mask LE>`: kind 1=shared (realme), 3=left, 4=right. */
    fun setHoldCycle(seq: Int, kind: Int, mask: Int): ProtocolMessage {
        val len = (4 downTo 1).firstOrNull { it == 1 || ((mask ushr ((it - 1) * 8)) and 0xFF) != 0 } ?: 1
        val payload = ByteArray(2 + len)
        payload[0] = 2
        payload[1] = kind.toByte()
        for (i in 0 until len) {
            payload[2 + i] = ((mask ushr (8 * i)) and 0xFF).toByte()
        }
        return ProtocolMessage(CMD_SET_ANC, seq, payload)
    }

    /** `0x010D <count> <ids...>`. */
    fun queryFeatures(seq: Int, featureIds: List<Int>): ProtocolMessage {
        val payload = ByteArray(1 + featureIds.size)
        payload[0] = featureIds.size.toByte()
        featureIds.forEachIndexed { i, id -> payload[i + 1] = id.toByte() }
        return ProtocolMessage(CMD_QUERY_FEATURES, seq, payload)
    }

    /** `0x0403 <id> <01|00>`. */
    fun setFeature(seq: Int, featureId: Int, enabled: Boolean): ProtocolMessage =
        ProtocolMessage(CMD_SET_FEATURE, seq, byteArrayOf(featureId.toByte(), if (enabled) 1 else 0))

    /** `0x0401 <count> <entries...>` — writes the complete gesture table. */
    fun setGestures(seq: Int, bindings: List<GestureBinding>): ProtocolMessage {
        val payload = ByteArray(1 + bindings.size * 4)
        payload[0] = bindings.size.toByte()
        bindings.forEachIndexed { i, b ->
            val off = 1 + i * 4
            payload[off] = b.dev.toByte()
            payload[off + 1] = b.button.toByte()
            payload[off + 2] = b.act.toByte()
            payload[off + 3] = b.func.toByte()
        }
        return ProtocolMessage(CMD_SET_GESTURES, seq, payload)
    }

    /** `0x0406 <id>` — select built-in EQ preset. */
    fun setEqPreset(seq: Int, slotId: Int): ProtocolMessage =
        ProtocolMessage(CMD_SET_EQ, seq, byteArrayOf(slotId.toByte()))

    /** `0x0418 <action> <min> <max> <id> <nameLen> <name> <bandCount> [<freq LE> <gain s8>]...`. */
    fun saveCustomEq(seq: Int, action: Int, preset: EqPreset): ProtocolMessage {
        val nameBytes = preset.name.toByteArray(Charsets.UTF_8).take(20).toByteArray()
        val payload = ByteArray(6 + nameBytes.size + preset.bands.size * 3)
        var p = 0
        payload[p++] = action.toByte()
        payload[p++] = preset.minGain.toByte()
        payload[p++] = preset.maxGain.toByte()
        payload[p++] = preset.id.toByte()
        payload[p++] = nameBytes.size.toByte()
        System.arraycopy(nameBytes, 0, payload, p, nameBytes.size)
        p += nameBytes.size
        payload[p++] = preset.bands.size.toByte()
        for ((freq, gain) in preset.bands) {
            payload[p++] = (freq and 0xFF).toByte()
            payload[p++] = ((freq shr 8) and 0xFF).toByte()
            payload[p++] = gain.coerceIn(preset.minGain, preset.maxGain).toByte()
        }
        return ProtocolMessage(CMD_SAVE_CUSTOM_EQ, seq, payload)
    }

    /** `0x041B FB 05 <level> [<band>]`: band=0 omits band byte (BassWave / realme Buds Air 6). */
    fun setBassWave(seq: Int, level: Int, band: Int = 0): ProtocolMessage {
        val clamped = level.coerceIn(-5, 5).toByte()
        val payload = if (band > 0) {
            byteArrayOf(0xFB.toByte(), 0x05, clamped, band.toByte())
        } else {
            byteArrayOf(0xFB.toByte(), 0x05, clamped)
        }
        return ProtocolMessage(CMD_SET_BASS_WAVE, seq, payload)
    }

    /** `0x0400 <01|00>` — ring both earbuds. */
    fun findBuds(seq: Int, ringing: Boolean): ProtocolMessage =
        ProtocolMessage(CMD_FIND_BUDS, seq, byteArrayOf(if (ringing) 1 else 0))

    /** `0x0405 <01|00>` — ear tip fit test. */
    fun fitTest(seq: Int, start: Boolean): ProtocolMessage =
        ProtocolMessage(CMD_FIT_TEST, seq, byteArrayOf(if (start) 1 else 0))

    /** `0x0412 <action>`: 1=test, 2=use stored, 3=cancel. */
    fun personalAnc(seq: Int, action: Int): ProtocolMessage =
        ProtocolMessage(CMD_PERSONAL_ANC, seq, byteArrayOf(action.toByte()))

    /** `0x041E <source>`: 0=buds render 3D audio (realme Link default), 1=phone renders. */
    fun setSpatialSource(seq: Int, source: Int = 0): ProtocolMessage =
        ProtocolMessage(CMD_SET_SPATIAL_SOURCE, seq, byteArrayOf(source.toByte()))

    /** `0x0422 <type>`: 0=Off, 1=Fixed, 2=Head Tracking. */
    fun setSpatialType(seq: Int, type: Int): ProtocolMessage =
        ProtocolMessage(CMD_SET_SPATIAL_TYPE, seq, byteArrayOf(type.toByte()))

    /** `0x041A <codec> <hiRes> 00`. */
    fun setCodec(seq: Int, codec: AudioCodec, hiRes: Boolean): ProtocolMessage {
        val hiResByte = if (hiRes && (codec == AudioCodec.LDAC || codec == AudioCodec.LHDC_V5)) 1 else 0
        return ProtocolMessage(CMD_SET_CODEC, seq, byteArrayOf(codec.wireId.toByte(), hiResByte.toByte(), 0))
    }

    /** `0x0427 <level 1..10>`. */
    fun setAlertVolume(seq: Int, level: Int): ProtocolMessage =
        ProtocolMessage(CMD_SET_ALERT_VOLUME, seq, byteArrayOf(level.coerceIn(1, 10).toByte()))

    /** `0x042D <level 1..5>`. */
    fun setTapLevel(seq: Int, level: Int): ProtocolMessage =
        ProtocolMessage(CMD_SET_TAP_LEVEL, seq, byteArrayOf(level.coerceIn(1, 5).toByte()))

    /** `0x0407 <01|00>`. */
    fun setVolumeEnhancer(seq: Int, enabled: Boolean): ProtocolMessage =
        ProtocolMessage(CMD_SET_VOLUME_ENHANCER, seq, byteArrayOf(if (enabled) 1 else 0))

    /** realme Link device action (`0x040B`): MAC in reversed list order, action last (0=disc, 1=conn, 2=forget). */
    fun deviceActionRealme(seq: Int, macWrittenOrder: ByteArray, action: DeviceAction): ProtocolMessage {
        val actByte = when (action) {
            DeviceAction.DISCONNECT -> 0
            DeviceAction.CONNECT -> 1
            DeviceAction.FORGET -> 2
        }
        val payload = ByteArray(8)
        payload[0] = 1
        for (i in 0 until 6) payload[1 + i] = macWrittenOrder[5 - i]
        payload[7] = actByte.toByte()
        return ProtocolMessage(CMD_DEVICE_ACTION_REALME, seq, payload)
    }

    /** HeyMelody device manager (`0x0429`): MAC in written order, action first (1=conn, 2=disc, 3=forget). */
    fun deviceActionHeyMelody(seq: Int, macWrittenOrder: ByteArray, action: DeviceAction): ProtocolMessage {
        val actByte = when (action) {
            DeviceAction.CONNECT -> 1
            DeviceAction.DISCONNECT -> 2
            DeviceAction.FORGET -> 3
        }
        val payload = ByteArray(7)
        payload[0] = actByte.toByte()
        System.arraycopy(macWrittenOrder, 0, payload, 1, 6)
        return ProtocolMessage(CMD_MULTI_CONNECT, seq, payload)
    }

    /** Reply to `0x0500` time request: `0x8500 <seq> 00 <unix seconds u32 LE>`. */
    fun timeReply(reqSeq: Int, unixSeconds: Long = System.currentTimeMillis() / 1000L): ProtocolMessage {
        val s = unixSeconds.toInt()
        val payload = byteArrayOf(
            0,
            (s and 0xFF).toByte(),
            ((s shr 8) and 0xFF).toByte(),
            ((s shr 16) and 0xFF).toByte(),
            ((s shr 24) and 0xFF).toByte()
        )
        return ProtocolMessage(0x8500, reqSeq, payload)
    }
}
