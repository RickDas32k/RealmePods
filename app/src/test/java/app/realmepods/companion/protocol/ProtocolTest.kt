package app.realmepods.companion.protocol

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ProtocolTest {

    @Test
    fun capturedFramesMatchWireSpec() {
        val handshake = WireCodec.encode(OppoCommands.handshake(seq = 1))[0]
        assertArrayEquals(
            byteArrayOf(0xAA.toByte(), 7, 0, 0, 0, 1, 1, 0, 0),
            handshake
        )

        val setAnc = WireCodec.encode(OppoCommands.setAncSlot(seq = 6, slotBit = 0))[0]
        assertArrayEquals(
            byteArrayOf(0xAA.toByte(), 0x0A, 0, 0, 4, 4, 6, 3, 0, 1, 1, 1),
            setAnc
        )

        val battery = WireCodec.encode(OppoCommands.queryBattery())[0]
        assertArrayEquals(
            byteArrayOf(0xAA.toByte(), 0x07, 0, 0, 6, 1, 0xF0.toByte(), 0, 0),
            battery
        )

        val wearing = WireCodec.encode(OppoCommands.queryWearing())[0]
        assertArrayEquals(
            byteArrayOf(0xAA.toByte(), 0x07, 0, 0, 9, 1, 0xF2.toByte(), 0, 0),
            wearing
        )
    }

    @Test
    fun slice08WholeFrameParsesCleanly() {
        val fitPush = byteArrayOf(
            0xAA.toByte(), 0x0C, 0x08, 0x00, 0x04, 0x02, 0x42, 0x05, 0x00, 0x04, 0x01, 0x01, 0x02, 0x01
        )
        val reassembler = WireCodec.Reassembler()
        val msgs = reassembler.push(fitPush)
        assertEquals(1, msgs.size)
        val event = OppoDecoder.decode(msgs[0]) as? DecodedEvent.FitTestResult
        assertNotNull(event)
        assertEquals(1, event?.left)
        assertEquals(1, event?.right)
    }

    @Test
    fun badLengthDoesNotStallReassembler() {
        val good = WireCodec.encode(ProtocolMessage(0x0106, 3, byteArrayOf(0, 1, 1, 0x55)))[0]
        val stream = byteArrayOf(0xAA.toByte(), 0x80.toByte(), 0x80.toByte(), 0x80.toByte()) + good
        val msgs = WireCodec.Reassembler().push(stream)
        assertEquals(1, msgs.size)
        assertEquals(0x0106, msgs[0].cmd)
    }

    @Test
    fun slicingRoundTripWorksAcrossSizes() {
        for (size in listOf(0, 1, 3, 100, 250, 700, 1400)) {
            val payload = ByteArray(size) { it.toByte() }
            val original = ProtocolMessage(cmd = 0x0403, seq = 9, payload = payload)
            val frames = WireCodec.encode(original)
            val reassembler = WireCodec.Reassembler()
            val out = frames.flatMap { reassembler.push(it) }
            assertEquals("size=$size", listOf(original), out)
        }
    }

    @Test
    fun realmeAirBitmapQuirkReadsPastDeclaredPayLen() {
        // Real capture: Air 5 / Air 6 declare PayLen=5 on 0x8100 but emit 7 bytes (extra byte 0x45 sets bit 34 & bit 38).
        val frame = byteArrayOf(
            0xAA.toByte(), 0x0E, 0x00, 0x00,
            0x00, 0x81.toByte(), 0x01,
            0x05, 0x00,
            0x00, 0xBF.toByte(), 0x0F, 0x5A, 0x00, 0x45, 0x70
        )
        val msg = WireCodec.Reassembler().push(frame).single()
        val decoded = OppoDecoder.decode(msg) as? DecodedEvent.BitmapReply
        assertNotNull(decoded)
        assertTrue("Expected custom EQ 0x0418 (bit 34)", decoded!!.bitmap.allows(0x0418))
        assertTrue("Expected BassWave 0x041B (bit 38)", decoded.bitmap.allows(0x041B))
    }

    @Test
    fun batteryAndWearDecodingHandlesChargingUnknownAndFallFlag() {
        val batMsg = ProtocolMessage(0x8106, 0xF0, byteArrayOf(0, 3, 1, 0xD6.toByte(), 2, 0x55, 3, 0xFF.toByte()))
        val batEvent = OppoDecoder.decode(batMsg) as DecodedEvent.BatteryUpdate
        assertEquals(86, batEvent.cells[0].level)
        assertTrue(batEvent.cells[0].charging)
        assertEquals(85, batEvent.cells[1].level)
        assertFalse(batEvent.cells[1].charging)
        assertEquals(0, batEvent.cells[2].level)
        assertFalse(batEvent.cells[2].isKnown)

        val wearPush = ProtocolMessage(0x0204, 1, byteArrayOf(2, 3, 1, 0x0F, 2, 0x00, 3, 0x04))
        val wearEvent = OppoDecoder.decode(wearPush) as DecodedEvent.WearUpdate
        assertTrue(wearEvent.fallenReminder)
        assertEquals(7, wearEvent.parts[0].rawState)
        assertTrue(wearEvent.parts[0].inEar)
        assertTrue(wearEvent.parts[1].isClosedInCase)
        assertTrue(wearEvent.parts[2].isOpenInCase)
    }

    @Test
    fun deviceActionFormatsMatchBothSpecs() {
        val mac = byteArrayOf(0x11, 0x22, 0x33, 0x44, 0x55, 0x66)
        val heyMelody = OppoCommands.deviceActionHeyMelody(1, mac, DeviceAction.FORGET)
        assertEquals(0x0429, heyMelody.cmd)
        assertArrayEquals(byteArrayOf(3, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66), heyMelody.payload)

        val realme = OppoCommands.deviceActionRealme(1, mac, DeviceAction.DISCONNECT)
        assertEquals(0x040B, realme.cmd)
        assertArrayEquals(byteArrayOf(1, 0x66, 0x55, 0x44, 0x33, 0x22, 0x11, 0), realme.payload)
    }

    @Test
    fun realmeModelCatalogLoadsAllModelsAndMatchesBudsAir6() {
        val jsonFile = File("src/main/assets/realme_models.json")
        assertTrue("realme_models.json missing at ${jsonFile.absolutePath}", jsonFile.exists())
        val models = ModelCatalog.parseCatalogJson(jsonFile.readText())
        assertTrue("Expected >= 50 realme/DIZO models, got ${models.size}", models.size >= 50)

        val air6 = ModelCatalog.findModel(models, "063412", "realme Buds Air6")
        assertNotNull(air6)
        assertEquals("realme Buds Air6", air6!!.name)
        assertTrue(air6.hasAnc)
        assertTrue(air6.windMode)
        assertTrue(air6.hasHiRes)
        assertTrue(air6.hasEq)
        assertTrue(air6.hasDual)
        assertTrue(air6.hasWearDetection)
        assertTrue(air6.hasFind)
        assertTrue(air6.bassEngine)
        assertEquals(AncMode.OFF, air6.modeForMask(0x01))
        assertEquals(AncMode.TRANSPARENCY, air6.modeForMask(0x02))
        assertEquals(AncMode.ANC_LIGHT, air6.modeForMask(0x04))
        assertEquals(AncMode.ANC_DEEP, air6.modeForMask(0x08))
        assertEquals(AncMode.ANC_MEDIUM, air6.modeForMask(0x10))
        assertEquals(AncMode.ANC_SMART, air6.modeForMask(0x20))

        val air6Pro = ModelCatalog.findModel(models, "063012", "realme Buds Air6 Pro")
        assertNotNull(air6Pro)
        assertTrue(air6Pro!!.hasSpatial)
        assertTrue(air6Pro.personalAnc)
    }
}
