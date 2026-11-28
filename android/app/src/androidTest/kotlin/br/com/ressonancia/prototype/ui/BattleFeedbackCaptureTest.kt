package br.com.ressonancia.prototype.ui

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import br.com.ressonancia.core.content.OverloadCatalogue
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.replay.ReferenceScenarios
import br.com.ressonancia.core.rules.GameEngine
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.File

/** Exercises the real playback with deterministic engine results and exports its UI for review. */
class BattleFeedbackCaptureTest {
    @get:Rule val compose = createComposeRule()
    private val j4 = RulesetCatalogue.closedTestJourneyRuleset
    private val j2 = RulesetCatalogue.localJourneyRuleset

    private fun stack(hero: HeroId, ability: CardAbilityId, rank: CardRank, id: String, rules: RulesetConfig = j4): HandStack {
        val type = RulesetCatalogue.cardDefinition(ability, rules).cardType
        return HandStack(ability, type, rank, listOf(PhysicalCard(id, hero, ability, type)))
    }

    private fun play(stack: HandStack, enemy: EnemyCombatState) =
        PlannedAction(ActionVerb.PLAY, stack.primaryPhysicalId, ActionTarget.EnemyTarget(enemy.instanceId))

    private fun result(state: CombatState, rhen: List<PlannedAction> = emptyList(), ilsa: List<PlannedAction> = emptyList(),
        move: PlannedAction? = null): TurnResolutionResult = GameEngine.resolveTurn(state,
        HeroTurnPlan(HeroId.RHEN, freeMove = move, paidActions = rhen), HeroTurnPlan(HeroId.ILSA, paidActions = ilsa))

    private fun snapshot(name: String) {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val folder = File(instrumentation.targetContext.getExternalFilesDir(null), "e3").apply { mkdirs() }
        compose.waitForIdle()
        // A Compose test-clock tick can finish before the system compositor presents it.
        instrumentation.waitForIdleSync()
        Thread.sleep(100)
        val image = deviceScreenshot()
        File(folder, "$name.png").outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
        if (InstrumentationRegistry.getArguments().getString("e3Capture") == "true") Thread.sleep(1300)
    }

    @Test fun confirmedActionsAt360Dp() = capture(reduced = false, font = 1f)

    @Test fun confirmedActionsWithReducedMotionAndLargeText() = capture(reduced = true, font = 1.5f)

    private fun capture(reduced: Boolean, font: Float) {
        val rhen = stack(HeroId.RHEN, CardAbilityId.GATILHO_CONTINUO, CardRank.GOLD, "gatilho")
        val ilsa = stack(HeroId.ILSA, CardAbilityId.NEVASCA_DE_DIAMANTES, CardRank.SILVER, "nevasca")
        val spar = GameEngine.setupCombat("e3-spar", "e3", 42L, listOf(EnemyKind.ECO_LOBO, EnemyKind.KAEL), config = j4)
        val wolf = spar.enemies.first().copy(hp = 1, guard = 0)
        val boss = spar.enemies.last()
        val techniques = result(spar.copy(initiative = HeroId.RHEN, enemies = listOf(wolf, boss),
            rhen = spar.rhen.copy(hand = listOf(rhen)), ilsa = spar.ilsa.copy(hand = listOf(ilsa))),
            listOf(play(rhen, wolf)), listOf(play(ilsa, boss)))
        val a = stack(HeroId.RHEN, CardAbilityId.CORTE_DO_OGRO, CardRank.BRONZE, "ogro-a")
        val b = stack(HeroId.RHEN, a.abilityId, CardRank.BRONZE, "ogro-b")
        val side = stack(HeroId.RHEN, CardAbilityId.CLAMOR_DA_FORJA, CardRank.BRONZE, "side")
        val elo = stack(HeroId.ILSA, CardAbilityId.ELO_DE_RESSONANCIA, CardRank.GOLD, "elo")
        val ranks = result(spar.copy(combatId = "e3-ranks", rhen = spar.rhen.copy(hand = listOf(a, side, b)),
            ilsa = spar.ilsa.copy(hand = listOf(elo))), ilsa = listOf(
            PlannedAction(ActionVerb.PLAY, elo.primaryPhysicalId, ActionTarget.PromotionTargets(listOf(a.primaryPhysicalId)))),
            move = PlannedAction(ActionVerb.FREE_MOVE, b.primaryPhysicalId, ActionTarget.MoveDestination(MoveTarget.AfterAnchor(a.primaryPhysicalId))))
        val ready = ReferenceScenarios.createDoubleResonanceReadyScenario(config = j4)
        val target = ActionTarget.EnemyTarget(ready.enemies.first().instanceId)
        val resonance = result(ready, listOf(PlannedAction(ActionVerb.ULTIMATE, target = target)),
            listOf(PlannedAction(ActionVerb.ULTIMATE, target = target)))
        val bridge = stack(HeroId.RHEN, CardAbilityId.PONTE_FLAMEJANTE, CardRank.BRONZE, "ponte")
        val transfer = result(spar.copy(combatId = "e3-bridge", rhen = spar.rhen.copy(hand = listOf(bridge))),
            listOf(PlannedAction(ActionVerb.BRIDGE, bridge.primaryPhysicalId, ActionTarget.HeroTarget(HeroId.ILSA))))
        val kael = ReferenceScenarios.createKaelPhase2TransitionScenario(config = j2)
        val attack = stack(HeroId.RHEN, j2.rhenAttackAbility, CardRank.SILVER, "overload-atk", j2)
        val delayed = stack(HeroId.ILSA, CardAbilityId.SENTENCA_EM_CONTAGEM, CardRank.SILVER, "delayed", j2)
        val grid = result(kael.copy(combatId = "e3-grid", gridMeter = OverloadCatalogue.STANDARD_THRESHOLD - 1,
            modifiers = CombatModifiers(overloadVariantId = OverloadCatalogue.REDE_PADRAO)))
        val overload = result(kael.copy(gridMeter = OverloadCatalogue.STANDARD_THRESHOLD, overloadThisTurn = true,
            modifiers = CombatModifiers(overloadVariantId = OverloadCatalogue.REDE_PADRAO),
            rhen = kael.rhen.copy(hand = listOf(attack)), ilsa = kael.ilsa.copy(hand = listOf(delayed))),
            listOf(play(attack, kael.enemies.first())), listOf(play(delayed, kael.enemies.first())))

        var current by mutableStateOf(techniques)
        var index by mutableIntStateOf(0)
        var volteria by mutableStateOf(false)
        val suffix = if (reduced) "-reduzido" else ""
        val record = InstrumentationRegistry.getArguments().getString("e3Capture") == "true"
        compose.mainClock.autoAdvance = false
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, font)) {
                RessonanciaTheme(if (volteria) VolteriaVisualTheme else SolvarraVisualTheme) {
                    // Each shot uses the same playback controls and layout as an actual turn.
                    Box(Modifier.size(360.dp, 640.dp)) {
                        BattlePlaybackScreen(current, HeroId.RHEN, index, 1, reduced, {}, {}, {}, {}, {},
                            journeySceneId = if (volteria) VolteriaBackdrop.entries.first().sceneId else null)
                    }
                }
            }
        }
        fun shot(name: String, turn: TurnResolutionResult, time: Long, match: (BattleFrame) -> Boolean) {
            val frames = CombatPresentation.frames(turn)
            val frame = checkNotNull(frames.firstOrNull(match)) { "$name: ${frames.map { it.title }}" }
            compose.runOnIdle { current = turn; index = frame.index; volteria = turn == grid || turn == overload }
            if (record && !reduced) {
                repeat((time / 16).toInt()) {
                    compose.mainClock.advanceTimeByFrame()
                    Thread.sleep(16)
                }
            } else compose.mainClock.advanceTimeBy(if (reduced) 40 else time)
            if (reduced) compose.onNodeWithTag("ambient-particles").assertDoesNotExist()
            compose.onNodeWithText("Pular animação").assertIsDisplayed()
            if (frame.before.enemies.any { it.instanceId == wolf.instanceId }) {
                val wolfLabel = compose.onNodeWithTag("enemy-life:${wolf.instanceId}").getBoundsInRoot()
                val heroes = compose.onNodeWithTag("battle-hero:RHEN").getBoundsInRoot()
                assertTrue("Vida e intenção do Eco-Lobo ficam acima dos heróis", wolfLabel.bottom <= heroes.top)
                if (frame.event is CombatDomainEvent.HandMerged || frame.event is CombatDomainEvent.CardPromoted) {
                    val rankCard = compose.onNodeWithTag("battle-rank-card").getBoundsInRoot()
                    assertTrue("A carta de novo nível preserva Vida, Intenção e a faixa dos heróis",
                        rankCard.bottom <= wolfLabel.top || rankCard.top >= heroes.bottom)
                    assertTrue("A arte de novo nível permanece visível em tela compacta", rankCard.bottom - rankCard.top >= 40.dp)
                }
            }
            snapshot(name + suffix)
        }
        shot("01-rhen-gatilho", techniques, 240L) { it.isHit && it.card?.abilityId == rhen.abilityId }
        compose.onNodeWithTag("technique-cut-in").assertIsDisplayed()
        val banner = compose.onNodeWithTag("technique-cut-in").getBoundsInRoot()
        val arena = compose.onNodeWithTag("battlefield-stage").getBoundsInRoot()
        assertTrue("Faixa cinematográfica pertence à arena",
            banner.top >= arena.top && banner.bottom <= arena.bottom)
        val skip = compose.onNodeWithText("Pular animação").getBoundsInRoot()
        assertTrue("Faixa deixa o botão Pular animação livre", banner.bottom < skip.top)
        if (!reduced) {
            compose.mainClock.advanceTimeBy(350L)
            compose.onNodeWithTag("technique-cut-in").assertDoesNotExist()
            compose.onNodeWithTag("impact-feedback").assertIsDisplayed()
            snapshot("01b-impacto-brasa")
        }
        shot("02-transbordo", techniques, 210L) { it.event is CombatDomainEvent.MultiHitOverflow }
        shot("02b-gatilho-segundo-alvo", techniques, 890L) {
            it.card?.abilityId == rhen.abilityId && (it.event as? CombatDomainEvent.DamageDealtToEnemy)?.targetEnemyId == boss.instanceId
        }
        shot("03-ilsa-nevasca", techniques, 240L) { it.isHit && it.card?.abilityId == ilsa.abilityId }
        if (!reduced) {
            compose.mainClock.advanceTimeBy(350L)
            compose.onNodeWithTag("technique-cut-in").assertDoesNotExist()
            snapshot("03b-impacto-cristal")
        }
        shot("04-fusao-prata", ranks, 480L) { it.event is CombatDomainEvent.HandMerged }
        shot("05-elo-ouro", ranks, 390L) { it.event is CombatDomainEvent.CardPromoted }
        shot("06-ponte", transfer, 405L) { it.event is CombatDomainEvent.BridgeTransferred }
        val ultimateCue = techniqueCutInsByFrame(CombatPresentation.frames(resonance)).entries.first { it.value.ultimate }.key
        shot("07a-supremo", resonance, 240L) { it.index == ultimateCue }
        compose.onNodeWithTag("technique-cut-in").assertIsDisplayed()
        shot("07-ressonancia", resonance, 665L) { (it.event as? CombatDomainEvent.DamageDealtToEnemy)?.isResonance == true }
        shot("08-sobrecarga", grid, 580L) { it.event is CombatDomainEvent.OverloadStarted }
        shot("09-marca", overload, 460L) { it.event is CombatDomainEvent.DelayedStrikeMarked }
        shot("10-kael-fase2", overload, 570L) { it.event is CombatDomainEvent.BossPhase2Entered }
        shot("11-detonacao", overload, 440L) { it.event is CombatDomainEvent.DelayedStrikeDetonated }
    }
}
