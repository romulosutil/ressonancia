package br.com.ressonancia.prototype.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateContentSize
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import br.com.ressonancia.core.model.PlaybackSoundCue
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.ressonancia.core.content.CollectionCatalogue
import br.com.ressonancia.core.content.DeckRules
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.content.SynergyPair
import br.com.ressonancia.core.content.SynergyRules
import br.com.ressonancia.core.content.SynergyTag
import br.com.ressonancia.core.model.CardAbilityId
import br.com.ressonancia.core.model.CardRank
import br.com.ressonancia.core.model.CardRarity
import br.com.ressonancia.core.model.HeroId

private fun encodeSelection(selection: Map<HeroId, List<CardAbilityId>>): String =
    selection.entries.joinToString(";") { (hero, ids) -> hero.name + "=" + ids.joinToString(",") { it.name } }

private fun decodeSelection(encoded: String): Map<HeroId, List<CardAbilityId>> =
    encoded.split(";").filter { it.contains("=") }.associate { part ->
        val (hero, ids) = part.split("=", limit = 2)
        HeroId.valueOf(hero) to ids.split(",").filter { it.isNotEmpty() }.map(CardAbilityId::valueOf)
    }

/** Affinity of a hero on the deck screen: ember for Rhen, ice for Ilsa (portrait ring and the gems of the 3/3 count). */
private fun WorldVisualTheme.heroAffinity(hero: HeroId): Color = if (hero == HeroId.RHEN) secondary else defense

/** Synergy rows visible before "Ver todos" (one on a short screen). */
private const val SYNERGY_COLLAPSED_ROWS = 2

/**
 * Deck screen (jornada 0.3.0 section 3; redesigned in 0.5.x): per hero choose exactly [DeckRules.ABILITIES_PER_DECK] abilities among the ones
 * the profile owns ([unlocked]) or borrows for this journey ([loaned], marked "Emprestada") that the ruleset [config] lets a deck carry (a card
 * bought for J.2 never shows up in a J.1 save or room). The 3 copies of the Ponte da dupla always come with the deck (the "+3 Ponte" seal): one
 * Ponte for the pair (eras-e-economia §2.6), the same in both decks; the seal becomes the pair's single Ponte selector only when [config] and
 * the profile offer more than one ([DeckRules.availableBridges]). Starts from [initial] (the last deck) and [initialBridge]; the synergy with
 * the partner's deck updates as cards are toggled. Pure UI: it never touches the collection or the fight; [onConfirm] receives the chosen
 * abilities of [heroes] in catalogue order (the same order T.2 uses for the base three) and the Ponte.
 *
 * Layout: the act's scene behind the header under a dark veil; the hero tabs carry the portrait and the 3/3 count as gems; abilities are real
 * card faces sized to fill the free height; the synergy is grouped by the partner's card (partner card -> my cards it works with, one short
 * phrase), at most [SYNERGY_COLLAPSED_ROWS] rows before "Ver todos", full sentences on a tap. The confirm button never scrolls away.
 *
 * @param heroes heroes to choose for (one or both); the partner's deck used for synergy comes from [initial] when not listed.
 * @param onBack null hides the back button and does not intercept the system back.
 * @param backgroundRes scene of the act behind the header (null: the home scene).
 */
@Composable
fun DeckSelectionScreen(
    heroes: List<HeroId>,
    unlocked: Map<HeroId, Set<CardAbilityId>>,
    loaned: Map<HeroId, Set<CardAbilityId>> = emptyMap(),
    initial: Map<HeroId, List<CardAbilityId>> = emptyMap(),
    onConfirm: (Map<HeroId, List<CardAbilityId>>, CardAbilityId) -> Unit,
    onBack: (() -> Unit)? = null,
    title: String = "Montar deck",
    confirmLabel: String = "Confirmar deck",
    backgroundRes: Int? = null,
    /** Ruleset of the save or room the deck is for (what a deck may carry); the new local journey uses the local one. */
    config: RulesetConfig = RulesetCatalogue.localJourneyRuleset,
    /** The pair's Ponte to start with (the profile's last one, or the journey's); falls back to the base Ponte when not available here. */
    initialBridge: CardAbilityId = RulesetCatalogue.defaultBridgeAbility,
    /** Pontes lent to the pair for this journey (B5.10: the Alvorada Dupla from the workshop): selectable like an unlocked one, "Emprestada". */
    loanedBridges: Set<CardAbilityId> = emptySet(),
    showOpenTestNotice: Boolean = false,
    onPlaySoundCue: (PlaybackSoundCue) -> Unit = {}
) {
    val world = LocalWorldVisualTheme.current
    val haptics = LocalHapticFeedback.current
    require(heroes.isNotEmpty()) { "DeckSelectionScreen precisa de pelo menos um herói." }
    val rulesetAbilities = remember(config) { HeroId.entries.associateWith { DeckRules.abilitiesFor(it, config) } }
    val pool: (HeroId) -> List<CardAbilityId> = { hero ->
        val available = (unlocked[hero] ?: emptySet()) + (loaned[hero] ?: emptySet()) + CollectionCatalogue.baseAbilities(hero, config)
        rulesetAbilities.getValue(hero).filter { it in available }
    }
    var encoded by rememberSaveable {
        mutableStateOf(encodeSelection(heroes.associateWith { hero ->
            val options = pool(hero)
            val start = (initial[hero] ?: emptyList()).filter { it in options }.distinct().take(DeckRules.ABILITIES_PER_DECK)
            (start + options.filter { it !in start }).take(DeckRules.ABILITIES_PER_DECK)
        }))
    }
    val selection = remember(encoded) { decodeSelection(encoded) }
    var tabName by rememberSaveable { mutableStateOf(heroes.first().name) }
    var hint by rememberSaveable { mutableStateOf<String?>(null) }
    var showSynergies by rememberSaveable { mutableStateOf(false) }
    val activeHero = heroes.firstOrNull { it.name == tabName } ?: heroes.first()
    val partner = if (activeHero == HeroId.RHEN) HeroId.ILSA else HeroId.RHEN
    val chosenOf: (HeroId) -> List<CardAbilityId> = { hero ->
        selection[hero] ?: initial[hero] ?: CollectionCatalogue.baseAbilities(hero, config)
    }
    val complete = heroes.all { selection[it].orEmpty().size == DeckRules.ABILITIES_PER_DECK }
    val pairs = SynergyRules.pairsFor(chosenOf(HeroId.RHEN), chosenOf(HeroId.ILSA))
    val groups = remember(pairs, activeHero) { deckSynergyGroups(activeHero, pairs) }
    // The Pontes this ruleset has and the profile unlocked or the journey lent (base first). One = a fixed seal, no choice (J.1 is always
    // the base Ponte).
    val bridges = remember(config, unlocked, loanedBridges) { deckBridgeChoices(config, unlocked, loanedBridges) }
    val bridgeIsLoaned: (CardAbilityId) -> Boolean = { b -> b in loanedBridges && unlocked.values.none { b in it } }
    var bridgeName by rememberSaveable { mutableStateOf((initialBridge.takeIf { it in bridges } ?: bridges.first()).name) }
    val currentBridge = CardAbilityId.valueOf(bridgeName).takeIf { it in bridges } ?: bridges.first()

    if (onBack != null) BackHandler(onBack = onBack)

    Box(Modifier.fillMaxSize().background(world.background).testTag("deck-screen")) {
        // The act's scene behind the header, under a veil that melts into the background before the cards.
        Image(backdropPainter(backgroundRes ?: world.assets.homeBackgroundRes), null, contentScale = ContentScale.Crop,
            alignment = Alignment.TopCenter, modifier = Modifier.fillMaxWidth().fillMaxHeight(.36f).testTag("deck-backdrop"))
        Box(Modifier.fillMaxWidth().fillMaxHeight(.36f).background(Brush.verticalGradient(listOf(
            world.background.copy(alpha = .50f), world.background.copy(alpha = .74f), world.background))))

        BoxWithConstraints(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        // Em telas de 640 dp com navegação por gestos (navigationBars = 0, maxHeight ~606 dp), 1 linha de sinergia mantém as cartas legíveis sem exigir rolagem.
        val synergyRows = if (maxHeight < 630.dp) 1 else SYNERGY_COLLAPSED_ROWS
        Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
            CollectionHeader(title, onBack, "deck-back") {
                BridgeSeal(
                    currentBridge = currentBridge,
                    canToggle = bridges.size > 1,
                    loaned = bridgeIsLoaned(currentBridge),
                    onToggle = {
                        val next = bridges[(bridges.indexOf(currentBridge) + 1) % bridges.size]
                        bridgeName = next.name
                        onPlaySoundCue(PlaybackSoundCue.BRIDGE)
                        hint = bridgeLinePt(next, loaned = bridgeIsLoaned(next), config = config)
                    }
                )
            }
            if (showOpenTestNotice) WordSafeText(
                "Todas as cartas e Pontes estão liberadas para teste, e o baralho inicial já está pronto para lutar.",
                modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp).testTag("deck-open-test-notice"),
                color = world.muted,
                fontSize = 12.sp,
                lineHeight = 16.sp
            )
            if (heroes.size > 1) Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (hero in heroes) DeckHeroPlate(hero, selection[hero].orEmpty().size, hero == activeHero, "deck-tab:${hero.name}",
                    Modifier.weight(1f)) { tabName = hero.name; hint = null }
            } else DeckHeroPlate(activeHero, selection[activeHero].orEmpty().size, selected = true, tag = "deck-hero",
                modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp), onClick = null)

            // Cards: real faces sized to the free height (3 per row at 360 dp); the grid scrolls only when even the smallest face does not fit.
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                val options = pool(activeHero)
                val chosen = selection[activeHero].orEmpty()
                val fontScale = LocalDensity.current.fontScale.coerceAtLeast(1f)
                val gap = 8.dp
                val columns = if (maxWidth >= 280.dp) 3 else 2
                val rows = ((options.size + columns - 1) / columns).coerceAtLeast(1)
                val labelHeight = 30.dp * fontScale
                val tileChrome = 8.dp + 3.dp + labelHeight // tile padding, spacing, name
                val byWidth = (maxWidth - gap * (columns - 1)) / columns - 8.dp
                // Folga de 6 dp para absorver arredondamento subpixel (roundToPx) entre linhas em telas de alta densidade (ex.: 600 dpi).
                val byHeight = ((maxHeight - 6.dp - gap * (rows - 1)) / rows - tileChrome) / 1.5f
                val faceWidth = minOf(byWidth, byHeight, 132.dp).coerceAtLeast(64.dp)
                val viewport = maxHeight
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).testTag("deck-scroll")) {
                  Column(Modifier.fillMaxWidth().heightIn(min = viewport), verticalArrangement = Arrangement.spacedBy(gap, Alignment.CenterVertically),
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    for (rowCards in options.chunked(columns)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                            for (id in rowCards) DeckAbilityCard(
                                hero = activeHero, id = id, selected = id in chosen,
                                loaned = id in (loaned[activeHero] ?: emptySet()) && id !in (unlocked[activeHero] ?: emptySet()),
                                linked = groups.any { id in it.myCards }, partner = partner,
                                faceWidth = faceWidth, labelHeight = labelHeight, config = config
                            ) {
                                val next = when {
                                    id in chosen -> { hint = null; chosen - id }
                                    // An alternative card says what it replaces and what it trades when it enters the deck.
                                    chosen.size < DeckRules.ABILITIES_PER_DECK -> { hint = alternativeLinePt(id, config); chosen + id }
                                    else -> { hint = "Já são ${DeckRules.ABILITIES_PER_DECK}. Retire uma para trocar."; chosen }
                                }
                                if (next != chosen) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                encoded = encodeSelection(selection + (activeHero to next))
                            }
                        }
                    }
                  }
                }
                // Over the grid, not in the flow: the cards never move under the finger when the hint appears.
                hint?.let {
                    Text(it, color = world.onAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 4.dp)
                            .background(world.accent.copy(alpha = .94f), GameShapes.Panel).padding(horizontal = 10.dp, vertical = 6.dp)
                            .testTag("deck-hint").semantics { liveRegion = LiveRegionMode.Polite })
                }
            }

            if (showSynergies) {
                SynergyPanel(groups, activeHero, partner, synergyRows, onCollapse = { showSynergies = false }, Modifier.padding(top = 6.dp))
            } else {
                val toggleLabel = if (groups.isEmpty()) "Sinergias (0) ▾" else "Sinergias (${groups.size}) · com ${partner.displayName} ▾"
                GameOutlinedButton(
                    onClick = { showSynergies = true },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp).heightIn(min = 44.dp).testTag("deck-synergy-toggle")
                ) {
                    Text(toggleLabel, color = world.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }

            // Reserved line: the note appearing (2 of 3) must not resize the cards under the finger.
            Box(Modifier.fillMaxWidth().heightIn(min = 18.dp * LocalDensity.current.fontScale.coerceAtLeast(1f)).padding(top = 2.dp),
                contentAlignment = Alignment.CenterStart) {
                if (!complete) Text("Escolha ${DeckRules.ABILITIES_PER_DECK} habilidades para cada herói.", color = world.muted, fontSize = 12.sp,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.testTag("deck-incomplete"))
            }
            GameButton(
                onClick = {
                    // Every chosen card goes to the confirmation, the loaned ones included (never dropped in silence).
                    onConfirm(heroes.associateWith { hero -> deckConfirmationOrder(hero, selection[hero].orEmpty()) }, currentBridge)
                },
                enabled = complete,
                modifier = Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 6.dp).testTag("deck-confirm")
            ) { Text(confirmLabel, fontWeight = FontWeight.Bold) }
        }
        }
    }
}

/**
 * The cards a hero confirms, in catalogue order (the same order T.2 uses for the base three): every card of [chosen], once. A card the
 * catalogue order does not list keeps its place at the end instead of being dropped, so a loaned card (a técnica de Voltéria) always
 * reaches the engine, which is the one that accepts or refuses the deck.
 */
internal fun deckConfirmationOrder(hero: HeroId, chosen: List<CardAbilityId>): List<CardAbilityId> {
    val picked = chosen.distinct()
    val ordered = CollectionCatalogue.ownedAbilities(hero).filter { it in picked }
    return ordered + picked.filter { it !in ordered }
}

/**
 * The Pontes the deck screen offers (base first): the ones of [config] that the profile unlocked ([unlocked]) or that the journey lent to
 * the pair ([loanedBridges], B5.10), each accepted by [DeckRules.validateBridge] (the Alvorada Dupla only for Rhen and Ilsa).
 */
internal fun deckBridgeChoices(
    config: RulesetConfig,
    unlocked: Map<HeroId, Set<CardAbilityId>>,
    loanedBridges: Set<CardAbilityId>
): List<CardAbilityId> =
    DeckRules.availableBridges(config, HeroId.entries.associateWith { (unlocked[it] ?: emptySet()) + loanedBridges })

/** The line of a Ponte lent for the journey (deck screen hint). */
internal const val LOANED_BRIDGE_PT = "Emprestada até o fim da jornada."

/** "Alternativa a <carta-base>. Troca: ..." for an alternative card (catalogue data); null for a base card. */
internal fun alternativeLinePt(id: CardAbilityId, config: RulesetConfig = RulesetCatalogue.localJourneyRuleset): String? {
    val def = RulesetCatalogue.cardDefinitionOrNull(id)?.let { RulesetCatalogue.cardDefinition(id, config) } ?: return null
    val base = def.alternativeTo?.let { RulesetCatalogue.cardDefinitionOrNull(it)?.namePt } ?: return null
    return listOfNotNull("Alternativa a $base.", def.tradeoffTextPt).joinToString(" ")
}

/** What the deck screen says when the pair switches its Ponte: the 3 copies in each deck, and the trade of an alternative Ponte. */
internal fun bridgeLinePt(
    bridge: CardAbilityId,
    loaned: Boolean = false,
    config: RulesetConfig = RulesetCatalogue.localJourneyRuleset
): String {
    val def = RulesetCatalogue.cardDefinitionOrNull(bridge)?.let { RulesetCatalogue.cardDefinition(bridge, config) }
    return listOfNotNull("${def?.namePt ?: bridge.code} para a dupla: 3 cópias em cada deck.", LOANED_BRIDGE_PT.takeIf { loaned },
        alternativeLinePt(bridge, config)).joinToString(" ")
}

/** Discreet frame colour of a card's rarity (visual only); Comum keeps the plain frame (null). */
@Composable
internal fun rarityFrameColor(rarity: CardRarity): Color? {
    val world = LocalWorldVisualTheme.current
    return when (rarity) {
        CardRarity.COMMON -> null
        CardRarity.RARE -> world.silver
        CardRarity.SIGNATURE -> world.gold
    }
}

/**
 * "+3 Ponte": the 3 copies of the Ponte da dupla come with every deck. A seal; with more than one Ponte available ([canToggle]) a tap
 * switches the pair's single Ponte.
 */
@Composable
private fun BridgeSeal(
    currentBridge: CardAbilityId = RulesetCatalogue.defaultBridgeAbility,
    canToggle: Boolean = false,
    /** The Ponte is lent for this journey (B5.10): the seal says so, in text and to TalkBack. */
    loaned: Boolean = false,
    onToggle: (() -> Unit)? = null
) {
    val world = LocalWorldVisualTheme.current
    val shape = RoundedCornerShape(50)
    val bridgeDef = RulesetCatalogue.cardDefinitionOrNull(currentBridge)
    val bridgeName = bridgeDef?.namePt ?: currentBridge.code
    // The base Ponte keeps the short "+3 Ponte"; another Ponte da dupla shows its name.
    val compact = LocalDensity.current.fontScale >= 1.3f || loaned
    val bridgeShort = if (currentBridge == RulesetCatalogue.defaultBridgeAbility) {
        "Ponte"
    } else {
        bridgeName
    }

    Row(
        modifier = Modifier.heightIn(min = if (canToggle) 48.dp else 32.dp).background(world.bridgeSurface, shape).gameFrame(world.bridge, shape, detailed = false)
            .padding(start = 3.dp, end = 9.dp, top = 3.dp, bottom = 3.dp).testTag("deck-bridge")
            .then(if (canToggle && onToggle != null) Modifier.clickable(onClick = onToggle) else Modifier)
            .semantics(mergeDescendants = true) {
                contentDescription = "$bridgeName${if (loaned) ", emprestada para esta jornada" else ""}, 3 cópias em cada deck, obrigatórias." +
                    if (canToggle) " Toque para trocar a Ponte da dupla." else " Não podem ser removidas."
            },
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (!compact) Image(worldArtPainter(world.assets.cardArtRes(currentBridge), world.assets.cardArtCrop(currentBridge)),
            null, contentScale = ContentScale.Crop, modifier = Modifier.size(24.dp).clip(CircleShape).border(1.dp, world.bridge, CircleShape))
        Column(Modifier.widthIn(max = 136.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            WordSafeText("+3 $bridgeShort", color = world.bridge, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            if (loaned) Text("Emprestada", color = world.onAccent, fontSize = 9.sp, lineHeight = 11.sp,
                fontWeight = FontWeight.Bold, maxLines = 1,
                modifier = Modifier.background(world.accent.copy(alpha = .94f), GameShapes.Panel)
                    .padding(horizontal = 4.dp).testTag("deck-bridge-loaned"))
        }
    }
}

/** Hero tab (or the single hero's plate): portrait with an affinity ring, name and the 3/3 count as gems. */
@Composable
private fun DeckHeroPlate(hero: HeroId, count: Int, selected: Boolean, tag: String, modifier: Modifier = Modifier, onClick: (() -> Unit)?) {
    val world = LocalWorldVisualTheme.current
    val affinity = world.heroAffinity(hero)
    val total = DeckRules.ABILITIES_PER_DECK
    val shape = GameShapes.Button
    Row(
        modifier.heightIn(min = 52.dp)
            .background(if (selected) lerp(world.background, affinity, .16f).copy(alpha = .94f) else world.surface.copy(alpha = .72f), shape)
            .gameFrame(if (selected) world.accent else world.outline, shape, selected = selected, detailed = false)
            .then(if (onClick != null) Modifier.selectable(selected = selected, role = Role.Tab, onClick = onClick) else Modifier)
            .testTag(tag)
            .semantics(mergeDescendants = true) { contentDescription = "${hero.displayName}, $count de $total habilidades" }
            .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Image(world.assets.heroPainter(hero, avatar = true), null, contentScale = ContentScale.Crop,
            modifier = Modifier.size(42.dp).graphicsLayer { alpha = if (selected) 1f else .62f }.clip(CircleShape)
                .border(2.dp, affinity.copy(alpha = if (selected) 1f else .4f), CircleShape))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(hero.displayName, color = if (selected) world.text else world.muted, fontFamily = GameDisplayFont, fontWeight = FontWeight.Bold,
                fontSize = 17.sp, lineHeight = 19.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            DeckGems(count, total, affinity, dim = !selected)
        }
    }
}

/** The chosen count as cut gems (filled = chosen). Described by the plate it sits on. */
@Composable
private fun DeckGems(filled: Int, total: Int, color: Color, dim: Boolean) {
    val world = LocalWorldVisualTheme.current
    Row(Modifier.clearAndSetSemantics {}.testTag("deck-gems"), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        repeat(total) { index ->
            Spacer(Modifier.size(12.dp).drawWithCache {
                val c = Offset(size.width / 2, size.height / 2)
                val r = size.minDimension / 2
                val gem = Path().apply { moveTo(c.x, c.y - r); lineTo(c.x + r * .78f, c.y); lineTo(c.x, c.y + r); lineTo(c.x - r * .78f, c.y); close() }
                val tint = if (dim) color.copy(alpha = .55f) else color
                val facet = Brush.radialGradient(listOf(lerp(tint, world.highlight, .70f), tint, world.background),
                    c - Offset(r * .25f, r * .35f), r * 1.65f)
                val edge = Stroke(.8.dp.toPx())
                onDrawBehind {
                    if (index < filled) drawPath(gem, facet) else drawPath(gem, world.background)
                    drawPath(gem, if (index < filled) world.background else tint, alpha = .7f, style = edge)
                }
            })
        }
    }
}

/** One ability as a real card face: selected = full colour, accent frame and a check gem; not selected = dimmed. */
@Composable
private fun DeckAbilityCard(
    hero: HeroId,
    id: CardAbilityId,
    selected: Boolean,
    loaned: Boolean,
    linked: Boolean,
    partner: HeroId,
    faceWidth: Dp,
    labelHeight: Dp,
    config: RulesetConfig = RulesetCatalogue.localJourneyRuleset,
    onToggle: () -> Unit
) {
    val world = LocalWorldVisualTheme.current
    val def = RulesetCatalogue.cardDefinitionOrNull(id)?.let { RulesetCatalogue.cardDefinition(id, config) }
    val type = def?.cardType
    val name = def?.namePt ?: id.code
    val shape = GameShapes.Panel
    val alternative = alternativeLinePt(id, config)
    val rarityColor = def?.let { rarityFrameColor(it.rarity) }
    val accent = if (linked) world.heroAffinity(partner) else world.accent
    Column(
        Modifier.width(faceWidth + 8.dp)
            .background(if (selected) world.accentSurface else Color.Transparent, shape)
            .journeyInlay(accent, selected)
            .then(when {
                selected -> Modifier.gameFrame(accent, shape, selected = true, detailed = false)
                // Rarity is only a frame (eras-e-economia §2.6): a thin edge on a card not chosen.
                rarityColor != null -> Modifier.border(1.dp, rarityColor.copy(alpha = .7f), shape)
                else -> Modifier
            })
            .selectable(selected = selected, role = Role.Checkbox, onClick = onToggle)
            .testTag("deck-card:${id.name}")
            .semantics { contentDescription = buildString {
                append(name)
                if (type != null) append(", ").append(roleLabel(type))
                if (loaned) append(", emprestada para esta jornada")
                if (def != null && def.rarity != CardRarity.COMMON) append(", ").append(def.rarity.displayName.lowercase())
                alternative?.let { append(". ").append(it) }
                append(if (selected) ", escolhida" else ", não escolhida")
                if (linked) append(", em sinergia com ").append(partner.displayName)
            } }
            .padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Box(Modifier.size(faceWidth, faceWidth * 1.5f)) {
            GameCardFace(BattleCardVisual(id, CardRank.BRONZE, hero, listOf("deck:${id.name}"), rules = config, baseArt = true),
                Modifier.fillMaxSize().graphicsLayer { alpha = if (selected) 1f else .65f }.clearAndSetSemantics {}, showTitle = false)
            if (selected) Box(Modifier.align(Alignment.TopEnd).padding(top = 3.dp, end = 3.dp).size(20.dp)
                .background(accent, CircleShape).border(1.5.dp, world.background, CircleShape).clearAndSetSemantics {},
                contentAlignment = Alignment.Center) {
                Text("✓", color = contentOn(accent), fontSize = 12.sp, fontWeight = FontWeight.Black)
            }
            // "Alt.": a discreet seal for an alternative card (the full line shows when it enters the deck).
            // D4-FIX: selo e nome usam WordSafeText: com fonte grande o rótulo encolhe só o necessário, sem "Alternativ" nem "Investid/a".
            if (alternative != null && !loaned) WordSafeText("Alternativa", color = world.text, fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 1,
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = faceWidth * .1f)
                    .background(world.surface.copy(alpha = .9f), GameShapes.Panel)
                    .border(1.dp, rarityColor ?: world.outline, GameShapes.Panel).padding(horizontal = 4.dp, vertical = 1.dp)
                    .testTag("deck-alt:${id.name}").clearAndSetSemantics {})
            if (loaned) WordSafeText("Emprestada", color = world.onAccent, fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 1,
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = faceWidth * .1f)
                    .background(world.accent.copy(alpha = .94f), GameShapes.Panel).padding(horizontal = 4.dp, vertical = 1.dp)
                    .testTag("deck-loaned:${id.name}").clearAndSetSemantics {})
        }
        WordSafeText(name, color = if (selected) world.text else world.muted, fontSize = 12.sp, lineHeight = 14.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold, textAlign = TextAlign.Center,
            maxLines = 2,
            modifier = Modifier.fillMaxWidth().height(labelHeight).clearAndSetSemantics {})
    }
}

// ------------------------------------------------------------------------------------------------------------------------ synergy

/**
 * Short labels of the synergy relations, keyed by the same tag pairs as [SynergyRules] (catalogue data, no rule reads it). A relation
 * that has no label here (a new rule) falls back to the core sentence, so nothing is ever hidden.
 */
private data class SynergyCue(val ilsaProvides: Boolean, val provides: SynergyTag, val benefits: SynergyTag, val shortPt: String)

private val synergyCues = listOf(
    SynergyCue(true, SynergyTag.SETS_SHATTER, SynergyTag.BENEFITS_FROM_SHATTER, "Estilhaçar: dano extra"),
    SynergyCue(true, SynergyTag.SETS_FREEZE, SynergyTag.BENEFITS_FROM_FREEZE, "Congelar: cancela intenção"),
    SynergyCue(true, SynergyTag.BUFFS_PARTNER_ATTACK, SynergyTag.BENEFITS_FROM_PARTNER_BUFF, "Fortalece o Ataque"),
    SynergyCue(false, SynergyTag.SETS_SCORCH, SynergyTag.BENEFITS_FROM_SCORCH, "Chamuscar: mais dano"),
    SynergyCue(false, SynergyTag.GIVES_ALLY_GUARD, SynergyTag.BENEFITS_FROM_ALLY_GUARD, "Guarda: controle seguro"),
    SynergyCue(true, SynergyTag.GIVES_ALLY_GUARD, SynergyTag.DRAWS_ATTACKS, "Provocar + Guarda")
)

/**
 * One synergy row: a card of the partner, the cards of the active hero it works with, and one short phrase. [partnerArms] = the partner's
 * card prepares mine (arrow to my cards); [mineArm] = mine prepare the partner's. [detailsPt] are the core sentences, without repetition.
 */
internal data class DeckSynergyGroup(
    val partnerCard: CardAbilityId,
    val myCards: List<CardAbilityId>,
    val partnerArms: Boolean,
    val mineArm: Boolean,
    val shortPt: String,
    val detailsPt: List<String>
)

/** Groups the pairs of [SynergyRules.pairsFor] by the partner's card, seen from [active] (deck order kept). */
internal fun deckSynergyGroups(active: HeroId, pairs: List<SynergyPair>): List<DeckSynergyGroup> {
    val activeIsRhen = active == HeroId.RHEN
    return pairs.groupBy { if (activeIsRhen) it.cardB else it.cardA }.map { (partnerCard, group) ->
        val cues = group.flatMap(::cuesFor).distinct()
        // A cue "provided by Ilsa" is provided by the partner when the active hero is Rhen.
        val partnerArms = cues.any { it.ilsaProvides == activeIsRhen }
        val mineArm = cues.any { it.ilsaProvides != activeIsRhen }
        val details = group.map { it.textPt }.distinct()
        DeckSynergyGroup(partnerCard, group.map { if (activeIsRhen) it.cardA else it.cardB }.distinct(),
            partnerArms = partnerArms || cues.isEmpty(), mineArm = mineArm,
            shortPt = cues.map { it.shortPt }.distinct().joinToString(" · ").ifEmpty { details.first() }, detailsPt = details)
    }
}

private fun cuesFor(pair: SynergyPair): List<SynergyCue> {
    val rhen = RulesetCatalogue.cardDefinitionOrNull(pair.cardA)?.synergyTags ?: return emptyList()
    val ilsa = RulesetCatalogue.cardDefinitionOrNull(pair.cardB)?.synergyTags ?: return emptyList()
    return synergyCues.filter { cue ->
        if (cue.ilsaProvides) cue.provides in ilsa && cue.benefits in rhen else cue.provides in rhen && cue.benefits in ilsa
    }
}

@Composable
private fun SynergyPanel(groups: List<DeckSynergyGroup>, active: HeroId, partner: HeroId, collapsedRows: Int, onCollapse: () -> Unit, modifier: Modifier = Modifier) {
    val world = LocalWorldVisualTheme.current
    val shape = GameShapes.Panel
    var showAll by rememberSaveable { mutableStateOf(false) }
    var openCard by rememberSaveable { mutableStateOf<String?>(null) }
    val visible = if (showAll) groups else groups.take(collapsedRows)
    val scroll = rememberScrollState()
    Column(
        modifier.fillMaxWidth().heightIn(max = 236.dp).background(world.surface, shape).gameFrame(world.outline, shape, detailed = false)
            .padding(horizontal = 8.dp, vertical = 4.dp).animateContentSize().testTag("deck-synergy-panel")
    ) {
        Row(Modifier.fillMaxWidth().heightIn(min = 30.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Sinergia com ${partner.displayName}", color = world.accent, fontSize = 13.sp, fontWeight = FontWeight.Bold,
                fontFamily = GameDisplayFont, modifier = Modifier.weight(1f).semantics { heading() })
            if (groups.size > collapsedRows) Text(if (showAll) "Menos ▴" else "Ver todos (${groups.size}) ▾", color = world.accent,
                fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.heightIn(min = 30.dp).clickable(role = Role.Button) { showAll = !showAll }
                    .padding(horizontal = 6.dp, vertical = 6.dp).testTag("deck-synergy-more"))
            Text("Fechar ▴", color = world.muted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.heightIn(min = 30.dp).clickable(role = Role.Button) { onCollapse() }
                    .padding(horizontal = 6.dp, vertical = 6.dp).testTag("deck-synergy-toggle"))
        }
        Column(Modifier.weight(1f, fill = false).verticalScroll(scroll).semantics { liveRegion = LiveRegionMode.Polite }) {
            if (groups.isEmpty()) Text(
                "Nenhum par ainda. Tente Estilhaçar ou Congelar de Ilsa com Ataques de Rhen.",
                color = world.muted, fontSize = 12.sp, lineHeight = 15.sp, modifier = Modifier.padding(bottom = 4.dp).testTag("deck-synergy-empty")
            ) else visible.forEachIndexed { index, group ->
                val open = openCard == group.partnerCard.name
                SynergyRow(group, active, partner, open, index) { openCard = if (open) null else group.partnerCard.name }
            }
        }
    }
}

@Composable
private fun SynergyRow(group: DeckSynergyGroup, active: HeroId, partner: HeroId, open: Boolean, index: Int, onToggle: () -> Unit) {
    val world = LocalWorldVisualTheme.current
    val partnerName = RulesetCatalogue.cardDefinitionOrNull(group.partnerCard)?.namePt ?: group.partnerCard.code
    val arrow = when {
        group.partnerArms && group.mineArm -> "⇄"
        group.mineArm -> "←"
        else -> "→"
    }
    Column(Modifier.fillMaxWidth().clickable(onClickLabel = if (open) "Recolher" else "Ver detalhes", onClick = onToggle)
        .testTag("deck-synergy:$index")
        .semantics(mergeDescendants = true) {
            contentDescription = "$partnerName de ${partner.displayName} com ${group.myCards.joinToString(" e ") {
                RulesetCatalogue.cardDefinitionOrNull(it)?.namePt ?: it.code }}: ${group.shortPt}." +
                if (open) " " + group.detailsPt.joinToString(" ") else ""
        }) {
        Row(Modifier.fillMaxWidth().heightIn(min = 44.dp).padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            SynergyThumb(group.partnerCard, partner, 30.dp)
            Text(arrow, color = world.accent, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            // My cards overlap a little, like a small fanned hand.
            Box(Modifier.width(26.dp + 20.dp * (group.myCards.size - 1).coerceAtLeast(0)).height(26.dp)) {
                group.myCards.forEachIndexed { i, id -> SynergyThumb(id, active, 26.dp, Modifier.offset(x = 20.dp * i)) }
            }
            Text(group.shortPt, color = world.text, fontSize = 12.sp, lineHeight = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(start = 3.dp))
            Text(if (open) "▴" else "▾", color = world.muted, fontSize = 12.sp)
        }
        if (open) group.detailsPt.forEach { line ->
            Text(line, color = world.muted, fontSize = 11.sp, lineHeight = 14.sp, modifier = Modifier.padding(start = 6.dp, bottom = 4.dp))
        }
    }
}

/** Card art in a small rounded tile with the owner's affinity edge (synergy rows). */
@Composable
private fun SynergyThumb(id: CardAbilityId, owner: HeroId, size: Dp, modifier: Modifier = Modifier) {
    val world = LocalWorldVisualTheme.current
    val shape = RoundedCornerShape(5.dp)
    Image(worldArtPainter(world.assets.cardArtRes(id), world.assets.cardArtCrop(id)), null, contentScale = ContentScale.Crop,
        modifier = modifier.size(size).clip(shape).background(world.background, shape)
            .border(1.5.dp, world.heroAffinity(owner), shape))
}
