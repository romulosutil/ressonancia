package br.com.ressonancia.core.remote

import kotlinx.serialization.encodeToString
import java.net.HttpURLConnection
import java.net.URI

class RemoteHttpException(val status: Int, val error: RemoteError) : Exception(error.message)

data class RemotePollResult(val view: RemoteRoomView?, val etag: String?)

/** Plain HTTP is accepted only for explicitly private/local test endpoints. Internet requires TLS. */
class RemoteHttpClient(baseUrl: String, private val token: String) {
    val baseUrl = normalizeUrl(baseUrl)
    fun create(registration: RoomRegistration): RemoteRoomView = request("POST", "/v1/rooms", RemoteProtocol.json.encodeToString(registration))
    fun join(code: String, registration: RoomRegistration): RemoteRoomView = request("POST", "/v1/rooms/${validCode(code)}/join", RemoteProtocol.json.encodeToString(registration))
    fun view(code: String): RemoteRoomView = request("GET", "/v1/rooms/${validCode(code)}")
    fun viewIfChanged(code: String, ifNoneMatch: String? = null): RemotePollResult =
        requestWithEtag("GET", "/v1/rooms/${validCode(code)}", body = null, ifNoneMatch = ifNoneMatch)
    fun command(code: String, command: RemoteCommand): RemoteRoomView = request("POST", "/v1/rooms/${validCode(code)}/commands", RemoteProtocol.json.encodeToString(command))
    private fun validCode(code: String): String {
        require(code.matches(Regex("[A-Z2-7]{8}"))) { "O código deve ter oito letras/números da sala." }
        return code
    }
    private fun request(method: String, path: String, body: String? = null): RemoteRoomView =
        requestWithEtag(method, path, body, ifNoneMatch = null).view!!

    private fun requestWithEtag(method: String, path: String, body: String? = null, ifNoneMatch: String? = null): RemotePollResult {
        val connection = URI(baseUrl + path).toURL().openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = 8000
            connection.readTimeout = 12000
            connection.instanceFollowRedirects = false // Never forward a seat credential to another host.
            connection.requestMethod = method
            connection.setRequestProperty("Authorization", "Bearer $token")
            connection.setRequestProperty("Accept", "application/json")
            connection.setRequestProperty(RemoteProtocol.VIEW_HEADER, RemoteProtocol.VIEW_LEVEL.toString())
            if (!ifNoneMatch.isNullOrBlank()) {
                connection.setRequestProperty("If-None-Match", ifNoneMatch)
            }
            if (body != null) {
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", "application/json")
                connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            }
            val status = connection.responseCode
            val etag = connection.getHeaderField("ETag")
            if (status == HttpURLConnection.HTTP_NOT_MODIFIED) {
                return RemotePollResult(view = null, etag = etag ?: ifNoneMatch)
            }
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val bytes = stream?.use { input ->
                val output = java.io.ByteArrayOutputStream()
                val buffer = ByteArray(8192)
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    check(output.size() + count <= 4 * 1024 * 1024) { "Resposta do servidor excede o limite." }
                    output.write(buffer, 0, count)
                }
                output.toByteArray()
            } ?: byteArrayOf()
            val text = bytes.toString(Charsets.UTF_8)
            if (status !in 200..299) {
                val error = runCatching { RemoteProtocol.clientJson.decodeFromString<RemoteError>(text) }
                    .getOrElse { RemoteError("HTTP_$status", "Servidor respondeu HTTP $status.") }
                throw RemoteHttpException(status, error)
            }
            val view = RemoteProtocol.clientJson.decodeFromString<RemoteRoomView>(text)
            check(view.protocolVersion in RemoteProtocol.MIN_COMPATIBLE_VERSION..RemoteProtocol.VERSION) { "Versão de rede incompatível." }
            // Any ruleset this build can play: a room keeps the rules it was created with (e.g. a T.1 room on an older server).
            check(br.com.ressonancia.core.content.RulesetCatalogue.isSupported(view.rulesetVersion, view.contentVersion)) {
                "Regras ou conteúdo incompatíveis."
            }
            return RemotePollResult(view = view, etag = etag)
        } finally { connection.disconnect() }
    }
    companion object {
        fun normalizeUrl(value: String): String {
            val uri = URI(value.trim().trimEnd('/'))
            require(uri.host != null && uri.rawUserInfo == null && uri.rawQuery == null && uri.rawFragment == null && uri.path.orEmpty().isEmpty()) {
                "Informe apenas o endereço do servidor, sem caminho, usuário ou parâmetros."
            }
            val host = uri.host.lowercase()
            val local = host == "localhost" || host == "127.0.0.1" || host == "10.0.2.2" ||
                host.matches(Regex("10\\.[0-9]{1,3}\\.[0-9]{1,3}\\.[0-9]{1,3}")) ||
                host.matches(Regex("192\\.168\\.[0-9]{1,3}\\.[0-9]{1,3}")) ||
                (host.matches(Regex("172\\.[0-9]{1,3}\\.[0-9]{1,3}\\.[0-9]{1,3}")) && host.split('.')[1].toInt() in 16..31)
            require(uri.scheme == "https" || (uri.scheme == "http" && local)) { "Use HTTPS para jogar pela internet. HTTP é só para teste local." }
            return uri.toString()
        }
    }
}
