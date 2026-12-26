package br.com.ressonancia.core.wave2

import br.com.ressonancia.core.collection.CombatGrade
import br.com.ressonancia.core.collection.MetaActionStatus
import br.com.ressonancia.core.collection.MetaProgressionEngine
import br.com.ressonancia.core.collection.MetaProgressionState
import br.com.ressonancia.core.collection.PlayerCollection
import br.com.ressonancia.core.collection.PurchaseRecord
import br.com.ressonancia.core.model.CardAbilityId
import br.com.ressonancia.core.model.HeroId
import br.com.ressonancia.core.shop.SkuId
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class Wave2CoreTest {

    @Test
    fun `trusted clock prevents rollback and advances monotonically using server anchor`() {
        val snap = ServerTimeSnapshot(serverEpochMs = 20_500L * TrustedClock.MS_PER_DAY + 3_600_000L, serverEpochDay = 20_500L)
        // Mesmo se o relógio local for recuado para 19_000, vale o servidor.
        val day0 = TrustedClock.effectiveEpochDay(
            localEpochDay = 19_000L,
            maxEpochDaySeen = 20_499L,
            serverSnapshot = snap,
            anchorMonotonicMs = 1_000L,
            nowMonotonicMs = 1_000L
        )
        assertEquals(20_500L, day0)
        assertTrue(TrustedClock.isClockRollbackDetected(19_000L, day0))

        // 24h monotônicas depois, o dia confiável avança para 20_501 sem depender do relógio do sistema.
        val day1 = TrustedClock.effectiveEpochDay(
            localEpochDay = 19_000L,
            maxEpochDaySeen = 20_500L,
            serverSnapshot = snap,
            anchorMonotonicMs = 1_000L,
            nowMonotonicMs = 1_000L + TrustedClock.MS_PER_DAY
        )
        assertEquals(20_501L, day1)
    }

    @Test
    fun `cloud merger never drops purchases cosmetics pass milestones or higher rift records`() {
        val local = CloudProfilePayload(
            collection = PlayerCollection(
                unlocked = mapOf(HeroId.RHEN to setOf(CardAbilityId.CORTE_SOLAR)),
                diamonds = 40,
                redeemedAchievementKeys = setOf("ach:a"),
                purchaseIds = setOf("p1"),
                purchases = listOf(PurchaseRecord("p1", SkuId("card:corte_solar"), 20)),
                meta = MetaProgressionState(
                    masteryEmbers = 180,
                    bearerXp = 300,
                    unlockedCosmetics = setOf("back_brasa"),
                    eloPassXp = 220,
                    eloPassClaimedFreeMilestones = setOf(1, 2),
                    eloPassPremiumOwned = true,
                    highestRiftClearedByEra = mapOf("presente" to 3),
                    maxEpochDaySeen = 20_505L
                )
            ),
            chronicleOutcomes = mapOf("p_vila" to "protegeu"),
            codexSeen = listOf("k2", "k1"),
            confirmedVictoryIds = setOf("v1"),
            unlockedVictoryAchievementIds = setOf("VILA_PROTEGIDA")
        )
        val remote = CloudProfilePayload(
            collection = PlayerCollection(
                unlocked = mapOf(HeroId.ILSA to setOf(CardAbilityId.LANCA_DE_CRISTAL)),
                diamonds = 90,
                redeemedAchievementKeys = setOf("ach:b"),
                purchaseIds = setOf("p2"),
                purchases = listOf(PurchaseRecord("p2", SkuId("card:lanca_de_cristal"), 40)),
                meta = MetaProgressionState(
                    masteryEmbers = 260,
                    bearerXp = 150,
                    unlockedCosmetics = setOf("frame_auro"),
                    eloPassXp = 400,
                    eloPassClaimedFreeMilestones = setOf(2, 3),
                    clubSuperNarratorOwned = true,
                    highestRiftClearedByEra = mapOf("presente" to 5),
                    maxEpochDaySeen = 20_502L
                )
            ),
            chronicleOutcomes = mapOf("p_portao" to "abriu"),
            codexSeen = listOf("k3", "k1"),
            confirmedVictoryIds = setOf("v2"),
            unlockedVictoryAchievementIds = setOf("KAEL_DERROTADO")
        )

        val merged = CloudProfileMerger.merge(local, remote, preferLocalBalances = true)
        assertEquals(setOf("v1", "v2"), merged.confirmedVictoryIds)
        assertEquals(setOf("VILA_PROTEGIDA", "KAEL_DERROTADO"), merged.unlockedVictoryAchievementIds)
        assertEquals(setOf(CardAbilityId.CORTE_SOLAR), merged.collection.unlocked[HeroId.RHEN])
        assertEquals(setOf(CardAbilityId.LANCA_DE_CRISTAL), merged.collection.unlocked[HeroId.ILSA])
        assertEquals(setOf("ach:a", "ach:b"), merged.collection.redeemedAchievementKeys)
        assertEquals(setOf("p1", "p2"), merged.collection.purchaseIds)
        assertEquals(2, merged.collection.purchases.size)
        assertEquals(90, merged.collection.diamonds)
        assertEquals(260, merged.collection.meta.masteryEmbers)
        assertEquals(300, merged.collection.meta.bearerXp)
        assertEquals(setOf("back_brasa", "frame_auro"), merged.collection.meta.unlockedCosmetics)
        assertEquals(setOf(1, 2, 3), merged.collection.meta.eloPassClaimedFreeMilestones)
        assertTrue(merged.collection.meta.eloPassPremiumOwned)
        assertTrue(merged.collection.meta.clubSuperNarratorOwned)
        assertEquals(5, merged.collection.meta.highestRiftCleared("presente"))
        assertEquals(20_505L, merged.collection.meta.maxEpochDaySeen)
        assertEquals(listOf("k1", "k2", "k3"), merged.codexSeen)
        assertEquals(mapOf("p_portao" to "abriu", "p_vila" to "protegeu"), merged.chronicleOutcomes)
    }

    @Test
    fun `daily challenge is deterministic per epochDay and scores reward clean speed`() {
        val d1 = DailyChallengeCatalogue.forEpochDay(20_500L)
        val d1Again = DailyChallengeCatalogue.forEpochDay(20_500L)
        val d2 = DailyChallengeCatalogue.forEpochDay(20_501L)
        assertEquals(d1, d1Again)
        assertNotEquals(d1.seed, d2.seed)
        assertTrue(d1.riftLevel in 1..4)

        val cleanS = DailyChallengeCatalogue.computeScore(CombatGrade.S, turnsTaken = 3, fallenCount = 0, riftLevel = 2)
        val messyB = DailyChallengeCatalogue.computeScore(CombatGrade.B, turnsTaken = 8, fallenCount = 1, riftLevel = 2)
        assertTrue(cleanS > messyB)
    }

    @Test
    fun `eca compliance forbids gacha and pass activation is idempotent`() {
        assertFalse(EcaCompliancePolicy.ALLOW_RANDOM_LOOTBOXES)
        assertTrue(BillingProductCatalogue.products.any { it.productId == BillingProductCatalogue.PRODUCT_ELO_PASS_GOLDEN })

        val base = PlayerCollection()
        val first = MetaProgressionEngine.activateEloPassPremium(base, "order_1")
        assertEquals(MetaActionStatus.SUCCESS, first.status)
        assertTrue(first.collection.meta.eloPassPremiumOwned)
        assertEquals(MetaActionStatus.ALREADY_PROCESSED, MetaProgressionEngine.activateEloPassPremium(first.collection, "order_1").status)

        val guarded = MetaProgressionEngine.setParentalPurchaseGuard(first.collection, true)
        assertTrue(guarded.meta.parentalConfirmPurchases)

        // Default fields stay omitted in JSON for legacy compatibility.
        val json = Json.encodeToString(MetaProgressionState())
        assertFalse(json.contains("cloudSyncVersion"))
        assertFalse(json.contains("clubSuperNarratorOwned"))
        assertFalse(json.contains("parentalConfirmPurchases"))
    }
}
