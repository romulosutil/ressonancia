package br.com.ressonancia.prototype.ui

import br.com.ressonancia.core.rules.EloPromotionRules
import br.com.ressonancia.core.rules.CardPlayTargets
import br.com.ressonancia.core.rules.PlayTargetKind

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import androidx.compose.ui.unit.IntOffset
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.ContextualHelpTopic
import br.com.ressonancia.core.rules.GameEngine
import br.com.ressonancia.core.rules.PlanAssistanceRules
import br.com.ressonancia.core.rules.CardActionEvaluation
import br.com.ressonancia.prototype.ExcludeDialogFromScrollCapture
import kotlin.math.roundToInt

@Composable
internal fun ExpandedCardDetailModal(
    combat: CombatState,
    activeHero: HeroCombatState,
    partnerPublic: PartnerPublicState,
    currentPlan: HeroTurnPlan,
    cardIndex: Int,
    onNavigateCard: (Int) -> Unit,
    onChooseAction: (PlannedAction) -> Unit,
    onUndoCardChoice: (String) -> Unit,
    onToggleFreeDiscard: (String) -> Unit,
    onDismiss: () -> Unit,
    onRequestMovePlacement: (ActionVerb, String) -> Unit = { _, _ -> },
    evaluationOverride: CardActionEvaluation? = null,
    interactionEnabled: Boolean = true
) {
    val world = LocalWorldVisualTheme.current
    val stack = activeHero.hand[cardIndex]
    val rules = RulesetCatalogue.configFor(combat)
    val cardDef = RulesetCatalogue.cardDefinition(stack.abilityId, rules)
    val rankSpec = cardDef.spec(stack.rank)
    val livingEnemies = remember(combat.enemies) { combat.enemies.filter { it.isAlive } }
    val enemyLabels = remember(combat.enemies) { combatEnemyLabelsPt(combat.enemies) }
    val cardOptions = remember(combat, activeHero.heroId, currentPlan, stack) {
        evaluationOverride ?: PlanAssistanceRules.evaluateCardOptions(
            combat,
            activeHero.heroId,
            currentPlan,
            stack,
            replacePaidMoveSlot = false
        )
    }
    // Elo choices follow the rank the card will have at its action slot (own earlier fusions included).
    val actionRankSpec = cardDef.spec(cardOptions.rank)
    // What the play aims at, read from the card's ops at that rank (Runa Bronze: an enemy, with no damage; Bigorna: who plays).
    val playKind = remember(stack.abilityId, cardOptions.rank, rules) { CardPlayTargets.kindOf(stack.abilityId, cardOptions.rank, rules) }

    var selectedEnemyId by remember(cardIndex, stack.primaryPhysicalId) {
        mutableStateOf(livingEnemies.firstOrNull()?.instanceId ?: "")
    }
    var selectedAllyHeroId by remember(cardIndex, stack.primaryPhysicalId) {
        mutableStateOf(activeHero.heroId)
    }
    var selectedPromotionIds by remember(cardIndex, stack.primaryPhysicalId, cardOptions.rank) {
        val eligible = partnerPublic.handView
            .filter { !it.inTransit && (EloPromotionRules.rankPromotable(actionRankSpec.promotionOnlyBronzeTargets, it.rank)) }
            .take(actionRankSpec.promotionMaxTargets)
            .map { it.primaryPhysicalId }
        mutableStateOf(eligible)
    }
    var detailsExpanded by remember(stack.primaryPhysicalId) { mutableStateOf(false) }
    val readerScroll = key(stack.primaryPhysicalId) { rememberScrollState() }

    val selectedEnemy = livingEnemies.firstOrNull { it.instanceId == selectedEnemyId } ?: livingEnemies.firstOrNull()
    val selectedEnemyLabel = selectedEnemy?.let { enemyLabels.getValue(it.instanceId) }.orEmpty()
    // A card with damage, or with a golpe adiado only (Sentença Bronze: "10 no fim do turno"), shows the core's preview of the hit.
    val hitPreview = cardOptions.enemyTargetPreviews.firstOrNull {
        (rankSpec.baseDamage > 0 || it.delayedDamage != null) && it.enemyId == selectedEnemy?.instanceId
    }

    val isAlreadyInPlan = remember(currentPlan, stack) {
        val inFree = currentPlan.freeMove?.originPhysicalCardId?.let { stack.containsPhysicalId(it) } == true
        val inPaid = currentPlan.normalizedPaidActions().any {
            val originId = it.originPhysicalCardId
            it.verb != ActionVerb.PASS && originId != null && stack.containsPhysicalId(originId)
        }
        inFree || inPaid
    }
    val isMarkedForFreeDiscard = currentPlan.freeDiscardPhysicalCardId?.let { stack.containsPhysicalId(it) } == true
    val directEnemyChoices = interactionEnabled && !isAlreadyInPlan && cardOptions.canPlay &&
        CardPlayTargets.choosesEnemy(playKind) && cardOptions.enemyTargetPreviews.size > 1

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        ExcludeDialogFromScrollCapture()
        GameSurface(
            color = world.surfaceRaised,
            shape = GameShapes.Panel,
            border = BorderStroke(1.5.dp, world.rank(stack.rank)),
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .fillMaxHeight(0.88f)
        ) {
            Column(Modifier.fillMaxSize()) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { onNavigateCard(cardIndex - 1) }, enabled = cardIndex > 0,
                        modifier = Modifier.semantics { contentDescription = "Ler carta anterior" }) {
                        Text("‹", color = if (cardIndex > 0) world.text else world.muted, fontSize = 24.sp)
                    }
                    Text("${cardIndex + 1} de ${activeHero.hand.size}", color = world.muted, fontSize = 13.sp,
                        textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                    IconButton(onClick = { onNavigateCard(cardIndex + 1) }, enabled = cardIndex < activeHero.hand.lastIndex,
                        modifier = Modifier.semantics { contentDescription = "Ler próxima carta" }) {
                        Text("›", color = if (cardIndex < activeHero.hand.lastIndex) world.text else world.muted, fontSize = 24.sp)
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.semantics { contentDescription = "Fechar" }) {
                        Text("×", color = world.text, fontSize = 22.sp)
                    }
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(readerScroll)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        GameCardFace(BattleCardVisual(stack.abilityId, stack.rank, activeHero.heroId, stack.members.map { it.id }, rules = rules),
                            Modifier.size(86.dp, 129.dp), compact = true)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(cardDef.namePt, color = world.text, fontSize = 20.sp,
                                fontWeight = FontWeight.Bold, fontFamily = GameDisplayFont)
                            Text("${stack.rank.displayName} · ${cardDef.cardType.displayName}",
                                color = world.rank(stack.rank), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    // State banners (Inspirada / Em trânsito)
                    if (stack.inspired) {
                        GameSurface(
                            color = world.inspiration.copy(alpha = 0.2f),
                            shape = GameShapes.Panel,
                            border = BorderStroke(1.dp, world.inspiration)
                        ) {
                            Text(
                                text = "Inspirada · só funde no próximo turno",
                                color = world.accent,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                    }
                    if (stack.inTransit) {
                        GameSurface(
                            color = world.dangerSurface,
                            shape = GameShapes.Panel,
                            border = BorderStroke(1.dp, world.secondary)
                        ) {
                            Text(
                                text = "Em trânsito · disponível no próximo turno",
                                color = world.text,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                    }

                    // Base Effect Text (16sp, lineHeight ~21sp per direcao_de_arte §5.6)
                    ParchmentPanel(Modifier.fillMaxWidth()) {
                        Text("1 AÇÃO · VALORES BASE", color = world.parchmentMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(6.dp))
                        Text(rankSpec.effectTextPt, color = world.onParchment, fontSize = 16.sp, lineHeight = 22.sp,
                            fontWeight = FontWeight.Medium)
                    }
                    // Gold Elo Exile Warning before choice (guia_de_textos_do_jogo.md line 124)
                    if (rankSpec.exilesEntireStackOnPlay) {
                        GameSurface(
                            color = world.warningSurface,
                            shape = GameShapes.Panel,
                            border = BorderStroke(1.dp, world.secondary)
                        ) {
                            Text(
                                text = "Ao jogar, a pilha inteira vai para o Exílio até o fim da luta.",
                                color = world.accent,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                    }

                    if (!directEnemyChoices && hitPreview != null && selectedEnemy != null) {
                        GameSurface(
                            color = world.background,
                            shape = GameShapes.Panel,
                            border = BorderStroke(1.dp, world.accent.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                // Sincronia (OP-1) and golpe adiado (OP-3): both values from the core ("12 · 18 em sincronia",
                                // "10 no fim do turno"); every other card keeps its line as it was.
                                val volteria = hasVolteriaPreview(hitPreview)
                                Text(
                                    text = if (volteria) "Prévia em $selectedEnemyLabel · ${enemyPreviewDamagePt(hitPreview)}"
                                        else "Prévia · ${hitPreview.predictedReceivedDamage} de dano em $selectedEnemyLabel",
                                    color = world.accent,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    modifier = if (!volteria) Modifier else Modifier.testTag("card-preview-volteria").semantics {
                                        contentDescription = "Prévia em $selectedEnemyLabel: " +
                                            enemyPreviewDamageDescriptionPt(hitPreview, activeHero.heroId.partner())
                                    }
                                )
                                if (hitPreview.predictedGuardAbsorbed > 0) Text(
                                    text = "${hitPreview.predictedGuardAbsorbed} na Guarda · ${hitPreview.predictedHpLost} na Vida",
                                    color = world.text,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }

                    if (directEnemyChoices || hitPreview != null) {
                        Text("Prévia pode mudar com a jogada da dupla.", color = world.muted, fontSize = 11.sp)
                    }

                    // Public-information risks for this choice (own plan breaking, partner Ponte ping, Elo fusion)
                    if (cardOptions.warningsPt.isNotEmpty() && !isAlreadyInPlan) {
                        GameSurface(
                            color = world.warningSurface,
                            shape = GameShapes.Panel,
                            border = BorderStroke(1.dp, world.secondary),
                            modifier = Modifier.fillMaxWidth().testTag("card-warnings")
                        ) {
                            Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                for (warning in cardOptions.warningsPt) {
                                    Text(text = "$warning", color = world.accent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }

                    // Target Selection Controls
                    if (!stack.inTransit) {
                        // A) Enemy Target Selector (if more than 1 living enemy and card targets 1 enemy)
                        if (!directEnemyChoices && CardPlayTargets.choosesEnemy(playKind) && livingEnemies.size > 1) {
                            Text(
                                text = "Inimigo da prévia",
                                color = world.accent,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                for (enemy in livingEnemies) {
                                    GameFilterChip(
                                        modifier = Modifier.fillMaxWidth(),
                                        selected = selectedEnemyId == enemy.instanceId,
                                        onClick = { selectedEnemyId = enemy.instanceId },
                                        label = {
                                            Text("${enemyLabels.getValue(enemy.instanceId)} (${enemy.hp} Vida)")
                                        }
                                    )
                                }
                            }
                        }

                        // B) Ally Hero Target Selector (a chosen hero: Véu Espelhado Bronze/Silver)
                        if (playKind == PlayTargetKind.CHOSEN_HERO) {
                            Text(
                                text = "Proteja um herói",
                                color = world.accent,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                for (hId in HeroId.entries) {
                                    val hState = combat.hero(hId)
                                    if (!hState.isFallen) {
                                        GameFilterChip(
                                            modifier = Modifier.fillMaxWidth(),
                                            selected = selectedAllyHeroId == hId,
                                            onClick = { selectedAllyHeroId = hId },
                                            label = { Text("${hId.displayName} (${hState.hp}/${hState.maxHp})") }
                                        )
                                    }
                                }
                            }
                        }

                        // C) Promotion Target Selector (the partner's public hand cards; Elo de Inspiração Silver/Gold), by the spec's data
                        if (playKind == PlayTargetKind.PROMOTION && actionRankSpec.promotionMaxTargets > 0) {
                            Text(
                                text = if (actionRankSpec.promotionMaxTargets == 1) "Promova uma carta da dupla"
                                    else "Promova até ${actionRankSpec.promotionMaxTargets} cartas da dupla",
                                color = world.accent,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                for (pCard in partnerPublic.handView) {
                                    val isEligible = !pCard.inTransit &&
                                        (EloPromotionRules.rankPromotable(actionRankSpec.promotionOnlyBronzeTargets, pCard.rank))
                                    val isSelected = pCard.primaryPhysicalId in selectedPromotionIds
                                    GameFilterChip(
                                        selected = isSelected,
                                        enabled = isEligible,
                                        onClick = {
                                            val mutable = selectedPromotionIds.toMutableList()
                                            if (isSelected) {
                                                mutable.remove(pCard.primaryPhysicalId)
                                            } else {
                                                if (mutable.size >= actionRankSpec.promotionMaxTargets) {
                                                    mutable.removeAt(0)
                                                }
                                                mutable.add(pCard.primaryPhysicalId)
                                            }
                                            selectedPromotionIds = mutable
                                        },
                                        label = {
                                            Text(
                                                "${pCard.positionIndex + 1} · ${rankStars(pCard.rank)} ${pCard.cardType.displayName}"
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // Unavailable Action Explanations (when blocked by Em trânsito, Fuligem, Elo limit, or full slots)
                    val unavailableNotes = buildList<String> {
                        cardOptions.playInvalidReasonPt?.let { add("Jogar: $it") }
                        if (cardOptions.isBridgeCard) {
                            cardOptions.bridgeInvalidReasonPt?.let { add("Ponte: $it") }
                        }
                        if (!cardOptions.canFreeMove && currentPlan.freeMove == null) {
                            cardOptions.freeMoveInvalidReasonPt?.let { add("M grátis: $it") }
                        }
                    }
                    if (!isAlreadyInPlan && unavailableNotes.isNotEmpty()) {
                        GameSurface(
                            color = world.dangerSurface,
                            shape = GameShapes.Panel,
                            border = BorderStroke(1.dp, world.secondary.copy(alpha = 0.6f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                for (note in unavailableNotes) {
                                    Text(
                                        text = "$note",
                                        color = world.text,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                    }

                    // Primary Verb Button: "Escolher para este turno" or "Desfazer escolha"
                    if (!interactionEnabled) {
                        Text("Aguarde sua vez para escolher.",
                            color = world.text, fontSize = 13.sp)
                    } else if (isAlreadyInPlan) {
                        GameButton(
                            onClick = { onUndoCardChoice(stack.primaryPhysicalId) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = world.attack,
                                contentColor = contentOn(world.attack)
                            ),
                            shape = GameShapes.Panel,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                        ) {
                            Text("Desfazer escolha", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        }
                    } else if (!stack.inTransit) {
                        // 1-Tap Direct Enemy Target Buttons when multiple living enemies exist
                        if (directEnemyChoices) {
                            Text(
                                text = "Escolha o alvo",
                                color = world.accent,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                            for (preview in cardOptions.enemyTargetPreviews) {
                                val enemyLabel = enemyLabels[preview.enemyId] ?: preview.enemyNamePt
                                // A card with only a status on the enemy (Runa da Fissura Bronze) aims without promising damage.
                                val aimsOnly = preview.predictedReceivedDamage <= 0
                                val guardDetail = if (preview.predictedGuardAbsorbed > 0) {
                                    " · ${preview.predictedGuardAbsorbed} na Guarda · ${preview.predictedHpLost} na Vida"
                                } else ""
                                val damageLabel = when {
                                    hasVolteriaPreview(preview) -> enemyPreviewDamagePt(preview)
                                    !aimsOnly -> "${preview.predictedReceivedDamage} de dano"
                                    else -> ""
                                }
                                GameButton(
                                    onClick = {
                                        onChooseAction(
                                            PlannedAction(
                                                verb = ActionVerb.PLAY,
                                                originPhysicalCardId = stack.primaryPhysicalId,
                                                target = ActionTarget.EnemyTarget(preview.enemyId)
                                            )
                                        )
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = world.accent,
                                        contentColor = contentOn(world.accent)
                                    ),
                                    shape = GameShapes.Panel,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 46.dp)
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(if (aimsOnly) "Mirar em $enemyLabel" else "Atacar $enemyLabel",
                                            fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                        if (damageLabel.isNotEmpty()) Text(damageLabel + guardDetail, fontSize = 11.sp)
                                    }
                                }
                            }
                        } else {
                            GameButton(
                                onClick = {
                                    // By the card's ops: enemy (chosen or every one), chosen hero, partner, promotion or who plays.
                                    val target = CardPlayTargets.targetFor(
                                        kind = playKind,
                                        actor = activeHero.heroId,
                                        enemyId = selectedEnemy?.instanceId,
                                        chosenHero = selectedAllyHeroId,
                                        promotionIds = selectedPromotionIds
                                    )
                                    onChooseAction(
                                        PlannedAction(
                                            verb = ActionVerb.PLAY,
                                            originPhysicalCardId = stack.primaryPhysicalId,
                                            target = target
                                        )
                                    )
                                },
                                enabled = cardOptions.canPlay,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = world.accent,
                                    contentColor = contentOn(world.accent)
                                ),
                                shape = GameShapes.Panel,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                            ) {
                                Text("Escolher para este turno", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            }
                        }

                        // Bridge Verb Button ("Enviar à dupla") for every Ponte card (type BRIDGE: Flamejante, Geada; §6.5, §12)
                        if (cardOptions.isBridgeCard) {
                            Text(cardOptions.bridgeConsequencePt, color = world.text, fontSize = 13.sp,
                                modifier = Modifier.testTag("bridge-consequence"))
                            GameOutlinedButton(
                                onClick = {
                                    onChooseAction(
                                        PlannedAction(
                                            verb = ActionVerb.BRIDGE,
                                            originPhysicalCardId = stack.primaryPhysicalId,
                                            target = ActionTarget.HeroTarget(activeHero.heroId.partner())
                                        )
                                    )
                                },
                                enabled = cardOptions.canSendBridge,
                                border = BorderStroke(1.5.dp, world.accent),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = world.accent),
                                shape = GameShapes.Panel,
                                modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp)
                            ) {
                                Text(
                                    text = "Enviar a ${activeHero.heroId.partner().displayName} · 1 ação",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }
                        }

                        // Touch-first Move & Free Discard controls
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            GameOutlinedButton(
                                onClick = { onRequestMovePlacement(if (cardOptions.canFreeMove) ActionVerb.FREE_MOVE else ActionVerb.PAID_MOVE, stack.primaryPhysicalId) },
                                enabled = cardOptions.canFreeMove || cardOptions.canPaidMove,
                                border = BorderStroke(1.dp, world.silver),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = world.text),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(if (cardOptions.canFreeMove) "Mover · M grátis" else "Mover · 1 ação", fontSize = 12.sp)
                            }
                            GameOutlinedButton(
                                onClick = { onToggleFreeDiscard(stack.primaryPhysicalId) },
                                border = BorderStroke(
                                    1.dp,
                                    if (isMarkedForFreeDiscard) world.secondary else world.muted
                                ),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = if (isMarkedForFreeDiscard) world.secondary else world.text
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    if (isMarkedForFreeDiscard) "✓ Descarte ao fim" else "Descartar ao fim",
                                    fontSize = 12.sp
                                )
                            }
                        }


                    }

                    CombatDetailsDisclosure("Detalhes da carta", detailsExpanded) { detailsExpanded = !detailsExpanded }
                    if (detailsExpanded) {
                        Text(cardDef.flavorTextPt, color = world.muted, fontStyle = FontStyle.Italic, fontSize = 14.sp)
                        Text(rankSpec.targetSummaryPt, color = world.text, fontSize = 12.sp)
                        cardDef.supplementaryRulePt?.let { Text(it, color = world.text, fontSize = 12.sp) }
                        val keywordExplanations = RulesetCatalogue.keywordExplanationsPt(rules)
                        for (keyword in cardDef.keywordsUsed) {
                            keywordExplanations[keyword]?.let { description ->
                                Text("$keyword · $description", color = world.text, fontSize = 13.sp, lineHeight = 18.sp)
                            }
                        }
                        if (world.assets.isProvisionalArt(stack.abilityId)) {
                            Text("Ilustração provisória", color = world.muted, fontSize = 11.sp)
                        }
                        if (directEnemyChoices && hitPreview != null) {
                            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                for (enemy in livingEnemies) {
                                    GameFilterChip(selected = selectedEnemyId == enemy.instanceId,
                                        onClick = { selectedEnemyId = enemy.instanceId },
                                        label = { Text(enemyLabels.getValue(enemy.instanceId)) })
                                }
                            }
                        }
                        if (hitPreview != null && selectedEnemy != null) {
                            if (hitPreview.predictedReceivedDamage > 0 || hitPreview.delayedDamage == null) {
                                Text(listOf(
                                    selectedEnemyLabel,
                                    hitPreview.modifierBreakdownPt.joinToString(" · "),
                                    "${hitPreview.predictedGuardAbsorbed} na Guarda",
                                    "${hitPreview.predictedHpLost} na Vida",
                                    if (hitPreview.predictedOverkillDamage > 0) "${hitPreview.predictedOverkillDamage} excedente" else ""
                                ).filter(String::isNotBlank).joinToString(" · "), color = world.text, fontSize = 12.sp)
                            }
                            if (hitPreview.syncDamage != null) Text(
                                "Sincronia ativa se ${activeHero.heroId.partner().displayName} atingir o mesmo inimigo antes neste turno.",
                                color = world.text, fontSize = 12.sp
                            )
                            if (hitPreview.delayedDamage != null) Text(
                                "A marca detona após as ações inimigas e considera Guarda e status do alvo nessa hora.",
                                color = world.text, fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun UltimateDetailModal(
    combat: CombatState,
    activeHero: HeroCombatState,
    partnerPublic: PartnerPublicState,
    currentPlan: HeroTurnPlan,
    onChooseUltimate: (String) -> Unit,
    onUndoUltimate: () -> Unit,
    onDismiss: () -> Unit
) {
    val world = LocalWorldVisualTheme.current
    val rules = RulesetCatalogue.configFor(combat)
    val ultDef = RulesetCatalogue.ultimateDefinition(activeHero.heroId, rules)
    val livingEnemies = combat.enemies.filter { it.isAlive }
    val enemyLabels = remember(combat.enemies) { combatEnemyLabelsPt(combat.enemies) }
    var selectedEnemyId by remember {
        mutableStateOf(livingEnemies.firstOrNull()?.instanceId ?: "")
    }
    val uReady = activeHero.ultimateState == UltimateState.READY
    val alreadyPlanned = currentPlan.normalizedPaidActions().any { it.verb == ActionVerb.ULTIMATE }
    var detailsExpanded by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        ExcludeDialogFromScrollCapture()
        GameSurface(
            color = world.surfaceRaised,
            shape = GameShapes.Panel,
            border = BorderStroke(2.dp, world.accent),
            modifier = Modifier.fillMaxWidth().heightIn(max = 620.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${ultDef.namePt} (Supremo U)",
                        color = world.accent,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 19.sp,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismiss,
                        modifier = Modifier.semantics { contentDescription = "Fechar Supremo" }) {
                        Text("✕", color = world.muted, fontSize = 18.sp)
                    }
                }

                GameSurface(
                    color = world.background,
                    shape = GameShapes.Panel,
                    border = BorderStroke(1.dp, world.gold.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(ultimateStatusPt(activeHero, rules), color = world.accent,
                            fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        if (uReady && partnerPublic.ultimateState == UltimateState.READY) {
                            Text("Dupla pronta · usem os dois Supremos neste turno para criar Ressonância.",
                                color = world.text, fontSize = 12.sp)
                        }
                    }
                }
                ParchmentPanel(Modifier.fillMaxWidth()) {
                    Text(ultDef.effectTextPt, color = world.onParchment, fontSize = 15.sp, lineHeight = 21.sp)
                }

                if (uReady && livingEnemies.size > 1) {
                    Text(
                        text = "Escolha o alvo",
                        color = world.accent,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (enemy in livingEnemies) {
                            GameFilterChip(
                                selected = selectedEnemyId == enemy.instanceId,
                                onClick = { selectedEnemyId = enemy.instanceId },
                                label = { Text("${enemyLabels.getValue(enemy.instanceId)} (${enemy.hp} Vida)") }
                            )
                        }
                    }
                }

                if (alreadyPlanned) {
                    GameButton(
                        onClick = onUndoUltimate,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = world.attack,
                            contentColor = contentOn(world.attack)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Desfazer escolha", fontWeight = FontWeight.Bold)
                    }
                } else if (uReady) {
                    GameButton(
                        onClick = { onChooseUltimate(selectedEnemyId) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = world.accent,
                            contentColor = contentOn(world.accent)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Escolher para este turno", fontWeight = FontWeight.Bold)
                    }
                }
                CombatDetailsDisclosure("Centelhas e Ressonância", detailsExpanded) { detailsExpanded = !detailsExpanded }
                if (detailsExpanded) {
                    Text(ultDef.flavorTextPt, color = world.muted, fontStyle = FontStyle.Italic, fontSize = 14.sp)
                    Text("Fusões durante ações dão Centelhas. O limite é ${rules.sparkTurnCapPerHero} por herói a cada turno.",
                        color = world.text, fontSize = 12.sp)
                    Text("Com ${rules.sparkMeterMax} Centelhas, o Supremo libera no próximo turno e fica disponível por ${rules.ultimateWindowTurns} turnos.",
                        color = world.text, fontSize = 12.sp)
                    Text("Se os dois Supremos resolverem no mesmo turno e a luta continuar, o alvo principal do segundo recebe +${rules.resonanceFixedDamage} de dano fixo e fica Atordoado, mesmo com Resistência.",
                        color = world.text, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
internal fun PlanReviewAndConfirmModal(
    activeHero: HeroCombatState,
    rules: RulesetConfig,
    currentPlan: HeroTurnPlan,
    planPreview: PlanPreview,
    onClearFreeMove: () -> Unit,
    onClearPaidSlot: (Int) -> Unit,
    onClearFreeDiscard: () -> Unit,
    onConfirmFinal: () -> Unit,
    onDismiss: () -> Unit,
    bridgeNotes: List<String> = emptyList(),
    /** Quebra em Dupla (5.0-J.5): the hits of this plan on the charged blow ([ownBreakPreviewPt]); null hides the line. */
    breakPreviewPt: String? = null
) {
    val world = LocalWorldVisualTheme.current
    var calculationExpanded by remember { mutableStateOf(false) }
    Dialog(onDismissRequest = onDismiss) {
        ExcludeDialogFromScrollCapture()
        GameSurface(
            color = world.surfaceRaised,
            shape = GameShapes.Panel,
            border = BorderStroke(1.5.dp, world.accent),
            modifier = Modifier.fillMaxWidth().heightIn(max = 620.dp)
        ) {
            Column(Modifier.padding(horizontal = 18.dp)) {
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(top = 18.dp, bottom = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Plano de ${activeHero.heroId.displayName}",
                        color = world.accent,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp
                    )
                    Text(
                        text = "Prévia pode mudar com a jogada da dupla.",
                        color = world.muted,
                        fontSize = 12.sp
                    )
                    if (breakPreviewPt != null) Text(
                        text = breakPreviewPt,
                        color = world.accent,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        modifier = Modifier.testTag("review-break-preview")
                    )

                    if (currentPlan.freeMove != null || currentPlan.normalizedPaidActions().any { it.verb == ActionVerb.PAID_MOVE }) {
                        PlannedHandPreview(planPreview.simulatedHandAfterPlan, activeHero.heroId, rules) { }
                    }

                    // Free Move M
                    val freeMovePreview = planPreview.actionPreviews.firstOrNull { it.slotLabel == "M" }
                    GameSurface(
                        color = world.background,
                        shape = GameShapes.Panel,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "M: ${freeMovePreview?.summaryPt ?: "Sem movimento grátis"}",
                                color = world.text,
                                fontSize = 13.sp,
                                modifier = Modifier.weight(1f)
                            )
                            if (currentPlan.freeMove != null) {
                                Text(
                                    text = "Desfazer",
                                    color = world.secondary,
                                    fontSize = 12.sp,
                                    modifier = Modifier.textActionTarget("Desfazer movimento grátis") { onClearFreeMove() }
                                )
                            }
                        }
                    }

                    // Paid slots 1..3
                    val paidPreviews = planPreview.actionPreviews.filter { it.slotLabel != "M" }
                    for ((idx, prev) in paidPreviews.withIndex()) {
                        GameSurface(
                            color = world.background,
                            shape = GameShapes.Panel,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${prev.slotLabel} · ${prev.summaryPt}", color = world.text,
                                        fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                    for (warning in prev.warningsPt) {
                                        Text(
                                            text = "$warning",
                                            color = world.secondary,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                                if (prev.verb != ActionVerb.PASS) {
                                    Text(
                                        text = "×",
                                        color = world.secondary,
                                        fontSize = 20.sp,
                                        modifier = Modifier.textActionTarget("Desfazer ação ${idx + 1}") { onClearPaidSlot(idx) }
                                    )
                                }
                            }
                        }
                    }

                    bridgeNotes.forEach { note ->
                        Text(note, color = world.text, fontSize = 13.sp)
                    }

                    // Free Discard at end of turn
                    if (currentPlan.freeDiscardPhysicalCardId != null) {
                        val discStack = activeHero.findStackByPhysicalId(currentPlan.freeDiscardPhysicalCardId!!)
                        val discName = discStack?.let { RulesetCatalogue.cardDefinition(it.abilityId, rules).namePt } ?: currentPlan.freeDiscardPhysicalCardId!!
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Descarte livre no fim: $discName",
                                color = world.muted,
                                fontSize = 12.sp
                            )
                            Text(
                                text = "Desmarcar",
                                color = world.secondary,
                                fontSize = 12.sp,
                                modifier = Modifier.textActionTarget("Desmarcar descarte grátis") { onClearFreeDiscard() }
                            )
                        }
                    }

                    val sparks = planPreview.predictedSparksGainedOwnActions
                    if (sparks > 0) {
                        Text("+$sparks ${if (sparks == 1) "Centelha prevista" else "Centelhas previstas"}",
                            color = world.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    val calculations = paidPreviews.filter { it.modifierBreakdownPt.isNotEmpty() }
                    if (calculations.isNotEmpty()) {
                        CombatDetailsDisclosure("Detalhes do cálculo", calculationExpanded) { calculationExpanded = !calculationExpanded }
                        if (calculationExpanded) calculations.forEach { preview ->
                            Text("${preview.slotLabel} · ${preview.modifierBreakdownPt.joinToString(" · ")}",
                                color = world.text, fontSize = 12.sp)
                        }
                    }
                }

                PlanReviewButtons(onDismiss, onConfirmFinal)
            }
        }
    }
}

@Composable
private fun PlanReviewButtons(onEdit: () -> Unit, onConfirm: () -> Unit) {
    val world = LocalWorldVisualTheme.current
    val labelStyle = MaterialTheme.typography.labelLarge
    val confirmStyle = labelStyle.copy(fontFamily = GameDisplayFont, fontWeight = FontWeight.Bold)
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val editLabel = "Editar"
    val confirmLabel = "Confirmar ações"
    val gap = 10.dp
    val minimumRowWidth = with(density) {
        textMeasurer.measure(editLabel, labelStyle, maxLines = 1, softWrap = false).size.width.toDp() +
            textMeasurer.measure(confirmLabel, confirmStyle, maxLines = 1, softWrap = false).size.width.toDp()
    } + 32.dp + 24.dp + gap
    val edit: @Composable (Modifier) -> Unit = { modifier ->
        GameOutlinedButton(
            onClick = onEdit,
            border = BorderStroke(1.dp, world.muted),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = world.text),
            modifier = modifier
        ) { Text(editLabel) }
    }
    val confirm: @Composable (Modifier) -> Unit = { modifier ->
        GameButton(
            onClick = onConfirm,
            colors = ButtonDefaults.buttonColors(containerColor = world.accent, contentColor = contentOn(world.accent)),
            contentPadding = PaddingValues(horizontal = 8.dp),
            modifier = modifier
        ) { Text(confirmLabel, style = confirmStyle.copy(textAlign = TextAlign.Center, lineHeight = LocalTextStyle.current.lineHeight)) }
    }
    BoxWithConstraints(Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 14.dp)) {
        if (maxWidth >= minimumRowWidth) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                edit(Modifier)
                confirm(Modifier.weight(1f))
            }
        } else {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                edit(Modifier.fillMaxWidth())
                confirm(Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun CombatDetailsDisclosure(label: String, expanded: Boolean, onToggle: () -> Unit) {
    val world = LocalWorldVisualTheme.current
    TextButton(onClick = onToggle, contentPadding = PaddingValues(horizontal = 6.dp),
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            .semantics { stateDescription = if (expanded) "Expandido" else "Recolhido" }) {
        Text(label, color = world.accent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f))
        Text(if (expanded) "−" else "+", color = world.accent, fontSize = 19.sp,
            modifier = Modifier.clearAndSetSemantics { })
    }
}

/** A text-only action (Desfazer / Desmarcar) with the 48 dp minimum touch target, announced as a button. */
private fun Modifier.textActionTarget(onClickLabel: String, onClick: () -> Unit): Modifier =
    this.clickable(onClickLabel = onClickLabel, role = Role.Button, onClick = onClick)
        .heightIn(min = 48.dp).widthIn(min = 48.dp)
        .wrapContentSize(Alignment.Center)
