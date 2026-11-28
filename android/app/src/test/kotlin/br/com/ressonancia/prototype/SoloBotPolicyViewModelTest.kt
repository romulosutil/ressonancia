package br.com.ressonancia.prototype

import br.com.ressonancia.core.adventure.AdventureEngine
import br.com.ressonancia.core.adventure.JourneyDirector
import br.com.ressonancia.core.bot.BotPlanner
import br.com.ressonancia.core.bot.BotPolicies
import br.com.ressonancia.core.bot.BotPolicyId
import br.com.ressonancia.core.bot.utility.BotDecisionTrace
import br.com.ressonancia.core.content.BotUtilityCatalogue
import br.com.ressonancia.core.content.JourneyCatalogue
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.replay.PlaytestReport
import br.com.ressonancia.core.replay.TelemetryRecorder
import br.com.ressonancia.prototype.export.ReportExporter
import br.com.ressonancia.prototype.persistence.CollectionRepository
import br.com.ressonancia.prototype.persistence.SaveLoadOutcome
import br.com.ressonancia.prototype.persistence.SaveRepository
import br.com.ressonancia.prototype.persistence.SaveSnapshot
import br.com.ressonancia.prototype.ui.RessonanciaViewModel
import br.com.ressonancia.prototype.ui.withBotDecisions
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/**
 * 0.6.0 Etapa 8, Passo 3 (B8.9, B8.10, B8.12): no app, o bot do solo planeja com [BotPolicies.SOLO_DEFAULT] (`bridge-8-utilidade`), inclusive
 * o plano do bot Caído e o empréstimo pós-luta; o rastro de cada decisão vai para o relatório (JSON e Markdown, seção "Decisões do bot"),
 * nunca para o plano; e o save da dev.8 relido por um decodificador da dev.7 (`ignoreUnknownKeys`, sem o campo do rastro) continua jogável.
 */
class SoloBotPolicyViewModelTest {
    @get:Rule val folders = TemporaryFolder()

    private val seed = 20261019L
    private val newPolicy = BotPolicies.SOLO_DEFAULT.version
    private val lenient = Json { ignoreUnknownKeys = true }
    private val pretty = Json { prettyPrint = true }

    private fun RessonanciaViewModel.combat() = uiState.value.activeCombat!!
    private fun RessonanciaViewModel.report() = uiState.value.playtestReport!!

    /** Solo clássico na primeira luta, com o humano em [hero]. */
    private fun soloAtFirstFight(dir: File, hero: HeroId = HeroId.RHEN): RessonanciaViewModel =
        RessonanciaViewModel(SaveRepository(dir)).also {
            it.startNewAdventure(GameMode.SOLO_BOT, hero, seed)
            it.selectNarrativeOptionInSoloOrConfirm("opt_rota_vila")
            assertEquals(CombatPhase.PLANNING, it.combat().phase)
        }

    /** Um turno solo: o humano joga o plano do BotPlanner (piloto do herói humano, como nos outros testes) e confirma. */
    private fun playHumanTurn(vm: RessonanciaViewModel) {
        val state = vm.combat()
        val hero = vm.uiState.value.adventure!!.humanHero
        assertTrue(vm.updateActiveHeroPlan { BotPlanner.plan(state, hero).copy(isConfirmed = false) })
        vm.confirmActiveHeroPlan()
        assertNotNull(vm.uiState.value.activeTurnResolutionModal)
    }

    private fun closeTurn(vm: RessonanciaViewModel) {
        vm.dismissTurnResolutionModal()
        while (vm.combat().phase == CombatPhase.AWAITING_EXCESS_DISCARD) {
            val c = vm.combat()
            vm.chooseMandatoryExcessDiscard(c.hero(c.pendingExcessDiscardHero!!).hand.last().primaryPhysicalId)
        }
    }

    // ---------------------------------------------------------------- política e rastro

    @Test fun theSoloBotPlansWithTheNewPolicyAndTheReportListsItsDecisionsInJsonAndMarkdown() {
        val dir = folders.newFolder("trace")
        val vm = soloAtFirstFight(dir)
        playHumanTurn(vm)
        val result = vm.uiState.value.activeTurnResolutionModal!!
        val botPlan = result.presentationStartState!!.planIlsa
        assertEquals(newPolicy, botPlan.botPolicyVersion)
        assertTrue(botPlan.isConfirmed)
        val report = vm.report()
        assertEquals(newPolicy, report.naturalAttempts.flatMap { it.heroTurnLogs }.single { it.heroId == HeroId.ILSA }.botPolicyVersion)
        assertNull(report.naturalAttempts.flatMap { it.heroTurnLogs }.single { it.heroId == HeroId.RHEN }.botPolicyVersion)

        // Há rastro depois de um turno solo: uma linha por ação paga do bot, do turno 1, da política nova.
        val traces = report.botDecisions
        assertTrue("o bot jogou ações pagas neste turno", botPlan.paidActions.any { it.verb != ActionVerb.PASS })
        assertTrue("há rastro após um turno solo", traces.isNotEmpty())
        assertEquals("uma linha por ação feita, nenhuma por PASS", botPlan.paidActions.count { it.verb != ActionVerb.PASS }, traces.size)
        assertTrue(traces.none { it.verb == ActionVerb.PASS })
        assertTrue("U até esta ação em toda linha nova", traces.all { it.prefixUtility != null })
        assertTrue(traces.all { it.heroId == HeroId.ILSA && it.turnNumber == 1 && it.policyVersion == newPolicy })
        assertTrue(traces.all { it.chosenBy == BotDecisionTrace.CHOSEN_BY_UTILITY || it.chosenBy == BotDecisionTrace.CHOSEN_BY_COORDINATION })
        assertEquals("slots distintos, em ordem", traces.map { it.slot }.sorted().distinct(), traces.map { it.slot })
        assertTrue(traces.all { it.slot in 1..RulesetCatalogue.configFor(vm.combat()).paidActionsPerTurn })

        // JSON: o campo existe e volta igual; Markdown: a seção "Decisões do bot", uma linha por decisão.
        val json = ReportExporter.reportJson(report, vm.economyReport())
        assertTrue(json.contains("\"botDecisions\""))
        assertEquals(traces, lenient.decodeFromString(PlaytestReport.serializer(), json).botDecisions)
        val markdown = ReportExporter.reportMarkdown(report, vm.economyReport())
        val title = "## ${TelemetryRecorder.BOT_DECISIONS_SECTION_TITLE_PT}"
        assertEquals("## Decisões do bot", title)
        assertTrue(markdown.contains(title))
        val lines = markdown.substringAfter("$title\n").substringBefore("\n\n").lines().filter { it.isNotBlank() }
        assertEquals(traces.map { "- ${it.linePt()}" }, lines)
        println(lines.joinToString("\n"))

        // Persistido no mesmo save do turno; reabrir não duplica nem perde.
        assertEquals(report, RessonanciaViewModel(SaveRepository(dir)).uiState.value.playtestReport)
        // O rastro nunca vai no plano (fio intocado): o save só o tem no relatório.
        val saveText = File(dir, "ressonancia_save_v1.json").readText(Charsets.UTF_8)
        val root = Json.parseToJsonElement(saveText).jsonObject
        assertFalse(root.getValue("adventure").toString().contains("topConsiderations"))
        assertTrue(root.getValue("playtestReport").jsonObject.containsKey("botDecisions"))

        // O segundo turno acrescenta as suas decisões às do primeiro.
        closeTurn(vm)
        if (vm.combat().phase == CombatPhase.PLANNING) {
            playHumanTurn(vm)
            val after = vm.report().botDecisions
            assertEquals(traces, after.take(traces.size))
            assertTrue(after.drop(traces.size).all { it.turnNumber == 2 })
        }
    }

    @Test fun aFallenBotRecordsTheNewPolicyAndNoDecision() {
        val dir = folders.newFolder("fallen")
        val repo = SaveRepository(dir)
        soloAtFirstFight(dir)
        val snap = (repo.load() as SaveLoadOutcome.Loaded).snapshot
        val combat = snap.adventure.activeCombat!!
        val fixture = snap.copy(adventure = snap.adventure.copy(activeCombat = combat.copy(ilsa = combat.ilsa.copy(hp = 0))), pendingAnimationResult = null)
        assertTrue(repo.saveAtomic(fixture).isSuccess)
        val vm = RessonanciaViewModel(SaveRepository(dir))
        vm.continueSavedAdventure()
        assertTrue(vm.combat().ilsa.isFallen)
        playHumanTurn(vm)
        val plan = vm.uiState.value.activeTurnResolutionModal!!.presentationStartState!!.planIlsa
        assertEquals(HeroTurnPlan(heroId = HeroId.ILSA, isConfirmed = true, botPolicyVersion = newPolicy), plan)
        assertTrue(vm.report().botDecisions.isEmpty())
    }

    @Test fun aFallenHumanPassesTheTurnAndTheBotStillPlansWithTheNewPolicyAndTrace() {
        val dir = folders.newFolder("human_fallen")
        val repo = SaveRepository(dir)
        soloAtFirstFight(dir)
        val snap = (repo.load() as SaveLoadOutcome.Loaded).snapshot
        val combat = snap.adventure.activeCombat!!
        val fixture = snap.copy(adventure = snap.adventure.copy(activeCombat = combat.copy(rhen = combat.rhen.copy(hp = 0))), pendingAnimationResult = null)
        assertTrue(repo.saveAtomic(fixture).isSuccess)
        val vm = RessonanciaViewModel(SaveRepository(dir))
        vm.continueSavedAdventure()
        vm.passTurnWhenHumanFallenInSolo()
        val plan = vm.uiState.value.activeTurnResolutionModal!!.presentationStartState!!.planIlsa
        assertEquals(newPolicy, plan.botPolicyVersion)
        val traces = vm.report().botDecisions
        // Uma linha por ação feita (PASS não tem rastro, B8.12 Implementação 04/11).
        assertEquals(plan.paidActions.count { it.verb != ActionVerb.PASS }, traces.size)
        assertTrue(traces.all { it.heroId == HeroId.ILSA && it.turnNumber == 1 })
    }

    // ---------------------------------------------------------------- limite do rastro no save (B8.12, Implementação 04/11)

    private fun fakeTrace(i: Int) = BotDecisionTrace(turnNumber = 0, heroId = HeroId.ILSA, slot = 1 + i % 3,
        chosenBy = BotDecisionTrace.CHOSEN_BY_UTILITY, verb = ActionVerb.PLAY, originPhysicalCardId = "antiga_$i", utility = i.toLong(),
        topConsiderations = emptyList())

    @Test fun theReportKeepsOnlyTheMostRecentTraceLines() {
        val max = BotUtilityCatalogue.TRACE_MAX_ENTRIES
        assertEquals(300, max)
        val empty = PlaytestReport(sessionId = "s", adventureId = "a", adventureSeed = 1L, mode = GameMode.SOLO_BOT, humanHero = HeroId.RHEN)
        assertSame("sem rastro novo, o relatório não muda", empty, empty.withBotDecisions(emptyList()))
        val old = List(max - 1) { fakeTrace(it) }
        val fresh = List(3) { fakeTrace(1_000 + it) }
        val capped = empty.copy(botDecisions = old).withBotDecisions(fresh)
        assertEquals(max, capped.botDecisions.size)
        assertEquals("as mais recentes ficam, as mais antigas saem", (old + fresh).takeLast(max), capped.botDecisions)
        assertEquals(fresh, capped.botDecisions.takeLast(3))
        assertEquals(old.drop(2), capped.botDecisions.take(max - 3))
        val small = empty.copy(botDecisions = old.take(5)).withBotDecisions(fresh)
        assertEquals("abaixo do limite, só acrescenta", old.take(5) + fresh, small.botDecisions)
    }

    @Test fun aSoloTurnOnASaveAtTheLimitDropsTheOldestTraceLines() {
        val dir = folders.newFolder("trace_limit")
        val repo = SaveRepository(dir)
        soloAtFirstFight(dir)
        val snap = (repo.load() as SaveLoadOutcome.Loaded).snapshot
        val max = BotUtilityCatalogue.TRACE_MAX_ENTRIES
        val old = List(max) { fakeTrace(it) }
        assertTrue(repo.saveAtomic(snap.copy(playtestReport = snap.playtestReport!!.copy(botDecisions = old), pendingAnimationResult = null)).isSuccess)
        val vm = RessonanciaViewModel(SaveRepository(dir))
        vm.continueSavedAdventure()
        playHumanTurn(vm)
        val traces = vm.report().botDecisions
        val fresh = traces.filter { it.turnNumber == 1 }
        assertTrue("o turno gerou rastro", fresh.isNotEmpty())
        assertEquals(max, traces.size)
        assertEquals(old.drop(fresh.size), traces.take(max - fresh.size))
        assertEquals(fresh, traces.takeLast(fresh.size))
        // Gravado assim no save: reabrir lê o mesmo relatório, já cortado.
        assertEquals(vm.report(), RessonanciaViewModel(SaveRepository(dir)).uiState.value.playtestReport)
    }

    // ---------------------------------------------------------------- save da dev.8 lido pela dev.7

    @Test fun aDev8SaveReadByADev7DecoderStaysPlayable() {
        val dir = folders.newFolder("dev7")
        val vm = soloAtFirstFight(dir)
        playHumanTurn(vm)
        closeTurn(vm)
        assertEquals(CombatPhase.PLANNING, vm.combat().phase)
        val dev8Report = vm.report()
        assertTrue(dev8Report.botDecisions.isNotEmpty())
        val saveFile = File(dir, "ressonancia_save_v1.json")
        val dev8Text = saveFile.readText(Charsets.UTF_8)
        assertTrue(dev8Text.contains("\"botDecisions\""))
        assertTrue(dev8Text.contains("\"$newPolicy\""))

        // A dev.7 lê com ignoreUnknownKeys: o único campo novo da dev.8 é o rastro do relatório (o plano e o estado não mudaram de forma).
        // Ao regravar, ela o descarta; a versão da política é só uma string, que ela guarda como está.
        val root = pretty.parseToJsonElement(dev8Text).jsonObject
        val dev7Report = JsonObject(root.getValue("playtestReport").jsonObject - "botDecisions")
        val dev7Text = pretty.encodeToString(JsonObject.serializer(), JsonObject(root + ("playtestReport" to dev7Report)))
        assertFalse(dev7Text.contains("botDecisions"))
        val readByDev7 = lenient.decodeFromString(SaveSnapshot.serializer(), dev8Text)
        assertEquals(readByDev7, lenient.decodeFromString(SaveSnapshot.serializer(), dev7Text).let {
            it.copy(playtestReport = it.playtestReport!!.copy(botDecisions = dev8Report.botDecisions))
        })
        saveFile.writeText(dev7Text, Charsets.UTF_8)
        File(dir, "ressonancia_latest_report.json").takeIf { it.exists() }?.let { f ->
            val r = pretty.parseToJsonElement(f.readText(Charsets.UTF_8)).jsonObject
            f.writeText(pretty.encodeToString(JsonObject.serializer(), JsonObject(r - "botDecisions")), Charsets.UTF_8)
        }

        // Reaberto, continua jogável: o turno seguinte resolve, grava a versão nova e só o rastro novo.
        val reopened = RessonanciaViewModel(SaveRepository(dir))
        reopened.continueSavedAdventure()
        assertEquals(vm.combat(), reopened.combat())
        assertTrue(reopened.report().botDecisions.isEmpty())
        assertEquals(dev8Report.copy(botDecisions = emptyList()), reopened.report())
        playHumanTurn(reopened)
        val logs = reopened.report().naturalAttempts.flatMap { it.heroTurnLogs }.filter { it.heroId == HeroId.ILSA }
        assertEquals(listOf(newPolicy, newPolicy), logs.map { it.botPolicyVersion })
        assertTrue(reopened.report().botDecisions.all { it.turnNumber == 2 })
    }

    // ---------------------------------------------------------------- empréstimo pós-luta (B8.9)

    private val volteriaRoute = mapOf(0 to "opt_v1_mercado", 1 to "opt_v2_bonde", 2 to "opt_v3_ponte", 3 to "opt_v4_executor", 4 to "opt_v5_aurora")

    /** Voltéria pelo motor até a luta do ato [act] (ganha e não confirmada); as lutas no caminho são ganhas e cada escolha pega a primeira. */
    private fun volteriaFightWon(human: HeroId, act: Int): AdventureState {
        var adv = AdventureEngine.createNewJourney("adv_b89_${human.name}", "sess_b89", 20261103L, GameMode.SOLO_BOT, human, JourneyCatalogue.volteria,
            RulesetCatalogue.localJourneyRuleset, provasEnabled = false)
        var guard = 0
        while (!(adv.journey!!.phase == JourneyPhase.COMBAT && adv.journey!!.actIndex == act) && guard++ < 200) {
            val j = adv.journey!!
            adv = when (j.phase) {
                JourneyPhase.SCENE -> AdventureEngine.commitChoice(adv, volteriaRoute.getValue(j.actIndex), "fx_c$guard")
                JourneyPhase.LOAN_PICK, JourneyPhase.PERK_PICK ->
                    AdventureEngine.commitChoice(adv, AdventureEngine.currentValidatedScene(adv).options.first().optionId, "fx_o$guard")
                JourneyPhase.POST_FIGHT_LOAN_PICK -> JourneyDirector.commitPostFightLoanOption(adv,
                    JourneyDirector.POST_LOAN_PREFIX + JourneyDirector.postFightLoanCandidates(adv).first().code, "fx_p$guard")
                JourneyPhase.MERCHANT -> AdventureEngine.commitChoice(adv, JourneyDirector.OPT_MERCHANT_DONE, "fx_m$guard")
                JourneyPhase.DECK -> JourneyDirector.confirmDeck(adv, "fx_d$guard")
                JourneyPhase.COMBAT -> JourneyDirector.confirmVictory(adv.copy(activeCombat = adv.activeCombat!!.copy(phase = CombatPhase.VICTORY)),
                    "fx_v$guard", RulesetCatalogue.configFor(adv))
                JourneyPhase.PUZZLE, JourneyPhase.FINISHED -> error("fixture: ${j.phase}")
            }
        }
        assertEquals(JourneyPhase.COMBAT, adv.journey!!.phase)
        return adv.copy(activeCombat = adv.activeCombat!!.copy(phase = CombatPhase.VICTORY))
    }

    private fun saveFixture(dir: File, adv: AdventureState) {
        val report = PlaytestReport(rulesetVersion = adv.rulesetVersion, contentVersion = adv.contentVersion, sessionId = adv.sessionId,
            adventureId = adv.adventureId, adventureSeed = adv.seed, mode = adv.mode, humanHero = adv.humanHero)
        assertTrue(SaveRepository(dir).saveAtomic(SaveSnapshot(rulesetVersion = adv.rulesetVersion, contentVersion = adv.contentVersion,
            lastCommitId = "fixture", savedAtEpochMs = 0L, adventure = adv, playtestReport = report)).isSuccess)
    }

    private fun reopened(dir: File) = RessonanciaViewModel(SaveRepository(dir), CollectionRepository(dir)).also { it.continueSavedAdventure() }

    @Test fun theSoloBotsPostFightLoanPickedAtTheVictoryUsesTheNewPolicy() {
        // Humano Ilsa: o bot Rhen escolhe no motor, ao confirmar a vitória (2ª luta: com um empréstimo antes, as políticas divergem).
        val pre = volteriaFightWon(HeroId.ILSA, act = 1)
        assertEquals(1, pre.journey!!.loanedFor(HeroId.RHEN).size)
        fun botLoanWith(policy: BotPolicyId) =
            AdventureEngine.confirmCombatVictoryAndAdvance(pre, "oracle", botPolicy = policy).journey!!.loanedFor(HeroId.RHEN)
        val utility = botLoanWith(BotPolicyId.UTILITY_8)
        val bridge7 = botLoanWith(BotPolicyId.BRIDGE_7)
        assertNotEquals("o cenário distingue as políticas", utility, bridge7)

        val dir = folders.newFolder("loan_victory")
        saveFixture(dir, pre)
        val vm = reopened(dir)
        vm.confirmVictoryAndContinueAdventure()
        assertEquals(utility, vm.uiState.value.adventure!!.journey!!.loanedFor(HeroId.RHEN))
    }

    @Test fun theSoloBotsPostFightLoanPickedAfterTheHumansUsesTheNewPolicy() {
        // Humano Rhen: escolhe primeiro; o bot Ilsa escolhe logo depois, pelo comando do empréstimo do humano.
        val pre = volteriaFightWon(HeroId.RHEN, act = 1)
        assertEquals(1, pre.journey!!.loanedFor(HeroId.ILSA).size)
        val atPick = AdventureEngine.confirmCombatVictoryAndAdvance(pre, "oracle")
        assertEquals(JourneyPhase.POST_FIGHT_LOAN_PICK, atPick.journey!!.phase)
        val humanPick = JourneyDirector.postFightLoanCandidates(atPick).first()
        fun botLoanWith(policy: BotPolicyId) =
            JourneyDirector.commitPostFightLoan(atPick, HeroId.RHEN, humanPick, "oracle_pick", botPolicy = policy).journey!!.loanedFor(HeroId.ILSA)
        val utility = botLoanWith(BotPolicyId.UTILITY_8)
        val bridge7 = botLoanWith(BotPolicyId.BRIDGE_7)
        assertNotEquals("o cenário distingue as políticas", utility, bridge7)

        val dir = folders.newFolder("loan_after_human")
        saveFixture(dir, pre)
        val vm = reopened(dir)
        vm.confirmVictoryAndContinueAdventure()
        assertEquals(JourneyPhase.POST_FIGHT_LOAN_PICK, vm.uiState.value.adventure!!.journey!!.phase)
        vm.confirmPostFightLoan(humanPick)
        assertEquals(utility, vm.uiState.value.adventure!!.journey!!.loanedFor(HeroId.ILSA))
    }
}
