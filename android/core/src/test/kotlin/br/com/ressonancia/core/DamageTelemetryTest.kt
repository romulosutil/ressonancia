package br.com.ressonancia.core

import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.replay.*
import br.com.ressonancia.core.rules.*
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.*
import org.junit.Assert.*
import org.junit.Test

class DamageTelemetryTest {
    private val json = Json { encodeDefaults = true }

    @Test fun calmariaBelongsToTheTurnItOpensAndDoesNotPolluteThePreviousTurnOrCareer() {
        val base = GameEngine.setupCombat("calmaria", "a", 42L, listOf(EnemyKind.KAEL))
        val state = base.copy(enemies = listOf(base.enemies.first().copy(currentIntention = EnemyIntention("wait", "Espera"))))
        val first = GameEngine.resolveTurn(state, HeroTurnPlan(HeroId.RHEN), HeroTurnPlan(HeroId.ILSA), "t1")
        assertEquals(1, first.nextState.ilsa.sparksGainedThisTurn)
        val t1 = TelemetryRecorder.recordTurnTelemetry(state, first).last()
        assertTrue(t1.sparksGainedBySource.isEmpty())
        assertEquals(0, t1.careerSparksAfterTurn)
        val second = GameEngine.resolveTurn(first.nextState, HeroTurnPlan(HeroId.RHEN), HeroTurnPlan(HeroId.ILSA), "t2")
        val t2 = TelemetryRecorder.recordTurnTelemetry(first.nextState, second).last()
        assertEquals(listOf("Calmaria"), t2.sparksGainedBySource)
        assertEquals(1, t2.careerSparksAfterTurn)
    }

    private fun hit(state: CombatState, damage: Int, removeGuard: Boolean = false,
                    events: MutableList<CombatDomainEvent>): CombatState = DamageAndEffectsRules.applyDamageToEnemy(
        state, HeroId.RHEN, "Teste", state.enemies.first().instanceId, damage,
        true, false, removeGuard, false, false, false, events)

    @Test fun hpGuardAndOverkillConserveReceivedDamageIncludingZeroAndExactLethalHits() {
        for (hp in listOf(0, 3, 10, 100)) for (guard in listOf(0, 4, 20)) for (damage in listOf(0, 3, 10, 24)) {
            val hit = DamageAndEffectsRules.computeHitNumbers(damage, defenderGuard = guard, defenderHp = hp, config = RulesetCatalogue.defaultRuleset)
            assertEquals(hit.receivedDamage, hit.absorbedByGuard + hit.hpLost + hit.overkillDamage)
            assertTrue(hit.hpLost in 0..hp)
            assertTrue(hit.absorbedByGuard in 0..guard)
            assertTrue(hit.overkillDamage >= 0)
        }
        val exact = DamageAndEffectsRules.computeHitNumbers(14, defenderGuard = 4, defenderHp = 10, config = RulesetCatalogue.defaultRuleset)
        assertEquals(0, exact.overkillDamage)
    }

    @Test fun previewAndCommittedLethalHitUseIdenticalNumbersWithoutCountingGuardRemovalAsDamage() {
        val base = GameEngine.setupCombat("hp", "a", 42L, listOf(EnemyKind.KAEL))
        val state = base.copy(enemies = listOf(base.enemies.first().copy(hp = 8, guard = 4)))
        val snapshot = json.encodeToString(state)
        val preview = DamageAndEffectsRules.computeHeroHitAgainstEnemy(state, HeroId.RHEN,
            state.enemies.first(), 20, true, false, false)
        assertEquals(snapshot, json.encodeToString(state))
        val events = mutableListOf<CombatDomainEvent>()
        val after = hit(state, 20, events = events)
        val event = events.filterIsInstance<CombatDomainEvent.DamageDealtToEnemy>().single()
        assertEquals(8, event.hpLost)
        assertEquals(4, event.absorbedByGuard)
        assertEquals(8, event.overkillDamage)
        assertEquals(preview.hpLost, event.hpLost)
        assertEquals(preview.overkillDamage, event.overkillDamage)
        assertEquals(DamageAccounting.CURRENT_VERSION, event.damageAccountingVersion)
        assertEquals(0, after.enemies.first().hp)
        hit(after, 20, events = events)
        assertEquals(1, events.filterIsInstance<CombatDomainEvent.DamageDealtToEnemy>().size)

        val removedEvents = mutableListOf<CombatDomainEvent>()
        hit(state, 20, removeGuard = true, events = removedEvents)
        val removedHit = removedEvents.filterIsInstance<CombatDomainEvent.DamageDealtToEnemy>().single()
        assertEquals(4, removedEvents.filterIsInstance<CombatDomainEvent.GuardRemovedBeforeHit>().single().removedGuard)
        assertEquals(0, removedHit.absorbedByGuard)
        assertEquals(8, removedHit.hpLost)
        assertEquals(12, removedHit.overkillDamage)
    }

    @Test fun lethalEnemyHitReportsActualHeroHpLossAndExcessSeparately() {
        val base = GameEngine.setupCombat("fallen", "a", 42L, listOf(EnemyKind.ECO_LOBO))
        val state = base.copy(rhen = base.rhen.copy(hp = 5, guard = 3), enemies = listOf(
            base.enemies.first().copy(currentIntention = EnemyIntention("lethal", "Golpe",
                targetRule = IntentionTargetRule.HIGHEST_HP,
                damageComponents = listOf(AnnouncedDamageComponent(HeroId.RHEN, 20))))))
        val events = mutableListOf<CombatDomainEvent>()
        val after = EnemyRules.resolveEnemyActions(state, events)
        val event = events.filterIsInstance<CombatDomainEvent.DamageDealtToHero>().single()
        assertEquals(5, event.hpLost)
        assertEquals(3, event.absorbedByGuard)
        assertEquals(12, event.overkillDamage)
        assertTrue(after.rhen.isFallen)
        val logs = TelemetryRecorder.recordTurnTelemetry(state, TurnResolutionResult("r", 1, after, events, emptyList()))
        assertEquals(5, logs.first().damageTakenHp)
        assertEquals(12, logs.first().overkillDamageTaken)
    }

    @Test fun areaDamageCapsEachTargetIndependentlyAndContributionExcludesExcess() {
        val base = GameEngine.setupCombat("area", "a", 42L, listOf(EnemyKind.ECO_LOBO, EnemyKind.ECO_LOBO))
        val physical = PhysicalCard("area_card", HeroId.RHEN, CardAbilityId.INVESTIDA_RUBRA, CardType.ATTACK)
        val state = base.copy(rhen = base.rhen.copy(hand = listOf(HandStack(physical.abilityId, physical.cardType,
            CardRank.GOLD, listOf(physical)))), enemies = base.enemies.mapIndexed { index, enemy ->
            enemy.copy(hp = if (index == 0) 3 else 9, guard = if (index == 0) 2 else 4)
        })
        val result = GameEngine.resolveTurn(state, HeroTurnPlan(HeroId.RHEN, paidActions = listOf(
            PlannedAction(ActionVerb.PLAY, physical.id, ActionTarget.EnemyTarget(state.enemies.first().instanceId)))), HeroTurnPlan(HeroId.ILSA))
        assertEquals(CombatPhase.VICTORY, result.nextState.phase)
        assertEquals(12, result.contributionSummary.rhen.damageToEnemyHp)
        assertEquals(6, result.contributionSummary.rhen.damageToEnemyGuard)
        assertEquals(18, result.contributionSummary.rhen.overkillDamageToEnemy)
        assertEquals(18, result.contributionSummary.rhen.totalOffensiveOutput)
    }

    @Test fun resonanceIsCountedOnceAsSharedDamageAndSurvivesSerializationAndRepeatedCommit() {
        val base = ReferenceScenarios.createDoubleResonanceReadyScenario(config = RulesetCatalogue.rulesetT1) // Resonance 50
        val state = base.copy(enemies = listOf(base.enemies.first().copy(hp = 105, guard = 5)))
        fun plan(hero: HeroId) = HeroTurnPlan(hero, paidActions = listOf(
            PlannedAction(ActionVerb.ULTIMATE, target = ActionTarget.EnemyTarget(state.enemies.first().instanceId))))
        val result = GameEngine.resolveTurn(state, plan(HeroId.RHEN), plan(HeroId.ILSA), "once")
        val shared = TelemetryRecorder.recordSharedTurnDamage(result)
        assertTrue(result.nextState.resonanceTriggeredThisCombat)
        assertEquals(20, shared.damageToEnemyHp)
        assertEquals(30, shared.overkillDamage)
        val logs = TelemetryRecorder.recordTurnTelemetry(state, result)
        assertEquals(105, logs.sumOf { it.damageDealtToEnemyHp } + shared.damageToEnemyHp)
        assertEquals(5, logs.sumOf { it.damageDealtToEnemyGuard } + shared.damageToEnemyGuard)
        val restored = json.decodeFromString<TurnResolutionResult>(json.encodeToString(result))
        assertEquals(result, restored)
        val duplicate = GameEngine.resolveTurn(restored.nextState, plan(HeroId.RHEN), plan(HeroId.ILSA), "once")
        assertTrue(duplicate.events.isEmpty())
        assertEquals(restored.nextState, duplicate.nextState)
    }

    @Test fun oldReportsRemainExplicitlyLegacyWhileNewAndMixedReportsSeparateDamage() {
        val state = GameEngine.setupCombat("legacy", "a", 42L, listOf(EnemyKind.ECO_LOBO))
        val empty = TurnResolutionResult("r", 1, state, emptyList(), emptyList())
        val current = TelemetryRecorder.recordTurnTelemetry(state, empty).first().copy(
            damageDealtToEnemyHp = 7, damageDealtToEnemyGuard = 3, overkillDamageToEnemy = 5)
        val legacyJson = JsonObject(json.encodeToJsonElement(current).jsonObject.filterKeys {
            it !in setOf("damageAccountingVersion", "overkillDamageToEnemy", "overkillDamageTaken", "botPolicyVersion")
        })
        val legacy = json.decodeFromJsonElement<HeroTurnTelemetry>(legacyJson)
        assertEquals(DamageAccounting.LEGACY_VERSION, legacy.damageAccountingVersion)
        assertNull(legacy.botPolicyVersion)
        val attempt = CombatAttemptReport("legacy", "a", false, combatSeed = 42L, outcome = "VICTORY",
            totalTurns = 1, resonanceTriggered = false, heroTurnLogs = listOf(legacy, current))
        val report = PlaytestReport(sessionId = "s", adventureId = "a", adventureSeed = 42L,
            mode = GameMode.SOLO_BOT, humanHero = HeroId.ILSA, naturalAttempts = listOf(attempt))
        val restored = json.decodeFromString<PlaytestReport>(TelemetryRecorder.exportReportAsJson(report))
        assertEquals(report, restored)
        val markdown = TelemetryRecorder.exportReportAsMarkdownSummary(restored)
        assertTrue(markdown.contains("7 dano efetivo em Vida"))
        assertTrue(markdown.contains("7 dano em Vida legado (inclui excesso não separável)"))
        assertTrue(markdown.contains("5 excesso"))
        assertTrue(markdown.contains("6 dano na Guarda inimiga"))
    }

    @Test fun markdownSummaryIncludesSoloHumanHeroOnlyInSoloMode() {
        val solo = PlaytestReport(
            sessionId = "s-solo",
            adventureId = "a-solo",
            adventureSeed = 42L,
            mode = GameMode.SOLO_BOT,
            humanHero = HeroId.ILSA,
            naturalAttempts = emptyList()
        )
        val localDuo = solo.copy(mode = GameMode.LOCAL_DUO)

        val soloMd = TelemetryRecorder.exportReportAsMarkdownSummary(solo)
        val duoMd = TelemetryRecorder.exportReportAsMarkdownSummary(localDuo)

        assertTrue(soloMd.contains("(Herói humano no solo: Ilsa)"))
        org.junit.Assert.assertFalse(duoMd.contains("Herói humano no solo"))
    }
}
