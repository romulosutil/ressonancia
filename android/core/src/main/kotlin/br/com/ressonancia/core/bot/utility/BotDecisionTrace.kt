package br.com.ressonancia.core.bot.utility

import br.com.ressonancia.core.model.ActionVerb
import br.com.ressonancia.core.model.HeroId
import kotlinx.serialization.Serializable

/** One consideration's share in a decision: its stable id (`a`…`h`, [br.com.ressonancia.core.content.BotUtilityCatalogue.Consideration]) and weighted value. */
@Serializable
data class ConsiderationShare(val id: String, val value: Long)

/**
 * 0.6.0 Etapa 8 (B8.12): the short trace of one paid decision of the `bridge-8-utilidade`, an explanation and never a rule. It goes to the
 * playtest report (field absent while empty), never into [br.com.ressonancia.core.model.HeroTurnPlan] (wire) nor on screen.
 *
 * - [slot]: paid action 1..3; [chosenBy]: [CHOSEN_BY_UTILITY] or [CHOSEN_BY_COORDINATION] (Supremo, promotion, send of the Ponte);
 * - [utility]: "U do plano", the total utility of the whole chosen plan (weight × thousandths), the same on every line of the turn;
 * - [prefixUtility]: "U até esta ação", the utility of the chosen plan's prefix up to and including this slot with the rest of the turn
 *   passed (what the plan is worth if it stopped here); null only in reports written before 04/11;
 * - [topConsiderations]: the 3 considerations that changed the most when this action was added to the plan (weighted, signed);
 * - [marginOverSecond]: "U do plano" minus the utility of the best evaluated plan of the **same class** (same falls, missing coordination
 *   and promotion delay) that does **not** contain this action (same verb, same physical card and same target) in **any** slot. A plan
 *   that only puts the same actions in another order still contains it, so a reordering never makes the margin 0. Null when no such plan
 *   was evaluated (never a default 0). It can be negative: the hysteresis (B8.6) may keep a plan within its margin of the best.
 *
 * A PASS gets no trace (Implementação 04/11): there is no card to explain and "a plan without this action" means nothing for it. The
 * report lists only the actions the bot made; a turn of three passes has no line.
 */
@Serializable
data class BotDecisionTrace(
    val turnNumber: Int,
    val heroId: HeroId,
    val slot: Int,
    val chosenBy: String,
    val verb: ActionVerb,
    val originPhysicalCardId: String? = null,
    val targetLabel: String? = null,
    val utility: Long,
    val topConsiderations: List<ConsiderationShare>,
    val marginOverSecond: Long? = null,
    val policyVersion: String = UtilityBotPlanner.POLICY_VERSION,
    val prefixUtility: Long? = null
) {
    /**
     * One line for the report: "T3 Ilsa ação 2 [utilidade] PLAY ilsa_4 → Executor Cromo #1 · U até esta ação=… · U do plano=… · a=+…, c=+…,
     * h=+… · margem sobre o melhor plano sem esta ação: +…" (or "· sem plano da mesma classe sem esta ação" when there is no margin).
     */
    fun linePt(): String = buildString {
        append("T$turnNumber ${heroId.displayName} ação $slot [$chosenBy] $verb")
        originPhysicalCardId?.let { append(" $it") }
        targetLabel?.let { append(" → $it") }
        prefixUtility?.let { append(" · U até esta ação=$it") }
        append(" · U do plano=$utility")
        if (topConsiderations.isNotEmpty()) append(" · " + topConsiderations.joinToString(", ") { "${it.id}=${signed(it.value)}" })
        append(marginOverSecond?.let { " · margem sobre o melhor plano sem esta ação: ${signed(it)}" } ?: " · sem plano da mesma classe sem esta ação")
    }

    private fun signed(v: Long): String = if (v >= 0) "+$v" else "$v"

    companion object {
        const val CHOSEN_BY_UTILITY = "utilidade"
        const val CHOSEN_BY_COORDINATION = "coordenação"
        /** `bridge-9-quebra`: id of the share of the own hits on a charged enemy (partner's "Atacar"), next to the considerations `a`…`h`. */
        const val BREAK_SHARE = "quebra"
    }
}
