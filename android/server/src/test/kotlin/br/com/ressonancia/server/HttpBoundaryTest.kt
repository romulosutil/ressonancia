package br.com.ressonancia.server

import br.com.ressonancia.core.remote.*
import org.junit.Assert.*
import org.junit.Test
import java.net.HttpURLConnection
import java.net.URI
import java.nio.file.Files

class HttpBoundaryTest {
    private fun request(server: RemoteServer, method: String, path: String, body: String? = null, contentType: String = "application/json"): Pair<Int, String> {
        val conn = URI("http://127.0.0.1:${server.port}$path").toURL().openConnection() as HttpURLConnection
        try {
            conn.requestMethod = method; conn.connectTimeout = 3000; conn.readTimeout = 3000
            conn.setRequestProperty("Authorization", "Bearer ${"a".repeat(64)}")
            if (body != null) { conn.doOutput = true; conn.setRequestProperty("Content-Type", contentType); conn.outputStream.use { it.write(body.toByteArray()) } }
            val status = conn.responseCode
            assertEquals("no-store", conn.getHeaderField("Cache-Control"))
            return status to (if (status < 400) conn.inputStream else conn.errorStream).bufferedReader().use { it.readText() }
        } finally { conn.disconnect() }
    }
    @Test fun malformedRequestsAndOversizedBodiesCannotReachRoomState() {
        val store = RoomStore(Files.createTempDirectory("http-boundary"))
        RemoteServer(RoomService(store), port = 0).use { server ->
            server.start()
            assertEquals(200, request(server, "GET", "/health").first)
            assertEquals(404, request(server, "GET", "/remote-data").first)
            assertEquals(404, request(server, "POST", "/v1/rooms/../join", "{}").first)
            assertEquals(400, request(server, "POST", "/v1/rooms", "{bad").first)
            assertEquals(400, request(server, "POST", "/v1/rooms", "{\"requestId\":\"abcdefghijklmnop\",\"seed\":5}").first)
            assertEquals(413, request(server, "POST", "/v1/rooms", " ".repeat(32769)).first)
            assertEquals(415, request(server, "POST", "/v1/rooms", "{}", "text/plain").first)
            assertTrue(store.loadAll().isEmpty())
        }
    }
    @Test fun pollAndCommandRequestsHaveBoundedRate() {
        RemoteServer(RoomService(RoomStore(Files.createTempDirectory("http-rate"))), port = 0, requestLimit = 2).use { server ->
            server.start()
            assertEquals(200, request(server, "GET", "/health").first)
            assertEquals(200, request(server, "GET", "/health").first)
            assertEquals(429, request(server, "GET", "/health").first)
        }
    }
}
