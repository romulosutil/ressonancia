package br.com.ressonancia.prototype.ui

import br.com.ressonancia.core.model.EnemyCombatState
import br.com.ressonancia.core.model.HeroId
import br.com.ressonancia.core.rules.LegalEnemyTargetPreview

// ---------------------------------------------------------------------------------------------------------------------------------
// Técnicas de Voltéria no combate (0.6.0 Etapa 5): a prévia da Sincronia (OP-1) e do golpe adiado (OP-3), e a marca da Sentença no
// inimigo. Só textos: os números vêm de LegalEnemyTargetPreview (syncDamage, delayedDamage) e de EnemyCombatState.delayedStrikes; nenhuma
// conta de dano é feita aqui.
// ---------------------------------------------------------------------------------------------------------------------------------

/** "em sincronia": the Sincronia value of a preview ("12 · 18 em sincronia"). */
internal const val SYNC_PREVIEW_SUFFIX_PT = "em sincronia"

/** "no fim do turno": the golpe adiado value of a preview ("10 no fim do turno"). */
internal const val DELAYED_PREVIEW_SUFFIX_PT = "no fim do turno"

/** The hourglass of a marked enemy (short, legible at 360 dp beside 🔥 and ✧). */
internal const val DELAYED_MARK_ICON = "⏳"

/** True when [preview] carries a value only the cards of Voltéria have (Sincronia or golpe adiado). */
internal fun hasVolteriaPreview(preview: LegalEnemyTargetPreview): Boolean = preview.syncDamage != null || preview.delayedDamage != null

/**
 * The damage of a play on one enemy as the screen says it, from the core's preview only: "12" (a card without Sincronia or mark),
 * "12 · 18 em sincronia" (OP-1: the second value holds if the partner hits this enemy first this turn), "10 no fim do turno" (OP-3 with no
 * hit now, Sentença Bronze) or "8 · 10 no fim do turno".
 */
internal fun enemyPreviewDamagePt(preview: LegalEnemyTargetPreview): String = buildList {
    if (preview.predictedReceivedDamage > 0 || preview.delayedDamage == null) add("${preview.predictedReceivedDamage}")
    preview.syncDamage?.let { add("$it $SYNC_PREVIEW_SUFFIX_PT") }
    preview.delayedDamage?.let { add("$it $DELAYED_PREVIEW_SUFFIX_PT") }
}.joinToString(" · ")

/** The same preview for TalkBack, in full sentences ("12 de dano; 18 se Rhen atingir este inimigo antes, neste turno."). */
internal fun enemyPreviewDamageDescriptionPt(preview: LegalEnemyTargetPreview, partner: HeroId): String = buildList {
    if (preview.predictedReceivedDamage > 0 || preview.delayedDamage == null) add("${preview.predictedReceivedDamage} de dano agora")
    preview.syncDamage?.let { add("$it se ${partner.displayName} atingir este inimigo antes, neste turno") }
    preview.delayedDamage?.let { add("$it de dano no fim do turno, depois dos inimigos") }
}.joinToString("; ") + "."

/** " · 18 em sincronia" / " · 10 no fim do turno" for a drag label or a target button; "" for every other card (their labels do not change). */
internal fun enemyPreviewExtraPt(preview: LegalEnemyTargetPreview): String =
    if (!hasVolteriaPreview(preview)) "" else " · " + enemyPreviewDamagePt(preview)

/** The short name of the card that marked an enemy ("Sentença em Contagem (Prata)" -> "Sentença"). */
private fun markShortName(sourceLabelPt: String): String = sourceLabelPt.substringBefore(" (").substringBefore(" ").ifBlank { sourceLabelPt }

/** The full name of the card that marked an enemy ("Sentença em Contagem (Prata)" -> "Sentença em Contagem"). */
private fun markName(sourceLabelPt: String): String = sourceLabelPt.substringBefore(" (").ifBlank { sourceLabelPt }

/**
 * The chip of a marked enemy for the status lines: "⏳ Sentença" (one mark), "⏳ Sentença ×2"; [tight] (three lanes, the boss bar) only the
 * hourglass and the count. Null when [enemy] carries no mark or is down.
 */
internal fun delayedMarkChipPt(enemy: EnemyCombatState, tight: Boolean = false): String? {
    val marks = enemy.delayedStrikes
    if (marks.isEmpty() || !enemy.isAlive) return null
    val count = if (marks.size > 1) " ×${marks.size}" else ""
    return if (tight) "$DELAYED_MARK_ICON${marks.size.takeIf { it > 1 }?.let { "×$it" } ?: ""}"
    else "$DELAYED_MARK_ICON ${markShortName(marks.first().sourceLabelPt)}$count"
}

/** The long line of a marked enemy (help panel, TalkBack): "Sentença em Contagem de Ilsa: detona no fim do turno". Null without a mark. */
internal fun delayedMarkDescriptionPt(enemy: EnemyCombatState): String? {
    val marks = enemy.delayedStrikes
    if (marks.isEmpty() || !enemy.isAlive) return null
    return marks.joinToString("; ") { "${markName(it.sourceLabelPt)} de ${it.ownerHeroId.displayName}: detona no fim do turno" }
}
