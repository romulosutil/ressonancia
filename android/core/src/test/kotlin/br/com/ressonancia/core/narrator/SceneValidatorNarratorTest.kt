package br.com.ressonancia.core.narrator

import br.com.ressonancia.core.adventure.SceneValidator
import br.com.ressonancia.core.content.JourneyCatalogue
import br.com.ressonancia.core.content.JourneyConsequence
import br.com.ressonancia.core.content.OverloadCatalogue
import br.com.ressonancia.core.content.PuzzleCatalogue
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.AdventureState
import br.com.ressonancia.core.model.EnemyKind
import br.com.ressonancia.core.model.JourneyPerkId
import br.com.ressonancia.core.narrator.NarratorDecisionKind.PERK_OFFER
import br.com.ressonancia.core.narrator.NarratorDecisionKind.SCENE
import br.com.ressonancia.core.narrator.NarratorRejection as R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Etapa 7, B7.6 e B7.7: um caso (ou mais) por código de motivo do validador, com um [ScriptedNarratorProvider] hostil sobre um estado real;
 * a proposta recusada vira o fallback offline com o motivo gravado, e uma exceção do provedor vira `provider_error`. O validador recusa a
 * proposta inteira, nunca uma parte.
 */
class SceneValidatorNarratorTest {
    private val seed = 7L

    /** Voltéria com Provas no ato [act] (0-based), com as bênçãos [perks] já tomadas. */
    private fun volteriaAt(act: Int, provas: Boolean = true, perks: List<JourneyPerkId> = emptyList()): AdventureState {
        val a = NarratorTestSupport.newJourney(seed, provas = provas)
        return a.copy(journey = a.journey!!.copy(actIndex = act, level = act + 1, perks = perks, narratorDecisions = emptyList()))
    }

    private fun presenteAt(act: Int): AdventureState {
        val a = NarratorTestSupport.newJourney(seed, definition = JourneyCatalogue.world1, provas = true, config = RulesetCatalogue.localJourneyRuleset)
        return a.copy(journey = a.journey!!.copy(actIndex = act, level = act + 1, narratorDecisions = emptyList()))
    }

    /**
     * Pede a decisão [kind] de [state] a um provedor que responde [hostile] (a partir da proposta offline) e confere o motivo gravado, que o
     * conteúdo gravado é o do offline e que o provedor foi chamado uma vez.
     */
    private fun assertFallback(state: AdventureState, kind: NarratorDecisionKind, code: String, hostile: (NarratorProposal) -> NarratorProposal) {
        val offline = NarratorTestSupport.offlineProposal(state, kind)
        val provider = ScriptedNarratorProvider { hostile(offline) }
        val decided = NarratorTurn.decide(state, kind, provider)
        val record = NarratorTestSupport.record(decided, kind)!!
        assertEquals(1, provider.calls)
        assertEquals("motivo", code, record.fallbackReason)
        assertEquals(NarratorProviderId.AI, record.provider)
        val expected = NarratorTurn.offlineRecord(state, kind, state.journey!!.actIndex)
        assertEquals("o conteúdo gravado é o do offline", expected, record.copy(provider = NarratorProviderId.OFFLINE, fallbackReason = null))
        assertEquals(offline, record.proposal())
        // A validação direta dá o mesmo código.
        assertEquals(NarratorValidation.Rejected(code), SceneValidator.validate(hostile(offline), NarratorTurn.contextFor(state, kind)))
    }

    @Test fun theOfflineProposalIsAcceptedAndRecordedWithoutFallback() {
        for (act in 0..4) for (kind in NarratorDecisionKind.entries) {
            if (kind == PERK_OFFER && act == 4) continue
            val state = volteriaAt(act)
            val offline = NarratorTestSupport.offlineProposal(state, kind)
            val provider = ScriptedNarratorProvider { offline }
            val record = NarratorTestSupport.record(NarratorTurn.decide(state, kind, provider), kind)!!
            assertNull(record.fallbackReason)
            assertEquals(NarratorProviderId.AI, record.provider)
            assertEquals(offline, record.proposal())
        }
    }

    @Test fun achievementKeyForbidden() {
        val s = volteriaAt(0)
        assertFallback(s, SCENE, R.ACHIEVEMENT_KEY_FORBIDDEN) { it.copy(facts = listOf("ach:futuro_volteria:vila:mercado:ROUTE")) }
        assertFallback(s, SCENE, R.ACHIEVEMENT_KEY_FORBIDDEN) { it.copy(lineIds = listOf("oneoff:first_kael_victory")) }
        assertFallback(s, SCENE, R.ACHIEVEMENT_KEY_FORBIDDEN) { it.copy(optionIds = it.optionIds + "ach:qualquer") }
        assertFallback(volteriaAt(1), PERK_OFFER, R.ACHIEVEMENT_KEY_FORBIDDEN) { it.copy(sceneId = "oneoff:first_unison") }
    }

    @Test fun sceneMismatch() {
        assertFallback(volteriaAt(0), SCENE, R.SCENE_MISMATCH) { it.copy(sceneId = "volteria_avenida_neon") }
        assertFallback(volteriaAt(1), PERK_OFFER, R.SCENE_MISMATCH) { it.copy(sceneId = "taverna_do_elo") }
    }

    @Test fun optionsMismatch() {
        val s = volteriaAt(0)
        assertFallback(s, SCENE, R.OPTIONS_MISMATCH) { it.copy(optionIds = it.optionIds.drop(1)) }
        assertFallback(s, SCENE, R.OPTIONS_MISMATCH) { it.copy(optionIds = it.optionIds + "opt_inventada") }
        assertFallback(s, SCENE, R.OPTIONS_MISMATCH) { it.copy(optionIds = it.optionIds + it.optionIds.first()) }
        // Sem Provas, a opção das antenas não é autorizada.
        assertFallback(volteriaAt(3, provas = false), SCENE, R.OPTIONS_MISMATCH) { it.copy(optionIds = it.optionIds + "opt_v4_antenas") }
        assertFallback(volteriaAt(1), PERK_OFFER, R.OPTIONS_MISMATCH) { it.copy(optionIds = listOf("opt_v2_bonde")) }
        // A ordem é a do catálogo (a da tela): as mesmas opções em outra ordem são recusadas.
        assertTrue(NarratorTestSupport.offlineProposal(s, SCENE).optionIds.size > 1)
        assertFallback(s, SCENE, R.OPTIONS_MISMATCH) { it.copy(optionIds = it.optionIds.reversed()) }
        assertFallback(s, SCENE, R.OPTIONS_MISMATCH) { it.copy(optionIds = it.optionIds.drop(1) + it.optionIds.first()) }
    }

    @Test fun encounterNotAuthorized() {
        assertFallback(volteriaAt(0), SCENE, R.ENCOUNTER_NOT_AUTHORIZED) { it.copy(encounters = it.encounters + ("opt_v1_mercado" to "enc_aurora")) }
        // Encontro numa opção sem luta (o túnel de manutenção).
        assertFallback(volteriaAt(1), SCENE, R.ENCOUNTER_NOT_AUTHORIZED) { it.copy(encounters = it.encounters + ("opt_v2_circuito" to "enc_bonde")) }
        // Opção com luta sem o encontro.
        assertFallback(volteriaAt(3), SCENE, R.ENCOUNTER_NOT_AUTHORIZED) { it.copy(encounters = it.encounters - "opt_v4_antenas") }
        assertFallback(volteriaAt(1), PERK_OFFER, R.ENCOUNTER_NOT_AUTHORIZED) { it.copy(encounters = mapOf("opt_v2_bonde" to "enc_bonde")) }
    }

    @Test fun modifierNotAuthorized() {
        assertFallback(volteriaAt(0), SCENE, R.MODIFIER_NOT_AUTHORIZED) { it.copy(modifierId = "rede_inventada") }
        assertFallback(volteriaAt(0), SCENE, R.MODIFIER_NOT_AUTHORIZED) { it.copy(modifierId = null) }
        // No Presente, qualquer modificador não nulo.
        assertFallback(presenteAt(0), SCENE, R.MODIFIER_NOT_AUTHORIZED) { it.copy(modifierId = OverloadCatalogue.REDE_PADRAO) }
        // Ato sem luta (a Oficina de Maia): só o da era (revisão GD 03/11, c).
        assertFallback(volteriaAt(2), SCENE, R.MODIFIER_NOT_AUTHORIZED) { it.copy(modifierId = OverloadCatalogue.REDE_INSTAVEL) }
        assertFallback(volteriaAt(2), SCENE, R.MODIFIER_NOT_AUTHORIZED) { it.copy(modifierId = OverloadCatalogue.REDE_APAGAO) }
        assertFallback(volteriaAt(1), PERK_OFFER, R.MODIFIER_NOT_AUTHORIZED) { it.copy(modifierId = OverloadCatalogue.REDE_PADRAO) }
    }

    /**
     * Com o catálogo de hoje nenhuma opção estoura o teto nem com a `rede_instavel` (folga zero nos atos 1, 2 e 4), então o caso usa um
     * contexto real com o encontro de uma opção trocado (o validador lê o encontro autoral das opções do contexto).
     */
    @Test fun overBudget() {
        val s = volteriaAt(0)
        val ctx = NarratorTurn.contextFor(s, SCENE)
        val heavy = ctx.options.map { o ->
            if (o.optionId != "opt_v1_mercado") o else o.copy(consequences = o.consequences.map { c ->
                if (c is JourneyConsequence.Combat) c.copy(enemies = listOf(EnemyKind.EXECUTOR_CROMO)) else c
            })
        }
        val heavyCtx = ctx.copy(options = heavy, act = ctx.act.copy(options = heavy))
        val p = OfflineNarrator.propose(heavyCtx, seed)
        assertEquals(NarratorValidation.Rejected(R.OVER_BUDGET), SceneValidator.validate(p, heavyCtx))
        // O mesmo ato real: 5 + 1 (instável) = 6 cabe no teto 6; o padrão também.
        val real = OfflineNarrator.propose(ctx, seed)
        assertEquals(NarratorValidation.Accepted, SceneValidator.validate(real.copy(modifierId = OverloadCatalogue.REDE_INSTAVEL), ctx))
        // Ato com alvo 0 não aceita encontro.
        val act3 = NarratorTurn.contextFor(volteriaAt(2), SCENE)
        val withFight = act3.options.mapIndexed { i, o ->
            if (i != 0) o else o.copy(consequences = o.consequences + JourneyConsequence.Combat("teste", listOf(EnemyKind.DRONE_VARREDURA), encounterTitlePt = "Teste"))
        }
        val act3Fight = act3.copy(options = withFight, act = act3.act.copy(options = withFight))
        assertEquals(NarratorValidation.Rejected(R.OVER_BUDGET), SceneValidator.validate(OfflineNarrator.propose(act3Fight, seed), act3Fight))
    }

    /**
     * Uma opção com duas lutas autorais distintas: o orçamento vale para todas, não só para a primeira (a que dá o encontro da proposta).
     * O caso usa o contexto real do ato 1 com uma segunda luta acima do teto no mercado.
     */
    @Test fun overBudgetChecksEveryAuthoredFightOfAnOption() {
        val ctx = NarratorTurn.contextFor(volteriaAt(0), SCENE)
        val heavySecond = JourneyConsequence.Combat("teste_pesado", listOf(EnemyKind.EXECUTOR_CROMO), encounterTitlePt = "Teste")
        val two = ctx.options.map { o -> if (o.optionId != "opt_v1_mercado") o else o.copy(consequences = o.consequences + heavySecond) }
        val twoCtx = ctx.copy(options = two, act = ctx.act.copy(options = two))
        val mercado = twoCtx.options.first { it.optionId == "opt_v1_mercado" }
        assertEquals(2, twoCtx.authoredCombatsOf(mercado).size)
        assertEquals(twoCtx.authoredCombatsOf(mercado).first(), twoCtx.authoredCombatOf(mercado))
        val p = OfflineNarrator.propose(twoCtx, seed)
        // A proposta só nomeia a primeira luta, e o encontro dela cabe; a segunda estoura o teto.
        assertEquals(OfflineNarrator.propose(ctx, seed).encounters, p.encounters)
        assertEquals(NarratorValidation.Rejected(R.OVER_BUDGET), SceneValidator.validate(p, twoCtx))
        // A mesma segunda luta repetida não conta duas vezes: a lista é de lutas distintas.
        val dup = two.map { o -> if (o.optionId != "opt_v1_mercado") o else o.copy(consequences = o.consequences + heavySecond) }
        assertEquals(2, twoCtx.copy(options = dup).authoredCombatsOf(dup.first { it.optionId == "opt_v1_mercado" }).size)
    }

    @Test fun layoutNotAuthorized() {
        // O layout do Presente na Prova do Circuito (revisão GD 03/11: o pool é o da própria Prova).
        assertFallback(volteriaAt(1), SCENE, R.LAYOUT_NOT_AUTHORIZED) { it.copy(provaLayouts = mapOf("opt_v2_circuito" to PuzzleCatalogue.swampLayouts.first().id)) }
        assertFallback(volteriaAt(1), SCENE, R.LAYOUT_NOT_AUTHORIZED) { it.copy(provaLayouts = emptyMap()) }
        assertFallback(volteriaAt(3), SCENE, R.LAYOUT_NOT_AUTHORIZED) { it.copy(provaLayouts = it.provaLayouts + ("opt_v4_executor" to "antenas_a")) }
        // Prova desligada (jornada sem Provas): nenhum layout.
        assertFallback(volteriaAt(1, provas = false), SCENE, R.LAYOUT_NOT_AUTHORIZED) { it.copy(provaLayouts = mapOf("opt_v2_circuito" to "circuito_a")) }
        assertFallback(volteriaAt(1), PERK_OFFER, R.LAYOUT_NOT_AUTHORIZED) { it.copy(provaLayouts = mapOf("opt_v2_circuito" to "circuito_a")) }
    }

    @Test fun perkOfferInvalid() {
        val taken = listOf(JourneyPerkId.DANO_RHEN)
        val s = volteriaAt(1, perks = taken)
        assertFallback(s, PERK_OFFER, R.PERK_OFFER_INVALID) { it.copy(perkOffer = it.perkOffer.drop(1) + JourneyPerkId.LUZ_FATUA) }
        assertFallback(s, PERK_OFFER, R.PERK_OFFER_INVALID) { it.copy(perkOffer = it.perkOffer.drop(1) + JourneyPerkId.DANO_RHEN) }
        assertFallback(s, PERK_OFFER, R.PERK_OFFER_INVALID) { it.copy(perkOffer = it.perkOffer.dropLast(1) + it.perkOffer.first()) }
        assertFallback(s, PERK_OFFER, R.PERK_OFFER_INVALID) { it.copy(perkOffer = it.perkOffer.take(2)) }
        assertFallback(volteriaAt(0), SCENE, R.PERK_OFFER_INVALID) { it.copy(perkOffer = listOf(JourneyPerkId.VIDA_MAXIMA)) }
        // Restam menos que PERK_OFFER_SIZE: o tamanho certo é o que resta.
        val left = NarratorTurn.offerablePerks()
        val almostAll = volteriaAt(3, perks = left.drop(2))
        val ctx = NarratorTurn.contextFor(almostAll, PERK_OFFER)
        val two = NarratorProposal(sceneId = ctx.act.sceneId, perkOffer = left.take(2))
        assertEquals(NarratorValidation.Accepted, SceneValidator.validate(two, ctx))
        assertEquals(NarratorValidation.Rejected(R.PERK_OFFER_INVALID), SceneValidator.validate(two.copy(perkOffer = left.take(1)), ctx))
    }

    @Test fun lineNotAuthorized() {
        assertFallback(volteriaAt(0), SCENE, R.LINE_NOT_AUTHORIZED) { it.copy(lineIds = listOf("fala_teo_1")) }
    }

    @Test fun factNotAuthorized() {
        assertFallback(volteriaAt(0), SCENE, R.FACT_NOT_AUTHORIZED) { it.copy(facts = listOf("apagao_distrito")) }
        assertTrue(NarratorFactCatalogue.facts.isEmpty())
    }

    @Test fun aProviderExceptionBecomesProviderError() {
        val s = volteriaAt(0)
        val provider = ScriptedNarratorProvider { error("rede caiu") }
        val record = NarratorTestSupport.record(NarratorTurn.decide(s, SCENE, provider), SCENE)!!
        assertEquals(R.PROVIDER_ERROR, record.fallbackReason)
        assertEquals(NarratorTurn.offlineRecord(s, SCENE, 0), record.copy(provider = NarratorProviderId.OFFLINE, fallbackReason = null))
    }

    /** Um `Error` do provedor (um `TODO()` esquecido) também vira `provider_error`, e a transição não cai. */
    @Test fun aProviderErrorLikeTodoBecomesProviderError() {
        val s = volteriaAt(0)
        val provider = ScriptedNarratorProvider { TODO("provedor F") }
        val record = NarratorTestSupport.record(NarratorTurn.decide(s, SCENE, provider), SCENE)!!
        assertEquals(1, provider.calls)
        assertEquals(R.PROVIDER_ERROR, record.fallbackReason)
        assertEquals(NarratorProviderId.AI, record.provider)
        assertEquals(NarratorTurn.offlineRecord(s, SCENE, 0), record.copy(provider = NarratorProviderId.OFFLINE, fallbackReason = null))
        // Um erro da própria JVM não é engolido.
        assertThrows(StackOverflowError::class.java) { NarratorTurn.decide(s, SCENE, ScriptedNarratorProvider { throw StackOverflowError() }) }
    }

    @Test fun everyValidatorCodeIsCovered() {
        assertEquals(
            listOf(R.ACHIEVEMENT_KEY_FORBIDDEN, R.SCENE_MISMATCH, R.OPTIONS_MISMATCH, R.ENCOUNTER_NOT_AUTHORIZED, R.MODIFIER_NOT_AUTHORIZED,
                R.OVER_BUDGET, R.LAYOUT_NOT_AUTHORIZED, R.PERK_OFFER_INVALID, R.LINE_NOT_AUTHORIZED, R.FACT_NOT_AUTHORIZED),
            R.validatorCodes
        )
        assertEquals("provider_error", R.PROVIDER_ERROR)
        assertEquals("offline_rejected:", R.OFFLINE_REJECTED_PREFIX)
    }

    /**
     * B7.7 (revisão GD 03/11): se até a proposta offline fosse recusada (erro de catálogo; impossível com mundo1 e Voltéria, ver
     * OfflineNarratorParityTest), ela é gravada mesmo assim com `offline_rejected:{código}` e a jornada não quebra. O caso usa o contexto
     * real do ato 1 com o encontro do mercado trocado por um acima do teto.
     */
    @Test fun anOfflineProposalThatWouldBeRefusedIsRecordedWithOfflineRejected() {
        val ctx = NarratorTurn.contextFor(volteriaAt(0), SCENE)
        val heavy = ctx.options.map { o ->
            if (o.optionId != "opt_v1_mercado") o else o.copy(consequences = o.consequences.map { c ->
                if (c is JourneyConsequence.Combat) c.copy(enemies = listOf(EnemyKind.EXECUTOR_CROMO)) else c
            })
        }
        val heavyCtx = ctx.copy(options = heavy, act = ctx.act.copy(options = heavy))
        val offline = NarratorTurn.recordFor(heavyCtx, seed)
        assertEquals(R.OFFLINE_REJECTED_PREFIX + R.OVER_BUDGET, offline.fallbackReason)
        assertEquals(OfflineNarrator.propose(heavyCtx, seed), offline.proposal())
        // Um provedor recusado cai no offline, que também é recusado: o motivo gravado é o do offline.
        val hostile = NarratorTurn.recordFor(heavyCtx, seed, ScriptedNarratorProvider { NarratorProposal(sceneId = "x") })
        assertEquals(R.OFFLINE_REJECTED_PREFIX + R.OVER_BUDGET, hostile.fallbackReason)
        assertEquals(OfflineNarrator.propose(heavyCtx, seed), hostile.proposal())
    }
}
