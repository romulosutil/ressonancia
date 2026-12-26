@file:OptIn(ExperimentalSerializationApi::class)

package br.com.ressonancia.core.wave2

import br.com.ressonancia.core.collection.CombatGrade
import br.com.ressonancia.core.collection.MetaProgressionState
import br.com.ressonancia.core.collection.PlayerCollection
import br.com.ressonancia.core.model.CardAbilityId
import br.com.ressonancia.core.model.HeroId
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlin.math.abs

// ---------------------------------------------------------------------------
// 1. Relógio confiável (anti-fraude temporal)
// ---------------------------------------------------------------------------

/** Resposta do endpoint `/v1/time` com a data autoritativa do servidor. */
@Serializable
data class ServerTimeSnapshot(
    val serverEpochMs: Long,
    val serverEpochDay: Long,
    val serverVersion: Int = 1,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val hmacSha256: String? = null
)

/**
 * Âncora monotônica em memória para impedir que alterar o relógio do aparelho
 * destrave contratos ou presença diária antes da hora.
 */
object TrustedClock {
    const val MS_PER_DAY = 86_400_000L

    fun effectiveEpochDay(
        localEpochDay: Long,
        maxEpochDaySeen: Long,
        serverSnapshot: ServerTimeSnapshot? = null,
        anchorMonotonicMs: Long? = null,
        nowMonotonicMs: Long? = null
    ): Long {
        val fromServer = if (
            serverSnapshot != null &&
            anchorMonotonicMs != null &&
            nowMonotonicMs != null &&
            nowMonotonicMs >= anchorMonotonicMs
        ) {
            val elapsedMs = nowMonotonicMs - anchorMonotonicMs
            (serverSnapshot.serverEpochMs + elapsedMs) / MS_PER_DAY
        } else {
            serverSnapshot?.serverEpochDay
        }
        val candidate = fromServer ?: localEpochDay
        return maxOf(candidate, maxEpochDaySeen)
    }

    fun isClockRollbackDetected(localEpochDay: Long, trustedEpochDay: Long): Boolean =
        localEpochDay < trustedEpochDay
}

// ---------------------------------------------------------------------------
// 2. Cloud Save híbrido e merge determinístico (zero perda de compras)
// ---------------------------------------------------------------------------

@Serializable
data class CloudProfilePayload(
    val collection: PlayerCollection,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val chronicleOutcomes: Map<String, String> = emptyMap(),
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val codexSeen: List<String> = emptyList(),
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val confirmedVictoryIds: Set<String> = emptySet(),
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val unlockedVictoryAchievementIds: Set<String> = emptySet()
)

@Serializable
data class CloudProfileRecord(
    val version: Long,
    val updatedAtMs: Long,
    val payload: CloudProfilePayload
)

@Serializable
data class CloudSyncRequest(
    val baseVersion: Long,
    val payload: CloudProfilePayload
)

/**
 * Merge puro, determinístico e conservador entre um perfil local e o perfil na nuvem:
 * - Nunca perde compras, cartas desbloqueadas, conquistas, cosméticos ou marcos do Passe.
 * - Usa o maior `version`/saldo válido sem regressão temporal (`maxEpochDaySeen`).
 */
object CloudProfileMerger {
    fun merge(
        local: CloudProfilePayload,
        remote: CloudProfilePayload,
        preferLocalBalances: Boolean
    ): CloudProfilePayload {
        val lc = local.collection
        val rc = remote.collection
        val mergedUnlocked = buildMap<HeroId, Set<CardAbilityId>> {
            for (hero in HeroId.entries) {
                val combined = (lc.unlocked[hero].orEmpty()) + (rc.unlocked[hero].orEmpty())
                if (combined.isNotEmpty()) put(hero, combined)
            }
        }
        val mergedPurchasesById = linkedMapOf<String, br.com.ressonancia.core.collection.PurchaseRecord>()
        for (rec in rc.purchases + lc.purchases) {
            mergedPurchasesById.putIfAbsent(rec.purchaseId, rec)
        }
        val lm = lc.meta
        val rm = rc.meta
        val primaryMeta = if (preferLocalBalances) lm else rm
        val secondaryMeta = if (preferLocalBalances) rm else lm

        val mergedHeroXp = (lm.heroMasteryXp.keys + rm.heroMasteryXp.keys).associateWith { hero ->
            maxOf(lm.heroMasteryXp[hero] ?: 0, rm.heroMasteryXp[hero] ?: 0)
        }
        val mergedCardUses = (lm.cardMasteryUses.keys + rm.cardMasteryUses.keys).associateWith { card ->
            maxOf(lm.cardMasteryUses[card] ?: 0, rm.cardMasteryUses[card] ?: 0)
        }
        val mergedRifts = (lm.highestRiftClearedByEra.keys + rm.highestRiftClearedByEra.keys).associateWith { era ->
            maxOf(lm.highestRiftClearedByEra[era] ?: 0, rm.highestRiftClearedByEra[era] ?: 0)
        }
        val mergedPresets = buildMap {
            for (hero in HeroId.entries) {
                val byId = linkedMapOf<String, br.com.ressonancia.core.collection.SavedDeckPreset>()
                for (p in (rm.savedDeckPresets[hero].orEmpty()) + (lm.savedDeckPresets[hero].orEmpty())) {
                    byId[p.name.lowercase()] = p
                }
                if (byId.isNotEmpty()) put(hero, byId.values.toList())
            }
        }
        val mergedMeta = primaryMeta.copy(
            masteryEmbers = maxOf(lm.masteryEmbers, rm.masteryEmbers),
            bearerXp = maxOf(lm.bearerXp, rm.bearerXp),
            heroMasteryXp = mergedHeroXp,
            cardMasteryUses = mergedCardUses,
            unlockedCosmetics = lm.unlockedCosmetics + rm.unlockedCosmetics,
            equippedCardBackId = primaryMeta.equippedCardBackId ?: secondaryMeta.equippedCardBackId,
            equippedFrameId = primaryMeta.equippedFrameId ?: secondaryMeta.equippedFrameId,
            equippedBridgeTrailId = primaryMeta.equippedBridgeTrailId ?: secondaryMeta.equippedBridgeTrailId,
            savedDeckPresets = mergedPresets,
            extraDeckSlotsUnlocked = maxOf(lm.extraDeckSlotsUnlocked, rm.extraDeckSlotsUnlocked),
            dailyStreakDays = maxOf(lm.dailyStreakDays, rm.dailyStreakDays),
            maxEpochDaySeen = maxOf(lm.maxEpochDaySeen, rm.maxEpochDaySeen),
            streakShields = maxOf(lm.streakShields, rm.streakShields),
            eloPassXp = maxOf(lm.eloPassXp, rm.eloPassXp),
            eloPassClaimedFreeMilestones = lm.eloPassClaimedFreeMilestones + rm.eloPassClaimedFreeMilestones,
            eloPassPremiumOwned = lm.eloPassPremiumOwned || rm.eloPassPremiumOwned,
            eloPassClaimedPremiumMilestones = lm.eloPassClaimedPremiumMilestones + rm.eloPassClaimedPremiumMilestones,
            highestRiftClearedByEra = mergedRifts,
            completedChronicleCycles = maxOf(lm.completedChronicleCycles, rm.completedChronicleCycles),
            claimedRiftFirstClears = lm.claimedRiftFirstClears + rm.claimedRiftFirstClears,
            processedMetaGrantIds = (lm.processedMetaGrantIds + rm.processedMetaGrantIds).toList().takeLast(500).toSet(),
            totalCombatsGraded = maxOf(lm.totalCombatsGraded, rm.totalCombatsGraded),
            totalSGrades = maxOf(lm.totalSGrades, rm.totalSGrades),
            clubSuperNarratorOwned = lm.clubSuperNarratorOwned || rm.clubSuperNarratorOwned,
            cloudSyncVersion = maxOf(lm.cloudSyncVersion, rm.cloudSyncVersion),
            lastCloudSyncEpochMs = maxOf(lm.lastCloudSyncEpochMs, rm.lastCloudSyncEpochMs),
            lastTrustedEpochDay = maxOf(lm.lastTrustedEpochDay, rm.lastTrustedEpochDay),
            parentalConfirmPurchases = lm.parentalConfirmPurchases || rm.parentalConfirmPurchases
        )
        val mergedCollection = (if (preferLocalBalances) lc else rc).copy(
            unlocked = mergedUnlocked,
            diamonds = if (preferLocalBalances) maxOf(lc.diamonds, rc.diamonds) else rc.diamonds,
            redeemedAchievementKeys = lc.redeemedAchievementKeys + rc.redeemedAchievementKeys,
            legacyRedeemedIds = lc.legacyRedeemedIds + rc.legacyRedeemedIds,
            purchaseIds = lc.purchaseIds + rc.purchaseIds,
            purchases = mergedPurchasesById.values.toList(),
            meta = mergedMeta
        )
        val mergedChronicle = buildMap {
            putAll(remote.chronicleOutcomes)
            putAll(local.chronicleOutcomes)
        }
        val mergedCodex = (remote.codexSeen + local.codexSeen).distinct().sorted()
        val mergedConfirmedVictories = remote.confirmedVictoryIds + local.confirmedVictoryIds
        val mergedVictoryAchievements = remote.unlockedVictoryAchievementIds + local.unlockedVictoryAchievementIds
        return CloudProfilePayload(
            collection = mergedCollection,
            chronicleOutcomes = mergedChronicle,
            codexSeen = mergedCodex,
            confirmedVictoryIds = mergedConfirmedVictories,
            unlockedVictoryAchievementIds = mergedVictoryAchievements
        )
    }
}

// ---------------------------------------------------------------------------
// 3. Desafio Diário e Placar
// ---------------------------------------------------------------------------

@Serializable
data class DailyChallengeDefinition(
    val epochDay: Long,
    val titlePt: String,
    val seed: Long,
    val riftLevel: Int,
    val bonusEmbers: Int,
    val modifierPt: String
)

@Serializable
data class DailyScoreSubmission(
    val epochDay: Long,
    val grade: CombatGrade,
    val turnsTaken: Int,
    val score: Int,
    val displayAlias: String
)

@Serializable
data class DailyLeaderboardEntry(
    val rank: Int = 0,
    val deviceHash: String,
    val displayAlias: String,
    val grade: CombatGrade,
    val turnsTaken: Int,
    val score: Int,
    val submittedAtMs: Long
)

object DailyChallengeCatalogue {
    private val titles = listOf(
        "Brisa das Cinzas",
        "Vigia do Portão",
        "Coro da Forja",
        "Ecos da Aurora",
        "Vigília Rubra",
        "Lâmina e Cristal",
        "Fenda do Entardecer"
    )
    private val modifiers = listOf(
        "Pontes inspiram mais rápido — feche em poucos turnos.",
        "Vitória sem quedas multiplica a pontuação.",
        "Ritmo curto e Guarda firme superam dano bruto.",
        "Quebra em Dupla rende bônus de prestígio.",
        "Sem repetir luta: busca de Nota S pura."
    )

    fun forEpochDay(epochDay: Long): DailyChallengeDefinition {
        val mixed = (epochDay * 6364136223846793005L) + 1442695040888963407L
        val idxTitle = abs((epochDay % titles.size.toLong()).toInt())
        val idxMod = abs(((epochDay / 2L) % modifiers.size.toLong()).toInt())
        val riftLevel = 1 + abs((epochDay % 4L).toInt()) // F1..F4 acessível e recompensador
        val bonusEmbers = 80 + (riftLevel * 20)
        return DailyChallengeDefinition(
            epochDay = epochDay,
            titlePt = titles[idxTitle],
            seed = abs(mixed).coerceAtLeast(1L),
            riftLevel = riftLevel,
            bonusEmbers = bonusEmbers,
            modifierPt = modifiers[idxMod]
        )
    }

    fun computeScore(grade: CombatGrade, turnsTaken: Int, fallenCount: Int, riftLevel: Int): Int {
        val gradeBase = when (grade) {
            CombatGrade.S -> 1000
            CombatGrade.A -> 750
            CombatGrade.B -> 500
            CombatGrade.C -> 300
        }
        val speedBonus = ((20 - turnsTaken.coerceIn(1, 20)) * 25)
        val cleanBonus = if (fallenCount == 0) 200 else 0
        val riftBonus = riftLevel.coerceIn(0, 10) * 80
        return gradeBase + speedBonus + cleanBonus + riftBonus
    }
}

// ---------------------------------------------------------------------------
// 4. Catálogo Comercial Play Billing & Conformidade ECA Digital (Lei 15.211/2025)
// ---------------------------------------------------------------------------

@Serializable
enum class BillingProductType { INAPP, SUBS }

@Serializable
enum class BillingProductCategory { PASS, MEMBERSHIP, WORLD, BUNDLE, STARTER }

@Serializable
data class BillingProductSpec(
    val productId: String,
    val titlePt: String,
    val descriptionPt: String,
    val type: BillingProductType,
    val category: BillingProductCategory,
    val suggestedPriceBrlLabel: String,
    val permanent: Boolean = true,
    val grantsEraId: String? = null,
    val grantsTechniquePackId: String? = null
)

@Serializable
data class PurchaseVerificationRequest(
    val productId: String,
    val purchaseToken: String,
    val orderId: String? = null,
    val packageName: String = "br.com.ressonancia.game"
)

@Serializable
enum class ReceiptVerificationStatus {
    VERIFIED,
    ALREADY_CONSUMED,
    INVALID_RECEIPT,
    BILLING_NOT_CONFIGURED
}

@Serializable
data class PurchaseVerificationResponse(
    val status: ReceiptVerificationStatus,
    val productId: String,
    val messagePt: String,
    val serverOrderId: String? = null
)

/**
 * Conformidade ECA Digital (Lei 15.211/2025):
 * - Zero gacha / caixas aleatórias pagas com dinheiro real.
 * - Transparência total de preço BRL e recorrência antes de chamar a loja.
 * - Confirmação parental opcional configurável no perfil.
 */
object EcaCompliancePolicy {
    const val ALLOW_RANDOM_LOOTBOXES: Boolean = false
    const val LAW_REFERENCE_PT: String = "ECA Digital (Lei 15.211/2025)"
    const val DISCLOSURE_PT: String =
        "Compra transparente e sem sorteios/gacha: você recebe exatamente os itens listados. " +
            "Sem cobrança automática em compras únicas. Gerenciamento e reembolsos são feitos diretamente na Google Play."
}

/**
 * Produtos comerciais da Onda 2 (separados de `ShopCatalogue.skus`, que permanece inalterado
 * e bloqueado para venda até a conta Play Console passar para Comerciante).
 */
object BillingProductCatalogue {
    const val PRODUCT_ELO_PASS_GOLDEN = "elo_pass_golden"
    const val PRODUCT_CLUB_SUPER_NARRATOR = "club_super_narrator"
    const val PRODUCT_STARTER_BUNDLE = "bundle_boas_vindas"
    const val PRODUCT_WORLD_VOLTERIA = "world_futuro_volteria"

    val products: List<BillingProductSpec> = listOf(
        BillingProductSpec(
            productId = PRODUCT_ELO_PASS_GOLDEN,
            titlePt = "Passe do Elo · Trilha Dourada",
            descriptionPt = "Desbloqueia permanentemente os 25 marcos cosméticos e bônus de Cinzas da trilha Dourada. Sem prazo nem FOMO.",
            type = BillingProductType.INAPP,
            category = BillingProductCategory.PASS,
            suggestedPriceBrlLabel = "R$ 19,90 (único)",
            permanent = true
        ),
        BillingProductSpec(
            productId = PRODUCT_CLUB_SUPER_NARRATOR,
            titlePt = "Clube do Super Narrador",
            descriptionPt = "Assinatura mensal opcional: vozes extras de narração, selo de apoiador e bônus cosmético mensal. Cancele quando quiser.",
            type = BillingProductType.SUBS,
            category = BillingProductCategory.MEMBERSHIP,
            suggestedPriceBrlLabel = "R$ 9,90/mês",
            permanent = false
        ),
        BillingProductSpec(
            productId = PRODUCT_STARTER_BUNDLE,
            titlePt = "Pacote de Boas-Vindas",
            descriptionPt = "Uma vez por conta: 1 pacote de técnicas à escolha + 300 Cinzas do Elo + verso cosmético exclusivo.",
            type = BillingProductType.INAPP,
            category = BillingProductCategory.STARTER,
            suggestedPriceBrlLabel = "R$ 14,90 (único)",
            permanent = true
        ),
        BillingProductSpec(
            productId = PRODUCT_WORLD_VOLTERIA,
            titlePt = "Acesso Definitivo · Voltéria",
            descriptionPt = "Garante acesso permanente à era Futura de Solvarra e à Ponte Alvorada Dupla com desconto proporcional.",
            type = BillingProductType.INAPP,
            category = BillingProductCategory.WORLD,
            suggestedPriceBrlLabel = "R$ 24,90 (único)",
            permanent = true,
            grantsEraId = "futuro_volteria"
        )
    )

    private val byId = products.associateBy { it.productId }

    fun productOf(productId: String): BillingProductSpec? = byId[productId]
}

/** Estado de prontidão do faturamento real em tempo de execução. */
@Serializable
enum class BillingAvailability {
    READY,
    MERCHANT_PENDING,
    NETWORK_UNAVAILABLE
}
