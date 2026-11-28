package br.com.ressonancia.core.narrator

import br.com.ressonancia.core.adventure.AdventureEngine
import br.com.ressonancia.core.adventure.JourneyDirector
import br.com.ressonancia.core.chronicle.Chronicle
import br.com.ressonancia.core.chronicle.ChronicleCatalogue
import br.com.ressonancia.core.content.JourneyCatalogue
import br.com.ressonancia.core.content.OverloadCatalogue
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.AdventureState
import br.com.ressonancia.core.model.CombatPhase
import br.com.ressonancia.core.model.GameMode
import br.com.ressonancia.core.model.HeroId
import br.com.ressonancia.core.model.JourneyPhase
import br.com.ressonancia.core.model.ValidatedScene
import java.security.MessageDigest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * P14: Determinismo e digest SHA-256 das prévias visíveis ao jogador produzidas por
 * [AdventureEngine.currentValidatedScene] em Solvarra (5.0-J.2 e 5.0-J.4), Voltéria (Crônica vazia e
 * povoada por ecos), variante não-padrão de Sobrecarga e etapas DECK / PERK_PICK / FINISHED.
 */
class NarratorPreviewDeterminismTest {
    private fun canonical(scene: ValidatedScene): String = buildString {
        appendLine("sceneId=${scene.sceneId.name}")
        appendLine("titlePt=${scene.titlePt}")
        appendLine("narrativeTextPt=${scene.narrativeTextPt}")
        appendLine("sourceBadgePt=${scene.sourceBadgePt}")
        val enc = scene.encounterProposal?.let { e ->
            "${e.encounterId}|${e.enemies.joinToString(",") { it.code }}"
        } ?: "none"
        appendLine("encounter=$enc")
        appendLine("options=${scene.options.size}")
        for (o in scene.options) {
            appendLine("opt.id=${o.optionId}")
            appendLine("opt.label=${o.labelPt}")
            appendLine("opt.desc=${o.narrativeDescriptionPt}")
            appendLine("opt.mech=${o.mechanicalConsequencePt}")
            appendLine("opt.effect=${o.effectId}")
        }
    }

    private fun sha256(scene: ValidatedScene): String {
        val bytes = canonical(scene).toByteArray(Charsets.UTF_8)
        return MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
    }

    private fun stepSolvarraAct1ToPerkPick(base: AdventureState): AdventureState {
        val config = RulesetCatalogue.configFor(base)
        val deckStep = AdventureEngine.commitChoice(base, "opt_j1_vila", "pick-vila")
        val combatStep = AdventureEngine.commitChoice(deckStep, JourneyDirector.OPT_DECK_CONFIRM, "confirm-deck")
        val wonCombat = combatStep.activeCombat!!.copy(phase = CombatPhase.VICTORY)
        return JourneyDirector.confirmVictory(combatStep.copy(activeCombat = wonCombat), "win-act1", config)
    }

    private fun advanceJourneyToFinished(start: AdventureState): AdventureState {
        var current = start
        val config = RulesetCatalogue.configFor(start)
        var guard = 0
        while (current.journey?.phase != JourneyPhase.FINISHED && guard < 40) {
            guard++
            val j = current.journey!!
            current = when (j.phase) {
                JourneyPhase.COMBAT -> {
                    val won = current.activeCombat!!.copy(phase = CombatPhase.VICTORY)
                    JourneyDirector.confirmVictory(current.copy(activeCombat = won), "fin-win-$guard", config)
                }
                JourneyPhase.SCENE, JourneyPhase.LOAN_PICK, JourneyPhase.MERCHANT, JourneyPhase.DECK, JourneyPhase.PERK_PICK -> {
                    val opt = AdventureEngine.currentValidatedScene(current).options.first()
                    AdventureEngine.commitChoice(current, opt.optionId, "fin-cmd-$guard")
                }
                JourneyPhase.POST_FIGHT_LOAN_PICK, JourneyPhase.PUZZLE, JourneyPhase.FINISHED -> break
            }
        }
        assertEquals(JourneyPhase.FINISHED, current.journey?.phase)
        return current
    }

    private fun advanceVolteriaAct1ToAct2(chronicle: Chronicle): AdventureState {
        val j0 = AdventureEngine.createNewJourney(
            adventureId = "det-volteria-act2",
            sessionId = "sess-v2",
            seed = 20261111L,
            mode = GameMode.LOCAL_DUO,
            definition = JourneyCatalogue.volteria,
            config = RulesetCatalogue.localJourneyRuleset,
            chronicle = chronicle
        )
        val deckStep = AdventureEngine.commitChoice(j0, "opt_v1_mercado", "v1-mercado")
        val combatStep = AdventureEngine.commitChoice(deckStep, JourneyDirector.OPT_DECK_CONFIRM, "v1-deck")
        val config = RulesetCatalogue.configFor(combatStep)
        val postCombat = JourneyDirector.confirmVictory(
            combatStep.copy(activeCombat = combatStep.activeCombat!!.copy(phase = CombatPhase.VICTORY)),
            "v1-win",
            config
        )
        // Voltéria lends post-fight cards before ending the act; handle any POST_FIGHT_LOAN_PICK -> PERK_PICK -> act 2 SCENE.
        var s = postCombat
        var steps = 0
        while (s.journey?.actIndex == 0 && steps < 10) {
            steps++
            when (s.journey?.phase) {
                JourneyPhase.POST_FIGHT_LOAN_PICK -> {
                    val hero = JourneyDirector.postFightLoanHero(s)!!
                    val candidate = s.journey!!.pendingPostFightLoans.first().candidates.first()
                    s = JourneyDirector.commitPostFightLoan(s, hero, candidate, "v1-loan-$steps")
                }
                JourneyPhase.PERK_PICK -> {
                    val perkOpt = AdventureEngine.currentValidatedScene(s).options.first().optionId
                    s = AdventureEngine.commitChoice(s, perkOpt, "v1-perk-$steps")
                }
                else -> break
            }
        }
        assertEquals(1, s.journey?.actIndex)
        assertEquals(JourneyPhase.SCENE, s.journey?.phase)
        return s
    }

    @Test fun currentValidatedScenePreviewTextIsDeterministicAcrossErasChronicleAndVariants() {
        val solvarraJ2 = AdventureEngine.createNewJourney(
            adventureId = "det-solvarra-j2",
            sessionId = "sess-j2",
            seed = 20261019L,
            mode = GameMode.LOCAL_DUO,
            definition = JourneyCatalogue.world1,
            config = RulesetCatalogue.localJourneyRuleset
        )
        val solvarraJ4 = AdventureEngine.createNewJourney(
            adventureId = "det-solvarra-j4",
            sessionId = "sess-j4",
            seed = 20261019L,
            mode = GameMode.LOCAL_DUO,
            definition = JourneyCatalogue.world1,
            config = RulesetCatalogue.closedTestJourneyRuleset
        )
        val solvarraJ4Deck = AdventureEngine.commitChoice(solvarraJ4, "opt_j1_vila", "j4-vila")
        val solvarraJ4Perk = stepSolvarraAct1ToPerkPick(solvarraJ4)
        val solvarraJ4Finished = advanceJourneyToFinished(solvarraJ4)

        val populatedChronicle = Chronicle()
            .record("prior-run", ChronicleCatalogue.VILA_DESTINO, ChronicleCatalogue.VILA_PROTEGIDA)
            .record("prior-run", ChronicleCatalogue.CARAVANA, ChronicleCatalogue.CARAVANA_SALVA)
            .record("prior-run", ChronicleCatalogue.SENTINELA, ChronicleCatalogue.SENTINELA_VENCIDA)

        val volteriaAct2Empty = advanceVolteriaAct1ToAct2(Chronicle())
        val volteriaAct2Echoes = advanceVolteriaAct1ToAct2(populatedChronicle)

        val volteriaDefault = AdventureEngine.createNewJourney(
            adventureId = "det-volteria-overload",
            sessionId = "sess-ov",
            seed = 20261111L,
            mode = GameMode.SOLO_BOT,
            humanHero = HeroId.RHEN,
            definition = JourneyCatalogue.volteria,
            config = RulesetCatalogue.localJourneyRuleset,
            chronicle = Chronicle()
        )
        val baseDecision = volteriaDefault.journey!!.narratorDecisions.single()
        val volteriaInstavel = volteriaDefault.copy(
            journey = volteriaDefault.journey!!.copy(
                narratorDecisions = listOf(baseDecision.copy(modifierId = OverloadCatalogue.REDE_INSTAVEL))
            )
        )

        val states: Map<String, AdventureState> = linkedMapOf(
            "solvarra_j2_act1_scene" to solvarraJ2,
            "solvarra_j4_act1_scene" to solvarraJ4,
            "solvarra_j4_act1_deck" to solvarraJ4Deck,
            "solvarra_j4_act1_perk_pick" to solvarraJ4Perk,
            "solvarra_j4_finished" to solvarraJ4Finished,
            "volteria_empty_chronicle_act2_scene" to volteriaAct2Empty,
            "volteria_echoes_chronicle_act2_scene" to volteriaAct2Echoes,
            "volteria_instavel_act1_scene" to volteriaInstavel
        )

        val actual = states.mapValues { (key, state) ->
            val first = AdventureEngine.currentValidatedScene(state)
            val second = AdventureEngine.currentValidatedScene(state)
            assertEquals("Chamada repetida em $key deve ser pura e idêntica", first, second)
            val digest = sha256(first)
            println("P14_DIGEST:$key=$digest")
            digest
        }

        // Semantic spot-checks on the generated previews
        val echoesScene = AdventureEngine.currentValidatedScene(volteriaAct2Echoes)
        assertTrue(echoesScene.options.any { it.optionId == "opt_v2_mercado_suspenso" })
        assertTrue(echoesScene.options.any { it.mechanicalConsequencePt.contains("Eco da Crônica:") })
        assertNotEquals(actual.getValue("volteria_empty_chronicle_act2_scene"), actual.getValue("volteria_echoes_chronicle_act2_scene"))

        val instavelScene = AdventureEngine.currentValidatedScene(volteriaInstavel)
        assertTrue(instavelScene.options.all { it.mechanicalConsequencePt.contains(OverloadCatalogue.linePt(OverloadCatalogue.REDE_INSTAVEL)) })
        assertNotEquals(sha256(AdventureEngine.currentValidatedScene(volteriaDefault)), actual.getValue("volteria_instavel_act1_scene"))
    }
}
