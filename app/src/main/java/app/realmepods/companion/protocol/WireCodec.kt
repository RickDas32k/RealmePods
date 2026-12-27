package app.realmepods.companion.protocol

/**
 * Link-layer framing for the OPPO / OnePlus / realme RFCOMM protocol.
 *
 * Frame layout:
 *   AA <TotalLen LEB128> <Slice> 00 [<Fsn>] <Cmd u16 LE> <Seq> <PayLen u16 LE> <Payload...>
 *
 * Handles:
 * - LEB128 TotalLen encoding/decoding (1-3 bytes)
 * - Outgoing slicing when frame exceeds [BUDGET] (660 bytes)
 * - Incoming reassembly across slices (01 first, 02 middle, 03 last)
 * - Slice 08 whole-frame flag (used by realme Buds T310 / Wireless Z3 pushes)
 * - Noise skipping & invalid-length resynchronization without stalling
 */
object WireCodec {
    const val FRAME_START: Byte = 0xAA.toByte()
    const val DEFAULT_BUDGET: Int = 660
    const val MAX_FRAME_LEN: Int = 4096

    /** Encode a [ProtocolMessage] into one or more RFCOMM wire frames. */
    fun encode(message: ProtocolMessage, budget: Int = DEFAULT_BUDGET): List<ByteArray> {
        val payload = message.payload
        val body = ByteArray(5 + payload.size)
        body[0] = (message.cmd and 0xFF).toByte()
        body[1] = ((message.cmd shr 8) and 0xFF).toByte()
        body[2] = (message.seq and 0xFF).toByte()
        body[3] = (payload.size and 0xFF).toByte()
        body[4] = ((payload.size shr 8) and 0xFF).toByte()
        if (payload.isNotEmpty()) {
            System.arraycopy(payload, 0, body, 5, payload.size)
        }

        if (frameSize(body.size, sliced = false) <= budget) {
            return listOf(buildFrame(slice = 0, fsn = null, data = body, offset = 0, length = body.size))
        }

        val maxChunk = (budget downTo 1).firstOrNull { frameSize(it, sliced = true) <= budget } ?: 1
        val frames = mutableListOf<ByteArray>()
        var offset = 0
        var fsn = 0
        while (offset < body.size) {
            val end = minOf(offset + maxChunk, body.size)
            val slice = when {
                offset == 0 -> 1
                end == body.size -> 3
                else -> 2
            }
            frames.add(buildFrame(slice = slice, fsn = fsn and 0xFF, data = body, offset = offset, length = end - offset))
            offset = end
            fsn++
        }
        return frames
    }

    private fun buildFrame(slice: Int, fsn: Int?, data: ByteArray, offset: Int, length: Int): ByteArray {
        val innerLen = 2 + (if (fsn != null) 1 else 0) + length
        val lenBytes = encodeLeb128(innerLen)
        val out = ByteArray(1 + lenBytes.size + innerLen)
        var pos = 0
        out[pos++] = FRAME_START
        System.arraycopy(lenBytes, 0, out, pos, lenBytes.size)
        pos += lenBytes.size
        out[pos++] = slice.toByte()
        out[pos++] = 0
        if (fsn != null) {
            out[pos++] = fsn.toByte()
        }
        System.arraycopy(data, offset, out, pos, length)
        return out
    }

    private fun frameSize(dataLen: Int, sliced: Boolean): Int {
        val inner = 2 + (if (sliced) 1 else 0) + dataLen
        return 1 + leb128Size(inner) + inner
    }

    private fun leb128Size(value: Int): Int = when {
        value < (1 shl 7) -> 1
        value < (1 shl 14) -> 2
        else -> 3
    }

    fun encodeLeb128(value: Int): ByteArray {
        var v = value
        val out = ByteArray(leb128Size(v))
        var i = 0
        do {
            val b = v and 0x7F
            v = v ushr 7
            out[i++] = (if (v != 0) b or 0x80 else b).toByte()
        } while (v != 0)
        return out
    }

    /** Returns `(length, bytesConsumed)` or null if incomplete/invalid (all 3 bytes have MSB set). */
    fun readLeb128(buf: ByteArray, start: Int, end: Int): Pair<Int, Int>? {
        var value = 0
        val limit = minOf(3, end - start)
        for (i in 0 until limit) {
            val b = buf[start + i].toInt() and 0xFF
            value = value or ((b and 0x7F) shl (7 * i))
            if ((b and 0x80) == 0) {
                return value to (i + 1)
            }
        }
        return null
    }

    /**
     * Stateful stream reassembler turning arbitrary RFCOMM read chunks into complete [ProtocolMessage]s.
     */
    class Reassembler {
        private var buffer = ByteArray(0)
        private var sliceBuffer: MutableList<Byte>? = null
        var discardedBytes: Int = 0
            private set

        fun push(chunk: ByteArray, length: Int = chunk.size): List<ProtocolMessage> {
            if (length <= 0) return emptyList()
            val combined = ByteArray(buffer.size + length)
            System.arraycopy(buffer, 0, combined, 0, buffer.size)
            System.arraycopy(chunk, 0, combined, buffer.size, length)
            buffer = combined

            val out = mutableListOf<ProtocolMessage>()
            var pos = 0
            while (pos < buffer.size) {
                val start = findFrameStart(buffer, pos)
                if (start == -1) {
                    discardedBytes += (buffer.size - pos)
                    pos = buffer.size
                    break
                }
                if (start > pos) {
                    discardedBytes += (start - pos)
                    pos = start
                }
                if (buffer.size - pos < 2) break

                val lenInfo = readLeb128(buffer, pos + 1, buffer.size)
                if (lenInfo == null) {
                    // 3 continuation bytes with no terminator = noise; drop AA and resync.
                    if (buffer.size - pos >= 4) {
                        discardedBytes++
                        pos++
                        continue
                    }
                    break
                }

                val (frameLen, lenBytes) = lenInfo
                if (frameLen < 2 || frameLen > MAX_FRAME_LEN) {
                    discardedBytes++
                    pos++
                    continue
                }

                val frameEnd = pos + 1 + lenBytes + frameLen
                if (buffer.size < frameEnd) break

                val bodyStart = pos + 1 + lenBytes
                val body = buffer.copyOfRange(bodyStart, frameEnd)
                pos = frameEnd

                handleBody(body)?.let { out.add(it) }
            }

            buffer = if (pos >= buffer.size) ByteArray(0) else buffer.copyOfRange(pos, buffer.size)
            return out
        }

        fun reset() {
            buffer = ByteArray(0)
            sliceBuffer = null
        }

        private fun findFrameStart(buf: ByteArray, from: Int): Int {
            for (i in from until buf.size) {
                if (buf[i] == FRAME_START) return i
            }
            return -1
        }

        private fun handleBody(body: ByteArray): ProtocolMessage? {
            if (body.size < 2) return null
            val slice = body[0].toInt() and 0xFF
            return when (slice) {
                0, 8 -> parseMessage(body, 2)
                1 -> {
                    if (body.size < 3) return null
                    val next = mutableListOf<Byte>()
                    for (i in 3 until body.size) next.add(body[i])
                    sliceBuffer = next
                    null
                }
                2, 3 -> {
                    if (body.size < 3) return null
                    val acc = sliceBuffer ?: return null
                    for (i in 3 until body.size) acc.add(body[i])
                    if (slice == 3) {
                        val assembled = acc.toByteArray()
                        sliceBuffer = null
                        parseMessage(assembled, 0)
                    } else {
                        null
                    }
                }
                else -> null
            }
        }

        private fun parseMessage(data: ByteArray, offset: Int): ProtocolMessage? {
            if (data.size - offset < 5) return null
            val cmd = (data[offset].toInt() and 0xFF) or ((data[offset + 1].toInt() and 0xFF) shl 8)
            val seq = data[offset + 2].toInt() and 0xFF
            val declaredLen = (data[offset + 3].toInt() and 0xFF) or ((data[offset + 4].toInt() and 0xFF) shl 8)
            val restStart = offset + 5
            val available = data.size - restStart
            val payload = data.copyOfRange(restStart, restStart + minOf(declaredLen, available))
            // Keep raw trailing bytes for realme Air 5/6 0x8100 bitmap quirk (PayLen=5, real payload 6-7 bytes).
            val fullTail = if (cmd == 0x8100 && available > declaredLen) {
                data.copyOfRange(restStart, data.size)
            } else {
                payload
            }
            return ProtocolMessage(cmd = cmd, seq = seq, payload = payload, rawPayload = fullTail)
        }
    }
}
