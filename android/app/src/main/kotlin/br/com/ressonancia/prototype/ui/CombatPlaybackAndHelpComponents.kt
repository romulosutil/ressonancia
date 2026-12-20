package br.com.ressonancia.prototype.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.ComputedHit
import br.com.ressonancia.core.rules.ContextualHelpTopic
import br.com.ressonancia.core.rules.NextStepGuidance
import br.com.ressonancia.prototype.ExcludeDialogFromScrollCapture
import kotlinx.coroutines.delay

/**
 * Animated Enemy HUD Card with original Solvarra portrait, encounter-distinct frame,
 * and lightweight animations for idle, intention preparation, attack, hit impact,
 * Guard, control (Congelar/Atordoar), Kael Phase 2 transition, and defeat.
 */
@Composable
fun AnimatedEnemyHudCard(
    enemy: EnemyCombatState,
    turnNumber: Int,
    reducedMotionEnabled: Boolean,
    highlightedEnemyState: EnemyVisualAnimationState? = null,
    rules: RulesetConfig,
    quickTargetPreview: ComputedHit? = null,
    onQuickTargetClick: (() -> Unit)? = null
) {
    val world = LocalWorldVisualTheme.current
    val hpFraction = if (enemy.maxHp > 0) {
        (enemy.hp.toFloat() / enemy.maxHp.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    val effectiveAnimState = remember(enemy, highlightedEnemyState) {
        when {
            !enemy.isAlive -> EnemyVisualAnimationState.DEFEATED
            highlightedEnemyState != null -> highlightedEnemyState
            enemy.isControlledThisTurn || enemy.currentIntention.isCancelled -> EnemyVisualAnimationState.CONTROLLED
            enemy.isPhase2 -> EnemyVisualAnimationState.PHASE_2_TRANSITION // Kael's profile only (Kael or the Aurora)
            enemy.guard > 0 -> EnemyVisualAnimationState.GUARD_UP
            enemy.currentIntention.isSpecial || enemy.currentIntention.damageComponents.isNotEmpty() ->
                EnemyVisualAnimationState.PREPARE_INTENTION
            else -> EnemyVisualAnimationState.IDLE
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "enemy_${enemy.instanceId}")
    val idleBreathScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (reducedMotionEnabled || !enemy.isAlive) 1f else 1.035f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breath_scale"
    )
    val intentionGlowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.55f,
        targetValue = if (reducedMotionEnabled || !enemy.isAlive) 0.55f else 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "intention_glow"
    )

    val borderColor = when {
        !enemy.isAlive -> world.muted.copy(alpha = 0.25f)
        quickTargetPreview != null -> world.accent
        effectiveAnimState == EnemyVisualAnimationState.CONTROLLED -> world.control
        enemy.isPhase2 -> world.attack.copy(alpha = intentionGlowAlpha)
        enemy.currentIntention.isSpecial && !enemy.currentIntention.isCancelled ->
            world.secondary.copy(alpha = intentionGlowAlpha)
        enemy.guard > 0 -> world.defense
        else -> world.gold.copy(alpha = 0.65f)
    }

    GameSurface(
        color = world.surface,
        shape = GameShapes.Panel,
        border = BorderStroke(
            width = if (quickTargetPreview != null || enemy.isPhase2) 2.dp else 1.2.dp,
            color = borderColor
        ),
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (enemy.isAlive) 1f else 0.52f)
            .then(
                if (onQuickTargetClick != null && enemy.isAlive) {
                    Modifier.clickable { onQuickTargetClick() }
                } else {
                    Modifier
                }
            )
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Enemy Portrait Medallion with animated state overlay
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .graphicsLayer {
                            scaleX = idleBreathScale
                            scaleY = idleBreathScale
                        }
                        .clip(GameShapes.Panel)
                        .gameFrame(borderColor, detailed = false)
                ) {
                    Image(
                        painter = painterResource(id = world.assets.enemyPortraitRes(enemy.kind)),
                        contentDescription = enemy.kind.displayName,
                        contentScale = ContentScale.Crop,
                        // A skin of Voltéria shows its profile's portrait in its era's tint (B4.9).
                        colorFilter = world.assets.enemyVisualSpec(enemy.kind).tint?.colorFilter,
                        modifier = Modifier.fillMaxSize()
                    )

                    // Light hugs one edge of the medallion, leaving the painted face readable.
                    val overlayColor = when (effectiveAnimState) {
                        EnemyVisualAnimationState.CONTROLLED -> world.control.copy(alpha = 0.38f)
                        EnemyVisualAnimationState.GUARD_UP -> world.defense.copy(alpha = 0.25f)
                        EnemyVisualAnimationState.PHASE_2_TRANSITION -> world.attack.copy(alpha = 0.28f)
                        EnemyVisualAnimationState.HIT_IMPACT -> world.secondary.copy(alpha = 0.45f)
                        EnemyVisualAnimationState.DEFEATED -> world.background.copy(alpha = .67f)
                        else -> Color.Transparent
                    }
                    if (overlayColor != Color.Transparent) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Brush.horizontalGradient(listOf(Color.Transparent, overlayColor)))
                        )
                    }

                    // Corner visual state icon
                    Box(Modifier.align(Alignment.BottomEnd).padding(3.dp)) {
                        when (effectiveAnimState) {
                            EnemyVisualAnimationState.CONTROLLED -> RoleIcon(CardType.CONTROL, Modifier.size(14.dp), world.control)
                            EnemyVisualAnimationState.GUARD_UP -> RoleIcon(CardType.GUARD, Modifier.size(14.dp), world.defense)
                            EnemyVisualAnimationState.PHASE_2_TRANSITION -> CombatGlyphIcon(CombatGlyph.EMBER, world.attack, Modifier.size(14.dp))
                            EnemyVisualAnimationState.PREPARE_INTENTION -> RoleIcon(CardType.ATTACK, Modifier.size(14.dp), world.attack)
                            EnemyVisualAnimationState.DEFEATED -> CombatGlyphIcon(CombatGlyph.DOWN, world.muted, Modifier.size(14.dp))
                            else -> Unit
                        }
                    }
                }

                // Right column: Name, HP bar, Intention & Charge
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = enemy.kind.displayName,
                                color = if (enemy.isAlive) world.text else world.muted,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.sp
                            )
                            if (enemy.isPhase2 && enemy.isAlive) {
                                GameSurface(
                                    color = world.attack,
                                    shape = GameShapes.Panel
                                ) {
                                    Text(
                                        text = "FASE 2",
                                        color = world.text,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                    )
                                }
                            }
                            if (!enemy.isAlive) {
                                Text(
                                    text = "Derrotado",
                                    color = world.muted,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (enemy.guard > 0 && enemy.isAlive) {
                                GameSurface(
                                    color = world.defense,
                                    shape = GameShapes.Panel
                                ) {
                                    Text(
                                        text = "${enemy.guard} Guarda",
                                        color = world.text,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = "${enemy.hp}/${enemy.maxHp} Vida",
                                color = world.text,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    LinearProgressIndicator(
                        progress = { hpFraction },
                        color = if (enemy.isPhase2) world.attack else world.secondary,
                        trackColor = world.track,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(GameShapes.Panel)
                    )

                    if (enemy.isAlive) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            EnemyIntentionLine(enemy, formatAnimatedEnemyIntentionText(enemy, rules), false, Modifier.weight(1f))

                            if (enemy.kind.isBossOrElite) {
                                Row(Modifier.padding(start = 6.dp), verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                    CombatGlyphIcon(CombatGlyph.CHARGE, world.accent, Modifier.size(12.dp))
                                    Text("Carga ${enemy.charge}/3", color = world.accent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            if (enemy.isAlive) {
                val statuses = buildList {
                    if (enemy.scorchStacks > 0) {
                        add("Chamuscar ×${enemy.scorchStacks} (+${enemy.scorchStacks * rules.scorchPctPerStack}%, ${enemy.scorchTurnsRemaining}t)")
                    }
                    if (enemy.hasShatter) {
                        add("Estilhaçar (+${rules.shatterBonusPct}% próx. Ataque)")
                    }
                    if (enemy.isControlledThisTurn || enemy.currentIntention.isCancelled) {
                        add("Intenção Cancelada")
                    }
                    if (enemy.resistanceUntilEndOfTurn >= turnNumber) {
                        add("Resistência até fim do T${enemy.resistanceUntilEndOfTurn}")
                    }
                    if (enemy.permanentAttackBonus > 0) {
                        add("Uivo +${enemy.permanentAttackBonus}")
                    }
                    if (enemy.specialMitigationPoints > 0) {
                        add("Especial enfraquecido")
                    }
                    // Sentença em Contagem (0.6.0 Etapa 5): who marked it; it detonates at the end of the turn.
                    delayedMarkDescriptionPt(enemy)?.let { add(it) }
                }

                if (statuses.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = statuses.joinToString(" · "),
                        color = world.accent.copy(alpha = 0.92f),
                        fontSize = 11.sp
                    )
                }

                // If a single-target card is currently selected, show 1-tap target action bar right on the enemy!
                if (quickTargetPreview != null && onQuickTargetClick != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    GameSurface(
                        color = world.accent.copy(alpha = 0.18f),
                        shape = GameShapes.Panel,
                        border = BorderStroke(1.dp, world.accent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onQuickTargetClick() }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val dmgDetail = if (quickTargetPreview.absorbedByGuard > 0) {
                                "${quickTargetPreview.receivedDamage} dano (${quickTargetPreview.absorbedByGuard} Guarda, ${quickTargetPreview.hpLost} Vida${if (quickTargetPreview.overkillDamage > 0) ", ${quickTargetPreview.overkillDamage} excesso" else ""})"
                            } else {
                                "${quickTargetPreview.receivedDamage} dano previsto"
                            }
                            Text(
                                text = "Escolher este alvo: $dmgDetail",
                                color = world.accent,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Escolher",
                                color = world.text,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * "40%": the cut of an announced Especial, from the engine's points and the catalogue's percentage. Only where the Quebra em Dupla exists
 * (5.0-J.5), since there the announced number must show the break; the other rulesets keep their text. Null = nothing to show.
 */
internal fun specialCutPctPt(enemy: EnemyCombatState, rules: RulesetConfig?): String? =
    if (rules?.duoBreak == null || !enemy.currentIntention.isSpecial || enemy.specialMitigationPoints <= 0) null
    else "${minOf(rules.specialMitigationMaxPoints, enemy.specialMitigationPoints) * rules.specialMitigationPctPerChargeRemoved}%"

fun formatAnimatedEnemyIntentionText(enemy: EnemyCombatState, rules: RulesetConfig? = null): String {
    val intention = enemy.currentIntention
    val cut = specialCutPctPt(enemy, rules)
    if (enemy.isControlledThisTurn || intention.isCancelled) {
        return "${intention.titlePt}: Intenção cancelada neste turno"
    }
    val parts = mutableListOf<String>()
    if (intention.damageComponents.isNotEmpty()) {
        val hitsDesc = intention.damageComponents.joinToString(" · ") { comp ->
            val shownDmg = "${comp.basePlusFuriaDamage} em ${comp.targetHeroId.displayName}" +
                if (cut != null) " com corte de $cut" else if (intention.isSpecial && enemy.specialMitigationPoints > 0) " antes da mitigação" else ""
            if (comp.appliesSoot) "$shownDmg + Fuligem" else shownDmg
        }
        parts.add("${intention.titlePt}: $hitsDesc")
    }
    if (intention.guardGain > 0) {
        parts.add("${intention.titlePt}: +${intention.guardGain} Guarda")
    }
    if (intention.permanentAttackBuffGain > 0) {
        parts.add("${intention.titlePt}: +${intention.permanentAttackBuffGain} nos próximos golpes")
    }
    if (intention.immediateChargeGain > 0) {
        parts.add("+${intention.immediateChargeGain} Carga")
    }
    return parts.joinToString(" · ").ifEmpty { intention.titlePt }
}

/** Versão enxuta para exibição na arena de combate (o texto completo permanece em [formatAnimatedEnemyIntentionText] para TalkBack). */
fun compactEnemyIntentionPt(enemy: EnemyCombatState, rules: RulesetConfig? = null): String {
    val intention = enemy.currentIntention
    val cut = specialCutPctPt(enemy, rules)
    if (enemy.isControlledThisTurn || intention.isCancelled) return "Cancelado"
    val parts = mutableListOf<String>()
    if (intention.damageComponents.isNotEmpty()) {
        val hits = intention.damageComponents.joinToString(" · ") { comp ->
            val target = comp.targetHeroId.displayName
            val dmg = "${comp.basePlusFuriaDamage} → $target" +
                if (cut == null && intention.isSpecial && enemy.specialMitigationPoints > 0) " (mitig.)" else ""
            if (comp.appliesSoot) "$dmg + Fuligem" else dmg
        }
        parts.add(if (cut == null) hits else "$hits (-$cut)")
    }
    if (intention.guardGain > 0) parts.add("+${intention.guardGain} Guarda")
    if (intention.permanentAttackBuffGain > 0) parts.add("+${intention.permanentAttackBuffGain} Dano")
    if (intention.immediateChargeGain > 0) parts.add("+${intention.immediateChargeGain} Carga")
    return parts.joinToString(" · ").ifEmpty { intention.titlePt }
}

/**
 * Compact Next-Step Guidance & Contextual Help Strip.
 */
@Composable
fun NextStepGuidanceAndHelpStrip(
    guidance: NextStepGuidance,
    hasLastTurnHistory: Boolean,
    onOpenHelpTopic: (ContextualHelpTopic) -> Unit,
    onOpenLastTurnHistory: () -> Unit
) {
    val world = LocalWorldVisualTheme.current
    var expanded by remember { mutableStateOf(false) }
    GameSurface(
        color = world.surface,
        shape = GameShapes.Panel,
        border = BorderStroke(
            width = 1.dp,
            color = if (guidance.canConfirmImmediately) world.accent else world.muted.copy(alpha = 0.4f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = guidance.stepTitlePt,
                    color = world.accent,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (hasLastTurnHistory) {
                    TextButton(onClick = onOpenLastTurnHistory) {
                        Text("Histórico", color = world.text, fontSize = 11.sp)
                    }
                }
                IconButton(
                    onClick = { expanded = !expanded },
                    modifier = Modifier.semantics {
                        contentDescription = if (expanded) "Fechar ajuda rápida" else "Abrir ajuda rápida"
                    }
                ) {
                    Text(if (expanded) "×" else "?", color = world.accent, fontSize = 18.sp)
                }
            }
            if (expanded) {
                Text(
                    text = guidance.stepSubtitlePt,
                    color = world.text,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
                val quickTopics = listOf(
                    ContextualHelpTopic.FUSAO to "? Fusão",
                    ContextualHelpTopic.PONTE to "? Ponte",
                    ContextualHelpTopic.CENTELHAS to "? Centelhas",
                    ContextualHelpTopic.SLOT_U to "? Supremo",
                    ContextualHelpTopic.INTENCOES to "? Intenções",
                    ContextualHelpTopic.ESTADOS to "? Estados"
                )
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    for ((topic, label) in quickTopics) {
                        TextButton(onClick = { onOpenHelpTopic(topic) }) {
                            Text(label, color = world.text, fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Interactive Plan Strip (`M`, `1`, `2`, `3`, `Descarte`) allowing 1-tap undo on any planned slot
 * without opening a modal.
 */
@Composable
fun InteractivePlanStrip(
    activeHero: HeroCombatState,
    rules: RulesetConfig,
    currentPlan: HeroTurnPlan,
    onClearFreeMove: () -> Unit,
    onClearPaidSlot: (Int) -> Unit,
    onClearFreeDiscard: () -> Unit,
    onClearAll: () -> Unit
) {
    val world = LocalWorldVisualTheme.current
    val paid = currentPlan.normalizedPaidActions()
    val hasFreeMove = currentPlan.freeMove?.verb == ActionVerb.FREE_MOVE
    val hasAnyPlanned = hasFreeMove ||
        paid.any { it.verb != ActionVerb.PASS } ||
        currentPlan.freeDiscardPhysicalCardId != null

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Free Move Slot M
        val freeMoveLabel = when {
            activeHero.hasSootCurrentTurn -> "M: Fuligem"
            hasFreeMove -> {
                val originId = currentPlan.freeMove?.originPhysicalCardId
                val stack = originId?.let { activeHero.findStackByPhysicalId(it) }
                val shortName = stack?.let { RulesetCatalogue.cardDefinition(it.abilityId, rules).namePt.take(10) } ?: "Mover"
                "M: $shortName ✕"
            }
            else -> "M: Livre"
        }
        GameSurface(
            color = if (hasFreeMove) world.outline else world.surface,
            shape = GameShapes.Panel,
            border = BorderStroke(
                1.dp,
                if (hasFreeMove) world.accent else world.muted.copy(alpha = 0.35f)
            ),
            modifier = if (hasFreeMove) Modifier.clickable { onClearFreeMove() } else Modifier
        ) {
            Text(
                text = freeMoveLabel,
                color = if (hasFreeMove) world.accent else world.muted,
                fontSize = 11.sp,
                fontWeight = if (hasFreeMove) FontWeight.Bold else FontWeight.Normal,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }

        // Paid Slots 1, 2, 3
        for ((idx, act) in paid.withIndex()) {
            val isFilled = act.verb != ActionVerb.PASS
            val slotText = if (!isFilled) {
                "${idx + 1}: Livre"
            } else {
                val shortDesc = when (act.verb) {
                    ActionVerb.ULTIMATE -> "Supremo U"
                    ActionVerb.BRIDGE -> "Ponte"
                    ActionVerb.PAID_MOVE -> "Mover"
                    ActionVerb.PLAY -> {
                        val st = act.originPhysicalCardId?.let { activeHero.findStackByPhysicalId(it) }
                        st?.let { RulesetCatalogue.cardDefinition(it.abilityId, rules).namePt.take(11) } ?: "Jogar"
                    }
                    else -> "Ação"
                }
                "${idx + 1}: $shortDesc ✕"
            }
            GameSurface(
                color = if (isFilled) world.outline else world.surface,
                shape = GameShapes.Panel,
                border = BorderStroke(
                    1.dp,
                    if (isFilled) world.accent else world.muted.copy(alpha = 0.35f)
                ),
                modifier = if (isFilled) Modifier.clickable { onClearPaidSlot(idx) } else Modifier
            ) {
                Text(
                    text = slotText,
                    color = if (isFilled) world.text else world.muted,
                    fontSize = 11.sp,
                    fontWeight = if (isFilled) FontWeight.Bold else FontWeight.Normal,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        // Optional Free Discard chip
        if (currentPlan.freeDiscardPhysicalCardId != null) {
            GameSurface(
                color = world.dangerSurface,
                shape = GameShapes.Panel,
                border = BorderStroke(1.dp, world.secondary),
                modifier = Modifier.clickable { onClearFreeDiscard() }
            ) {
                Text(
                    text = "Desc. Fim ✕",
                    color = world.text,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        if (hasAnyPlanned) {
            Text(
                text = "Refazer plano",
                color = world.secondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .padding(start = 4.dp)
                    .clickable { onClearAll() }
            )
        }
    }
}

/**
 * Contextual Help Modal covering Ponte, Fusão, Centelhas, Slot U, Intenções, and Estados.
 */
@Composable
fun ContextualHelpModal(
    initialTopic: ContextualHelpTopic = ContextualHelpTopic.FUSAO,
    rules: RulesetConfig,
    onDismiss: () -> Unit,
    /** Name of the Ponte the pair plays in this fight ([br.com.ressonancia.core.rules.GameEngine.bridgeNameInPlay]); null: catalogue texts. */
    bridgeNamePt: String? = null,
    /** The enemies of this fight: the intentions' example names a special that is really there ([intentionsHelpPt]); empty keeps the text. */
    enemies: List<br.com.ressonancia.core.model.EnemyCombatState> = emptyList(),
    /** Opens on the "Rede e Sobrecarga" tab (the Rede meter was tapped); only in a fight with the era rule. */
    initialOverload: Boolean = false
) {
    val world = LocalWorldVisualTheme.current
    var selectedTopic by remember(initialTopic) { mutableStateOf(initialTopic) }
    // Sobrecarga (0.6.0 Etapa 4): the era's rule in one sentence, as one more tab, only where the fight has a Rede.
    val overloadRule = overloadRuleOf(rules)
    var overloadSelected by remember(initialOverload) { mutableStateOf(initialOverload && overloadRule != null) }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        ExcludeDialogFromScrollCapture()
        GameSurface(
            color = world.surfaceRaised,
            shape = GameShapes.Panel,
            border = BorderStroke(1.5.dp, world.accent),
            modifier = Modifier.fillMaxWidth(0.94f).fillMaxHeight(0.85f)
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Vamos combinar as jogadas",
                        modifier = Modifier.weight(1f),
                        color = world.accent,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 17.sp
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.semantics { contentDescription = "Fechar" }) {
                        Text("✕", color = world.muted, fontSize = 18.sp)
                    }
                }

                // Topic Tabs
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (overloadRule != null) FilterChip(
                        selected = overloadSelected,
                        onClick = { overloadSelected = true },
                        label = { Text(OVERLOAD_HELP_TITLE_PT, fontSize = 12.sp) },
                        modifier = Modifier.testTag("help-topic-overload")
                    )
                    for (topic in ContextualHelpTopic.entries) {
                        FilterChip(
                            selected = !overloadSelected && selectedTopic == topic,
                            onClick = { selectedTopic = topic; overloadSelected = false },
                            label = { Text(topic.coopTitle(bridgeNamePt), fontSize = 12.sp) }
                        )
                    }
                }

                GameSurface(
                    color = world.background,
                    shape = GameShapes.Panel,
                    border = BorderStroke(1.dp, world.gold.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (overloadSelected && overloadRule != null) {
                            Text(OVERLOAD_HELP_TITLE_PT, color = world.accent, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text(overloadRulePt(overloadRule), color = world.text, fontSize = 13.sp, lineHeight = 18.sp,
                                modifier = Modifier.testTag("help-overload-rule"))
                            Text("Para combinar: $OVERLOAD_TIP_PT", color = world.accent.copy(alpha = 0.92f), fontSize = 12.sp, lineHeight = 17.sp)
                        } else {
                        Text(
                            text = "${selectedTopic.coopTitle(bridgeNamePt)} (${selectedTopic.badgePt(rules).replace("Debuffs", "Efeitos")})",
                            color = world.accent,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                        Text(
                            text = selectedTopic.coopSummary(rules, enemies),
                            color = world.text,
                            fontSize = 13.sp,
                            lineHeight = 18.sp
                        )
                        Text(
                            text = "Para combinar: ${selectedTopic.coopTip(rules, bridgeNamePt)}",
                            color = world.accent.copy(alpha = 0.92f),
                            fontSize = 12.sp,
                            lineHeight = 17.sp
                        )
                        }
                    }
                }

                GameButton(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = world.accent,
                        contentColor = contentOn(world.accent)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Text("Voltar à luta", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

/**
 * Saved Turn Playback Sequencer & Synergy Contribution Modal.
 * Plays engine-confirmed `causeAndEffectSteps` in sequence, supports speed (`1x`/`2x`), pause,
 * skip, text history, and resumes cleanly from `activeStepIndex` if the app was closed mid-sequence.
 */
private enum class PlaybackDetails { NONE, TIMELINE, SYNERGY, RAW_LOG }

@Composable
fun TurnResolutionSequencerDialog(
    result: TurnResolutionResult,
    activeStepIndex: Int,
    speedMultiplier: Int,
    reducedMotionEnabled: Boolean,
    isHistoricalReview: Boolean = false,
    onUpdateStepIndex: (Int) -> Unit,
    onToggleSpeedMultiplier: (Int) -> Unit,
    onSkipToEnd: () -> Unit,
    onPlaySoundCue: (PlaybackSoundCue) -> Unit,
    onContinue: () -> Unit
) {
    val world = LocalWorldVisualTheme.current
    val steps = result.causeAndEffectSteps
    val totalSteps = steps.size
    var isPlaying by remember(result.resultId) {
        mutableStateOf(!reducedMotionEnabled && !isHistoricalReview && activeStepIndex < totalSteps)
    }
    var details by remember(result.resultId) { mutableStateOf(PlaybackDetails.NONE) }

    // If reducedMotionEnabled is active on first open, jump step index to end so all results are immediately visible
    LaunchedEffect(reducedMotionEnabled, result.resultId) {
        if (reducedMotionEnabled && activeStepIndex < totalSteps && !isHistoricalReview) {
            onSkipToEnd()
        }
    }

    // Sequencer auto-advance loop
    LaunchedEffect(activeStepIndex, isPlaying, speedMultiplier, reducedMotionEnabled, totalSteps) {
        if (!isPlaying || reducedMotionEnabled || totalSteps == 0) return@LaunchedEffect
        if (activeStepIndex < totalSteps) {
            val currentStep = steps[activeStepIndex]
            onPlaySoundCue(currentStep.soundCue)
            val delayMs = if (speedMultiplier >= 2) 480L else 950L
            delay(delayMs)
            onUpdateStepIndex(activeStepIndex + 1)
        } else {
            isPlaying = false
        }
    }

    val displayedStepIndex = when {
        totalSteps == 0 -> -1
        activeStepIndex in 0 until totalSteps -> activeStepIndex
        else -> totalSteps - 1
    }
    val currentStep = if (displayedStepIndex in steps.indices) steps[displayedStepIndex] else null
    val visibleStepsCount = if (reducedMotionEnabled || activeStepIndex >= totalSteps) {
        totalSteps
    } else {
        (activeStepIndex + 1).coerceAtMost(totalSteps)
    }

    Dialog(
        onDismissRequest = onContinue,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        GameDialogMotion(reducedMotionEnabled)
        ExcludeDialogFromScrollCapture()
        GameSurface(
            color = world.surfaceRaised,
            shape = GameShapes.Panel,
            border = BorderStroke(1.5.dp, world.accent),
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.90f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = if (isHistoricalReview) "Rever turno ${result.turnNumber}"
                        else "A dupla em ação · Turno ${result.turnNumber}",
                    color = world.accent,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (activeStepIndex >= totalSteps || totalSteps == 0) {
                            "Turno concluído · $totalSteps momentos"
                        } else {
                            "Passo ${displayedStepIndex + 1} de $totalSteps"
                        },
                        color = world.muted,
                        fontSize = 12.sp,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = { onToggleSpeedMultiplier(if (speedMultiplier == 1) 2 else 1) }) {
                        Text("${speedMultiplier}x", color = world.text)
                    }
                    TextButton(onClick = {
                        details = if (details == PlaybackDetails.NONE) PlaybackDetails.TIMELINE else PlaybackDetails.NONE
                    }) {
                        Text(if (details == PlaybackDetails.NONE) "Detalhes" else "Fechar", color = world.accent)
                    }
                }

                // Sequencer Control Strip (Play/Pause, Prev, Next, Skip)
                if (totalSteps > 0) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(world.background, GameShapes.Panel)
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = {
                                isPlaying = false
                                val target = maxOf(0, displayedStepIndex - 1)
                                onUpdateStepIndex(target)
                                steps.getOrNull(target)?.let { onPlaySoundCue(it.soundCue) }
                            },
                            enabled = displayedStepIndex > 0,
                            modifier = Modifier.semantics { contentDescription = "Evento anterior" }
                        ) {
                            CombatGlyphIcon(CombatGlyph.PREVIOUS, world.text, Modifier.size(15.dp))
                        }

                        TextButton(
                            onClick = {
                                if (activeStepIndex >= totalSteps) {
                                    onUpdateStepIndex(0)
                                    isPlaying = true
                                } else {
                                    isPlaying = !isPlaying
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            val playLabel = when {
                                activeStepIndex >= totalSteps -> "↻ Rever"
                                isPlaying -> "Pausar"
                                else -> "Assistir"
                            }
                            Text(playLabel, color = world.accent, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }

                        IconButton(
                            onClick = {
                                isPlaying = false
                                val nextIdx = minOf(totalSteps, displayedStepIndex + 1)
                                onUpdateStepIndex(nextIdx)
                                steps.getOrNull(nextIdx)?.let { onPlaySoundCue(it.soundCue) }
                            },
                            enabled = activeStepIndex < totalSteps,
                            modifier = Modifier.semantics { contentDescription = "Próximo evento" }
                        ) {
                            CombatGlyphIcon(CombatGlyph.NEXT, world.text, Modifier.size(15.dp))
                        }

                        if (activeStepIndex < totalSteps) {
                            TextButton(
                                onClick = {
                                    isPlaying = false
                                    onSkipToEnd()
                                },
                                contentPadding = PaddingValues(horizontal = 4.dp)
                            ) {
                                Text("Pular", color = world.secondary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                    }
                }

                // Active Step Visual Stage (Card Movement + Cause & Effect Highlight)
                if (currentStep != null) {
                    ActiveStepStageCard(
                        step = currentStep,
                        targetEnemyName = currentStep.targetEnemyId?.let { targetId ->
                            result.nextState.enemies.firstOrNull { it.instanceId == targetId }?.kind?.displayName
                        },
                        speedMultiplier = speedMultiplier,
                        reducedMotionEnabled = reducedMotionEnabled
                    )
                }

                if (details != PlaybackDetails.NONE) {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        PlaybackDetails.entries.filter { it != PlaybackDetails.NONE }.forEach { tab ->
                            FilterChip(
                                selected = details == tab,
                                onClick = { details = tab },
                                label = { Text(when (tab) {
                                    PlaybackDetails.TIMELINE -> "Linha do tempo"
                                    PlaybackDetails.SYNERGY -> "A dupla"
                                    PlaybackDetails.RAW_LOG -> "Log bruto"
                                    PlaybackDetails.NONE -> ""
                                }) }
                            )
                        }
                    }
                }
                Column(
                    modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    when (details) {
                        PlaybackDetails.NONE -> {
                            Text(
                                text = currentStep?.effectSummaryPt ?: result.headlineSummariesPt.lastOrNull().orEmpty(),
                                color = world.text,
                                fontSize = 14.sp,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        PlaybackDetails.SYNERGY -> SynergyContributionCard(summary = result.contributionSummary)
                        PlaybackDetails.RAW_LOG -> {
                            for (line in result.headlineSummariesPt) {
                                Text("• $line", color = world.text, fontSize = 12.sp)
                            }
                        }
                        PlaybackDetails.TIMELINE -> {
                            Text(
                                "Eventos confirmados ($visibleStepsCount/$totalSteps)",
                                color = world.accent,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                            for (idx in 0 until visibleStepsCount) {
                                val step = steps[idx]
                                GameSurface(
                                    color = if (idx == displayedStepIndex) world.outline else world.background,
                                    shape = GameShapes.Panel,
                                    modifier = Modifier.fillMaxWidth().clickable {
                                        isPlaying = false
                                        onUpdateStepIndex(idx)
                                        onPlaySoundCue(step.soundCue)
                                    }
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text(
                                            "${idx + 1}. ${step.causeTitlePt} · ${cardMovementBadgeText(step.cardMovementKind)}",
                                            color = world.accent,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp
                                        )
                                        Text(step.effectSummaryPt, color = world.text, fontSize = 12.sp)
                                        if (step.physicalCardIds.isNotEmpty()) {
                                            Text(
                                                "IDs: ${step.physicalCardIds.joinToString(", ")}",
                                                color = world.muted,
                                                fontSize = 10.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Bottom Continue Button
                GameButton(
                    onClick = onContinue,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = world.accent,
                        contentColor = contentOn(world.accent)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Text(
                        text = if (isHistoricalReview) "Fechar histórico" else "Próximo passo",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }
            }
        }
    }
}

private fun CardMotionEndpoint.labelPt(): String = when (zone) {
    CardMotionZone.DRAW_PILE -> "Monte"
    CardMotionZone.HAND -> "Mão ${heroId?.displayName ?: ""} · ${handIndex?.let { "posição ${it + 1}" } ?: "posição confirmada"}"
    CardMotionZone.ACTION_SLOT -> "Ação ${slotLabel ?: "?"}"
    CardMotionZone.DISCARD_PILE -> "Descarte${heroId?.let { " de ${it.displayName}" } ?: ""}"
    CardMotionZone.EXILE_PILE -> "Exílio${heroId?.let { " de ${it.displayName}" } ?: ""}"
}

private fun CardMotionEndpoint.trackFraction(actor: HeroId?): Float = when (zone) {
    CardMotionZone.DRAW_PILE -> 0f
    CardMotionZone.HAND -> if (heroId != null && actor != null && heroId != actor) {
        0.88f
    } else {
        0.08f + ((handIndex ?: 0).coerceIn(0, 5) * 0.12f)
    }
    CardMotionZone.ACTION_SLOT -> 0.84f
    CardMotionZone.DISCARD_PILE -> 0.94f
    CardMotionZone.EXILE_PILE -> 1f
}

internal fun CardMotion.presentationBranches(): List<CardMotion> {
    if (to.zone != CardMotionZone.DISCARD_PILE && to.zone != CardMotionZone.EXILE_PILE) return listOf(this)
    if (destinationOwnerByPhysicalCardId.isEmpty()) return listOf(this)
    val byOwner = physicalCardIds.groupBy { destinationOwnerByPhysicalCardId[it] }
    if (byOwner.keys.any { it == null }) return emptyList()
    return byOwner.map { (owner, ids) ->
        copy(physicalCardIds = ids, to = to.copy(heroId = owner))
    }
}

@Composable
private fun ActiveStepStageCard(
    step: CauseAndEffectEntry,
    targetEnemyName: String?,
    speedMultiplier: Int,
    reducedMotionEnabled: Boolean
) {
    val world = LocalWorldVisualTheme.current
    val motion = remember(step.stepIndex, step.causeTitlePt) { Animatable(0f) }
    LaunchedEffect(motion, reducedMotionEnabled, speedMultiplier) {
        motion.snapTo(if (reducedMotionEnabled) 1f else 0f)
        if (!reducedMotionEnabled) motion.animateTo(1f, tween(durationMillis = if (speedMultiplier >= 2) 300 else 560))
    }
    val confirmedMotion = step.cardMotion
    val visibleMotions = confirmedMotion?.presentationBranches().orEmpty()
    val motionIds = confirmedMotion?.physicalCardIds ?: step.physicalCardIds
    val targetName = targetEnemyName ?: step.targetHeroId?.displayName
    GameSurface(
        color = world.outline.copy(alpha = 0.9f),
        shape = GameShapes.Panel,
        border = BorderStroke(1.5.dp, world.accent),
        modifier = Modifier.fillMaxWidth().semantics {
            contentDescription = buildString {
                append("${step.causeTitlePt}. ${step.effectSummaryPt}")
                visibleMotions.forEach { append(" ${it.from.labelPt()} para ${it.to.labelPt()}.") }
                if (motionIds.isNotEmpty()) append(" Cartas físicas ${motionIds.joinToString()}.")
            }
        }
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = step.causeTitlePt,
                color = world.text,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            visibleMotions.forEach { visibleMotion ->
                val route = visibleMotion.from.labelPt() to visibleMotion.to.labelPt()
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(route.first, color = world.muted, fontSize = 11.sp)
                    Text(route.second, color = world.accent, fontSize = 11.sp)
                }
                BoxWithConstraints(
                    modifier = Modifier.fillMaxWidth().height(50.dp).background(world.background, GameShapes.Panel)
                ) {
                    val travel = (maxWidth - 68.dp).coerceAtLeast(0.dp)
                    val fromX = visibleMotion.from.trackFraction(step.actorHeroId)
                    val toX = visibleMotion.to.trackFraction(step.actorHeroId)
                    Row(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        repeat(6) { index ->
                            Text(
                                text = (index + 1).toString(),
                                color = world.muted.copy(alpha = 0.45f),
                                fontSize = 10.sp
                            )
                        }
                    }
                    GameSurface(
                        color = world.accent,
                        shape = GameShapes.Panel,
                        shadowElevation = if (reducedMotionEnabled) 0.dp else 6.dp,
                        modifier = Modifier
                            .size(width = 68.dp, height = 44.dp)
                            .align(Alignment.CenterStart)
                            .graphicsLayer {
                                translationX = travel.toPx() * (fromX + (toX - fromX) * motion.value)
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = visibleMotion.physicalCardIds.firstOrNull()?.let { id ->
                                    "#${id.takeLast(5)}${if (visibleMotion.physicalCardIds.size > 1) " ×${visibleMotion.physicalCardIds.size}" else ""}"
                                } ?: "Carta",
                                color = world.onAccent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
            if (targetName != null || step.damageToHp > 0 || step.damageToGuard > 0 ||
                step.guardGained > 0 || step.cancelledIntention || step.sparksGained > 0
            ) {
                val feedback = buildList {
                    if (step.damageToHp > 0) add("−${step.damageToHp} Vida")
                    if (step.damageToGuard > 0) add("−${step.damageToGuard} Guarda")
                    if (step.guardGained > 0) add("+${step.guardGained} Guarda")
                    if (step.cancelledIntention) add("Intenção cancelada")
                    if (step.sparksGained > 0) add("+${step.sparksGained} Centelha")
                }.joinToString(" · ")
                GameSurface(
                    color = world.background,
                    shape = GameShapes.Panel,
                    modifier = Modifier.fillMaxWidth().graphicsLayer {
                        scaleX = 0.96f + 0.04f * motion.value
                        scaleY = 0.96f + 0.04f * motion.value
                    }
                ) {
                    Text(
                        text = listOfNotNull(targetName, feedback.takeIf { it.isNotBlank() }).joinToString(" · "),
                        color = world.accent,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(8.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SynergyContributionCard(summary: TurnContributionSummary) {
    val world = LocalWorldVisualTheme.current
    GameSurface(
        color = world.background,
        shape = GameShapes.Panel,
        border = BorderStroke(1.dp, world.gold.copy(alpha = 0.65f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "O que vocês fizeram juntos: ${summary.agencyHeadlinePt.ifBlank { "Cada jogada contou" }}",
                color = world.accent,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp
            )
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HeroContributionColumn(
                    contrib = summary.rhen,
                    modifier = Modifier.fillMaxWidth()
                )
                HeroContributionColumn(
                    contrib = summary.ilsa,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun HeroContributionColumn(
    contrib: HeroTurnContribution,
    modifier: Modifier = Modifier
) {
    val world = LocalWorldVisualTheme.current
    GameSurface(
        color = world.surface,
        shape = GameShapes.Panel,
        border = BorderStroke(1.dp, world.muted.copy(alpha = 0.3f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = "${contrib.heroId.displayName} · ${contrib.actionsExecuted} jogada(s)",
                color = world.accent,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 12.sp
            )
            Text(
                text = "${contrib.damageToEnemyHp} Vida · ${contrib.damageToEnemyGuard} Guarda inimiga · ${contrib.overkillDamageToEnemy} excesso",
                color = world.text,
                fontSize = 10.sp
            )
            Text(
                text = "Guarda criada: ${contrib.guardGrantedOrGained} · Dano barrado: ${contrib.damageAbsorbedByOwnGuard}",
                color = world.text,
                fontSize = 10.sp
            )
            Text(
                text = "Intenções impedidas: ${contrib.intentionsCancelled} · Cartas enviadas: ${contrib.bridgeCardsSent}",
                color = world.text,
                fontSize = 10.sp
            )
            Text(
                text = "✦ Centelhas: +${contrib.sparksGained} · Fusões: ${contrib.mergesTriggered}",
                color = world.muted,
                fontSize = 10.sp
            )
        }
    }
}

private fun cardMovementBadgeText(kind: CardMovementAnimationKind): String = when (kind) {
    CardMovementAnimationKind.DRAW -> "Compra"
    CardMovementAnimationKind.MOVE -> "⇄ Movimento"
    CardMovementAnimationKind.MERGE -> "Fusão"
    CardMovementAnimationKind.PROMOTE -> "Promoção"
    CardMovementAnimationKind.BRIDGE_SEND -> "Ponte"
    CardMovementAnimationKind.PLAY -> "Carta Jogada"
    CardMovementAnimationKind.DISCARD -> "Descarte"
    CardMovementAnimationKind.EXILE -> "Supremo / Exílio"
    CardMovementAnimationKind.NONE -> "Evento"
}
