package br.com.ressonancia.core.narrator

import br.com.ressonancia.core.adventure.AdventureEngine
import br.com.ressonancia.core.adventure.JourneyDirector
import br.com.ressonancia.core.adventure.SceneValidator
import br.com.ressonancia.core.chronicle.Chronicle
import br.com.ressonancia.core.chronicle.ChronicleCatalogue
import br.com.ressonancia.core.chronicle.EchoRules
import br.com.ressonancia.core.content.EraCatalogue
import br.com.ressonancia.core.content.JourneyBalance
import br.com.ressonancia.core.content.JourneyCatalogue
import br.com.ressonancia.core.content.JourneyDefinition
import br.com.ressonancia.core.content.PuzzleCatalogue
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.model.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Etapa 7, B7.4 e B7.10: o [OfflineNarrator] decide exatamente o que o [JourneyDirector] decidia antes da etapa (fórmulas de antes copiadas
 * no teste), para as sementes dos goldens (1..50), as duas definições, com e sem Provas e com as Crônicas dos goldens; a proposta offline
 * passa no validador com qualquer Crônica; a semente da luta e a da nova tentativa são as de antes. A mesma comparação é feita sobre as
 * jornadas jogadas dos cinco goldens em [NarratorDecisionsGoldenTest].
 */
class OfflineNarratorParityTest {
    private val seeds = 1L..50L

    private fun chronicleOf(vararg facts: Pair<String, String>): Chronicle =
        facts.fold(Chronicle()) { c, (pivot, outcome) -> c.record("paridade", pivot, outcome) }

    /** As Crônicas dos goldens de Voltéria (vazia, E1+E4, E2+E3+E5). */
    private val goldenChronicles = listOf(
        Chronicle(),
        chronicleOf(ChronicleCatalogue.CARAVANA to ChronicleCatalogue.CARAVANA_SALVA, ChronicleCatalogue.VILA_DESTINO to ChronicleCatalogue.VILA_RASTROS),
        chronicleOf(
            ChronicleCatalogue.CARAVANA to ChronicleCatalogue.CARAVANA_PERDIDA, ChronicleCatalogue.VILA_DESTINO to ChronicleCatalogue.VILA_PROTEGIDA,
            ChronicleCatalogue.SENTINELA to ChronicleCatalogue.SENTINELA_VENCIDA
        )
    )

    /** Toda Crônica possível do Presente: cada pivô sem desfecho ou com um dos seus (3 × 3 × 4 = 36). */
    private val everyChronicle: List<Chronicle> = ChronicleCatalogue.presentePivots.fold(listOf(Chronicle())) { acc, pivot ->
        acc.flatMap { c -> listOf(c) + pivot.outcomes.map { o -> c.record("todas", pivot.id, o) } }
    }

    private data class Family(val definition: JourneyDefinition, val config: RulesetConfig, val provas: Boolean, val chronicles: List<Chronicle>)

    /** As cinco famílias dos goldens (J.1, J.1 com Provas, J.2, J.2 com Provas, Voltéria com e sem Provas). */
    private val families = listOf(
        Family(JourneyCatalogue.world1, RulesetCatalogue.rulesetJ1, false, listOf(Chronicle())),
        Family(JourneyCatalogue.world1, RulesetCatalogue.rulesetJ1, true, listOf(Chronicle())),
        Family(JourneyCatalogue.world1, RulesetCatalogue.rulesetJ2, false, listOf(Chronicle())),
        Family(JourneyCatalogue.world1, RulesetCatalogue.rulesetJ2, true, listOf(Chronicle())),
        Family(JourneyCatalogue.volteria, RulesetCatalogue.localJourneyRuleset, false, goldenChronicles),
        Family(JourneyCatalogue.volteria, RulesetCatalogue.localJourneyRuleset, true, goldenChronicles)
    )

    private fun atAct(seed: Long, f: Family, chronicle: Chronicle, act: Int): AdventureState {
        val a = AdventureEngine.createNewJourney("par_$seed", "pars_$seed", seed, GameMode.SOLO_BOT, HeroId.RHEN, f.definition, f.config,
            provasEnabled = f.provas, chronicle = chronicle)
        return a.copy(journey = a.journey!!.copy(actIndex = act, level = act + 1))
    }

    @Test fun theOfflineSceneIsTheDecisionOfBeforeForEveryGoldenSeedFamilyAndAct() {
        var checked = 0
        for (f in families) for (chronicle in f.chronicles) for (seed in seeds) for (act in f.definition.acts.indices) {
            val a = atAct(seed, f, chronicle, act)
            val record = NarratorTurn.offlineRecord(a, NarratorDecisionKind.SCENE, act)
            val label = "${f.definition.id}/${f.config.rulesetVersion}/provas=${f.provas} #$seed ato ${act + 1}"
            // Opções: as visíveis do ato efetivo (com ecos), na ordem de hoje; as que exigem Provas ficam fora sem Provas.
            val visible = EchoRules.effectiveAct(a, act).options.filter { it.visibleWith(f.provas) }
            assertEquals(label, visible.map { it.optionId }, record.optionIds)
            if (!f.provas) assertTrue(label, visible.none { it.requiresProvas })
            // Encontros: o Combat autoral de cada opção (com os ramos da Prova jogada), como engineKeysOf; nunca o combatOf (null na Prova).
            val expectedEncounters = visible.mapNotNull { o -> NarratorTestSupport.oldAuthoredCombat(o, f.provas)?.let { o.optionId to "enc_${it.combatKey}" } }.toMap()
            assertEquals(label, expectedEncounters, record.encounters)
            if (f.provas && act == 3) {
                val elite = if (f.definition.id == JourneyCatalogue.VOLTERIA_ID) "opt_v4_antenas" to "enc_executor" else "opt_j4_selos" to "enc_sentinela"
                assertEquals(label, elite.second, record.encounters[elite.first])
            }
            // Variante da Rede: a da era (null no Presente).
            assertEquals(label, EraCatalogue.overloadVariantIdOf(f.definition.eraIdOf(act)), record.modifierId)
            // Layout de cada Prova ativa: o sorteio de antes, com o pool da própria Prova; vazio sem Provas.
            val expectedLayouts = if (!f.provas) emptyMap() else visible.mapNotNull { o ->
                o.prova?.let { p -> o.optionId to PuzzleCatalogue.pickLayoutId(p.kind, seed, act, p.layoutIds ?: PuzzleCatalogue.layoutIds(p.kind)) }
            }.toMap()
            assertEquals(label, expectedLayouts, record.provaLayouts)
            if (!f.provas) assertTrue(label, record.provaLayouts.isEmpty())
            assertTrue(label, record.lineIds.isEmpty() && record.facts.isEmpty() && record.perkOffer.isEmpty())
            assertNull(label, record.fallbackReason)
            assertEquals(NarratorProviderId.OFFLINE, record.provider)
            // Semente da luta: a fórmula de antes, alimentada pelo slot gravado.
            assertEquals(label, NarratorTestSupport.oldCombatSeed(seed, act), NarratorSeeds.combatSeed(seed, record))
            checked++
        }
        assertEquals("4 famílias do mundo1 × 50 × 5 atos + Voltéria 2 × 3 Crônicas × 50 × 5", 2500, checked)
    }

    @Test fun theOfflineBlessingOfferIsTheDrawOfBefore() {
        for (f in families) for (seed in seeds) {
            var taken = emptyList<JourneyPerkId>()
            for (act in 0 until f.definition.acts.lastIndex) {
                val a = atAct(seed, f, Chronicle(), act).let { it.copy(journey = it.journey!!.copy(perks = taken)) }
                val record = NarratorTurn.offlineRecord(a, NarratorDecisionKind.PERK_OFFER, act)
                val before = JourneyBalance.offerPerks(seed, act, taken)
                assertEquals("#$seed ato ${act + 1}", before, record.perkOffer)
                assertTrue(record.optionIds.isEmpty() && record.encounters.isEmpty() && record.modifierId == null && record.provaLayouts.isEmpty())
                assertNull(record.fallbackReason)
                taken = taken + before[(seed + act).toInt() % before.size]
            }
        }
    }

    /** B7.7 (revisão GD 03/11): a proposta offline nunca é recusada em mundo1 e Voltéria, com e sem Provas, com qualquer Crônica. */
    @Test fun theOfflineProposalPassesTheValidatorWithAnyChronicle() {
        assertEquals(36, everyChronicle.size)
        for (def in listOf(JourneyCatalogue.world1, JourneyCatalogue.volteria)) for (provas in listOf(false, true)) for (chronicle in everyChronicle) {
            for (seed in 1L..10L) for (act in def.acts.indices) {
                val f = Family(def, RulesetCatalogue.localJourneyRuleset, provas, listOf(chronicle))
                val a = atAct(seed, f, chronicle, act)
                for (kind in NarratorDecisionKind.entries) {
                    if (kind == NarratorDecisionKind.PERK_OFFER && act == def.acts.lastIndex) continue
                    val ctx = NarratorTurn.contextFor(a, kind)
                    val p = OfflineNarrator.propose(ctx, seed)
                    assertEquals("${def.id} provas=$provas ${chronicle.outcomes} #$seed ato ${act + 1} $kind", NarratorValidation.Accepted, SceneValidator.validate(p, ctx))
                }
            }
        }
    }

    /** B7.10: a primeira tentativa usa a fórmula de antes; a nova tentativa continua retrySeedFor (ou a mesma semente, sem variação). */
    @Test fun theFightAndRetrySeedsAreTheOnesOfBefore() {
        for (config in listOf(RulesetCatalogue.rulesetJ1, RulesetCatalogue.localJourneyRuleset)) for (seed in seeds) {
            var a = AdventureEngine.createNewJourney("seed_$seed", "s", seed, GameMode.SOLO_BOT, HeroId.RHEN, JourneyCatalogue.world1, config)
            a = AdventureEngine.commitChoice(a, "opt_j1_vila", "c1")
            a = AdventureEngine.commitChoice(a, JourneyDirector.OPT_DECK_CONFIRM, "c2")
            val node = NarratorTestSupport.oldCombatSeed(seed, 0)
            assertEquals(node, a.activeCombat!!.rng.initialSeed)
            val retried = AdventureEngine.retryCurrentCombatWithFullHp(a, "r1")
            val cfg = RulesetCatalogue.configFor(retried.activeCombat!!)
            val expected = if (cfg.retryVariesSeed) AdventureEngine.retrySeedFor(node, retried.attemptCounter) else node
            assertEquals("${config.rulesetVersion} #$seed", expected, retried.activeCombat!!.rng.initialSeed)
        }
    }
}
