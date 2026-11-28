package br.com.ressonancia.prototype.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.animation.core.*
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.Color
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.CardActionEvaluation
import br.com.ressonancia.core.rules.CardPlayTargets
import br.com.ressonancia.core.rules.GameEngine
import br.com.ressonancia.core.rules.PlayTargetKind

/** Summary only. New plays always come from a card and a legal target. */
@Composable
internal fun CompactPlanQueue(combat: CombatState, hero: HeroCombatState, plan: HeroTurnPlan,
    onMove: () -> Unit, onClearMove: () -> Unit, onClearSlot: (Int) -> Unit,
    onMoveBounds: (Rect) -> Unit, reducedMotion: Boolean = false) {
    val theme = LocalWorldVisualTheme.current
    val rules = RulesetCatalogue.configFor(combat)
    val paid = plan.normalizedPaidActions()
    if (plan.freeMove == null && paid.all { it.verb == ActionVerb.PASS }) return
    val handsBefore = remember(combat, plan) {
        paid.indices.map { index -> GameEngine.preview(combat, plan.copy(paidActions = paid.mapIndexed { i, a ->
            if (i < index) a else PlannedAction.pass()
        })).simulatedHandAfterPlan }
    }
    Row(Modifier.fillMaxWidth().height(48.dp).testTag("plan-queue"),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        if (plan.freeMove != null) GameOutlinedButton(onClick = onClearMove,
            enabled = !hero.hasSootCurrentTurn || plan.freeMove != null,
            shape = GameShapes.Button, contentPadding = PaddingValues(horizontal = 6.dp),
            modifier = Modifier.width(76.dp).fillMaxHeight().testTag("plan-queue-free-move"),
            border = BorderStroke(1.dp, theme.bridge.copy(alpha = .55f))) {
            WordSafeText(
                if (plan.freeMove != null) "Mover\nDesfazer" else if (hero.hasSootCurrentTurn) "Sem\nmovimento" else "Mover\ngrátis",
                color = theme.bridge, fontSize = 10.sp, lineHeight = 12.sp, maxLines = 2, textAlign = TextAlign.Center
            )
        }
        Row(Modifier.weight(1f).fillMaxHeight().horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            paid.forEachIndexed { index, action ->
                if (action.verb != ActionVerb.PASS) {
                    val handBefore = handsBefore[index]
                    val stack = action.originPhysicalCardId?.let { id -> handBefore.firstOrNull { it.containsPhysicalId(id) } ?: hero.findStackByPhysicalId(id) }
                    val card = stack?.let { BattleCardVisual(it.abilityId, it.rank, hero.heroId, it.members.map { c -> c.id }, rules = rules) }
                        ?: if (action.verb == ActionVerb.ULTIMATE) BattleCardVisual(null, CardRank.GOLD, hero.heroId, emptyList(), true, rules = rules) else null
                    val target = when (val t = action.target) {
                        is ActionTarget.EnemyTarget -> combat.enemies.indexOfFirst { it.instanceId == t.enemyInstanceId }.let { "Alvo ${it + 1}" }
                        is ActionTarget.HeroTarget -> t.heroId.displayName
                        is ActionTarget.PromotionTargets -> "Inspirar"
                        is ActionTarget.MoveDestination -> "Mover"
                        else -> ""
                    }
                    val settle = remember(index) { Animatable(1f) }
                    LaunchedEffect(action, reducedMotion) {
                        if (reducedMotion) settle.snapTo(1f)
                        else {
                            settle.snapTo(.93f)
                            settle.animateTo(1f, spring(dampingRatio = .63f, stiffness = 680f))
                        }
                    }
                    Row(Modifier.width(77.dp).fillMaxHeight().graphicsLayer {
                        scaleX = settle.value
                        scaleY = settle.value
                    }.actionInset(theme.surface, theme.accent)
                        .testTag("queued-action:$index")
                        .clickable(onClickLabel = "Desfazer ação ${index + 1}", role = Role.Button) { onClearSlot(index) }
                        .semantics { contentDescription = "Ação ${index + 1}, ${card?.name ?: action.verb.name}, $target" }
                        .padding(3.dp), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        if (card != null) GameCardFace(card, Modifier.width(24.dp).height(36.dp), compact = true)
                        Column(Modifier.weight(1f)) {
                            Text("${index + 1} · ×", color = theme.muted, fontSize = 9.sp, lineHeight = 10.sp)
                            Text(target, color = theme.text, fontSize = 9.sp, lineHeight = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun QuickCardSelection(stack: HandStack, rules: RulesetConfig, options: CardActionEvaluation, onDetails: () -> Unit, onCancel: () -> Unit,
    onMove: (() -> Unit)? = null, placementActive: Boolean = false, placementCost: String? = null,
    pendingPaidSlot: Int? = null, onMoveBounds: (Rect) -> Unit = {}, contextualTip: (@Composable () -> Unit)? = null) {
    val theme = LocalWorldVisualTheme.current
    val roleColor = theme.role(stack.cardType)
    val targetPrompt = when (CardPlayTargets.kindOf(stack.abilityId, options.rank, rules)) {
        PlayTargetKind.CHOSEN_ENEMY, PlayTargetKind.ALL_ENEMIES -> "Toque um inimigo"
        PlayTargetKind.CHOSEN_HERO -> "Toque um herói"
        PlayTargetKind.PARTNER, PlayTargetKind.PROMOTION -> "Toque sua dupla"
        PlayTargetKind.SELF -> "Toque seu herói"
    }
    GameSurface(color = theme.surface, shape = GameShapes.Panel,
        border = BorderStroke(1.dp, roleColor.copy(alpha = .6f)),
        // The toolbar has a fixed 56 dp height (the hand must not move): 4 dp padding leaves the 48 dp touch targets whole.
        contentPadding = 4.dp) {
        Column(Modifier.fillMaxWidth().padding(start = 4.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                RoleIcon(stack.cardType, Modifier.size(20.dp), roleColor)
                Column(Modifier.weight(1f).padding(start = 6.dp)) {
                    Text(options.cardNamePt, fontSize = 13.sp, color = theme.text,
                        fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(when {
                        stack.inTransit -> "Em trânsito até o fim do turno"
                        placementActive -> "Escolha o encaixe · ${placementCost ?: "grátis"}"
                        options.canSendBridge && options.canPlay -> "Toque o inimigo ou sua dupla"
                        options.canSendBridge -> "Toque sua dupla"
                        !options.canPlay -> options.playInvalidReasonPt ?: "Consulte as opções em Ler"
                        pendingPaidSlot != null -> "Ação ${pendingPaidSlot + 1} · $targetPrompt"
                        else -> targetPrompt
                    }, fontSize = 11.sp, lineHeight = 13.sp, color = theme.text, maxLines = 2, overflow = TextOverflow.Ellipsis,
                        modifier = if (pendingPaidSlot != null) Modifier.testTag("pending-action-target:$pendingPaidSlot") else Modifier)
                }
                contextualTip?.invoke()
                if (onMove != null && !placementActive) TextButton(onClick = onMove, contentPadding = PaddingValues(horizontal = 6.dp),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("drop-slot:-1").onGloballyPositioned { onMoveBounds(it.boundsInRoot()) }) { Text("Mover", fontSize = 11.sp) }
                GameOutlinedButton(onClick = onDetails, contentPadding = PaddingValues(4.dp),
                    modifier = Modifier.height(48.dp).semantics { contentDescription = "Ler carta e opções" }) {
                    Text("Ler", fontSize = 11.sp)
                }
                IconButton(onClick = onCancel, modifier = Modifier.size(48.dp).semantics { contentDescription = "Cancelar seleção" }) { Text("×", fontSize = 20.sp, color = theme.text) }
            }
        }
    }
}

@Composable
internal fun PlannedHandPreview(hand: List<HandStack>, hero: HeroId, rules: RulesetConfig, onCardClick: (String) -> Unit) {
    val world = LocalWorldVisualTheme.current
    Column(Modifier.fillMaxWidth().background(world.background.copy(alpha = .85f), GameShapes.Panel).padding(6.dp)) {
        Text("Após seu plano · PRÉVIA", color = world.accent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        Text("A jogada da dupla pode mudar esta prévia", color = world.text, fontSize = 10.sp)
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            hand.forEach { stack ->
                BattleCardFace(BattleCardVisual(stack.abilityId, stack.rank, hero, stack.members.map { it.id }, rules = rules),
                    Modifier.width(48.dp).height(66.dp).clickable { onCardClick(stack.primaryPhysicalId) }, compact = true)
            }
            if (hand.isEmpty()) Text("Mão vazia ao concluir", color = world.text, fontSize = 11.sp)
        }
    }
}

