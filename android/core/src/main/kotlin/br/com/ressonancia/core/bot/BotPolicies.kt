package br.com.ressonancia.core.bot

import br.com.ressonancia.core.bot.utility.AnnouncementOutcome
import br.com.ressonancia.core.bot.utility.BotDecisionTrace
import br.com.ressonancia.core.bot.utility.UtilityBotPlanner
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.model.CombatState
import br.com.ressonancia.core.model.HeroId
import br.com.ressonancia.core.model.HeroTurnPlan
import br.com.ressonancia.core.model.PartnerPublicState
import br.com.ressonancia.core.model.PingType

/**
 * 0.6.0 Etapa 8 (B8.1): the bot policies, side by side. [version] is the string the plan records in
 * [HeroTurnPlan.botPolicyVersion] (planning metadata only, never read by the resolution).
 */
enum class BotPolicyId(val version: String) {
    /** The frozen `object BotPlanner` (fixed priorities, branches by card id; Etapas 2 and 5 included). Pins every golden before Etapa 8. */
    BRIDGE_7("bridge-7-elo-janela"),

    /** [UtilityBotPlanner]: the same coordination, paid actions chosen by the utility of the state simulated in the engine. */
    UTILITY_8("bridge-8-utilidade"),

    /** 5.0-J.5: the bridge-8 that also answers the partner's signal to break a charged blow ([UtilityBotPlanner.Variant.BRIDGE_9]). */
    UTILITY_9("bridge-9-quebra"),

    /**
     * Lote 2, MOB-2 (T, behind a key; making it the default is the author's AUT-3): the bridge-9 that announces first. The app shows
     * [BotPolicies.announce] before the human plans; [BotPolicies.plan] then keeps that announcement ([UtilityBotPlanner.Variant.BRIDGE_10]).
     * Last, so no ordinal moves.
     */
    UTILITY_10("bridge-10-anuncia");

    /** True for the policy that publishes its signals at the start of the turn ([BotPolicies.announce]). */
    val announcesFirst: Boolean get() = this == UTILITY_10

    companion object {
        /** The policy of a recorded version, or null for an unknown or absent one (old saves: "legacy-unknown"). */
        fun fromVersion(version: String?): BotPolicyId? = entries.firstOrNull { it.version == version }
    }
}

/**
 * A plan and, for the utility policies, the short trace of each paid decision (B8.12; empty for the bridge-7). [announcement] (R4-2) is
 * filled only for [BotPolicyId.UTILITY_10]: which of the signals announced at the start of the turn the plan keeps and which it breaks
 * ("mudou de plano"); null for every other policy. [HeroTurnPlan.pings] still carries the whole announcement (what the human saw).
 */
data class BotPlanOutcome(
    val plan: HeroTurnPlan,
    val traces: List<BotDecisionTrace>,
    val announcement: AnnouncementOutcome? = null
) {
    /** R4-2: null outside [BotPolicyId.UTILITY_10]; else true when the plan keeps every announced signal. */
    val announcementKept: Boolean? get() = announcement?.isKept
}

/** Pure selector of the bot policy (B8.1). Same inputs as [BotPlanner.plan]: own state, public partner view and announced intentions. */
object BotPolicies {
    /** Policy of the solo bot in the app (B8.10). Harnesses and goldens of before keep [BotPolicyId.BRIDGE_7]. */
    val SOLO_DEFAULT: BotPolicyId = BotPolicyId.UTILITY_8

    /** Policy of the solo bot in a fight under [config]: the bridge-9 where the Quebra em Dupla exists, else [SOLO_DEFAULT]. */
    fun soloDefaultFor(config: RulesetConfig): BotPolicyId = if (config.duoBreak != null) BotPolicyId.UTILITY_9 else SOLO_DEFAULT

    /**
     * MOB-2: the solo policy with the debug key "o bot anuncia antes". Off: exactly [soloDefaultFor]. On: [BotPolicyId.UTILITY_10] in every
     * ruleset (it coordinates the Quebra em Dupla where it exists, like the bridge-9).
     */
    fun soloPolicyFor(config: RulesetConfig, botAnnouncesFirst: Boolean): BotPolicyId =
        if (botAnnouncesFirst) BotPolicyId.UTILITY_10 else soloDefaultFor(config)

    /**
     * MOB-2: the signals the bot of policy [id] publishes at the start of the turn, before the partner plans ([UtilityBotPlanner.announce]);
     * empty for the policies that do not announce. Ignores both plans of [state]. Pure and deterministic.
     */
    fun announce(
        id: BotPolicyId,
        state: CombatState,
        botHeroId: HeroId,
        config: RulesetConfig = RulesetCatalogue.configFor(state)
    ): List<PingType> = if (id.announcesFirst) UtilityBotPlanner.announce(state, botHeroId, config) else emptyList()

    fun plan(
        id: BotPolicyId,
        state: CombatState,
        botHeroId: HeroId,
        publicPartnerState: PartnerPublicState = state.publicPartnerStateFor(botHeroId),
        config: RulesetConfig = RulesetCatalogue.configFor(state)
    ): HeroTurnPlan = when (id) {
        BotPolicyId.BRIDGE_7 -> BotPlanner.plan(state, botHeroId, publicPartnerState, config)
        BotPolicyId.UTILITY_8 -> UtilityBotPlanner.plan(state, botHeroId, publicPartnerState, config)
        BotPolicyId.UTILITY_9 -> UtilityBotPlanner.plan(state, botHeroId, publicPartnerState, config, UtilityBotPlanner.Variant.BRIDGE_9)
        BotPolicyId.UTILITY_10 -> UtilityBotPlanner.plan(state, botHeroId, publicPartnerState, config, UtilityBotPlanner.Variant.BRIDGE_10)
    }

    /** [plan] with the decision trace (B8.12): the bridge-7 has none. */
    fun planWithTrace(
        id: BotPolicyId,
        state: CombatState,
        botHeroId: HeroId,
        publicPartnerState: PartnerPublicState = state.publicPartnerStateFor(botHeroId),
        config: RulesetConfig = RulesetCatalogue.configFor(state)
    ): BotPlanOutcome = when (id) {
        BotPolicyId.BRIDGE_7 -> BotPlanOutcome(BotPlanner.plan(state, botHeroId, publicPartnerState, config), emptyList())
        BotPolicyId.UTILITY_8 -> UtilityBotPlanner.planDetailed(state, botHeroId, publicPartnerState, config).let {
            BotPlanOutcome(it.plan, it.traces)
        }
        BotPolicyId.UTILITY_9 ->
            UtilityBotPlanner.planDetailed(state, botHeroId, publicPartnerState, config, UtilityBotPlanner.Variant.BRIDGE_9).let {
                BotPlanOutcome(it.plan, it.traces)
            }
        BotPolicyId.UTILITY_10 ->
            UtilityBotPlanner.planDetailed(state, botHeroId, publicPartnerState, config, UtilityBotPlanner.Variant.BRIDGE_10).let {
                BotPlanOutcome(it.plan, it.traces, it.announcement)
            }
    }
}
