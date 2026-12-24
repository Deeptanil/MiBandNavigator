package com.satvik.mibandnavigator

import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.SocketException
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

/**
 * Lightweight, zero-dependency localhost HTTP server (127.0.0.1) for the
 * optional Zepp OS Mini-App bridge (Amazfit Zepp App).
 *
 * Designed for zero overhead when unused:
 * - Never started unless the user enables the Zepp OS Mini-App bridge AND a
 *   Zepp OS-capable band profile is active AND navigation is currently running.
 * - Stopped immediately when navigation ends or the service is destroyed.
 * - Pre-serializes UTF-8 JSON bytes on update so HTTP reads do no JSON work.
 */
class ZeppLocalNavServer(
    private val port: Int = DEFAULT_PORT,
    private val appVersion: String = "1.13.0"
) {
    private val running = AtomicBoolean(false)
    private val seq = AtomicInteger(0)

    @Volatile
    private var serverSocket: ServerSocket? = null

    @Volatile
    private var acceptThread: Thread? = null

    @Volatile
    private var lastPayloadKey: String = ""

    @Volatile
    private var currentNavJsonBytes: ByteArray = INACTIVE_JSON.toByteArray(Charsets.UTF_8)

    val boundPort: Int
        get() = serverSocket?.localPort ?: port

    val isRunning: Boolean
        get() = running.get()

    @Synchronized
    fun start(): Boolean {
        if (running.get()) return true
        return try {
            val socket = ServerSocket(port, 8, InetAddress.getByName("127.0.0.1"))
            serverSocket = socket
            running.set(true)
            val thread = Thread({ acceptLoop(socket) }, "ZeppLocalNavServer").apply {
                isDaemon = true
                start()
            }
            acceptThread = thread
            true
        } catch (_: Exception) {
            running.set(false)
            serverSocket = null
            false
        }
    }

    @Synchronized
    fun stop() {
        running.set(false)
        lastPayloadKey = ""
        currentNavJsonBytes = INACTIVE_JSON.toByteArray(Charsets.UTF_8)
        try {
            serverSocket?.close()
        } catch (_: Exception) {
        }
        serverSocket = null
        acceptThread?.interrupt()
        acceptThread = null
    }

    fun updateNavigation(
        navData: NavData,
        showRoadName: Boolean,
        showEta: Boolean,
        alert: Boolean,
        alertCount: Int,
        nowMs: Long = System.currentTimeMillis()
    ) {
        val action = formatActionTag(navData.direction)
        val distance = formatDistanceTag(navData.distance, navData.distanceMeters)
        val eta = if (showEta) ArrowArt.formatTimeLeft(navData.eta) else ""
        val road = if (showRoadName) ArrowArt.truncateRoadName(navData.roadName, maxLength = 24) else ""
        val next = navData.nextInstruction.take(18)

        val payloadKey = listOf(
            navData.direction.name,
            navData.roundaboutDirection?.name.orEmpty(),
            navData.exitNumber?.toString().orEmpty(),
            distance,
            eta,
            road,
            next,
            if (alert) "1:$alertCount" else "0"
        ).joinToString("|")

        val nextSeq = if (payloadKey != lastPayloadKey) {
            lastPayloadKey = payloadKey
            seq.incrementAndGet()
        } else {
            seq.get()
        }

        val json = buildNavJson(
            active = true,
            seq = nextSeq,
            direction = navData.direction.name,
            roundaboutDirection = navData.roundaboutDirection?.name,
            exitNumber = navData.exitNumber,
            action = action,
            distance = distance,
            distanceMeters = navData.distanceMeters,
            eta = eta,
            road = road,
            next = next,
            alert = alert,
            alertCount = if (alert) alertCount.coerceAtLeast(1) else 0,
            updatedAt = nowMs
        )
        currentNavJsonBytes = json.toByteArray(Charsets.UTF_8)
    }

    fun clearNavigation() {
        lastPayloadKey = ""
        val nextSeq = seq.incrementAndGet()
        currentNavJsonBytes = """{"active":false,"seq":$nextSeq}""".toByteArray(Charsets.UTF_8)
    }

    private fun acceptLoop(socket: ServerSocket) {
        while (running.get() && !socket.isClosed) {
            try {
                val client = socket.accept()
                handleClient(client)
            } catch (_: SocketException) {
                break
            } catch (_: Exception) {
                if (!running.get()) break
            }
        }
    }

    private fun handleClient(client: Socket) {
        client.use { sock ->
            try {
                sock.soTimeout = 1500
                val reader = BufferedReader(InputStreamReader(sock.getInputStream(), Charsets.UTF_8))
                val requestLine = reader.readLine() ?: return
                val parts = requestLine.split(" ")
                val path = parts.getOrNull(1)?.substringBefore('?') ?: "/"

                val (status, bodyBytes) = when (path) {
                    "/nav" -> "200 OK" to currentNavJsonBytes
                    "/health" -> "200 OK" to """{"ok":true,"version":"${escapeJson(appVersion)}"}""".toByteArray(Charsets.UTF_8)
                    else -> "404 Not Found" to """{"error":"not_found"}""".toByteArray(Charsets.UTF_8)
                }

                val header = buildString {
                    append("HTTP/1.1 ").append(status).append("\r\n")
                    append("Content-Type: application/json; charset=utf-8\r\n")
                    append("Content-Length: ").append(bodyBytes.size).append("\r\n")
                    append("Cache-Control: no-store\r\n")
                    append("Access-Control-Allow-Origin: *\r\n")
                    append("Connection: close\r\n\r\n")
                }.toByteArray(Charsets.US_ASCII)

                val out = sock.getOutputStream()
                out.write(header)
                out.write(bodyBytes)
                out.flush()
            } catch (_: Exception) {
                // Ignore transient client disconnects
            }
        }
    }

    companion object {
        const val DEFAULT_PORT = 47892
        const val PREF_ZEPP_BRIDGE_ENABLED = "zepp_os_bridge_enabled"
        private const val INACTIVE_JSON = """{"active":false,"seq":0}"""

        internal fun buildNavJson(
            active: Boolean,
            seq: Int,
            direction: String,
            roundaboutDirection: String?,
            exitNumber: Int?,
            action: String,
            distance: String,
            distanceMeters: Int?,
            eta: String,
            road: String,
            next: String,
            alert: Boolean,
            alertCount: Int,
            updatedAt: Long
        ): String {
            val rndDirJson = if (roundaboutDirection != null) "\"${escapeJson(roundaboutDirection)}\"" else "null"
            val exitJson = exitNumber?.toString() ?: "null"
            val distMetersJson = distanceMeters?.toString() ?: "null"
            return buildString {
                append('{')
                append("\"active\":").append(active)
                append(",\"seq\":").append(seq)
                append(",\"direction\":\"").append(escapeJson(direction)).append('"')
                append(",\"roundaboutDirection\":").append(rndDirJson)
                append(",\"exitNumber\":").append(exitJson)
                append(",\"action\":\"").append(escapeJson(action)).append('"')
                append(",\"distance\":\"").append(escapeJson(distance)).append('"')
                append(",\"distanceMeters\":").append(distMetersJson)
                append(",\"eta\":\"").append(escapeJson(eta)).append('"')
                append(",\"road\":\"").append(escapeJson(road)).append('"')
                append(",\"next\":\"").append(escapeJson(next)).append('"')
                append(",\"alert\":").append(alert)
                append(",\"alertCount\":").append(alertCount)
                append(",\"updatedAt\":").append(updatedAt)
                append('}')
            }
        }

        internal fun escapeJson(raw: String): String {
            val sb = StringBuilder(raw.length)
            for (ch in raw) {
                when (ch) {
                    '\\' -> sb.append("\\\\")
                    '"' -> sb.append("\\\"")
                    '\n' -> sb.append("\\n")
                    '\r' -> sb.append("\\r")
                    '\t' -> sb.append("\\t")
                    else -> if (ch.code < 0x20) sb.append(' ') else sb.append(ch)
                }
            }
            return sb.toString()
        }

        private fun formatDistanceTag(rawDistance: String, distanceMeters: Int?): String {
            val trimmed = rawDistance.trim()
            if (trimmed.equals("now", ignoreCase = true) ||
                trimmed.equals("arriving", ignoreCase = true) ||
                distanceMeters == 0
            ) {
                return "NOW"
            }
            val distMatch = Regex("(?i)\\b(\\d+(?:\\.\\d+)?\\s*(?:km|m|mi|ft))\\b").find(trimmed)
            if (distMatch != null) {
                return distMatch.groupValues[1].replace(Regex("\\s+"), "").uppercase()
            }
            if (distanceMeters != null) {
                return if (distanceMeters >= 1000) {
                    "${"%.1f".format(distanceMeters / 1000.0)}KM"
                } else {
                    "${distanceMeters}M"
                }
            }
            return ""
        }

        private fun formatActionTag(direction: NavDirection): String = when (direction) {
            NavDirection.TURN_LEFT, NavDirection.TURN_RIGHT -> "TURN"
            NavDirection.SHARP_LEFT, NavDirection.SHARP_RIGHT -> "SHARP"
            NavDirection.SLIGHT_LEFT, NavDirection.SLIGHT_RIGHT -> "SLIGHT"
            NavDirection.STRAIGHT -> "STRAIGHT"
            NavDirection.U_TURN, NavDirection.U_TURN_LEFT, NavDirection.U_TURN_RIGHT -> "UTURN"
            NavDirection.ROUNDABOUT -> "ROUNDABOUT"
            NavDirection.MERGE -> "MERGE"
            NavDirection.KEEP_LEFT, NavDirection.KEEP_RIGHT -> "KEEP"
            NavDirection.RAMP_LEFT, NavDirection.RAMP_RIGHT -> "RAMP"
            NavDirection.FLYOVER -> "FLYOVER"
            NavDirection.ARRIVE, NavDirection.ARRIVE_LEFT, NavDirection.ARRIVE_RIGHT -> "ARRIVE"
            NavDirection.UNKNOWN -> "NAV"
        }
    }
}
