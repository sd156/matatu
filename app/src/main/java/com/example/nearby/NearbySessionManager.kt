package com.example.nearby

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.net.wifi.WifiManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.Inet4Address
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.security.SecureRandom

data class DiscoveredNearbyTable(
    val serviceName: String,
    val displayName: String,
    val hostAddress: String,
    val port: Int
)

enum class NearbyLinkStatus {
    IDLE,
    HOSTING,
    SCANNING,
    CONNECTING,
    CONNECTED,
    ERROR
}

data class NearbySessionState(
    val status: NearbyLinkStatus = NearbyLinkStatus.IDLE,
    val isHost: Boolean = false,
    val hostIp: String = "",
    val hostPort: Int = 0,
    val joinPin: String = "",
    val hostName: String = "",
    val guestName: String = "",
    val discoveredTables: List<DiscoveredNearbyTable> = emptyList(),
    val errorMessage: String? = null
)

sealed interface NearbyIncomingEvent {
    data class PeerJoined(val guestName: String) : NearbyIncomingEvent
    data class Welcome(val hostName: String, val guestName: String, val seatIndex: Int) : NearbyIncomingEvent
    data class RawMessage(val json: JSONObject) : NearbyIncomingEvent
    data class PeerDisconnected(val reason: String) : NearbyIncomingEvent
}

class NearbySessionManager(context: Context) {

    private val appContext = context.applicationContext
    private val nsdManager = appContext.getSystemService(Context.NSD_SERVICE) as? NsdManager
    private val wifiManager = appContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val secureRandom = SecureRandom()

    private val _sessionState = MutableStateFlow(NearbySessionState())
    val sessionState: StateFlow<NearbySessionState> = _sessionState.asStateFlow()

    private val _events = MutableSharedFlow<NearbyIncomingEvent>(extraBufferCapacity = 32)
    val events: SharedFlow<NearbyIncomingEvent> = _events.asSharedFlow()

    private var serverSocket: ServerSocket? = null
    private var activeSocket: Socket? = null
    private var writer: BufferedWriter? = null
    private var registrationListener: NsdManager.RegistrationListener? = null
    private var discoveryListener: NsdManager.DiscoveryListener? = null
    private var multicastLock: WifiManager.MulticastLock? = null
    private var isHostRole = false
    private var expectedPin = ""

    fun startHosting(hostDisplayName: String) {
        stop()
        isHostRole = true
        val cleanHostName = NearbyProtocol.sanitizeName(hostDisplayName, "Host")
        val pin = (NearbyProtocol.DEFAULT_PIN_MIN + secureRandom.nextInt(9000)).toString()
        expectedPin = pin

        scope.launch {
            runCatching {
                val server = ServerSocket(0)
                serverSocket = server
                val port = server.localPort
                val localIp = findLocalLanIpv4().orEmpty()

                _sessionState.value = NearbySessionState(
                    status = NearbyLinkStatus.HOSTING,
                    isHost = true,
                    hostIp = localIp,
                    hostPort = port,
                    joinPin = pin,
                    hostName = cleanHostName
                )

                registerNsdService(cleanHostName, port)

                val client = server.accept()
                client.soTimeout = 0
                activeSocket = client
                val reader = BufferedReader(InputStreamReader(client.getInputStream(), Charsets.UTF_8))
                val out = BufferedWriter(OutputStreamWriter(client.getOutputStream(), Charsets.UTF_8))
                writer = out

                val firstLine = readBoundedLine(reader)
                val helloObj = firstLine?.let { runCatching { JSONObject(it) }.getOrNull() }
                if (helloObj == null || helloObj.optString("t") != NearbyProtocol.TYPE_HELLO) {
                    sendInternal(NearbyProtocol.encodeError("Invalid handshake"))
                    stop()
                    return@launch
                }

                val providedPin = helloObj.optString("pin", "")
                if (!NearbyProtocol.isValidPin(providedPin) || providedPin != expectedPin) {
                    sendInternal(NearbyProtocol.encodeError("Incorrect table PIN"))
                    _sessionState.update { it.copy(errorMessage = "A phone tried an incorrect PIN") }
                    runCatching { client.close() }
                    activeSocket = null
                    writer = null
                    // Restart listening cleanly so the real friend can still connect
                    startHosting(cleanHostName)
                    return@launch
                }

                val guestName = NearbyProtocol.sanitizeName(helloObj.optString("name", "Friend"), "Friend")
                unregisterNsdService()

                sendInternal(NearbyProtocol.encodeWelcome(cleanHostName, guestName, seatIndex = 1))
                _sessionState.update {
                    it.copy(
                        status = NearbyLinkStatus.CONNECTED,
                        guestName = guestName,
                        errorMessage = null
                    )
                }
                _events.tryEmit(NearbyIncomingEvent.PeerJoined(guestName))

                readLoop(reader)
            }.onFailure { err ->
                if (_sessionState.value.status != NearbyLinkStatus.IDLE) {
                    _sessionState.update {
                        it.copy(
                            status = NearbyLinkStatus.ERROR,
                            errorMessage = err.message ?: "Could not open local table"
                        )
                    }
                }
            }
        }
    }

    fun startDiscovery() {
        stopDiscoveryOnly()
        acquireMulticastLock()
        _sessionState.update {
            it.copy(
                status = NearbyLinkStatus.SCANNING,
                discoveredTables = emptyList(),
                errorMessage = null
            )
        }

        val manager = nsdManager ?: run {
            _sessionState.update {
                it.copy(
                    status = NearbyLinkStatus.ERROR,
                    errorMessage = "Local discovery unavailable — enter IP & PIN manually"
                )
            }
            return
        }

        val listener = object : NsdManager.DiscoveryListener {
            override fun onStartDiscoveryFailed(serviceType: String?, errorCode: Int) {
                _sessionState.update {
                    it.copy(errorMessage = "Scan unavailable — enter host IP & PIN directly")
                }
            }

            override fun onStopDiscoveryFailed(serviceType: String?, errorCode: Int) = Unit
            override fun onDiscoveryStarted(serviceType: String?) = Unit
            override fun onDiscoveryStopped(serviceType: String?) = Unit

            override fun onServiceFound(serviceInfo: NsdServiceInfo?) {
                val info = serviceInfo ?: return
                if (!info.serviceType.contains("_matatu")) return
                runCatching {
                    manager.resolveService(info, object : NsdManager.ResolveListener {
                        override fun onResolveFailed(si: NsdServiceInfo?, errorCode: Int) = Unit
                        override fun onServiceResolved(resolved: NsdServiceInfo?) {
                            val r = resolved ?: return
                            val addr = r.host?.hostAddress ?: return
                            if (!NearbyProtocol.isPrivateLanIp(addr)) return
                            val rawName = r.serviceName ?: "Matatu Table"
                            val displayName = rawName.removePrefix("Matatu-").replace("_", " ").trim().ifEmpty { "Nearby Table" }
                            val entry = DiscoveredNearbyTable(
                                serviceName = rawName,
                                displayName = displayName,
                                hostAddress = addr,
                                port = r.port
                            )
                            _sessionState.update { state ->
                                val filtered = state.discoveredTables.filterNot { it.hostAddress == entry.hostAddress && it.port == entry.port }
                                state.copy(discoveredTables = filtered + entry)
                            }
                        }
                    })
                }
            }

            override fun onServiceLost(serviceInfo: NsdServiceInfo?) {
                val name = serviceInfo?.serviceName ?: return
                _sessionState.update { state ->
                    state.copy(discoveredTables = state.discoveredTables.filterNot { it.serviceName == name })
                }
            }
        }

        discoveryListener = listener
        runCatching {
            manager.discoverServices(NearbyProtocol.SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, listener)
        }.onFailure {
            _sessionState.update {
                it.copy(errorMessage = "Could not start scan — enter IP & PIN directly")
            }
        }
    }

    fun joinHost(hostIp: String, port: Int, pin: String, guestName: String) {
        val cleanIp = hostIp.trim()
        val cleanPin = pin.filter(Char::isDigit).take(4)
        val cleanGuest = NearbyProtocol.sanitizeName(guestName, "Friend")

        if (!NearbyProtocol.isPrivateLanIp(cleanIp)) {
            _sessionState.update {
                it.copy(errorMessage = "Enter a local Wi-Fi or Hotspot IP (e.g. 192.168.43.1)")
            }
            return
        }
        if (port !in 1024..65535) {
            _sessionState.update { it.copy(errorMessage = "Invalid table port") }
            return
        }
        if (!NearbyProtocol.isValidPin(cleanPin)) {
            _sessionState.update { it.copy(errorMessage = "Enter the 4-digit table PIN") }
            return
        }

        stopDiscoveryOnly()
        isHostRole = false
        _sessionState.update {
            it.copy(
                status = NearbyLinkStatus.CONNECTING,
                isHost = false,
                hostIp = cleanIp,
                hostPort = port,
                joinPin = cleanPin,
                guestName = cleanGuest,
                errorMessage = null
            )
        }

        scope.launch {
            runCatching {
                val socket = Socket()
                socket.connect(InetSocketAddress(cleanIp, port), 5000)
                activeSocket = socket
                val reader = BufferedReader(InputStreamReader(socket.getInputStream(), Charsets.UTF_8))
                val out = BufferedWriter(OutputStreamWriter(socket.getOutputStream(), Charsets.UTF_8))
                writer = out

                sendInternal(NearbyProtocol.encodeHello(cleanGuest, cleanPin))

                val replyLine = readBoundedLine(reader)
                val reply = replyLine?.let { runCatching { JSONObject(it) }.getOrNull() }
                if (reply == null) {
                    throw IllegalStateException("Host did not respond")
                }
                if (reply.optString("t") == NearbyProtocol.TYPE_ERROR) {
                    throw IllegalStateException(reply.optString("msg", "Connection refused"))
                }
                if (reply.optString("t") != NearbyProtocol.TYPE_WELCOME) {
                    throw IllegalStateException("Unexpected reply from host")
                }

                val hName = NearbyProtocol.sanitizeName(reply.optString("hostName", "Host"), "Host")
                val gName = NearbyProtocol.sanitizeName(reply.optString("guestName", cleanGuest), cleanGuest)
                val seat = reply.optInt("seat", 1).coerceIn(1, 3)

                _sessionState.update {
                    it.copy(
                        status = NearbyLinkStatus.CONNECTED,
                        hostName = hName,
                        guestName = gName,
                        errorMessage = null
                    )
                }
                _events.tryEmit(NearbyIncomingEvent.Welcome(hName, gName, seat))

                readLoop(reader)
            }.onFailure { err ->
                runCatching { activeSocket?.close() }
                activeSocket = null
                writer = null
                _sessionState.update {
                    it.copy(
                        status = NearbyLinkStatus.ERROR,
                        errorMessage = err.message ?: "Could not connect to table"
                    )
                }
            }
        }
    }

    fun sendJson(payload: String) {
        if (payload.toByteArray(Charsets.UTF_8).size > NearbyProtocol.MAX_LINE_BYTES) return
        scope.launch {
            sendInternal(payload)
        }
    }

    private fun sendInternal(payload: String) {
        runCatching {
            val out = writer ?: return
            synchronized(out) {
                out.write(payload)
                out.newLine()
                out.flush()
            }
        }
    }

    private fun readLoop(reader: BufferedReader) {
        try {
            while (true) {
                val line = readBoundedLine(reader) ?: break
                val obj = runCatching { JSONObject(line) }.getOrNull() ?: continue
                _events.tryEmit(NearbyIncomingEvent.RawMessage(obj))
            }
        } finally {
            val wasConnected = _sessionState.value.status == NearbyLinkStatus.CONNECTED
            stop()
            if (wasConnected) {
                _events.tryEmit(NearbyIncomingEvent.PeerDisconnected("Friend left the table"))
            }
        }
    }

    private fun readBoundedLine(reader: BufferedReader): String? {
        val sb = StringBuilder()
        while (true) {
            val ch = reader.read()
            if (ch == -1) return if (sb.isNotEmpty()) sb.toString() else null
            if (ch == '\n'.code) return sb.toString()
            if (ch == '\r'.code) continue
            if (sb.length >= NearbyProtocol.MAX_LINE_BYTES) {
                throw IllegalStateException("Message exceeded safe limit")
            }
            sb.append(ch.toChar())
        }
    }

    private fun registerNsdService(hostName: String, port: Int) {
        val manager = nsdManager ?: return
        acquireMulticastLock()
        val info = NsdServiceInfo().apply {
            serviceName = "Matatu-${hostName.replace(" ", "_")}"
            serviceType = NearbyProtocol.SERVICE_TYPE
            setPort(port)
        }
        val listener = object : NsdManager.RegistrationListener {
            override fun onServiceRegistered(serviceInfo: NsdServiceInfo?) = Unit
            override fun onRegistrationFailed(serviceInfo: NsdServiceInfo?, errorCode: Int) = Unit
            override fun onServiceUnregistered(serviceInfo: NsdServiceInfo?) = Unit
            override fun onUnregistrationFailed(serviceInfo: NsdServiceInfo?, errorCode: Int) = Unit
        }
        registrationListener = listener
        runCatching {
            manager.registerService(info, NsdManager.PROTOCOL_DNS_SD, listener)
        }
    }

    private fun unregisterNsdService() {
        val listener = registrationListener ?: return
        registrationListener = null
        runCatching { nsdManager?.unregisterService(listener) }
    }

    private fun stopDiscoveryOnly() {
        val listener = discoveryListener ?: return
        discoveryListener = null
        runCatching { nsdManager?.stopServiceDiscovery(listener) }
    }

    private fun acquireMulticastLock() {
        if (multicastLock?.isHeld == true) return
        runCatching {
            val lock = wifiManager?.createMulticastLock("matatu_nearby_lock")?.apply {
                setReferenceCounted(false)
                acquire()
            }
            multicastLock = lock
        }
    }

    private fun releaseMulticastLock() {
        runCatching {
            if (multicastLock?.isHeld == true) multicastLock?.release()
        }
        multicastLock = null
    }

    fun findLocalLanIpv4(): String? {
        return runCatching {
            val interfaces = NetworkInterface.getNetworkInterfaces()?.toList().orEmpty()
            for (iface in interfaces) {
                if (!iface.isUp || iface.isLoopback) continue
                for (addr in iface.inetAddresses.toList()) {
                    if (addr is Inet4Address && !addr.isLoopbackAddress) {
                        val ip = addr.hostAddress.orEmpty()
                        if (NearbyProtocol.isPrivateLanIp(ip)) return@runCatching ip
                    }
                }
            }
            null
        }.getOrNull()
    }

    fun stop() {
        unregisterNsdService()
        stopDiscoveryOnly()
        releaseMulticastLock()
        runCatching { activeSocket?.close() }
        runCatching { serverSocket?.close() }
        activeSocket = null
        serverSocket = null
        writer = null
        _sessionState.update {
            NearbySessionState(status = NearbyLinkStatus.IDLE)
        }
    }

    fun release() {
        stop()
        scope.cancel()
    }
}
