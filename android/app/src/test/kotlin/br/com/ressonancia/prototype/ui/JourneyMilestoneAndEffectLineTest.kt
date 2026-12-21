package br.com.ressonancia.prototype.ui

import br.com.ressonancia.core.adventure.JourneyDirector
import br.com.ressonancia.core.collection.PlayerCollection
import br.com.ressonancia.core.content.CollectionCatalogue
import br.com.ressonancia.core.content.EraCatalogue
import br.com.ressonancia.core.content.JourneyBalance
import br.com.ressonancia.core.content.JourneyConsequence
import br.com.ressonancia.core.content.VictoryRewardKind
import br.com.ressonancia.core.model.AdventureState
import br.com.ressonancia.core.model.GameMode
import br.com.ressonancia.core.model.HeroId
import br.com.ressonancia.core.model.JourneyPhase
import br.com.ressonancia.core.model.JourneyRewardEvent
import br.com.ressonancia.prototype.persistence.CollectionRepository
import br.com.ressonancia.prototype.persistence.SaveRepository
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** MOB-6 (marco de fim de ato), UX-7 (linha de efeito de cada opção) e a incoerência 7 (fim da jornada sem mecânica na narração). */
class JourneyMilestoneAndEffectLineTest {
    @get:Rule val folders = TemporaryFolder()

    private fun journey(): AdventureState {
        val dir = folders.newFolder()
        val vm = RessonanciaViewModel(SaveRepository(dir), CollectionRepository(dir))
        vm.startNewJourney(GameMode.SOLO_BOT, HeroId.RHEN, 20261019L)
        return vm.uiState.value.adventure!!
    }

    private fun AdventureState.atAct(index: Int, phase: JourneyPhase = JourneyPhase.SCENE) =
        copy(journey = journey!!.copy(actIndex = index, phase = phase))

    private fun AdventureState.line(optionId: String, collection: PlayerCollection? = null) = optionEffectLinePt(this, optionId, collection)!!

    @Test fun `act milestone appears from the second act on and only in the act scene`() {
        val adv = journey()
        val total = JourneyDirector.definitionOf(adv).acts.size
        assertNull(actMilestonePt(adv.atAct(0)))
        assertEquals("Ato 2 de $total · progresso salvo · próxima luta ~${JourneyPacingCatalogue.NEXT_FIGHT_MINUTES} min", actMilestonePt(adv.atAct(1)))
        assertEquals("Ato $total de $total · progresso salvo · próxima luta ~${JourneyPacingCatalogue.NEXT_FIGHT_MINUTES} min", actMilestonePt(adv.atAct(total - 1)))
        for (phase in JourneyPhase.entries - JourneyPhase.SCENE) assertNull(phase.name, actMilestonePt(adv.atAct(1, phase)))
        assertNull(actMilestonePt(adv.copy(journey = null)))
    }

    @Test fun `every option of every act has a short effect line with the catalogue numbers`() {
        val adv = journey()
        val definition = JourneyDirector.definitionOf(adv)
        val era = EraCatalogue.PRESENTE
        for (index in definition.acts.indices) {
            val atAct = adv.atAct(index)
            for (option in JourneyDirector.visibleOptions(atAct)) {
                val line = atAct.line(option.optionId)
                assertTrue("${option.optionId}: $line", line.isNotBlank() && line.split(" · ").size <= 4)
                val prova = option.prova?.takeIf { adv.journey!!.provasEnabled }
                val combat = option.combat
                if (prova == null && combat != null) {
                    assertTrue(line, line.startsWith("Luta · +${CollectionCatalogue.rewardFor(combat.reward, era)} Diamantes"))
                }
                if (prova != null) assertTrue(line, line.startsWith("Prova"))
            }
        }
        val common = CollectionCatalogue.rewardFor(VictoryRewardKind.COMMON, era)
        assertEquals("Luta · +$common Diamantes", adv.atAct(0).line("opt_j1_vila"))
        assertEquals("Luta · +$common Diamantes · Kael −1 Carga", adv.atAct(0).line("opt_j1_rastros"))
        assertEquals("Luta · +$common Diamantes · +${CollectionCatalogue.rewardFor(VictoryRewardKind.CARAVAN, era)} Diamantes no ato",
            adv.atAct(1).line("opt_j2_caravana"))
        assertEquals("Sem luta · Cura total", adv.atAct(2).line("opt_j3_descansar"))
        assertEquals("Sem luta · Cura ${JourneyBalance.PARTIAL_HEAL_PCT}% · +${JourneyBalance.REST_BRIDGE_BONUS_FIXED} na Ponte", adv.atAct(2).line("opt_j3_ponte"))
        assertEquals("Sem luta · Cura ${JourneyBalance.PARTIAL_HEAL_PCT}% · Mercador", adv.atAct(2).line("opt_j3_mercador"))
        // Outside the act scene there is no line (the loan and blessing picks have their own text).
        assertNull(optionEffectLinePt(adv.atAct(0, JourneyPhase.LOAN_PICK), "opt_j1_vila", null))
    }

    @Test fun `a fight this profile already discovered promises no Diamantes`() {
        val adv = journey()
        val definition = JourneyDirector.definitionOf(adv)
        val fight = JourneyDirector.visibleOptions(adv).first { it.optionId == "opt_j1_vila" }.combat!!
        val event = JourneyRewardEvent(JourneyDirector.victoryId(adv, 0, fight.combatKey), fight.reward)
        val discovered = PlayerCollection().grantDiscovery(event, definition).collection
        assertEquals("Luta · já descoberto", adv.line("opt_j1_vila", discovered))
        assertEquals("Luta · +${CollectionCatalogue.rewardFor(fight.reward, EraCatalogue.PRESENTE)} Diamantes", adv.line("opt_j1_vila", PlayerCollection()))
        // The pinned panel keeps the full text of the engine (with the discovery swap).
        val option = br.com.ressonancia.core.adventure.AdventureEngine.currentValidatedScene(adv).options.first { it.optionId == "opt_j1_vila" }
        assertTrue(optionConsequencePt(adv, option, discovered).contains(FIGHT_ALREADY_DISCOVERED_PT))
    }

    @Test fun `a Prova says what kind of stake it is`() {
        val adv = journey()
        assertTrue("o protótipo local tem Provas", adv.journey!!.provasEnabled)
        val definition = JourneyDirector.definitionOf(adv)
        val swamp = definition.acts[1].options.first { it.optionId == "opt_j2_pantano" }
        assertNotNull(swamp.prova)
        assertTrue(swamp.prova!!.onFailure.none { it is JourneyConsequence.Combat })
        assertEquals("Prova sem luta · Carta emprestada", adv.atAct(1).line("opt_j2_pantano"))
        assertTrue(adv.atAct(3).line("opt_j4_selos").startsWith("Prova · luta se falhar"))
    }

    @Test fun `the end of the journey narrates without Vida nor act count, and the Vida goes to the summary`() {
        val adv = journey().let { it.atAct(JourneyDirector.definitionOf(it).acts.size - 1, JourneyPhase.FINISHED) }
        val ending = JourneyDirector.definitionOf(adv).ending
        val narration = journeyEndNarrativePt(adv)
        assertFalse(narration, narration.contains("Vida"))
        assertFalse(narration, narration.contains("atos vencidos"))
        assertTrue(narration.startsWith(ending.leadPt))
        assertTrue(narration.endsWith(ending.closingPt.replaceFirstChar { it.uppercaseChar() }))
        assertEquals("Vida ao fim: Rhen ${adv.rhenHp}/${adv.rhenMaxHp} · Ilsa ${adv.ilsaHp}/${adv.ilsaMaxHp}", journeyEndLifePt(adv))
    }
}
