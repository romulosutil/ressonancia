package br.com.ressonancia.prototype.online

import br.com.ressonancia.core.remote.RemoteProtocol
import br.com.ressonancia.core.wave2.*
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL

@Serializable
data class Wave2DeviceAuth(
    val deviceId: String,
    val token: String
)

@Serializable
data class Wave2CloudConflict(
    val code: String,
    val message: String,
    val serverRecord: CloudProfileRecord
)

sealed class Wave2HttpOutcome<out T> {
    data class Ok<T>(val value: T) : Wave2HttpOutcome<T>()
    data class Conflict(val serverRecord: CloudProfileRecord) : Wave2HttpOutcome<Nothing>()
    data class NotFound(val messagePt: String) : Wave2HttpOutcome<Nothing>()
    data class Unavailable(val messagePt: String) : Wave2HttpOutcome<Nothing>()
    data class Failure(val statusCode: Int, val messagePt: String) : Wave2HttpOutcome<Nothing>()
}

/**
 * Cliente HTTPS da Onda 2 (sem bibliotecas externas; usa `HttpURLConnection` com timeouts curtos).
 * Regras de segurança:
 * - Exige `https://` fora de loopback/emulador (`127.0.0.1`, `localhost`, `10.0.2.2`).
 * - Recusa URLs com credenciais, query string ou fragmentos embutidos.
 * - Nunca inclui o token Bearer em mensagens de erro.
 */
class Wave2Client(
    private val connectTimeoutMs: Int = 5_000,
    private val readTimeoutMs: Int = 8_000
) {
    private val json = RemoteProtocol.json

    fun validateBaseUrl(rawUrl: String, allowLoopbackHttp: Boolean = false): String? {
        val trimmed = rawUrl.trim().trimEnd('/')
        if (trimmed.isEmpty()) return null
        val uri = runCatching { URI(trimmed) }.getOrNull() ?: return null
        val scheme = uri.scheme?.lowercase() ?: return null
        val host = uri.host?.lowercase() ?: return null
        if (uri.rawUserInfo != null || uri.rawQuery != null || uri.rawFragment != null) return null
        val isLoopback = host == "127.0.0.1" || host == "localhost" || host == "10.0.2.2"
        return when {
            scheme == "https" -> trimmed
            scheme == "http" && allowLoopbackHttp && isLoopback -> trimmed
            else -> null
        }
    }

    private fun execute(
        url: String,
        method: String,
        token: String? = null,
        body: String? = null
    ): Pair<Int, String> {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = connectTimeoutMs
            readTimeout = readTimeoutMs
            setRequestProperty("Accept", "application/json")
            if (!token.isNullOrBlank()) setRequestProperty("Authorization", "Bearer $token")
            if (body != null) {
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            }
        }
        return try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            code to text
        } finally {
            conn.disconnect()
        }
    }

    fun fetchServerTime(baseUrl: String): Wave2HttpOutcome<ServerTimeSnapshot> = runNetwork {
        val (code, text) = execute("$baseUrl/v1/time", "GET")
        if (code == 200) Wave2HttpOutcome.Ok(json.decodeFromString(text))
        else mapError(code, "Não foi possível consultar o relógio do servidor.")
    }

    fun registerDevice(baseUrl: String): Wave2HttpOutcome<Wave2DeviceAuth> = runNetwork {
        val (code, text) = execute("$baseUrl/v1/auth/device", "POST")
        if (code == 200) Wave2HttpOutcome.Ok(json.decodeFromString(text))
        else mapError(code, "Falha ao registrar dispositivo na nuvem.")
    }

    fun fetchCloudProfile(baseUrl: String, token: String): Wave2HttpOutcome<CloudProfileRecord> = runNetwork {
        val (code, text) = execute("$baseUrl/v1/cloud/profile", "GET", token = token)
        when (code) {
            200 -> Wave2HttpOutcome.Ok(json.decodeFromString(text))
            404 -> Wave2HttpOutcome.NotFound("Nenhum perfil salvo na nuvem ainda.")
            else -> mapError(code, "Não foi possível ler o perfil da nuvem.")
        }
    }

    fun putCloudProfile(
        baseUrl: String,
        token: String,
        request: CloudSyncRequest
    ): Wave2HttpOutcome<CloudProfileRecord> = runNetwork {
        val (code, text) = execute("$baseUrl/v1/cloud/profile", "PUT", token = token, body = json.encodeToString(request))
        when (code) {
            200 -> Wave2HttpOutcome.Ok(json.decodeFromString(text))
            409 -> {
                val conflict = json.decodeFromString<Wave2CloudConflict>(text)
                Wave2HttpOutcome.Conflict(conflict.serverRecord)
            }
            else -> mapError(code, "Falha ao sincronizar perfil na nuvem.")
        }
    }

    fun verifyPurchase(
        baseUrl: String,
        token: String,
        request: PurchaseVerificationRequest
    ): Wave2HttpOutcome<PurchaseVerificationResponse> = runNetwork {
        val (code, text) = execute("$baseUrl/v1/billing/verify", "POST", token = token, body = json.encodeToString(request))
        when (code) {
            200, 503 -> Wave2HttpOutcome.Ok(json.decodeFromString(text))
            else -> mapError(code, "Falha ao validar compra no servidor.")
        }
    }

    fun fetchDailyChallenge(baseUrl: String, epochDay: Long? = null): Wave2HttpOutcome<DailyChallengeDefinition> = runNetwork {
        val query = epochDay?.let { "?epochDay=$it" }.orEmpty()
        val (code, text) = execute("$baseUrl/v1/daily/challenge$query", "GET")
        if (code == 200) Wave2HttpOutcome.Ok(json.decodeFromString(text))
        else mapError(code, "Falha ao consultar o Desafio Diário.")
    }

    fun submitDailyScore(
        baseUrl: String,
        token: String,
        submission: DailyScoreSubmission
    ): Wave2HttpOutcome<List<DailyLeaderboardEntry>> = runNetwork {
        val (code, text) = execute("$baseUrl/v1/daily/scores", "POST", token = token, body = json.encodeToString(submission))
        if (code == 200) Wave2HttpOutcome.Ok(json.decodeFromString(text))
        else mapError(code, "Falha ao enviar pontuação do Desafio Diário.")
    }

    fun fetchDailyLeaderboard(baseUrl: String, epochDay: Long? = null): Wave2HttpOutcome<List<DailyLeaderboardEntry>> = runNetwork {
        val query = epochDay?.let { "?epochDay=$it" }.orEmpty()
        val (code, text) = execute("$baseUrl/v1/daily/leaderboard$query", "GET")
        if (code == 200) Wave2HttpOutcome.Ok(json.decodeFromString(text))
        else mapError(code, "Falha ao ler o placar do Desafio Diário.")
    }

    private fun <T> runNetwork(block: () -> Wave2HttpOutcome<T>): Wave2HttpOutcome<T> =
        try {
            block()
        } catch (_: Exception) {
            Wave2HttpOutcome.Unavailable("Sem conexão com o servidor. O jogo continua funcionando offline.")
        }

    private fun mapError(code: Int, fallback: String): Wave2HttpOutcome.Failure =
        if (code == 503) Wave2HttpOutcome.Failure(code, "Serviço temporariamente indisponível.")
        else Wave2HttpOutcome.Failure(code, "$fallback (HTTP $code)")
}
