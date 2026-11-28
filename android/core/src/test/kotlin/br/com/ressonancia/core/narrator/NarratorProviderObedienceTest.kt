package br.com.ressonancia.core.narrator

import br.com.ressonancia.core.adventure.AdventureEngine
import br.com.ressonancia.core.content.OverloadCatalogue
import br.com.ressonancia.core.content.PuzzleCatalogue
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.AdventureState
import br.com.ressonancia.core.model.JourneyPhase
import br.com.ressonancia.core.model.PuzzleKind
import br.com.ressonancia.core.narrator.NarratorDecisionKind.PERK_OFFER
import br.com.ressonancia.core.narrator.NarratorDecisionKind.SCENE
import br.com.ressonancia.core.puzzle.SealsSolver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Etapa 7, B7.8: um provedor válido diferente do offline. Ele escolhe outro layout autorizado de cada Prova, a `rede_instavel` em todo ato
 * de Voltéria com luta (dentro do orçamento) e outra oferta válida de bênçãos. O motor obedece ao registro (a Prova usa o layout gravado, a
 * luta usa a variante gravada, a oferta é a gravada), a prévia mostra o layout gravado e a linha da variante, a semente da luta não muda e
 * nenhum evento de recompensa muda de id ou de tipo.
 */
class NarratorProviderObedienceTest {
    private val seed = 11L

    /** Um layout do pool diferente do offline; no Pântano/Circuito, um com outras cargas (para a prévia mudar de verdade). */
    private fun alternativeLayout(ctx: NarratorContext, optionId: String, offline: String): String {
        val pool = ctx.provaLayouts.getValue(optionId)
        val kind = ctx.options.first { it.optionId == optionId }.prova!!.kind
        return if (kind == PuzzleKind.PANTANO) {
            val off = PuzzleCatalogue.swampLayout(offline)
            pool.first { PuzzleCatalogue.swampLayout(it).iceCharges != off.iceCharges }
        } else pool.first { it != offline }
    }

    private fun differentProvider(): ScriptedNarratorProvider = ScriptedNarratorProvider { ctx ->
        val off = OfflineNarrator.propose(ctx, seed) // o teste conhece a semente; o contexto não a carrega
        when (ctx.kind) {
            SCENE -> off.copy(
                modifierId = if (ctx.hasFight && ctx.threatBudget != null && ctx.overloadVariants.isNotEmpty()) OverloadCatalogue.REDE_INSTAVEL else off.modifierId,
                provaLayouts = off.provaLayouts.mapValues { (o, l) -> alternativeLayout(ctx, o, l) }
            )
            PERK_OFFER -> off.copy(perkOffer = ctx.offerablePerks.filter { it !in ctx.takenPerks && it !in off.perkOffer }.take(off.perkOffer.size))
        }
    }

    /** O provedor decide cada cena ao entrar no ato e pré-grava a oferta do ato (o motor, em finishAct, acha o registro e o usa). */
    private fun withProvider(provider: NarratorProvider): (AdventureState) -> AdventureState = { a ->
        var x = a
        val j = x.journey!!
        if (j.phase == JourneyPhase.SCENE && NarratorTestSupport.record(x, SCENE)?.provider != provider.id) x = NarratorTestSupport.redecide(x, SCENE, provider)
        if (j.actIndex < 4 && NarratorTestSupport.record(x, PERK_OFFER) == null) x = NarratorTurn.decide(x, PERK_OFFER, provider)
        x
    }

    private fun play(provider: NarratorProvider?, seen: MutableList<AdventureState>): AdventureState {
        val start = NarratorTestSupport.newJourney(seed)
        val driver = NarratorTestSupport.Driver(NarratorTestSupport.volteriaProvas)
        val hook = provider?.let { withProvider(it) } ?: { it }
        return driver.playToEnd(start) { a -> hook(a).also { seen += it } }
    }

    @Test fun theEngineObeysTheRecordOfAValidProviderThatIsNotTheOfflineOne() {
        val seenP = mutableListOf<AdventureState>()
        val provider = differentProvider()
        val endP = play(provider, seenP)
        val seenO = mutableListOf<AdventureState>()
        val endO = play(null, seenO)

        val records = endP.journey!!.narratorDecisions
        assertEquals(5, records.count { it.kind == SCENE })
        assertEquals(4, records.count { it.kind == PERK_OFFER })
        assertTrue("todas aceitas: ${records.map { it.fallbackReason }}", records.all { it.provider == NarratorProviderId.AI && it.fallbackReason == null })
        // Na Oficina de Maia (sem luta) o provedor manteve a variante da era; nos outros atos, a instável dentro do orçamento.
        assertEquals(listOf(OverloadCatalogue.REDE_INSTAVEL, OverloadCatalogue.REDE_INSTAVEL, OverloadCatalogue.REDE_PADRAO, OverloadCatalogue.REDE_INSTAVEL, OverloadCatalogue.REDE_INSTAVEL),
            records.filter { it.kind == SCENE }.map { it.modifierId })
        assertEquals(listOf(6, 7, 0, 11, 21), records.filter { it.kind == SCENE }.map { it.threatCost })

        // A luta usa a variante gravada (Rede em 2), com a mesma semente da jornada offline.
        val fightsP = seenP.filter { it.journey!!.phase == JourneyPhase.COMBAT }
        val fightsO = seenO.filter { it.journey!!.phase == JourneyPhase.COMBAT }
        assertEquals(fightsO.map { it.journey!!.actIndex }, fightsP.map { it.journey!!.actIndex })
        assertTrue(fightsP.isNotEmpty())
        for ((p, o) in fightsP.zip(fightsO)) {
            val act = p.journey!!.actIndex
            assertEquals(OverloadCatalogue.REDE_INSTAVEL, p.activeCombat!!.modifiers!!.overloadVariantId)
            assertEquals(OverloadCatalogue.UNSTABLE_THRESHOLD, RulesetCatalogue.configFor(p.activeCombat!!).overload!!.threshold)
            assertEquals(OverloadCatalogue.REDE_PADRAO, o.activeCombat!!.modifiers!!.overloadVariantId)
            assertEquals("semente do ato ${act + 1}", o.activeCombat!!.rng.initialSeed, p.activeCombat!!.rng.initialSeed)
            assertEquals(NarratorTestSupport.oldCombatSeed(seed, act), p.activeCombat!!.rng.initialSeed)
        }

        // A Prova usa o layout gravado, diferente do offline.
        val resultsP = endP.journey!!.provaResults
        val resultsO = endO.journey!!.provaResults
        assertEquals(2, resultsP.size)
        for ((rp, ro) in resultsP.zip(resultsO)) {
            val rec = records.first { it.kind == SCENE && it.actIndex == rp.actIndex }
            val optionId = endP.journey!!.choices.first { it.actIndex == rp.actIndex }.optionId
            assertEquals(rec.provaLayouts.getValue(optionId), rp.layoutId)
            assertNotEquals(ro.layoutId, rp.layoutId)
        }

        // A oferta é a gravada, sem nenhuma bênção da offline.
        for (s in seenP.filter { it.journey!!.phase == JourneyPhase.PERK_PICK }) {
            val j = s.journey!!
            val rec = NarratorTestSupport.record(s, PERK_OFFER)!!
            assertEquals(rec.perkOffer, j.pendingPerkOffer)
            // A oferta que o offline faria neste mesmo estado (as bênçãos já tomadas aqui são as que o provedor ofertou antes).
            val offline = br.com.ressonancia.core.content.JourneyBalance.offerPerks(seed, j.actIndex, j.perks)
            assertTrue(rec.perkOffer.none { it in offline })
        }

        // Nenhum evento de recompensa muda de id nem de tipo (o Narrador nunca cria chave).
        assertEquals(endO.journey!!.rewardEvents, endP.journey!!.rewardEvents)
    }

    @Test fun thePreviewShowsTheRecordedLayoutAndTheVariantLine() {
        val provider = differentProvider()
        val driver = NarratorTestSupport.Driver(NarratorTestSupport.volteriaProvas)
        var a = NarratorTestSupport.newJourney(seed)
        var checkedActs = 0
        while (a.journey!!.phase != JourneyPhase.FINISHED) {
            val j = a.journey!!
            if (j.phase == JourneyPhase.SCENE) {
                val offlineScene = AdventureEngine.currentValidatedScene(a)
                val decided = NarratorTestSupport.redecide(a, SCENE, provider)
                val scene = AdventureEngine.currentValidatedScene(decided)
                val rec = NarratorTestSupport.record(decided, SCENE)!!
                for (o in scene.options) {
                    val text = o.mechanicalConsequencePt
                    val fight = rec.encounters.containsKey(o.optionId)
                    val line = OverloadCatalogue.linePt(OverloadCatalogue.REDE_INSTAVEL)
                    assertEquals("${o.optionId}: linha da variante só nas opções com luta e só com a variante diferente da era",
                        fight && rec.modifierId == OverloadCatalogue.REDE_INSTAVEL, text.contains(line))
                    assertFalse(offlineScene.options.first { it.optionId == o.optionId }.mechanicalConsequencePt.contains("Rede instável"))
                    rec.provaLayouts[o.optionId]?.let { layoutId ->
                        if (j.actIndex == 1) {
                            val layout = PuzzleCatalogue.swampLayout(layoutId)
                            assertTrue(text, text.contains("(${layout.iceCharges} cargas de Elo)") && text.contains("(${layout.emberCharges} cargas de Brasa)"))
                        } else {
                            val limit = SealsSolver.distance(PuzzleCatalogue.sealsLayout(layoutId).offsets) + PuzzleCatalogue.SEALS_TURN_SLACK
                            assertTrue(text, text.contains("até $limit giros"))
                        }
                        assertNotEquals("a prévia muda com o layout gravado", offlineScene.options.first { it.optionId == o.optionId }.mechanicalConsequencePt, text)
                    }
                    // Sem a troca (offline), a prévia é a de antes: nada da variante e o layout sorteado.
                }
                checkedActs++
                a = decided
            }
            a = driver.step(a)
        }
        assertEquals(5, checkedActs)
        assertEquals("Rede instável: Sobrecarga com a Rede em 2, +15% no primeiro Ataque", OverloadCatalogue.linePt(OverloadCatalogue.REDE_INSTAVEL))
        assertEquals("Rede apagada: sem Sobrecarga nesta luta", OverloadCatalogue.linePt(OverloadCatalogue.REDE_APAGAO))
    }

    @Test fun aBlackoutVariantRunsTheFightWithoutRede() {
        val provider = ScriptedNarratorProvider { ctx -> OfflineNarrator.propose(ctx, seed).copy(modifierId = OverloadCatalogue.REDE_APAGAO) }
        var a = NarratorTestSupport.redecide(NarratorTestSupport.newJourney(seed), SCENE, provider)
        assertNull(NarratorTestSupport.record(a, SCENE)!!.fallbackReason)
        val text = AdventureEngine.currentValidatedScene(a).options.first { it.optionId == "opt_v1_mercado" }.mechanicalConsequencePt
        assertTrue(text, text.endsWith(" · Rede apagada: sem Sobrecarga nesta luta."))
        a = AdventureEngine.commitChoice(a, "opt_v1_mercado", "c1")
        a = AdventureEngine.commitChoice(a, br.com.ressonancia.core.adventure.JourneyDirector.OPT_DECK_CONFIRM, "c2")
        assertEquals(OverloadCatalogue.REDE_APAGAO, a.activeCombat!!.modifiers!!.overloadVariantId)
        assertNull(RulesetCatalogue.configFor(a.activeCombat!!).overload)
        assertEquals(NarratorTestSupport.oldCombatSeed(seed, 0), a.activeCombat!!.rng.initialSeed)
    }

    @Test fun anUnstableOrBlackoutVariantInTheActWithoutFightIsRefused() {
        // Ato 3 (Oficina de Maia): sem luta, a Rede não teria efeito; o registro não pode mostrar uma Rede que nunca agiu.
        var a = NarratorTestSupport.newJourney(seed)
        a = a.copy(journey = a.journey!!.copy(actIndex = 2, level = 3, narratorDecisions = emptyList()))
        for (variant in listOf(OverloadCatalogue.REDE_INSTAVEL, OverloadCatalogue.REDE_APAGAO)) {
            val provider = ScriptedNarratorProvider { ctx -> OfflineNarrator.propose(ctx, seed).copy(modifierId = variant) }
            val rec = NarratorTestSupport.record(NarratorTurn.decide(a, SCENE, provider), SCENE)!!
            assertEquals(NarratorRejection.MODIFIER_NOT_AUTHORIZED, rec.fallbackReason)
            assertEquals(OverloadCatalogue.REDE_PADRAO, rec.modifierId)
        }
    }
}
