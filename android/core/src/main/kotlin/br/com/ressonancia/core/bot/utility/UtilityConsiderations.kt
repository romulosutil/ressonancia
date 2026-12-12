package br.com.ressonancia.core.bot.utility

import br.com.ressonancia.core.content.BotUtilityCatalogue
import br.com.ressonancia.core.content.BotUtilityCatalogue.Consideration
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.model.CombatDomainEvent
import br.com.ressonancia.core.model.CombatState
import br.com.ressonancia.core.model.EnemyCombatState
import br.com.ressonancia.core.model.HeroId
import br.com.ressonancia.core.model.PartnerPublicState
import br.com.ressonancia.core.model.PingType
import br.com.ressonancia.core.model.UltimateState

/**
 * 0.6.0 Etapa 8 (B8.5): the considerations of the `bridge-8-utilidade`, each from 0 to [BotUtilityCatalogue.SCALE], read from the state
 * simulated in the engine at the reading point (after the enemies and the detonation, B8.4) compared with the state at the start of the
 * planning. Only numbers read from states and events (Vida, Carga, statuses, pending bonuses, excess damage): no damage, mitigation or
 * effect formula (regra de ouro 1). Integers only (regra de ouro 3).
 */
internal object UtilityConsiderations {
    private val SCALE = BotUtilityCatalogue.SCALE

    /** What the turn's start looks like for every plan of one planning (fixed once). */
    class Context(
        val root: CombatState,
        val botHeroId: HeroId,
        val config: RulesetConfig,
        /** Etapa 9 (B9.10): os pesos do planejamento; padrão = o catálogo (o bot do app). */
        val weights: UtilityWeights = UtilityWeights.CATALOGUE,
        val partner: PartnerPublicState = root.publicPartnerStateFor(botHeroId)
    ) {
        val livingStart: List<EnemyCombatState> = root.enemies.filter { it.isAlive }
        val totalHpStart: Long = livingStart.sumOf { it.hp.toLong() }
        /** (b) public threat of each living enemy: floor + announced damage (not cancelled) + boss/elite bonus. */
        val threat: List<Long> = livingStart.map { enemy ->
            val announced = if (enemy.currentIntention.isCancelled) 0L else enemy.currentIntention.damageComponents.sumOf { it.basePlusFuriaDamage.toLong() }
            BotUtilityCatalogue.THREAT_FLOOR + announced + if (enemy.kind.isBossOrElite) BotUtilityCatalogue.THREAT_BOSS_OR_ELITE_BONUS else 0L
        }
        val threatTotal: Long = threat.sum()
        val standingHeroesStart: List<HeroId> = HeroId.entries.filter { !root.hero(it).isFallen }
        /** P18: Vida limite do único inimigo sobrevivente na qual o parceiro com Ataque/Supremo pode abatê-lo antes da detonação. */
        val partnerSingleEnemyKillRiskHp: Int = when {
            partner.isFallen -> 0
            partner.ultimateState == UltimateState.READY -> BotUtilityCatalogue.DELAYED_MARK_PARTNER_ULT_RISK_HP
            PingType.ATTACK in partner.pings -> BotUtilityCatalogue.DELAYED_MARK_PARTNER_ATTACK_RISK_HP
            else -> 0
        }
    }

    /** Accumulated along the plan's own actions (they need the slot of the action, B8.4 and B8.5 e'). */
    data class PlanMarks(
        /** (e') bonus raised on the partner by a card played while the partner had a public Attack and a later paid window. */
        val usefulPartnerBonus: Long = 0L,
        /** (h) expected Sincronia: Σ (hit with Sincronia − hit without) × windows × [SCALE] ÷ paid actions. */
        val syncDamageMilli: Long = 0L,
        /** (g) actions on an enemy already aimed at by an earlier action of the plan. */
        val focusRepeats: Int = 0
    )

    class Breakdown(val values: LongArray, val falls: Int, val weights: UtilityWeights = UtilityWeights.CATALOGUE) {
        fun value(c: Consideration): Long = values[c.ordinal]
        fun weighted(c: Consideration): Long = weights.weight(c) * values[c.ordinal]
        val utility: Long = run {
            var sum = 0L
            for (c in Consideration.entries) {
                sum += weights.weight(c) * values[c.ordinal]
            }
            sum
        }
    }

    fun evaluate(
        ctx: Context,
        read: CombatState,
        events: List<CombatDomainEvent>,
        marks: PlanMarks,
        preEndState: CombatState = read
    ): Breakdown {
        val values = LongArray(Consideration.entries.size)
        val bot = ctx.botHeroId

        // (a) progress over the summed Vida of the enemies alive at the start, plus a bonus per kill, through the progress curve.
        var hpLost = 0L
        var kills = 0L
        val perEnemyProgress = ArrayList<Long>(ctx.livingStart.size)
        for (start in ctx.livingStart) {
            val now = read.enemies.firstOrNull { it.instanceId == start.instanceId }
            val endHp = now?.hp?.coerceAtLeast(0)?.toLong() ?: 0L
            val lost = start.hp - endHp
            hpLost += lost
            val dead = endHp <= 0L
            if (dead) kills++
            perEnemyProgress += if (dead) SCALE else lost * SCALE / start.hp
        }
        val aRaw = if (ctx.totalHpStart > 0) (hpLost * SCALE / ctx.totalHpStart + kills * BotUtilityCatalogue.KILL_BONUS_MILLI).coerceIn(0L, SCALE) else 0L
        val aValue = BotUtilityCatalogue.PROGRESS_CURVE.at(aRaw)
        values[Consideration.KILL_PROGRESS.ordinal] = aValue

        // (b) each enemy's own progress (its curve), weighted by its public threat.
        if (ctx.threatTotal > 0) {
            var b = 0L
            for (i in ctx.livingStart.indices) b += ctx.threat[i] * BotUtilityCatalogue.TARGET_PROGRESS_CURVE.at(perEnemyProgress[i])
            values[Consideration.TARGET_PRIORITY.ordinal] = (b / ctx.threatTotal).coerceIn(0L, SCALE)
        }

        // (c) loss of safety of each hero standing at the start: curve(Vida at start ÷ max) − curve(Vida now ÷ max), Caído = point 0.
        var safetyLoss = 0L
        var falls = 0
        for (h in ctx.standingHeroesStart) {
            val before = ctx.root.hero(h)
            val after = read.hero(h)
            if (after.isFallen) falls++
            val fracBefore = before.hp.toLong() * SCALE / before.maxHp
            val fracAfter = after.hp.coerceAtLeast(0).toLong() * SCALE / after.maxHp
            safetyLoss += (BotUtilityCatalogue.SAFETY_CURVE.at(fracBefore) - BotUtilityCatalogue.SAFETY_CURVE.at(fracAfter)).coerceAtLeast(0L)
        }
        values[Consideration.SAFETY_LOSS.ordinal] = (safetyLoss / HeroId.entries.size).coerceIn(0L, SCALE)

        // (d) Carga of the living bosses and elites at the reading point (before the +1 of the end of the turn).
        values[Consideration.BOSS_CHARGE.ordinal] = read.enemies.filter { it.isAlive && it.kind.isBossOrElite }
            .sumOf { it.charge.toLong() * SCALE / BotUtilityCatalogue.BOSS_CHARGE_MAX }.coerceIn(0L, SCALE)

        // (e) what is left for the next turn: Estilhaçar on a living enemy and Chamuscar for the turns it still lasts.
        values[Consideration.LEFTOVER.ordinal] = read.enemies.filter { it.isAlive }.sumOf { e ->
            (if (e.hasShatter) BotUtilityCatalogue.LEFTOVER_SHATTER_MILLI else 0L) +
                e.scorchStacks.toLong() * (e.scorchTurnsRemaining - 1).coerceAtLeast(0).toLong() * BotUtilityCatalogue.LEFTOVER_SCORCH_STACK_TURN_MILLI
        }.coerceIn(0L, SCALE)

        // (e') the partner's next-Attack bonus raised by the plan, up to the cap of fixed bonuses.
        val cap = ctx.config.fixedBonusCap.toLong()
        if (cap > 0) values[Consideration.PARTNER_BONUS.ordinal] = marks.usefulPartnerBonus.coerceIn(0L, cap) * SCALE / cap

        // (f) waste: own marks that never detonated, own excess damage (events), own next-Attack bonus still pending.
        var marked = 0L
        var detonated = 0L
        var overkill = 0L
        for (e in events) when (e) {
            is CombatDomainEvent.DelayedStrikeMarked -> if (e.ownerHeroId == bot) marked += e.baseDamage
            is CombatDomainEvent.DelayedStrikeDetonated -> if (e.ownerHeroId == bot) detonated += e.baseDamage
            is CombatDomainEvent.DamageDealtToEnemy -> if (e.sourceHeroId == bot && !e.isResonance) overkill += e.overkillDamage
            else -> Unit
        }
        val pendingOwnBonus = (read.selfNextAttackBonusFixed[bot] ?: 0).toLong()
        var partnerKillRiskWaste = 0L
        if (ctx.partnerSingleEnemyKillRiskHp > 0) {
            val sole = preEndState.enemies.filter { it.isAlive }.singleOrNull()
            if (sole != null && sole.hp <= ctx.partnerSingleEnemyKillRiskHp) {
                for (e in events) {
                    if (e is CombatDomainEvent.DelayedStrikeDetonated && e.ownerHeroId == bot && e.targetEnemyId == sole.instanceId) {
                        partnerKillRiskWaste += e.baseDamage.toLong()
                    }
                }
            }
        }
        val wasted = (marked - detonated).coerceAtLeast(0L) + overkill + pendingOwnBonus + partnerKillRiskWaste
        values[Consideration.WASTE.ordinal] = (wasted * SCALE / BotUtilityCatalogue.WASTE_FULL_DAMAGE).coerceIn(0L, SCALE)

        // (g) focus inside the turn.
        val paid = ctx.config.paidActionsPerTurn.toLong()
        if (paid > 1) values[Consideration.FOCUS.ordinal] = (marks.focusRepeats * SCALE / (paid - 1)).coerceIn(0L, SCALE)

        // (h) expected Sincronia, valued on the progress curve at the margin of (a).
        if (ctx.totalHpStart > 0 && marks.syncDamageMilli > 0) {
            val extra = marks.syncDamageMilli / ctx.totalHpStart
            values[Consideration.SYNC.ordinal] = (BotUtilityCatalogue.PROGRESS_CURVE.at((aRaw + extra).coerceAtMost(SCALE)) - aValue).coerceIn(0L, SCALE)
        }
        return Breakdown(values, falls, ctx.weights)
    }
}
