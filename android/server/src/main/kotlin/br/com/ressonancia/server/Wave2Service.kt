package br.com.ressonancia.server

import br.com.ressonancia.core.remote.RemoteProtocol
import br.com.ressonancia.core.wave2.*
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

@Serializable
data class DeviceAuthResponse(
    val deviceId: String,
    val token: String
)

@Serializable
data class CloudConflictResponse(
    val code: String,
    val message: String,
    val serverRecord: CloudProfileRecord
)

/**
 * Adaptador plugável para validação server-side de recibos da Google Play Developer API.
 * Em produção sem credenciais configuradas, retorna [ReceiptVerificationStatus.BILLING_NOT_CONFIGURED]
 * (nunca aprova recibos fictícios).
 */
interface PurchaseVerifier {
    fun verify(request: PurchaseVerificationRequest): PurchaseVerificationResponse
}

class UnconfiguredPurchaseVerifier : PurchaseVerifier {
    override fun verify(request: PurchaseVerificationRequest): PurchaseVerificationResponse =
        PurchaseVerificationResponse(
            status = ReceiptVerificationStatus.BILLING_NOT_CONFIGURED,
            productId = request.productId,
            messagePt = "Validação da Google Play ainda não configurada no servidor (conta Comerciante pendente)."
        )
}

/**
 * Verificador real da Google Play Developer API v3:
 * - Produtos únicos (`INAPP`): `/applications/{pkg}/purchases/products/{productId}/tokens/{token}` (`purchaseState == 0`)
 * - Assinaturas (`SUBS`): `/applications/{pkg}/purchases/subscriptionsv2/tokens/{token}` (`subscriptionState == ACTIVE/IN_GRACE_PERIOD`)
 */
class GooglePlayPurchaseVerifier(
    private val accessTokenProvider: () -> String?,
    private val apiBaseUrl: String = "https://androidpublisher.googleapis.com/androidpublisher/v3",
    private val connectTimeoutMs: Int = 5_000,
    private val readTimeoutMs: Int = 8_000
) : PurchaseVerifier {
    private val json = RemoteProtocol.json

    override fun verify(request: PurchaseVerificationRequest): PurchaseVerificationResponse {
        val accessToken = accessTokenProvider()?.takeIf { it.isNotBlank() }
            ?: return UnconfiguredPurchaseVerifier().verify(request)
        val product = BillingProductCatalogue.productOf(request.productId)
            ?: return PurchaseVerificationResponse(
                status = ReceiptVerificationStatus.INVALID_RECEIPT,
                productId = request.productId,
                messagePt = "Produto desconhecido no catálogo comercial."
            )
        val pkg = URLEncoder.encode(request.packageName, Charsets.UTF_8)
        val prod = URLEncoder.encode(request.productId, Charsets.UTF_8)
        val tok = URLEncoder.encode(request.purchaseToken, Charsets.UTF_8)
        val cleanBase = apiBaseUrl.trimEnd('/')
        val endpoint = when (product.type) {
            BillingProductType.INAPP -> "$cleanBase/applications/$pkg/purchases/products/$prod/tokens/$tok"
            BillingProductType.SUBS -> "$cleanBase/applications/$pkg/purchases/subscriptionsv2/tokens/$tok"
        }
        return try {
            val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = connectTimeoutMs
                readTimeout = readTimeoutMs
                setRequestProperty("Authorization", "Bearer $accessToken")
                setRequestProperty("Accept", "application/json")
            }
            try {
                val code = conn.responseCode
                val body = (if (code in 200..299) conn.inputStream else conn.errorStream)
                    ?.bufferedReader()?.use { it.readText() }.orEmpty()
                if (code !in 200..299) {
                    return PurchaseVerificationResponse(
                        status = ReceiptVerificationStatus.INVALID_RECEIPT,
                        productId = product.productId,
                        messagePt = "Google Play recusou a verificação do recibo (HTTP $code)."
                    )
                }
                val obj = json.parseToJsonElement(body).jsonObject
                when (product.type) {
                    BillingProductType.INAPP -> {
                        val state = obj["purchaseState"]?.jsonPrimitive?.intOrNull
                        val orderId = obj["orderId"]?.jsonPrimitive?.content ?: request.orderId
                        if (state == 0) {
                            PurchaseVerificationResponse(
                                status = ReceiptVerificationStatus.VERIFIED,
                                productId = product.productId,
                                messagePt = "Compra verificada na Google Play.",
                                serverOrderId = orderId
                            )
                        } else {
                            PurchaseVerificationResponse(
                                status = ReceiptVerificationStatus.INVALID_RECEIPT,
                                productId = product.productId,
                                messagePt = "Compra pendente ou cancelada na Google Play (state=$state)."
                            )
                        }
                    }
                    BillingProductType.SUBS -> {
                        val subState = obj["subscriptionState"]?.jsonPrimitive?.content
                        val orderId = obj["latestOrderId"]?.jsonPrimitive?.content ?: request.orderId
                        if (subState == "SUBSCRIPTION_STATE_ACTIVE" || subState == "SUBSCRIPTION_STATE_IN_GRACE_PERIOD") {
                            PurchaseVerificationResponse(
                                status = ReceiptVerificationStatus.VERIFIED,
                                productId = product.productId,
                                messagePt = "Assinatura ativa verificada na Google Play.",
                                serverOrderId = orderId
                            )
                        } else {
                            PurchaseVerificationResponse(
                                status = ReceiptVerificationStatus.INVALID_RECEIPT,
                                productId = product.productId,
                                messagePt = "Assinatura não está ativa (state=$subState)."
                            )
                        }
                    }
                }
            } finally {
                conn.disconnect()
            }
        } catch (_: Exception) {
            PurchaseVerificationResponse(
                status = ReceiptVerificationStatus.INVALID_RECEIPT,
                productId = product.productId,
                messagePt = "Falha de comunicação ao verificar recibo na Google Play."
            )
        }
    }
}

@Serializable
internal data class Wave2PersistedState(
    val deviceTokenHashes: Map<String, String> = emptyMap(),
    val cloudProfiles: Map<String, CloudProfileRecord> = emptyMap(),
    val consumedReceiptHashes: Set<String> = emptySet(),
    val dailyScores: Map<String, List<DailyLeaderboardEntry>> = emptyMap()
)

/**
 * Serviços da Onda 2 (armazenamento atômico em `ROOM_DATA_DIR/wave2/wave2-state.json`):
 * - Relógio autoritativo do servidor (`/v1/time`)
 * - Registro de dispositivo por token SHA-256 (`/v1/auth/device`)
 * - Cloud Save com merge determinístico e controle otimista (`/v1/cloud/profile`)
 * - Validação idempotente de recibos (`/v1/billing/verify`)
 * - Desafio Diário e placar por dia (`/v1/daily/challenge`, `/v1/daily/scores`, `/v1/daily/leaderboard`)
 */
class Wave2Service(
    private val directory: Path,
    private val clockMs: () -> Long = { System.currentTimeMillis() },
    private val timeHmacSecret: String? = System.getenv("RESSONANCIA_TIME_HMAC_SECRET")?.takeIf { it.isNotBlank() },
    private val purchaseVerifier: PurchaseVerifier = defaultPurchaseVerifierFromEnv()
) {
    companion object {
        fun defaultPurchaseVerifierFromEnv(): PurchaseVerifier {
            val token = System.getenv("GOOGLE_PLAY_API_ACCESS_TOKEN")?.takeIf { it.isNotBlank() }
            return if (token != null) {
                val base = System.getenv("GOOGLE_PLAY_API_BASE_URL")?.takeIf { it.isNotBlank() }
                    ?: "https://androidpublisher.googleapis.com/androidpublisher/v3"
                GooglePlayPurchaseVerifier(accessTokenProvider = { System.getenv("GOOGLE_PLAY_API_ACCESS_TOKEN") }, apiBaseUrl = base)
            } else {
                UnconfiguredPurchaseVerifier()
            }
        }
    }
    private val file: Path = directory.resolve("wave2-state.json")
    private val rng = SecureRandom()
    private val json = RemoteProtocol.json
    private var state: Wave2PersistedState = load()

    private fun load(): Wave2PersistedState {
        if (!Files.exists(file)) return Wave2PersistedState()
        return json.decodeFromString(Files.readString(file))
    }

    private fun save() {
        Files.createDirectories(directory)
        val tmp = directory.resolve("wave2-state.tmp")
        Files.writeString(tmp, json.encodeToString(state))
        Files.move(tmp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
    }

    private fun sha256Hex(raw: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    private fun signTime(epochMs: Long, epochDay: Long): String? {
        val secret = timeHmacSecret ?: return null
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(secret.toByteArray(Charsets.UTF_8), "HmacSHA256"))
        return mac.doFinal("$epochMs:$epochDay".toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }
    }

    fun serverTime(): ServerTimeSnapshot {
        val nowMs = clockMs()
        val epochDay = nowMs / TrustedClock.MS_PER_DAY
        return ServerTimeSnapshot(
            serverEpochMs = nowMs,
            serverEpochDay = epochDay,
            serverVersion = 1,
            hmacSha256 = signTime(nowMs, epochDay)
        )
    }

    @Synchronized
    fun registerDevice(): DeviceAuthResponse {
        val tokenBytes = ByteArray(32).also { rng.nextBytes(it) }
        val token = Base64.getUrlEncoder().withoutPadding().encodeToString(tokenBytes)
        val tokenHash = sha256Hex(token)
        val deviceId = "dev_" + tokenHash.take(16)
        state = state.copy(deviceTokenHashes = state.deviceTokenHashes + (tokenHash to deviceId))
        save()
        return DeviceAuthResponse(deviceId = deviceId, token = token)
    }

    @Synchronized
    private fun requireDeviceId(token: String): String {
        if (token.isBlank()) throw RoomException(401, "UNAUTHORIZED", "Token do dispositivo ausente.")
        return state.deviceTokenHashes[sha256Hex(token)]
            ?: throw RoomException(401, "UNAUTHORIZED", "Token inválido ou não registrado.")
    }

    @Synchronized
    fun getCloudProfile(token: String): CloudProfileRecord? {
        val deviceId = requireDeviceId(token)
        return state.cloudProfiles[deviceId]
    }

    /**
     * Atualiza o perfil na nuvem usando controle otimista (`baseVersion`).
     * Quando `baseVersion < current.version`, devolve o snapshot atual para re-merge seguro.
     */
    @Synchronized
    fun putCloudProfile(token: String, request: CloudSyncRequest): Pair<Int, String> {
        val deviceId = requireDeviceId(token)
        val current = state.cloudProfiles[deviceId]
        val nowMs = clockMs()
        val trustedDay = nowMs / TrustedClock.MS_PER_DAY
        if (current != null && request.baseVersion < current.version) {
            return 409 to json.encodeToString(
                CloudConflictResponse(
                    code = "CONFLICT",
                    message = "Existe uma versão mais recente do perfil na nuvem.",
                    serverRecord = current
                )
            )
        }
        val mergedPayload = if (current == null) {
            request.payload
        } else {
            CloudProfileMerger.merge(
                local = request.payload,
                remote = current.payload,
                preferLocalBalances = true
            )
        }
        val nextVersion = (current?.version ?: 0L) + 1L
        val stampedPayload = mergedPayload.copy(
            collection = mergedPayload.collection.copy(
                meta = mergedPayload.collection.meta.copy(
                    cloudSyncVersion = nextVersion,
                    lastCloudSyncEpochMs = nowMs,
                    lastTrustedEpochDay = maxOf(mergedPayload.collection.meta.lastTrustedEpochDay, trustedDay),
                    maxEpochDaySeen = maxOf(mergedPayload.collection.meta.maxEpochDaySeen, trustedDay)
                )
            )
        )
        val saved = CloudProfileRecord(version = nextVersion, updatedAtMs = nowMs, payload = stampedPayload)
        state = state.copy(cloudProfiles = state.cloudProfiles + (deviceId to saved))
        save()
        return 200 to json.encodeToString(saved)
    }

    @Synchronized
    fun verifyPurchase(token: String, request: PurchaseVerificationRequest): Pair<Int, PurchaseVerificationResponse> {
        requireDeviceId(token)
        val product = BillingProductCatalogue.productOf(request.productId)
            ?: return 400 to PurchaseVerificationResponse(
                status = ReceiptVerificationStatus.INVALID_RECEIPT,
                productId = request.productId,
                messagePt = "Produto desconhecido no catálogo comercial."
            )
        if (request.purchaseToken.isBlank()) {
            return 400 to PurchaseVerificationResponse(
                status = ReceiptVerificationStatus.INVALID_RECEIPT,
                productId = product.productId,
                messagePt = "Token de compra vazio."
            )
        }
        val receiptHash = sha256Hex("${product.productId}:${request.purchaseToken}")
        if (receiptHash in state.consumedReceiptHashes) {
            return 200 to PurchaseVerificationResponse(
                status = ReceiptVerificationStatus.ALREADY_CONSUMED,
                productId = product.productId,
                messagePt = "Esta compra já foi validada anteriormente."
            )
        }
        val result = purchaseVerifier.verify(request)
        if (result.status == ReceiptVerificationStatus.BILLING_NOT_CONFIGURED) {
            return 503 to result
        }
        if (result.status == ReceiptVerificationStatus.VERIFIED) {
            state = state.copy(consumedReceiptHashes = state.consumedReceiptHashes + receiptHash)
            save()
        }
        return (if (result.status == ReceiptVerificationStatus.VERIFIED) 200 else 400) to result
    }

    fun dailyChallenge(epochDay: Long? = null): DailyChallengeDefinition {
        val day = epochDay ?: (clockMs() / TrustedClock.MS_PER_DAY)
        return DailyChallengeCatalogue.forEpochDay(day)
    }

    @Synchronized
    fun submitDailyScore(token: String, submission: DailyScoreSubmission): List<DailyLeaderboardEntry> {
        val deviceId = requireDeviceId(token)
        val safeAlias = submission.displayAlias.trim().take(24).ifBlank { "Portador" }
        val key = submission.epochDay.toString()
        val deviceHash = sha256Hex(deviceId).take(12)
        val existing = state.dailyScores[key].orEmpty().toMutableList()
        val incoming = DailyLeaderboardEntry(
            deviceHash = deviceHash,
            displayAlias = safeAlias,
            grade = submission.grade,
            turnsTaken = submission.turnsTaken.coerceAtLeast(1),
            score = submission.score.coerceAtLeast(0),
            submittedAtMs = clockMs()
        )
        val prevIdx = existing.indexOfFirst { it.deviceHash == deviceHash }
        if (prevIdx >= 0) {
            if (incoming.score > existing[prevIdx].score ||
                (incoming.score == existing[prevIdx].score && incoming.turnsTaken < existing[prevIdx].turnsTaken)
            ) {
                existing[prevIdx] = incoming
            }
        } else {
            existing += incoming
        }
        val ranked = rankEntries(existing)
        state = state.copy(dailyScores = state.dailyScores + (key to ranked))
        save()
        return ranked
    }

    @Synchronized
    fun dailyLeaderboard(epochDay: Long? = null): List<DailyLeaderboardEntry> {
        val day = epochDay ?: (clockMs() / TrustedClock.MS_PER_DAY)
        return rankEntries(state.dailyScores[day.toString()].orEmpty())
    }

    private fun rankEntries(entries: List<DailyLeaderboardEntry>): List<DailyLeaderboardEntry> =
        entries.sortedWith(
            compareByDescending<DailyLeaderboardEntry> { it.score }
                .thenBy { it.turnsTaken }
                .thenBy { it.submittedAtMs }
        ).take(50).mapIndexed { index, entry -> entry.copy(rank = index + 1) }
}
