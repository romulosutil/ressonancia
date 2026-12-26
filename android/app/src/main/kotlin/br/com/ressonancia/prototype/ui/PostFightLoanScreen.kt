package br.com.ressonancia.prototype.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.ressonancia.core.adventure.JourneyDirector
import br.com.ressonancia.core.content.EraCatalogue
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.AdventureState
import br.com.ressonancia.core.model.CardAbilityId
import br.com.ressonancia.core.model.CardRank
import br.com.ressonancia.core.model.CardRarity
import br.com.ressonancia.core.model.GameMode
import br.com.ressonancia.core.model.HeroId
import br.com.ressonancia.core.model.JourneyPhase
import br.com.ressonancia.core.model.PlaybackSoundCue
import br.com.ressonancia.prototype.ui.vfx.vfxEaseOutCubic
import kotlinx.coroutines.launch

// ---------------------------------------------------------------------------------------------------------------------------------
// Empréstimo pós-luta (0.6.0 Etapa 5, B5.9 / D6): numa jornada de Voltéria, cada vitória que não é a final dá a cada herói 1 de 2
// técnicas de Voltéria dele, emprestadas até o fim da jornada. Primeiro Rhen, depois Ilsa, cada um confirmado pelo jogador do próprio
// herói (no solo, o bot já escolheu no motor). A oferta, a ordem e o empréstimo são do motor (JourneyDirector); aqui só se lê e confirma.
// ---------------------------------------------------------------------------------------------------------------------------------

/** B5.11: what a técnica de Voltéria is in this version, wherever the journey shows one. */
internal const val VOLTERIA_LOAN_NOTE_PT = "Fora da loja nesta versão: só emprestada em Voltéria."

/** One card on offer: catalogue data only (name, rarity, the card it is an alternative to, its trade and its synergy). */
internal data class PostFightLoanCardView(
    val card: CardAbilityId,
    val namePt: String,
    val rarity: CardRarity,
    /** "Alternativa a Postura do Leão" (null for a card without [br.com.ressonancia.core.content.CardDefinition.alternativeTo]). */
    val alternativePt: String?,
    /** The "Troca" column of the card ([br.com.ressonancia.core.content.CardDefinition.tradeoffTextPt]). */
    val tradeoffPt: String?,
    val synergyPt: String?,
    /** The Bronze effect, the rank the card enters the hand with. */
    val bronzeEffectPt: String
) {
    /** TalkBack: everything the panel shows, in reading order. */
    val descriptionPt: String get() = listOfNotNull(namePt, rarity.takeIf { it != CardRarity.COMMON }?.displayName?.lowercase(),
        alternativePt, "Bronze: $bronzeEffectPt", tradeoffPt, synergyPt?.let { "Sinergia: $it" }).joinToString(". ")
}

/**
 * The step as the screen shows it: whose turn it is ([hero]), the cards on offer (1 or 2), who picks next ([nextHero], null when this is
 * the last pick) and, in solo, what the bot's hero already carries ([botNotePt]). [passDevice]: the local pair hands the device over first.
 */
internal data class PostFightLoanView(
    val hero: HeroId,
    val cards: List<PostFightLoanCardView>,
    val nextHero: HeroId?,
    val botNotePt: String?,
    val passDevice: Boolean
) {
    val titlePt: String get() = "Prêmio da luta"
    val promptPt: String get() = JourneyDirector.POST_FIGHT_LOAN_PROMPT_PT
    val turnPt: String get() = "Vez de ${hero.displayName}" + (nextHero?.let { " · depois, ${it.displayName}" } ?: "")
}

private fun techniquesOfVolteria(cards: List<CardAbilityId>): List<CardAbilityId> =
    cards.filter { RulesetCatalogue.cardDefinitionOrNull(it)?.eraId == EraCatalogue.FUTURO_VOLTERIA }

/** The step of [adventure] for the screen, or null outside [JourneyPhase.POST_FIGHT_LOAN_PICK]. Pure. */
internal fun postFightLoanViewOf(adventure: AdventureState): PostFightLoanView? {
    val journey = adventure.journey?.takeIf { it.phase == JourneyPhase.POST_FIGHT_LOAN_PICK } ?: return null
    val hero = JourneyDirector.postFightLoanHero(adventure) ?: return null
    val config = RulesetCatalogue.configFor(adventure)
    val cards = JourneyDirector.postFightLoanCandidates(adventure).map { card ->
        val def = RulesetCatalogue.cardDefinition(card, config)
        PostFightLoanCardView(
            card = card,
            namePt = def.namePt,
            rarity = def.rarity,
            alternativePt = def.alternativeTo?.let { RulesetCatalogue.cardDefinitionOrNull(it)?.namePt }?.let { "Alternativa a $it" },
            tradeoffPt = def.tradeoffTextPt,
            synergyPt = def.synergyPt,
            bronzeEffectPt = def.spec(CardRank.BRONZE).effectTextPt
        )
    }
    val solo = adventure.mode == GameMode.SOLO_BOT
    val botNote = if (!solo) null else hero.partner().let { bot ->
        techniquesOfVolteria(journey.loanedFor(bot)).takeIf { it.isNotEmpty() }?.let { loaned ->
            val names = loaned.map { RulesetCatalogue.cardDefinitionOrNull(it)?.namePt ?: it.code }
            "${bot.displayName} leva ${if (names.size == 1) "emprestada" else "emprestadas"}: ${names.joinToString(" e ")}."
        }
    }
    return PostFightLoanView(
        hero = hero,
        cards = cards,
        // Only the local pair waits for a second player; in solo the bot's hero picks in the engine.
        nextHero = if (solo) null else journey.pendingPostFightLoans.drop(1).firstOrNull()?.hero,
        botNotePt = botNote,
        passDevice = adventure.mode == GameMode.LOCAL_DUO
    )
}

/** "O que muda" of the chosen card: the loan, until the end of the journey, and what it is in this version (B5.11). */
internal fun postFightLoanConsequencePt(hero: HeroId, card: PostFightLoanCardView): String =
    "Empresta ${card.namePt} a ${hero.displayName} até o fim da jornada; não entra na coleção. $VOLTERIA_LOAN_NOTE_PT"

/**
 * The end screen's "Cartas emprestadas" ([lines], one per card: "Gaiola de Prismas · Ilsa"; the Ponte lent to the pair: "Alvorada Dupla ·
 * da dupla") and its [note]: the Presente keeps "Só a loja desbloqueia para sempre." for an empty list; a journey of Voltéria says what its
 * técnicas are in this version ([VOLTERIA_LOAN_NOTE_PT], B5.11).
 */
internal data class LoanedCardsEndLines(val lines: List<String>, val note: String?)

internal fun loanedCardsEndLinesPt(adventure: AdventureState): LoanedCardsEndLines {
    val journey = adventure.journey ?: return LoanedCardsEndLines(emptyList(), null)
    val name: (CardAbilityId) -> String = { RulesetCatalogue.cardDefinitionOrNull(it)?.namePt ?: it.code }
    val cards = HeroId.entries.flatMap { hero -> journey.loanedFor(hero).map { "${name(it)} · ${hero.displayName}" } } +
        journey.loanedBridges.map { "${name(it)} · da dupla" }
    val volteria = JourneyDirector.definitionOf(adventure).eraId == EraCatalogue.FUTURO_VOLTERIA
    val anyTechnique = techniquesOfVolteria(HeroId.entries.flatMap { journey.loanedFor(it) } + journey.loanedBridges).isNotEmpty()
    val note = when {
        cards.isEmpty() && volteria -> "Nenhuma carta emprestada. $VOLTERIA_LOAN_NOTE_PT"
        cards.isEmpty() -> "Nenhuma carta emprestada. Só a loja desbloqueia para sempre."
        anyTechnique -> VOLTERIA_LOAN_NOTE_PT
        else -> null
    }
    return LoanedCardsEndLines(cards, note)
}

/**
 * The step [JourneyPhase.POST_FIGHT_LOAN_PICK]: streamlined reward presentation with larger card faces,
 * concise Bronze effect on the front, and trade/synergy/alternative collapsed into an on-demand detail toggle.
 */
@Composable
internal fun JourneyPostFightLoanScreen(
    adventure: AdventureState,
    notice: String?,
    onConfirm: (CardAbilityId) -> Unit,
    onReturnHome: () -> Unit,
    reducedMotion: Boolean = false,
    narration: NarrationHooks = NarrationHooks(),
    onPlaySoundCue: (PlaybackSoundCue) -> Unit = {}
) {
    val world = LocalWorldVisualTheme.current
    val journey = adventure.journey ?: return
    val view = remember(adventure) { postFightLoanViewOf(adventure) } ?: return
    val stepKey = "${adventure.adventureId}:${journey.actIndex}:${view.hero.name}"
    var passed by rememberSaveable(stepKey) { mutableStateOf(!view.passDevice) }
    if (!passed) {
        PassDeviceScreen(view.hero, subtitlePt = "Vez de ${view.hero.displayName} escolher a técnica de Voltéria.", onReadyClick = { passed = true })
        return
    }
    var selectedName by rememberSaveable(stepKey) { mutableStateOf(view.cards.singleOrNull()?.card?.name) }
    var detailsExpanded by rememberSaveable(stepKey, selectedName) { mutableStateOf(false) }
    val selected = view.cards.firstOrNull { it.card.name == selectedName }
    val act = JourneyDirector.currentAct(adventure)
    val rules = RulesetCatalogue.configFor(adventure)
    val quiet = battleMotionReduced(reducedMotion, systemAnimationsOff())
    val revealAnim = remember(stepKey, quiet) { Animatable(if (quiet) 1f else 0f) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(stepKey, quiet) {
        if (!quiet && revealAnim.value < 0.999f) {
            revealAnim.animateTo(1f, tween(520))
        }
    }
    val density = LocalDensity.current

    Box(Modifier.fillMaxSize().background(world.background).testTag("post-fight-loan")) {
        Image(backdropPainter(world.assets.journeySceneBackgroundRes(act.sceneId)), null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        JourneyAtmosphere(Modifier.fillMaxSize(), quiet)
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0f to world.background.copy(alpha = 0.65f),
                    0.5f to world.background.copy(alpha = 0.45f),
                    1f to world.background.copy(alpha = 0.92f)
                )
            )
        )
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 12.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    journeyActHeaderPt(adventure),
                    color = world.accent,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = GameDisplayFont,
                    modifier = Modifier.weight(1f).semantics { heading() }
                )
                TextButton(onClick = onReturnHome, modifier = Modifier.heightIn(min = 48.dp)) { Text("Início") }
            }

            if (notice != null) NoticeBanner(notice)
            journeyFallbackCaptionPt(adventure)?.let { fallback ->
                JourneyNarratorBar("postloan:$stepKey", null, narration, Modifier.fillMaxWidth(), captionOnlyPt = fallback, maxCaptionLines = 2)
            }

            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                WordSafeText(
                    view.titlePt,
                    color = world.accent,
                    fontSize = 21.sp,
                    lineHeight = 25.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    style = androidx.compose.ui.text.TextStyle(fontFamily = GameDisplayFont),
                    modifier = Modifier.fillMaxWidth(),
                    textModifier = Modifier.semantics { heading() }.testTag("post-fight-loan-title")
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.semantics(mergeDescendants = true) {}.testTag("post-fight-loan-turn")
                ) {
                    Image(
                        world.assets.heroPainter(view.hero, avatar = true),
                        null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(28.dp).background(world.surface, GameShapes.Button)
                    )
                    Text(view.turnPt, color = world.text, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
                Text(
                    if (view.cards.size == 2) "Escolha 1 das 2 técnicas para ${view.hero.displayName}." else view.promptPt,
                    color = world.text.copy(alpha = 0.9f),
                    fontSize = 13.sp,
                    lineHeight = 17.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("post-fight-loan-prompt")
                )
                view.botNotePt?.let {
                    Text(
                        it,
                        color = world.muted,
                        fontSize = 11.5.sp,
                        lineHeight = 15.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.testTag("post-fight-loan-bot")
                    )
                }
            }

            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                val sideBySide = maxWidth.value >= 324f && density.fontScale < 1.3f
                val progress = revealAnim.value
                if (sideBySide) {
                    val cardHeight = (maxHeight * 0.96f).coerceAtMost(260.dp).coerceAtLeast(148.dp)
                    Row(
                        modifier = Modifier.fillMaxWidth().align(Alignment.Center),
                        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        view.cards.forEachIndexed { idx, card ->
                            val t = if (quiet) 1f else vfxEaseOutCubic(((progress - idx * 0.16f) / 0.72f).coerceIn(0f, 1f))
                            Box(
                                modifier = (if (view.cards.size == 1) Modifier.widthIn(max = 220.dp) else Modifier.weight(1f))
                                    .height(cardHeight)
                                    .graphicsLayer {
                                        alpha = t
                                        scaleX = 0.88f + 0.12f * t
                                        scaleY = 0.88f + 0.12f * t
                                    }
                            ) {
                                PostFightLoanVerticalCard(
                                    hero = view.hero,
                                    card = card,
                                    rules = rules,
                                    selected = card == selected,
                                    availableHeight = cardHeight,
                                    onSelect = {
                                        onPlaySoundCue(PlaybackSoundCue.DRAW)
                                        selectedName = card.card.name
                                        detailsExpanded = false
                                    }
                                )
                            }
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically)
                    ) {
                        view.cards.forEachIndexed { idx, card ->
                            val t = if (quiet) 1f else vfxEaseOutCubic(((progress - idx * 0.16f) / 0.72f).coerceIn(0f, 1f))
                            Box(Modifier.fillMaxWidth().graphicsLayer { alpha = t }) {
                                PostFightLoanCardPanel(
                                    hero = view.hero,
                                    card = card,
                                    rules = rules,
                                    selected = card == selected,
                                    onSelect = {
                                        onPlaySoundCue(PlaybackSoundCue.DRAW)
                                        selectedName = card.card.name
                                        detailsExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
                if (!quiet && progress < 0.999f) {
                    val interaction = remember { MutableInteractionSource() }
                    Box(
                        Modifier.fillMaxSize().clickable(interactionSource = interaction, indication = null) {
                            scope.launch { revealAnim.snapTo(1f) }
                        }
                    )
                }
            }

            if (selected != null) {
                val hasExtras = selected.alternativePt != null || selected.tradeoffPt != null || selected.synergyPt != null
                GameSurface(
                    color = world.background.copy(alpha = 0.90f),
                    shape = GameShapes.Panel,
                    border = BorderStroke(1.dp, (rarityFrameColor(selected.rarity) ?: world.accent).copy(alpha = 0.65f)),
                    contentPadding = 8.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            "Emprestada a ${view.hero.displayName} até o fim da jornada.",
                            color = world.text,
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.fillMaxWidth().testTag("post-fight-loan-consequence")
                        )
                        if (hasExtras) {
                            AnimatedVisibility(visible = detailsExpanded) {
                                Column(
                                    Modifier.fillMaxWidth().heightIn(max = 104.dp).verticalScroll(rememberScrollState()),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    selected.alternativePt?.let {
                                        Text(it, color = world.accent, fontSize = 11.5.sp, lineHeight = 15.sp)
                                    }
                                    selected.tradeoffPt?.let {
                                        Text(it, color = world.text, fontSize = 12.sp, lineHeight = 15.sp,
                                            modifier = Modifier.testTag("post-fight-loan-tradeoff:${selected.card.name}"))
                                    }
                                    selected.synergyPt?.let {
                                        Text("Sinergia: $it", color = world.muted, fontSize = 12.sp, lineHeight = 15.sp,
                                            modifier = Modifier.testTag("post-fight-loan-synergy:${selected.card.name}"))
                                    }
                                    Text(VOLTERIA_LOAN_NOTE_PT, color = world.muted, fontSize = 11.sp, lineHeight = 14.sp)
                                }
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                TextButton(
                                    onClick = { detailsExpanded = !detailsExpanded },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    modifier = Modifier.heightIn(min = 48.dp).testTag("post-fight-loan-details-toggle")
                                ) {
                                    Text(
                                        if (detailsExpanded) "Ocultar detalhes" else "Ver troca e sinergia",
                                        color = world.gold,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                        GameButton(
                            onClick = {
                                onPlaySoundCue(PlaybackSoundCue.CONFIRM)
                                onConfirm(selected.card)
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("post-fight-loan-confirm:${selected.card.name}")
                        ) {
                            WordSafeText("${view.hero.displayName} leva ${selected.namePt}", fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

/** Side-by-side prize card for standard width: large card face + title + rarity badge (if non-common) + concise Bronze effect. */
@Composable
private fun PostFightLoanVerticalCard(
    hero: HeroId,
    card: PostFightLoanCardView,
    rules: br.com.ressonancia.core.content.RulesetConfig,
    selected: Boolean,
    availableHeight: androidx.compose.ui.unit.Dp,
    onSelect: () -> Unit
) {
    val world = LocalWorldVisualTheme.current
    val rarityColor = rarityFrameColor(card.rarity)
    val frameTint = if (selected) world.accent else rarityColor ?: world.outline
    val faceHeight = (availableHeight - 98.dp).coerceIn(58.dp, 108.dp)
    val faceWidth = faceHeight * (2f / 3f)
    GameSurface(
        color = if (selected) lerp(world.background, frameTint, 0.22f) else world.surface.copy(alpha = 0.96f),
        shape = GameShapes.Card,
        border = BorderStroke(if (selected) 2.2.dp else 1.2.dp, frameTint),
        contentPadding = 6.dp,
        modifier = Modifier.fillMaxSize()
            .testTag("post-fight-loan-card:${card.card.name}")
            .selectable(selected = selected, role = Role.RadioButton, onClick = onSelect)
            .semantics { contentDescription = card.descriptionPt + if (selected) ". Escolhida" else "" }
    ) {
        Box(Modifier.fillMaxSize().journeyInlay(rarityColor ?: world.defense, selected)) {
            if (selected) {
                Text("✓", color = world.accent, fontWeight = FontWeight.Black, fontSize = 14.sp,
                    modifier = Modifier.align(Alignment.TopEnd).padding(2.dp))
            }
            Column(
                modifier = Modifier.fillMaxSize().padding(horizontal = 2.dp, vertical = 2.dp).clearAndSetSemantics {},
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.drawWithCache {
                        val glow = rarityColor ?: world.accent
                        val glowRadius = size.maxDimension * 0.7f
                        val glowBrush = Brush.radialGradient(
                            listOf(glow.copy(alpha = if (selected) 0.40f else 0.18f), Color.Transparent),
                            radius = glowRadius.coerceAtLeast(1f)
                        )
                        onDrawBehind { drawCircle(glowBrush, radius = glowRadius) }
                    }
                ) {
                    GameCardFace(
                        BattleCardVisual(card.card, CardRank.BRONZE, hero, listOf("postloan:${card.card.name}"), rules = rules, baseArt = true),
                        Modifier.width(faceWidth).height(faceHeight),
                        showTitle = false
                    )
                }
                WordSafeText(
                    card.namePt,
                    color = if (selected) world.accent else world.text,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.5.sp,
                    lineHeight = 16.sp,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    style = androidx.compose.ui.text.TextStyle(fontFamily = GameDisplayFont),
                    modifier = Modifier.fillMaxWidth()
                )
                if (card.rarity != CardRarity.COMMON) {
                    Text(
                        card.rarity.displayName,
                        color = contentOn(rarityColor ?: world.accent),
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.background(rarityColor ?: world.accent, GameShapes.Button)
                            .padding(horizontal = 6.dp, vertical = 1.dp)
                    )
                }
                WordSafeText(
                    card.bronzeEffectPt,
                    color = world.text,
                    fontSize = 10.5.sp,
                    lineHeight = 13.sp,
                    textAlign = TextAlign.Center,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

/** Compact row card for large fonts / narrow widths: larger card face + name + concise Bronze effect (no clutter). */
@Composable
private fun PostFightLoanCardPanel(hero: HeroId, card: PostFightLoanCardView, rules: br.com.ressonancia.core.content.RulesetConfig, selected: Boolean, onSelect: () -> Unit) {
    val world = LocalWorldVisualTheme.current
    val rarityColor = rarityFrameColor(card.rarity)
    GameSurface(
        color = if (selected) world.accentSurface else world.surface.copy(alpha = .95f), shape = GameShapes.Panel,
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) world.accent else rarityColor ?: world.outline),
        modifier = Modifier.fillMaxWidth().heightIn(min = 128.dp).testTag("post-fight-loan-card:${card.card.name}")
            .selectable(selected = selected, role = Role.RadioButton, onClick = onSelect)
            .semantics { contentDescription = card.descriptionPt + if (selected) ". Escolhida" else "" }
    ) {
        Row(Modifier.journeyInlay(rarityColor ?: world.defense, selected).padding(8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            GameCardFace(BattleCardVisual(card.card, CardRank.BRONZE, hero, listOf("postloan:${card.card.name}"), rules = rules, baseArt = true),
                Modifier.width(84.dp).height(126.dp).clearAndSetSemantics {}, showTitle = false)
            Column(Modifier.weight(1f).clearAndSetSemantics {}, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    WordSafeText(
                        card.namePt,
                        color = world.accent,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.5.sp,
                        lineHeight = 19.sp,
                        maxLines = 2,
                        style = androidx.compose.ui.text.TextStyle(fontFamily = GameDisplayFont),
                        modifier = Modifier.weight(1f)
                    )
                    if (selected) Text("✓", color = world.accent, fontWeight = FontWeight.Bold)
                }
                if (card.rarity != CardRarity.COMMON) {
                    Text(
                        card.rarity.displayName,
                        color = rarityColor ?: world.muted,
                        fontSize = 11.sp,
                        lineHeight = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                WordSafeText(
                    card.bronzeEffectPt,
                    color = world.text,
                    fontSize = 12.sp,
                    lineHeight = 15.5.sp,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
