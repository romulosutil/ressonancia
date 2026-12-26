package br.com.ressonancia.server

import br.com.ressonancia.core.remote.*
import br.com.ressonancia.core.wave2.*
import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.encodeToString
import java.net.InetSocketAddress
import java.nio.file.Path
import java.util.concurrent.Executors

/** HTTP behind a TLS reverse proxy for internet use. No public snapshot/debug endpoints. */
class RemoteServer(
    service: RoomService,
    host: String = "127.0.0.1",
    port: Int = 8080,
    private val requestLimit: Int = 240,
    private val wave2: Wave2Service? = null
) : AutoCloseable {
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
                } else if (wave2 != null && handleWave2(exchange, wave2)) {
                    Unit
                } else {
                    val token = exchange.requestHeaders.getFirst("Authorization")?.removePrefix("Bearer ") ?: ""
                    val parts = path.trim('/').split('/')
                    val method = exchange.requestMethod
                    // Installed 0.2.2 apps decode strictly and send no view header: they get the frozen 0.2.2 shape.
                    // The same level also keeps a protocol-2 client out of journey rooms (the service refuses it before touching anything).
                    val level = LegacyViewCompat.viewLevel(exchange.requestHeaders.getFirst(LegacyViewCompat.VIEW_HEADER))
                    val view = when {
                        parts == listOf("v1", "rooms") && method == "POST" ->
                            service.create(token, RemoteProtocol.json.decodeFromString<RoomRegistration>(readBody(exchange)), level)
                        parts.size in 3..4 && parts.take(2) == listOf("v1", "rooms") && parts[2].matches(Regex("[A-Z2-7]{8}")) -> {
                            val code = parts[2]
                            when {
                                parts.size == 3 && method == "GET" -> service.view(code, token, level)
                                parts.size == 4 && parts[3] == "join" && method == "POST" ->
                                    service.join(code, token, RemoteProtocol.json.decodeFromString<RoomRegistration>(readBody(exchange)), level)
                                parts.size == 4 && parts[3] == "commands" && method == "POST" ->
                                    service.command(code, token, RemoteProtocol.json.decodeFromString<RemoteCommand>(readBody(exchange)), level)
                                else -> throw RoomException(404, "NOT_FOUND", "Endpoint não encontrado.")
                            }
                        }
                        else -> throw RoomException(404, "NOT_FOUND", "Endpoint não encontrado.")
                    }
                    respond(exchange, 200, LegacyViewCompat.encode(view, level))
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
    private fun handleWave2(exchange: HttpExchange, svc: Wave2Service): Boolean {
        val path = exchange.requestURI.path
        val method = exchange.requestMethod
        val token = exchange.requestHeaders.getFirst("Authorization")?.removePrefix("Bearer ") ?: ""
        when {
            path == "/v1/time" && method == "GET" -> {
                respond(exchange, 200, RemoteProtocol.json.encodeToString(svc.serverTime()))
                return true
            }
            path == "/v1/auth/device" && method == "POST" -> {
                respond(exchange, 200, RemoteProtocol.json.encodeToString(svc.registerDevice()))
                return true
            }
            path == "/v1/cloud/profile" && method == "GET" -> {
                val rec = svc.getCloudProfile(token)
                if (rec == null) respond(exchange, 404, RemoteProtocol.json.encodeToString(RemoteError("NOT_FOUND", "Nenhum perfil salvo na nuvem.")))
                else respond(exchange, 200, RemoteProtocol.json.encodeToString(rec))
                return true
            }
            path == "/v1/cloud/profile" && method == "PUT" -> {
                val req = RemoteProtocol.json.decodeFromString<CloudSyncRequest>(readBody(exchange, maxBytes = 131_072))
                val (status, body) = svc.putCloudProfile(token, req)
                respond(exchange, status, body)
                return true
            }
            path == "/v1/billing/verify" && method == "POST" -> {
                val req = RemoteProtocol.json.decodeFromString<PurchaseVerificationRequest>(readBody(exchange))
                val (status, body) = svc.verifyPurchase(token, req)
                respond(exchange, status, RemoteProtocol.json.encodeToString(body))
                return true
            }
            path == "/v1/daily/challenge" && method == "GET" -> {
                respond(exchange, 200, RemoteProtocol.json.encodeToString(svc.dailyChallenge(queryEpochDay(exchange))))
                return true
            }
            path == "/v1/daily/scores" && method == "POST" -> {
                val sub = RemoteProtocol.json.decodeFromString<DailyScoreSubmission>(readBody(exchange))
                respond(exchange, 200, RemoteProtocol.json.encodeToString(svc.submitDailyScore(token, sub)))
                return true
            }
            path == "/v1/daily/leaderboard" && method == "GET" -> {
                respond(exchange, 200, RemoteProtocol.json.encodeToString(svc.dailyLeaderboard(queryEpochDay(exchange))))
                return true
            }
            else -> return false
        }
    }

    private fun queryEpochDay(exchange: HttpExchange): Long? {
        val raw = exchange.requestURI.rawQuery ?: return null
        return raw.split('&')
            .firstOrNull { it.startsWith("epochDay=") }
            ?.substringAfter("epochDay=")
            ?.toLongOrNull()
    }

    private fun readBody(exchange: HttpExchange, maxBytes: Int = 32_768): String {
        if (exchange.requestHeaders.getFirst("Content-Type")?.substringBefore(';') != "application/json")
            throw RoomException(415, "CONTENT_TYPE", "Use application/json.")
        val bytes = exchange.requestBody.readNBytes(maxBytes + 1)
        if (bytes.size > maxBytes) throw RoomException(413, "TOO_LARGE", "Pedido muito grande.")
        return bytes.toString(Charsets.UTF_8)
    }
    private fun respond(exchange: HttpExchange, status: Int, body: String) {
        var bytes = body.toByteArray(Charsets.UTF_8)
        // Android's HttpURLConnection (every installed app) asks for gzip and inflates transparently;
        // clients that do not ask (JVM tests, curl) keep receiving plain JSON.
        if (status == 200 && bytes.size >= GZIP_MIN_BYTES && acceptsGzip(exchange)) {
            bytes = java.io.ByteArrayOutputStream(bytes.size / 4).also { out ->
                java.util.zip.GZIPOutputStream(out).use { it.write(bytes) } }.toByteArray()
            exchange.responseHeaders.set("Content-Encoding", "gzip")
        }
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
    val server = RemoteServer(
        service = RoomService(RoomStore(directory)),
        host = System.getenv("HOST") ?: "127.0.0.1",
        port = (System.getenv("PORT") ?: "8080").toInt(),
        wave2 = Wave2Service(directory.resolve("wave2"))
    )
    Runtime.getRuntime().addShutdownHook(Thread { server.close(); lock.release(); lockChannel.close() })
    server.start()
    println("Ressonância remoto: porta ${server.port}; dados persistentes em ${directory.toAbsolutePath()}")
}
