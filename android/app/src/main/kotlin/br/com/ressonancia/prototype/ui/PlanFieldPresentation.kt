package br.com.ressonancia.prototype.ui

import br.com.ressonancia.core.content.EnemySkinCatalogue
import br.com.ressonancia.core.model.CombatState
import br.com.ressonancia.core.model.EnemyKind
import br.com.ressonancia.core.model.HeroId
import br.com.ressonancia.core.rules.AnnouncedThreat
import br.com.ressonancia.core.rules.EnemyPlanOutcome
import br.com.ressonancia.core.rules.ForecastCaveat
import br.com.ressonancia.core.rules.IntentionForecast
import br.com.ressonancia.core.rules.PlanOutcome

/*
 * L1-2 "O plano no campo" (UX-1 ≡ MOB-3 + DS-1) e L1-6 "Prenúncio do ciclo" (CG-3), rodada 2 do time de gameplay.
 * Só formatação: todo número sai de GameEngine.planOutcome, PlanOutcomeRules.announcedThreatOn e EnemyForecast. A tela não soma nem
 * simula nada, e nunca lê o plano do parceiro (o rótulo "Seu plano" lembra que a dupla ainda pode mudar o resultado).
 */

/** What the own plan does to one enemy: the ghost of its bars ([outcome]), one line and the TalkBack text. */
internal data class EnemyPlanFieldPt(
    val outcome: EnemyPlanOutcome,
    val linePt: String,
    val descriptionPt: String,
    /** The announced intention will not happen because of the plan: the plate shows it struck through. */
    val strikesIntention: Boolean
)

/** Null when the plan does not touch this enemy (no ghost, no line). */
internal fun enemyPlanFieldPt(outcome: EnemyPlanOutcome): EnemyPlanFieldPt? {
    val falls = outcome.fallsBeforeActing
    val cancels = outcome.intentionCancelledByPlan
    if (outcome.hpLost <= 0 && outcome.guardLost <= 0 && !falls && !cancels) return null
    val avoided = outcome.avoidedAnnouncedDamage.takeIf { it > 0 }
    val line = when {
        falls -> "Cai antes de agir" + (avoided?.let { " · evita $it" } ?: "")
        cancels -> "Intenção cancelada" + (avoided?.let { " · evita $it" } ?: "")
        else -> listOfNotNull(
            outcome.hpLost.takeIf { it > 0 }?.let { "\u2212$it" },
            outcome.guardLost.takeIf { it > 0 }?.let { "\u2212$it Guarda" }
        ).joinToString(" · ")
    }
    val description = buildList {
        if (outcome.hpLost > 0) add("tira ${outcome.hpLost} de Vida, de ${outcome.hpBefore} para ${outcome.hpAfter}")
        if (outcome.guardLost > 0) add("tira ${outcome.guardLost} de Guarda")
        if (falls) add("cai antes de agir")
        if (cancels) add("cancela a intenção")
        if (avoided != null) add("evita $avoided de dano anunciado")
    }.joinToString(", ")
    return EnemyPlanFieldPt(outcome, "Seu plano: $line", "Seu plano: $description", strikesIntention = falls || cancels)
}

/** By enemy id, only for the enemies the plan changes. */
internal fun enemyPlanFieldsPt(outcome: PlanOutcome?): Map<String, EnemyPlanFieldPt> =
    outcome?.enemies.orEmpty().mapNotNull { enemy -> enemyPlanFieldPt(enemy)?.let { enemy.enemyInstanceId to it } }.toMap()

/** The announced threat on one hero's card: before the plan and, when the own plan changes it, after. */
internal data class HeroThreatPt(val shortPt: String, val descriptionPt: String)

/**
 * "24 anunciado", or "24→12 anunciado" when the own plan changes it. Null with nothing announced against the hero.
 * "Anunciado": the raw announced blows, before Guarda, Postura or the Especial's cut (DS-1). How many enemies aim at the hero goes to
 * TalkBack only: on the S25 Ultra at 360 dp "24 anunciado · 2 inimigos" shrank to an unreadable size beside the portrait, and each
 * enemy's plate already shows its own "12 → Rhen".
 */
internal fun heroThreatPt(heroNamePt: String, before: AnnouncedThreat, afterPlan: AnnouncedThreat?): HeroThreatPt? {
    val after = afterPlan?.takeIf { it.total != before.total }
    if (before.total <= 0 && after == null) return null
    val value = if (after != null) "${before.total}\u2192${after.total}" else "${before.total}"
    val short = "$value anunciado"
    val description = "Golpes anunciados contra $heroNamePt: ${before.total}" +
        (if (before.enemyCount > 0) ", de ${if (before.enemyCount == 1) "1 inimigo" else "${before.enemyCount} inimigos"}" else "") +
        (after?.let { ". Com seu plano: ${it.total}" } ?: "")
    return HeroThreatPt(short, description)
}

/** Both heroes' threat lines; empty for a hero with nothing announced. */
internal fun heroThreatsPt(before: Map<HeroId, AnnouncedThreat>, afterPlan: Map<HeroId, AnnouncedThreat>?): Map<HeroId, HeroThreatPt> =
    before.mapNotNull { (hero, threat) -> heroThreatPt(hero.displayName, threat, afterPlan?.get(hero))?.let { hero to it } }.toMap()

/** The forecast line on the intention plate ("Depois: Golpe Pesado"), conditional when the heroes can still change it. */
internal data class ForecastLinePt(val shortPt: String, val descriptionPt: String, val charged: Boolean, val certain: Boolean)

/** The condition of one engine caveat, as the forecast line says it (guia de textos, "Leitura do plano e prenúncio"). */
internal fun conditionPtOf(caveat: ForecastCaveat, callerLabelPt: String?): String = when (caveat) {
    ForecastCaveat.CONTROL -> "se não for congelado nem atordoado"
    ForecastCaveat.CHARGE_CUT -> "se a Carga não for cortada"
    ForecastCaveat.CALLER_FALLS -> "se ${callerLabelPt ?: "quem chama a matilha"} seguir de pé"
}

/**
 * [callerLabelPt]: the on-screen name of the pack leader whose fall changes the forecast (CALLER_FALLS); null keeps a neutral wording.
 * A non-certain forecast is never shown as certain: its line ends with the condition ("se o Lobo Alfa seguir de pé").
 */
internal fun forecastLinePt(forecast: IntentionForecast, callerLabelPt: String? = null, ownPlanCancels: Boolean = false): ForecastLinePt {
    // The own plan already cancels this intention (Congelar, Atordoar): the engine's CONTROL alternative is the reading that applies, and
    // it still depends on the plan being carried out, so "com seu plano" replaces "se não for congelado". Every other caveat the engine
    // marks stays (A-1 of the R2 review): it does not compute combinations, so a CONTROL reading plus a Carga cut is not certain either.
    val control = forecast.alternative(ForecastCaveat.CONTROL)?.takeIf { ownPlanCancels }
    val next = control?.next ?: forecast.next
    val turnsUntilCharged = if (control != null) control.turnsUntilCharged else forecast.turnsUntilCharged
    val countdown = turnsUntilCharged?.takeIf { !next.isCharged && it >= 2 }
    val caveats = forecast.alternatives.map { it.caveat }.distinct().filter { control == null || it != ForecastCaveat.CONTROL }
    val conditions = listOfNotNull("com seu plano".takeIf { control != null }) + caveats.map { conditionPtOf(it, callerLabelPt) }
    val conditionPt = conditions.joinToString(" e ")
    val short = buildString {
        append("Depois: ${next.titlePt}")
        if (countdown != null) append(" · golpe carregado em $countdown turnos")
        if (conditionPt.isNotEmpty()) append(" · $conditionPt")
    }
    val description = buildString {
        append("Próxima intenção prevista: ${next.titlePt}")
        if (next.isCharged) append(", golpe carregado")
        if (countdown != null) append(". Golpe carregado em $countdown turnos")
        when {
            control != null -> append(". Se seu plano for cumprido" + caveats.joinToString("") { " e " + conditionPtOf(it, callerLabelPt) })
            conditionPt.isNotEmpty() -> append(". Só $conditionPt")
            else -> append(". Nenhuma ação muda essa previsão")
        }
    }
    return ForecastLinePt(short, description, next.isCharged, certain = forecast.isCertain)
}

/**
 * By enemy id. [labels]: the enemies' names on screen (combatEnemyLabelsPt), used to name the pack leader. [cancelledByPlan]: the enemies
 * whose intention the own plan cancels (EnemyPlanOutcome.intentionCancelledByPlan).
 */
internal fun forecastLinesPt(state: CombatState, forecasts: List<IntentionForecast>, labels: Map<String, String>,
    cancelledByPlan: Set<String> = emptySet()): Map<String, ForecastLinePt> {
    // The leader is found by its enemy profile (skins included), not by any rule: only the name for the condition comes from here.
    val leaders = state.enemies.filter { it.isAlive && EnemySkinCatalogue.profileOf(it.kind) == EnemyKind.LOBO_ALFA }
    val callerLabel = leaders.singleOrNull()?.let { labels[it.instanceId] ?: it.kind.displayName }
    return forecasts.associate { it.enemyInstanceId to forecastLinePt(it, callerLabel, it.enemyInstanceId in cancelledByPlan) }
}
