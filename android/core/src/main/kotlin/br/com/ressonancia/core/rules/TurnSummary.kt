package br.com.ressonancia.core.rules

import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.model.*

/** Why an enemy that was going to act lost its announced blow during the heroes' phase of the turn. */
enum class AvoidedBlowReason {
    /** It fell before the enemies' turn ("Lobo 1 caiu antes"). */
    FELL,
    /** A Congelar or Atordoar of the turn. */
    CONTROLLED,
    /** Quebra em Dupla (5.0-J.5): its charged blow was broken. A broken Especial is only weakened and never lands here. */
    BROKEN,
    /** Quebra em Dupla (5.0-J.5): it answered the Chamado of a Lobo Alfa that fell or was broken. */
    DISPERSED,
    /** Any other cancellation of its intention. */
    CANCELLED
}

/** One enemy that would have acted at the start of the turn and did not, with the damage it had announced. */
data class AvoidedBlow(
    val enemyInstanceId: String,
    val enemyKind: EnemyKind,
    val reason: AvoidedBlowReason,
    /** The announced damage of its blows ([PlanOutcomeRules.announcedComponents] at the start of the turn): no Guarda, Postura or mitigation. 0 for an intention without damage. */
    val announcedDamage: Int,
    /** The heroes those blows were aimed at. */
    val targets: Set<HeroId>
)

/**
 * UX-4 (rodada 3, Lote 2): what one resolved turn did, for the strip at the end of the playback ("Causaram 26 · evitaram 12 (Lobo 1
 * caiu antes) · Guarda segurou 6"). A reading of the confirmed events and of the start of the turn: not serialized, never part of a save,
 * of a room or of [TurnResolutionResult], and no damage rule of its own. Build it with [TurnSummary.of].
 *
 * Sums:
 * - [damageDealt]: Vida + Guarda really removed from enemies in the whole turn (cards, Supremo, Ressonância, counter-attacks, golpes
 *   adiados), overkill excluded, as in [TurnContributionSummary]. [damageDealtByHero] is its share per hero (= that hero's
 *   [HeroTurnContribution.totalOffensiveOutput]); [damageDealtWithoutHero] is the rest (the Ressonância Dupla).
 * - [announcedDamage]: the damage the engine announced against the heroes at the start of the turn
 *   ([PlanOutcomeRules.announcedThreatOn], both heroes).
 * - [avoided]: the enemies that would have acted and lost their blow before the enemies' turn, in arena order; [avoidedDamage] sums their
 *   announced damage. Partial reductions (an Especial weakened, Postura, Guarda) are not "avoided": the Guarda has its own sum.
 * - [guardAbsorbed]: damage of enemy blows that the heroes' Guarda took (= the [HeroTurnContribution.damageAbsorbedByOwnGuard] of both).
 * - [heroHpLost]: Vida the heroes lost to enemy blows.
 */
data class TurnSummary(
    val turnNumber: Int,
    val damageDealt: Int,
    val damageDealtByHero: Map<HeroId, Int>,
    val damageDealtWithoutHero: Int,
    val announcedDamage: Int,
    val avoided: List<AvoidedBlow>,
    val guardAbsorbed: Int,
    val guardAbsorbedByHero: Map<HeroId, Int>,
    val heroHpLost: Int
) {
    val avoidedDamage: Int get() = avoided.sumOf { it.announcedDamage }

    /** The enemies that fell before acting, in arena order. */
    val fellBeforeActing: List<String> get() = avoided.filter { it.reason == AvoidedBlowReason.FELL }.map { it.enemyInstanceId }

    /** Nothing worth a strip: no damage either way, nothing avoided, no Guarda used. */
    val isEmpty: Boolean get() = damageDealt == 0 && avoided.isEmpty() && guardAbsorbed == 0 && heroHpLost == 0

    companion object {
        /**
         * The summary of [result], read from its own start ([TurnResolutionResult.presentationStartState], which carries the confirmed
         * plans). null when there is nothing to summarize: a result without a start (saves before it existed, "turno já confirmado"), the
         * continuation of an excess discard (no hero or enemy acted in it), or a [config] other than the one the turn was resolved with.
         * [config] null = the ruleset recorded in the start state.
         */
        fun of(result: TurnResolutionResult, config: RulesetConfig? = null): TurnSummary? {
            val start = result.presentationStartState ?: return null
            return of(start, start.planRhen, start.planIlsa, result.events, result.turnNumber, config ?: RulesetCatalogue.configFor(start))
        }

        /**
         * The summary of a turn resolved from [stateBefore] (the planning state) with [planRhen] and [planIlsa], whose confirmed events
         * are [events] (the [TurnResolutionResult.events] of that [GameEngine.resolveTurn]). The heroes' phase is the resolution's own
         * ([GameEngine.resolveHeroActions], deterministic, on a copy): its events must be the start of [events], otherwise null.
         */
        fun of(
            stateBefore: CombatState,
            planRhen: HeroTurnPlan,
            planIlsa: HeroTurnPlan,
            events: List<CombatDomainEvent>,
            turnNumber: Int = stateBefore.turnNumber,
            config: RulesetConfig = RulesetCatalogue.configFor(stateBefore)
        ): TurnSummary? {
            if (stateBefore.phase != CombatPhase.PLANNING || events.isEmpty()) return null
            val heroEvents = mutableListOf<CombatDomainEvent>()
            val afterHeroes = GameEngine.resolveHeroActions(stateBefore, planRhen, planIlsa, heroEvents, config)
            if (heroEvents.size > events.size || events.subList(0, heroEvents.size) != heroEvents) return null

            val outcome = PlanOutcomeRules.between(stateBefore, afterHeroes, stateBefore.initiative)
            val broken = heroEvents.filterIsInstance<CombatDomainEvent.EnemyBlowBroken>().map { it.enemyId }.toSet()
            val dispersed = (heroEvents.filterIsInstance<CombatDomainEvent.PackDispersed>().flatMap { it.dispersedEnemyIds } +
                heroEvents.filterIsInstance<CombatDomainEvent.EnemyBlowBroken>().flatMap { it.dispersedEnemyIds }).toSet()
            val avoided = outcome.enemies.filter { it.fallsBeforeActing || it.intentionCancelledByPlan }.map { o ->
                val start = stateBefore.enemies.first { it.instanceId == o.enemyInstanceId }
                val end = afterHeroes.enemies.first { it.instanceId == o.enemyInstanceId }
                AvoidedBlow(
                    enemyInstanceId = o.enemyInstanceId,
                    enemyKind = start.kind,
                    reason = when {
                        o.fallsBeforeActing -> AvoidedBlowReason.FELL
                        o.enemyInstanceId in broken -> AvoidedBlowReason.BROKEN
                        o.enemyInstanceId in dispersed -> AvoidedBlowReason.DISPERSED
                        end.isControlledThisTurn -> AvoidedBlowReason.CONTROLLED
                        else -> AvoidedBlowReason.CANCELLED
                    },
                    announcedDamage = o.avoidedAnnouncedDamage,
                    targets = PlanOutcomeRules.announcedComponents(stateBefore, start).map { it.targetHeroId }.toSet()
                )
            }

            val toEnemies = events.filterIsInstance<CombatDomainEvent.DamageDealtToEnemy>()
            val toHeroes = events.filterIsInstance<CombatDomainEvent.DamageDealtToHero>()
            val dealtByHero = HeroId.entries.associateWith { h -> toEnemies.filter { it.sourceHeroId == h }.sumOf { it.hpLost + it.absorbedByGuard } }
            val guardByHero = HeroId.entries.associateWith { h -> toHeroes.filter { it.targetHeroId == h }.sumOf { it.absorbedByGuard } }
            return TurnSummary(
                turnNumber = turnNumber,
                damageDealt = toEnemies.sumOf { it.hpLost + it.absorbedByGuard },
                damageDealtByHero = dealtByHero,
                damageDealtWithoutHero = toEnemies.filter { it.sourceHeroId == null }.sumOf { it.hpLost + it.absorbedByGuard },
                announcedDamage = HeroId.entries.sumOf { PlanOutcomeRules.announcedThreatOn(stateBefore, it).total },
                avoided = avoided,
                guardAbsorbed = guardByHero.values.sum(),
                guardAbsorbedByHero = guardByHero,
                heroHpLost = toHeroes.sumOf { it.hpLost }
            )
        }
    }
}
