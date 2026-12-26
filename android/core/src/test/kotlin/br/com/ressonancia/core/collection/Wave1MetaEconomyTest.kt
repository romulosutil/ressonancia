package br.com.ressonancia.core.collection

import br.com.ressonancia.core.content.AchievementCatalogue
import br.com.ressonancia.core.content.CollectionCatalogue
import br.com.ressonancia.core.content.CombatBanterCatalogue
import br.com.ressonancia.core.content.BanterTrigger
import br.com.ressonancia.core.content.CosmeticSlot
import br.com.ressonancia.core.content.MetaEconomyCatalogue
import br.com.ressonancia.core.content.RiftEscalationCatalogue
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.CardAbilityId
import br.com.ressonancia.core.model.EnemyKind
import br.com.ressonancia.core.model.HeroId
import br.com.ressonancia.core.shop.ShopCatalogue
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Wave1MetaEconomyTest {

    @Test
    fun `combat grade caps at B and zeroes streak multiplier when fight was retried`() {
        val cleanS = CombatGradeCalculator.evaluate(
            turnsTaken = 3,
            heroHpPctRemaining = 90,
            fallenCount = 0,
            retriesUsedInFight = 0,
            resonanceCount = 1,
            duoBreakCount = 1,
            isElite = false,
            isBoss = false,
            eloStreak = 3,
            riftLevel = 2
        )
        assertEquals(CombatGrade.S, cleanS.grade)
        assertEquals(130, cleanS.streakMultiplierPct)
        assertEquals(120, cleanS.riftMultiplierPct)

        val retried = CombatGradeCalculator.evaluate(
            turnsTaken = 3,
            heroHpPctRemaining = 90,
            fallenCount = 0,
            retriesUsedInFight = 1,
            resonanceCount = 1,
            duoBreakCount = 1,
            isElite = false,
            isBoss = false,
            eloStreak = 3,
            riftLevel = 2
        )
        assertEquals(CombatGrade.B, retried.grade)
        assertEquals(100, retried.streakMultiplierPct)
        assertTrue(retried.totalEmbers < cleanS.totalEmbers)
    }

    @Test
    fun `proportional technique bundle charges only missing cards in clean multiples of 20`() {
        val pack = CollectionCatalogue.j4TechniquePacks.first()
        val fresh = PlayerCollection(diamonds = 100)
        assertEquals(60, ShopCatalogue.diamondBundlePrice(pack.packId, fresh))

        val partial = fresh.unlock(pack.abilities.first())
        assertEquals(40, ShopCatalogue.diamondBundlePrice(pack.packId, partial))

        val bought = partial.purchaseBundleWithDiamonds(pack.packId, "bundle_test_1")
        assertEquals(PurchaseStatus.PURCHASED, bought.status)
        assertEquals(40, bought.charged)
        assertEquals(60, bought.collection.diamonds)
        assertTrue(pack.abilities.all { bought.collection.isUnlocked(it) })

        val replay = bought.collection.purchaseBundleWithDiamonds(pack.packId, "bundle_test_1")
        assertEquals(PurchaseStatus.ALREADY_PROCESSED, replay.status)
        assertEquals(0, replay.charged)
    }

    @Test
    fun `j4 bundle shop ratio stays inside 0_25 to 0_35 with rift clear diamonds`() {
        val p = AchievementCatalogue.presenteBudgetWithRifts()
        val c = AchievementCatalogue.bundleShopCost(RulesetCatalogue.rulesetJ4)
        val ratio = p.toDouble() / c.toDouble()
        assertEquals(190, p)
        assertEquals(620, c)
        assertTrue("Esperado r em 0.25..0.35, veio $ratio", ratio in 0.25..0.35)
    }

    @Test
    fun `daily streak shield protects one missed day and blocks clock rollback`() {
        var col = PlayerCollection()
        val d1 = MetaProgressionEngine.claimDailyStreak(col, 100L)
        assertEquals(MetaActionStatus.SUCCESS, d1.status)
        col = d1.collection.copy(meta = d1.collection.meta.copy(dailyStreakDays = 4, streakShields = 1, lastActiveEpochDay = 100L, streakClaimedEpochDay = 100L))

        // Clock rollback to day 99 must not allow double claim
        val rollback = MetaProgressionEngine.claimDailyStreak(col, 99L)
        assertEquals(MetaActionStatus.ALREADY_PROCESSED, rollback.status)

        // Skipping day 101 consumes 1 shield and keeps climbing
        val shielded = MetaProgressionEngine.claimDailyStreak(col, 102L)
        assertEquals(MetaActionStatus.SUCCESS, shielded.status)
        assertEquals(0, shielded.collection.meta.streakShields)
        assertEquals(5, shielded.collection.meta.dailyStreakDays)
    }

    @Test
    fun `cosmetics and extra deck slots only spend embers and enforce bearer level`() {
        val low = PlayerCollection(meta = MetaProgressionState(masteryEmbers = 1000))
        val tier2 = MetaEconomyCatalogue.cosmeticOf("back_geada_real")!!
        assertEquals(MetaActionStatus.LEVEL_TOO_LOW, MetaProgressionEngine.purchaseCosmetic(low, tier2.id).status)

        val tier1 = MetaEconomyCatalogue.cosmeticsBySlot(CosmeticSlot.CARD_BACK).first()
        val bought = MetaProgressionEngine.purchaseCosmetic(low, tier1.id)
        assertEquals(MetaActionStatus.SUCCESS, bought.status)
        assertEquals(tier1.id, bought.collection.meta.equippedCardBackId)
        assertEquals(1000 - tier1.emberPrice, bought.collection.meta.masteryEmbers)

        val slotBought = MetaProgressionEngine.unlockExtraDeckSlot(bought.collection)
        assertEquals(MetaActionStatus.SUCCESS, slotBought.status)
        assertEquals(4, slotBought.collection.meta.maxDeckPresetsPerHero())
    }

    @Test
    fun `default MetaProgressionState stays absent from serialized legacy PlayerCollection`() {
        val json = Json { encodeDefaults = false }
        val encoded = json.encodeToString(PlayerCollection.serializer(), PlayerCollection())
        assertFalse("meta default não deve aparecer em perfis vazios: $encoded", encoded.contains("\"meta\""))
    }

    @Test
    fun `rift escalation scales hp, caps scars and blocks retry at level 9 plus`() {
        assertEquals(100, RiftEscalationCatalogue.scaleEnemyHp(100, 0))
        assertEquals(150, RiftEscalationCatalogue.scaleEnemyHp(100, 10))
        assertEquals(70, RiftEscalationCatalogue.applyScarPenalty(100, 2, 3))
        assertEquals(50, RiftEscalationCatalogue.applyScarPenalty(100, 10, 3))
        assertEquals(0, RiftEscalationCatalogue.specOf(9).retriesAllowed)
        assertEquals(100, RiftEscalationCatalogue.totalFirstClearDiamonds)
    }

    @Test
    fun `combat banter catalogue returns short deterministic lines for every trigger`() {
        for (trigger in BanterTrigger.entries) {
            val line = CombatBanterCatalogue.pick(trigger, HeroId.RHEN, EnemyKind.KAEL, turnNumber = 1)
            assertNotNull("Sem banter para $trigger", line)
            assertTrue("Banter longo demais para $trigger: ${line!!.textPt}", line.textPt.length <= 65)
        }
    }

    @Test
    fun `legacy journeys keep metaRewardsEnabled false while rift journeys track grade streak scars and retry cap`() {
        val def = br.com.ressonancia.core.content.JourneyCatalogue.world1
        val cfg = RulesetCatalogue.rulesetJ4
        val legacy = br.com.ressonancia.core.adventure.AdventureEngine.createNewJourney(
            adventureId = "legacy_test",
            sessionId = "sess_leg",
            seed = 42L,
            mode = br.com.ressonancia.core.model.GameMode.SOLO_BOT,
            definition = def,
            config = cfg
        )
        assertFalse(legacy.journey!!.metaRewardsEnabled)
        assertEquals(0, legacy.journey!!.riftLevel)

        val trial = CardAbilityId.GATILHO_CONTINUO
        val riftRun = br.com.ressonancia.core.adventure.AdventureEngine.createNewJourney(
            adventureId = "rift_test",
            sessionId = "sess_rift",
            seed = 42L,
            mode = br.com.ressonancia.core.model.GameMode.SOLO_BOT,
            definition = def,
            config = cfg,
            riftLevel = 3,
            trialCardId = trial,
            metaRewardsEnabled = true
        )
        assertTrue(riftRun.journey!!.metaRewardsEnabled)
        assertEquals(3, riftRun.journey!!.riftLevel)
        assertEquals(trial, riftRun.journey!!.trialCardId)
        assertTrue(trial in riftRun.journey!!.loanedFor(HeroId.RHEN))

        // Enter Act 1 fight (vila) and trigger retry -> scar increases and eloStreak stays 0
        val afterChoice = br.com.ressonancia.core.adventure.AdventureEngine.commitChoice(riftRun, "opt_j1_vila", "c1")
        val inCombat = br.com.ressonancia.core.adventure.JourneyDirector.confirmDeck(afterChoice, "c2")
        val retried = br.com.ressonancia.core.adventure.AdventureEngine.retryCurrentCombatWithFullHp(inCombat, "r1")
        assertEquals(1, retried.journey!!.scarStacks)
        assertEquals(1, retried.journey!!.retriesUsedInRun)
        assertEquals(0, retried.journey!!.eloStreak)
        assertTrue(retried.resumeSummaryTextPt.contains("Cicatriz"))

        // Rift 9 blocks retries completely
        val rift9 = br.com.ressonancia.core.adventure.AdventureEngine.createNewJourney(
            adventureId = "rift9_test",
            sessionId = "sess_r9",
            seed = 42L,
            mode = br.com.ressonancia.core.model.GameMode.SOLO_BOT,
            definition = def,
            config = cfg,
            riftLevel = 9,
            metaRewardsEnabled = true
        )
        val r9Combat = br.com.ressonancia.core.adventure.JourneyDirector.confirmDeck(
            br.com.ressonancia.core.adventure.AdventureEngine.commitChoice(rift9, "opt_j1_vila", "c1"),
            "c2"
        )
        val r9Retry = br.com.ressonancia.core.adventure.AdventureEngine.retryCurrentCombatWithFullHp(r9Combat, "r1")
        assertEquals(r9Combat.attemptCounter, r9Retry.attemptCounter)
        assertEquals(0, r9Retry.journey!!.retriesUsedInRun)
    }
}
