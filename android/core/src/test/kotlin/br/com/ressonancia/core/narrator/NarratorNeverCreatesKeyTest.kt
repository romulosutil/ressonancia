package br.com.ressonancia.core.narrator

import br.com.ressonancia.core.content.AchievementCatalogue
import br.com.ressonancia.core.content.JourneyCatalogue
import br.com.ressonancia.core.content.JourneyDefinition
import br.com.ressonancia.core.content.OverloadCatalogue
import br.com.ressonancia.core.model.AdventureState
import br.com.ressonancia.core.model.CombatState
import br.com.ressonancia.core.model.JourneyState
import br.com.ressonancia.core.narrator.NarratorDecisionKind.PERK_OFFER
import br.com.ressonancia.core.narrator.NarratorDecisionKind.SCENE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.lang.reflect.Modifier

/**
 * Etapa 7, regras de ouro 2 e 3 e B7.3: o Narrador nunca cria chave. Os campos de [NarratorProposal], [NarratorContext] (com o resumo) e
 * [NarratorDecisionRecord] são fixados como manifesto da lista exata (um campo novo, com qualquer nome, exige revisão deste teste); o
 * contexto não carrega a semente da jornada (duas sementes dão o mesmo contexto); e uma jornada com um provedor de teste válido credita só
 * chaves do catálogo ([AchievementCatalogue.engineKeysOf]), as mesmas da jornada offline.
 */
class NarratorNeverCreatesKeyTest {
    private fun fieldsOf(c: Class<*>): Set<String> =
        c.declaredFields.filter { !Modifier.isStatic(it.modifiers) && !it.isSynthetic }.map { it.name }.toSet()

    @Test fun theProposalHasExactlyTheseFields() {
        val expected = listOf("sceneId", "optionIds", "encounters", "modifierId", "provaLayouts", "perkOffer", "lineIds", "facts")
        assertEquals(expected.toSet(), fieldsOf(NarratorProposal::class.java))
        val descriptor = NarratorProposal.serializer().descriptor
        assertEquals(expected, (0 until descriptor.elementsCount).map { descriptor.getElementName(it) })
    }

    @Test fun theContextHasExactlyTheseFieldsAndNoneCarriesTheSeedOrAFight() {
        assertEquals(
            setOf("decisionId", "kind", "actIndex", "definitionId", "eraId", "contentVersion", "act", "options", "provaLayouts", "overloadVariants",
                "offerablePerks", "takenPerks", "confirmedPivots", "journeySummary"),
            fieldsOf(NarratorContext::class.java)
        )
        assertEquals(
            setOf("definitionId", "titlePt", "actCount", "level", "provasEnabled", "choices", "chronicleOutcomes"),
            fieldsOf(NarratorJourneySummary::class.java)
        )
        val forbiddenTypes = setOf(Long::class.javaPrimitiveType, java.lang.Long::class.java, AdventureState::class.java, JourneyState::class.java, CombatState::class.java)
        for (c in listOf(NarratorContext::class.java, NarratorJourneySummary::class.java)) for (f in c.declaredFields.filter { !Modifier.isStatic(it.modifiers) }) {
            assertTrue("${c.simpleName}.${f.name} é ${f.type}", f.type !in forbiddenTypes)
        }
    }

    @Test fun theRecordHasExactlyTheseFields() {
        val expected = listOf("decisionId", "kind", "actIndex", "contentVersion", "eraId", "sceneId", "optionIds", "encounters", "threatCost",
            "modifierId", "provaLayouts", "perkOffer", "lineIds", "facts", "provider", "fallbackReason", "promptHash")
        val descriptor = NarratorDecisionRecord.serializer().descriptor
        assertEquals(expected, (0 until descriptor.elementsCount).map { descriptor.getElementName(it) })
        assertEquals(expected.toSet(), fieldsOf(NarratorDecisionRecord::class.java))
    }

    /**
     * O mesmo estado com outra semente (e outro RNG) dá o mesmo contexto em cada decisão de duas jornadas inteiras: o contexto não lê a
     * semente. (Duas jornadas com sementes diferentes divergem pelas bênçãos sorteadas, por isso a troca é sobre o mesmo estado.)
     */
    @Test fun theContextDoesNotDependOnTheJourneySeed() {
        for ((def, path) in listOf(JourneyCatalogue.volteria to NarratorTestSupport.volteriaAllPhases,
            JourneyCatalogue.world1 to listOf("opt_j1_rastros", "opt_j2_pantano", "opt_j3_mercador", "opt_j4_selos", "opt_j5_kael"))) {
            var checked = 0
            NarratorTestSupport.Driver(path).playToEnd(NarratorTestSupport.newJourney(101L, definition = def)) { a ->
                val other = a.copy(seed = 202L, rng = br.com.ressonancia.core.rules.DeterministicRng.create(202L))
                for (kind in NarratorDecisionKind.entries) {
                    if (kind == PERK_OFFER && a.journey!!.actIndex == def.acts.lastIndex) continue
                    assertEquals("${def.id} ${a.journey!!.phase} $kind", NarratorTurn.contextFor(a, kind), NarratorTurn.contextFor(other, kind))
                    checked++
                }
                a
            }
            assertTrue(checked > 20)
        }
    }

    private fun creditableEngineKeys(end: AdventureState, def: JourneyDefinition): Set<String> =
        end.journey!!.rewardEvents.mapNotNull { e ->
            val a = AchievementCatalogue.keyFor(e, def)
            if (!e.victoryId.endsWith(":${AchievementCatalogue.COMPLETE_SEGMENT}")) assertNotNull("evento sem chave do catálogo: ${e.victoryId}", a)
            a?.engineKey
        }.toSet()

    @Test fun aValidTestProviderCreditsOnlyCatalogueKeysTheSameAsOffline() {
        val seed = 31L
        val def = JourneyCatalogue.volteria
        val provider = ScriptedNarratorProvider { ctx ->
            val off = OfflineNarrator.propose(ctx, seed)
            if (ctx.kind == SCENE && ctx.hasFight) off.copy(modifierId = OverloadCatalogue.REDE_INSTAVEL, provaLayouts = off.provaLayouts.mapValues { (o, l) -> ctx.provaLayouts.getValue(o).first { it != l } })
            else if (ctx.kind == PERK_OFFER) off.copy(perkOffer = ctx.offerablePerks.filter { it !in ctx.takenPerks }.takeLast(off.perkOffer.size))
            else off
        }
        for (path in listOf(NarratorTestSupport.volteriaAllPhases, NarratorTestSupport.volteriaProvas)) {
            val offline = NarratorTestSupport.Driver(path).playToEnd(NarratorTestSupport.newJourney(seed))
            val withProvider = NarratorTestSupport.Driver(path).playToEnd(NarratorTestSupport.newJourney(seed)) { a ->
                var x = a
                if (x.journey!!.phase == br.com.ressonancia.core.model.JourneyPhase.SCENE && NarratorTestSupport.record(x, SCENE)!!.provider != provider.id)
                    x = NarratorTestSupport.redecide(x, SCENE, provider)
                if (x.journey!!.actIndex < def.acts.lastIndex && NarratorTestSupport.record(x, PERK_OFFER) == null) x = NarratorTurn.decide(x, PERK_OFFER, provider)
                x
            }
            assertTrue(withProvider.journey!!.narratorDecisions.all { it.provider == NarratorProviderId.AI && it.fallbackReason == null })
            val keys = creditableEngineKeys(withProvider, def)
            for (e in withProvider.journey!!.rewardEvents) {
                val act = Regex(":act(\\d+):").find(e.victoryId)?.groupValues?.get(1)?.toInt() ?: continue
                assertTrue("${e.victoryId} fora do catálogo do ato", AchievementCatalogue.keyFor(e, def)!!.engineKey in AchievementCatalogue.engineKeysOf(def, act - 1))
            }
            assertEquals(creditableEngineKeys(offline, def), keys)
            assertEquals(offline.journey!!.rewardEvents, withProvider.journey!!.rewardEvents)
            // Nenhuma string gravada parece chave de conquista.
            val strings = withProvider.journey!!.narratorDecisions.flatMap { r -> r.proposal().let { listOf(it.sceneId) + it.optionIds + it.encounters.values + it.provaLayouts.values + it.lineIds + it.facts + listOfNotNull(it.modifierId) } }
            assertTrue(strings.none { it.startsWith("ach:") || it.startsWith("oneoff:") })
        }
    }
}
