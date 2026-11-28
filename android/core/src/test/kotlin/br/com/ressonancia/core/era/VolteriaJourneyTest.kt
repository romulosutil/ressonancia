package br.com.ressonancia.core.era

import br.com.ressonancia.core.adventure.AdventureEngine
import br.com.ressonancia.core.adventure.JourneyDirector
import br.com.ressonancia.core.chronicle.ChronicleRules
import br.com.ressonancia.core.content.EnemySkinCatalogue
import br.com.ressonancia.core.content.EraCatalogue
import br.com.ressonancia.core.content.JourneyBalance
import br.com.ressonancia.core.content.JourneyCatalogue
import br.com.ressonancia.core.content.JourneyConsequence
import br.com.ressonancia.core.content.PuzzleCatalogue
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.SiteCatalogue
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.playtest.JourneyPlaytestHarness
import br.com.ressonancia.core.playtest.JourneyPlaytestHarness.DeckPolicy
import br.com.ressonancia.core.playtest.JourneyPlaytestHarness.OwnedPolicy
import br.com.ressonancia.core.playtest.JourneyPlaytestHarness.Scenario
import br.com.ressonancia.core.playtest.Profile
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * A jornada de Voltéria (Etapa 4, Passo 2: B4.1, B4.6, B4.7): cinco atos da cartas-mundos §2.2 no motor da J.1, registrada no catálogo
 * (retoma depois de reiniciar), níveis e Vida por ato iguais, "a Aurora começa com −1 de Carga" pela consequência do Kael, Provas com as
 * regras do Pântano e dos Selos em outros layouts, nenhum pivô escrito, e jornadas completas bot+bot (solo e dupla, com e sem Provas)
 * sem violação de invariante.
 */
class VolteriaJourneyTest {
    private val volteria = JourneyCatalogue.volteria
    private val world = JourneyCatalogue.world1
    private val json = Json { encodeDefaults = true; ignoreUnknownKeys = true }

    @Test fun volteriaIsRegisteredWithItsEraAndFiveActsOfTheSameShapeAsTheFirstWorld() {
        assertEquals("volteria", JourneyCatalogue.VOLTERIA_ID)
        assertEquals(volteria, JourneyCatalogue.definition("volteria"))
        assertEquals(EraCatalogue.FUTURO_VOLTERIA, volteria.eraId)
        assertTrue(volteria.acts.indices.all { volteria.eraIdOf(it) == EraCatalogue.FUTURO_VOLTERIA })
        assertEquals(5, volteria.acts.size)
        assertEquals(world.acts.size, volteria.acts.size)
        assertEquals(listOf("volteria_estacao", "volteria_avenida_neon", "volteria_oficina_maia", "volteria_torre_transmissao", "volteria_coracao_rede"),
            volteria.acts.map { it.sceneId })
        // Cada ato num local do catálogo central (B4.7), na ordem do códex.
        assertEquals(listOf(SiteCatalogue.VILA, SiteCatalogue.PONTE_BRASAS, SiteCatalogue.OFICINA_MAIA, SiteCatalogue.RUINAS_SENTINELA, SiteCatalogue.SINO),
            volteria.acts.map { SiteCatalogue.siteOfScene(EraCatalogue.FUTURO_VOLTERIA, it.sceneId)!!.id })
        assertEquals(SiteCatalogue.sites.map { it.id }, volteria.acts.map { SiteCatalogue.siteOfScene(EraCatalogue.FUTURO_VOLTERIA, it.sceneId)!!.id })
        assertNull("a Oficina de Maia é só de Voltéria", SiteCatalogue.site(SiteCatalogue.OFICINA_MAIA)!!.inEra(EraCatalogue.PRESENTE))
        for (site in SiteCatalogue.sites) assertTrue(site.id, site.anchorPt.isNotBlank())
        // Todo inimigo de Voltéria é pele; nenhuma luta de Voltéria usa um inimigo de Solvarra.
        val enemies = volteria.acts.flatMap { a -> a.options.flatMap { o -> o.consequences + (o.prova?.let { it.onSuccess + it.onFailure + it.onRelic } ?: emptyList()) } }
            .filterIsInstance<JourneyConsequence.Combat>().flatMap { it.enemies }.toSet()
        assertEquals(setOf(EnemyKind.DRONE_VARREDURA, EnemyKind.SEGURANCA_CROMADO, EnemyKind.EXECUTOR_CROMO, EnemyKind.AURORA_PERPETUA), enemies)
        assertTrue(enemies.all { EnemySkinCatalogue.isSkin(it) })
        // As Provas: as mesmas regras, outros layouts e outra pele.
        val circuit = volteria.act(1).options.single { it.prova != null }.prova!!
        assertEquals(PuzzleKind.PANTANO, circuit.kind)
        assertEquals(PuzzleCatalogue.circuitLayouts.map { it.id }, circuit.layoutPool)
        assertEquals("Prova do Circuito", circuit.skin!!.titlePt)
        val antennas = volteria.act(3).options.single { it.prova != null }
        assertTrue(antennas.requiresProvas)
        assertEquals(PuzzleKind.SELOS, antennas.prova!!.kind)
        assertEquals(PuzzleCatalogue.antennaLayouts.map { it.id }, antennas.prova!!.layoutPool)
        assertEquals("Prova das Antenas", antennas.prova!!.skin!!.titlePt)
        // As Provas do Presente seguem sorteando entre os mesmos layouts de antes.
        assertEquals(PuzzleCatalogue.layoutIds(PuzzleKind.PANTANO), world.act(1).options.single { it.prova != null }.prova!!.layoutPool)
        assertEquals(PuzzleCatalogue.layoutIds(PuzzleKind.SELOS), world.act(3).options.single { it.prova != null }.prova!!.layoutPool)
    }

    @Test fun volteriaWritesNoPivotOfThePresente() {
        for (act in volteria.acts) for (o in act.options) {
            val all = o.consequences + (o.prova?.let { it.onSuccess + it.onFailure + it.onRelic } ?: emptyList())
            assertTrue(o.optionId, all.none { it is JourneyConsequence.SetPivot })
        }
        val r = JourneyPlaytestHarness.runJourney(3L, Scenario(Profile.BOT to Profile.BOT, GameMode.SOLO_BOT), definition = volteria, provas = true,
            config = RulesetCatalogue.localJourneyRuleset)
        assertTrue(r.completed)
        assertTrue(ChronicleRules.confirmedPivots(r.finalAdventure).isEmpty())
    }

    private fun create(seed: Long, provas: Boolean, mode: GameMode = GameMode.SOLO_BOT): AdventureState =
        AdventureEngine.createNewJourney("vj_$seed", "vs_$seed", seed, mode, HeroId.RHEN, volteria, RulesetCatalogue.localJourneyRuleset, provasEnabled = provas)

    private var cmd = 0
    private fun cid() = "vjc_${cmd++}"

    /** Commits [optionId] and plays the act to its end (loans: first; deck: confirm; fight: won by state surgery; blessing: first). */
    private fun playAct(start: AdventureState, optionId: String, puzzleSuccess: Boolean = true): AdventureState {
        val act = start.journey!!.actIndex
        var a = AdventureEngine.commitChoice(start, optionId, cid())
        assertEquals("opção recusada: $optionId", optionId, a.journey!!.choices.last().optionId)
        var guard = 0
        while (a.journey!!.actIndex == act && a.journey!!.phase != JourneyPhase.FINISHED && guard++ < 80) {
            val j = a.journey!!
            a = when (j.phase) {
                JourneyPhase.PUZZLE -> {
                    val hint = JourneyDirector.currentPuzzle(a, HeroId.ILSA)?.hint
                    if (!puzzleSuccess) JourneyDirector.puzzleFinish(a, giveUp = true, commandId = cid())
                    else when (hint?.action) {
                        br.com.ressonancia.core.puzzle.PuzzleHintAction.MOVE -> JourneyDirector.puzzleMove(a, hint.move!!, cid())
                        br.com.ressonancia.core.puzzle.PuzzleHintAction.FINISH -> JourneyDirector.puzzleFinish(a, giveUp = false, commandId = cid())
                        else -> JourneyDirector.puzzleFinish(a, giveUp = true, commandId = cid())
                    }
                }
                JourneyPhase.LOAN_PICK -> AdventureEngine.commitChoice(a, JourneyDirector.LOAN_PREFIX + j.pendingLoanCandidates.first().code, cid())
                JourneyPhase.MERCHANT -> AdventureEngine.commitChoice(a, JourneyDirector.OPT_MERCHANT_DONE, cid())
                JourneyPhase.DECK -> AdventureEngine.commitChoice(a, JourneyDirector.OPT_DECK_CONFIRM, cid())
                JourneyPhase.COMBAT -> AdventureEngine.confirmCombatVictoryAndAdvance(a.copy(activeCombat = a.activeCombat!!.copy(phase = CombatPhase.VICTORY)), cid())
                JourneyPhase.PERK_PICK -> AdventureEngine.commitChoice(a, JourneyDirector.PERK_PREFIX + j.pendingPerkOffer.first().code, cid())
                JourneyPhase.POST_FIGHT_LOAN_PICK -> AdventureEngine.commitChoice(a, JourneyDirector.POST_LOAN_PREFIX + j.pendingPostFightLoans.first().candidates.first().code, cid())
                JourneyPhase.SCENE, JourneyPhase.FINISHED -> error("sem passo automático em ${j.phase}")
            }
        }
        return a
    }

    private fun toAct5(seed: Long, path: List<String>, provas: Boolean, puzzleSuccess: Boolean = true): AdventureState =
        path.fold(create(seed, provas)) { a, o -> playAct(a, o, puzzleSuccess) }.also { assertEquals(4, it.journey!!.actIndex) }

    private fun auroraCharge(a: AdventureState): Int {
        var x = AdventureEngine.commitChoice(a, "opt_v5_aurora", cid())
        x = AdventureEngine.commitChoice(x, JourneyDirector.OPT_DECK_CONFIRM, cid())
        val aurora = x.activeCombat!!.enemies.single()
        assertEquals(EnemyKind.AURORA_PERPETUA, aurora.kind)
        assertEquals(JourneyBalance.kaelLevel5.maxHp, aurora.maxHp)
        assertEquals("a luta da Aurora tem Rede", 0, x.activeCombat!!.gridMeter)
        assertEquals(EraCatalogue.overloadVariantIdOf(EraCatalogue.FUTURO_VOLTERIA), x.activeCombat!!.modifiers!!.overloadVariantId)
        return aurora.charge
    }

    @Test fun theAuroraStartsWithOneLessCargaByTheSameConsequenceAsKael() {
        val base = JourneyBalance.KAEL_BASE_OPENING_CHARGE
        assertEquals(base, auroraCharge(toAct5(1L, listOf("opt_v1_mercado", "opt_v2_bonde", "opt_v3_descansar", "opt_v4_executor"), provas = false)))
        assertEquals(base - 1, auroraCharge(toAct5(2L, listOf("opt_v1_sinal", "opt_v2_bonde", "opt_v3_descansar", "opt_v4_executor"), provas = false)))
        // Antenas sintonizadas: −1 (a consequência dos Selos); com o sinal da Lasca, −2 (preso em 0).
        val tuned = toAct5(3L, listOf("opt_v1_mercado", "opt_v2_circuito", "opt_v3_ponte", "opt_v4_antenas"), provas = true)
        assertTrue(tuned.journey!!.provaResults.any { it.outcome == PuzzleOutcome.SEALS_ALIGNED && it.layoutId.startsWith("antenas_") })
        assertEquals(base - 1, auroraCharge(tuned))
        assertEquals(0, auroraCharge(toAct5(4L, listOf("opt_v1_sinal", "opt_v2_bonde", "opt_v3_mercado", "opt_v4_antenas"), provas = true)))
        // Antenas falhadas: o Executor desperta (a luta de elite), sem mexer na Carga.
        val failed = playAct(toAct4(5L, listOf("opt_v1_mercado", "opt_v2_bonde", "opt_v3_descansar"), provas = true), "opt_v4_antenas", puzzleSuccess = false)
        assertTrue(failed.journey!!.rewardEvents.any { it.victoryId.endsWith(":act4:executor") })
    }

    private fun toAct4(seed: Long, path3: List<String>, provas: Boolean): AdventureState =
        path3.fold(create(seed, provas)) { a, o -> playAct(a, o) }.also { assertEquals(3, it.journey!!.actIndex) }

    @Test fun theTextsOfVolteriaNameItsOwnBossAndPromiseNoDiamantes() {
        val a = toAct5(6L, listOf("opt_v1_sinal", "opt_v2_bonde", "opt_v3_descansar", "opt_v4_executor"), provas = true)
        val scene = AdventureEngine.currentValidatedScene(a)
        assertTrue(scene.narrativeTextPt, scene.narrativeTextPt.endsWith(" Aurora abre o combate com Carga ${JourneyBalance.KAEL_BASE_OPENING_CHARGE - 1}."))
        assertEquals(" Aurora abre o combate com Carga ${JourneyBalance.KAEL_BASE_OPENING_CHARGE - 1}.", JourneyDirector.openingChargeLinePt(a))
        val boss = scene.options.single().mechanicalConsequencePt
        assertTrue(boss, boss.startsWith("Encontro contra Aurora Perpétua, a Mente da Rede (${JourneyBalance.kaelLevel5.maxHp} de Vida; Fase 2 aos ${JourneyBalance.kaelLevel5.maxHp / 2})"))
        assertTrue(boss, boss.contains(JourneyDirector.FIGHT_UNPAID_ERA_PT))
        val first = AdventureEngine.currentValidatedScene(create(7L, provas = true))
        val sinal = first.options.single { it.optionId == "opt_v1_sinal" }.mechanicalConsequencePt
        assertTrue(sinal, sinal.contains("Segurança Cromado (") && sinal.contains("Drone de Varredura ("))
        assertTrue(sinal, sinal.contains("Aurora começa o combate final com 1 de Carga a menos"))
        val mercado = first.options.single { it.optionId == "opt_v1_mercado" }.mechanicalConsequencePt
        assertTrue(mercado, mercado.startsWith("Encontro contra 2 Drones de Varredura ("))
        assertFalse(mercado, mercado.contains("Diamantes pela vitória"))
        // A prévia do Presente continua prometendo os Diamantes do catálogo.
        val presente = AdventureEngine.currentValidatedScene(AdventureEngine.createNewJourney("vp", "vp", 7L, GameMode.SOLO_BOT, HeroId.RHEN, world))
        assertTrue(presente.options.first().mechanicalConsequencePt.contains("Diamantes pela vitória"))
        assertFalse(JourneyDirector.eraPays(a))
        assertTrue(JourneyDirector.eraPays(AdventureEngine.createNewJourney("vp", "vp", 7L, GameMode.SOLO_BOT, HeroId.RHEN, world)))
    }

    /**
     * B4.3: na era sem pagamento, nenhuma prévia de Voltéria cita Diamantes além de "sem Diamantes nesta versão" (nem a Prova das
     * Antenas, cujo "alinhou" no Presente fala dos Diamantes da elite), com qualquer Crônica e com ou sem Provas.
     */
    @Test fun noPreviewOfVolteriaQuotesDiamantesButTheUnpaidLine() {
        fun chronicleOf(vararg facts: Pair<String, String>) =
            facts.fold(br.com.ressonancia.core.chronicle.Chronicle()) { c, (p, o) -> c.record("presente_x", p, o) }
        val cc = br.com.ressonancia.core.chronicle.ChronicleCatalogue
        val chronicles = listOf(
            chronicleOf(),
            chronicleOf(cc.CARAVANA to cc.CARAVANA_SALVA, cc.VILA_DESTINO to cc.VILA_RASTROS),
            chronicleOf(cc.CARAVANA to cc.CARAVANA_PERDIDA, cc.VILA_DESTINO to cc.VILA_PROTEGIDA, cc.SENTINELA to cc.SENTINELA_VENCIDA)
        )
        var antennas = 0
        for (c in chronicles) for (provas in listOf(false, true)) {
            val start = AdventureEngine.createNewJourney("vd", "vd", 9L, GameMode.SOLO_BOT, HeroId.RHEN, volteria,
                RulesetCatalogue.localJourneyRuleset, provasEnabled = provas, chronicle = c)
            for (i in volteria.acts.indices) {
                val at = start.copy(journey = start.journey!!.copy(actIndex = i, level = i + 1))
                for (o in AdventureEngine.currentValidatedScene(at).options) {
                    val text = o.mechanicalConsequencePt
                    val rest = text.replace(JourneyDirector.BONUS_UNPAID_ERA_PT, "").replace(JourneyDirector.FIGHT_UNPAID_ERA_PT, "")
                    assertFalse("${o.optionId}: $text", rest.contains("Diamante"))
                    if (o.optionId == "opt_v4_antenas") {
                        antennas++
                        assertTrue(text, text.contains(" · ${JourneyDirector.SEALS_ALIGNED_UNPAID_ERA_PT} · "))
                        assertFalse(text, text.contains(JourneyDirector.SEALS_ALIGNED_PAID_ERA_PT))
                    }
                }
            }
        }
        assertEquals("a Prova das Antenas só aparece com Provas", chronicles.size, antennas)
        // O Presente continua dizendo que os selos alinhados abrem mão dos Diamantes da elite.
        val presente = AdventureEngine.createNewJourney("pd", "pd", 9L, GameMode.SOLO_BOT, HeroId.RHEN, world, RulesetCatalogue.localJourneyRuleset, provasEnabled = true)
        val act4 = presente.copy(journey = presente.journey!!.copy(actIndex = 3, level = 4))
        val seals = AdventureEngine.currentValidatedScene(act4).options.single { it.optionId == "opt_j4_selos" }.mechanicalConsequencePt
        assertTrue(seals, seals.contains(" · ${JourneyDirector.SEALS_ALIGNED_PAID_ERA_PT} · "))
    }

    private val forbidden = listOf("Kael", "Sentinela", "Eco-Lobo", "Pântano", "Portão de Cinzas", "Diamantes pela vitória")

    /** Every text the director and the Prova screen show in Voltéria (the partner's hint lines are the Presente's until Passo 4). */
    private fun textsOf(a: AdventureState): List<String> {
        val scene = AdventureEngine.currentValidatedScene(a)
        val puzzle = JourneyDirector.currentPuzzle(a, withHint = false)
        return listOf(scene.titlePt, scene.narrativeTextPt, a.resumeSummaryTextPt) +
            scene.options.flatMap { listOf(it.labelPt, it.narrativeDescriptionPt, it.mechanicalConsequencePt) } +
            listOfNotNull(puzzle?.titlePt, puzzle?.rulesPt, puzzle?.finishLabelPt, puzzle?.giveUpLabelPt, puzzle?.giveUpConsequencePt)
    }

    @Test fun fullVolteriaJourneysWithBotPairsRunWithoutInvariantViolations() {
        val runs = mutableListOf<String>()
        var overloadTurns = 0
        var circuit = 0; var antennas = 0
        for (mode in listOf(GameMode.SOLO_BOT, GameMode.LOCAL_DUO)) for (provas in listOf(false, true)) for (seed in 1L..4L) {
            val sc = Scenario(Profile.BOT to Profile.BOT, mode, DeckPolicy.DEFAULT, OwnedPolicy.BASE)
            val texts = mutableListOf<String>()
            val r = JourneyPlaytestHarness.runJourney(
                seed, sc, definition = volteria, provas = provas, config = RulesetCatalogue.localJourneyRuleset, roundTrip = seed == 1L,
                hook = { adv -> texts += textsOf(adv) },
                onTurn = { _, _, _, _, ev -> overloadTurns += ev.count { it is CombatDomainEvent.OverloadStarted } }
            )
            val label = "${mode.name}/provas=$provas#$seed"
            assertTrue("$label: ${r.violations.take(3)}", r.violations.isEmpty())
            assertTrue(label, r.completed)
            val j = r.finalAdventure.journey!!
            assertEquals(label, "volteria", j.definitionId)
            assertTrue(label, j.rewardEvents.any { it.victoryId.endsWith(":act5:aurora") })
            for (p in j.provaResults) {
                if (p.kind == PuzzleKind.PANTANO) { assertTrue(label, p.layoutId.startsWith("circuito_")); circuit++ }
                else { assertTrue(label, p.layoutId.startsWith("antenas_")); antennas++ }
            }
            if (!provas) assertTrue(label, j.provaResults.isEmpty())
            val end = AdventureEngine.currentValidatedScene(r.finalAdventure)
            assertEquals(label, "Amanhecer no Coração da Rede", end.titlePt)
            texts += textsOf(r.finalAdventure)
            for (t in texts) for (word in forbidden) assertFalse("$label: \"$word\" em \"$t\"", t.contains(word))
            // Retoma de um save com o catálogo recém-carregado: a definição vem do registro pelo id.
            val reloaded = json.decodeFromString(AdventureState.serializer(), json.encodeToString(AdventureState.serializer(), r.finalAdventure))
            assertEquals(label, volteria, JourneyDirector.definitionOf(reloaded))
            runs += "$label:${r.digest.take(8)}"
        }
        assertTrue("houve Sobrecarga nas lutas", overloadTurns > 0)
        assertTrue("a Prova do Circuito foi jogada", circuit > 0)
        assertTrue("a Prova das Antenas foi jogada", antennas > 0)
        // Determinismo: a mesma jornada dá o mesmo resultado.
        val sc = Scenario(Profile.BOT to Profile.BOT, GameMode.LOCAL_DUO)
        val once = JourneyPlaytestHarness.runJourney(2L, sc, definition = volteria, provas = true, config = RulesetCatalogue.localJourneyRuleset)
        val twice = JourneyPlaytestHarness.runJourney(2L, sc, definition = volteria, provas = true, config = RulesetCatalogue.localJourneyRuleset)
        assertEquals(once.digest, twice.digest)
        println("voltéria bot+bot: $runs; turnos de Sobrecarga=$overloadTurns; circuito=$circuit antenas=$antennas")
    }

    @Test fun theFightsOfVolteriaRunWithTheEraRuleAndThePresentesDoNot() {
        assertNotNull(playAct(create(8L, provas = false), "opt_v1_mercado").journey)
        var x = AdventureEngine.commitChoice(create(9L, provas = false), "opt_v1_mercado", cid())
        x = AdventureEngine.commitChoice(x, JourneyDirector.OPT_DECK_CONFIRM, cid())
        val combat = x.activeCombat!!
        assertEquals(0, combat.gridMeter)
        assertEquals(listOf(EnemyKind.DRONE_VARREDURA, EnemyKind.DRONE_VARREDURA), combat.enemies.map { it.kind })
        assertEquals(JourneyBalance.enemyScale(1).ecoLoboMaxHp, combat.enemies.first().maxHp)
        var p = AdventureEngine.commitChoice(AdventureEngine.createNewJourney("vp2", "vp2", 9L, GameMode.SOLO_BOT, HeroId.RHEN, world), "opt_j1_vila", cid())
        p = AdventureEngine.commitChoice(p, JourneyDirector.OPT_DECK_CONFIRM, cid())
        assertNull(p.activeCombat!!.gridMeter)
        assertNull(p.activeCombat!!.modifiers!!.overloadVariantId)
    }
}
