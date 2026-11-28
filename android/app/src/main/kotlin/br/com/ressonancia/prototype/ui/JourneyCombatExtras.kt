package br.com.ressonancia.prototype.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import br.com.ressonancia.core.adventure.JourneyDirector
import br.com.ressonancia.core.collection.PlayerCollection
import br.com.ressonancia.core.content.AchievementCatalogue
import br.com.ressonancia.core.content.JourneyBalance
import br.com.ressonancia.core.content.JourneyCatalogue
import br.com.ressonancia.core.content.JourneyConsequence
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.VictoryRewardKind
import br.com.ressonancia.core.model.AdventureState
import br.com.ressonancia.core.model.CombatState
import br.com.ressonancia.core.model.HandStack
import br.com.ressonancia.core.model.HeroId
import br.com.ressonancia.core.model.JourneyRewardEvent
import br.com.ressonancia.core.rules.CardActionEvaluation
import br.com.ressonancia.core.rules.GameEngine
import br.com.ressonancia.prototype.ExcludeDialogFromScrollCapture
import br.com.ressonancia.prototype.persistence.LedgerEntry
import br.com.ressonancia.prototype.persistence.VictoryProgress

// Journey additions to the combat screen (0.3.0). Kept apart from CombatScreen so the combat code only gains a few call sites.

// ---------------------------------------------------------------------------------------------------------------------------------
// Visible synergy (spec section 2): a card the partner "armed" glows, with the bonus the engine preview already computed.
// ---------------------------------------------------------------------------------------------------------------------------------

/** [shortLabel] fits a card corner ("+50%"); [fullLabel] is the sentence for the accessible description and the hand list. */
internal data class SynergyHint(val shortLabel: String, val fullLabel: String)

private val BONUS_LABEL = Regex("""^(.*?)\s+(\+\d+%?)$""")

/**
 * Cards of [hand] that the committed state already armed: the engine preview of the card breaks its damage down in labelled
 * modifiers; the ones that come from a status left on the field (Estilhaçar, Chamuscar, Gelo e Brasa, or the Elo bonus waiting on the hero)
 * make the card "armada". The numbers are the preview's own (never recomputed here); a modifier created by the hero's own plan is not shown
 * as a partner synergy, because the status has to exist in [combat] before the plan.
 */
internal fun journeySynergyHints(
    combat: CombatState,
    activeHeroId: HeroId,
    hand: List<HandStack>,
    evaluate: (HandStack) -> CardActionEvaluation?
): Map<String, SynergyHint> {
    val shatter = combat.enemies.any { it.isAlive && it.hasShatter }
    val scorch = combat.enemies.any { it.isAlive && it.scorchStacks > 0 }
    val followup = combat.enemies.any { it.isAlive && it.followupArmed }
    val elo = combat.hero(activeHeroId).nextAttackBonusFixed > 0
    if (!shatter && !scorch && !followup && !elo) return emptyMap()
    fun armed(label: String) = when {
        label.startsWith("Estilhaçar") -> shatter
        label.startsWith("Chamuscar") -> scorch
        label.startsWith("Gelo e Brasa") -> followup
        label.startsWith("Elo") -> elo
        else -> false
    }
    val out = mutableMapOf<String, SynergyHint>()
    for (stack in hand) {
        val evaluation = runCatching { evaluate(stack) }.getOrNull() ?: continue
        if (!evaluation.canPlay) continue
        var bestDamage = -1
        var bestLabel: String? = null
        for (preview in evaluation.enemyTargetPreviews) {
            val label = preview.modifierBreakdownPt.firstOrNull { armed(it) } ?: continue
            if (preview.predictedReceivedDamage > bestDamage) {
                bestDamage = preview.predictedReceivedDamage
                bestLabel = label
            }
        }
        val label = bestLabel ?: continue
        val bonus = BONUS_LABEL.find(label)?.groupValues?.get(2) ?: "✦"
        out[stack.primaryPhysicalId] = SynergyHint(
            shortLabel = "✦ $bonus",
            fullLabel = "Armada pelo parceiro: $label (dano previsto $bestDamage)"
        )
    }
    return out
}

/** Subtle gold frame (slow pulse unless motion is reduced) and a corner label over a card of the hand. Draws only; takes no touch. */
@Composable
internal fun SynergyGlowOverlay(hint: SynergyHint, modifier: Modifier = Modifier) {
    val world = LocalWorldVisualTheme.current
    Box(modifier.border(2.dp, world.gold.copy(alpha = .85f), RoundedCornerShape(8.dp)).testTag("synergy-glow")) {
        Text(hint.shortLabel, color = world.onAccent, fontSize = 9.sp, fontWeight = FontWeight.Black, maxLines = 1,
            modifier = Modifier.align(Alignment.TopStart).padding(3.dp)
                .background(world.gold, RoundedCornerShape(4.dp)).padding(horizontal = 3.dp, vertical = 1.dp))
    }
}

// ---------------------------------------------------------------------------------------------------------------------------------
// Header: act, level and the blessings in force
// ---------------------------------------------------------------------------------------------------------------------------------

/** Compact chip for the combat header ("Ato 3 de 5 · Nível 3") plus a button listing the blessings in force. */
@Composable
internal fun JourneyCombatBadge(adventure: AdventureState, modifier: Modifier = Modifier, compact: Boolean = false) {
    val world = LocalWorldVisualTheme.current
    val journey = adventure.journey ?: return
    var showPerks by remember { mutableStateOf(false) }
    // compact (0.5.1, boss fight): the boss bar takes the header, so only the blessings chip stays ("✦ 2"); the act label is in the menu.
    Row(modifier.testTag("journey-combat-badge"), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        if (!compact) GameSurface(color = world.warningSurface.copy(alpha = .96f), border = BorderStroke(1.dp, world.accent.copy(alpha = .7f)), contentPadding = 2.dp) {
            Text(journeyActHeaderPt(adventure), color = world.text, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp).testTag("journey-combat-act"))
        }
        if (journey.perks.isNotEmpty()) GameSurface(color = world.accentSurface, border = BorderStroke(1.dp, world.accent), contentPadding = 2.dp,
            modifier = Modifier.heightIn(min = 32.dp).clickable(role = Role.Button, onClickLabel = "Ver bênçãos ativas") { showPerks = true }
                .testTag("journey-perks-chip")) {
            Text(if (compact) "✦ ${journey.perks.size}" else "✦ ${journey.perks.size} ${if (journey.perks.size == 1) "bênção" else "bênçãos"}",
                color = world.accent, fontSize = 11.sp, fontWeight = FontWeight.Bold,
                maxLines = 1, modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp)
                    .then(if (compact) Modifier.heightIn(min = 38.dp).wrapContentHeight() else Modifier))
        }
    }
    if (showPerks) Dialog(onDismissRequest = { showPerks = false }) {
        ExcludeDialogFromScrollCapture()
        GameSurface(color = world.surfaceRaised, border = BorderStroke(1.dp, world.accent), modifier = Modifier.fillMaxWidth().testTag("journey-perks-dialog")) {
            Column(Modifier.padding(14.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Bênçãos da jornada", color = world.accent, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                val bridgeName = adventure.activeCombat?.let { GameEngine.bridgeNameInPlay(it, RulesetCatalogue.configFor(adventure)) }
                    ?: JourneyDirector.bridgeNamePt(adventure)
                journey.perks.forEach { id ->
                    val perk = JourneyBalance.perk(id)
                    val description = perk.descriptionFor(bridgeName)
                    Column(Modifier.semantics(mergeDescendants = true) { contentDescription = "${perk.namePt}. $description" }) {
                        Text(perk.namePt + if (perk.cooperative) " · de dupla" else "", color = world.text, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text(description, color = world.muted, fontSize = 12.sp)
                    }
                }
                TextButton(onClick = { showPerks = false }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Fechar", color = world.text) }
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------------------------------------------
// Victory: Diamantes
// ---------------------------------------------------------------------------------------------------------------------------------

/** What the victory dialog says about the pay of the fight ([headline], [detail]) and of the act's bonus ([bonus], null without one). */
internal data class VictoryRewardTexts(val headline: String, val detail: String, val bonus: String?)

/**
 * The victory dialog's texts for the current fight of [adventure], from the catalogue and the profile ([collection] + its [ledger]),
 * never a literal, through [discoveryLineOf] ([PlayerCollection.discoveryOf], the same function that pays): the amount when the
 * discovery is new for this profile, "recebidos" when this very victory already paid it, "Já descoberto" when another journey (or
 * device) redeemed it; the act's bonus (caravana) likewise. Null outside a journey fight.
 */
internal fun victoryRewardTextsPt(adventure: AdventureState, collection: PlayerCollection, ledger: List<LedgerEntry>): VictoryRewardTexts? {
    val journey = adventure.journey ?: return null
    val option = JourneyDirector.currentOption(adventure) ?: return null
    val fight = option.combat ?: return null
    val definition = JourneyCatalogue.definitionOrNull(journey.definitionId) ?: return null
    // The victory id this fight gets once confirmed; if the journey already lists the same discovery, that event (and its id) wins.
    fun eventOf(key: String, kind: VictoryRewardKind): JourneyRewardEvent {
        val planned = JourneyRewardEvent(JourneyDirector.victoryId(adventure, journey.actIndex, key), kind)
        val achievementKey = AchievementCatalogue.keyFor(planned, definition)?.key ?: return planned
        return journey.rewardEvents.firstOrNull { AchievementCatalogue.keyFor(it, definition)?.key == achievementKey } ?: planned
    }
    val line = discoveryLineOf(eventOf(fight.combatKey, fight.reward), definition, collection, ledger)
    val headline = when (line.status) {
        DiscoveryStatus.NEW, DiscoveryStatus.PAID_HERE, DiscoveryStatus.PAID_BY_CODEX -> "Recompensa: " + discoveryRewardPt(line)
        DiscoveryStatus.KNOWN, DiscoveryStatus.PILOT -> discoveryRewardPt(line)
        DiscoveryStatus.NONE -> "Sem Diamantes nesta luta"
    }
    val detail = when (line.status) {
        DiscoveryStatus.NEW -> "Entram no saldo ao seguirem juntos. $DISCOVERY_RULE_PT"
        DiscoveryStatus.PILOT -> PILOT_CODEX_NOTE_PT
        else -> DISCOVERY_RULE_PT
    }
    val bonus = option.consequences.filterIsInstance<JourneyConsequence.BonusReward>().map {
        val bonusLine = discoveryLineOf(eventOf(AchievementCatalogue.BONUS_PREFIX + it.rewardKey, it.kind), definition, collection, ledger)
        when (bonusLine.status) {
            DiscoveryStatus.NEW -> "Bônus do ato: ${discoveryRewardPt(bonusLine)}, ao concluir o ato."
            DiscoveryStatus.PAID_HERE, DiscoveryStatus.PAID_BY_CODEX -> "Bônus do ato: ${discoveryRewardPt(bonusLine)}."
            DiscoveryStatus.KNOWN -> "Bônus do ato: já descoberto, sem Diamantes."
            // B4.3: the headline already says the pilot pays nothing; the act's bonus adds no second line.
            DiscoveryStatus.NONE, DiscoveryStatus.PILOT -> null
        }
    }.filterNotNull().joinToString(" ").ifEmpty { null }
    return VictoryRewardTexts(headline, detail, bonus)
}

/** The victory dialog's pay of a journey fight ([victoryRewardTextsPt]) and the achievements this victory unlocked. */
@Composable
internal fun JourneyVictoryReward(
    adventure: AdventureState,
    collection: PlayerCollection,
    ledger: List<LedgerEntry>,
    progress: VictoryProgress,
    modifier: Modifier = Modifier
) {
    val world = LocalWorldVisualTheme.current
    val texts = victoryRewardTextsPt(adventure, collection, ledger) ?: return
    GameSurface(color = world.accentSurface, shape = GameShapes.Panel, border = BorderStroke(1.dp, world.gold), modifier = modifier.fillMaxWidth().testTag("victory-reward")) {
        Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(texts.headline, color = world.gold, fontSize = 17.sp, fontWeight = FontWeight.Bold, modifier = Modifier.testTag("victory-diamonds"))
            Text(texts.detail, color = world.text, fontSize = 12.sp)
            texts.bonus?.let { Text(it, color = world.text, fontSize = 12.sp, modifier = Modifier.testTag("victory-bonus")) }
            progress.lastAchievements.forEach { Text("✦ ${it.titlePt}", color = world.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold) }
        }
    }
}
