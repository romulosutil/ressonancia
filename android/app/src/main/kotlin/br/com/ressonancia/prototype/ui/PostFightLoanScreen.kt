package br.com.ressonancia.prototype.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
 * The step [JourneyPhase.POST_FIGHT_LOAN_PICK]: the act's scene behind, "Prêmio da luta", whose turn it is, and the 1 or 2 técnicas of
 * that hero as real card faces with the trade and the synergy. Tapping selects; "O que muda" and the confirmation are pinned below, like
 * every journey choice. The local pair passes the device to the hero of the turn first. [onConfirm] gets the card;
 * [RessonanciaViewModel.confirmPostFightLoan] lends it through the engine (idempotent), and reopening the app shows the same step.
 */
@Composable
internal fun JourneyPostFightLoanScreen(
    adventure: AdventureState,
    notice: String?,
    onConfirm: (CardAbilityId) -> Unit,
    onReturnHome: () -> Unit,
    reducedMotion: Boolean = false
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
    val selected = view.cards.firstOrNull { it.card.name == selectedName }
    val act = JourneyDirector.currentAct(adventure)
    val rules = RulesetCatalogue.configFor(adventure)

    Box(Modifier.fillMaxSize().background(world.background).testTag("post-fight-loan")) {
        Image(backdropPainter(world.assets.journeySceneBackgroundRes(act.sceneId)), null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        val quiet = battleMotionReduced(reducedMotion, systemAnimationsOff())
        JourneyAtmosphere(Modifier.fillMaxSize(), quiet)
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(journeyActHeaderPt(adventure), color = world.accent, fontSize = 15.sp, fontWeight = FontWeight.Bold, fontFamily = GameDisplayFont,
                    modifier = Modifier.weight(1f).semantics { heading() })
                TextButton(onClick = onReturnHome, modifier = Modifier.heightIn(min = 48.dp)) { Text("Início") }
            }
            var mapOpen by rememberSaveable(stepKey) { mutableStateOf(false) }
            JourneyMapStrip(adventure, reducedMotion = quiet, showMap = mapOpen) { mapOpen = true }
            if (mapOpen) JourneyMapDialog(adventure, quiet) { mapOpen = false }
            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (notice != null) NoticeBanner(notice)
                Text(view.titlePt, color = world.accent, fontSize = 22.sp, lineHeight = 26.sp, fontWeight = FontWeight.Bold, fontFamily = GameDisplayFont,
                    modifier = Modifier.semantics { heading() }.testTag("post-fight-loan-title"))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.semantics(mergeDescendants = true) {}.testTag("post-fight-loan-turn")) {
                    Image(world.assets.heroPainter(view.hero, avatar = true), null, contentScale = ContentScale.Crop,
                        modifier = Modifier.size(32.dp).background(world.surface, GameShapes.Button))
                    Text(view.turnPt, color = world.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                }
                GameSurface(color = world.background.copy(alpha = .78f), border = BorderStroke(1.dp, world.outline), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(if (view.cards.size == 2) "Escolha 1 das 2 técnicas para ${view.hero.displayName}." else view.promptPt, color = world.text, fontSize = 14.sp, lineHeight = 19.sp, modifier = Modifier.testTag("post-fight-loan-prompt"))
                        Text("O empréstimo vale até o fim da jornada.", color = world.muted, fontSize = 12.sp, lineHeight = 15.sp)
                        view.botNotePt?.let { Text(it, color = world.muted, fontSize = 12.sp, lineHeight = 15.sp, modifier = Modifier.testTag("post-fight-loan-bot")) }
                    }
                }
                view.cards.forEach { card ->
                    PostFightLoanCardPanel(view.hero, card, rules, selected = card == selected) { selectedName = card.card.name }
                }
            }
            if (selected != null) Column(Modifier.fillMaxWidth().background(world.background.copy(alpha = .88f), GameShapes.Panel)
                .padding(horizontal = 8.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("O que muda: ${postFightLoanConsequencePt(view.hero, selected)}", color = world.text, fontSize = 12.sp, lineHeight = 15.sp,
                    fontWeight = FontWeight.SemiBold, maxLines = 3, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth().testTag("post-fight-loan-consequence"))
                GameButton(onClick = { onConfirm(selected.card) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("post-fight-loan-confirm:${selected.card.name}")) {
                    Text("${view.hero.displayName} leva ${selected.namePt}", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

/** One técnica on offer: the card face (Bronze, the rank it enters with), its name, the card it replaces, the trade and the synergy. */
@Composable
private fun PostFightLoanCardPanel(hero: HeroId, card: PostFightLoanCardView, rules: br.com.ressonancia.core.content.RulesetConfig, selected: Boolean, onSelect: () -> Unit) {
    val world = LocalWorldVisualTheme.current
    val rarityColor = rarityFrameColor(card.rarity)
    GameSurface(
        color = if (selected) world.accentSurface else world.surface.copy(alpha = .95f), shape = GameShapes.Panel,
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) world.accent else rarityColor ?: world.outline),
        modifier = Modifier.fillMaxWidth().testTag("post-fight-loan-card:${card.card.name}")
            .selectable(selected = selected, role = Role.RadioButton, onClick = onSelect)
            .semantics { contentDescription = card.descriptionPt + if (selected) ". Escolhida" else "" }
    ) {
        Row(Modifier.journeyInlay(rarityColor ?: world.defense, selected).padding(8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
            GameCardFace(BattleCardVisual(card.card, CardRank.BRONZE, hero, listOf("postloan:${card.card.name}"), rules = rules, baseArt = true),
                Modifier.width(72.dp).height(108.dp).clearAndSetSemantics {}, showTitle = false)
            Column(Modifier.weight(1f).clearAndSetSemantics {}, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(card.namePt, color = world.accent, fontWeight = FontWeight.Bold, fontSize = 16.sp, lineHeight = 19.sp, fontFamily = GameDisplayFont,
                        modifier = Modifier.weight(1f))
                    if (selected) Text("✓", color = world.accent, fontWeight = FontWeight.Bold)
                }
                Text(listOfNotNull(card.rarity.takeIf { it != CardRarity.COMMON }?.displayName, card.alternativePt).joinToString(" · ")
                    .ifEmpty { "Técnica de Voltéria" }, color = rarityColor ?: world.muted, fontSize = 11.sp, lineHeight = 13.sp)
                Text("Bronze: ${card.bronzeEffectPt}", color = world.text, fontSize = 12.sp, lineHeight = 15.sp)
                card.tradeoffPt?.let { Text(it, color = world.text, fontSize = 12.sp, lineHeight = 15.sp, modifier = Modifier.testTag("post-fight-loan-tradeoff:${card.card.name}")) }
                card.synergyPt?.let { Text("Sinergia: $it", color = world.muted, fontSize = 12.sp, lineHeight = 15.sp,
                    modifier = Modifier.testTag("post-fight-loan-synergy:${card.card.name}")) }
            }
        }
    }
}
