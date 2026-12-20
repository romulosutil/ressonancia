package br.com.ressonancia.core.rules

import br.com.ressonancia.core.model.*

/**
 * L1-2 "O plano no campo" (rodada 2, UX-1 ≡ MOB-3 + DS-1): what the hero's own plan does to one enemy before the enemies act, read
 * from the simulation of [GameEngine.planOutcome] (the walk of [GameEngine.preview]). The partner is assumed to pass: the partner's
 * secret plan is never read, so the screen labels it "seu plano".
 */
data class EnemyPlanOutcome(
    val enemyInstanceId: String,
    /** Vida and Guarda at the start of the plan (the state on screen). */
    val hpBefore: Int,
    val guardBefore: Int,
    /** Vida and Guarda after the last action of the own plan, before the enemies act (the end of turn is not included: golpes adiados,
     * Chamuscar and the enemies' own Guarda come later). */
    val hpAfter: Int,
    val guardAfter: Int,
    /** Alive at the start of the plan and at 0 Vida after it: it falls before acting. */
    val fallsBeforeActing: Boolean,
    /** Still alive and its intention cancelled by the plan (Congelar/Atordoar, Quebra em Dupla, pack dispersed); false if it already was. */
    val intentionCancelledByPlan: Boolean,
    /**
     * The damage of its announced blows ([PlanOutcomeRules.announcedComponents], no Guarda, no Postura, no mitigation) that the plan
     * takes away by felling it or cancelling its intention; 0 otherwise, and 0 for an enemy that would not have acted anyway.
     */
    val avoidedAnnouncedDamage: Int
) {
    val hpLost: Int get() = hpBefore - hpAfter
    val guardLost: Int get() = guardBefore - guardAfter
}

/** One enemy blow announced against a hero (the engine's number, before Guarda, Postura or mitigation of an Especial). */
data class AnnouncedThreatSource(
    val enemyInstanceId: String,
    val intentionId: String,
    val intentionTitlePt: String,
    val damage: Int,
    val isSpecial: Boolean
)

/** DS-1: the sum of the blows the engine announces against [heroId] this turn ("anunciado", never a damage forecast). */
data class AnnouncedThreat(
    val heroId: HeroId,
    val total: Int,
    val sources: List<AnnouncedThreatSource>
) {
    /** How many enemies aim at the hero ("2 inimigos"). */
    val enemyCount: Int get() = sources.map { it.enemyInstanceId }.distinct().size
}

/**
 * Result of [GameEngine.planOutcome]: [enemies] in the order of the arena (every enemy alive at the start of the plan) and, per hero,
 * the announced threat that is left after the plan ([PlanOutcomeRules.announcedThreatOn] on the simulated state: enemies felled or
 * cancelled by the plan no longer count, a Provocar of the plan already redirects). Not serialized; the projected Vida of the heroes
 * and the partner's plan are deliberately out of it.
 */
data class PlanOutcome(
    val heroId: HeroId,
    val enemies: List<EnemyPlanOutcome>,
    val threatAfterPlan: Map<HeroId, AnnouncedThreat>
) {
    fun enemy(enemyInstanceId: String): EnemyPlanOutcome? = enemies.firstOrNull { it.enemyInstanceId == enemyInstanceId }
}

/** Pure readings for L1-2. No RNG, no new damage rule: they only read what the engine announced or simulated. */
object PlanOutcomeRules {

    /** The enemy will not act this turn: dead, controlled or with its intention cancelled. */
    private fun isInactive(enemy: EnemyCombatState): Boolean =
        !enemy.isAlive || enemy.isControlledThisTurn || enemy.currentIntention.isCancelled

    /**
     * The blows [enemy] announced, with the targets the resolution will use on [state] ([EnemyRules.resolveRedirectedComponents]:
     * Provocar and a Caído hero); empty when the enemy will not act. The numbers are the announced ones, untouched.
     */
    fun announcedComponents(state: CombatState, enemy: EnemyCombatState): List<AnnouncedDamageComponent> =
        if (isInactive(enemy)) emptyList() else EnemyRules.resolveRedirectedComponents(enemy.currentIntention, state.rhen, state.ilsa)

    /** DS-1 / L1-2: the damage announced against [heroId] by the living enemies of [state], summed as announced. */
    fun announcedThreatOn(state: CombatState, heroId: HeroId): AnnouncedThreat {
        val sources = state.enemies.flatMap { enemy ->
            announcedComponents(state, enemy).filter { it.targetHeroId == heroId }.map { comp ->
                AnnouncedThreatSource(
                    enemyInstanceId = enemy.instanceId,
                    intentionId = enemy.currentIntention.intentionId,
                    intentionTitlePt = enemy.currentIntention.titlePt,
                    damage = comp.basePlusFuriaDamage,
                    isSpecial = enemy.currentIntention.isSpecial
                )
            }
        }
        return AnnouncedThreat(heroId, sources.sumOf { it.damage }, sources)
    }

    /** [before] is the planning state, [after] the same state after the own plan of [heroId] (see [GameEngine.planOutcome]). */
    internal fun between(before: CombatState, after: CombatState, heroId: HeroId): PlanOutcome {
        val enemies = before.enemies.filter { it.isAlive }.map { start ->
            val end = after.enemies.first { it.instanceId == start.instanceId }
            val wouldAct = !isInactive(start)
            val falls = !end.isAlive
            val cancelled = end.isAlive && wouldAct && isInactive(end)
            EnemyPlanOutcome(
                enemyInstanceId = start.instanceId,
                hpBefore = start.hp,
                guardBefore = start.guard,
                hpAfter = end.hp,
                guardAfter = end.guard,
                fallsBeforeActing = falls,
                intentionCancelledByPlan = cancelled,
                avoidedAnnouncedDamage = if (wouldAct && (falls || cancelled)) {
                    announcedComponents(before, start).sumOf { it.basePlusFuriaDamage }
                } else 0
            )
        }
        return PlanOutcome(
            heroId = heroId,
            enemies = enemies,
            threatAfterPlan = HeroId.entries.associateWith { announcedThreatOn(after, it) }
        )
    }
}
