package app.realmepods.companion.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothSocket
import android.util.Log
import app.realmepods.companion.protocol.CapabilityBitmap
import app.realmepods.companion.protocol.DecodedEvent
import app.realmepods.companion.protocol.OppoCommands
import app.realmepods.companion.protocol.OppoDecoder
import app.realmepods.companion.protocol.ProtocolMessage
import app.realmepods.companion.protocol.RealmeModelProfile
import app.realmepods.companion.protocol.WireCodec
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.UUID
import java.util.concurrent.atomic.AtomicInteger

/**
 * Classic Bluetooth RFCOMM transport for OPPO / OnePlus / realme earbuds.
 *
 * Follows docs/OPPO-PROTOCOL.md §1 & §6:
 * - UUID priority: 079A (secure) → 1107 (secure) → 079A (insecure) → 1107 (insecure) → 1101 SPP (if vendor UUIDs absent) → channel 15 reflection
 * - 12 s watchdog on blocking connect() calls
 * - Automatic 0x8500 reply to 0x0500 clock requests
 * - Clean lid-close detection to avoid pointless reconnect loops
 */
class RealmeBluetoothManager(
    private val adapter: BluetoothAdapter?,
    private val onEvent: (DecodedEvent) -> Unit,
    private val onConnected: (BluetoothDevice) -> Unit,
    private val onDisconnected: (reason: String, caseClosed: Boolean) -> Unit,
    private val onLog: (direction: String, message: String) -> Unit,
    private val modelProvider: () -> RealmeModelProfile
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val writeMutex = Mutex()
    private val seqCounter = AtomicInteger(1)
    private val reassembler = WireCodec.Reassembler()

    @Volatile
    private var socket: BluetoothSocket? = null

    @Volatile
    private var outputStream: OutputStream? = null

    @Volatile
    private var connectJob: Job? = null

    @Volatile
    private var readerJob: Job? = null

    @Volatile
    private var initJob: Job? = null

    @Volatile
    private var caseClosedFlag = false

    val isConnected: Boolean
        get() = socket?.isConnected == true

    fun nextSeq(): Int {
        val next = seqCounter.updateAndGet { if (it >= 0xDF) 1 else it + 1 }
        return next and 0xFF
    }

    @SuppressLint("MissingPermission")
    fun connect(device: BluetoothDevice) {
        disconnect(notify = false)
        caseClosedFlag = false
        reassembler.reset()

        connectJob = scope.launch {
            onLog("SYS", "Connecting to ${device.safeName()} (${device.address})…")
            try {
                adapter?.cancelDiscovery()
            } catch (_: SecurityException) {
            }

            val attempts = buildConnectAttempts(device)
            var opened: BluetoothSocket? = null
            for ((label, creator) in attempts) {
                if (!isActive) return@launch
                var candidate: BluetoothSocket? = null
                val watchdog = launch {
                    delay(CONNECT_WATCHDOG_MS)
                    try {
                        candidate?.close()
                    } catch (_: IOException) {
                    }
                }
                try {
                    onLog("SYS", "Trying RFCOMM $label…")
                    candidate = creator()
                    candidate.connect()
                    watchdog.cancel()
                    opened = candidate
                    onLog("SYS", "RFCOMM connected via $label")
                    break
                } catch (e: Exception) {
                    watchdog.cancel()
                    try {
                        candidate?.close()
                    } catch (_: IOException) {
                    }
                    onLog("SYS", "Failed $label: ${e.message ?: e.javaClass.simpleName}")
                }
            }

            val liveSocket = opened
            if (liveSocket == null) {
                onDisconnected("Unable to open RFCOMM control channel. Make sure buds are connected and realme Link isn't holding the link.", false)
                return@launch
            }

            socket = liveSocket
            outputStream = liveSocket.outputStream
            onConnected(device)

            startReader(liveSocket.inputStream)
            startInitSequence()
        }
    }

    fun disconnect(notify: Boolean = true) {
        initJob?.cancel()
        readerJob?.cancel()
        connectJob?.cancel()
        initJob = null
        readerJob = null
        connectJob = null
        val hadSocket = socket != null
        try {
            outputStream?.close()
        } catch (_: IOException) {
        }
        try {
            socket?.close()
        } catch (_: IOException) {
        }
        outputStream = null
        socket = null
        if (notify && hadSocket) {
            onDisconnected("Disconnected", caseClosedFlag)
        }
    }

    fun markCaseClosed() {
        caseClosedFlag = true
    }

    suspend fun send(message: ProtocolMessage) {
        val out = outputStream ?: return
        val frames = WireCodec.encode(message)
        writeMutex.withLock {
            withContext(Dispatchers.IO) {
                try {
                    for (frame in frames) {
                        out.write(frame)
                    }
                    out.flush()
                    onLog("TX", message.toHexSummary())
                } catch (e: IOException) {
                    onLog("SYS", "Write error: ${e.message}")
                    disconnect(notify = true)
                }
            }
        }
    }

    fun sendAsync(message: ProtocolMessage) {
        scope.launch { send(message) }
    }

    private fun startReader(input: InputStream) {
        readerJob = scope.launch {
            val buf = ByteArray(1024)
            try {
                while (isActive) {
                    val read = input.read(buf)
                    if (read <= 0) break
                    val messages = reassembler.push(buf, read)
                    for (msg in messages) {
                        onLog("RX", msg.toHexSummary())
                        val decoded = OppoDecoder.decode(msg)
                        if (decoded is DecodedEvent.TimeRequest) {
                            send(OppoCommands.timeReply(decoded.seq))
                        }
                        if (decoded != null) {
                            onEvent(decoded)
                        }
                    }
                }
            } catch (e: IOException) {
                if (isActive) {
                    onLog("SYS", "Link closed: ${e.message ?: "EOF"}")
                }
            } finally {
                val closedByCase = caseClosedFlag
                disconnect(notify = false)
                onDisconnected(if (closedByCase) "Case closed" else "Connection lost", closedByCase)
            }
        }
    }

    private fun startInitSequence() {
        initJob = scope.launch {
            // Spec §6: wait 300 ms, then space queries ~180 ms apart.
            delay(300)
            send(OppoCommands.handshake(nextSeq()))
            delay(180)
            send(OppoCommands.queryProductId(nextSeq()))
            delay(180)
            send(OppoCommands.queryBroadcastCodes(nextSeq()))
            delay(200)
            val model = modelProvider()
            // Subscribe to battery (01), wearing (02), ANC (03), plus optional event codes.
            send(OppoCommands.registerNotify(nextSeq(), listOf(0x01, 0x02, 0x03)))
            delay(180)
            send(OppoCommands.queryFeatures(nextSeq(), model.askFeatureIds))
            delay(180)
            send(OppoCommands.queryAnc(nextSeq(), 1, 1))
            delay(180)
            if (model.hasSmartAnc) {
                send(OppoCommands.queryAnc(nextSeq(), 4, 1))
                delay(160)
            }
            send(OppoCommands.queryBattery())
            delay(160)
            send(OppoCommands.queryWearing())
            delay(160)
            send(OppoCommands.queryGestures(nextSeq()))
            delay(160)
            send(OppoCommands.queryAnc(nextSeq(), 2, 1))
            delay(160)
            send(OppoCommands.queryFirmware(nextSeq()))
            delay(160)
            if (model.hasEq) {
                send(OppoCommands.queryEqCurrent(nextSeq()))
                delay(150)
                send(OppoCommands.queryEqCustom(nextSeq()))
                delay(150)
            }
            if (model.bassBands == 3) {
                send(OppoCommands.queryBassBands(nextSeq()))
                delay(150)
            } else if (model.bassEngine) {
                send(OppoCommands.queryBassLevel(nextSeq()))
                delay(150)
            }
            if (model.hasHiRes) {
                send(OppoCommands.queryCodecList(nextSeq()))
                delay(140)
                send(OppoCommands.queryCodec(nextSeq()))
                delay(140)
            }
            if (model.hasDual) {
                send(OppoCommands.queryDevices(nextSeq()))
                delay(140)
            }
            if (model.spatialToggle) {
                send(OppoCommands.setSpatialSource(nextSeq(), 0))
                delay(120)
            }
        }
    }

    fun sendResubscribe(bitmap: CapabilityBitmap, offered: List<Int>) {
        scope.launch {
            val codes = OppoCommands.notifyCodesFor(bitmap, offered)
            if (codes.isEmpty()) return@launch
            if (bitmap.allows(OppoCommands.CMD_REGISTER_NOTIFY)) {
                send(OppoCommands.registerNotify(nextSeq(), codes))
            } else {
                for (c in codes) {
                    send(OppoCommands.registerOne(nextSeq(), c))
                    delay(100)
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun buildConnectAttempts(device: BluetoothDevice): List<Pair<String, () -> BluetoothSocket>> {
        val list = mutableListOf<Pair<String, () -> BluetoothSocket>>()
        list.add("079A secure" to { device.createRfcommSocketToServiceRecord(UUID_PRIMARY) })
        list.add("1107 secure" to { device.createRfcommSocketToServiceRecord(UUID_SECONDARY) })
        list.add("079A insecure" to { device.createInsecureRfcommSocketToServiceRecord(UUID_PRIMARY) })
        list.add("1107 insecure" to { device.createInsecureRfcommSocketToServiceRecord(UUID_SECONDARY) })

        val uuids = try {
            device.uuids?.map { it.uuid }?.toSet().orEmpty()
        } catch (_: SecurityException) {
            emptySet()
        }
        val offersVendor = uuids.contains(UUID_PRIMARY) || uuids.contains(UUID_SECONDARY)
        if (uuids.isNotEmpty() && !offersVendor) {
            list.add("1101 SPP secure" to { device.createRfcommSocketToServiceRecord(UUID_SPP) })
            list.add("1101 SPP insecure" to { device.createInsecureRfcommSocketToServiceRecord(UUID_SPP) })
        }

        list.add("channel 15 reflection" to { createReflectionSocket(device, 15) })
        return list
    }

    private fun createReflectionSocket(device: BluetoothDevice, channel: Int): BluetoothSocket {
        val method = device.javaClass.getMethod("createRfcommSocket", Int::class.javaPrimitiveType)
        return method.invoke(device, channel) as BluetoothSocket
    }

    @SuppressLint("MissingPermission")
    private fun BluetoothDevice.safeName(): String = try {
        name ?: address
    } catch (_: SecurityException) {
        address
    }

    companion object {
        private const val TAG = "RealmeBtMgr"
        private const val CONNECT_WATCHDOG_MS = 12_000L

        val UUID_PRIMARY: UUID = UUID.fromString("0000079A-D102-11E1-9B23-00025B00A5A5")
        val UUID_SECONDARY: UUID = UUID.fromString("00001107-D102-11E1-9B23-00025B00A5A5")
        val UUID_SPP: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
    }
}
