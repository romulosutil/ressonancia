package br.com.ressonancia.prototype.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import br.com.ressonancia.core.chronicle.Chronicle
import br.com.ressonancia.core.chronicle.ChronicleCatalogue
import br.com.ressonancia.core.collection.EntitlementSource
import br.com.ressonancia.core.collection.EntitlementStore
import br.com.ressonancia.core.collection.PlayerCollection
import br.com.ressonancia.core.content.CollectionCatalogue
import br.com.ressonancia.core.content.EraCatalogue
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.model.CardAbilityId
import br.com.ressonancia.core.model.CardRank
import br.com.ressonancia.core.model.CardRarity
import br.com.ressonancia.core.model.HeroId
import br.com.ressonancia.core.model.PlaybackSoundCue
import br.com.ressonancia.core.shop.CardGrant
import br.com.ressonancia.prototype.BuildConfig
import br.com.ressonancia.prototype.ExcludeDialogFromScrollCapture
import br.com.ressonancia.prototype.economy.ProfileEntitlements
import br.com.ressonancia.prototype.economy.PurchaseResult
import br.com.ressonancia.prototype.economy.deckOwnershipOf
import br.com.ressonancia.prototype.economy.ShopPricing
import br.com.ressonancia.prototype.economy.ShopStatus
import java.util.UUID

/** Ruleset whose card numbers the collection and the deck screens quote by default. */
private val shopRules get() = RulesetCatalogue.localJourneyRuleset

/** Para técnicas da linha J.4 ("Técnicas"), lê os números e comparações de `rulesetJ4`; demais cartas leem de [rules]. */
private fun cardRulesFor(id: CardAbilityId, rules: RulesetConfig = shopRules) =
    if (RulesetCatalogue.cardDefinitionOrNull(id)?.isTechniquePack == true) RulesetCatalogue.rulesetJ4 else rules

internal fun diamondsPt(amount: Int): String = "$amount ◆"

/** How Diamantes are earned since 0.6.0 (discoveries, eras-e-economia §2): shown when a card costs more than the balance. */
internal const val EARN_DIAMONDS_PT =
    "Ganhe Diamantes descobrindo caminhos nas jornadas (cada descoberta paga uma vez por perfil), " +
        "vencendo graus da Escada da Fenda e nos marcos do Passe do Elo. " +
        "Na Loja do Hub, pacotes proporcionais cobram apenas o que falta."

internal fun heroTitlePt(hero: HeroId): String = hero.displayName

/** One line before the first purchase; the numbers are the core's ([CollectionCatalogue]), never typed here. */
private fun firstPurchaseNotePt(): String =
    if (CollectionCatalogue.FIRST_PURCHASE_PRICE * 2 == CollectionCatalogue.CARD_PRICE) "Primeira carta pela metade do preço"
    else "Primeira carta com preço reduzido"

private fun cardNamePt(id: CardAbilityId): String = RulesetCatalogue.cardDefinitionOrNull(id)?.namePt ?: id.code

/**
 * B6.5 b: a posse da Coleção e da loja, lida só do [br.com.ressonancia.core.collection.CollectionEntitlements] do perfil (nunca do
 * empréstimo de uma jornada): o "Na coleção", o botão de compra e o "já possuída".
 */
private fun PlayerCollection.ownsCard(id: CardAbilityId, rules: RulesetConfig = shopRules): Boolean =
    ProfileEntitlements.ofCollection(this, config = rules).owns(CardGrant(id))

/** B6.9: a fonte de uma carta possuída no detalhe. */
internal const val CARD_SOURCE_BASE_PT = "Carta inicial"
internal const val CARD_SOURCE_DIAMONDS_PT = "Comprada com Diamantes"

/** B6.9: uma carta emprestada pela jornada, no mercador dela (continua com preço e botão de compra quando está à venda). */
internal const val CARD_SOURCE_LOAN_PT = "Emprestada até o fim desta jornada"

/** B6.9: a linha discreta da Coleção para quem liberou Voltéria (Voltéria é um futuro de Solvarra, não outro mundo). */
internal const val OPEN_ERAS_PT = "Eras abertas: Presente · Voltéria (grátis nesta versão)"

/**
 * B6.9: a linha de fonte do detalhe de [id] em [store] ("Carta inicial", "Comprada com Diamantes" ou, só no mercador de uma jornada,
 * "Emprestada até o fim desta jornada"); null para uma carta sem fonte (à venda e não possuída, ou de Voltéria fora da loja), que fica com
 * o texto de hoje. Carta nunca tem fonte de mundo.
 */
internal fun cardSourceLinePt(
    store: EntitlementStore,
    id: CardAbilityId,
    debugBuild: Boolean = BuildConfig.DEBUG
): String? = when (store.sourceOf(CardGrant(id))) {
    EntitlementSource.BASE -> CARD_SOURCE_BASE_PT
    EntitlementSource.DIAMONDS -> CARD_SOURCE_DIAMONDS_PT
    EntitlementSource.LOAN -> CARD_SOURCE_LOAN_PT
    EntitlementSource.TEST_LOAN -> if (debugBuild) "Emprestada só para teste" else "Emprestada nesta versão"
    else -> null
}

/** B6.9: [OPEN_ERAS_PT] para quem tem Voltéria ([RessonanciaUiState.volteriaUnlocked]); null para quem só tem o Presente. */
internal fun openErasLinePt(volteriaUnlocked: Boolean): String? = OPEN_ERAS_PT.takeIf { volteriaUnlocked }

private fun isBaseCardInRules(id: CardAbilityId, rules: RulesetConfig): Boolean {
    if (id == RulesetCatalogue.defaultBridgeAbility) return true
    val owner = CollectionCatalogue.ownerOf(id) ?: return false
    return id in CollectionCatalogue.baseAbilities(owner, rules)
}

/**
 * A card the collection shows: a base card, one on sale ([CollectionCatalogue.isForSale], read from the shop's ruleset) or one this
 * profile already unlocked. A card that left the shop (failed the sidegrade parity) stays visible only to whoever owns it.
 */
private fun shownInCollection(id: CardAbilityId, collection: PlayerCollection, rules: RulesetConfig = shopRules): Boolean =
    id in RulesetCatalogue.cardsFor(rules) &&
        RulesetCatalogue.cardDefinitionOrNull(id)?.isTechniquePack != true &&
        (isBaseCardInRules(id, rules) || CollectionCatalogue.isForSale(id, rules) ||
            (!rules.baseKitJ4 && collection.ownsCard(id, rules)) ||
            (rules.baseKitJ4 && id !in CollectionCatalogue.j4ReplacedBaseIds && collection.ownsCard(id, rules)))

/** The Pontes of the shop's ruleset (the base one first): the "Ponte" tab. A Ponte has no owner; it belongs to the pair. */
private fun shopBridges(collection: PlayerCollection, rules: RulesetConfig = shopRules): List<CardAbilityId> =
    (listOf(RulesetCatalogue.defaultBridgeAbility) + CollectionCatalogue.collectibleBridgeAbilities).filter { shownInCollection(it, collection, rules) }

/** The cards of [hero] the collection shows (base first, catalogue order). */
private fun shownAbilities(hero: HeroId, collection: PlayerCollection, rules: RulesetConfig = shopRules): List<CardAbilityId> {
    val candidates = if (rules.baseKitJ4) {
        (CollectionCatalogue.j4BaseAbilities(hero) + CollectionCatalogue.collectibleAbilities(hero)).distinct()
    } else {
        CollectionCatalogue.ownedAbilities(hero)
    }
    return candidates.filter { shownInCollection(it, collection, rules) }
}

/** B5.11: the heading of the técnicas of Voltéria in the collection (only for a profile that has Voltéria). */
internal const val VOLTERIA_COLLECTION_SECTION_PT = "Técnicas de Voltéria"

/** B5.11: what the section says under its heading: no price, no purchase in this version. */
internal const val VOLTERIA_COLLECTION_NOTE_PT = "Fora da loja nesta versão. Chegam emprestadas na jornada de Voltéria."

/** The state of a técnica of Voltéria on its card face and in its detail. */
internal const val OUT_OF_SHOP_LABEL_PT = "Fora da loja"

/** 0.7.0 Etapa 1 / Etapa B: cabeçalho e nota da seção "Técnicas" na Coleção, agrupada pelos 6 pacotes (3 por herói). */
internal const val TECHNIQUES_COLLECTION_SECTION_PT = "Técnicas"
internal const val TECHNIQUES_COLLECTION_NOTE_PT = "Fora da loja nesta versão."

internal fun techniquesCollectionNotePt(): String =
    if (HeroId.entries.any { CollectionCatalogue.shopTechniqueAbilities(it).isNotEmpty() }) {
        "Desbloqueie técnicas com Diamantes. As demais chegam emprestadas nas jornadas."
    } else {
        "Fora da loja nesta versão; chegam emprestadas nas jornadas."
    }

/** Pacotes da linha "Técnicas" visíveis na aba de [hero] (vazio na aba "Ponte"). */
internal fun techniquePacksShown(hero: HeroId?): List<CollectionCatalogue.TechniquePack> =
    if (hero == null) emptyList() else CollectionCatalogue.j4TechniquePacks.filter { it.heroId == hero }

/**
 * D4-08: contagem de cartas desbloqueadas vs. disponíveis na aba de [hero] na Coleção/loja
 * (inclui kit, alternativas da era e técnicas compráveis ou já possuídas).
 */
internal fun heroCollectionCount(
    hero: HeroId,
    collection: PlayerCollection,
    rules: RulesetConfig = shopRules,
    merchant: Boolean = false
): Pair<Int, Int> {
    val rights = ProfileEntitlements.ofCollection(collection, config = rules)
    val owns: (CardAbilityId) -> Boolean = { rights.owns(CardGrant(it)) }
    val baseAndAlt = shownAbilities(hero, collection, rules)
    val techniques = if (merchant && !rules.baseKitJ4) emptyList() else {
        techniquePacksShown(hero).flatMap { it.abilities }.filter { id ->
            owns(id) || CollectionCatalogue.isForSale(id)
        }
    }
    val all = (baseAndAlt + techniques).distinct()
    return all.count(owns) to all.size
}

/**
 * B5.11: the técnicas of Voltéria the collection lists under "Técnicas de Voltéria" for the tab [hero] (or the "Ponte" tab, [hero] null):
 * the cards of the catalogue with the era `futuro_volteria`, out of the shop, in catalogue order. Empty for a profile without Voltéria
 * ([volteriaUnlocked] false, B4.2: it sees nothing of the era). A card the grid already shows (unlocked one day) is not listed twice.
 */
internal fun volteriaTechniquesShown(
    hero: HeroId?,
    collection: PlayerCollection,
    volteriaUnlocked: Boolean,
    rules: RulesetConfig = shopRules
): List<CardAbilityId> {
    if (!volteriaUnlocked) return emptyList()
    val pool = if (hero == null) CollectionCatalogue.collectibleBridgeAbilities else CollectionCatalogue.collectibleAbilities(hero)
    return pool.filter { RulesetCatalogue.cardDefinitionOrNull(it)?.eraId == EraCatalogue.FUTURO_VOLTERIA && !shownInCollection(it, collection, rules) }
}

/** Who a card is for, in player words: the hero's name, or "da dupla" for a Ponte (dono null). */
internal fun cardOwnerPt(id: CardAbilityId): String = CollectionCatalogue.ownerOf(id)?.displayName ?: "da dupla"

/** One card face for the collection grid and the detail: the same face as the combat hand, at rank Bronze. */
@Composable
internal fun CollectionCardFace(
    hero: HeroId,
    id: CardAbilityId,
    modifier: Modifier = Modifier,
    stateLabel: String? = null,
    rules: RulesetConfig = shopRules,
    compact: Boolean = false
) {
    GameCardFace(
        BattleCardVisual(id, CardRank.BRONZE, hero, listOf("collection_${id.name}"), rules = cardRulesFor(id, rules), baseArt = true),
        modifier, compact = compact, stateLabel = stateLabel
    )
}

/** Header shared by the collection and the deck screens: back, title and an optional trailing slot (balance). */
@Composable
internal fun CollectionHeader(title: String, onBack: (() -> Unit)?, backTag: String, trailing: @Composable () -> Unit = {}) {
    val world = LocalWorldVisualTheme.current
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
        if (onBack != null) TextButton(onClick = onBack, modifier = Modifier.heightIn(min = 48.dp).widthIn(min = 48.dp).testTag(backTag)) {
            Text("Voltar", color = world.text)
        }
        Text(
            title, color = world.accent, fontSize = 20.sp, fontWeight = FontWeight.Bold, fontFamily = GameDisplayFont,
            maxLines = 2, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(horizontal = 6.dp).semantics { heading() }
        )
        trailing()
    }
}

/** Hero tab: selected state is announced and drawn with a thicker frame, not by colour alone. */
@Composable
internal fun HeroTab(label: String, selected: Boolean, tag: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val world = LocalWorldVisualTheme.current
    Box(
        modifier.heightIn(min = 48.dp)
            .background(if (selected) world.accentSurface else world.surface, GameShapes.Button)
            .gameFrame(if (selected) world.accent else world.outline, GameShapes.Button, selected = selected, detailed = false)
            .selectable(selected = selected, role = Role.Tab, onClick = onClick)
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = if (selected) world.accent else world.text, fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
            fontSize = 15.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp))
    }
}

/**
 * "Coleção e loja" (jornada 0.3.0 sections 3-4). Cards of the chosen hero (base + collectible), unlock with Diamantes after a
 * confirmation that states the price and the balance afterwards, per-rank detail with partner synergy, and "Montar deck".
 * The numbers come from the catalogues; the only state kept here is what is selected on screen. No ads, no real money.
 *
 * [onPurchase] receives a purchase id generated once per confirmation dialog. [onSaveDeck] receives the confirmed decks and the pair's Ponte.
 */
@Composable
fun CollectionScreen(
    collection: PlayerCollection,
    onPurchase: (CardAbilityId, String) -> PurchaseResult,
    onSaveDeck: (Map<HeroId, List<CardAbilityId>>, CardAbilityId) -> Unit,
    onBack: () -> Unit,
    notice: String? = null,
    onPlaySoundCue: (PlaybackSoundCue) -> Unit = {},
    /** Journey merchant (0.3.0): same shop and purchase flow under "Mercador da estrada"; [onBack] means "seguir viagem" and the deck button is replaced by it. */
    merchant: Boolean = false,
    /** Backdrop behind the shop (0.3.3: the act's art for the journey merchant); null keeps the flat background. */
    backgroundRes: Int? = null,
    /** The collection cannot be written this session ([RessonanciaUiState.collectionReadOnly]): a deck is not reported as saved. */
    readOnly: Boolean = false,
    /** The profile's Crônica (0.6.0), opened by the "Crônica" button of the collection (never the merchant's); null hides the button. */
    chronicle: Chronicle? = null,
    /** "Reescrever a Crônica" after the confirmation ([RessonanciaViewModel.rewriteChronicle]); true when it was done. */
    onRewriteChronicle: () -> Boolean = { false },
    /** The codex's "visto" record ([RessonanciaUiState.codexSeen]), opened by "Códex" beside "Crônica"; null hides the button. */
    codexSeen: List<String>? = null,
    /** B4.2: the codex shows Voltéria's column only to a profile that has it. */
    volteriaUnlocked: Boolean = false,
    /**
     * B6.5/B6.9: a posse dentro da jornada do mercador ([ProfileEntitlements.ofJourney]), só para o rótulo "Emprestada até o fim desta
     * jornada". Null na Coleção aberta pelo início, que nunca vê empréstimo. A posse e o botão de compra continuam lendo só a coleção.
     */
    journeyEntitlements: EntitlementStore? = null,
    rules: RulesetConfig = RulesetCatalogue.localJourneyRuleset
) {
    val world = LocalWorldVisualTheme.current
    val rights = remember(collection, rules) { ProfileEntitlements.ofCollection(collection, config = rules) }
    val sourceStore: EntitlementStore = journeyEntitlements ?: rights
    val owns: (CardAbilityId) -> Boolean = { rights.owns(CardGrant(it)) }
    val loanedHere: (CardAbilityId) -> Boolean = { id -> journeyEntitlements?.let { ProfileEntitlements.isLoaned(it, id) } == true }
    var heroName by rememberSaveable { mutableStateOf(HeroId.RHEN.name) }
    var tabName by rememberSaveable { mutableStateOf(HeroId.RHEN.name) }
    var detailName by rememberSaveable { mutableStateOf<String?>(null) }
    var buyName by rememberSaveable { mutableStateOf<String?>(null) }
    var editingDeck by rememberSaveable { mutableStateOf(false) }
    var feedback by rememberSaveable { mutableStateOf<String?>(null) }
    var showChronicle by rememberSaveable { mutableStateOf(false) }
    var showCodex by rememberSaveable { mutableStateOf(false) }
    var pendingRitual by remember { mutableStateOf<RewardRitualData?>(null) }
    val hero = HeroId.valueOf(heroName)
    val detailId = detailName?.let(CardAbilityId::valueOf)
    val buyId = buyName?.let(CardAbilityId::valueOf)

    if (editingDeck) {
        DeckSelectionScreen(
            heroes = HeroId.entries,
            // B6.5 c: a posse do perfil, sem empréstimo (a Coleção aberta pelo início nunca vê LOAN).
            unlocked = deckOwnershipOf(rights).unlocked,
            initial = collection.deckSelection(rules).abilities,
            // The collection's deck is the one a new local journey starts with: the ruleset's cards, the profile's last Ponte.
            config = rules,
            initialBridge = collection.deckSelection(rules).bridgeAbility,
            onConfirm = { decks, bridge ->
                onSaveDeck(decks, bridge)
                editingDeck = false
                feedback = if (readOnly) "O deck não foi salvo: a coleção está em somente leitura." else "Deck salvo para novas jornadas."
            },
            onBack = { editingDeck = false }
        )
        return
    }

    Box(Modifier.fillMaxSize().background(world.background)) {
    if (backgroundRes != null) {
        Image(backdropPainter(backgroundRes), null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        Box(Modifier.fillMaxSize().background(world.background.copy(alpha = .78f)))
    }
    Column(
        Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()
            .padding(horizontal = 16.dp).testTag("collection-screen")
    ) {
        CollectionHeader(if (merchant) "Mercador da estrada" else "Coleção e loja", onBack, "collection-back") {
            DiamondBalanceChip(collection.diamonds, tag = "collection-diamonds")
        }
        Row(Modifier.fillMaxWidth().padding(top = 2.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (h in HeroId.entries) {
                val (owned, total) = heroCollectionCount(h, collection, rules, merchant)
                HeroTab("${h.displayName} · $owned/$total", h == hero && tabName != "PONTE", "collection-tab:${h.name}", Modifier.weight(1f)) {
                    onPlaySoundCue(PlaybackSoundCue.SELECT)
                    heroName = h.name
                    tabName = h.name
                }
            }
            val bridges = shopBridges(collection, rules)
            val bridgeOwned = bridges.count(owns)
            HeroTab("Ponte · $bridgeOwned/${bridges.size}", tabName == "PONTE", "collection-tab:PONTE", Modifier.weight(1f)) {
                onPlaySoundCue(PlaybackSoundCue.SELECT)
                tabName = "PONTE"
            }
        }
        Text(
            if (merchant) "O mercador troca cartas por Diamantes. Cartas novas são alternativas, não versões mais fortes; desbloquear dá as 3 cópias."
            else "As abas contam cartas e técnicas desbloqueáveis. Cada desbloqueio dá 3 cópias.",
            color = world.muted, fontSize = 12.sp, lineHeight = 15.sp,
            modifier = Modifier.padding(top = 6.dp, bottom = 4.dp).testTag("collection-note")
        )
        // B6.9: só na Coleção, e só para quem liberou Voltéria. Pacotes e mundo à venda não aparecem nesta versão.
        if (!merchant) openErasLinePt(volteriaUnlocked)?.let {
            Text(it, color = world.muted, fontSize = 12.sp, lineHeight = 15.sp,
                modifier = Modifier.padding(bottom = 4.dp).testTag("collection-open-eras"))
        }
        if (ShopPricing.isFirstPurchase(collection)) Text(
            firstPurchaseNotePt(), color = world.accent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(bottom = 4.dp).testTag("collection-first-purchase-note")
        )
        val message = feedback ?: notice
        if (message != null) Text(
            message, color = world.accent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(bottom = 4.dp).testTag("collection-feedback").semantics { liveRegion = LiveRegionMode.Polite }
        )
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f).fillMaxWidth().testTag("collection-grid")
        ) {
            val abilitiesToShow = if (tabName == "PONTE") {
                shopBridges(collection, rules)
            } else {
                shownAbilities(hero, collection, rules)
            }
            items(abilitiesToShow, key = { it.name }) { id ->
                val owned = owns(id)
                CollectionCell(hero, id, owned, ShopPricing.priceOf(collection, id),
                    regularPrice = CollectionCatalogue.priceOf(id),
                    onOpen = { detailName = id.name },
                    onBuy = { buyName = id.name },
                    loaned = !owned && loanedHere(id),
                    rules = rules)
            }
            // B5.11: the técnicas of Voltéria, only for whoever has Voltéria and never at the merchant: no price, no purchase.
            val techniques = if (merchant) emptyList() else volteriaTechniquesShown(hero.takeIf { tabName != "PONTE" }, collection, volteriaUnlocked, rules)
            if (techniques.isNotEmpty()) {
                item(key = "volteria-section", span = { GridItemSpan(maxLineSpan) }) {
                    Column(Modifier.fillMaxWidth().padding(top = 6.dp).testTag("collection-volteria-section"), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(VOLTERIA_COLLECTION_SECTION_PT, color = world.accent, fontSize = 15.sp, fontWeight = FontWeight.Bold,
                            fontFamily = GameDisplayFont, modifier = Modifier.semantics { heading() })
                        Text(VOLTERIA_COLLECTION_NOTE_PT, color = world.muted, fontSize = 12.sp, lineHeight = 15.sp,
                            modifier = Modifier.testTag("collection-volteria-note"))
                    }
                }
                items(techniques, key = { it.name }) { id ->
                    CollectionCell(CollectionCatalogue.ownerOf(id) ?: hero, id, owned = false, price = null, regularPrice = null,
                        onOpen = { detailName = id.name }, onBuy = {}, outOfShop = true, rules = rules)
                }
            }
            val techPacks = if (merchant && !rules.baseKitJ4) emptyList() else techniquePacksShown(hero.takeIf { tabName != "PONTE" })
            if (techPacks.isNotEmpty()) {
                item(key = "techniques-section", span = { GridItemSpan(maxLineSpan) }) {
                    Column(Modifier.fillMaxWidth().padding(top = 6.dp).testTag("collection-techniques-section"), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(TECHNIQUES_COLLECTION_SECTION_PT, color = world.accent, fontSize = 15.sp, fontWeight = FontWeight.Bold,
                            fontFamily = GameDisplayFont, modifier = Modifier.semantics { heading() })
                        Text(techniquesCollectionNotePt(), color = world.muted, fontSize = 12.sp, lineHeight = 15.sp,
                            modifier = Modifier.testTag("collection-techniques-note"))
                    }
                }
                for (pack in techPacks) {
                    item(key = "technique-pack:${pack.packId}", span = { GridItemSpan(maxLineSpan) }) {
                        Text(
                            pack.namePt,
                            color = world.text,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(top = 4.dp).semantics { heading() }.testTag("collection-technique-pack:${pack.packId}")
                        )
                    }
                    items(pack.abilities, key = { "tech_${it.name}" }) { id ->
                        val owned = owns(id)
                        val price = ShopPricing.priceOf(collection, id)
                        CollectionCell(
                            CollectionCatalogue.ownerOf(id) ?: hero,
                            id,
                            owned = owned,
                            price = price,
                            regularPrice = CollectionCatalogue.priceOf(id),
                            onOpen = { detailName = id.name },
                            onBuy = { buyName = id.name },
                            outOfShop = !owned && price == null,
                            loaned = !owned && loanedHere(id),
                            rules = rules
                        )
                    }
                }
            }
        }
        if (merchant) GameButton(
            onClick = { onPlaySoundCue(PlaybackSoundCue.CONFIRM); onBack() },
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp).testTag("merchant-continue")
        ) { Text("Seguir viagem", fontWeight = FontWeight.Bold) }
        else Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GameButton(
                onClick = { onPlaySoundCue(PlaybackSoundCue.SELECT); editingDeck = true },
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("collection-deck")
            ) { WordSafeText("Montar deck", fontWeight = FontWeight.Bold) }
            if (chronicle != null) GameOutlinedButton(
                onClick = { onPlaySoundCue(PlaybackSoundCue.SELECT); showChronicle = true },
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("collection-chronicle")
            ) { Text("Crônica") }
            if (chronicle != null && codexSeen != null) GameOutlinedButton(
                onClick = { onPlaySoundCue(PlaybackSoundCue.SELECT); showCodex = true },
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("collection-codex")
            ) { Text(CODEX_TITLE_PT) }
        }
    }
    }

    if (showChronicle && chronicle != null && !merchant) ChronicleDialog(
        chronicle = chronicle,
        readOnly = readOnly,
        onRewrite = {
            onPlaySoundCue(PlaybackSoundCue.CONFIRM)
            onRewriteChronicle()
        },
        onClose = { showChronicle = false }
    )

    if (showCodex && chronicle != null && codexSeen != null && !merchant) CodexDialog(
        view = remember(collection, codexSeen, chronicle, volteriaUnlocked) { codexViewOf(collection, codexSeen, chronicle, volteriaUnlocked) },
        onClose = { showCodex = false }
    )

    if (detailId != null) CardDetailDialog(
        // The face takes a hero's colours; the Ponte (dono null) keeps the tab's hero for that, and the text says "da dupla".
        hero = CollectionCatalogue.ownerOf(detailId) ?: hero,
        id = detailId,
        owned = owns(detailId),
        price = ShopPricing.priceOf(collection, detailId),
        outOfShop = !owns(detailId) && ShopPricing.priceOf(collection, detailId) == null &&
            RulesetCatalogue.cardDefinition(detailId, cardRulesFor(detailId, rules)).let {
                it.eraId == EraCatalogue.FUTURO_VOLTERIA || it.isTechniquePack
            },
        sourceLine = cardSourceLinePt(sourceStore, detailId),
        rules = rules,
        onBuy = { detailName = null; buyName = detailId.name },
        onClose = { detailName = null }
    )

    if (buyId != null) {
        // One id per confirmation dialog: a second tap on "Desbloquear" is the same purchase, never a second charge.
        val purchaseId = remember(buyId) { UUID.randomUUID().toString() }
        val price = ShopPricing.priceOf(collection, buyId)
        if (price == null || owns(buyId)) buyName = null
        else if (collection.diamonds < price) InsufficientDiamondsDialog(cardNamePt(buyId), price, collection.diamonds) { buyName = null }
        else PurchaseConfirmDialog(
            cardName = cardNamePt(buyId), price = price, balance = collection.diamonds,
            firstPurchase = ShopPricing.isFirstPurchase(collection),
            onCancel = { buyName = null },
            onConfirm = {
                val boughtCardName = cardNamePt(buyId)
                val result = onPurchase(buyId, purchaseId)
                buyName = null
                if (result.status == ShopStatus.PURCHASED) {
                    onPlaySoundCue(PlaybackSoundCue.PROMOTE)
                    pendingRitual = RewardRitualData(
                        eyebrowPt = if (merchant) "Mercador da estrada" else "Nova técnica desbloqueada",
                        titlePt = boughtCardName,
                        subtitlePt = "3 cópias adicionadas à sua coleção. Saldo: ${diamondsPt(result.balance)}.",
                        badgeTextPt = "−${result.charged} ◆",
                        primaryActionPt = if (merchant) "Continuar" else "Equipar no deck",
                        secondaryActionPt = if (merchant) null else "Fechar",
                        isDiamondPurchase = true
                    )
                } else {
                    onPlaySoundCue(PlaybackSoundCue.CONFIRM)
                }
                feedback = when (result.status) {
                    ShopStatus.PURCHASED -> "$boughtCardName desbloqueada: 3 cópias na coleção. Saldo: ${diamondsPt(result.balance)}."
                    ShopStatus.ALREADY_PROCESSED -> "Essa compra já foi registrada."
                    ShopStatus.ALREADY_OWNED -> "$boughtCardName já está na coleção."
                    ShopStatus.INSUFFICIENT_DIAMONDS -> "Diamantes insuficientes. Nada foi cobrado."
                    ShopStatus.NOT_FOR_SALE -> "Esta carta não está à venda."
                    ShopStatus.SAVE_FAILED -> "Não foi possível salvar a compra. Nada foi cobrado."
                    ShopStatus.READ_ONLY -> "A coleção está em somente leitura e não pode ser alterada agora. Nada foi cobrado."
                }
            }
        )
    }

    pendingRitual?.let { ritual ->
        RewardRitualOverlay(
            data = ritual,
            onPrimaryAction = {
                pendingRitual = null
                if (!merchant) editingDeck = true
            },
            onSecondaryAction = if (merchant) null else ({ pendingRitual = null }),
            onDismiss = { pendingRitual = null }
        )
    }
}

@Composable
private fun CollectionCell(
    hero: HeroId, id: CardAbilityId, owned: Boolean, price: Int?, regularPrice: Int?, onOpen: () -> Unit, onBuy: () -> Unit,
    /** B5.11: fora da loja nesta versão: sem preço nem botão, "Fora da loja" na face. */
    outOfShop: Boolean = false,
    /** B6.9: emprestada pela jornada do mercador e não possuída: diz até quando, e continua com preço e botão quando está à venda. */
    loaned: Boolean = false,
    rules: RulesetConfig = shopRules
) {
    val world = LocalWorldVisualTheme.current
    val def = RulesetCatalogue.cardDefinitionOrNull(id)?.let { RulesetCatalogue.cardDefinition(id, cardRulesFor(id, rules)) }
    val type = def?.cardType
    val roleName = type?.let(::roleLabel).orEmpty()
    val status = when {
        owned -> "na coleção"
        outOfShop -> if (def?.isTechniquePack == true) "fora da loja nesta versão, chega emprestada na jornada" else "fora da loja nesta versão, chega emprestada na jornada de Voltéria"
        price != null -> "bloqueada, desbloquear por $price Diamantes"
        else -> "bloqueada"
    } + if (loaned) ", ${CARD_SOURCE_LOAN_PT.lowercase()}" else ""
    val baseName = def?.alternativeTo?.let(::cardNamePt)
    val rarity = def?.rarity ?: CardRarity.COMMON
    val rarityColor = rarityFrameColor(rarity)
    Column(Modifier.testTag("collection-card:${id.name}"), horizontalAlignment = Alignment.CenterHorizontally) {
        CollectionCardFace(
            hero, id,
            Modifier.fillMaxWidth().aspectRatio(2f / 3f)
                // Rarity is only a frame (eras-e-economia §2.6): Comum keeps the plain card.
                .then(if (rarityColor != null) Modifier.border(1.5.dp, rarityColor, GameShapes.Panel) else Modifier)
                .alpha(if (owned) 1f else .55f)
                .clickable(role = Role.Button, onClick = onOpen)
                .semantics { contentDescription = buildString {
                    append("${cardNamePt(id)}, $roleName")
                    if (rarity != CardRarity.COMMON) append(", ").append(rarity.displayName.lowercase())
                    if (baseName != null) append(", alternativa a ").append(baseName)
                    append(", $status. Toque para ver detalhes.")
                } },
            stateLabel = if (owned) null else if (outOfShop) OUT_OF_SHOP_LABEL_PT else "Bloqueada",
            rules = rules
        )
        if (baseName != null) WordSafeText(
            "Alternativa a $baseName",
            color = world.muted,
            fontSize = 10.sp,
            lineHeight = 12.sp,
            textAlign = TextAlign.Center,
            maxLines = 3,
            modifier = Modifier.fillMaxWidth().padding(top = 2.dp).testTag("collection-alt:${id.name}").clearAndSetSemantics {}
        )
        if (loaned) Text(CARD_SOURCE_LOAN_PT, color = world.accent, fontSize = 10.sp, lineHeight = 12.sp, fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center, maxLines = 3, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth().padding(top = 2.dp).testTag("collection-loaned:${id.name}").clearAndSetSemantics {})
        Spacer(Modifier.height(4.dp))
        if (owned) {
            Box(Modifier.fillMaxWidth().heightIn(min = 48.dp), contentAlignment = Alignment.Center) {
                Text("Na coleção", color = world.recovery, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center, modifier = Modifier.testTag("collection-owned:${id.name}"))
            }
        } else if (outOfShop) {
            Box(Modifier.fillMaxWidth().heightIn(min = 48.dp), contentAlignment = Alignment.Center) {
                Text(OUT_OF_SHOP_LABEL_PT, color = world.muted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center, modifier = Modifier.testTag("collection-out-of-shop:${id.name}").clearAndSetSemantics {})
            }
        } else if (price != null) {
            GameOutlinedButton(
                onClick = onBuy,
                contentPadding = PaddingValues(4.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("collection-buy:${id.name}")
                    .semantics { contentDescription = "Desbloquear ${cardNamePt(id)} por $price Diamantes" +
                        if (regularPrice != null && price < regularPrice) ", preço reduzido da primeira compra, normalmente $regularPrice" else "" }
            ) {
                // Before the first purchase the price is the reduced one: show the regular price struck out so "20" is not a surprise.
                val reduced = regularPrice != null && price < regularPrice
                WordSafeText(buildAnnotatedString {
                    append("Desbloquear\n")
                    if (reduced) {
                        withStyle(SpanStyle(textDecoration = TextDecoration.LineThrough, fontWeight = FontWeight.Normal)) { append(regularPrice.toString()) }
                        append(" ")
                    }
                    append(diamondsPt(price))
                }, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, lineHeight = 15.sp, textAlign = TextAlign.Center)
            }
        }
    }
}

@Composable
private fun CardDetailDialog(
    hero: HeroId, id: CardAbilityId, owned: Boolean, price: Int?, outOfShop: Boolean = false,
    /** B6.9: a fonte do direito, embaixo da linha de estado ([cardSourceLinePt]); null deixa o texto de hoje. */
    sourceLine: String? = null,
    rules: RulesetConfig = shopRules,
    onBuy: () -> Unit, onClose: () -> Unit
) {
    val world = LocalWorldVisualTheme.current
    val def = RulesetCatalogue.cardDefinition(id, cardRulesFor(id, rules))
    val provisional = world.assets.isProvisionalArt(id)
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        ExcludeDialogFromScrollCapture()
        GameSurface(
            color = world.surfaceRaised, border = BorderStroke(1.dp, world.muted),
            modifier = Modifier.fillMaxWidth().padding(12.dp).heightIn(max = 680.dp).testTag("card-detail:${id.name}")
        ) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(bottom = 4.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        CollectionCardFace(hero, id, Modifier.width(88.dp).height(132.dp), rules = rules, compact = true)
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(def.namePt, color = world.accent, fontSize = 20.sp, fontWeight = FontWeight.Bold, fontFamily = GameDisplayFont,
                                modifier = Modifier.semantics { heading() })
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                RoleIcon(def.cardType, Modifier.size(20.dp), world.role(def.cardType))
                                // A Ponte has no owner (dono null): it is the pair's, never the tab's hero.
                                Text("${roleLabel(def.cardType)} · ${cardOwnerPt(id)}", color = world.text, fontSize = 13.sp,
                                    modifier = Modifier.testTag("card-owner"))
                            }
                            Text(
                                if (owned) "Na coleção · 3 cópias"
                                else if (outOfShop) if (def.isTechniquePack) "Fora da loja nesta versão · chega emprestada na jornada." else VOLTERIA_COLLECTION_NOTE_PT
                                else price?.let { "Bloqueada · ${diamondsPt(it)}" } ?: "Bloqueada",
                                color = if (owned) world.recovery else world.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.testTag("card-detail-status")
                            )
                            sourceLine?.let {
                                Text(it, color = world.muted, fontSize = 12.sp, lineHeight = 15.sp, modifier = Modifier.testTag("card-detail-source"))
                            }
                            if (def.rarity != CardRarity.COMMON) Text(def.rarity.displayName, color = rarityFrameColor(def.rarity) ?: world.muted,
                                fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.testTag("card-rarity"))
                            if (provisional) Text("Arte provisória", color = world.muted, fontSize = 12.sp)
                        }
                    }
                    EloDivider(Modifier.fillMaxWidth())
                    // 0.7.0 E1: prévia da arte de cada nível (a carta acima fica na arte base). Só para cartas com ao menos uma arte de
                    // nível própria; nas demais as três miniaturas seriam iguais.
                    if (world.assets.hasTierArt(id)) CardTierArtPreview(id, def.namePt)
                    Text("Efeito por rank", color = world.accent, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    for (rank in listOf(CardRank.BRONZE, CardRank.SILVER, CardRank.GOLD)) {
                        val spec = def.ranks[rank] ?: continue
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.testTag("card-rank-effect:${rank.name}")) {
                            // D4-FIX: a coluna cresce com a fonte (igual a 100 %) e o rótulo nunca parte ("Bronz/e").
                            WordSafeText(rank.displayName, color = world.rank(rank), fontSize = 12.sp, fontWeight = FontWeight.Bold,
                                maxLines = 1, modifier = Modifier.width(44.dp * LocalDensity.current.fontScale.coerceAtLeast(1f)))
                            Text(spec.effectTextPt, color = world.text, fontSize = 13.sp, lineHeight = 17.sp)
                        }
                    }
                    def.alternativeTo?.let { base ->
                        Text("Alternativa a ${cardNamePt(base)}", color = world.accent, fontSize = 14.sp, fontWeight = FontWeight.Bold,
                            modifier = Modifier.testTag("card-alternative"))
                    }
                    def.tradeoffTextPt?.let {
                        Text(it, color = world.accent, fontSize = 13.sp, lineHeight = 17.sp, modifier = Modifier.testTag("card-tradeoff"))
                    }
                    def.synergyPt?.let {
                        Text("Sinergia com a dupla", color = world.accent, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        Text(it, color = world.text, fontSize = 13.sp, lineHeight = 17.sp, modifier = Modifier.testTag("card-synergy"))
                    }
                    Text("Cartas novas são alternativas, não versões mais fortes.", color = world.muted, fontSize = 12.sp, lineHeight = 15.sp)
                }
                if (!owned && price != null) GameButton(
                    onClick = onBuy, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("card-detail-buy")
                ) { Text("Desbloquear · ${diamondsPt(price)}", fontWeight = FontWeight.Bold) }
                GameOutlinedButton(onClick = onClose, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("card-detail-close")) {
                    Text("Fechar")
                }
            }
        }
    }
}

/**
 * 0.7.0 E1: as três artes da carta, Bronze, Prata e Ouro, lado a lado no detalhe da Coleção. Três colunas de larguras iguais (cabem a
 * 360 dp com fonte 1,5: a miniatura encolhe com a coluna e o rótulo é uma palavra curta que nunca parte) e nunca maiores que 112 dp.
 */
@Composable
private fun CardTierArtPreview(id: CardAbilityId, cardNamePt: String) {
    val world = LocalWorldVisualTheme.current
    Text("Arte por nível", color = world.accent, fontSize = 14.sp, fontWeight = FontWeight.Bold)
    Row(Modifier.fillMaxWidth().testTag("card-tier-art"), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for (rank in listOf(CardRank.BRONZE, CardRank.SILVER, CardRank.GOLD)) {
            Column(Modifier.weight(1f).testTag("card-tier-art:${rank.name}"), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp)) {
                WordSafeText(
                    rank.displayName,
                    color = world.rank(rank),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    modifier = Modifier.testTag("card-tier-art-label:${rank.name}")
                )
                Image(worldArtPainter(world.assets.cardArtRes(id, rank), world.assets.cardArtCrop(id)),
                    "$cardNamePt · arte do nível ${rank.displayName}",
                    contentScale = ContentScale.Crop, alignment = Alignment.TopCenter,
                    modifier = Modifier.widthIn(max = 96.dp).fillMaxWidth().aspectRatio(7f / 9f)
                        .clip(GameShapes.Card).border(1.5.dp, world.rank(rank), GameShapes.Card))
            }
        }
    }
}

@Composable
private fun PurchaseConfirmDialog(
    cardName: String, price: Int, balance: Int, firstPurchase: Boolean, onCancel: () -> Unit, onConfirm: () -> Unit
) {
    val world = LocalWorldVisualTheme.current
    Dialog(onDismissRequest = onCancel) {
        ExcludeDialogFromScrollCapture()
        GameSurface(color = world.surfaceRaised, border = BorderStroke(1.dp, world.muted), modifier = Modifier.fillMaxWidth().testTag("purchase-dialog")) {
            Column(Modifier.padding(16.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Desbloquear $cardName?", color = world.accent, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Text("Custa ${diamondsPt(price)}. Você tem ${diamondsPt(balance)}; depois da compra ficam ${diamondsPt(balance - price)}.",
                    color = world.text, fontSize = 14.sp, modifier = Modifier.testTag("purchase-summary"))
                if (firstPurchase) Text("Primeira compra com preço reduzido.", color = world.muted, fontSize = 12.sp)
                Text("A carta fica sua, com as 3 cópias, e não é cobrada duas vezes.", color = world.muted, fontSize = 12.sp)
                GameOutlinedButton(onClick = onCancel, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("purchase-cancel")) { Text("Cancelar") }
                GameButton(onClick = onConfirm, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("purchase-confirm")) {
                    Text("Desbloquear · ${diamondsPt(price)}", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun InsufficientDiamondsDialog(cardName: String, price: Int, balance: Int, onClose: () -> Unit) {
    val world = LocalWorldVisualTheme.current
    Dialog(onDismissRequest = onClose) {
        ExcludeDialogFromScrollCapture()
        GameSurface(color = world.surfaceRaised, border = BorderStroke(1.dp, world.muted), modifier = Modifier.fillMaxWidth().testTag("insufficient-dialog")) {
            Column(Modifier.padding(16.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Faltam ${diamondsPt(price - balance)}", color = world.accent, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Text("$cardName custa ${diamondsPt(price)} e você tem ${diamondsPt(balance)}. Nada foi cobrado.", color = world.text, fontSize = 14.sp)
                Text(EARN_DIAMONDS_PT, color = world.muted, fontSize = 13.sp, modifier = Modifier.testTag("insufficient-how-to-earn"))
                GameButton(onClick = onClose, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("insufficient-close")) { Text("Entendi") }
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------------------------------------------
// Crônica (0.6.0, eras-e-economia §4): what the profile's local journeys decided, and "Reescrever a Crônica".
// ---------------------------------------------------------------------------------------------------------------------------------

/** One line of the Crônica: the pivot's label and its outcome's label from the catalogue ("Ainda não decidido" when none). */
internal data class ChronicleEntryPt(val pivotId: String, val label: String, val outcome: String, val decided: Boolean)

/** The pivots of [ChronicleCatalogue.presentePivots], in their fixed order, with the outcome [chronicle] keeps for each. */
internal fun chronicleEntriesPt(chronicle: Chronicle): List<ChronicleEntryPt> = ChronicleCatalogue.presentePivots.map { pivot ->
    val outcome = chronicle.outcomes[pivot.id]
    ChronicleEntryPt(pivot.id, pivot.labelPt, outcome?.let { pivot.outcomeLabelsPt[it] ?: it } ?: CHRONICLE_UNDECIDED_PT, outcome != null)
}

internal const val CHRONICLE_UNDECIDED_PT = "Ainda não decidido"

/** True when "Reescrever a Crônica" has something to do and may write ([readOnly]: the collection cannot be written this session). */
internal fun canRewriteChronicle(chronicle: Chronicle, readOnly: Boolean): Boolean = chronicle.outcomes.isNotEmpty() && !readOnly

/**
 * The Crônica: each pivot with its outcome, and "Reescrever a Crônica" behind a confirmation that says what stays (Diamantes, cards,
 * discoveries). The button is off when nothing was decided yet or the collection is read-only.
 */
@Composable
private fun ChronicleDialog(chronicle: Chronicle, readOnly: Boolean, onRewrite: () -> Boolean, onClose: () -> Unit) {
    val world = LocalWorldVisualTheme.current
    var confirming by rememberSaveable { mutableStateOf(false) }
    var feedback by rememberSaveable { mutableStateOf<String?>(null) }
    Dialog(onDismissRequest = onClose) {
        ExcludeDialogFromScrollCapture()
        GameSurface(color = world.surfaceRaised, border = BorderStroke(1.dp, world.muted), modifier = Modifier.fillMaxWidth().testTag("chronicle-dialog")) {
            Column(Modifier.padding(16.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (confirming) {
                    Text("Voltar ao começo da linha do tempo?", color = world.accent, fontWeight = FontWeight.Bold, fontSize = 18.sp,
                        modifier = Modifier.semantics { heading() })
                    Text("Seus Diamantes, cartas e descobertas continuam.", color = world.text, fontSize = 14.sp,
                        modifier = Modifier.testTag("chronicle-rewrite-summary"))
                    GameOutlinedButton(onClick = { confirming = false }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("chronicle-rewrite-cancel")) {
                        Text("Cancelar")
                    }
                    GameButton(
                        onClick = {
                            confirming = false
                            feedback = if (onRewrite()) "A Crônica voltou ao começo. Diamantes, cartas e descobertas continuam."
                            else "Não foi possível reescrever a Crônica agora. Nada mudou."
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("chronicle-rewrite-confirm")
                    ) { Text("Reescrever", fontWeight = FontWeight.Bold) }
                } else {
                    Text("Crônica", color = world.accent, fontWeight = FontWeight.Bold, fontSize = 18.sp, fontFamily = GameDisplayFont,
                        modifier = Modifier.semantics { heading() })
                    Text("O que as suas jornadas decidiram. Cada jornada nova começa a partir daqui.", color = world.muted, fontSize = 12.sp, lineHeight = 15.sp)
                    for (entry in chronicleEntriesPt(chronicle)) {
                        Column(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}.testTag("chronicle-pivot:${entry.pivotId}")) {
                            Text(entry.label, color = world.text, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text(entry.outcome, color = if (entry.decided) world.accent else world.muted, fontSize = 13.sp,
                                modifier = Modifier.testTag("chronicle-outcome:${entry.pivotId}"))
                        }
                    }
                    feedback?.let {
                        Text(it, color = world.accent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.testTag("chronicle-feedback").semantics { liveRegion = LiveRegionMode.Polite })
                    }
                    if (readOnly) Text("A coleção está em somente leitura: a Crônica não pode ser reescrita agora.", color = world.muted, fontSize = 12.sp)
                    GameOutlinedButton(
                        onClick = { confirming = true },
                        enabled = canRewriteChronicle(chronicle, readOnly),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("chronicle-rewrite")
                    ) { Text("Reescrever a Crônica") }
                    GameButton(onClick = onClose, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("chronicle-close")) { Text("Fechar") }
                }
            }
        }
    }
}
