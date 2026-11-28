package br.com.ressonancia.core

import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.replay.ReferenceScenarios
import br.com.ressonancia.core.rules.GameEngine
import br.com.ressonancia.core.rules.TurnPlaybackBuilder
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.*
import org.junit.Test

/**
 * T2-DUO B1: a save written by 0.2.3 (T.1) with the playback of a Double Resonance turn still pending kept the
 * 0.2.3 steps, whose "RESSONÂNCIA DUPLA" step repeated the fixed damage on top of the real hit step ("−50 Vida"
 * twice for 50 real). The stored presentation is rebuilt from the confirmed events; nothing else changes.
 */
class LegacyResonancePlaybackTest {
    private val json = Json { ignoreUnknownKeys = true }

    private fun legacyResult(): TurnResolutionResult {
        val text = javaClass.getResourceAsStream("/t2duo/save-023-seed412-ressonancia-pendente.json")!!
            .reader(Charsets.UTF_8).use { it.readText() }
        return json.decodeFromJsonElement(TurnResolutionResult.serializer(),
            json.parseToJsonElement(text).jsonObject.getValue("pendingAnimationResult"))
    }

    private fun shownResonanceDamage(result: TurnResolutionResult): Int {
        val target = result.events.filterIsInstance<CombatDomainEvent.DoubleResonanceTriggered>().single().targetEnemyId
        return result.causeAndEffectSteps
            .filter { it.targetEnemyId == target && it.soundCue == PlaybackSoundCue.ULTIMATE_RESONANCE }.sumOf { it.damageToHp }
    }

    @Test fun playbackSavedBy023ShowsTheResonanceDamageOnceAfterRebuild() {
        val stored = legacyResult()
        assertEquals("5.0-T.1", stored.nextState.rulesetVersion)
        val hit = stored.events.filterIsInstance<CombatDomainEvent.DamageDealtToEnemy>().single { it.isResonance }
        assertEquals("0.2.3 stored the resonance damage twice", 2 * hit.hpLost, shownResonanceDamage(stored))

        val rebuilt = TurnPlaybackBuilder.withRebuiltPresentation(stored)
        assertEquals(hit.hpLost, shownResonanceDamage(rebuilt))
        assertEquals(stored.causeAndEffectSteps.size, rebuilt.causeAndEffectSteps.size) // saved step index stays valid
        // Presentation only: state, events, IDs and headlines are the recorded ones.
        assertEquals(stored.copy(causeAndEffectSteps = rebuilt.causeAndEffectSteps,
            contributionSummary = rebuilt.contributionSummary), rebuilt)
        assertSame(rebuilt, TurnPlaybackBuilder.withRebuiltPresentation(rebuilt))
    }

    @Test fun resultsBuiltByThisVersionComeBackUnchanged() {
        for (config in listOf(RulesetCatalogue.rulesetT1, RulesetCatalogue.rulesetT2)) {
            val state = ReferenceScenarios.createDoubleResonanceReadyScenario(config = config)
            fun plan(hero: HeroId) = HeroTurnPlan(hero, paidActions = listOf(
                PlannedAction(ActionVerb.ULTIMATE, target = ActionTarget.EnemyTarget(state.enemies.single().instanceId))))
            val result = GameEngine.resolveTurn(state, plan(HeroId.RHEN), plan(HeroId.ILSA), "res")
            assertTrue(result.events.any { it is CombatDomainEvent.DoubleResonanceTriggered })
            assertSame(result, TurnPlaybackBuilder.withRebuiltPresentation(result))
        }
        // Results saved before the step playback existed keep their text history.
        val textOnly = legacyResult().copy(causeAndEffectSteps = emptyList())
        assertSame(textOnly, TurnPlaybackBuilder.withRebuiltPresentation(textOnly))
    }
}
