package br.com.ressonancia.core.rules

import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.model.CombatDomainEvent
import br.com.ressonancia.core.model.CombatState
import br.com.ressonancia.core.model.HeroId

/**
 * The one place a hero gains Guarda: cards (GainGuard), Ponte Protetora, Supremo and Escudo do Alvorecer, and the Guarda preview of the
 * planning help. Every source decides by itself whether the gain happens (Caído, amount 0) and calls [grantGuard] with the amount of its
 * catalogue; the amount the hero actually receives is [guardGainFor], so the preview, the bot (which simulates through the engine) and the
 * resolution read the same number.
 */
object HeroGuardRules {
    /** The Guarda a hero receives from a gain of [amount] in [state]: [amount], or `g − ⌊g/3⌋` in a Sobrecarga turn ([OverloadRules]). */
    fun guardGainFor(state: CombatState, amount: Int, config: RulesetConfig): Int = OverloadRules.guardAfterOverload(state, amount, config)

    /**
     * Adds the Guarda of a gain of [amount] to [heroId] and, when [eventsOut] is given, emits [CombatDomainEvent.GuardGainedByHero] with the
     * Guarda received and, when the Sobrecarga cut it, [CombatDomainEvent.GuardReducedByOverload] with the values before and after.
     * [eventsOut] null = no event (the Escudo do Alvorecer at the start of a journey fight never emitted one).
     */
    fun grantGuard(
        state: CombatState,
        heroId: HeroId,
        amount: Int,
        sourcePt: String,
        eventsOut: MutableList<CombatDomainEvent>?,
        config: RulesetConfig
    ): CombatState {
        val granted = guardGainFor(state, amount, config)
        val newGuard = state.hero(heroId).guard + granted
        val next = state.updateHero(heroId) { it.copy(guard = newGuard) }
        eventsOut?.add(
            CombatDomainEvent.GuardGainedByHero(
                heroId = heroId,
                amount = granted,
                newGuard = newGuard,
                sourcePt = sourcePt
            )
        )
        if (granted != amount) {
            eventsOut?.add(CombatDomainEvent.GuardReducedByOverload(heroId = heroId, gainBefore = amount, gainAfter = granted, sourcePt = sourcePt))
        }
        return next
    }
}
