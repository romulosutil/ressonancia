package br.com.ressonancia.prototype.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.height
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import br.com.ressonancia.core.chronicle.Chronicle
import br.com.ressonancia.core.chronicle.EchoCatalogue
import br.com.ressonancia.core.chronicle.EchoRules
import br.com.ressonancia.core.collection.PlayerCollection
import br.com.ressonancia.core.content.Achievement
import br.com.ressonancia.core.content.AchievementCatalogue
import br.com.ressonancia.core.content.AchievementKind
import br.com.ressonancia.core.content.EraCatalogue
import br.com.ressonancia.core.content.JourneyCatalogue
import br.com.ressonancia.core.content.JourneyDefinition
import br.com.ressonancia.core.content.SiteCatalogue
import br.com.ressonancia.prototype.ExcludeDialogFromScrollCapture

// ---------------------------------------------------------------------------------------------------------------------------------
// Códex mínimo (0.6.0 Etapa 4, eras-e-economia §4): each place by era, what the profile has already seen there, the Crônica's pivots and
// "há algo novo aqui" when the current Crônica opens a variant not seen yet (never saying which). Pure reads of the profile and the
// catalogues; nothing here writes. No jargon on screen: no key, no echo, no snapshot.
// ---------------------------------------------------------------------------------------------------------------------------------

internal const val CODEX_TITLE_PT = "Códex"
internal const val CODEX_SEEN_PT = "visto"
internal const val CODEX_NOT_SEEN_PT = "ainda não visto"
internal const val CODEX_SOMETHING_NEW_PT = "há algo novo aqui"
internal const val CODEX_NO_PLACE_PT = "Este lugar não existe nesta era"

/** The name of an era on screen. */
internal fun eraNamePt(eraId: String): String = when (eraId) {
    EraCatalogue.PRESENTE -> "Presente"
    EraCatalogue.FUTURO_VOLTERIA -> "Voltéria"
    else -> eraId
}

/** One cell of the grid: the site [siteId] in era [eraId] with its name there; [seen] and [somethingNew] for this profile. */
internal data class CodexCell(val siteId: String, val eraId: String, val namePt: String, val seen: Boolean, val somethingNew: Boolean)

/** One row: the site in each era of [CodexView.eraIds], in order; null where the site does not exist in that era. */
internal data class CodexRow(val siteId: String, val cells: List<CodexCell?>)

internal data class CodexView(val eraIds: List<String>, val rows: List<CodexRow>, val pivots: List<ChronicleEntryPt>)

/** The journey whose acts are set in era [eraId] (its achievements name its acts), or null. */
private fun definitionOfEra(eraId: String): JourneyDefinition? =
    listOf(JourneyCatalogue.world1, JourneyCatalogue.volteria).firstOrNull { AchievementCatalogue.eraOf(it) == eraId }

/**
 * The echo variants of site [siteId] in era [eraId] that the Crônica [chronicle] opens now and the profile has not seen ([known] false):
 * the variant itself (its `SCENE` key) or a fight or bonus that only the option the echo creates or puts in place offers. Nothing else
 * lights "há algo novo aqui": a fight of the act's own options not done yet is just the default route, not something the Crônica opened
 * (a new profile would see almost everything lit). Catalogue order; pure.
 */
private fun newEchoVariantsHere(eraId: String, siteId: String, chronicle: Chronicle, achievementsHere: List<Achievement>, known: (String) -> Boolean): Boolean {
    val definition = definitionOfEra(eraId)
    val sceneId = SiteCatalogue.site(siteId)?.inEra(eraId)?.sceneId
    val actIndex = definition?.acts?.indexOfFirst { it.sceneId == sceneId }?.takeIf { it >= 0 }
    return EchoCatalogue.echoes.filter { it.target.eraId == eraId && it.target.siteId == siteId && it.condition.holdsIn(chronicle) }.any { echo ->
        if (!known(EchoRules.sceneKeyOf(echo))) return@any true
        val option = echo.option ?: return@any false
        if (definition == null || actIndex == null) return@any false
        // What only the echo's option offers: its reward keys minus the ones the act's own options already have.
        val act = definition.act(actIndex)
        val onlyHere = AchievementCatalogue.engineKeysOf(act.copy(options = listOf(option))) - AchievementCatalogue.engineKeysOf(act)
        achievementsHere.any { it.actNumber == actIndex + 1 && it.engineKey in onlyHere && !known(it.key) }
    }
}

/**
 * The codex of the profile ([collection]'s paid discoveries, the [codexSeen] ones that paid nothing, its [chronicle]): one row per site
 * of [SiteCatalogue] in its order, one column per era (Presente, and Voltéria only when [volteriaUnlocked], B4.2). A site is "visto" in an
 * era once a discovery of that site there (its visit mark included: the pair passed by it, fight or not), or the ending of that era's
 * journey (which passes by every site), is known to the profile. "Há algo novo aqui" only when an echo variant of that site there is
 * reachable with the current Crônica and not seen yet ([newEchoVariantsHere]). Deterministic: lists only, in catalogue order.
 */
internal fun codexViewOf(collection: PlayerCollection, codexSeen: List<String>, chronicle: Chronicle, volteriaUnlocked: Boolean): CodexView {
    val eraIds = listOfNotNull(EraCatalogue.PRESENTE, EraCatalogue.FUTURO_VOLTERIA.takeIf { volteriaUnlocked })
    val known: (String) -> Boolean = { key -> collection.isRedeemed(key) || key in codexSeen }
    val rows = SiteCatalogue.sites.map { site ->
        CodexRow(site.id, eraIds.map { eraId ->
            site.inEra(eraId)?.let { inEra ->
                val achievements = AchievementCatalogue.achievementsOf(eraId)
                val here = achievements.filter { it.kind != null && it.siteId == site.id }
                val endingSeen = achievements.any { it.kind == AchievementKind.ENDING && known(it.key) }
                CodexCell(
                    siteId = site.id, eraId = eraId, namePt = inEra.namePt,
                    seen = endingSeen || here.any { known(it.key) },
                    somethingNew = newEchoVariantsHere(eraId, site.id, chronicle, here, known)
                )
            }
        })
    }
    return CodexView(eraIds, rows, chronicleEntriesPt(chronicle))
}

/** "Vila de Solvarra, Presente: visto. Há algo novo aqui." for TalkBack. */
internal fun codexCellDescriptionPt(cell: CodexCell): String =
    "${cell.namePt}, ${eraNamePt(cell.eraId)}: ${if (cell.seen) CODEX_SEEN_PT else CODEX_NOT_SEEN_PT}." +
        if (cell.somethingNew) " ${CODEX_SOMETHING_NEW_PT.replaceFirstChar { it.uppercase() }}." else ""

/** The codex as a dialog of the collection, beside the Crônica: the grid of places by era, then the pivots with their current outcome. */
@Composable
internal fun CodexDialog(view: CodexView, onClose: () -> Unit) {
    val world = LocalWorldVisualTheme.current
    Dialog(onDismissRequest = onClose) {
        ExcludeDialogFromScrollCapture()
        GameSurface(color = world.surfaceRaised, border = BorderStroke(1.dp, world.muted), modifier = Modifier.fillMaxWidth().testTag("codex-dialog")) {
            Column(Modifier.padding(14.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(CODEX_TITLE_PT, color = world.accent, fontWeight = FontWeight.Bold, fontSize = 18.sp, fontFamily = GameDisplayFont,
                    modifier = Modifier.semantics { heading() })
                Text("Cada lugar em cada era, e o que vocês já viram nele. Jogar de novo pode mostrar outra coisa.", color = world.muted,
                    fontSize = 12.sp, lineHeight = 15.sp)
                EloDivider(Modifier.fillMaxWidth())
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (eraId in view.eraIds) Text(eraNamePt(eraId), color = world.accent, fontWeight = FontWeight.Bold, fontSize = 13.sp,
                        textAlign = TextAlign.Center, modifier = Modifier.weight(1f).semantics { heading() }.testTag("codex-era:$eraId"))
                }
                for (row in view.rows) Row(Modifier.fillMaxWidth().testTag("codex-row:${row.siteId}"), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    row.cells.forEachIndexed { i, cell -> CodexCellView(cell, view.eraIds[i], row.siteId, Modifier.weight(1f)) }
                }
                EloDivider(Modifier.fillMaxWidth())
                Text("Crônica", fontFamily = GameDisplayFont, color = world.accent, fontWeight = FontWeight.Bold, fontSize = 14.sp, modifier = Modifier.semantics { heading() })
                for (entry in view.pivots) Column(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}.testTag("codex-pivot:${entry.pivotId}")) {
                    Text(entry.label, color = world.text, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    Text(entry.outcome, color = if (entry.decided) world.accent else world.muted, fontSize = 12.sp)
                }
                GameButton(onClick = onClose, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("codex-close")) { Text("Fechar") }
            }
        }
    }
}

@Composable
private fun CodexCellView(cell: CodexCell?, eraId: String, siteId: String, modifier: Modifier) {
    val world = LocalWorldVisualTheme.current
    GameSurface(color = world.background.copy(alpha = .7f), border = BorderStroke(1.dp, if (cell?.somethingNew == true) world.gold else world.outline),
        modifier = modifier.heightIn(min = 64.dp).testTag("codex-cell:$siteId:$eraId")
            .semantics(mergeDescendants = true) { contentDescription = cell?.let(::codexCellDescriptionPt) ?: CODEX_NO_PLACE_PT }) {
        Column(Modifier.fillMaxWidth().journeyInlay(world.gold, cell?.somethingNew == true).padding(6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            if (cell == null) {
                Text("—", color = world.muted, fontSize = 14.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                return@Column
            }
            if (cell.seen) SiteCatalogue.site(siteId)?.inEra(eraId)?.sceneId?.let { scene ->
                val assets = if (eraId == EraCatalogue.FUTURO_VOLTERIA) VolteriaVisualTheme.assets else SolvarraVisualTheme.assets
                Image(backdropPainter(assets.journeySceneBackgroundRes(scene)), null, contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().height(40.dp))
            }
            Text(cell.namePt, fontFamily = GameDisplayFont, color = world.text, fontWeight = FontWeight.Bold, fontSize = 13.sp, lineHeight = 16.sp)
            Text(if (cell.seen) CODEX_SEEN_PT else CODEX_NOT_SEEN_PT, color = if (cell.seen) world.accent else world.muted, fontSize = 12.sp,
                modifier = Modifier.testTag("codex-status:$siteId:$eraId"))
            if (cell.somethingNew) Text(CODEX_SOMETHING_NEW_PT, color = world.gold, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.testTag("codex-new:$siteId:$eraId"))
        }
    }
}
