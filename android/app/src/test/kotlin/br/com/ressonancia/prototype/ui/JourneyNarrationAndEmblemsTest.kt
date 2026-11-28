package br.com.ressonancia.prototype.ui

import br.com.ressonancia.core.adventure.AdventureEngine
import br.com.ressonancia.core.adventure.JourneyDirector
import br.com.ressonancia.core.content.JourneyBalance
import br.com.ressonancia.core.content.JourneyCatalogue
import br.com.ressonancia.core.content.PerkAffinity
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.puzzle.PuzzleRules
import br.com.ressonancia.core.puzzle.PuzzleSnapshot
import br.com.ressonancia.core.rules.TurnPlaybackBuilder
import org.junit.Assert.*
import org.junit.Test

/** 0.5.0 presentation mappings: journey scene -> narration clip, blessing -> emblem, PerkTriggered -> playback step, Prova helpers. */
class JourneyNarrationAndEmblemsTest {
    private fun journey(): AdventureState =
        AdventureEngine.createNewJourney("adv_n", "sess_n", 20261019L, GameMode.SOLO_BOT, HeroId.RHEN, provasEnabled = true)

    @Test fun everyActOfTheFirstWorldSpeaksItsOwnClipWithCaptions() {
        val acts = JourneyCatalogue.world1.acts
        val clips = acts.map { journeySceneClipId(it.sceneId) }
        assertEquals(listOf("j_taverna", "j_estrada", "j_acampamento", "j_ruinas", "j_portao"), clips)
        for (id in clips + listOf("j_pantano", "j_selos", "j_selos_falha", "j_bencao", "j_fim")) {
            val clip = NarrationAssets.clips[id]
            assertNotNull(id, clip)
            assertTrue(id, clip!!.lines.isNotEmpty())
            assertTrue("$id: legenda dentro da duração", clip.lines.last().endMs <= clip.durationMs)
            assertEquals(clip.lines.first().text, clip.captionAt(0))
        }
        assertNull(journeySceneClipId("cena_desconhecida"))
    }

    @Test fun eachJourneyStepPicksItsClip() {
        val start = journey()
        assertEquals("j_taverna", journeyNarrationClipId(start))
        val j = start.journey!!
        fun at(phase: JourneyPhase, act: Int = 0, puzzle: PuzzleState? = null) =
            start.copy(journey = j.copy(phase = phase, actIndex = act, puzzle = puzzle))
        assertEquals("j_bencao", journeyNarrationClipId(at(JourneyPhase.PERK_PICK)))
        assertEquals("j_fim", journeyNarrationClipId(at(JourneyPhase.FINISHED, 4)))
        assertNull(journeyNarrationClipId(at(JourneyPhase.LOAN_PICK)))
        assertNull(journeyNarrationClipId(at(JourneyPhase.DECK)))
        assertEquals("j_portao", journeyNarrationClipId(at(JourneyPhase.SCENE, 4)))
        assertEquals("j_pantano", journeyNarrationClipId(at(JourneyPhase.PUZZLE, 1, PuzzleRules.start(PuzzleKind.PANTANO, "pantano_a", 1))))
        val seals = PuzzleRules.start(PuzzleKind.SELOS, "selos_a", 3)
        assertEquals("j_selos", journeyNarrationClipId(at(JourneyPhase.PUZZLE, 3, seals)))
        var spent = seals
        repeat(20) { spent = PuzzleRules.apply(spent, PuzzleMove.rotate(0, 1)) }
        assertEquals("j_selos_falha", journeyNarrationClipId(at(JourneyPhase.PUZZLE, 3, spent)))
        // Classic adventures keep their own clips; journeys never fall back to them.
        assertNull(journeyNarrationClipId(AdventureEngine.createNewAdventure("c", "s", 1L, GameMode.SOLO_BOT, HeroId.RHEN)))
    }

    @Test fun everyBlessingHasItsOwnEmblemAndAffinityColour() {
        val shapes = JourneyBalance.perks.associate { it.id to perkEmblemShape(it.emblemKey) }
        assertTrue("toda bênção tem emblema desenhado: $shapes", shapes.values.none { it == PerkEmblemShape.SEAL })
        assertEquals("emblemas distintos", JourneyBalance.perks.size, shapes.values.toSet().size)
        assertEquals(PerkEmblemShape.FLAME, shapes[JourneyPerkId.DANO_RHEN])
        assertEquals(PerkEmblemShape.FROST_EYE, shapes[JourneyPerkId.DANO_ILSA])
        assertEquals(PerkEmblemShape.HAMMER_ANVIL, shapes[JourneyPerkId.DANO_DUPLA])
        assertEquals(PerkEmblemShape.LANTERN, shapes[JourneyPerkId.LUZ_FATUA])
        assertEquals(PerkEmblemShape.SEAL, perkEmblemShape("perk_futura"))
        assertEquals(3, PerkAffinity.entries.map(::perkAffinityColor).toSet().size)
        assertEquals(RhenEmber, perkAffinityColor(PerkAffinity.RHEN))
        assertEquals(IlsaFrost, perkAffinityColor(PerkAffinity.ILSA))
    }

    @Test fun perkTriggersLandOnTheStepOfTheHitThatCarriedThem() {
        // A real journey fight state; the events are a hand-made confirmed log (presentation only).
        var adv = journey()
        adv = AdventureEngine.commitChoice(adv, "opt_j1_vila", "c1")
        adv = JourneyDirector.confirmDeck(adv, "d1")
        val combat = adv.activeCombat!!
        val enemy = combat.enemies.first()
        fun hit(hero: HeroId, dmg: Int) = CombatDomainEvent.DamageDealtToEnemy(hero, "Golpe", enemy.instanceId, enemy.kind.displayName,
            dmg, dmg, 0, dmg, enemy.hp - dmg, 0)
        val olhar = CombatDomainEvent.PerkTriggered(JourneyPerkId.DANO_ILSA, HeroId.ILSA, enemy.instanceId, "Olhar do Inverno", "+25%")
        val luz = CombatDomainEvent.PerkTriggered(JourneyPerkId.LUZ_FATUA, HeroId.RHEN, null, "Luz-fátua", "Rhen resiste com 1 de Vida")
        val events = listOf(CombatDomainEvent.TurnStarted(1, HeroId.RHEN), hit(HeroId.RHEN, 5), hit(HeroId.ILSA, 7), olhar, luz)
        val steps = TurnPlaybackBuilder.buildCauseAndEffectTimeline(events, RulesetCatalogue.configFor(adv))
        val result = TurnResolutionResult("r1", 1, combat, events, emptyList(), steps)
        val cues = perkTriggerCues(result)
        assertEquals(listOf(JourneyPerkId.DANO_ILSA, JourneyPerkId.LUZ_FATUA), cues.map { it.event.perkId })
        val ilsaHit = steps.indexOfLast { it.confirmedEvent == events[2] }
        assertTrue(ilsaHit >= 0)
        assertEquals("a bênção aparece no golpe de Ilsa", ilsaHit, cues[0].stepIndex)
        assertEquals(listOf(0, 1), cues.map { it.ordinal })
        assertTrue(perkTriggerCues(result.copy(events = events.filterNot { it is CombatDomainEvent.PerkTriggered })).isEmpty())
    }

    @Test fun provaPresentationHelpersOnlyReadTheSnapshot() {
        val swamp = PuzzleSnapshot.of(PuzzleRules.start(PuzzleKind.PANTANO, "pantano_a", 1), null, withHint = false)
        val start = swamp.cells.first { it.isStart }
        val trail = swampTrail(swamp, br.com.ressonancia.core.puzzle.GridPos(start.row, start.col), br.com.ressonancia.core.puzzle.GridPos(start.row, start.col))
        assertEquals(1, trail.size)
        val water = swamp.cells.first { it.canFreeze }
        assertEquals(PuzzleMove.freeze(water.row, water.col), swampMoveFor(water, SwampPower.FROST))
        assertNull(swampMoveFor(water, SwampPower.EMBER))
        assertEquals(SwampPower.FROST, swampPowerFor(water))
        assertTrue(swampCellDescriptionPt(water, SwampPower.FROST).startsWith("Linha ${water.row + 1}, coluna ${water.col + 1}: Água"))
        assertEquals(1, ringStepDelta(5, 0))
        assertEquals(-1, ringStepDelta(0, 5))
        assertEquals("selo no topo", sealPositionPt(6))
        assertEquals("selo a 2 passos no sentido anti-horário", sealPositionPt(4))
        val seals = PuzzleSnapshot.of(PuzzleRules.start(PuzzleKind.SELOS, "selos_a", 3), null, withHint = false)
        assertEquals(0f, sealsCrackFraction(seals))
    }
}
