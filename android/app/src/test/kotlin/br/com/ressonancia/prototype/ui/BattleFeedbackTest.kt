package br.com.ressonancia.prototype.ui

import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.replay.ReferenceScenarios
import br.com.ressonancia.prototype.R
import br.com.ressonancia.prototype.audio.availableMusic
import br.com.ressonancia.prototype.audio.musicDuck
import br.com.ressonancia.prototype.audio.musicSceneFor
import br.com.ressonancia.prototype.audio.tacticalSample
import org.junit.Assert.*
import org.junit.Test

class BattleFeedbackTest {
    @Test fun clockReservesTheSameFractionAndHitstopAtBothSpeeds() {
        val duration = 900
        val impact = duration * BATTLE_IMPACT
        assertEquals(BATTLE_IMPACT, battleProgress(impact + 30, duration, 55), .0001f)
        assertEquals(1f, battleProgress(955f, duration, 55), .0001f)
        assertEquals(-1, battleBeatAt(BATTLE_IMPACT - .01f, 3))
        assertEquals(0, battleBeatAt(BATTLE_IMPACT, 3))
        assertEquals(1, battleBeatAt(.75f, 3))
        assertEquals(2, battleBeatAt(.91f, 3))
        assertEquals(0f, battlePulseAt(.75f, 2, 3), .0001f)
        assertTrue(battlePulseAt(.91f, 2, 3) > 0f)
        assertTrue(rankUpScale(.66f, false) > 1f)
    }

    @Test fun settingsDisableMovementAndKeepTheArenaInBudget() {
        assertFalse(battleMotionReduced(false, false))
        assertTrue(battleMotionReduced(true, false))
        assertTrue(battleMotionReduced(false, true))
        assertEquals(1f, rankUpScale(.66f, true), 0f)
        assertEquals(1f, rankUpArtBlend(0f, true), 0f)
        assertEquals(ArenaParticles.MAX_LIVE, 48)
        assertTrue(ArenaParticles.worstCaseLive <= ArenaParticles.MAX_LIVE)
    }

    @Test fun cutInUsesConfirmedRankAndOnlyAnnouncesOnce() {
        val frame = ReferenceScenarios.createVisualCombatScenario()
        val ability = CardAbilityId.GATILHO_CONTINUO
        val rules = RulesetCatalogue.closedTestJourneyRuleset
        val card = BattleCardVisual(ability, CardRank.GOLD, HeroId.RHEN, emptyList(), rules = rules)
        val action = CombatDomainEvent.ActionExecuted(HeroId.RHEN, "1", ActionVerb.PLAY, summaryPt = "")
        val hit = CombatDomainEvent.DamageDealtToEnemy(HeroId.RHEN, "Gatilho", "a", "Alvo", 8, 8, 0, 8, 3, 0)
        fun at(index: Int, event: CombatDomainEvent) = BattleFrame(index,
            CauseAndEffectEntry(causeTitlePt = "", effectSummaryPt = "", confirmedEvent = event), frame, frame, card)
        val frames = listOf(at(0, action), at(1, hit), at(2, hit.copy(targetEnemyId = "b")))
        val cue = techniqueCutInsByFrame(frames).getValue(1)
        assertEquals(1, techniqueCutInsByFrame(frames).size)
        assertEquals(ability, cue.abilityId)
        assertEquals(CardRank.GOLD, cue.rank)
        assertEquals(BattleSignature.EMBER, battleSignature(frames[1]))
        assertEquals(BattleSignature.CRYSTAL, heroSignature(HeroId.ILSA))
        assertEquals(BattleSignature.DUET, battleSignature(at(3, hit.copy(isResonance = true))))
        assertNotEquals(rankMetal(CardRank.SILVER), rankMetal(CardRank.GOLD))
        assertTrue(battleHitCounts(frames)[1] > 1)
    }

    @Test fun scoreSelectsEraTrialAndIntensityWithSafeFallback() {
        val home = musicSceneFor(false, false, false, 0, false)
        val exploration = musicSceneFor(true, false, false, 0, false)
        val trial = musicSceneFor(true, false, true, 0, false)
        val first = musicSceneFor(true, true, false, 1, false)
        val second = musicSceneFor(true, true, false, 2, true)
        assertEquals(R.raw.music_solvarra_loop, home.bed)
        assertEquals(R.raw.music_volteria_loop, exploration.bed)
        assertEquals(R.raw.music_prova_loop, trial.bed)
        assertTrue(trial.volume < exploration.volume)
        assertEquals(R.raw.music_volteria_battle_loop, second.bed)
        assertTrue(second.drone > first.drone)
        assertFalse(first.pulse)
        assertTrue(second.pulse)
        assertEquals(first.fallback, availableMusic(first, 0) { it == first.fallback })
        assertEquals(home.bed, availableMusic(first, home.bed) { false })
        assertEquals(0, availableMusic(first, 0) { false })
        assertTrue(musicDuck(true, true) < musicDuck(false, true))
        assertTrue(musicDuck(false, true) < musicDuck(false, false))
    }

    @Test fun tacticalSamplesDistinguishElementsAndRiseInPitch() {
        val rhen = BattleSound(BattleSoundKind.CUT_IN, BattleSignature.EMBER)
        val ilsa = rhen.copy(signature = BattleSignature.CRYSTAL)
        val bronze = tacticalSample(rhen)
        val silver = tacticalSample(rhen.copy(rank = CardRank.SILVER))
        val gold = tacticalSample(rhen.copy(rank = CardRank.GOLD))
        assertNotEquals(bronze.resource, tacticalSample(ilsa).resource)
        assertTrue(gold.rate > silver.rate && silver.rate > bronze.rate)
        assertTrue(gold.volume > bronze.volume)
        val hit = rhen.copy(kind = BattleSoundKind.HIT)
        assertTrue(tacticalSample(hit.copy(beat = 2)).rate > tacticalSample(hit).rate)
        assertTrue(tacticalSample(hit.copy(kind = BattleSoundKind.COOP)).priority > tacticalSample(hit).priority)
    }
}
