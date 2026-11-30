package br.com.ressonancia.prototype

import br.com.ressonancia.core.adventure.AdventureEngine
import br.com.ressonancia.core.adventure.JourneyDirector
import br.com.ressonancia.core.chronicle.Chronicle
import br.com.ressonancia.core.chronicle.ChronicleCatalogue
import br.com.ressonancia.core.chronicle.EchoCatalogue
import br.com.ressonancia.core.chronicle.EchoRules
import br.com.ressonancia.core.collection.PlayerCollection
import br.com.ressonancia.core.content.AchievementCatalogue
import br.com.ressonancia.core.content.AchievementKind
import br.com.ressonancia.core.content.EraCatalogue
import br.com.ressonancia.core.content.JourneyCatalogue
import br.com.ressonancia.core.content.JourneyDefinition
import br.com.ressonancia.core.content.OverloadCatalogue
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.SiteCatalogue
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.replay.PlaytestReport
import br.com.ressonancia.core.rules.ContextualHelpTopic
import br.com.ressonancia.core.rules.GameEngine
import br.com.ressonancia.prototype.export.ReportExporter
import br.com.ressonancia.prototype.persistence.CollectionProfile
import br.com.ressonancia.prototype.persistence.CollectionRepository
import br.com.ressonancia.prototype.persistence.SaveRepository
import br.com.ressonancia.prototype.persistence.SaveSnapshot
import br.com.ressonancia.prototype.ui.AppScreen
import br.com.ressonancia.prototype.ui.CODEX_NOT_SEEN_PT
import br.com.ressonancia.prototype.ui.CODEX_SEEN_PT
import br.com.ressonancia.prototype.ui.CODEX_SOMETHING_NEW_PT
import br.com.ressonancia.prototype.ui.CombatPresentation
import br.com.ressonancia.prototype.ui.EnemyVisualRegistry
import br.com.ressonancia.prototype.ui.KAEL_SPECIAL_EXAMPLE_PT
import br.com.ressonancia.prototype.ui.OVERLOAD_SEAL_PT
import br.com.ressonancia.prototype.ui.PlaytestRules
import br.com.ressonancia.prototype.ui.RessonanciaUiState
import br.com.ressonancia.prototype.ui.RessonanciaViewModel
import br.com.ressonancia.prototype.ui.SolvarraVisualAssets
import br.com.ressonancia.prototype.ui.SolvarraVisualTheme
import br.com.ressonancia.prototype.ui.VOLTERIA_LOCKED_SETUP_NOTICE_PT
import br.com.ressonancia.prototype.ui.VOLTERIA_PILOT_NO_DIAMONDS_PT
import br.com.ressonancia.prototype.ui.VolteriaBackdrop
import br.com.ressonancia.prototype.ui.VolteriaPalette
import br.com.ressonancia.prototype.ui.VolteriaVisualTheme
import br.com.ressonancia.prototype.ui.codexCellDescriptionPt
import br.com.ressonancia.prototype.ui.codexViewOf
import br.com.ressonancia.prototype.ui.coopSummary
import br.com.ressonancia.prototype.ui.gridMeterDescriptionPt
import br.com.ressonancia.prototype.ui.intentionsHelpPt
import br.com.ressonancia.prototype.ui.journeyEndRewardTextsPt
import br.com.ressonancia.prototype.ui.journeyEraId
import br.com.ressonancia.prototype.ui.journeyNarrationClipId
import br.com.ressonancia.prototype.ui.overloadRuleOf
import br.com.ressonancia.prototype.ui.overloadRulePt
import br.com.ressonancia.prototype.ui.provaResultPt
import br.com.ressonancia.prototype.ui.sealPositionPt
import br.com.ressonancia.prototype.ui.swampCellDescriptionPt
import br.com.ressonancia.prototype.ui.swampStatusPt
import br.com.ressonancia.prototype.ui.SwampPower
import br.com.ressonancia.prototype.ui.victoryRewardTextsPt
import br.com.ressonancia.prototype.ui.worldThemeForEra
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/**
 * Etapa 4, Passo 4 (B4.2, B4.3, B4.6, B4.9, B4.10) no app: o acesso a Voltéria, o começo pela definição (sempre J.2), o "Recomeçar" que
 * refaz Voltéria, a retomada num processo novo, a confirmação de troca (um save só), a Rede e a Sobrecarga na arena, na reprodução e no
 * relatório, "sem Diamantes nesta versão" no lugar do valor, o códex (visto e "há algo novo aqui" conforme a Crônica), as Provas de
 * Voltéria com o próprio vocabulário, a voz só da legenda e o visual de Voltéria sem arte nova.
 */
class VolteriaAppViewModelTest {
    @get:Rule val folders = TemporaryFolder()

    private fun vm(dir: File) = RessonanciaViewModel(SaveRepository(dir), CollectionRepository(dir))

    /** A profile that finished the Presente once (B4.2): the ending key redeemed. */
    private fun unlockedDir(name: String): File = folders.newFolder(name).also {
        assertTrue(CollectionRepository(it).saveAtomic(CollectionProfile(collection = PlayerCollection(
            redeemedAchievementKeys = setOf(AchievementCatalogue.volteriaUnlockKey)))).isSuccess)
    }

    private fun startVolteria(vm: RessonanciaViewModel, seed: Long = 11L, mode: GameMode = GameMode.SOLO_BOT) {
        vm.openJourneySetup(JourneyCatalogue.VOLTERIA_ID)
        assertEquals(AppScreen.MODE_SETUP, vm.uiState.value.currentScreen)
        vm.startSetupJourney(mode, HeroId.RHEN, seed)
    }

    private fun journeyOf(vm: RessonanciaViewModel) = vm.uiState.value.adventure!!.journey!!

    // ---------------------------------------------------------------- acesso e começo pela definição

    @Test fun withoutThePresenteEndingNothingOfVolteriaOpens() {
        val vm = vm(folders.newFolder("fresco"))
        assertFalse(vm.uiState.value.volteriaUnlocked)
        vm.openJourneySetup(JourneyCatalogue.VOLTERIA_ID)
        assertEquals("sem acesso, o pedido de Voltéria abre a preparação do Presente", AppScreen.MODE_SETUP, vm.uiState.value.currentScreen)
        assertEquals(JourneyCatalogue.WORLD1_ID, vm.uiState.value.setupJourneyId)
        assertNull("nada começou", vm.uiState.value.adventure)
        vm.openJourneySetup()
        assertNull(vm.uiState.value.setupNoticePt)
        vm.startSetupJourney(GameMode.SOLO_BOT, HeroId.RHEN, 5L)
        assertEquals(JourneyCatalogue.WORLD1_ID, journeyOf(vm).definitionId)
    }

    /**
     * Item 5: "Regras de teste" desligadas depois de começar Voltéria por elas. "Nova jornada" no fim de Voltéria e "Entrar" na preparação
     * de Voltéria não ficam mudos: caem na preparação do Presente com uma frase; "Entrar" de novo começa o Presente.
     */
    @Test fun turningTheTestRulesOffAfterStartingVolteriaFallsBackToThePresenteSetupWithOneSentence() {
        val vm = vm(folders.newFolder("regras_desligadas"))
        vm.setPlaytestRulesEnabled(true)
        startVolteria(vm)
        assertEquals(JourneyCatalogue.VOLTERIA_ID, journeyOf(vm).definitionId)
        vm.setPlaytestRulesEnabled(false)
        assertFalse(vm.uiState.value.volteriaUnlocked)
        // "Nova jornada" no fim de Voltéria pede a mesma jornada (openJourneySetup(journey.definitionId)).
        vm.openJourneySetup(journeyOf(vm).definitionId)
        assertEquals(AppScreen.MODE_SETUP, vm.uiState.value.currentScreen)
        assertEquals(JourneyCatalogue.WORLD1_ID, vm.uiState.value.setupJourneyId)
        assertEquals(VOLTERIA_LOCKED_SETUP_NOTICE_PT, vm.uiState.value.setupNoticePt)
        assertEquals("Voltéria abre ao concluir a jornada do Presente.", vm.uiState.value.setupNoticePt)
        assertEquals("a Voltéria salva continua lá até começar outra", JourneyCatalogue.VOLTERIA_ID, journeyOf(vm).definitionId)

        // "Entrar" numa preparação de Voltéria aberta antes de desligar a chave.
        val other = vm(folders.newFolder("entrar_sem_acesso"))
        other.setPlaytestRulesEnabled(true)
        other.openJourneySetup(JourneyCatalogue.VOLTERIA_ID)
        assertEquals(JourneyCatalogue.VOLTERIA_ID, other.uiState.value.setupJourneyId)
        assertNull(other.uiState.value.setupNoticePt)
        other.setPlaytestRulesEnabled(false)
        other.startSetupJourney(GameMode.SOLO_BOT, HeroId.RHEN, 8L)
        assertNull("nada começou", other.uiState.value.adventure)
        assertEquals(AppScreen.MODE_SETUP, other.uiState.value.currentScreen)
        assertEquals(JourneyCatalogue.WORLD1_ID, other.uiState.value.setupJourneyId)
        assertEquals(VOLTERIA_LOCKED_SETUP_NOTICE_PT, other.uiState.value.setupNoticePt)
        other.startSetupJourney(GameMode.SOLO_BOT, HeroId.RHEN, 8L)
        assertEquals(JourneyCatalogue.WORLD1_ID, journeyOf(other).definitionId)
        assertEquals(RulesetCatalogue.closedTestJourneyRuleset.rulesetVersion, other.uiState.value.adventure!!.rulesetVersion)
    }

    @Test fun volteriaStartsByItsDefinitionUnderTheLocalJourneyRulesetEvenWithTheTestRules() {
        val vm = vm(folders.newFolder("regras"))
        vm.setPlaytestRulesEnabled(true)
        assertTrue(vm.uiState.value.volteriaUnlocked)
        startVolteria(vm)
        val adv = vm.uiState.value.adventure!!
        assertEquals(JourneyCatalogue.VOLTERIA_ID, adv.journey!!.definitionId)
        assertEquals("Voltéria usa sempre a J.2", RulesetCatalogue.localJourneyRuleset.rulesetVersion, adv.rulesetVersion)
        assertFalse(PlaytestRules.isActive(adv.rulesetVersion))
        assertEquals(EraCatalogue.FUTURO_VOLTERIA, adv.journeyEraId())
        assertEquals(AppScreen.ADVENTURE_SCENE, vm.uiState.value.currentScreen)
        // A mesma chave, no Presente, continua levando à aventura clássica de teste.
        vm.openJourneySetup()
        vm.startSetupJourney(GameMode.SOLO_BOT, HeroId.RHEN, 5L)
        assertNull(vm.uiState.value.adventure!!.journey)
        assertTrue(PlaytestRules.isActive(vm.uiState.value.adventure!!.rulesetVersion))
    }

    @Test fun theProfileThatFinishedThePresenteStartsVolteriaSoloAndInTheDuo() {
        for (mode in GameMode.entries) {
            val vm = vm(unlockedDir("fim_${mode.name}"))
            assertTrue(vm.uiState.value.volteriaUnlocked)
            startVolteria(vm, mode = mode)
            assertEquals(JourneyCatalogue.VOLTERIA_ID, journeyOf(vm).definitionId)
            assertEquals(mode, vm.uiState.value.adventure!!.mode)
            assertEquals("volteria_estacao", JourneyDirector.currentAct(vm.uiState.value.adventure!!).sceneId)
        }
    }

    @Test fun restartRebuildsVolteriaFromTheSavedDefinition() {
        val vm = vm(unlockedDir("recomecar"))
        startVolteria(vm, seed = 21L)
        val first = vm.uiState.value.adventure!!
        vm.selectNarrativeOptionInSoloOrConfirm("opt_v1_mercado")
        vm.restartEntireAdventure()
        val again = vm.uiState.value.adventure!!
        assertEquals(JourneyCatalogue.VOLTERIA_ID, again.journey!!.definitionId)
        assertNotEquals(first.adventureId, again.adventureId)
        assertEquals(first.seed, again.seed)
        assertEquals(0, again.journey!!.actIndex)
        assertTrue(again.journey!!.choices.isEmpty())
        assertEquals(RulesetCatalogue.localJourneyRuleset.rulesetVersion, again.rulesetVersion)
    }

    @Test fun aSavedVolteriaJourneyResumesInANewProcessWithTheCatalogueLoadedAgain() {
        val dir = unlockedDir("retomar")
        val first = vm(dir)
        startVolteria(first)
        first.selectNarrativeOptionInSoloOrConfirm("opt_v1_mercado")
        val saved = first.uiState.value.adventure!!
        // Processo novo: um ViewModel que só lê os arquivos (a definição vem do catálogo registrado no init, pelo id do save).
        val reopened = vm(dir)
        assertTrue(reopened.uiState.value.hasValidSave)
        reopened.continueSavedAdventure()
        val adv = reopened.uiState.value.adventure!!
        assertEquals(saved.adventureId, adv.adventureId)
        assertEquals(JourneyCatalogue.VOLTERIA_ID, adv.journey!!.definitionId)
        assertEquals(saved.journey, adv.journey)
        assertNotNull(AdventureEngine.currentValidatedScene(adv))
        assertSame(VolteriaVisualTheme, worldThemeForEra(adv.journeyEraId()))
    }

    @Test fun startingAJourneyWithAnotherInProgressAsksFirstAndAFinishedOneDoesNot() {
        val vm = vm(unlockedDir("troca"))
        assertFalse("sem save, nada a perder", vm.uiState.value.startReplacesSavedAdventure)
        vm.openJourneySetup()
        vm.startSetupJourney(GameMode.SOLO_BOT, HeroId.RHEN, 3L)
        assertTrue("há uma jornada do Presente em curso: Voltéria pede a confirmação", vm.uiState.value.startReplacesSavedAdventure)
        val finished = vm.uiState.value.adventure!!.let { it.copy(journey = it.journey!!.copy(phase = JourneyPhase.FINISHED)) }
        assertFalse(RessonanciaUiState(hasValidSave = true, adventure = finished).startReplacesSavedAdventure)
    }

    // ---------------------------------------------------------------- arena: Rede e Sobrecarga

    /** Plays the journey of [vm] (route by act) up to the first fight, through the app's own calls. */
    private fun toFirstFight(vm: RessonanciaViewModel, route: Map<Int, String>) {
        var guard = 0
        while (vm.uiState.value.adventure!!.activeCombat == null && guard++ < 20) {
            val adv = vm.uiState.value.adventure!!
            val j = adv.journey!!
            when (j.phase) {
                JourneyPhase.SCENE -> vm.selectNarrativeOptionInSoloOrConfirm(route.getValue(j.actIndex))
                JourneyPhase.LOAN_PICK -> vm.selectNarrativeOptionInSoloOrConfirm(JourneyDirector.LOAN_PREFIX + j.pendingLoanCandidates.first().code)
                JourneyPhase.PERK_PICK -> vm.selectNarrativeOptionInSoloOrConfirm(JourneyDirector.PERK_PREFIX + j.pendingPerkOffer.first().code)
                JourneyPhase.DECK -> vm.confirmJourneyDeck(HeroId.entries.associateWith { JourneyDirector.effectiveDeck(adv, it) })
                else -> fail("etapa inesperada ${j.phase}")
            }
        }
        assertNotNull(vm.uiState.value.adventure!!.activeCombat)
    }

    /** The human passes the turn (the bot plays its hero); an excess discard, if asked, drops the first card. */
    private fun passTurn(vm: RessonanciaViewModel) {
        val combat = vm.uiState.value.activeCombat!!
        if (combat.phase == CombatPhase.AWAITING_EXCESS_DISCARD) {
            vm.chooseMandatoryExcessDiscard(combat.hero(combat.pendingExcessDiscardHero ?: HeroId.RHEN).hand.first().primaryPhysicalId)
        }
        vm.confirmActiveHeroPlan()
        vm.dismissTurnResolutionModal()
        val after = vm.uiState.value.activeCombat!!
        if (after.phase == CombatPhase.AWAITING_EXCESS_DISCARD) {
            vm.chooseMandatoryExcessDiscard(after.hero(after.pendingExcessDiscardHero ?: HeroId.RHEN).hand.first().primaryPhysicalId)
        }
    }

    @Test fun theArenaShowsTheRedeAndTheSobrecargaTurnAndTheReportKeepsThem() {
        val vm = vm(unlockedDir("arena"))
        startVolteria(vm)
        toFirstFight(vm, mapOf(0 to "opt_v1_mercado"))
        val combat = vm.uiState.value.activeCombat!!
        val rules = RulesetCatalogue.configFor(combat)
        val rule = overloadRuleOf(rules)!!
        assertEquals(OverloadCatalogue.REDE_PADRAO, rule.id)
        assertEquals(0, combat.gridMeter)
        assertFalse(combat.overloadThisTurn)
        assertEquals("Rede 0 de ${rule.threshold}. Toque para ver a regra.", gridMeterDescriptionPt(combat, rule))
        var turns = 0
        while (!vm.uiState.value.activeCombat!!.overloadThisTurn && turns++ < 6) passTurn(vm)
        val overloaded = vm.uiState.value.activeCombat!!
        assertEquals(CombatPhase.PLANNING, overloaded.phase)
        assertEquals("o turno que começa com a Rede no limiar é de Sobrecarga", rule.threshold, overloaded.gridMeter)
        assertEquals(rule.threshold!! + 1, overloaded.turnNumber)
        assertTrue(gridMeterDescriptionPt(overloaded, rule).startsWith("$OVERLOAD_SEAL_PT neste turno."))
        // A reprodução do turno que encheu a Rede mostra o evento.
        val last = vm.uiState.value.lastCompletedTurnResult!!
        val frames = CombatPresentation.frames(last)
        val rose = frames.single { it.event is CombatDomainEvent.GridMeterRose }
        assertTrue(rose.isFeatured)
        assertEquals("Rede ${rule.threshold}/${rule.threshold}", rose.title)
        assertEquals("O próximo turno começa em Sobrecarga.", rose.summaryPt)
        // O relatório exportado guarda a Rede de cada turno.
        val attempt = vm.uiState.value.playtestReport!!.naturalAttempts.last()
        assertEquals(rule.threshold, attempt.overloadLogs.size)
        assertTrue(attempt.overloadLogs.last().nextTurnOverload)
        val markdown = ReportExporter.reportMarkdown(vm.uiState.value.playtestReport!!)
        assertTrue(markdown, markdown.contains("Rede e Sobrecarga:"))
        assertTrue(markdown, markdown.contains("próximo em Sobrecarga"))
        // O turno de Sobrecarga em si: o evento de início aparece na reprodução e a Rede volta.
        passTurn(vm)
        val after = vm.uiState.value.lastCompletedTurnResult!!
        val afterFrames = CombatPresentation.frames(after)
        assertTrue(afterFrames.any { it.event is CombatDomainEvent.GridMeterReset && it.isFeatured })
        val report = vm.uiState.value.playtestReport!!.naturalAttempts.last().overloadLogs.last()
        assertTrue(report.overloadTurn)
        assertEquals(0, report.gridMeterAfter)
        assertFalse(vm.uiState.value.activeCombat!!.overloadThisTurn)
    }

    @Test fun theOverloadRuleIsOneSentenceWithTheCatalogueNumbersAndThePresenteHasNoRede() {
        val rule = OverloadCatalogue.variant(OverloadCatalogue.REDE_PADRAO)
        val text = overloadRulePt(rule)
        assertEquals(1, text.count { it == '.' })
        assertTrue(text.contains("${rule.threshold}"))
        assertTrue(text.contains("+${rule.attackBonusPct}%"))
        assertTrue(text.contains("1/${rule.guardLossDivisor}"))
        assertNull("o Presente não tem Rede", overloadRuleOf(RulesetCatalogue.localJourneyRuleset))
        val presente = GameEngine.setupCombat("p", "a1", 1L, listOf(EnemyKind.ECO_LOBO), config = RulesetCatalogue.localJourneyRuleset)
        assertNull(presente.gridMeter)
    }

    @Test fun theHelpOfTheIntentionsNeverQuotesKaelInAFightOfTheAurora() {
        val rules = RulesetCatalogue.localJourneyRuleset
        fun enemiesOf(vararg kinds: EnemyKind) = GameEngine.setupCombat("h", "a1", 1L, kinds.toList(), config = rules).enemies
        val summary = ContextualHelpTopic.INTENCOES.summaryPt(rules)
        assertTrue(summary.contains(KAEL_SPECIAL_EXAMPLE_PT))
        val aurora = intentionsHelpPt(summary, enemiesOf(EnemyKind.AURORA_PERPETUA))
        assertFalse(aurora, aurora.contains("Kael"))
        assertTrue(aurora, aurora.contains("(ex.: Dia Perfeito)"))
        val drones = ContextualHelpTopic.INTENCOES.coopSummary(rules, enemiesOf(EnemyKind.DRONE_VARREDURA, EnemyKind.DRONE_VARREDURA))
        assertFalse(drones, drones.contains("Kael"))
        assertFalse(drones, drones.contains("(ex.:"))
        assertEquals(summary, intentionsHelpPt(summary, enemiesOf(EnemyKind.KAEL)))
    }

    // ---------------------------------------------------------------- resultado: sem Diamantes nesta versão

    private val volteriaRoute = mapOf(0 to "opt_v1_mercado", 1 to "opt_v2_bonde", 2 to "opt_v3_descansar", 3 to "opt_v4_executor", 4 to "opt_v5_aurora")

    /** Engine-only fast forward of [definition] along [route] until [stop] (fights won by state surgery). */
    private fun advance(definition: JourneyDefinition, route: Map<Int, String>, chronicle: Chronicle = Chronicle(), stop: (AdventureState) -> Boolean): AdventureState {
        var adv = AdventureEngine.createNewJourney("adv_p4_${definition.id}", "sess_p4", 20261103L, GameMode.SOLO_BOT, HeroId.RHEN, definition,
            RulesetCatalogue.localJourneyRuleset, provasEnabled = true, chronicle = chronicle)
        var guard = 0
        while (!stop(adv) && guard++ < 200) {
            val j = adv.journey!!
            adv = when (j.phase) {
                JourneyPhase.SCENE -> AdventureEngine.commitChoice(adv, route.getValue(j.actIndex), "fx_c$guard")
                JourneyPhase.LOAN_PICK, JourneyPhase.PERK_PICK, JourneyPhase.POST_FIGHT_LOAN_PICK ->
                    AdventureEngine.commitChoice(adv, AdventureEngine.currentValidatedScene(adv).options.first().optionId, "fx_o$guard")
                JourneyPhase.MERCHANT -> AdventureEngine.commitChoice(adv, JourneyDirector.OPT_MERCHANT_DONE, "fx_m$guard")
                JourneyPhase.DECK -> JourneyDirector.confirmDeck(adv, "fx_d$guard")
                JourneyPhase.COMBAT -> JourneyDirector.confirmVictory(adv.copy(activeCombat = adv.activeCombat!!.copy(phase = CombatPhase.VICTORY)),
                    "fx_v$guard", RulesetCatalogue.configFor(adv))
                JourneyPhase.PUZZLE, JourneyPhase.FINISHED -> error("fixture: ${j.phase}")
            }
        }
        assertTrue("fixture não chegou ao ponto pedido", stop(adv))
        return adv
    }

    private fun saved(dir: File, adv: AdventureState): RessonanciaViewModel {
        val report = PlaytestReport(rulesetVersion = adv.rulesetVersion, contentVersion = adv.contentVersion, sessionId = adv.sessionId,
            adventureId = adv.adventureId, adventureSeed = adv.seed, mode = adv.mode, humanHero = adv.humanHero)
        assertTrue(SaveRepository(dir).saveAtomic(SaveSnapshot(rulesetVersion = adv.rulesetVersion, contentVersion = adv.contentVersion,
            lastCommitId = "fixture", savedAtEpochMs = 0L, adventure = adv, playtestReport = report)).isSuccess)
        return vm(dir).also { it.continueSavedAdventure() }
    }

    @Test fun theResultOfAVolteriaFightAndTheEndSaySemDiamantesNestaVersao() {
        // Ato 2 (o bonde tem bônus do ato): a vitória diz só o piloto, sem "+0" e sem linha de bônus.
        val act2 = advance(JourneyCatalogue.volteria, volteriaRoute) { it.journey!!.actIndex == 1 && it.journey!!.phase == JourneyPhase.COMBAT }
        val won2 = act2.copy(activeCombat = act2.activeCombat!!.copy(phase = CombatPhase.VICTORY))
        val texts = victoryRewardTextsPt(won2, PlayerCollection(), emptyList())!!
        assertEquals(VOLTERIA_PILOT_NO_DIAMONDS_PT, texts.headline)
        assertNull(texts.bonus)
        assertFalse(texts.detail, texts.detail.contains("◆"))
        // O fim da jornada.
        val last = advance(JourneyCatalogue.volteria, volteriaRoute) { it.journey!!.actIndex == 4 && it.journey!!.phase == JourneyPhase.COMBAT }
        val vm = saved(unlockedDir("fim_v"), last.copy(activeCombat = last.activeCombat!!.copy(phase = CombatPhase.VICTORY)))
        vm.confirmVictoryAndContinueAdventure()
        val end = vm.uiState.value.adventure!!
        assertEquals(JourneyPhase.FINISHED, end.journey!!.phase)
        val endTexts = journeyEndRewardTextsPt(end, vm.uiState.value.collection, vm.uiState.value.diamondLedger)
        assertEquals(VOLTERIA_PILOT_NO_DIAMONDS_PT, endTexts.headline)
        assertTrue(endTexts.pilot)
        assertNull(endTexts.ending)
        assertNull(endTexts.known)
        // Contraste: o Presente continua dizendo o valor.
        val presente = advance(JourneyCatalogue.world1, mapOf(0 to "opt_j1_vila")) { it.journey!!.phase == JourneyPhase.COMBAT }
        val presenteTexts = victoryRewardTextsPt(presente.copy(activeCombat = presente.activeCombat!!.copy(phase = CombatPhase.VICTORY)), PlayerCollection(), emptyList())!!
        assertTrue(presenteTexts.headline, presenteTexts.headline.contains("◆"))
        assertNotEquals(VOLTERIA_PILOT_NO_DIAMONDS_PT, presenteTexts.headline)
    }

    // ---------------------------------------------------------------- códex

    private fun chronicleOf(vararg facts: Pair<String, String>): Chronicle =
        facts.fold(Chronicle()) { c, (pivot, outcome) -> c.record("presente_anterior", pivot, outcome) }

    private val volteriaVilaKeys = AchievementCatalogue.volteria.filter { it.siteId == SiteCatalogue.VILA }.map { it.key }

    @Test fun theCodexShowsOnlyThePresenteToWhoDoesNotHaveVolteria() {
        val view = codexViewOf(PlayerCollection(), emptyList(), Chronicle(), volteriaUnlocked = false)
        assertEquals(listOf(EraCatalogue.PRESENTE), view.eraIds)
        assertEquals(SiteCatalogue.sites.map { it.id }, view.rows.map { it.siteId })
        val vila = view.rows.first { it.siteId == SiteCatalogue.VILA }.cells.single()!!
        assertEquals("Vila de Solvarra", vila.namePt)
        assertFalse(vila.seen)
        assertFalse("luta ainda não feita não é \"algo novo\": só variante aberta pela Crônica", vila.somethingNew)
        assertNull("a Oficina de Maia não existe no Presente", view.rows.first { it.siteId == SiteCatalogue.OFICINA_MAIA }.cells.single())
        assertEquals(3, view.pivots.size)
    }

    @Test fun theCodexMarksSeenAndSomethingNewAsTheChronicleChanges() {
        val protegida = chronicleOf(ChronicleCatalogue.VILA_DESTINO to ChronicleCatalogue.VILA_PROTEGIDA)
        val praca = EchoRules.sceneKeyOf(EchoCatalogue.echo(EchoCatalogue.E3_PRACA_ESTATUA)!!)
        val rota = EchoRules.sceneKeyOf(EchoCatalogue.echo(EchoCatalogue.E4_ROTA_MANUTENCAO)!!)
        val fights = volteriaVilaKeys.filter { it != praca && it != rota }
        fun vila(seen: List<String>, c: Chronicle) =
            codexViewOf(PlayerCollection(), seen, c, volteriaUnlocked = true).rows.first { it.siteId == SiteCatalogue.VILA }.cells[1]!!
        // Tudo visto menos a praça: com a vila protegida na Crônica, há algo novo (a praça), sem dizer o quê.
        val beforeSquare = vila(fights, protegida)
        assertEquals("Distrito Velho", beforeSquare.namePt)
        assertTrue(beforeSquare.seen)
        assertTrue(beforeSquare.somethingNew)
        // Visto a praça: nada novo com essa Crônica.
        assertFalse(vila(fights + praca, protegida).somethingNew)
        // A Crônica mudou para os rastros: a rota de manutenção ainda não foi vista.
        val rastros = chronicleOf(ChronicleCatalogue.VILA_DESTINO to ChronicleCatalogue.VILA_RASTROS)
        assertTrue(vila(fights + praca, rastros).somethingNew)
        assertFalse(vila(fights + praca + rota, rastros).somethingNew)
        // Sem pivô decidido, só a variante padrão: as lutas vistas bastam.
        assertFalse(vila(fights, Chronicle()).somethingNew)
        // O final de Voltéria visto: a Oficina de Maia (sem luta própria) também foi vista.
        val ending = AchievementCatalogue.volteria.single { it.kind == AchievementKind.ENDING }.key
        val oficina = codexViewOf(PlayerCollection(), listOf(ending), Chronicle(), true).rows.first { it.siteId == SiteCatalogue.OFICINA_MAIA }
        assertNull(oficina.cells[0])
        assertTrue(oficina.cells[1]!!.seen)
        // Sem jargão na tela.
        val words = codexCellDescriptionPt(beforeSquare)
        assertEquals("Distrito Velho, Voltéria: $CODEX_SEEN_PT. ${CODEX_SOMETHING_NEW_PT.replaceFirstChar { it.uppercase() }}.", words)
        for (jargon in listOf("ach", "chave", "eco", "snapshot")) assertFalse(words, words.lowercase().contains(jargon))
        assertTrue(codexCellDescriptionPt(vila(emptyList(), Chronicle()).copy(seen = false)).contains(CODEX_NOT_SEEN_PT))
    }

    @Test fun theCodexReadsWhatTheViewModelRecordedAtTheConfirmedTransition() {
        val dir = unlockedDir("codex_vm")
        assertTrue(CollectionRepository(dir).saveAtomic(CollectionProfile(
            collection = PlayerCollection(redeemedAchievementKeys = setOf(AchievementCatalogue.volteriaUnlockKey)),
            chronicle = chronicleOf(ChronicleCatalogue.VILA_DESTINO to ChronicleCatalogue.VILA_PROTEGIDA))).isSuccess)
        val vm = vm(dir)
        startVolteria(vm)
        fun vila() = vm.uiState.value.let { codexViewOf(it.collection, it.codexSeen, it.chronicle, it.volteriaUnlocked) }
            .rows.first { it.siteId == SiteCatalogue.VILA }.cells[1]!!
        assertFalse(vila().seen)
        assertTrue(vila().somethingNew)
        vm.selectNarrativeOptionInSoloOrConfirm("opt_v1_mercado")
        assertTrue("a praça com a estátua foi vista ao confirmar", vila().seen)
        assertFalse("a praça já foi vista; luta não feita não acende", vila().somethingNew)
    }

    /** Item 4: num perfil novo nada brilha; só a variante de eco que a Crônica atual abre e o perfil ainda não viu. */
    @Test fun somethingNewLightsOnlyEchoVariantsOfTheCurrentChronicleNotYetSeen() {
        fun lit(view: br.com.ressonancia.prototype.ui.CodexView) =
            view.rows.flatMap { r -> r.cells.filterNotNull().filter { it.somethingNew }.map { "${it.siteId}:${it.eraId}" } }
        assertEquals("perfil novo, Crônica vazia: nada brilha", emptyList<String>(), lit(codexViewOf(PlayerCollection(), emptyList(), Chronicle(), true)))
        assertEquals(emptyList<String>(), lit(codexViewOf(PlayerCollection(), emptyList(), Chronicle(), false)))
        // Caravana salva: só a Avenida de Neon (a Feira da Caravana), com o bonde ainda não feito.
        val salva = chronicleOf(ChronicleCatalogue.CARAVANA to ChronicleCatalogue.CARAVANA_SALVA)
        assertEquals(listOf("${SiteCatalogue.PONTE_BRASAS}:${EraCatalogue.FUTURO_VOLTERIA}"), lit(codexViewOf(PlayerCollection(), emptyList(), salva, true)))
        val feira = EchoRules.sceneKeyOf(EchoCatalogue.echo(EchoCatalogue.E1_MERCADO_SUSPENSO)!!)
        assertEquals("vista a Feira, nada novo (o bonde é a rota padrão)", emptyList<String>(), lit(codexViewOf(PlayerCollection(), listOf(feira), salva, true)))
        // Três pivôs decididos: as três variantes de cena acendem os seus locais e nada mais.
        val tres = chronicleOf(ChronicleCatalogue.CARAVANA to ChronicleCatalogue.CARAVANA_PERDIDA, ChronicleCatalogue.VILA_DESTINO to ChronicleCatalogue.VILA_PROTEGIDA,
            ChronicleCatalogue.SENTINELA to ChronicleCatalogue.SENTINELA_VENCIDA)
        assertEquals(listOf(SiteCatalogue.VILA, SiteCatalogue.PONTE_BRASAS, SiteCatalogue.RUINAS_SENTINELA).map { "$it:${EraCatalogue.FUTURO_VOLTERIA}" },
            lit(codexViewOf(PlayerCollection(), emptyList(), tres, true)))
        // Sem Voltéria liberada, nada de Voltéria acende.
        assertEquals(emptyList<String>(), lit(codexViewOf(PlayerCollection(), emptyList(), tres, false)))
    }

    /** Item 3: a Oficina de Maia (sem luta) fica "vista" pela escolha confirmada do ato; a cena na tela não basta. */
    @Test fun aSiteWithoutAFightIsSeenOnceTheChoiceOfItsActIsConfirmed() {
        val dir = unlockedDir("visita")
        val at3 = advance(JourneyCatalogue.volteria, volteriaRoute) { it.journey!!.actIndex == 2 && it.journey!!.phase == JourneyPhase.SCENE }
        val vm = saved(dir, at3)
        fun cell(site: String) = vm.uiState.value.let { codexViewOf(it.collection, it.codexSeen, it.chronicle, it.volteriaUnlocked) }
            .rows.first { it.siteId == site }.cells[1]!!
        val visit = AchievementCatalogue.visitKeyOf(EraCatalogue.FUTURO_VOLTERIA, SiteCatalogue.OFICINA_MAIA)!!
        assertFalse("a oficina está na tela, mas nada foi confirmado", cell(SiteCatalogue.OFICINA_MAIA).seen)
        assertTrue(visit !in vm.uiState.value.codexSeen)
        assertTrue("os atos já escolhidos foram gravados ao retomar", cell(SiteCatalogue.PONTE_BRASAS).seen)
        vm.selectNarrativeOptionInSoloOrConfirm("opt_v3_descansar")
        assertTrue(visit in vm.uiState.value.codexSeen)
        assertTrue(cell(SiteCatalogue.OFICINA_MAIA).seen)
        assertFalse(cell(SiteCatalogue.OFICINA_MAIA).somethingNew)
        assertTrue("nada de Voltéria nas chaves pagas", vm.uiState.value.collection.redeemedAchievementKeys == setOf(AchievementCatalogue.volteriaUnlockKey))
        assertTrue(CollectionRepository(dir).load().let { it is br.com.ressonancia.prototype.persistence.CollectionLoad.Loaded && visit in it.profile.codexSeen })
    }

    // ---------------------------------------------------------------- Provas e voz de Voltéria

    private fun atPuzzle(act: Int, optionId: String): AdventureState {
        val route = volteriaRoute + (act to optionId)
        val adv = advance(JourneyCatalogue.volteria, route) { it.journey!!.actIndex == act && it.journey!!.phase == JourneyPhase.PUZZLE }
        return adv
    }

    @Test fun theCircuitSpeaksOfContactsAndWiresAndTheAntennasOfRings() {
        val circuit = atPuzzle(1, "opt_v2_circuito")
        val snapshot = JourneyDirector.currentPuzzle(circuit, HeroId.ILSA, withHint = true)!!
        assertEquals("Prova do Circuito", snapshot.titlePt)
        assertEquals("Circuito", snapshot.terms.boardNamePt)
        val swampWords = listOf("espinheiro", "água", "lama", "pântano", "congel", "vapor", "partida", "gelo")
        val texts = listOf(snapshot.hint!!.sentencePt, swampStatusPt(snapshot)) +
            snapshot.cells.flatMap { c -> SwampPower.entries.map { swampCellDescriptionPt(c, it, snapshot.terms) } }
        for (t in texts) for (w in swampWords) assertFalse("\"$w\" em: $t", t.lowercase().contains(w))
        assertTrue(swampStatusPt(snapshot), swampStatusPt(snapshot).contains("Entrada"))
        assertEquals("v_circuito", journeyNarrationClipId(circuit))

        val antennas = atPuzzle(3, "opt_v4_antenas")
        val rings = JourneyDirector.currentPuzzle(antennas, HeroId.RHEN, withHint = true)!!
        assertEquals("Antenas", rings.terms.ringsBoardNamePt)
        val sentence = rings.hint!!.sentencePt
        for (w in listOf("selo", "sentinela", "rangido", "portão")) assertFalse("\"$w\" em: $sentence", sentence.lowercase().contains(w))
        assertTrue(sentence, sentence.contains("anel"))
        assertEquals("sinal no topo", sealPositionPt(0, rings.terms.sealPt))
        assertEquals("selo no topo", sealPositionPt(0))
        assertEquals("v_antenas", journeyNarrationClipId(antennas))
    }

    @Test fun volteriaActsUseTheirOwnVoiceClipsJustLikePresente() {
        val volteria = AdventureEngine.createNewJourney("adv_voz", "s", 1L, GameMode.SOLO_BOT, HeroId.RHEN, JourneyCatalogue.volteria,
            RulesetCatalogue.localJourneyRuleset, provasEnabled = true)
        assertEquals("v_estacao", journeyNarrationClipId(volteria))
        val presente = AdventureEngine.createNewJourney("adv_voz_p", "s", 1L, GameMode.SOLO_BOT, HeroId.RHEN, JourneyCatalogue.world1,
            RulesetCatalogue.localJourneyRuleset, provasEnabled = true)
        assertEquals("j_taverna", journeyNarrationClipId(presente))
        // O fim de Voltéria tem seu próprio clipe e não fala "Kael caiu".
        val last = advance(JourneyCatalogue.volteria, volteriaRoute) { it.journey!!.actIndex == 4 && it.journey!!.phase == JourneyPhase.COMBAT }
        val end = JourneyDirector.confirmVictory(last.copy(activeCombat = last.activeCombat!!.copy(phase = CombatPhase.VICTORY)), "fx_fim",
            RulesetCatalogue.configFor(last))
        assertEquals(JourneyPhase.FINISHED, end.journey!!.phase)
        assertEquals("v_fim", journeyNarrationClipId(end))
    }

    @Test fun theEndListsTheProvasOfVolteriaInTheirOwnWords() {
        val circuit = atPuzzle(1, "opt_v2_circuito")
        val gaveUp = JourneyDirector.puzzleFinish(circuit, giveUp = true, commandId = "fx_desiste")
        val record = gaveUp.journey!!.provaResults.single()
        val line = provaResultPt(gaveUp, record)
        assertEquals("a dupla atravessou o túnel no fôlego", line)
        assertFalse(line.contains("pântano"))
    }

    // ---------------------------------------------------------------- visual sem arte nova

    @Test fun volteriaHasItsBackdropsItsThemeAndTintedSkinsWithoutTheHeroesColours() {
        val heroesOnly = listOf(0xFFF28A38.toInt(), 0xFFFFD879.toInt())
        for (act in JourneyCatalogue.volteria.acts) {
            val res = SolvarraVisualAssets.journeySceneBackgroundRes(act.sceneId)
            assertNotEquals("${act.sceneId} não cai no fundo da tela inicial", SolvarraVisualAssets.homeBackgroundRes, res)
            assertEquals(act.sceneId, VolteriaBackdrop.ofRes(res)!!.sceneId)
            assertEquals(res, SolvarraVisualAssets.journeyCombatBackgroundRes(act.sceneId))
        }
        assertEquals(SiteCatalogue.sites.mapNotNull { it.inEra(EraCatalogue.FUTURO_VOLTERIA)?.sceneId }.sorted(), VolteriaBackdrop.entries.map { it.sceneId }.sorted())
        assertEquals(VolteriaPalette.Indigo, VolteriaVisualTheme.background)
        assertEquals(VolteriaPalette.Cyan, VolteriaVisualTheme.accent)
        assertSame(SolvarraVisualTheme, worldThemeForEra(EraCatalogue.PRESENTE))
        for (kind in EnemyKind.entries) {
            val spec = EnemyVisualRegistry.of(kind)
            val skin = br.com.ressonancia.core.content.EnemySkinCatalogue.isSkin(kind)
            assertEquals("$kind: só as peles de Voltéria têm tinta", skin, spec.tint != null)
            if (skin) {
                val colours = listOfNotNull(spec.personality.glow.color, spec.personality.carga?.ringColor, spec.tint!!.dark, spec.tint!!.light)
                for (c in colours) assertFalse("$kind usa uma cor dos heróis", c.toArgbInt() in heroesOnly)
            }
        }
    }

    private fun androidx.compose.ui.graphics.Color.toArgbInt(): Int =
        ((alpha * 255f + .5f).toInt() shl 24) or ((red * 255f + .5f).toInt() shl 16) or ((green * 255f + .5f).toInt() shl 8) or (blue * 255f + .5f).toInt()
}
