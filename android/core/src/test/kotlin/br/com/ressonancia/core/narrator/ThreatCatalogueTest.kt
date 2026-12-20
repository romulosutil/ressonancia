package br.com.ressonancia.core.narrator

import br.com.ressonancia.core.chronicle.EchoRules
import br.com.ressonancia.core.content.EraCatalogue
import br.com.ressonancia.core.content.JourneyAct
import br.com.ressonancia.core.content.JourneyCatalogue
import br.com.ressonancia.core.content.JourneyConsequence
import br.com.ressonancia.core.content.JourneyDefinition
import br.com.ressonancia.core.content.JourneyOption
import br.com.ressonancia.core.content.OverloadCatalogue
import br.com.ressonancia.core.content.ThreatCatalogue
import br.com.ressonancia.core.content.VictoryRewardKind
import br.com.ressonancia.core.model.CardAbilityId
import br.com.ressonancia.core.model.EnemyKind
import br.com.ressonancia.core.model.GameMode
import br.com.ressonancia.core.playtest.JourneyPlaytestHarness
import br.com.ressonancia.core.playtest.JourneyPlaytestHarness.DeckPolicy
import br.com.ressonancia.core.playtest.JourneyPlaytestHarness.OwnedPolicy
import br.com.ressonancia.core.playtest.JourneyPlaytestHarness.Scenario
import br.com.ressonancia.core.playtest.Profile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Etapa 7, B7.5: o orçamento de ameaça. Os números do [ThreatCatalogue] ficam fixados aqui como manifesto (mudar um número exige mudar
 * este teste), todo encontro autoral cabe no orçamento do seu ato com o modificador do [OfflineNarrator] e uma jornada sem entrada no
 * catálogo joga até o fim só com a proposta offline.
 */
class ThreatCatalogueTest {
    @Test fun theNumbersAreTheOnesOfB75() {
        assertEquals(
            mapOf(
                EnemyKind.ECO_LOBO to 2, EnemyKind.DRONE_VARREDURA to 2, EnemyKind.SENTINELA_LASCA to 3, EnemyKind.SEGURANCA_CROMADO to 3,
                EnemyKind.SENTINELA_ANCESTRAL to 8, EnemyKind.EXECUTOR_CROMO to 8, EnemyKind.KAEL to 20, EnemyKind.AURORA_PERPETUA to 20,
                // 5.0-J.5 (docs/quebra-em-dupla-5.0-J.5.md, §4).
                EnemyKind.LOBO_ALFA to 3
            ),
            ThreatCatalogue.ENEMY_POINTS
        )
        assertEquals(mapOf(OverloadCatalogue.REDE_PADRAO to 0, OverloadCatalogue.REDE_INSTAVEL to 1, OverloadCatalogue.REDE_APAGAO to 0), ThreatCatalogue.MODIFIER_COST)
        assertEquals(
            mapOf(JourneyCatalogue.WORLD1_ID to listOf(5, 6, 0, 10, 20), JourneyCatalogue.VOLTERIA_ID to listOf(5, 6, 0, 10, 20)),
            ThreatCatalogue.ACT_BUDGETS
        )
        assertEquals(10, ThreatCatalogue.TOLERANCE_PCT)
        // Teto = alvo + ⌈alvo × 10%⌉ (revisão GD 03/11: 5→6, 6→7, 0→0, 10→11, 20→22).
        assertEquals(listOf(6, 7, 0, 11, 22), listOf(5, 6, 0, 10, 20).map { ThreatCatalogue.ceilingOf(it) })
    }

    @Test fun everyEnemyKindHasThreatPoints() {
        for (kind in EnemyKind.entries) assertTrue("$kind sem ponto de ameaça", ThreatCatalogue.ENEMY_POINTS.containsKey(kind))
        for (v in OverloadCatalogue.variants) assertTrue("${v.id} sem custo", ThreatCatalogue.MODIFIER_COST.containsKey(v.id))
    }

    /** Todas as lutas que uma opção pode trazer: as consequências 0.3.0 e todos os ramos da Prova (a luta da Prova falhada incluída). */
    private fun fightsOf(option: JourneyOption): List<JourneyConsequence.Combat> =
        (option.consequences + (option.prova?.let { it.onSuccess + it.onFailure + it.onRelic } ?: emptyList()))
            .filterIsInstance<JourneyConsequence.Combat>().distinct()

    /** A tabela da revisão GD 03/11: o encontro autoral de cada opção (com ecos e Provas) e o custo. */
    private val expectedTable: Map<String, List<Map<String, Int>>> = mapOf(
        JourneyCatalogue.WORLD1_ID to listOf(
            mapOf("opt_j1_vila" to 4, "opt_j1_rastros" to 5),
            mapOf("opt_j2_caravana" to 6, "opt_j2_pantano" to 0),
            mapOf("opt_j3_descansar" to 0, "opt_j3_ponte" to 0, "opt_j3_mercador" to 0),
            mapOf("opt_j4_sentinela" to 10, "opt_j4_ravinas" to 4, "opt_j4_selos" to 10),
            mapOf("opt_j5_kael" to 20)
        ),
        JourneyCatalogue.VOLTERIA_ID to listOf(
            mapOf("opt_v1_mercado" to 4, "opt_v1_sinal" to 5, "opt_v1_manutencao" to 0),
            mapOf("opt_v2_bonde" to 6, "opt_v2_circuito" to 0, "opt_v2_mercado_suspenso" to 0),
            mapOf("opt_v3_descansar" to 0, "opt_v3_ponte" to 0, "opt_v3_mercado" to 0),
            mapOf("opt_v4_executor" to 10, "opt_v4_antenas" to 10),
            mapOf("opt_v5_aurora" to 20)
        )
    )

    @Test fun everyAuthoredEncounterFitsItsActBudgetWithTheOfflineModifier() {
        for (def in listOf(JourneyCatalogue.world1, JourneyCatalogue.volteria)) {
            for (act in def.acts.indices) {
                val target = ThreatCatalogue.budgetOf(def.id, act)!!
                val ceiling = ThreatCatalogue.ceilingOf(target)
                val modifierCost = ThreatCatalogue.modifierCostOrNull(EraCatalogue.overloadVariantIdOf(def.eraIdOf(act)))!!
                // Opções da definição e as que os ecos podem criar ou trocar, com qualquer Crônica.
                val options = EchoRules.possibleOptions(def, act)
                val costs = options.associate { o -> o.optionId to (fightsOf(o).maxOfOrNull { ThreatCatalogue.encounterCost(it.enemies) } ?: 0) }
                assertEquals("${def.id} ato ${act + 1}: tabela", expectedTable.getValue(def.id)[act], costs)
                for (o in options) for (fight in fightsOf(o)) {
                    val cost = ThreatCatalogue.encounterCost(fight.enemies) + modifierCost
                    assertTrue("${def.id} ato ${act + 1} ${o.optionId} (${fight.combatKey}) custa $cost > teto $ceiling", cost <= ceiling)
                }
                // O alvo é o maior encontro autoral do ato, escrito no catálogo (nunca derivado em tempo de execução).
                assertEquals("${def.id} ato ${act + 1}: alvo", costs.values.maxOrNull() ?: 0, target)
                if (target == 0) assertTrue("ato com alvo 0 não pode ter luta", options.all { fightsOf(it).isEmpty() })
            }
        }
    }

    @Test fun anActWithoutAnEntryHasNoBudget() {
        assertNull(ThreatCatalogue.budgetOf("definicao_sem_orcamento", 0))
        assertNull(ThreatCatalogue.budgetOf(JourneyCatalogue.WORLD1_ID, 5))
    }

    private fun synthetic(id: String, acts: Int): JourneyDefinition {
        fun wolves(n: Int, key: String) = JourneyConsequence.Combat(key, List(n) { EnemyKind.ECO_LOBO }, VictoryRewardKind.COMMON, "Matilha $key")
        val list = (1..acts).map { i ->
            when {
                i == acts -> JourneyAct("final", "Final", "O fim.", listOf(
                    JourneyOption("opt_${id}_final", "Enfrentar a guarda", "A última luta.", listOf(
                        JourneyConsequence.Combat("final", listOf(EnemyKind.SENTINELA_ANCESTRAL, EnemyKind.ECO_LOBO), VictoryRewardKind.ELITE, "Guarda final")
                    ))
                ))
                i % 3 == 2 -> JourneyAct("descanso$i", "Descanso $i", "Fôlego.", listOf(
                    JourneyOption("opt_${id}_full$i", "Descansar", "Tudo.", listOf(JourneyConsequence.Heal(true))),
                    JourneyOption("opt_${id}_swamp$i", "Pântano", "Lama.", listOf(
                        JourneyConsequence.HpLossPct(10), JourneyConsequence.LoanChoice(listOf(CardAbilityId.BRADO_RUBRO, CardAbilityId.GEADA_PROTETORA))
                    ))
                ))
                else -> JourneyAct("ato$i", "Ato $i", "Luta $i.", listOf(
                    JourneyOption("opt_${id}_a$i", "Lobos", "Dois.", listOf(wolves(2, "a$i"))),
                    JourneyOption("opt_${id}_b$i", "Muitos lobos", "Três.", listOf(wolves(3, "b$i")))
                ))
            }
        }
        return JourneyDefinition(id, "Sintética $acts atos (Etapa 7)", list)
    }

    /**
     * B7.5 (b), revisão GD 03/11: uma definição sem entrada no catálogo não
     * tem liberdade, mas joga até o fim só com a proposta offline, sem fallback.
     */
    @Test fun aSyntheticJourneyWithoutBudgetPlaysToTheEndWithTheOfflineProposalOnly() {
        for (acts in listOf(3, 6)) {
            val def = synthetic("narr_sint$acts", acts)
            assertNull(ThreatCatalogue.budgetOf(def.id, 0))
            for (mode in GameMode.entries) for (seed in 1L..4L) {
                val r = JourneyPlaytestHarness.runJourney(seed, Scenario(Profile.BOT to Profile.BOT, mode, DeckPolicy.RANDOM, OwnedPolicy.ALL), def)
                assertTrue("${def.id} $mode #$seed: ${r.violations.take(3)}", r.violations.isEmpty())
                assertTrue(r.completed)
                val records = r.finalAdventure.journey!!.narratorDecisions
                assertEquals(acts, records.count { it.kind == NarratorDecisionKind.SCENE })
                assertEquals(acts - 1, records.count { it.kind == NarratorDecisionKind.PERK_OFFER })
                assertTrue(records.all { it.provider == NarratorProviderId.OFFLINE && it.fallbackReason == null && it.modifierId == null })
            }
        }
    }

    /** Sem orçamento, o validador só aceita o encontro do catálogo e o modificador do offline (no Presente, nenhum). */
    @Test fun withoutBudgetTheValidatorAcceptsOnlyTheOfflineProposal() {
        val def = synthetic("narr_sint_val", 3)
        val a = NarratorTestSupport.newJourney(3L, definition = def, provas = false)
        val offline = NarratorTestSupport.offlineProposal(a, NarratorDecisionKind.SCENE)
        val ctx = NarratorTurn.contextFor(a, NarratorDecisionKind.SCENE)
        assertEquals(NarratorValidation.Accepted, br.com.ressonancia.core.adventure.SceneValidator.validate(offline, ctx))
        assertEquals(
            NarratorValidation.Rejected(NarratorRejection.MODIFIER_NOT_AUTHORIZED),
            br.com.ressonancia.core.adventure.SceneValidator.validate(offline.copy(modifierId = OverloadCatalogue.REDE_INSTAVEL), ctx)
        )
        assertEquals(
            NarratorValidation.Rejected(NarratorRejection.ENCOUNTER_NOT_AUTHORIZED),
            br.com.ressonancia.core.adventure.SceneValidator.validate(offline.copy(encounters = offline.encounters.mapValues { "enc_final" }), ctx)
        )
    }
}
