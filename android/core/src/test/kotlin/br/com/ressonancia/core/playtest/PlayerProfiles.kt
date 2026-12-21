package br.com.ressonancia.core.playtest

import br.com.ressonancia.core.bot.BotPlanner
import br.com.ressonancia.core.bot.BotPolicies
import br.com.ressonancia.core.bot.BotPolicyId
import br.com.ressonancia.core.bot.utility.UtilityBotPlanner
import br.com.ressonancia.core.bot.utility.UtilityWeights
import br.com.ressonancia.core.content.BotUtilityCatalogue
import br.com.ressonancia.core.content.BreakCoordinationCatalogue
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.CardPlayTargets
import br.com.ressonancia.core.rules.DuoBreakRules
import br.com.ressonancia.core.rules.EloPromotionRules
import br.com.ressonancia.core.rules.EnemyRules
import br.com.ressonancia.core.rules.GameEngine
import br.com.ressonancia.core.rules.HandAndMergeRules
import br.com.ressonancia.core.rules.PlayTargetKind
import br.com.ressonancia.core.rules.effects.EffectOp
import br.com.ressonancia.core.rules.effects.LegacyCardCompiler
import java.util.Random

/**
 * PT3 — perfis heurísticos que imitam estilos plausíveis de jogadores humanos.
 * São SUBSTITUTOS determinísticos (com ruído semeado), nunca testes com humanos.
 * Cada perfil só lê: o próprio estado, a visão pública do parceiro (tipo/rank/posição,
 * pings, pedido de promoção, plano confirmado) e as intenções anunciadas.
 * Todas as simulações usam o mesmo executor do motor (simulateOwnActionForBot).
 */
enum class Profile(val code: String, val noise: Double) {
    BOT("bot", 0.0),        // BotPlanner de produção
    NOVATO("nov", 0.05),    // maior dano impresso; ignora Ponte (envio), fusão, Elo de promoção; U imediato
    COOP("coop", 0.05),     // prioriza Ponte, Elo e Supremo coordenado; Provocar para proteger parceiro
    EGO("ego", 0.05),       // nunca envia Ponte nem joga Elo; fusão própria; U imediato; maximiza dano próprio
    CAUT("caut", 0.05),     // defesa primeiro (Postura/Provocar, Véu, Prisão), depois dano; U coordenado
    // Ablações do cooperativo (experimento de valor de cada ferramenta coop):
    COOP_NE("coopne", 0.05),   // COOP sem Elo
    COOP_NB("coopnb", 0.05),   // COOP sem enviar Ponte
    COOP_NU("coopnu", 0.05),   // COOP que usa U assim que pronto (sem esperar o parceiro)
    COOP_SAFE("coopsafe", 0.05), // COOP com "aviso de interface": só promove cartas que não podem fundir antes do Elo
    COOP_NI("coopni", 0.05),   // COOP em que o Rhen só joga Impacto (nunca a Investida Rubra): ablação do E3 (D1 E3)
    /** 0.6.0 Etapa 8 (B8.10): o bot da política `bridge-8-utilidade` (UtilityBotPlanner), a do solo do app. Último, para não mover ordinais. */
    BOT_UTILITY("botu", 0.0),
    /**
     * 0.6.0 Etapa 9 (B9.10, P19, variante (ii)): o `bridge-8-utilidade` com os pesos (g) foco e (h) Sincronia em 0, pelo parâmetro interno
     * do planejador ([UtilityWeightVariants.G0H0]). Só medição; o app não o tem. Os perfis da Etapa 9 ficam no fim (ordinais de antes).
     */
    BOT_UTILITY_G0H0("botu-g0h0", 0.0),
    /** Etapa 9 (B9.10, diagnóstico (iii)): como [BOT_UTILITY_G0H0] e, além disso, a margem de histerese em 0. */
    BOT_UTILITY_G0H0M0("botu-g0h0m0", 0.0),
    /**
     * Etapa 9 (controle da costura): o mesmo caminho das variantes (o parâmetro interno do planejador) com os pesos do catálogo. Tem de
     * jogar exatamente como [BOT_UTILITY] (teste `SidegradeParityStructureTest`).
     */
    BOT_UTILITY_CAT("botu-cat", 0.0);

    /** Perfil que é um bot (não um substituto humano): BOT (bridge-7), BOT_UTILITY (bridge-8) e as variantes de medição do bridge-8. */
    val isBot: Boolean get() = botPolicy != null

    /**
     * A política do bot deste perfil (null para os substitutos humanos). As variantes da Etapa 9 declaram o `bridge-8-utilidade`
     * (B9.10: não caem no padrão bridge-7 sem dizer).
     */
    val botPolicy: BotPolicyId? get() = when (this) {
        BOT -> BotPolicyId.BRIDGE_7
        BOT_UTILITY, BOT_UTILITY_G0H0, BOT_UTILITY_G0H0M0, BOT_UTILITY_CAT -> BotPolicyId.UTILITY_8
        else -> null
    }

    /** Etapa 9: os pesos com que a variante planeja pelo parâmetro interno do planejador (null = não é variante). */
    internal val utilityWeights: UtilityWeights? get() = when (this) {
        BOT_UTILITY_G0H0 -> UtilityWeightVariants.G0H0
        BOT_UTILITY_G0H0M0 -> UtilityWeightVariants.G0H0M0
        BOT_UTILITY_CAT -> UtilityWeights.CATALOGUE
        else -> null
    }

    val base: Profile get() = if (name.startsWith("COOP")) COOP else this
    companion object {
        var noiseOverride: Double? = null
        fun of(code: String) = entries.first { it.code == code }
    }
}

/**
 * 0.6.0 Etapa 9 (B9.10, regra de ouro 2): os pesos das variantes de medição da P19. O 0 vive aqui, em `src/test`, não no
 * [BotUtilityCatalogue]: não é número de produção. (ii) "(g) = (h) = 0" tira o valor PRÓPRIO do foco e da Sincronia; o bot ainda
 * concentra golpes quando (a) e (b) mandam e na chave de desempate do quase-empate (B8.6). (iii) também zera a margem de histerese.
 */
internal object UtilityWeightVariants {
    private fun withoutFocusAndSync(c: BotUtilityCatalogue.Consideration): Long =
        if (c == BotUtilityCatalogue.Consideration.FOCUS || c == BotUtilityCatalogue.Consideration.SYNC) 0L else BotUtilityCatalogue.weight(c)

    val G0H0 = UtilityWeights(::withoutFocusAndSync)
    val G0H0M0 = UtilityWeights(::withoutFocusAndSync, hysteresisMargin = 0L)

    /**
     * Rodada 3, BE-3 ([DerivedProfile.EGO_U]): o egoísta derivado do `bridge-8`. Sem valor para o apoio ao parceiro (e') nem para a
     * Sincronia (h), e a proteção da dupla (c) pela metade: joga o próprio dano e arrisca mais. Os números moram aqui, em `src/test`.
     */
    private fun egoistic(c: BotUtilityCatalogue.Consideration): Long = when (c) {
        BotUtilityCatalogue.Consideration.PARTNER_BONUS, BotUtilityCatalogue.Consideration.SYNC,
        BotUtilityCatalogue.Consideration.TARGET_PRIORITY -> 0L
        BotUtilityCatalogue.Consideration.SAFETY_LOSS -> BotUtilityCatalogue.weight(c) / 4
        else -> BotUtilityCatalogue.weight(c)
    }

    val EGO = UtilityWeights(::egoistic)
}

object PlayerProfiles {

    /** [coopBreaks] = false (só a ablação da Quebra em Dupla): o cooperativo joga como sempre, sem o sinal nem o alvo carregado. */
    fun plan(
        profile: Profile, state: CombatState, hero: HeroId, config: RulesetConfig, rnd: Random, noise: Double = profile.noise, coopBreaks: Boolean = true
    ): HeroTurnPlan {
        if (state.hero(hero).isFallen) return HeroTurnPlan(hero, isConfirmed = true)
        if (profile == Profile.BOT) return BotPlanner.plan(state, hero, config = config)
        // O bot do solo do app no ruleset da luta: bridge-8 em todos de antes, bridge-9 no 5.0-J.5. BOT_UTILITY_CAT é sempre a bridge-8.
        if (profile == Profile.BOT_UTILITY) return BotPolicies.plan(BotPolicies.soloDefaultFor(config), state, hero, config = config)
        // Etapa 9 (B9.10): as variantes de medição planejam pelo parâmetro interno; BotPolicies não as conhece.
        profile.utilityWeights?.let { w ->
            return UtilityBotPlanner.planDetailedWithWeights(state, hero, state.publicPartnerStateFor(hero), config, w).plan
        }
        return HumanLikePlanner(profile, state, hero, config, rnd, Profile.noiseOverride ?: noise, coopBreaks).build()
    }

    // ---------- helpers shared with the runner ----------
    fun HandStack.eligibleBridge() = abilityId == CardAbilityId.PONTE_FLAMEJANTE && rank != CardRank.GOLD && !inspired && !inTransit
    fun PartnerCardPublicView.eligibleBridge() = cardType == CardType.BRIDGE && rank != CardRank.GOLD && !inspired && !inTransit
    fun printedDamage(stack: HandStack, config: RulesetConfig): Int {
        val def = RulesetCatalogue.cardDefinition(stack.abilityId, config)
        val spec = def.spec(stack.rank)
        val direct = if (config.multiHitSumsPerTarget) spec.hits * spec.baseDamage else spec.baseDamage
        return if (direct == 0 && config.baseKitJ4 && def.isTechniquePack && def.cardType == CardType.ATTACK) spec.delayedDamage else direct
    }

    fun expectedHpLoss(s: CombatState, config: RulesetConfig): Int {
        val ev = mutableListOf<CombatDomainEvent>()
        EnemyRules.resolveEnemyActions(s.copy(), ev, config)
        return ev.filterIsInstance<CombatDomainEvent.DamageDealtToHero>().sumOf { it.hpLost }
    }

    fun expectedFalls(s: CombatState, config: RulesetConfig): Boolean {
        val after = EnemyRules.resolveEnemyActions(s.copy(), mutableListOf(), config)
        return (!s.rhen.isFallen && after.rhen.isFallen) || (!s.ilsa.isFallen && after.ilsa.isFallen)
    }
}

private class HumanLikePlanner(
    val variantProfile: Profile,
    val state: CombatState,
    val hero: HeroId,
    val config: RulesetConfig,
    val rnd: Random,
    val noise: Double,
    val coopBreaks: Boolean = true
) {
    val profile = variantProfile.base
    val noElo = variantProfile == Profile.COOP_NE
    val noBridge = variantProfile == Profile.COOP_NB
    val uNow = variantProfile == Profile.COOP_NU
    val safePromo = variantProfile == Profile.COOP_SAFE
    /** coopni: o Rhen nunca joga a Investida Rubra; onde o perfil a escolheria, a regra normal escolhe outra carta ou passa. */
    val noInvestida = variantProfile == Profile.COOP_NI && hero == HeroId.RHEN
    var sim: CombatState = state.copy(planRhen = HeroTurnPlan(HeroId.RHEN), planIlsa = HeroTurnPlan(HeroId.ILSA))
    val partner: PartnerPublicState = state.publicPartnerStateFor(hero)
    var eloUsed = false
    var bridgeSent = false
    var defensesPlayed = 0
    var reservedBridgeId: String? = null
    var role: String = "none" // SEND / RECEIVE / none (COOP only)
    var promotionRequest: PromotionRequest? = null

    private fun sim(s: CombatState, label: String, a: PlannedAction) = GameEngine.simulateOwnActionForBot(s, hero, label, a, config)
    private fun me() = sim.hero(hero)
    private fun living() = sim.enemies.filter { it.isAlive }
    private fun mainEnemy() = living().minWith(compareByDescending<EnemyCombatState> { it.hp }.thenBy { it.positionIndex })
    private fun lowestEnemy() = living().minWith(compareBy<EnemyCombatState> { it.hp }.thenBy { it.positionIndex })

    /**
     * 5.0-J.5, só o cooperativo: acertos próprios que ainda faltam para a sua metade (arredondada para cima) do golpe carregado deste turno,
     * contados por [DuoBreakRules.progress] no estado simulado. 0 sem golpe carregado (sempre, fora do 5.0-J.5), com um herói Caído ou cumprida.
     */
    private fun breakHitsMissing(): Int {
        if (!coopBreaks || profile != Profile.COOP || config.duoBreak == null) return 0
        val p = DuoBreakRules.chargedEnemy(sim)?.let { DuoBreakRules.progress(sim, it.instanceId) } ?: return 0
        if (p.broken || !p.available) return 0
        return maxOf(0, BreakCoordinationCatalogue.ownShare(p.threshold) - p.byHero.getValue(hero))
    }

    /** O inimigo carregado enquanto o cooperativo ainda lhe deve acertos; null = os alvos de sempre. */
    private fun breakTarget(): EnemyCombatState? = if (breakHitsMissing() > 0) DuoBreakRules.chargedEnemy(sim) else null

    fun build(): HeroTurnPlan {
        val callsBreak = breakHitsMissing() > 0
        val pings = mutableListOf<PingType>()
        var freeMove: PlannedAction? = null
        val soot = state.hero(hero).hasSootCurrentTurn

        // ---------- COOP bridge role (public info only) ----------
        if (profile == Profile.COOP && !noBridge && !partner.isFallen) {
            val own = me()
            val ownBridge = own.hand.firstOrNull { it.eligibleBridgeX() }
            val ownEdge = own.hand.firstOrNull()?.eligibleBridgeX() == true
            val partnerEdge = partner.handView.firstOrNull()?.let { it.cardType == CardType.BRIDGE && it.rank != CardRank.GOLD && !it.inspired && !it.inTransit } == true
            val partnerAny = partner.handView.any { it.cardType == CardType.BRIDGE && it.rank != CardRank.GOLD && !it.inspired && !it.inTransit }
            val partnerPinged = PingType.BRIDGE in partner.pings
            if (ownBridge != null) {
                role = if (partner.planConfirmed) {
                    when {
                        partnerPinged && ownEdge -> "RECEIVE"
                        partnerPinged -> "SEND"
                        partnerEdge -> "SEND"
                        else -> "none"
                    }
                } else {
                    when {
                        partnerEdge -> "SEND"
                        partnerAny -> "RECEIVE"
                        else -> "none"
                    }
                }
            }
            if (role != "none") pings += PingType.BRIDGE
        }

        // ---------- free move ----------
        if (!soot && profile != Profile.NOVATO) {
            freeMove = if (profile == Profile.COOP && role == "RECEIVE") {
                bestMergeMove(requireEdge = true) ?: me().hand.withIndex().firstOrNull { (i, s) -> i > 0 && s.eligibleBridgeX() }
                    ?.let { PlannedAction(ActionVerb.FREE_MOVE, it.value.primaryPhysicalId, ActionTarget.MoveDestination(MoveTarget.ToStart)) }
            } else bestMergeMove(requireEdge = false)
            if (freeMove != null && rnd.nextDouble() < noise) freeMove = null // forgot the free move
            if (freeMove != null) sim = sim(sim, "M", freeMove)
        }
        if (role == "RECEIVE") {
            reservedBridgeId = me().hand.firstOrNull()?.takeIf { it.eligibleBridgeX() }?.primaryPhysicalId
            if (reservedBridgeId == null) role = "none"
        }

        // ---------- paid actions ----------
        val actions = mutableListOf<PlannedAction>()
        for (slot in 0..2) {
            if (living().isEmpty() || me().isFallen) { actions += PlannedAction.pass(); continue }
            var chosen: PlannedAction? = if (rnd.nextDouble() < noise) randomAction() else choose(slot)
            if (chosen == null) chosen = PlannedAction.pass()
            // bookkeeping
            if (chosen.verb == ActionVerb.BRIDGE) bridgeSent = true
            if (chosen.verb == ActionVerb.PLAY) {
                val st = me().findStackByPhysicalId(chosen.originPhysicalCardId!!)
                if (st?.abilityId == CardAbilityId.ELO_INSPIRACAO || (config.baseKitJ4 && st?.cardType == CardType.INSPIRATION)) {
                    eloUsed = true
                    val t = chosen.target
                    if (t is ActionTarget.PromotionTargets && promotionRequest == null)
                        promotionRequest = PromotionRequest(slot + 1, t.targetPhysicalCardIds)
                }
                if (st?.cardType == CardType.POSTURE || st?.cardType == CardType.GUARD) defensesPlayed++
            }
            actions += chosen
            if (chosen.verb != ActionVerb.PASS) sim = sim(sim, (slot + 1).toString(), chosen)
        }
        if (actions.any { it.verb == ActionVerb.ULTIMATE } || state.hero(hero).ultimateState == UltimateState.READY) {
            if (profile == Profile.COOP || profile == Profile.CAUT) pings.add(0, PingType.ULTIMATE_READY)
        }
        // O golpe carregado é deste turno: o sinal dele vem primeiro no limite de dois.
        if (callsBreak) pings.add(0, PingType.BREAK)
        return HeroTurnPlan(hero, freeMove = freeMove, paidActions = actions, pings = pings.distinct().take(2),
            promotionRequest = if (profile == Profile.COOP) promotionRequest else null, isConfirmed = true)
    }

    private fun HandStack.eligibleBridgeX() = abilityId == CardAbilityId.PONTE_FLAMEJANTE && rank != CardRank.GOLD && !inspired && !inTransit

    // ---------------- per-profile slot choice ----------------
    private fun choose(slot: Int): PlannedAction? = when (profile) {
        Profile.NOVATO -> chooseNovato()
        Profile.EGO -> chooseEgo()
        Profile.COOP -> chooseCoop(slot)
        Profile.CAUT -> chooseCaut(slot)
        else -> null
    }

    private fun ultimateReady() = me().ultimateState == UltimateState.READY && !me().usedUltimateThisTurn
    private fun ult(target: EnemyCombatState) = PlannedAction(ActionVerb.ULTIMATE, null, ActionTarget.EnemyTarget(target.instanceId))
    private fun play(stack: HandStack, target: ActionTarget) = PlannedAction(ActionVerb.PLAY, stack.primaryPhysicalId, target)
    private fun playable() = me().hand.filter {
        !it.inTransit && it.primaryPhysicalId != reservedBridgeId && !(noInvestida && it.abilityId == CardAbilityId.INVESTIDA_RUBRA)
    }

    private fun HandStack.isJ4Technique(): Boolean =
        config.baseKitJ4 && RulesetCatalogue.cardDefinition(abilityId, config).isTechniquePack

    private fun techPromotionTargets(stack: HandStack): List<String> {
        val pOp = LegacyCardCompiler.compile(stack.abilityId, stack.rank, config)
            .filterIsInstance<EffectOp.Promote>().firstOrNull() ?: return emptyList()
        return sim.publicPartnerStateFor(hero).handView
            .filter { !it.inTransit && EloPromotionRules.rankPromotable(pOp.onlyBronzeTargets, it.rank) }
            .sortedBy { it.positionIndex }
            .take(pOp.maxTargets)
            .map { it.primaryPhysicalId }
    }

    private fun chooseJ4TechDefense(): PlannedAction? = playable().firstNotNullOfOrNull { s ->
        if (s.cardType != CardType.POSTURE && s.cardType != CardType.GUARD) null
        else if (!s.isJ4Technique()) play(s, ActionTarget.HeroTarget(hero))
        else when (CardPlayTargets.kindOf(s.abilityId, s.rank, config)) {
            PlayTargetKind.PARTNER -> if (!partner.isFallen) play(s, ActionTarget.HeroTarget(hero.partner())) else null
            PlayTargetKind.CHOSEN_HERO, PlayTargetKind.SELF -> play(s, ActionTarget.HeroTarget(hero))
            else -> null
        }
    }

    private fun chooseJ4TechInspiration(left: EnemyCombatState): PlannedAction? {
        if (eloUsed || GameEngine.inspirationSpentBy(sim, hero, config)) return null
        for (s in playable()) {
            if (s.cardType != CardType.INSPIRATION || !s.isJ4Technique()) continue
            val action = when (CardPlayTargets.kindOf(s.abilityId, s.rank, config)) {
                PlayTargetKind.CHOSEN_ENEMY, PlayTargetKind.ALL_ENEMIES ->
                    play(s, ActionTarget.EnemyTarget(left.instanceId))
                PlayTargetKind.SELF ->
                    play(s, ActionTarget.HeroTarget(hero))
                PlayTargetKind.PARTNER ->
                    if (!partner.isFallen) play(s, ActionTarget.HeroTarget(hero.partner())) else null
                PlayTargetKind.PROMOTION ->
                    if (!partner.isFallen) techPromotionTargets(s).takeIf { it.isNotEmpty() }
                        ?.let { play(s, ActionTarget.PromotionTargets(it)) } else null
                else -> null
            } ?: continue
            return action
        }
        return null
    }

    /** Novato: botão brilhante do Supremo, maior número impresso, alvo da esquerda. */
    private fun chooseNovato(): PlannedAction? {
        val left = living().minBy { it.positionIndex }
        if (ultimateReady()) return ult(left)
        val dmg = playable().withIndex().filter { (_, stack) ->
            PlayerProfiles.printedDamage(stack, config) > 0 &&
                !(stack.isJ4Technique() && stack.cardType == CardType.INSPIRATION)
        }.maxWithOrNull(compareBy<IndexedValue<HandStack>> { PlayerProfiles.printedDamage(it.value, config) }.thenByDescending { -it.index })
        if (dmg != null) return play(dmg.value, ActionTarget.EnemyTarget(left.instanceId))
        chooseJ4TechDefense()?.let { return it }
        val elo = if (config.baseKitJ4) {
            playable().firstOrNull {
                ((it.abilityId == CardAbilityId.ELO_INSPIRACAO || it.abilityId == CardAbilityId.ELO_DE_RESSONANCIA) && it.rank == CardRank.BRONZE) ||
                    it.abilityId == CardAbilityId.CLAMOR_DA_FORJA
            }
        } else {
            playable().firstOrNull { it.abilityId == CardAbilityId.ELO_INSPIRACAO && it.rank == CardRank.BRONZE }
        }
        if (elo != null && !eloUsed && !partner.isFallen && !GameEngine.inspirationSpentBy(sim, hero, config)) {
            return play(elo, ActionTarget.HeroTarget(if (config.baseKitJ4) hero.partner() else HeroId.RHEN))
        }
        // 0.6.0: a outra Inspiração Bronze (Runa da Fissura: só Estilhaçar, sem número impresso) é o último recurso do novato, como o
        // Elo Bronze, no alvo da esquerda. O alvo vem das ops da carta (CardPlayTargets), não do id; o Elo segue igual.
        val enemyInspiration = playable().firstOrNull {
            !it.isJ4Technique() && it.cardType == CardType.INSPIRATION && it.rank == CardRank.BRONZE && it.targetsChosenEnemy()
        }
        if (enemyInspiration != null && !GameEngine.inspirationSpentBy(sim, hero, config)) return play(enemyInspiration, ActionTarget.EnemyTarget(left.instanceId))
        return chooseJ4TechInspiration(left)
    }

    /** True when a PLAY of this stack aims at an enemy the player picks (read from the compiled ops, the engine's own reading). */
    private fun HandStack.targetsChosenEnemy() = CardPlayTargets.choosesEnemy(CardPlayTargets.kindOf(abilityId, rank, config))

    /** Egoísta: U assim que pronto, maior dano previsto próprio; nunca envia nem promove. */
    private fun chooseEgo(): PlannedAction? {
        if (ultimateReady()) return ult(mainEnemy())
        bestDamage(preferLowest = false)?.let { return it }
        if (PlayerProfiles.expectedHpLoss(sim, config) > 0) {
            val def = playable().firstOrNull { it.cardType == CardType.POSTURE || it.cardType == CardType.GUARD }
            if (def != null) return play(def, ActionTarget.HeroTarget(hero))
        }
        return null
    }

    private fun coordinatedUltimate(): PlannedAction? {
        if (!ultimateReady()) return null
        val main = mainEnemy()
        val partnerReady = partner.ultimateState == UltimateState.READY && !partner.isFallen
        val partnerPinged = PingType.ULTIMATE_READY in partner.pings
        val expires = me().ultimateTurnsRemaining <= 1
        val low = main.hp * 5 <= main.maxHp
        return if (partnerReady || partnerPinged || expires || low || partner.isFallen) ult(breakTarget() ?: main) else null
    }

    /**
     * Cooperativo: U coordenado, Elo, Ponte, proteção do parceiro, depois dano. 5.0-J.5: até cumprir a sua metade da quebra, o U e o dano vão
     * ao inimigo carregado; quando só restam as ações que ele deve, o golpe passa à frente de tudo, menos da defesa que evita uma queda.
     */
    private fun chooseCoop(slot: Int): PlannedAction? {
        if (uNow && ultimateReady()) return ult(breakTarget() ?: mainEnemy())
        coordinatedUltimate()?.let { return it }
        if (defensesPlayed == 0 && PlayerProfiles.expectedFalls(sim, config)) bestDefense(includeControl = true)?.let { return it }
        val charged = breakTarget()
        if (charged != null && config.paidActionsPerTurn - slot <= breakHitsMissing()) bestDamage(preferLowest = true, target = charged)?.let { return it }
        if (hero == HeroId.ILSA && !noElo && !eloUsed && !GameEngine.inspirationSpentBy(sim, hero, config) && !partner.isFallen) coopElo(slot)?.let { return it }
        if (role == "SEND" && !bridgeSent) {
            val b = playable().firstOrNull { it.eligibleBridgeX() }
            if (b != null) return PlannedAction(ActionVerb.BRIDGE, b.primaryPhysicalId, ActionTarget.HeroTarget(hero.partner()))
        }
        // protect a low partner with Provocar/Véu even without a predicted fall
        if (defensesPlayed == 0) {
            val p = sim.hero(hero.partner())
            if (!p.isFallen && p.hp * 10 < p.maxHp * 4 && PlayerProfiles.expectedHpLoss(sim, config) > 0) bestDefense(includeControl = true)?.let { return it }
        }
        // Rhen waits for an announced promotion on a targeted card
        val req = partner.promotionRequest
        val hold = if (hero == HeroId.RHEN && req != null) {
            val reqSlot = req.actionSlotNumber - 1
            val allowedFrom = if (state.initiative == HeroId.ILSA) reqSlot else reqSlot + 1
            if (slot < allowedFrom) req.targetPhysicalCardIds.toSet() else emptySet()
        } else emptySet()
        if (hero == HeroId.RHEN && req != null && hold.isEmpty()) {
            // promotion should have landed: play promoted card first if still in hand
            val target = req.targetPhysicalCardIds.mapNotNull { me().findStackByPhysicalId(it) }
                .firstOrNull { !it.inTransit && PlayerProfiles.printedDamage(it, config) > 0 && !(noInvestida && it.abilityId == CardAbilityId.INVESTIDA_RUBRA) }
            if (target != null) return play(target, ActionTarget.EnemyTarget((charged ?: lowestEnemy()).instanceId))
        }
        return bestDamage(preferLowest = true, exclude = hold, target = charged)
    }

    private fun coopElo(slot: Int): PlannedAction? {
        val elo = playable().filter {
            it.abilityId == CardAbilityId.ELO_INSPIRACAO || (config.baseKitJ4 && it.abilityId == CardAbilityId.ELO_DE_RESSONANCIA)
        }.maxByOrNull { it.rank.stars } ?: return null
        val fullView = sim.publicPartnerStateFor(hero).handView
        // "aviso de interface": descarta alvos que podem fundir (mesmo tipo público, não Ouro) antes do Elo
        val view = if (!safePromo) fullView else fullView.filter { t ->
            t.inspired || fullView.none { o -> o.positionIndex != t.positionIndex && o.cardType == t.cardType && o.rank != CardRank.GOLD && !o.inspired }
        }
        // Quais cartas o Elo pode promover vem da regra do motor (EloPromotionRules), igual ao bot e à prévia.
        val spec = RulesetCatalogue.cardDefinition(elo.abilityId, config).spec(elo.rank)
        return when (elo.rank) {
            CardRank.GOLD -> view.filter { !it.inTransit && EloPromotionRules.rankPromotable(spec, it.rank) }
                .sortedWith(compareBy<PartnerCardPublicView> { if (it.cardType == CardType.ATTACK) 0 else 1 }.thenBy { it.rank.stars }.thenBy { it.positionIndex })
                .take(spec.promotionMaxTargets).map { it.primaryPhysicalId }.takeIf { it.isNotEmpty() }
                ?.let { play(elo, ActionTarget.PromotionTargets(it)) }
            // Nos rulesets em que o Prata só promove Bronze a chave "maior rank primeiro" empata e a ordem é a histórica.
            CardRank.SILVER -> view.filter { !it.inTransit && EloPromotionRules.rankPromotable(spec, it.rank) }
                .sortedWith(compareBy<PartnerCardPublicView> { if (it.cardType == CardType.ATTACK) 0 else 1 }.thenByDescending { it.rank.stars }.thenBy { it.positionIndex })
                .firstOrNull()?.let { play(elo, ActionTarget.PromotionTargets(listOf(it.primaryPhysicalId))) }
            CardRank.BRONZE -> {
                val rhenFuture = if (state.initiative == HeroId.ILSA) slot <= 2 else slot < 2
                if (rhenFuture && view.any { it.cardType == CardType.ATTACK && !it.inTransit }) play(elo, ActionTarget.HeroTarget(HeroId.RHEN)) else null
            }
        }
    }

    /** Cauteloso: até duas defesas que reduzam perda prevista, U coordenado, depois dano. */
    private fun chooseCaut(slot: Int): PlannedAction? {
        if (defensesPlayed < 2 && PlayerProfiles.expectedHpLoss(sim, config) > 0) bestDefense(includeControl = true)?.let { return it }
        coordinatedUltimate()?.let { return it }
        return bestDamage(preferLowest = true)
    }

    // ---------------- building blocks ----------------
    private fun bestDamage(preferLowest: Boolean, exclude: Set<String> = emptySet(), target: EnemyCombatState? = null): PlannedAction? {
        data class C(val stack: HandStack, val idx: Int, val enemy: EnemyCombatState, val dmg: Int)
        val enemies = if (target != null) listOf(target) else if (preferLowest) listOf(lowestEnemy()) else living()
        val cands = playable().withIndex().filter { (_, s) ->
            s.members.none { it.id in exclude } &&
                s.abilityId != CardAbilityId.ELO_INSPIRACAO &&
                !(config.baseKitJ4 && s.abilityId == CardAbilityId.ELO_DE_RESSONANCIA)
        }
            .flatMap { (i, s) ->
                enemies.mapNotNull { e ->
                    val main = GameEngine.previewCardHitAgainstEnemy(sim, hero, s, e, config) ?: return@mapNotNull null
                    val waves = living().filter { it.instanceId != e.instanceId }.sumOf { o ->
                        GameEngine.previewCardHitAgainstEnemy(sim, hero, s, o, config, isSecondaryTarget = true)?.receivedDamage ?: 0
                    }
                    C(s, i, e, main.receivedDamage + waves)
                }
            }
        val best = cands.minWithOrNull(compareByDescending<C> { it.dmg }.thenBy { it.enemy.hp }.thenByDescending { it.stack.rank.stars }.thenBy { it.idx })
            ?: return null
        return play(best.stack, ActionTarget.EnemyTarget(best.enemy.instanceId))
    }

    private fun bestDefense(includeControl: Boolean): PlannedAction? {
        val baseline = PlayerProfiles.expectedHpLoss(sim, config)
        if (baseline <= 0) return null
        val cands = mutableListOf<PlannedAction>()
        for (s in playable()) {
            when (s.abilityId) {
                CardAbilityId.POSTURA_LEAO, CardAbilityId.MURALHA_RUBRA -> cands += play(s, ActionTarget.HeroTarget(hero))
                CardAbilityId.VEU_ESPELHADO -> for (h in HeroId.entries) if (!sim.hero(h).isFallen) cands += play(s, ActionTarget.HeroTarget(h))
                CardAbilityId.PRISAO_CRISTAL -> if (includeControl && s.rank != CardRank.BRONZE) for (e in living())
                    if (e.currentIntention.damageComponents.isNotEmpty() && !e.currentIntention.isCancelled && e.resistanceUntilEndOfTurn < sim.turnNumber)
                        cands += play(s, ActionTarget.EnemyTarget(e.instanceId))
                CardAbilityId.IMPACTO_ALVORECER, CardAbilityId.AGULHA_DE_CRISTAL -> if (includeControl && s.rank == CardRank.GOLD &&
                    (s.abilityId != CardAbilityId.AGULHA_DE_CRISTAL || config.baseKitJ4)
                ) for (e in living())
                    if (e.currentIntention.damageComponents.isNotEmpty() && !e.currentIntention.isCancelled && e.resistanceUntilEndOfTurn < sim.turnNumber)
                        cands += play(s, ActionTarget.EnemyTarget(e.instanceId))
                else -> Unit
            }
        }
        return cands.map { it to (baseline - PlayerProfiles.expectedHpLoss(sim(sim, "def", it), config)) }
            .filter { it.second > 0 }.maxByOrNull { it.second }?.first
    }

    private fun bestMergeMove(requireEdge: Boolean): PlannedAction? {
        val hand = me().hand
        if (hand.size <= 1) return null
        data class M(val a: PlannedAction, val merges: Int, val stars: Int, val edge: Boolean, val o: Int, val d: Int)
        val out = mutableListOf<M>()
        for (o in hand.indices) {
            val st = hand[o]
            if (st.inTransit) continue
            val without = hand.toMutableList().also { it.removeAt(o) }
            val dests = mutableListOf<Pair<Int, MoveTarget>>()
            if (o != 0) dests += 0 to MoveTarget.ToStart
            for (a in without.indices) if (a + 1 != o) dests += (a + 1) to MoveTarget.AfterAnchor(without[a].primaryPhysicalId)
            for ((d, mt) in dests) {
                val h = without.toMutableList().also { it.add(d, st) }
                val ev = mutableListOf<CombatDomainEvent>()
                val (stable, merges) = HandAndMergeRules.stabilizeMerges(hero, h, false, ev)
                if (merges > 0) out += M(PlannedAction(ActionVerb.FREE_MOVE, st.primaryPhysicalId, ActionTarget.MoveDestination(mt)), merges,
                    ev.filterIsInstance<CombatDomainEvent.HandMerged>().maxOf { it.resultingRank.stars },
                    stable.firstOrNull()?.eligibleBridgeX() == true, o, d)
            }
        }
        val pool = if (requireEdge) out.filter { it.edge } else out
        return pool.minWithOrNull(compareByDescending<M> { it.merges }.thenByDescending { it.stars }.thenBy { it.o }.thenBy { it.d })?.a
    }

    /** Ruído humano: ação legal aleatória (inclui passar), simulando distração/erro de leitura. */
    private fun randomAction(): PlannedAction? {
        val opts = mutableListOf<PlannedAction?>(null)
        val enemies = living()
        if (ultimateReady()) opts += ult(enemies[rnd.nextInt(enemies.size)])
        for (s in me().hand.filter { !it.inTransit && !(noInvestida && it.abilityId == CardAbilityId.INVESTIDA_RUBRA) }) {
            val e = enemies[rnd.nextInt(enemies.size)]
            if (s.isJ4Technique()) {
                val blockedByInspiration = s.cardType == CardType.INSPIRATION &&
                    (eloUsed || GameEngine.inspirationSpentBy(sim, hero, config))
                when (CardPlayTargets.kindOf(s.abilityId, s.rank, config)) {
                    PlayTargetKind.CHOSEN_ENEMY, PlayTargetKind.ALL_ENEMIES ->
                        if (!blockedByInspiration) opts += play(s, ActionTarget.EnemyTarget(e.instanceId))
                    PlayTargetKind.PARTNER ->
                        if (!blockedByInspiration && !partner.isFallen) opts += play(s, ActionTarget.HeroTarget(hero.partner()))
                    PlayTargetKind.CHOSEN_HERO ->
                        opts += play(s, ActionTarget.HeroTarget(if (rnd.nextBoolean() || partner.isFallen) hero else hero.partner()))
                    PlayTargetKind.SELF ->
                        if (!blockedByInspiration) opts += play(s, ActionTarget.HeroTarget(hero))
                    PlayTargetKind.PROMOTION ->
                        if (!blockedByInspiration && !partner.isFallen && profile != Profile.EGO) {
                            val pOp = LegacyCardCompiler.compile(s.abilityId, s.rank, config)
                                .filterIsInstance<EffectOp.Promote>().firstOrNull()
                            if (pOp != null) {
                                val ids = sim.publicPartnerStateFor(hero).handView
                                    .filter { !it.inTransit && EloPromotionRules.rankPromotable(pOp.onlyBronzeTargets, it.rank) }
                                    .map { it.primaryPhysicalId }.shuffled(rnd)
                                if (ids.isNotEmpty()) opts += play(s, ActionTarget.PromotionTargets(ids.take(pOp.maxTargets)))
                            }
                        }
                }
                continue
            }
            when (s.cardType) {
                CardType.ATTACK, CardType.CONTROL -> opts += play(s, ActionTarget.EnemyTarget(e.instanceId))
                CardType.BRIDGE -> {
                    opts += play(s, ActionTarget.EnemyTarget(e.instanceId))
                    if (!partner.isFallen && profile != Profile.EGO && profile != Profile.NOVATO)
                        opts += PlannedAction(ActionVerb.BRIDGE, s.primaryPhysicalId, ActionTarget.HeroTarget(hero.partner()))
                }
                CardType.POSTURE -> opts += play(s, ActionTarget.HeroTarget(hero))
                CardType.GUARD -> opts += play(s, ActionTarget.HeroTarget(if (rnd.nextBoolean()) hero else hero.partner()))
                CardType.INSPIRATION -> if (!eloUsed && !GameEngine.inspirationSpentBy(sim, hero, config) && !partner.isFallen && profile != Profile.EGO) {
                    // 0.6.0: uma Inspiração que mira inimigo (Runa da Fissura, todos os ranks) vai ao inimigo sorteado `e`; o sorteio
                    // é o mesmo de antes (nenhum nextInt a mais), e o Elo, que nunca mira inimigo, não muda.
                    if (s.targetsChosenEnemy()) opts += play(s, ActionTarget.EnemyTarget(e.instanceId))
                    else if (s.rank == CardRank.BRONZE || (config.baseKitJ4 && s.abilityId != CardAbilityId.ELO_DE_RESSONANCIA)) {
                        opts += play(s, ActionTarget.HeroTarget(if (config.baseKitJ4) hero.partner() else HeroId.RHEN))
                    }
                    else {
                        val ids = sim.publicPartnerStateFor(hero).handView.filter { !it.inTransit && it.rank != CardRank.GOLD }.map { it.primaryPhysicalId }.shuffled(rnd)
                        if (ids.isNotEmpty()) opts += play(s, ActionTarget.PromotionTargets(ids.take(if (s.rank == CardRank.GOLD) 2 else 1)))
                    }
                }
                else -> Unit
            }
        }
        return opts[rnd.nextInt(opts.size)]
    }
}
