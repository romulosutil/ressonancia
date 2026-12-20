package br.com.ressonancia.core.rules

import br.com.ressonancia.core.content.DuoBreakConfig
import br.com.ressonancia.core.content.EnemySkinCatalogue
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.model.*

/** The count of a charged blow, for the screen and the bot. [available] is false while a hero is Caído (no break is possible). */
data class BreakProgress(
    val threshold: Int,
    val hits: Int,
    val byHero: Map<HeroId, Int>,
    val broken: Boolean,
    val available: Boolean
)

/** The signals a hero may send under [config]: "Quebrar" only exists in a ruleset with the Quebra em Dupla. */
fun PingType.Companion.availableIn(config: RulesetConfig): List<PingType> =
    if (config.duoBreak != null) PingType.entries else PingType.entries - PingType.BREAK

/**
 * Quebra em Dupla (5.0-J.5, docs/quebra-em-dupla-5.0-J.5.md): the only place that announces, counts and breaks a charged blow. The same
 * action executor ([GameEngine]) serves resolution, preview and bot, so none of them has a rule of its own. Reads no RNG.
 *
 * - [announce] runs after every enemy revealed its own cycle: it turns the living common allies of a calling Lobo Alfa into its pack, fixes
 *   who each Cobrir protects and marks the charged blows.
 * - [recordHit] notes that the current action hit an enemy; [settleAction], at the end of that action, counts it once and breaks the blow.
 */
object DuoBreakRules {
    const val ALPHA_BITE = "lobo_alfa_mordida"
    const val ALPHA_CALL = "lobo_alfa_chamado"
    const val PACK_RESPONSE = "matilha_resposta"
    const val SENTINELA_COVER = "sentinela_cobrir"
    const val SENTINELA_HEAVY_STRIKE = "sentinela_golpe_pesado"

    /** The block of this turn; one of another turn reads as empty. */
    private fun currentOf(state: CombatState): DuoBreakState =
        if (state.duoBreak.turnNumber == state.turnNumber) state.duoBreak else DuoBreakState(state.turnNumber)

    private fun thresholdOf(intentionId: String, rule: DuoBreakConfig): Int = when (intentionId) {
        ALPHA_CALL -> rule.alphaBreak
        SENTINELA_HEAVY_STRIKE -> rule.sentinelaBreak
        "sentinela_ancestral_marco" -> rule.ancestralBreak
        "kael_juizo" -> rule.kaelBreak
        else -> 0
    }

    /** The damage [enemy] adds to a Chamado: its own Mordida or Golpe, Uivo and Fúria so far, plus the bonus of the call. */
    internal fun packBlowDamage(enemy: EnemyCombatState, turnNumber: Int, config: RulesetConfig): Int {
        val rule = requireNotNull(config.duoBreak) { "Chamado da Matilha fora do 5.0-J.5" }
        val own = when (EnemySkinCatalogue.profileOf(enemy.kind)) {
            EnemyKind.LOBO_ALFA -> rule.alphaBiteDamage
            EnemyKind.ECO_LOBO -> config.ecoLoboBiteDamage
            EnemyKind.SENTINELA_LASCA -> config.sentinelaStrikeDamage
            else -> error("${enemy.kind} não responde ao Chamado da Matilha")
        }
        return own + enemy.permanentAttackBonus + EnemyRules.furiaBonusForTurn(turnNumber, config) + rule.packCallBonus
    }

    /**
     * Completes the announcement of [state], whose enemies have just revealed their own cycle. [before] are the same enemies before that
     * reveal: an ally that answers the Chamado gets its cycle step back, so it resumes next turn where it stopped.
     */
    fun announce(before: List<EnemyCombatState>, state: CombatState, config: RulesetConfig): CombatState {
        val rule = config.duoBreak ?: return state
        val alpha = state.enemies.firstOrNull { it.isAlive && it.currentIntention.intentionId == ALPHA_CALL }
        val responders = if (alpha == null) emptySet() else state.enemies
            .filter { it.isAlive && it.instanceId != alpha.instanceId && !it.kind.isBossOrElite }.map { it.instanceId }.toSet()
        val enemies = if (alpha == null) state.enemies else {
            val prey = alpha.currentIntention.damageComponents.single().targetHeroId
            state.enemies.map { enemy ->
                if (enemy.instanceId !in responders) return@map enemy
                enemy.copy(
                    cycleStep = before.first { it.instanceId == enemy.instanceId }.cycleStep,
                    currentIntention = EnemyIntention(
                        intentionId = PACK_RESPONSE,
                        titlePt = "Resposta ao Chamado",
                        targetRule = IntentionTargetRule.LOWEST_HP,
                        damageComponents = listOf(AnnouncedDamageComponent(prey, packBlowDamage(enemy, state.turnNumber, config)))
                    )
                )
            }
        }
        val living = enemies.filter { it.isAlive }
        return state.copy(
            enemies = enemies,
            duoBreak = DuoBreakState(
                turnNumber = state.turnNumber,
                breakThresholds = living.associate { it.instanceId to thresholdOf(it.currentIntention.intentionId, rule) }.filterValues { it > 0 },
                calledByEnemyId = if (alpha == null) emptyMap() else responders.associateWith { alpha.instanceId },
                guardTargetEnemyId = living.filter { it.currentIntention.intentionId == SENTINELA_COVER }.mapNotNull { cover ->
                    living.firstOrNull { it.instanceId != cover.instanceId }?.let { cover.instanceId to it.instanceId }
                }.toMap()
            )
        )
    }

    /** The action being resolved dealt at least 1 received damage to [enemyInstanceId] (callers: the hits that count for the Sincronia). */
    fun recordHit(state: CombatState, enemyInstanceId: String): CombatState {
        val log = currentOf(state)
        return state.copy(duoBreak = log.copy(pendingEnemyIds = log.pendingEnemyIds + enemyInstanceId))
    }

    /**
     * End of an action of [heroId], after all its effects: counts 1 for each enemy it hit, undoes the Chamado of a Lobo Alfa that is no
     * longer alive, and breaks each charged blow whose count is complete. Returns [state] itself when there is nothing to settle.
     */
    fun settleAction(state: CombatState, heroId: HeroId, eventsOut: MutableList<CombatDomainEvent>, config: RulesetConfig): CombatState {
        if (config.duoBreak == null) return state
        val log = currentOf(state)
        // Whatever killed it: a Ressonância does not count for the break, but a dead Alfa calls nobody.
        val deadCallers = log.calledByEnemyId.values.distinct().filter { id -> state.enemies.none { it.instanceId == id && it.isAlive } }
        if (log.pendingEnemyIds.isEmpty() && deadCallers.isEmpty()) return state
        val hitIds = state.enemies.map { it.instanceId }.filter { it in log.pendingEnemyIds }
        val hits = hitIds.fold(log.hits) { acc, id ->
            val i = acc.indexOfFirst { it.heroId == heroId && it.enemyInstanceId == id }
            if (i == -1) acc + BreakHit(heroId, id, 1) else acc.mapIndexed { idx, h -> if (idx == i) h.copy(count = h.count + 1) else h }
        }
        var current = state.copy(duoBreak = log.copy(hits = hits, pendingEnemyIds = emptySet()))
        if (current.phase != CombatPhase.PLANNING) return current

        for (id in deadCallers) {
            val (next, ids) = disperse(current, id)
            current = next
            if (ids.isNotEmpty()) eventsOut.add(CombatDomainEvent.PackDispersed(id, heroId, ids))
        }
        for (id in hitIds) {
            val p = progress(current, id) ?: continue
            if (p.broken || !p.available || p.hits < p.threshold || p.byHero.values.any { it == 0 }) continue
            current = breakBlow(current, id, heroId, eventsOut, config)
        }
        return current
    }

    private fun breakBlow(state: CombatState, enemyId: String, heroId: HeroId, eventsOut: MutableList<CombatDomainEvent>, config: RulesetConfig): CombatState {
        val enemy = state.enemies.first { it.instanceId == enemyId }
        val intention = enemy.currentIntention
        val changed = when {
            // Already cancelled by a control: only the Estilhaçar (and the pack of a frozen Alfa) is left to do.
            intention.isCancelled -> enemy
            // Amendment to GDD §9.2: the mitigation goes to its maximum, the Carga stays. The maximum is also the cap of Reescrever Destino.
            intention.isSpecial -> enemy.copy(specialMitigationPoints = config.specialMitigationMaxPoints)
            else -> enemy.copy(currentIntention = intention.copy(isCancelled = true))
        }
        val (dispersed, dispersedIds) = disperse(
            state.copy(
                enemies = state.enemies.map { if (it.instanceId == enemyId) changed else it },
                duoBreak = state.duoBreak.copy(brokenEnemyIds = state.duoBreak.brokenEnemyIds + enemyId)
            ), enemyId
        )
        eventsOut.add(
            CombatDomainEvent.EnemyBlowBroken(
                enemyId = enemyId,
                enemyNamePt = enemy.kind.displayName,
                intentionTitlePt = intention.titlePt,
                finishingHeroId = heroId,
                isSpecial = intention.isSpecial,
                dispersedEnemyIds = dispersedIds,
                wasAlreadyCancelled = intention.isCancelled
            )
        )
        return DamageAndEffectsRules.applyShatterToEnemy(dispersed, enemyId, eventsOut, config)
    }

    /** Cancels the answers to the Chamado of [callerId] that still stand, and returns who lost its blow. */
    private fun disperse(state: CombatState, callerId: String): Pair<CombatState, List<String>> {
        val calledBy = currentOf(state).calledByEnemyId
        val ids = state.enemies.filter { it.isAlive && calledBy[it.instanceId] == callerId && !it.currentIntention.isCancelled }.map { it.instanceId }
        if (ids.isEmpty()) return state to ids
        return state.copy(enemies = state.enemies.map {
            if (it.instanceId in ids) it.copy(currentIntention = it.currentIntention.copy(isCancelled = true)) else it
        }) to ids
    }

    /** The living enemy whose charged blow was announced this turn (there is never more than one), broken or not; null when there is none. */
    fun chargedEnemy(state: CombatState): EnemyCombatState? {
        val thresholds = currentOf(state).breakThresholds
        return state.enemies.firstOrNull { it.isAlive && it.instanceId in thresholds }
    }

    /** The count on [enemyInstanceId], or null when it has no charged blow this turn (or is dead). */
    fun progress(state: CombatState, enemyInstanceId: String): BreakProgress? {
        val log = currentOf(state)
        val threshold = log.breakThresholds[enemyInstanceId] ?: return null
        if (state.enemies.none { it.instanceId == enemyInstanceId && it.isAlive }) return null
        val byHero = HeroId.entries.associateWith { h -> log.hits.filter { it.heroId == h && it.enemyInstanceId == enemyInstanceId }.sumOf { it.count } }
        return BreakProgress(
            threshold = threshold,
            hits = byHero.values.sum(),
            byHero = byHero,
            broken = enemyInstanceId in log.brokenEnemyIds,
            available = !state.rhen.isFallen && !state.ilsa.isFallen
        )
    }

    /** The Lobo Alfa whose Chamado [enemyInstanceId] answers this turn, or null. */
    fun callerOf(state: CombatState, enemyInstanceId: String): String? = currentOf(state).calledByEnemyId[enemyInstanceId]

    /** Who the Cobrir of [enemyInstanceId] was announced to protect, or null (itself). */
    fun guardTargetOf(state: CombatState, enemyInstanceId: String): String? = currentOf(state).guardTargetEnemyId[enemyInstanceId]
}
