package br.com.ressonancia.server

import br.com.ressonancia.core.remote.*
import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.encodeToString
import java.net.InetSocketAddress
import java.nio.file.Path
import java.util.concurrent.Executors

/** HTTP behind a TLS reverse proxy for internet use. No public snapshot/debug endpoints. */
class RemoteServer(service: RoomService, host: String = "127.0.0.1", port: Int = 8080, private val requestLimit: Int = 240) : AutoCloseable {
    private val executor = Executors.newFixedThreadPool(8)
    private val http = HttpServer.create(InetSocketAddress(host, port), 32)
    val port: Int get() = http.address.port
    private val limits = mutableMapOf<String, Pair<Long, Int>>()
    init {
        http.executor = executor
        http.createContext("/") { exchange ->
            try {
                enforceLimit(exchange)
                val path = exchange.requestURI.path
                if (exchange.requestMethod == "GET" && path == "/health") {
                    respond(exchange, 200, "{\"status\":\"ok\",\"protocolVersion\":${RemoteProtocol.VERSION},\"minProtocolVersion\":${RemoteProtocol.MIN_COMPATIBLE_VERSION}}")
                } else {
                    val token = exchange.requestHeaders.getFirst("Authorization")?.removePrefix("Bearer ") ?: ""
                    val parts = path.trim('/').split('/')
                    val method = exchange.requestMethod
                    // Installed 0.2.2 apps decode strictly and send no view header: they get the frozen 0.2.2 shape.
                    // The same level also keeps a protocol-2 client out of journey rooms (the service refuses it before touching anything).
                    val level = LegacyViewCompat.viewLevel(exchange.requestHeaders.getFirst(LegacyViewCompat.VIEW_HEADER))
                    var etag: String? = null
                    val view: RemoteRoomView? = when {
                        parts == listOf("v1", "rooms") && method == "POST" ->
                            service.create(token, RemoteProtocol.json.decodeFromString<RoomRegistration>(readBody(exchange)), level)
                        parts.size in 3..4 && parts.take(2) == listOf("v1", "rooms") && parts[2].matches(Regex("[A-Z2-7]{8}")) -> {
                            val code = parts[2]
                            when {
                                parts.size == 3 && method == "GET" -> {
                                    val ifNoneMatch = exchange.requestHeaders["If-None-Match"]?.joinToString(",")
                                    val result = service.viewIfChanged(code, token, ifNoneMatch, level)
                                    etag = result.etag
                                    result.view
                                }
                                parts.size == 4 && parts[3] == "join" && method == "POST" ->
                                    service.join(code, token, RemoteProtocol.json.decodeFromString<RoomRegistration>(readBody(exchange)), level)
                                parts.size == 4 && parts[3] == "commands" && method == "POST" ->
                                    service.command(code, token, RemoteProtocol.json.decodeFromString<RemoteCommand>(readBody(exchange)), level)
                                else -> throw RoomException(404, "NOT_FOUND", "Endpoint não encontrado.")
                            }
                        }
                        else -> throw RoomException(404, "NOT_FOUND", "Endpoint não encontrado.")
                    }
                    if (view == null && etag != null) respondNotModified(exchange, etag)
                    else respond(exchange, 200, LegacyViewCompat.encode(view!!, level), etag)
                }
            } catch (e: RoomException) {
                respond(exchange, e.status, RemoteProtocol.json.encodeToString(RemoteError(e.code, e.message)))
            } catch (_: SerializationException) {
                respond(exchange, 400, RemoteProtocol.json.encodeToString(RemoteError("INVALID", "JSON inválido.")))
            } catch (e: Exception) {
                // No stack/credential/state disclosure to the caller.
                if (e is java.io.IOException || e is java.io.UncheckedIOException) {
                    // Storage/transport failure before any commit: the identical request may safely be retried.
                    respond(exchange, 503, RemoteProtocol.json.encodeToString(RemoteError("UNAVAILABLE", "Não foi possível confirmar a gravação. Tente novamente.")))
                } else {
                    // A bug, not a passing failure: resending the same request would fail forever.
                    System.err.println("Erro interno em ${exchange.requestMethod} ${exchange.requestURI.path.take(48)}: ${e.javaClass.name}")
                    e.printStackTrace()
                    respond(exchange, 500, RemoteProtocol.json.encodeToString(RemoteError("INTERNAL", "Erro interno no servidor. Atualize a sala antes de tentar de novo.")))
                }
            } finally { exchange.close() }
        }
    }
    fun start() = http.start()
    override fun close() { http.stop(0); executor.shutdownNow() }
    private fun readBody(exchange: HttpExchange): String {
        if (exchange.requestHeaders.getFirst("Content-Type")?.substringBefore(';') != "application/json")
            throw RoomException(415, "CONTENT_TYPE", "Use application/json.")
        val bytes = exchange.requestBody.readNBytes(32_769)
        if (bytes.size > 32_768) throw RoomException(413, "TOO_LARGE", "Pedido muito grande.")
        return bytes.toString(Charsets.UTF_8)
    }
    private fun respondNotModified(exchange: HttpExchange, etag: String) {
        exchange.responseHeaders.set("ETag", etag)
        exchange.responseHeaders.set("Vary", "Accept-Encoding, ${LegacyViewCompat.VIEW_HEADER}")
        exchange.responseHeaders.set("Cache-Control", "no-store")
        exchange.responseHeaders.set("X-Content-Type-Options", "nosniff")
        exchange.sendResponseHeaders(304, -1L)
    }
    private fun respond(exchange: HttpExchange, status: Int, body: String, etag: String? = null) {
        var bytes = body.toByteArray(Charsets.UTF_8)
        // Android's HttpURLConnection (every installed app) asks for gzip and inflates transparently;
        // clients that do not ask (JVM tests, curl) keep receiving plain JSON.
        if (status == 200 && bytes.size >= GZIP_MIN_BYTES && acceptsGzip(exchange)) {
            bytes = java.io.ByteArrayOutputStream(bytes.size / 4).also { out ->
                java.util.zip.GZIPOutputStream(out).use { it.write(bytes) } }.toByteArray()
            exchange.responseHeaders.set("Content-Encoding", "gzip")
        }
        if (etag != null) exchange.responseHeaders.set("ETag", etag)
        exchange.responseHeaders.set("Vary", "Accept-Encoding, ${LegacyViewCompat.VIEW_HEADER}")
        exchange.responseHeaders.set("Content-Type", "application/json; charset=utf-8")
        exchange.responseHeaders.set("Cache-Control", "no-store")
        exchange.responseHeaders.set("X-Content-Type-Options", "nosniff")
        exchange.sendResponseHeaders(status, bytes.size.toLong())
        exchange.responseBody.use { it.write(bytes) }
    }
    private fun acceptsGzip(exchange: HttpExchange): Boolean =
        exchange.requestHeaders["Accept-Encoding"].orEmpty().flatMap { it.split(',') }.any { part ->
            val name = part.substringBefore(';').trim()
            val quality = part.substringAfter(";", "").trim().removePrefix("q=").toDoubleOrNull() ?: 1.0
            name.equals("gzip", ignoreCase = true) && quality > 0.0
        }
    private companion object { const val GZIP_MIN_BYTES = 1024 }
    @Synchronized private fun enforceLimit(exchange: HttpExchange) {
        val now = System.nanoTime() / 1_000_000_000L
        limits.entries.removeIf { now - it.value.first >= 60 }
        val key = exchange.remoteAddress.address.hostAddress
        val current = limits[key] ?: (now to 0)
        if (current.second >= requestLimit || limits.size >= 4096) throw RoomException(429, "RATE_LIMIT", "Muitos pedidos. Aguarde um minuto.")
        limits[key] = current.first to current.second + 1
    }
}

fun main() {
    val directory = Path.of(System.getenv("ROOM_DATA_DIR") ?: "remote-data")
    val lockChannel = java.nio.channels.FileChannel.open(directory.toAbsolutePath().also { java.nio.file.Files.createDirectories(it) }.resolve("server.lock"),
        java.nio.file.StandardOpenOption.CREATE, java.nio.file.StandardOpenOption.WRITE)
    val lock = lockChannel.tryLock() ?: error("Outro servidor já está usando este diretório.")
    val server = RemoteServer(RoomService(RoomStore(directory)), System.getenv("HOST") ?: "127.0.0.1",
        (System.getenv("PORT") ?: "8080").toInt())
    Runtime.getRuntime().addShutdownHook(Thread { server.close(); lock.release(); lockChannel.close() })
    server.start()
    println("Ressonância remoto: porta ${server.port}; dados persistentes em ${directory.toAbsolutePath()}")
}
