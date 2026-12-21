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
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.Color
import br.com.ressonancia.core.content.EnemySkinCatalogue
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.CardActionEvaluation
import br.com.ressonancia.core.rules.GameEngine
import br.com.ressonancia.core.rules.LegalEnemyTargetPreview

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
    val compactStyle = LocalTextStyle.current.copy(platformStyle = PlatformTextStyle(includeFontPadding = false))
    val enemyLabels = remember(combat.enemies) { combatEnemyLabelsPt(combat.enemies) }
    Row(Modifier.fillMaxWidth().height(48.dp).testTag("plan-queue"),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        if (plan.freeMove != null) GameOutlinedButton(onClick = onClearMove,
            enabled = !hero.hasSootCurrentTurn || plan.freeMove != null,
            shape = GameShapes.Button, contentPadding = PaddingValues(horizontal = 6.dp),
            modifier = Modifier.width(84.dp).fillMaxHeight().testTag("plan-queue-free-move"),
            border = BorderStroke(1.dp, theme.bridge.copy(alpha = .55f))) {
            WordSafeText(
                if (plan.freeMove != null) "Mover\nDesfazer" else if (hero.hasSootCurrentTurn) "Sem\nmovimento" else "Mover\ngrátis",
                color = theme.bridge, fontSize = 11.sp, lineHeight = 13.sp, fontWeight = FontWeight.SemiBold,
                maxLines = 2, textAlign = TextAlign.Center, style = compactStyle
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
                    val target = queuedActionTargetPt(action.target, combat.enemies, enemyLabels)
                    val settle = remember(index) { Animatable(1f) }
                    LaunchedEffect(action, reducedMotion) {
                        if (reducedMotion) settle.snapTo(1f)
                        else {
                            settle.snapTo(.93f)
                            settle.animateTo(1f, spring(dampingRatio = .63f, stiffness = 680f))
                        }
                    }
                    Row(Modifier.width(88.dp).fillMaxHeight().graphicsLayer {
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
                            Text("${index + 1} · ×", color = theme.text.copy(alpha = 0.82f), fontSize = 11.sp, lineHeight = 12.sp,
                                fontWeight = FontWeight.SemiBold, maxLines = 1, style = compactStyle)
                            WordSafeText(target, color = theme.text, fontSize = 11.sp, lineHeight = 12.5.sp,
                                fontWeight = FontWeight.Medium, maxLines = 1, style = compactStyle)
                        }
                    }
                }
            }
        }
    }
}

/**
 * UX-6: what a queued action aims at, in the words of the field: the enemy's own plate name ("Eco-Lobo 1", [combatEnemyLabelsPt]),
 * never "Alvo 1". Unknown enemy (left the fight): its kind's name. The TalkBack line of the chip reads the same name.
 */
internal fun queuedActionTargetPt(target: ActionTarget?, enemies: List<EnemyCombatState>, enemyLabels: Map<String, String>): String =
    when (target) {
        // A boss's epithet does not fit the 88 dp chip: the catalogue's short name ("Kael", "Aurora"), as in the header. R-9: never
        // cut by punctuation; every other enemy keeps its whole plate name.
        is ActionTarget.EnemyTarget -> {
            val enemy = enemies.firstOrNull { it.instanceId == target.enemyInstanceId }
            if (enemy != null && bossOf(listOf(enemy)) != null) EnemySkinCatalogue.shortNamePt(enemy.kind)
            else enemyLabels[target.enemyInstanceId] ?: enemy?.kind?.displayName ?: "Inimigo"
        }
        is ActionTarget.HeroTarget -> target.heroId.displayName
        is ActionTarget.PromotionTargets -> "Inspirar"
        is ActionTarget.MoveDestination -> "Mover"
        else -> ""
    }

/**
 * A-6 (R2): the target remembered for the selected card ([aimed] = card id to enemy id) survives only while that card stays selected.
 * A new selection, or none, forgets it.
 */
internal fun aimedEnemyForSelection(aimed: Pair<String, String>?, selectedPhysicalCardId: String?): Pair<String, String>? =
    aimed?.takeIf { selectedPhysicalCardId != null && it.first == selectedPhysicalCardId }

/**
 * L1-1 (UX-2): the engine's result of the aimed card on one enemy, for the chip next to its ◎ and the drag hint. Only formats
 * [LegalEnemyTargetPreview]: the number is always [LegalEnemyTargetPreview.predictedReceivedDamage] (or the delayed mark's), never a sum.
 */
internal data class EnemyTargetOutcomePt(val shortPt: String, val spokenPt: String)

internal fun enemyTargetOutcomePt(preview: LegalEnemyTargetPreview): EnemyTargetOutcomePt? {
    val now = preview.predictedReceivedDamage
    val later = preview.delayedDamage
    return when {
        now > 0 -> EnemyTargetOutcomePt(
            "\u2212$now" + if (preview.willDefeatEnemy) " · cai" else "",
            "$now de dano" + if (preview.willDefeatEnemy) ", cai" else "")
        later != null && later > 0 -> EnemyTargetOutcomePt("$later no fim", "$later de dano no fim do turno")
        else -> null
    }
}

/** Chip text by enemy id, only for the [legalEnemyIds] (the ◎ targets). Enemies without a number keep the plain ◎. */
internal fun enemyTargetOutcomesPt(options: CardActionEvaluation?, legalEnemyIds: Set<String>): Map<String, EnemyTargetOutcomePt> =
    options?.enemyTargetPreviews.orEmpty().mapNotNull { preview ->
        if (preview.enemyId !in legalEnemyIds) null else enemyTargetOutcomePt(preview)?.let { preview.enemyId to it }
    }.toMap()

/**
 * Quick summary of the selected card. The number is the engine's for the chosen target ([targetEnemyId]); with no choice yet, the only
 * legal target's, or the range of the legal targets ("6 a 8 de dano": each target shows its own value on its chip). Never the first
 * enemy by default (UX A8).
 */
internal fun quickCardEffectSummaryPt(stack: HandStack, rules: RulesetConfig, options: CardActionEvaluation,
    targetEnemyId: String? = null, legalEnemyIds: Set<String>? = null): String {
    val rankSpec = RulesetCatalogue.cardDefinition(stack.abilityId, rules).spec(options.rank)
    val candidates = options.enemyTargetPreviews.filter { legalEnemyIds == null || it.enemyId in legalEnemyIds }
        .ifEmpty { options.enemyTargetPreviews }
    val chosen = targetEnemyId?.let { id -> candidates.firstOrNull { it.enemyId == id } } ?: candidates.singleOrNull()
    if (chosen == null && rankSpec.baseDamage > 0) {
        val hits = candidates.map { it.predictedReceivedDamage }.filter { it > 0 }
        val low = hits.minOrNull()
        val high = hits.maxOrNull()
        if (low != null && high != null && low != high) return "$low a $high de dano"
    }
    val target = chosen ?: candidates.firstOrNull()
    val hit = target?.predictedReceivedDamage
    if (hit != null && hit > 0 && rankSpec.baseDamage > 0) {
        // A-7 (R2): with no target chosen, the extras that can differ per target (Sincronia, Guarda broken) are shown only when every
        // candidate shares them; otherwise the summary stays neutral and each target's chip tells its own story.
        val pool = if (chosen != null) listOf(chosen) else candidates
        val sync = pool.map { it.syncDamage }.distinct().singleOrNull()
        val breaksGuard = pool.all { it.removesGuardBeforeHit }
        val extras = buildList {
            if (sync != null && sync > hit) add("+$sync c/ sinc.")
            if (breaksGuard) add("quebra Guarda")
            val tag = conciseDamageMechanicTagPt(stack.abilityId, options.rank, rules)
            if (tag != null && !breaksGuard) add(tag)
            else if (tag != null) {
                val stripped = tag.replace("quebra Guarda, ", "").replace("quebra Guarda", "").trim()
                if (stripped.isNotEmpty()) add(stripped)
            }
        }
        val base = "$hit de dano"
        return if (extras.isEmpty()) base else "$base · ${extras.joinToString(" · ")}"
    }
    return options.playConsequencePt.ifBlank { rankSpec.effectTextPt }.trim().trimEnd('.')
}

@Composable
internal fun QuickCardSelection(stack: HandStack, rules: RulesetConfig, options: CardActionEvaluation, onDetails: () -> Unit, onCancel: () -> Unit,
    onMove: (() -> Unit)? = null, placementActive: Boolean = false, placementCost: String? = null,
    pendingPaidSlot: Int? = null, onMoveBounds: (Rect) -> Unit = {}, contextualTip: (@Composable () -> Unit)? = null,
    targetEnemyId: String? = null, legalEnemyIds: Set<String>? = null) {
    val theme = LocalWorldVisualTheme.current
    val roleColor = theme.role(stack.cardType)
    val effectSummary = remember(stack.abilityId, options.rank, options.playConsequencePt, options.enemyTargetPreviews, rules,
        targetEnemyId, legalEnemyIds) {
        quickCardEffectSummaryPt(stack, rules, options, targetEnemyId, legalEnemyIds)
    }
    val compactStyle = LocalTextStyle.current.copy(platformStyle = PlatformTextStyle(includeFontPadding = false))
    GameSurface(color = theme.surface, shape = GameShapes.Panel,
        border = BorderStroke(1.dp, roleColor.copy(alpha = .6f)),
        // The toolbar has a fixed 56 dp height (the hand must not move): 4 dp padding leaves the 48 dp touch targets whole.
        contentPadding = 4.dp) {
        Column(Modifier.fillMaxWidth().padding(start = 4.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                RoleIcon(stack.cardType, Modifier.size(20.dp), roleColor)
                Column(Modifier.weight(1f).padding(start = 6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        WordSafeText(options.cardNamePt, fontSize = 14.sp, lineHeight = 16.sp, color = theme.text,
                            fontWeight = FontWeight.Bold, maxLines = 1, style = compactStyle,
                            modifier = Modifier.weight(1f, fill = false))
                        Text(options.rank.displayName, fontSize = 11.sp, lineHeight = 13.sp, color = rankMetal(options.rank),
                            fontWeight = FontWeight.Bold, maxLines = 1, style = compactStyle)
                    }
                    Text(when {
                        stack.inTransit -> "Em trânsito neste turno"
                        placementActive -> "Encaixe · ${placementCost ?: "grátis"}"
                        !options.canPlay && options.canSendBridge -> "Toque na dupla · $effectSummary"
                        !options.canPlay -> options.playInvalidReasonPt ?: "Veja em Ler"
                        pendingPaidSlot != null -> "Ação ${pendingPaidSlot + 1} · $effectSummary"
                        else -> effectSummary
                    }, fontSize = 12.5.sp, lineHeight = 14.5.sp, color = theme.text.copy(alpha = .94f), maxLines = 1,
                        overflow = TextOverflow.Ellipsis, style = compactStyle,
                        modifier = if (pendingPaidSlot != null) Modifier.testTag("pending-action-target:$pendingPaidSlot") else Modifier)
                }
                contextualTip?.invoke()
                if (onMove != null && !placementActive) TextButton(onClick = onMove, contentPadding = PaddingValues(horizontal = 6.dp),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("drop-slot:-1").onGloballyPositioned { onMoveBounds(it.boundsInRoot()) }) {
                    WordSafeText("Mover", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                }
                GameOutlinedButton(onClick = onDetails, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier.height(48.dp).semantics { contentDescription = "Ler carta e opções" }) {
                    WordSafeText("Ler", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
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

