package br.com.ressonancia.prototype

import br.com.ressonancia.core.bot.BotPolicyId
import br.com.ressonancia.core.content.AchievementCatalogue
import br.com.ressonancia.core.content.JourneyCatalogue
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.BreakProgress
import br.com.ressonancia.core.rules.DuoBreakRules
import br.com.ressonancia.core.rules.GameEngine
import br.com.ressonancia.core.rules.TurnPlaybackBuilder
import br.com.ressonancia.prototype.persistence.AppPreferencesSnapshot
import br.com.ressonancia.prototype.persistence.CollectionRepository
import br.com.ressonancia.prototype.persistence.SaveRepository
import br.com.ressonancia.prototype.ui.CombatPresentation
import br.com.ressonancia.prototype.ui.DUO_BREAK_TIP_KEY
import br.com.ressonancia.prototype.ui.EnemyVisualRegistry
import br.com.ressonancia.prototype.ui.PlaytestRules
import br.com.ressonancia.prototype.ui.RessonanciaViewModel
import br.com.ressonancia.prototype.ui.SolvarraVisualAssets
import br.com.ressonancia.prototype.ui.combatEnemyLabelsPt
import br.com.ressonancia.prototype.ui.compactEnemyIntentionPt
import br.com.ressonancia.prototype.ui.duoBreakCounterPt
import br.com.ressonancia.prototype.ui.duoBreakLineFor
import br.com.ressonancia.prototype.ui.duoBreakTip
import br.com.ressonancia.prototype.ui.offeredPings
import br.com.ressonancia.prototype.ui.ownBreakPreviewPt
import br.com.ressonancia.prototype.ui.vfx.VfxEffectKind
import br.com.ressonancia.prototype.ui.vfx.VfxEngine
import br.com.ressonancia.prototype.ui.withOfferedPings
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/** Quebra em Dupla no app (docs/quebra-em-dupla-5.0-J.5.md §3, §6 e §8): interruptor, sinal, contador, prévia, dica, bot e reprodução. */
class DuoBreakViewModelTest {
    @get:Rule val folders = TemporaryFolder()

    private val j5 = RulesetCatalogue.rulesetJ5
    private var seq = 0

    private fun vm(dir: File) = RessonanciaViewModel(SaveRepository(dir), CollectionRepository(dir))
    private fun RessonanciaViewModel.combat() = uiState.value.activeCombat!!
    private fun RessonanciaViewModel.ruleset() = uiState.value.adventure!!.rulesetVersion

    private fun RessonanciaViewModel.startSolvarra(mode: GameMode = GameMode.SOLO_BOT) {
        openJourneySetup()
        startSetupJourney(mode, HeroId.RHEN, 100L)
    }

    /** A luta da vila do 5.0-J.5 no primeiro turno. */
    private fun villageFight(dir: File): RessonanciaViewModel = vm(dir).also {
        it.setDuoBreakEnabled(true)
        it.startSolvarra()
        it.selectNarrativeOptionInSoloOrConfirm("opt_j1_vila")
        it.confirmJourneyDeck(emptyMap(), CardAbilityId.PONTE_FLAMEJANTE)
        assertEquals(CombatPhase.PLANNING, it.combat().phase)
    }

    private fun closeTurn(vm: RessonanciaViewModel) {
        vm.dismissTurnResolutionModal()
        while (vm.combat().phase == CombatPhase.AWAITING_EXCESS_DISCARD) {
            val c = vm.combat()
            vm.chooseMandatoryExcessDiscard(c.hero(c.pendingExcessDiscardHero!!).hand.last().primaryPhysicalId)
        }
    }

    /** O mesmo turno até o primeiro Chamado (turno 2): o humano passa. */
    private fun villageCalling(dir: File): RessonanciaViewModel = villageFight(dir).also {
        it.confirmActiveHeroPlan()
        closeTurn(it)
        assertEquals(2, it.combat().turnNumber)
        assertNotNull("golpe carregado anunciado no turno 2", DuoBreakRules.chargedEnemy(it.combat()))
    }

    // ---- lutas montadas com o motor real (só mãos e Vida trocadas)

    private fun stack(hero: HeroId, id: CardAbilityId): HandStack {
        val type = RulesetCatalogue.cardDefinition(id, j5).cardType
        return HandStack(id, type, CardRank.BRONZE, listOf(PhysicalCard("${hero.name.lowercase()}_${id.code}_db${seq++}", hero, id, type)))
    }

    private fun fight(enemies: List<EnemyKind>, openingCharge: Int = 0): CombatState {
        val base = GameEngine.setupCombat("duo_break_app", "a1", 77L, enemies, bossOpeningCharge = openingCharge, config = j5)
        val start = base.copy(
            rhen = base.rhen.copy(hand = emptyList(), drawPile = emptyList(), discardPile = emptyList()),
            ilsa = base.ilsa.copy(hand = emptyList(), drawPile = emptyList(), discardPile = emptyList())
        )
        return GameEngine.resolveTurn(start, HeroTurnPlan(HeroId.RHEN), HeroTurnPlan(HeroId.ILSA), "t1").nextState
    }

    private fun calling(): CombatState = fight(listOf(EnemyKind.LOBO_ALFA, EnemyKind.ECO_LOBO)).also {
        assertEquals(DuoBreakRules.ALPHA_CALL, it.enemies.first().currentIntention.intentionId)
    }

    private fun CombatState.withHands(rhen: Int, ilsa: Int): CombatState = copy(
        rhen = this.rhen.copy(hand = listOf(CardAbilityId.GOLPE_DE_FORJA, CardAbilityId.CLAMOR_DA_FORJA, CardAbilityId.GOLPE_DE_FORJA, CardAbilityId.CLAMOR_DA_FORJA,
            CardAbilityId.GOLPE_DE_FORJA).take((rhen * 2 - 1).coerceAtLeast(0)).map { stack(HeroId.RHEN, it) }),
        ilsa = this.ilsa.copy(hand = listOf(CardAbilityId.AGULHA_DE_CRISTAL, CardAbilityId.ELO_DE_RESSONANCIA, CardAbilityId.AGULHA_DE_CRISTAL, CardAbilityId.ELO_DE_RESSONANCIA,
            CardAbilityId.AGULHA_DE_CRISTAL).take((ilsa * 2 - 1).coerceAtLeast(0)).map { stack(HeroId.ILSA, it) })
    )

    /** Todas as cartas de ataque de [hero] no inimigo [enemyId]. */
    private fun CombatState.attackPlan(hero: HeroId, enemyId: String): HeroTurnPlan {
        val attacks = hero(hero).hand.filter { it.abilityId in setOf(CardAbilityId.GOLPE_DE_FORJA, CardAbilityId.AGULHA_DE_CRISTAL) }
        return HeroTurnPlan(hero, isConfirmed = true, paidActions = (attacks.map {
            PlannedAction(ActionVerb.PLAY, it.primaryPhysicalId, ActionTarget.EnemyTarget(enemyId))
        } + List(3) { PlannedAction.pass() }).take(3))
    }

    private fun frames(state: CombatState, enemyId: String) = CombatPresentation.frames(TurnPlaybackBuilder.withRebuiltPresentation(
        GameEngine.resolveTurn(state, state.attackPlan(HeroId.RHEN, enemyId), state.attackPlan(HeroId.ILSA, enemyId), "play")))

    // ---- interruptor e regras da jornada

    @Test fun toggleStartsSolvarraJourneyInJ5() {
        assertFalse("desligado por padrão", AppPreferencesSnapshot().duoBreakEnabled)
        val dir = folders.newFolder("on")
        val vm = vm(dir)
        assertFalse(vm.uiState.value.duoBreakEnabled)
        vm.setDuoBreakEnabled(true)
        for (mode in listOf(GameMode.SOLO_BOT, GameMode.LOCAL_DUO)) {
            vm.startSolvarra(mode)
            assertEquals(mode.name, "5.0-J.5", vm.ruleset())
            assertEquals(JourneyCatalogue.WORLD1_ID, vm.uiState.value.adventure!!.journey!!.definitionId)
        }
        assertTrue("a preferência fica salva", vm(dir).uiState.value.duoBreakEnabled)
        assertEquals("Quebra em Dupla (teste)", PlaytestRules.DUO_BREAK_TOGGLE_LABEL)
        assertEquals("Regras novas, só em jornadas novas de Solvarra neste aparelho.", PlaytestRules.DUO_BREAK_TOGGLE_DETAIL)
        assertEquals(j5, PlaytestRules.forNewAdventure(false, true, true))

        // A outra regra de teste e esta não ficam ligadas juntas: vale a última que a pessoa ligou, e o J.4 volta como estava.
        vm.setPlaytestRulesEnabled(true)
        assertFalse(vm.uiState.value.duoBreakEnabled)
        vm.setDuoBreakEnabled(true)
        assertFalse(vm.uiState.value.playtestRulesEnabled)
        assertTrue(vm.uiState.value.j4TechniquesEnabled)
    }

    @Test fun toggleOffStartsJ4() {
        val vm = vm(folders.newFolder("off"))
        vm.startSolvarra()
        assertEquals("5.0-J.4", vm.ruleset())
        vm.setDuoBreakEnabled(true)
        assertEquals("a jornada em andamento não muda de regra", "5.0-J.4", vm.ruleset())
        vm.setDuoBreakEnabled(false)
        vm.startSolvarra()
        assertEquals("5.0-J.4", vm.ruleset())
    }

    @Test fun releaseIgnoresToggle() {
        val dir = folders.newFolder("release")
        val repo = SaveRepository(dir)
        assertTrue(repo.savePreferencesAtomic(AppPreferencesSnapshot(duoBreakEnabled = true)).isSuccess)
        val vm = RessonanciaViewModel(repo, CollectionRepository(dir), seedGenerator = { 100L }, debugToolsEnabled = false)
        assertFalse(vm.uiState.value.duoBreakEnabled)
        vm.setDuoBreakEnabled(true)
        assertFalse(vm.uiState.value.duoBreakEnabled)
        vm.startSolvarra()
        assertEquals("5.0-J.4", vm.ruleset())
    }

    /** Um save J.5 que chegue a uma versão publicada termina nas regras dele, mas recomeçar volta ao padrão. */
    @Test fun releaseFinishesAJ5SaveButRestartsInJ4() {
        val dir = folders.newFolder("release_save")
        val combat = villageCalling(dir).combat()
        val release = RessonanciaViewModel(SaveRepository(dir), CollectionRepository(dir), debugToolsEnabled = false)
        release.continueSavedAdventure()
        assertEquals("5.0-J.5", release.ruleset())
        assertEquals(combat, release.combat())
        release.restartEntireAdventure()
        assertEquals("5.0-J.4", release.ruleset())
        assertEquals(JourneyCatalogue.WORLD1_ID, release.uiState.value.adventure!!.journey!!.definitionId)
    }

    @Test fun volteriaIgnoresToggle() {
        val dir = folders.newFolder("volteria")
        val collections = CollectionRepository(dir)
        val profile = collections.load().profile
        assertTrue(collections.saveAtomic(profile.copy(collection = profile.collection.copy(
            redeemedAchievementKeys = setOf(AchievementCatalogue.volteriaUnlockKey)))).isSuccess)
        val vm = vm(dir)
        vm.setDuoBreakEnabled(true)
        vm.openJourneySetup(JourneyCatalogue.VOLTERIA_ID)
        vm.startSetupJourney(GameMode.SOLO_BOT, HeroId.RHEN, 100L)
        assertEquals(JourneyCatalogue.VOLTERIA_ID, vm.uiState.value.adventure!!.journey!!.definitionId)
        assertEquals("5.0-J.2", vm.ruleset())
    }

    @Test fun resumeJ5Save() {
        val dir = folders.newFolder("resume")
        val vm = villageCalling(dir)
        vm.setDuoBreakEnabled(false)
        val reopened = vm(dir)
        assertNull(reopened.uiState.value.incompatibleSaveNotice)
        reopened.continueSavedAdventure()
        assertEquals("5.0-J.5", reopened.ruleset())
        assertEquals(vm.combat(), reopened.combat())
        assertEquals(listOf(EnemyKind.LOBO_ALFA, EnemyKind.ECO_LOBO), reopened.combat().enemies.map { it.kind })
        reopened.restartEntireAdventure()
        assertEquals("recomeçar mantém a regra do save", "5.0-J.5", reopened.ruleset())
    }

    // ---- sinal

    @Test fun breakPingOnlyWhenChargedBlowInJ5() {
        val calling = calling()
        assertTrue(PingType.BREAK in offeredPings(calling))
        for (version in listOf("5.0-J.1", "5.0-J.2", "5.0-J.4")) {
            val other = GameEngine.setupCombat("c", "a", 7L, listOf(EnemyKind.SENTINELA_LASCA), config = RulesetCatalogue.configForVersion(version))
            assertEquals(version, PingType.entries - PingType.BREAK, offeredPings(other))
        }
        val alphaId = calling.enemies.first().instanceId
        assertFalse("já quebrado", PingType.BREAK in offeredPings(calling.copy(duoBreak = calling.duoBreak.copy(brokenEnemyIds = setOf(alphaId)))))
        assertFalse("herói Caído", PingType.BREAK in offeredPings(calling.copy(ilsa = calling.ilsa.copy(hp = 0))))
        assertFalse("inimigo derrubado", PingType.BREAK in offeredPings(calling.copy(
            enemies = calling.enemies.map { if (it.instanceId == alphaId) it.copy(hp = 0) else it })))
        // Um plano com o sinal que ficou inválido sai sem ele, e só ele.
        val plan = HeroTurnPlan(HeroId.RHEN, pings = listOf(PingType.BREAK, PingType.ATTACK))
        assertEquals(plan, plan.withOfferedPings(calling))
        assertEquals(listOf(PingType.ATTACK), plan.withOfferedPings(calling.copy(ilsa = calling.ilsa.copy(hp = 0))).pings)

        // No app: sem golpe carregado o toque não grava o sinal, e um sinal que sobrou não é enviado.
        val vm = villageFight(folders.newFolder("ping"))
        assertNull(DuoBreakRules.chargedEnemy(vm.combat()))
        vm.togglePing(PingType.BREAK)
        assertEquals(emptyList<PingType>(), vm.combat().planRhen.pings)
        vm.updateActiveHeroPlan { it.copy(pings = listOf(PingType.BREAK, PingType.DEFEND)) }
        vm.confirmActiveHeroPlan()
        assertEquals(listOf(PingType.DEFEND), vm.uiState.value.activeTurnResolutionModal!!.presentationStartState!!.planRhen.pings)
        closeTurn(vm)
        vm.togglePing(PingType.BREAK)
        assertEquals(listOf(PingType.BREAK), vm.combat().planRhen.pings)
        vm.confirmActiveHeroPlan()
        assertEquals(listOf(PingType.BREAK), vm.uiState.value.activeTurnResolutionModal!!.presentationStartState!!.planRhen.pings)
    }

    // ---- contador e anúncio

    @Test fun counterTexts() {
        fun p(n: Int, rhen: Int, ilsa: Int, broken: Boolean = false, available: Boolean = true) =
            BreakProgress(n, rhen + ilsa, mapOf(HeroId.RHEN to rhen, HeroId.ILSA to ilsa), broken, available)
        assertEquals("Quebra 0/3 · falta Rhen e Ilsa", duoBreakCounterPt(p(3, 0, 0)))
        assertEquals("Quebra 2/3 · falta Ilsa", duoBreakCounterPt(p(3, 2, 0)))
        assertEquals("Quebra 1/2 · falta Rhen", duoBreakCounterPt(p(2, 0, 1)))
        assertEquals("os dois já acertaram, falta número", "Quebra 2/3 · falta 1 acerto", duoBreakCounterPt(p(3, 1, 1)))
        assertEquals("Quebra 2/5 · faltam 3 acertos", duoBreakCounterPt(p(5, 1, 1)))
        assertEquals("um herói só não passa de N", "Quebra 2/2 · falta Ilsa", duoBreakCounterPt(p(2, 3, 0)))
        assertEquals("Golpe quebrado", duoBreakCounterPt(p(3, 2, 1, broken = true)))
        assertNull("com um herói Caído não há contador", duoBreakCounterPt(p(3, 1, 0, available = false)))

        // O que cada inimigo mostra, lido só por DuoBreakRules.
        val s = calling()
        val labels = combatEnemyLabelsPt(s.enemies)
        val alpha = duoBreakLineFor(s, s.enemies[0], labels)!!
        assertEquals("Quebra 0/2 · falta Rhen e Ilsa", alpha.textPt)
        assertTrue(alpha.descriptionPt, "Chamado da Matilha" in alpha.descriptionPt && "0 de 2 acertos" in alpha.descriptionPt)
        assertEquals("respondendo ao Chamado", duoBreakLineFor(s, s.enemies[1], labels)!!.textPt)
        // Durante a reprodução a contagem não anda (os eventos não a trazem): mostra só o N anunciado.
        assertEquals("Golpe carregado · Quebra 2", duoBreakLineFor(s, s.enemies[0], labels, playback = true)!!.textPt)
        val fallen = s.copy(ilsa = s.ilsa.copy(hp = 0))
        assertNull(duoBreakLineFor(fallen, fallen.enemies[0], labels))

        val cover = GameEngine.setupCombat("c", "a", 7L, listOf(EnemyKind.LOBO_ALFA, EnemyKind.SENTINELA_LASCA), config = j5)
        val coverLabels = combatEnemyLabelsPt(cover.enemies)
        assertEquals(DuoBreakRules.SENTINELA_COVER, cover.enemies[1].currentIntention.intentionId)
        assertEquals("protege Lobo Alfa", duoBreakLineFor(cover, cover.enemies[1], coverLabels)!!.textPt)
        val alone = cover.copy(enemies = cover.enemies.map { if (it.kind == EnemyKind.LOBO_ALFA) it.copy(hp = 0) else it })
        assertEquals("protege a si mesma", duoBreakLineFor(alone, alone.enemies[1], coverLabels)!!.textPt)

        val j4 = GameEngine.setupCombat("c", "a", 7L, listOf(EnemyKind.SENTINELA_LASCA, EnemyKind.ECO_LOBO), config = RulesetCatalogue.rulesetJ4)
        assertTrue(j4.enemies.all { duoBreakLineFor(j4, it, combatEnemyLabelsPt(j4.enemies)) == null })
    }

    // ---- prévia

    @Test fun previewNeverReadsPartnerPlan() {
        val base = calling().withHands(rhen = 1, ilsa = 1)
        val alpha = base.enemies.first().instanceId
        val own = base.attackPlan(HeroId.RHEN, alpha)
        val expected = "Seu plano: 1 de 2 acertos. O resto depende de Ilsa."
        assertEquals(expected, ownBreakPreviewPt(base, own))
        // O plano secreto do parceiro, confirmado ou não, não muda uma letra.
        val partner = base.attackPlan(HeroId.ILSA, alpha)
        for (confirmed in listOf(false, true)) {
            assertEquals(expected, ownBreakPreviewPt(base.updatePlan(HeroId.ILSA) { partner.copy(isConfirmed = confirmed) }, own))
        }
        assertEquals("Seu plano: 1 de 2 acertos. O resto depende de Rhen.", ownBreakPreviewPt(base, partner))
        assertNull("plano vazio: só o contador", ownBreakPreviewPt(base, HeroTurnPlan(HeroId.RHEN)))

        // Acertos já confirmados no estado não entram na conta do próprio plano (nem em dobro).
        val confirmed = base.copy(duoBreak = base.duoBreak.copy(breakThresholds = mapOf(alpha to 5), hits = listOf(BreakHit(HeroId.RHEN, alpha, 2))))
        assertEquals("Seu plano: 1 de 5 acertos. O resto depende de Ilsa.", ownBreakPreviewPt(confirmed, own))
        // Acertar outro inimigo conta zero; sozinho, N acertos ainda precisam do parceiro.
        assertEquals("Seu plano: 0 de 2 acertos. O resto depende de Ilsa.", ownBreakPreviewPt(base, base.attackPlan(HeroId.RHEN, base.enemies[1].instanceId)))
        val three = calling().withHands(rhen = 3, ilsa = 0)
        assertEquals("Seu plano: 2 de 2 acertos. Falta pelo menos uma carta de Ilsa.", ownBreakPreviewPt(three, three.attackPlan(HeroId.RHEN, alpha)))
        val open = base.copy(ilsa = base.ilsa.copy(hp = 0))
        assertNull(ownBreakPreviewPt(open, own))
    }

    // ---- dica

    @Test fun hintShownOnce() {
        val dir = folders.newFolder("tip")
        val vm = villageFight(dir)
        assertNull("sem golpe carregado não há dica", duoBreakTip(vm.uiState.value))
        vm.confirmActiveHeroPlan()
        closeTurn(vm)
        val tip = duoBreakTip(vm.uiState.value)!!
        assertEquals(DUO_BREAK_TIP_KEY, tip.key)
        assertEquals("Golpe carregado! Acertem este inimigo juntos, com pelo menos uma carta de cada um, para quebrar o golpe. " +
            "Use o sinal Quebrar para chamar seu parceiro.", "${tip.title} ${tip.body}")
        vm.acknowledgeFirstMatchTip(tip.key)
        assertNull(duoBreakTip(vm.uiState.value))
        assertTrue(vm.uiState.value.seenDuoBreakTip)
        // Persistida no aparelho: reabrir e uma jornada nova, por outra rota, não a repetem.
        val reopened = vm(dir)
        reopened.continueSavedAdventure()
        assertNull(duoBreakTip(reopened.uiState.value))
        assertTrue(reopened.uiState.value.seenDuoBreakTip)

        // Quem confirma o turno sem tocar na dica também já a viu: ela não volta no próximo golpe carregado.
        val other = villageCalling(folders.newFolder("tip_ignored"))
        assertNotNull(duoBreakTip(other.uiState.value))
        other.confirmActiveHeroPlan()
        assertTrue(other.uiState.value.seenDuoBreakTip)
    }

    // ---- bot

    @Test fun soloUsesBridge9InJ5() {
        val vm = villageFight(folders.newFolder("bot"))
        vm.confirmActiveHeroPlan()
        assertEquals(BotPolicyId.UTILITY_9.version, vm.uiState.value.activeTurnResolutionModal!!.presentationStartState!!.planIlsa.botPolicyVersion)

        val j4 = vm(folders.newFolder("bot_j4"))
        j4.startSolvarra()
        j4.selectNarrativeOptionInSoloOrConfirm("opt_j1_vila")
        j4.confirmJourneyDeck(emptyMap(), CardAbilityId.PONTE_FLAMEJANTE)
        j4.confirmActiveHeroPlan()
        assertEquals(BotPolicyId.UTILITY_8.version, j4.uiState.value.activeTurnResolutionModal!!.presentationStartState!!.planIlsa.botPolicyVersion)
    }

    // ---- arte e reprodução

    @Test fun alphaHasWolfPortrait() {
        assertEquals(SolvarraVisualAssets.enemySpriteRes(EnemyKind.ECO_LOBO), SolvarraVisualAssets.enemySpriteRes(EnemyKind.LOBO_ALFA))
        val wolf = EnemyVisualRegistry.of(EnemyKind.ECO_LOBO)
        val alpha = EnemyVisualRegistry.of(EnemyKind.LOBO_ALFA)
        assertEquals("os mesmos sprites", wolf.poses, alpha.poses)
        assertTrue("maior que o soldado", alpha.framing.displayScale > wolf.framing.displayScale && alpha.framing.widthFraction > wolf.framing.widthFraction)
        assertNotNull("luz de líder", alpha.leaderLight)
        assertTrue(EnemyVisualRegistry.all.filter { it.kind != EnemyKind.LOBO_ALFA }.all { it.leaderLight == null })
    }

    @Test fun playbackCancelsThePackWhenTheBlowBreaks() {
        val s = calling().withHands(rhen = 1, ilsa = 1)
        val alpha = s.enemies.first().instanceId
        val all = frames(s, alpha)
        val frame = all.single { it.event is CombatDomainEvent.EnemyBlowBroken }
        assertTrue(frame.isFeatured)
        assertEquals("Golpe quebrado", frame.title)
        assertEquals("A matilha se dispersa.", frame.summaryPt)
        assertTrue(frame.before.enemies.none { it.currentIntention.isCancelled })
        assertTrue("o Alfa e quem respondia", frame.after.enemies.all { it.currentIntention.isCancelled })
        val labels = combatEnemyLabelsPt(s.enemies)
        assertEquals("Golpe quebrado", duoBreakLineFor(frame.after, frame.after.enemies[0], labels, playback = true)!!.textPt)
        assertNull(duoBreakLineFor(frame.after, frame.after.enemies[1], labels, playback = true))
        assertEquals(VfxEffectKind.BLOW_BROKEN, VfxEngine.resolveEffectKind(frame))
    }

    @Test fun playbackShowsTheBrokenSpecialWeakerWithoutTouchingTheCharge() {
        val s0 = fight(listOf(EnemyKind.SENTINELA_ANCESTRAL), openingCharge = 2).withHands(rhen = 2, ilsa = 2)
        val boss = s0.enemies.single()
        assertTrue(boss.currentIntention.isSpecial)
        val frame = frames(s0, boss.instanceId).single { it.event is CombatDomainEvent.EnemyBlowBroken }
        val after = frame.after.enemies.single()
        assertEquals(j5.specialMitigationMaxPoints, after.specialMitigationPoints)
        assertEquals(frame.before.enemies.single().charge, after.charge)
        assertFalse(after.currentIntention.isCancelled)
        assertEquals("O golpe perde força: -40% de dano.", frame.summaryPt)
        val pct = j5.specialMitigationMaxPoints * j5.specialMitigationPctPerChargeRemoved
        val shown = compactEnemyIntentionPt(after, j5)
        assertTrue(shown, "(-$pct%)" in shown)
        assertFalse(compactEnemyIntentionPt(frame.before.enemies.single(), j5).contains("%"))
    }

    @Test fun playbackDispersesThePackWhenTheAlphaFalls() {
        val s = calling().withHands(rhen = 1, ilsa = 0).let { c ->
            c.copy(enemies = c.enemies.map { if (it.kind == EnemyKind.LOBO_ALFA) it.copy(hp = 1) else it })
        }
        val frame = frames(s, s.enemies.first().instanceId).single { it.event is CombatDomainEvent.PackDispersed }
        assertEquals("Matilha dispersa", frame.title)
        assertTrue("sem o Alfa, quem respondia não ataca", frame.after.enemies[1].currentIntention.isCancelled)
    }

    /** O Alfa que cai no contra-ataque, já na vez dos inimigos, não dispersa ninguém: a tela não pode dizer que quem ataca foi cancelado. */
    @Test fun playbackNeverShowsACancelledEnemyAttacking() {
        val s = calling().withHands(rhen = 0, ilsa = 0).let { c ->
            c.copy(enemies = c.enemies.map { if (it.kind == EnemyKind.LOBO_ALFA) it.copy(hp = 1) else it },
                rhen = c.rhen.copy(veilReflection = 5), ilsa = c.ilsa.copy(veilReflection = 5))
        }
        val all = frames(s, s.enemies.first().instanceId)
        assertTrue(all.any { it.event is CombatDomainEvent.EnemyDefeated })
        val blows = all.filter { it.event is CombatDomainEvent.DamageDealtToHero }
        assertEquals("o Alfa e o lobo que respondeu", 2, blows.size)
        for (frame in blows) {
            val source = (frame.event as CombatDomainEvent.DamageDealtToHero).sourceEnemyId
            assertFalse(frame.before.enemies.single { it.instanceId == source }.currentIntention.isCancelled)
        }
    }
}
