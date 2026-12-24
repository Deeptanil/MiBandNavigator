package com.satvik.mibandnavigator

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.HttpURLConnection
import java.net.URL

class ZeppLocalNavServerTest {

    @Test
    fun servesHealthAndNavJsonAndStopsCleanly() {
        val server = ZeppLocalNavServer(port = 0, appVersion = "1.13.0")
        assertFalse(server.isRunning)
        assertTrue(server.start())
        assertTrue(server.isRunning)

        try {
            val port = server.boundPort
            val health = httpGet("http://127.0.0.1:$port/health")
            assertTrue(health.contains("\"ok\":true"))
            assertTrue(health.contains("\"version\":\"1.13.0\""))

            val initialNav = httpGet("http://127.0.0.1:$port/nav")
            assertTrue(initialNav.contains("\"active\":false"))

            val navData = NavData(
                distance = "200 m",
                roadName = "Outer Ring Road",
                direction = NavDirection.ROUNDABOUT,
                eta = "12 mins",
                totalDistance = "3.4 km",
                distanceMeters = 200,
                exitNumber = 3,
                roundaboutDirection = NavDirection.SLIGHT_RIGHT
            )
            server.updateNavigation(
                navData = navData,
                showRoadName = true,
                showEta = true,
                alert = true,
                alertCount = 1,
                nowMs = 123456789L
            )
            val firstNav = httpGet("http://127.0.0.1:$port/nav")
            assertTrue(firstNav.contains("\"active\":true"))
            assertTrue(firstNav.contains("\"seq\":1"))
            assertTrue(firstNav.contains("\"direction\":\"ROUNDABOUT\""))
            assertTrue(firstNav.contains("\"roundaboutDirection\":\"SLIGHT_RIGHT\""))
            assertTrue(firstNav.contains("\"exitNumber\":3"))
            assertTrue(firstNav.contains("\"distance\":\"200M\""))
            assertTrue(firstNav.contains("\"eta\":\"12 mins\""))
            assertTrue(firstNav.contains("\"road\":\"Outer Ring Road\""))

            // Identical update should not bump seq
            server.updateNavigation(
                navData = navData,
                showRoadName = true,
                showEta = true,
                alert = true,
                alertCount = 1,
                nowMs = 123456999L
            )
            val secondNav = httpGet("http://127.0.0.1:$port/nav")
            assertTrue(secondNav.contains("\"seq\":1"))

            server.clearNavigation()
            val clearedNav = httpGet("http://127.0.0.1:$port/nav")
            assertTrue(clearedNav.contains("\"active\":false"))
            assertTrue(clearedNav.contains("\"seq\":2"))
        } finally {
            server.stop()
        }
        assertFalse(server.isRunning)
    }

    @Test
    fun escapesJsonSpecialCharacters() {
        assertEquals("MG \\\"Rd\\\"\\nLine", ZeppLocalNavServer.escapeJson("MG \"Rd\"\nLine"))
    }

    private fun httpGet(url: String): String {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.connectTimeout = 2000
        conn.readTimeout = 2000
        conn.requestMethod = "GET"
        return conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
    }
}
