package br.com.ressonancia.core.narrator

import br.com.ressonancia.core.chronicle.Chronicle
import br.com.ressonancia.core.chronicle.ChronicleCatalogue
import br.com.ressonancia.core.chronicle.EchoRules
import br.com.ressonancia.core.content.AchievementCatalogue
import br.com.ressonancia.core.content.CollectionCatalogue
import br.com.ressonancia.core.content.DeckSelection
import br.com.ressonancia.core.content.EraCatalogue
import br.com.ressonancia.core.content.JourneyBalance
import br.com.ressonancia.core.content.JourneyCatalogue
import br.com.ressonancia.core.content.JourneyDefinition
import br.com.ressonancia.core.content.PuzzleCatalogue
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.model.AdventureState
import br.com.ressonancia.core.model.CardAbilityId
import br.com.ressonancia.core.model.GameMode
import br.com.ressonancia.core.model.HeroId
import br.com.ressonancia.core.model.JourneyPhase
import br.com.ressonancia.core.narrator.NarratorDecisionKind.PERK_OFFER
import br.com.ressonancia.core.narrator.NarratorDecisionKind.SCENE
import br.com.ressonancia.core.playtest.GoldenDigestFiles
import br.com.ressonancia.core.playtest.JourneyPlaytestHarness
import br.com.ressonancia.core.playtest.JourneyPlaytestHarness.DeckPolicy
import br.com.ressonancia.core.playtest.JourneyPlaytestHarness.JourneyResult
import br.com.ressonancia.core.playtest.JourneyPlaytestHarness.OwnedPolicy
import br.com.ressonancia.core.playtest.JourneyPlaytestHarness.Scenario
import br.com.ressonancia.core.playtest.Profile
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.Callable
import java.util.concurrent.Executors

/**
 * Etapa 7, B7.9: o golden NOVO das decisões do Narrador (`narrator-decisions-5.0-seeds-1-50.txt`) e a prova de consumo, sobre as mesmas
 * jornadas dos cinco goldens de jornada (J.1, J.1 com Provas, J.2, J.2 com Provas, Voltéria sem e com Provas).
 *
 * - Cada linha tem a mesma chave das linhas do golden da família, `{semente} {rótulo do cenário}`, e o SHA-256 dos registros em JSON; um
 *   cabeçalho `# {golden}` separa as famílias. Gravado uma vez com NARRATOR_DIGEST_WRITE=1, depois só conferido ([GoldenDigestFiles]).
 * - As mesmas jornadas reproduzem, linha a linha, os goldens de antes (digest da projeção, B7.9): prova que são as jornadas dos goldens.
 * - Prova de consumo (condição 2): todo layout jogado é o gravado, toda bênção tomada estava na oferta gravada, toda luta corre com a
 *   variante gravada, e há exatamente um registro de cena por ato jogado e um de oferta por oferta aberta.
 * - Offline = hoje (B7.4, B7.10): cada registro é o que o JourneyDirector decidia antes (fórmulas copiadas no teste) e a semente da luta é
 *   a de antes; todo registro é do provedor offline, sem fallback; nenhuma chave fora do catálogo.
 */
class NarratorDecisionsGoldenTest {
    private val seeds = 50

    // ------------------------------------------------------------------ as famílias (cópia exata dos cenários dos goldens)

    private val j1Scenarios = listOf(
        Scenario(Profile.BOT to Profile.BOT, GameMode.SOLO_BOT, DeckPolicy.DEFAULT, OwnedPolicy.BASE),
        Scenario(Profile.BOT to Profile.BOT, GameMode.SOLO_BOT, DeckPolicy.RANDOM, OwnedPolicy.ALL),
        Scenario(Profile.BOT to Profile.BOT, GameMode.LOCAL_DUO, DeckPolicy.DEFAULT, OwnedPolicy.BASE),
        Scenario(Profile.BOT to Profile.BOT, GameMode.LOCAL_DUO, DeckPolicy.RANDOM, OwnedPolicy.ALL)
    )

    private val presentCards = listOf(CardAbilityId.BIGORNA_FIRME, CardAbilityId.RUNA_DA_FISSURA, CardAbilityId.PONTE_DE_GEADA)
    private val presentDeck = DeckSelection(
        mapOf(
            HeroId.RHEN to listOf(CardAbilityId.IMPACTO_ALVORECER, CardAbilityId.BIGORNA_FIRME, CardAbilityId.INVESTIDA_RUBRA),
            HeroId.ILSA to listOf(CardAbilityId.PRISAO_CRISTAL, CardAbilityId.RUNA_DA_FISSURA, CardAbilityId.VEU_ESPELHADO)
        ),
        bridgeAbility = CardAbilityId.PONTE_DE_GEADA
    )
    private val presentOwned = HeroId.entries.associateWith { h ->
        CollectionCatalogue.baseAbilities(h).toSet() + presentCards.filter { CollectionCatalogue.ownerOf(it) == h || CollectionCatalogue.ownerOf(it) == null }
    }
    private val j2Scenarios = listOf(
        Scenario(Profile.BOT to Profile.BOT, GameMode.SOLO_BOT, DeckPolicy.DEFAULT, OwnedPolicy.BASE, deckOverride = presentDeck, ownedOverride = presentOwned, tag = "j2deck"),
        Scenario(Profile.BOT to Profile.BOT, GameMode.LOCAL_DUO, DeckPolicy.DEFAULT, OwnedPolicy.BASE, deckOverride = presentDeck, ownedOverride = presentOwned, tag = "j2deck"),
        Scenario(Profile.NOVATO to Profile.NOVATO, GameMode.LOCAL_DUO, DeckPolicy.DEFAULT, OwnedPolicy.BASE, deckOverride = presentDeck, ownedOverride = presentOwned, tag = "j2deck"),
        Scenario(Profile.BOT to Profile.BOT, GameMode.LOCAL_DUO, DeckPolicy.RANDOM, OwnedPolicy.ALL)
    )

    private fun chronicleOf(vararg facts: Pair<String, String>): Chronicle =
        facts.fold(Chronicle()) { c, (pivot, outcome) -> c.record("golden_presente", pivot, outcome) }

    private val volteriaChronicles: Map<String, Chronicle> = linkedMapOf(
        "cronica-vazia" to Chronicle(),
        "caravana-salva+vila-rastros" to chronicleOf(ChronicleCatalogue.CARAVANA to ChronicleCatalogue.CARAVANA_SALVA, ChronicleCatalogue.VILA_DESTINO to ChronicleCatalogue.VILA_RASTROS),
        "caravana-perdida+vila-protegida+sentinela-vencida" to chronicleOf(
            ChronicleCatalogue.CARAVANA to ChronicleCatalogue.CARAVANA_PERDIDA,
            ChronicleCatalogue.VILA_DESTINO to ChronicleCatalogue.VILA_PROTEGIDA,
            ChronicleCatalogue.SENTINELA to ChronicleCatalogue.SENTINELA_VENCIDA
        )
    )
    private val volteriaScenarios = volteriaChronicles.keys.flatMap { tag ->
        listOf(GameMode.SOLO_BOT, GameMode.LOCAL_DUO).map { Scenario(Profile.BOT to Profile.BOT, it, DeckPolicy.DEFAULT, OwnedPolicy.BASE, tag = tag) }
    }

    /** Um bloco de linhas de um golden de jornada: os cenários, o jeito de jogar e o formato da linha de antes. */
    private data class Block(
        val golden: String,
        val scenarios: List<Scenario>,
        val provas: Boolean,
        val config: RulesetConfig,
        val definition: JourneyDefinition,
        val chronicleOf: (Scenario) -> Chronicle
    )

    private val empty: (Scenario) -> Chronicle = { Chronicle() }
    private val blocks = listOf(
        Block("journey-5.0-J.1-seeds-1-50.txt", j1Scenarios, false, RulesetCatalogue.rulesetJ1, JourneyCatalogue.world1, empty),
        Block("journey-5.0-J.1-provas-seeds-1-50.txt", j1Scenarios, true, RulesetCatalogue.rulesetJ1, JourneyCatalogue.world1, empty),
        Block("journey-5.0-J.2-seeds-1-50.txt", j2Scenarios, false, RulesetCatalogue.rulesetJ2, JourneyCatalogue.world1, empty),
        Block("journey-5.0-J.2-provas-seeds-1-50.txt", j2Scenarios, true, RulesetCatalogue.rulesetJ2, JourneyCatalogue.world1, empty),
        Block("journey-volteria-5.0-J.2-seeds-1-50.txt", volteriaScenarios, false, RulesetCatalogue.localJourneyRuleset, JourneyCatalogue.volteria) { volteriaChronicles.getValue(it.tag) },
        Block("journey-volteria-5.0-J.2-seeds-1-50.txt", volteriaScenarios, true, RulesetCatalogue.localJourneyRuleset, JourneyCatalogue.volteria) { volteriaChronicles.getValue(it.tag) }
    )

    // ------------------------------------------------------------------ o que cada jornada observa

    /** O que o gancho do harness viu de uma jornada (antes de cada passo). */
    private class Seen {
        val sceneActs = linkedSetOf<Int>()
        val offerActs = linkedSetOf<Int>()
        var fights = 0
    }

    private fun sha(text: String): String = MessageDigest.getInstance("SHA-256").digest(text.toByteArray()).joinToString("") { "%02x".format(it) }

    private val recordsJson = Json { encodeDefaults = true }
    private val recordsSerializer = ListSerializer(NarratorDecisionRecord.serializer())

    private fun eventsSha(r: JourneyResult): String = sha(r.combats.joinToString("\n") { it.eventsSha })

    /** Offline = hoje, a cada passo; a variante e a semente de cada luta; a oferta aberta. */
    private fun observe(a: AdventureState, provas: Boolean, seen: Seen) {
        val j = a.journey!!
        val act = j.actIndex
        val def = JourneyCatalogue.definition(j.definitionId)
        val scene = NarratorTestSupport.record(a, SCENE, act) ?: error("sem registro de cena no ato ${act + 1} (${j.phase})")
        when (j.phase) {
            JourneyPhase.SCENE -> {
                seen.sceneActs += act
                val visible = EchoRules.effectiveAct(a, act).options.filter { it.visibleWith(provas) }
                assertEquals(visible.map { it.optionId }, scene.optionIds)
                assertEquals(visible.mapNotNull { o -> NarratorTestSupport.oldAuthoredCombat(o, provas)?.let { o.optionId to "enc_${it.combatKey}" } }.toMap(), scene.encounters)
                assertEquals(EraCatalogue.overloadVariantIdOf(def.eraIdOf(act)), scene.modifierId)
                val layouts = if (!provas) emptyMap() else visible.mapNotNull { o ->
                    o.prova?.let { p -> o.optionId to PuzzleCatalogue.pickLayoutId(p.kind, a.seed, act, p.layoutIds ?: PuzzleCatalogue.layoutIds(p.kind)) }
                }.toMap()
                assertEquals(layouts, scene.provaLayouts)
            }
            JourneyPhase.PERK_PICK -> {
                seen.offerActs += act
                val offer = NarratorTestSupport.record(a, PERK_OFFER, act) ?: error("oferta aberta sem registro no ato ${act + 1}")
                assertEquals(JourneyBalance.offerPerks(a.seed, act, j.perks), offer.perkOffer)
                assertEquals(offer.perkOffer, j.pendingPerkOffer)
            }
            JourneyPhase.COMBAT -> {
                seen.fights++
                val combat = a.activeCombat!!
                // Prova de consumo: a luta corre com a variante gravada; a semente é a de antes (1ª tentativa).
                assertEquals(scene.modifierId, combat.modifiers!!.overloadVariantId)
                assertEquals(NarratorTestSupport.oldCombatSeed(a.seed, act), combat.rng.initialSeed)
            }
            else -> Unit
        }
    }

    /** Prova de consumo e "nunca cria chave" sobre o estado final. */
    private fun checkFinal(r: JourneyResult, seen: Seen) {
        val a = r.finalAdventure
        val j = a.journey!!
        val def = JourneyCatalogue.definition(j.definitionId)
        val records = j.narratorDecisions
        val label = "${r.seed} ${r.scenario.label}"
        assertTrue(label, records.all { it.provider == NarratorProviderId.OFFLINE && it.fallbackReason == null && it.promptHash == null })
        // Um registro de cena por ato jogado e um de oferta por oferta aberta, nada além.
        val scenes = records.filter { it.kind == SCENE }.map { it.actIndex }
        assertEquals(label, (0..j.actIndex).toList(), scenes)
        assertEquals(label, seen.sceneActs.toList(), scenes)
        assertEquals(label, seen.offerActs.toList(), records.filter { it.kind == PERK_OFFER }.map { it.actIndex })
        assertEquals(label, records.map { it.decisionId }.distinct(), records.map { it.decisionId })
        // Todo layout jogado é o gravado do ato e da opção.
        for (p in j.provaResults) {
            val optionId = j.choices.first { it.actIndex == p.actIndex }.optionId
            assertEquals(label, records.first { it.kind == SCENE && it.actIndex == p.actIndex }.provaLayouts[optionId], p.layoutId)
        }
        // Toda bênção tomada num PERK_PICK estava na oferta gravada do ato.
        val offers = records.filter { it.kind == PERK_OFFER }.sortedBy { it.actIndex }
        val taken = j.perks.filter { it.offered }
        assertEquals(label, offers.size, taken.size)
        for ((perk, offer) in taken.zip(offers)) assertTrue("$label: $perk fora da oferta ${offer.perkOffer}", perk in offer.perkOffer)
        // Nunca cria chave: toda recompensa de ato é uma chave do catálogo do ato.
        for (e in j.rewardEvents) {
            val actNo = Regex(":act(\\d+):").find(e.victoryId)?.groupValues?.get(1)?.toInt() ?: continue
            val key = e.victoryId.substringAfterLast(':')
            assertTrue("$label: ${e.victoryId}", key in AchievementCatalogue.engineKeysOf(def, actNo - 1))
        }
    }

    private fun runBlock(block: Block): List<Pair<JourneyResult, Seen>> {
        val pool = Executors.newFixedThreadPool(maxOf(1, Runtime.getRuntime().availableProcessors()))
        try {
            val jobs = block.scenarios.flatMap { sc ->
                (1L..seeds.toLong()).map { s ->
                    pool.submit(Callable {
                        val seen = Seen()
                        val r = JourneyPlaytestHarness.runJourney(s, sc, definition = block.definition, provas = block.provas, config = block.config,
                            chronicle = block.chronicleOf(sc), hook = { observe(it, block.provas, seen) })
                        r to seen
                    })
                }
            }
            return jobs.map { it.get() }
        } finally {
            pool.shutdown()
        }
    }

    @Test fun narratorDecisionsMatchTheNewGoldenAndAreTheOnesTheGameUsed() {
        val lines = mutableListOf<String>()
        val goldenLines = linkedMapOf<String, MutableList<String>>()
        for (block in blocks) {
            val results = runBlock(block)
            assertTrue(results.all { it.first.violations.isEmpty() })
            val suffix = if (block.provas) "/provas" else ""
            if (block.golden !in goldenLines) lines += "# ${block.golden}"
            for ((r, seen) in results) {
                checkFinal(r, seen)
                val label = "${r.scenario.label}$suffix"
                lines += "${r.seed} $label ${sha(recordsJson.encodeToString(recordsSerializer, r.finalAdventure.journey!!.narratorDecisions))}"
                // A linha do golden de antes, recalculada sobre a projeção (B7.9).
                goldenLines.getOrPut(block.golden) { mutableListOf() } +=
                    "${r.seed} $label ${if (r.completed) "COMPLETED" else "FAILED"} ${r.digest}" + if (block.provas) " ev=${eventsSha(r)}" else ""
            }
        }
        // As mesmas jornadas dos cinco goldens: cada linha de antes reaparece, byte a byte.
        for ((name, actual) in goldenLines) {
            val expected = File(GoldenDigestFiles.srcDigestDir(), name).readLines().map { it.trimEnd('\r') }.filter { it.isNotBlank() }
            assertEquals("$name: as jornadas deste teste não são as do golden", expected, actual)
        }
        assertEquals(5, goldenLines.size)
        assertEquals(5, lines.count { it.startsWith("# ") })
        GoldenDigestFiles.checkOrWrite("narrator-decisions-5.0-seeds-1-$seeds.txt", lines, "NARRATOR_DIGEST_WRITE")
    }
}
