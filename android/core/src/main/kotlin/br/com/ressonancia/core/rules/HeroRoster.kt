package br.com.ressonancia.core.rules

import br.com.ressonancia.core.model.CombatState
import br.com.ressonancia.core.model.HeroId

/**
 * BE-6 (rodada 3, Lote 2), achados A5/J2 da rodada 1: a rule that needs "everyone of the party" (Quebra em Dupla: one hit of each hero; the
 * break is only available with nobody Caído) asks it here instead of naming `rhen`/`ilsa`. With a third hero (Teo, 0.8), these change in
 * one place and every caller follows. Pure, no RNG; reads only [HeroId.entries] and [CombatState.hero].
 */

/** The heroes of [state] who are not Caído, in [HeroId] order. */
fun heroesStanding(state: CombatState): List<HeroId> = HeroId.entries.filter { !state.hero(it).isFallen }

/** True when no hero of [state] is Caído (the condition of the Quebra em Dupla, `available`). */
fun allHeroesStanding(state: CombatState): Boolean = HeroId.entries.all { !state.hero(it).isFallen }
