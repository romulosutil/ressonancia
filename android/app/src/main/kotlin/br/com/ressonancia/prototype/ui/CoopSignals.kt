package br.com.ressonancia.prototype.ui

import br.com.ressonancia.core.model.PartnerPublicState
import br.com.ressonancia.core.model.PingType
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.rules.ContextualHelpTopic
import br.com.ressonancia.core.rules.effects.EffectOp
import br.com.ressonancia.core.rules.effects.LegacyCardCompiler

/** Public intentions invite coordination; they never promise a resolved effect. */
internal val PingType.coopLabel: String
    get() = when (this) {
        PingType.ATTACK -> "Vou atacar"
        PingType.DEFEND -> "Vou proteger"
        PingType.FREEZE -> "Vou tentar congelar"
        PingType.BRIDGE -> "Vamos de Ponte?"
        PingType.ULTIMATE_READY -> "Meu Supremo está pronto!"
        PingType.HEAL -> "Cura · em breve"
        PingType.BREAK -> displayName
    }

internal val PingType.coopHint: String
    get() = when (this) {
        PingType.ATTACK -> "Prepare uma abertura para o ataque."
        PingType.DEFEND -> "Pode contar com meu apoio."
        PingType.FREEZE -> "Quero impedir a próxima ação inimiga."
        PingType.BRIDGE -> "Deixe uma Ponte na borda para receber."
        PingType.ULTIMATE_READY -> "Se o seu também estiver pronto, vamos juntos!"
        PingType.HEAL -> "Ainda não há cartas de cura nesta aventura."
        PingType.BREAK -> description
    }

/** R-8: how many public signals one hero's plan carries. The one source for the ViewModel, the "Combinar" window and the tips. */
internal object CoopSignalsCatalogue {
    const val MAX_PINGS_PER_PLAN = 2
}

/** The "Combinar" window's intro, with the limit from [CoopSignalsCatalogue]. */
internal fun coopSignalsIntroPt(): String =
    "Mande até ${CoopSignalsCatalogue.MAX_PINGS_PER_PLAN} sinais para combinar com sua dupla. No solo, o parceiro bot também leva " +
        "esses sinais em conta. São intenções: escolham as cartas para agir."

/**
 * CG-6: the signals the planning screen lists, out of the ones the fight offers ([offered], from `offeredPings`). "Curar" stays hidden
 * while no card of [config] restores Vida ([rulesetHealsInCombat]). Only the screen hides it: [PingType.HEAL] keeps its value in the
 * protocol and the save. R-11: a "Curar" already in the plan ([chosen], e.g. from an old save) stays listed, so it can be removed.
 */
internal fun visibleCoopPings(offered: List<PingType>, config: RulesetConfig, chosen: List<PingType> = emptyList()): List<PingType> =
    if (PingType.HEAL in offered && PingType.HEAL !in chosen && !rulesetHealsInCombat(config)) offered - PingType.HEAL else offered

/**
 * R-11: whether an engine operation gives Vida back to a hero. Exhaustive on purpose (no `else`): an operation added to [EffectOp] —
 * a heal, say — stops this file from compiling until it is classified here, so the "Curar" signal never misses it.
 */
internal fun EffectOp.restoresHeroVida(): Boolean = when (this) {
    EffectOp.MarkInspirationUsedThisTurn, EffectOp.ConsumeAttackBonuses, is EffectOp.RequireHeroStanding, is EffectOp.Announce,
    is EffectOp.Damage, is EffectOp.Scorch, EffectOp.Freeze, EffectOp.Stun, EffectOp.Shatter, is EffectOp.SplashOthers,
    is EffectOp.GainGuard, is EffectOp.Reflect, is EffectOp.DebuffShield, is EffectOp.Posture, is EffectOp.PartnerNextAttackFixed,
    is EffectOp.Promote, EffectOp.ExileStackOnPlay, is EffectOp.SyncBonusFixed, is EffectOp.ReduceBossCharge,
    is EffectOp.SelfNextAttackFixed, is EffectOp.MarkDelayedStrike, is EffectOp.MultiHit -> false
}

private val healsByRuleset = java.util.concurrent.ConcurrentHashMap<RulesetConfig, Boolean>()

/**
 * CG-6 / R-11: true when some card of [config], at any rank, restores Vida in combat. Read from the engine's own effect model: every card
 * of [RulesetCatalogue.cardsFor] is compiled by [LegacyCardCompiler] (the same operations the engine executes) and each operation is
 * classified by [heals]. No text is read. The Supremos ([br.com.ressonancia.core.content.UltimateDefinition]) carry only damage, Guarda
 * and Carga fields, so they cannot heal. False in every ruleset today.
 */
internal fun rulesetHealsInCombat(config: RulesetConfig, heals: (EffectOp) -> Boolean = defaultHealClassifier): Boolean {
    fun compute() = RulesetCatalogue.cardsFor(config).values.any { card ->
        card.ranks.keys.any { rank -> LegacyCardCompiler.compile(card, rank, config).any(heals) }
    }
    return if (heals === defaultHealClassifier) healsByRuleset.getOrPut(config, ::compute) else compute()
}

private val defaultHealClassifier: (EffectOp) -> Boolean = { it.restoresHeroVida() }

/**
 * L1-3 (UX-3): the partner's public signals as short lines ("Vou atacar", "Pede Elo na ação 2"). Only what [PartnerPublicState] already
 * shows; the partner's secret plan is never read. Empty when the partner has not signalled anything.
 */
internal fun partnerSignalLinesPt(partner: PartnerPublicState): List<String> = buildList {
    partner.pings.forEach { add(it.coopLabel) }
    partner.promotionRequest?.let { add("Pede Elo na ação ${it.actionSlotNumber}") }
}

/** The chip by the partner's portrait: the first signal and how many more; TalkBack reads all of them. */
internal data class PartnerSignalChipPt(val shortPt: String, val spokenPt: String)

internal fun partnerSignalChipPt(partner: PartnerPublicState): PartnerSignalChipPt? {
    val lines = partnerSignalLinesPt(partner)
    if (lines.isEmpty()) return null
    val more = if (lines.size > 1) " +${lines.size - 1}" else ""
    return PartnerSignalChipPt(lines.first() + more, "${partner.heroId.displayName} sinalizou: ${lines.joinToString(", ")}")
}

/** MOB-2: what the solo bot's announced signal means it will do, short (chip). The Ponte says who sends: the bot, to the player. */
internal val PingType.botAnnouncedShortPt: String
    get() = when (this) {
        PingType.ATTACK -> "Atacar"
        PingType.DEFEND -> "Proteger"
        PingType.FREEZE -> "Congelar"
        PingType.BRIDGE -> "Ponte → você"
        PingType.ULTIMATE_READY -> "Supremo"
        PingType.HEAL -> "Curar"
        PingType.BREAK -> "Quebrar"
    }

/** MOB-2: the same, as TalkBack reads it. */
internal val PingType.botAnnouncedSpokenPt: String
    get() = when (this) {
        PingType.ATTACK -> "atacar"
        PingType.DEFEND -> "proteger"
        PingType.FREEZE -> "congelar"
        PingType.BRIDGE -> "enviar uma Ponte para você"
        PingType.ULTIMATE_READY -> "usar o Supremo"
        PingType.HEAL -> "curar"
        PingType.BREAK -> "quebrar o golpe carregado"
    }

/**
 * MOB-2 (debug key "Bot avisa antes"): the chip of the SOLO bot, whose signals were announced before the player planned and that the bot
 * keeps on confirmation. It says what the bot intends to do ("Ilsa pretende: Congelar +1"), not a request; "pretende" (R4, risco 1 da
 * B1) because the fight can still change it (a target falls first). Null without an announcement, so the key off shows nothing, as before.
 */
internal fun botAnnouncementChipPt(bot: PartnerPublicState): PartnerSignalChipPt? {
    if (bot.pings.isEmpty()) return null
    val more = if (bot.pings.size > 1) " +${bot.pings.size - 1}" else ""
    return PartnerSignalChipPt(
        "${bot.heroId.displayName} pretende: ${bot.pings.first().botAnnouncedShortPt}$more",
        "${bot.heroId.displayName}, o bot, pretende ${bot.pings.joinToString(" e ") { it.botAnnouncedSpokenPt }}. Pode mudar se a luta mudar."
    )
}

/** MOB-2: one line per announced signal, for the partner panel ("Ilsa pretende: Ponte → você"), in place of the duo's "Ilsa: Vamos de Ponte?". */
internal fun botAnnouncementLinesPt(bot: PartnerPublicState): List<String> =
    bot.pings.map { "${bot.heroId.displayName} pretende: ${it.botAnnouncedShortPt}" }

/**
 * R4-3: the hint under a signal in the "Combinar" window. When the solo bot already announced it sends a Ponte, the generic "Deixe uma Ponte
 * na borda para receber." would contradict the chip, so the Ponte gets a line that agrees with it. Everything else keeps [coopHint].
 */
internal fun coopHintPt(ping: PingType, botAnnounced: List<PingType>, botName: String): String =
    if (ping == PingType.BRIDGE && PingType.BRIDGE in botAnnounced) "$botName pretende enviar uma Ponte para você." else ping.coopHint

/**
 * R4-2: the discreet note of the result when the solo bot did not keep what it announced ("Ilsa mudou de plano"). [kept] is the core's
 * answer for the turn (null while the core does not say, or without an announcement): only false shows the note.
 */
internal fun botChangedPlanPt(botName: String, kept: Boolean?): String? = if (kept == false) "$botName mudou de plano" else null

/** [bridgeNamePt]: the Ponte the pair plays in this fight (the Ponte topic is titled by it); null keeps the catalogue title. */
internal fun ContextualHelpTopic.coopTitle(bridgeNamePt: String? = null): String =
    when (this) {
        ContextualHelpTopic.SLOT_U -> "Supremos em dupla"
        ContextualHelpTopic.ESTADOS -> "Proteção e controle"
        else -> bridgeNamePt?.let { titlePt(it) } ?: titlePt
    }

/** [enemies]: the fight's, so the intentions' example names a special that is really there ([intentionsHelpPt]); empty keeps the text. */
internal fun ContextualHelpTopic.coopSummary(rules: RulesetConfig, enemies: List<br.com.ressonancia.core.model.EnemyCombatState> = emptyList()): String =
    when (this) {
        ContextualHelpTopic.PONTE -> "Envie uma Ponte para a borda esquerda da mão do parceiro. Ela chega Em trânsito: só poderá agir no próximo turno. Ao sair da mão, cada cópia vai para o descarte de quem começou com ela."
        ContextualHelpTopic.SLOT_U -> summaryPt(rules).replace("Slot U", "Supremo")
        ContextualHelpTopic.INTENCOES -> intentionsHelpPt(summaryPt(rules), enemies)
        else -> summaryPt(rules)
    }

internal fun ContextualHelpTopic.coopTip(rules: RulesetConfig, bridgeNamePt: String? = null): String =
    when (this) {
        ContextualHelpTopic.ESTADOS -> "Congelar impede a próxima ação inimiga. Depois, o inimigo resiste a novos controles até o fim dos ${rules.resistanceFutureTurnsAfterApplication} turnos seguintes. Fuligem tira seu Mover grátis no próximo turno; Postura Ouro ou Véu Ouro podem impedir esse efeito."
        else -> bridgeNamePt?.let { tacticalTipPt(rules, it) } ?: tacticalTipPt(rules)
    }
