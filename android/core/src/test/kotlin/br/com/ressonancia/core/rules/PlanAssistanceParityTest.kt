package br.com.ressonancia.core.rules

import br.com.ressonancia.core.content.CollectionCatalogue
import br.com.ressonancia.core.content.JourneyBalance
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.model.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Parity of the plan assistance after Etapa 1 ([PlanAssistanceRules], which reads compiled ops) against a literal copy of the
 * pre-refactor code ([LegacyPlanAssistanceOracle]). Covers the public functions the app, the server and the plan preview call:
 * [PlanAssistanceRules.evaluateCardOptions], [PlanAssistanceRules.findMergeOpportunitiesInHand],
 * [PlanAssistanceRules.computeNextStepGuidance] and [PlanAssistanceRules.publicRiskWarnings] (which reaches eloTargetFusionRiskPt and
 * partnerBridgeRiskPt). 200 generated states per (ruleset × card × rank); results compared by data class equality, with the default
 * config of the state (as the app calls them). The only accepted difference is the B2 text, normalized below.
 */
class PlanAssistanceParityTest {

    private data class RulesetUnderTest(val label: String, val config: RulesetConfig, val journeyModifiers: CombatModifiers? = null)

    // Same journey fight as EffectInterpreterParityTest: J.1 derived for level 3 with blessings.
    private val journeyLevelMods: CombatModifiers = JourneyBalance.modifiersFor(
        level = 3,
        perks = listOf(
            JourneyPerkId.ELO_BRONZE, JourneyPerkId.ESTILHACAR_FORTE, JourneyPerkId.DUPLA_GELO_E_BRASA,
            JourneyPerkId.DANO_RHEN, JourneyPerkId.DANO_ILSA, JourneyPerkId.DANO_DUPLA
        ),
        rhenMaxHp = 92, ilsaMaxHp = 70
    ).copy(announcePerks = true)

    private val rulesets: List<RulesetUnderTest> = listOf(
        RulesetUnderTest("5.0-T.1", RulesetCatalogue.rulesetT1),
        RulesetUnderTest("5.0-T.2", RulesetCatalogue.rulesetT2),
        RulesetUnderTest("5.0-J.1", RulesetCatalogue.rulesetJ1)
    ) + RulesetCatalogue.candidateRulesets.values.filter { !it.baseKitJ4 }.map { RulesetUnderTest(it.rulesetVersion, it) } + listOf(
        RulesetUnderTest("5.0-J.1@nivel3+bencaos", JourneyBalance.deriveConfig(RulesetCatalogue.rulesetJ1, journeyLevelMods), journeyLevelMods),
        // 0.6.0 Etapa 2: the local journey ruleset. The oracle predates the three Presente cards, so J.2 is compared on the J.1 cards
        // only (same numbers under J.2); the new cards are covered by "prévia = resolução" (PresentCardsDecisionsTest).
        RulesetUnderTest("5.0-J.2", RulesetCatalogue.rulesetJ2)
    )

    // 0.6.0 Etapa 5: the técnicas de Voltéria (J.2 only) also predate the oracle; they are covered by "prévia = resolução" in VolteriaCardsTest.
    private val presentCards = setOf(CardAbilityId.BIGORNA_FIRME, CardAbilityId.RUNA_DA_FISSURA, CardAbilityId.PONTE_DE_GEADA) +
        RulesetCatalogue.volteriaAbilities

    private fun cardsOf(r: RulesetUnderTest): List<CardAbilityId> = RulesetCatalogue.cardsFor(r.config).keys
        .filter { r.label != "5.0-J.2" || it !in presentCards }.sortedBy { it.name }

    /**
     * B2 (deliberate change of Etapa 1): the "no eligible card" reason of an Elo used to say "exige Bronze" when the Elo was Prata
     * (wrong for J.1 and the candidates, whose Elo Prata promotes any card below Ouro); it now follows onlyBronzeTargets. Old bug of
     * text only: the parenthetical is normalized on both sides, everything else of the reason is still compared.
     */
    private val b2Reason = Regex("""^(.* não possui cartas elegíveis na mão para promoção) \(exige Bronze(/Prata)?\)\.$""")

    private fun normalizeB2(e: CardActionEvaluation): CardActionEvaluation {
        val m = e.playInvalidReasonPt?.let { b2Reason.matchEntire(it) } ?: return e
        return e.copy(playInvalidReasonPt = "${m.groupValues[1]} (exige <B2>).")
    }

    /** Value or the exception (class + message): both sides must fail the same way. */
    private fun <T> outcome(block: () -> T): Any? = try { block() } catch (e: Exception) { "EXC ${e.javaClass.name}: ${e.message}" }

    @Test
    fun planAssistanceOracleVsProduction200StatesPerCardRankRuleset() {
        val states = linkedMapOf<String, Int>()
        val calls = sortedMapOf<String, Int>()
        val coverage = sortedMapOf<String, Int>()
        val divergences = mutableListOf<String>()
        var b2Normalized = 0

        for (r in rulesets) {
            for (ability in cardsOf(r)) {
                for (rank in CardRank.entries) {
                    var rng = DeterministicRng.create(
                        r.label.hashCode().toLong() * 131L + ability.ordinal * 2003L + rank.ordinal * 104_729L + 7L
                    )
                    for (caseIdx in 0 until CASES) {
                        val gen = Gen(rng)
                        val case = generateCase(caseIdx, gen, r, ability, rank)
                        rng = gen.snapshot
                        case.cover.forEach { coverage.merge(it, 1, Int::plus) }
                        val tag = "${r.label} ${ability.code} $rank case=$caseIdx ${case.describe()}"
                        fun compare(fn: String, oracle: Any?, prod: Any?) {
                            calls.merge(fn, 1, Int::plus)
                            if (oracle is String && oracle.startsWith("EXC ")) coverage.merge("excecao:$fn", 1, Int::plus)
                            if (oracle != prod) divergences += "$fn · $tag\n    oráculo: $oracle\n    produção: $prod"
                        }
                        val s = case.state
                        val actor = case.actor
                        val plan = case.plan

                        val evOracle = outcome { LegacyPlanAssistanceOracle.evaluateCardOptions(s, actor, plan, case.stack) }
                        val evProd = outcome { PlanAssistanceRules.evaluateCardOptions(s, actor, plan, case.stack) }
                        if (evOracle is CardActionEvaluation && evProd is CardActionEvaluation) {
                            val o = normalizeB2(evOracle)
                            val p = normalizeB2(evProd)
                            if (evOracle != evProd && o == p) b2Normalized++
                            compare("evaluateCardOptions", o, p)
                            if (evOracle.promotionTargetPreviews.any { it.fusionRiskPt != null }) coverage.merge("risco_fusao_elo", 1, Int::plus)
                            if (evOracle.playWarningPt != null) coverage.merge("aviso_jogar", 1, Int::plus)
                            if (evOracle.bridgeWarningPt != null) coverage.merge("aviso_ponte", 1, Int::plus)
                            if (evOracle.canPlay) coverage.merge("pode_jogar", 1, Int::plus)
                            if (evOracle.playInvalidReasonPt?.let { b2Reason.matches(it) } == true) coverage.merge("elo_sem_alvo", 1, Int::plus)
                            if (evOracle.moveDestinations.any { it.breaksOwnActionPt != null }) coverage.merge("mover_quebra_acao", 1, Int::plus)
                        } else {
                            compare("evaluateCardOptions", evOracle, evProd)
                        }

                        val mergeOracle = outcome { LegacyPlanAssistanceOracle.findMergeOpportunitiesInHand(s, actor, plan) }
                        compare("findMergeOpportunitiesInHand", mergeOracle,
                            outcome { PlanAssistanceRules.findMergeOpportunitiesInHand(s, actor, plan) })
                        if ((mergeOracle as? List<*>)?.isNotEmpty() == true) coverage.merge("fusao_na_mao", 1, Int::plus)

                        compare("computeNextStepGuidance",
                            outcome { LegacyPlanAssistanceOracle.computeNextStepGuidance(s, actor, plan, case.selectedId) },
                            outcome { PlanAssistanceRules.computeNextStepGuidance(s, actor, plan, case.selectedId) })

                        // Every planned paid action, plus the card under test played at a random slot with promotion targets.
                        val riskActions = plan.normalizedPaidActions().withIndex().map { it.index to it.value } + case.extraRiskAction
                        for ((slot, action) in riskActions) {
                            val before = GameEngine.stateBeforePaidSlot(s, plan, slot)
                            val riskOracle = outcome { LegacyPlanAssistanceOracle.publicRiskWarnings(s, before, actor, plan, slot, action) }
                            compare("publicRiskWarnings", riskOracle,
                                outcome { PlanAssistanceRules.publicRiskWarnings(s, before, actor, plan, slot, action) })
                            if ((riskOracle as? List<*>)?.any { it.toString().contains("antes do Elo") } == true) coverage.merge("aviso_publico_elo", 1, Int::plus)
                            if ((riskOracle as? List<*>)?.any { it.toString().contains("sinalizou Ponte") } == true) coverage.merge("aviso_publico_ponte", 1, Int::plus)
                        }
                        states.merge(r.label, 1, Int::plus)
                    }
                }
            }
        }

        println("Paridade assistência ao plano (estados por ruleset): $states; total=${states.values.sum()}")
        println("Chamadas comparadas por função: $calls; total=${calls.values.sum()}")
        println("Diferenças B2 normalizadas (texto 'exige Bronze' do Elo): $b2Normalized")
        println("Cobertura do gerador: $coverage")
        assertTrue("divergências oráculo × produção: ${divergences.size}\n" + divergences.take(8).joinToString("\n"), divergences.isEmpty())
        for (r in rulesets) assertEquals("estados de ${r.label}", cardsOf(r).size * 3 * CASES, states[r.label])
        for (key in REQUIRED_COVERAGE) assertTrue("gerador não produziu '$key' (cobertura: $coverage)", (coverage[key] ?: 0) > 0)
        assertTrue("o gerador deveria exercitar a diferença B2", b2Normalized > 0)
    }

    // ------------------------------------------------------------------ generator

    private class Gen(var snapshot: DeterministicRngSnapshot) {
        fun int(bound: Int): Int { val (v, s) = DeterministicRng.nextInt(snapshot, bound); snapshot = s; return v }
        fun chance(pct: Int): Boolean = int(100) < pct
        fun <T> pick(xs: List<T>): T = xs[int(xs.size)]
    }

    private class Case(
        val state: CombatState,
        val actor: HeroId,
        val plan: HeroTurnPlan,
        val stack: HandStack,
        val selectedId: String?,
        val extraRiskAction: Pair<Int, PlannedAction>,
        val cover: List<String>
    ) {
        fun describe(): String = "ator=$actor carta=${stack.primaryPhysicalId} plano=${plan.freeMove} ${plan.paidActions} " +
            "maos=R${state.rhen.hand.map { "${it.abilityId.code}/${it.rank}${if (it.inTransit) "/T" else ""}${if (it.inspired) "/I" else ""}" }} " +
            "I${state.ilsa.hand.map { "${it.abilityId.code}/${it.rank}${if (it.inTransit) "/T" else ""}${if (it.inspired) "/I" else ""}" }} " +
            "caidos=R${state.rhen.isFallen}/I${state.ilsa.isFallen} inimigos=${state.enemies.map { "${it.instanceId}:hp${it.hp}g${it.guard}r${it.resistanceUntilEndOfTurn}" }}"
    }

    private fun generateCase(caseIdx: Int, g: Gen, r: RulesetUnderTest, ability: CardAbilityId, rank: CardRank): Case {
        val cover = mutableListOf<String>()
        val cards = cardsOf(r)
        val owner = CollectionCatalogue.ownerOf(ability)
        val actor = owner ?: if (caseIdx % 2 == 0) HeroId.RHEN else HeroId.ILSA
        val partnerId = actor.partner()
        if (owner == null && actor == HeroId.ILSA) cover += "ponte_por_ilsa"

        var nextId = 0
        fun stack(a: CardAbilityId, rk: CardRank, holder: HeroId, inTransit: Boolean, inspired: Boolean): HandStack {
            val type = RulesetCatalogue.cardDefinition(a, r.config).cardType
            val physicalOwner = CollectionCatalogue.ownerOf(a) ?: if (g.chance(60)) holder else holder.partner()
            val members = if (inspired) 1 else rk.stars
            return HandStack(a, type, rk, (1..members).map { PhysicalCard("${holder.name.lowercase()}_${nextId++}", physicalOwner, a, type) },
                inspired = inspired, inTransit = inTransit)
        }
        fun poolFor(h: HeroId): List<CardAbilityId> = cards.filter { CollectionCatalogue.ownerOf(it).let { o -> o == h || o == null } }
        fun randomHand(h: HeroId, size: Int): MutableList<HandStack> {
            // A small subset of the pool, so equal neighbours (fusions, fusion risks) are frequent.
            val pool = poolFor(h)
            val sub = (0..g.int(3)).map { g.pick(pool) }
            return (0 until size).map {
                val rk = when (g.int(10)) { in 0..5 -> CardRank.BRONZE; in 6..8 -> CardRank.SILVER; else -> CardRank.GOLD }
                stack(g.pick(sub), rk, h, inTransit = g.chance(12), inspired = rk != CardRank.BRONZE && g.chance(12))
            }.toMutableList()
        }

        // Hands: the card under test in the actor's hand, among 0..5 others; partner with 0..6 cards.
        val actorHand = randomHand(actor, g.int(6))
        val underTest = stack(ability, rank, actor, inTransit = g.chance(12), inspired = rank != CardRank.BRONZE && g.chance(10))
        actorHand.add(g.int(actorHand.size + 1), underTest)
        if (underTest.inTransit) cover += "carta_em_transito"
        // Plan already holding another Elo (Ilsa).
        val otherElo = if (actor == HeroId.ILSA && CardAbilityId.ELO_INSPIRACAO in cards && g.chance(30)) {
            stack(CardAbilityId.ELO_INSPIRACAO, g.pick(CardRank.entries), actor, inTransit = false, inspired = false)
                .also { actorHand.add(g.int(actorHand.size + 1), it) }
        } else null
        val partnerHand = randomHand(partnerId, if (g.chance(10)) 0 else 1 + g.int(6))

        // Enemies: 1..3, some dead, sometimes none at all.
        val kinds = (0..g.int(3)).map { g.pick(listOf(EnemyKind.ECO_LOBO, EnemyKind.SENTINELA_LASCA, EnemyKind.SENTINELA_ANCESTRAL, EnemyKind.KAEL)) }
        val base = GameEngine.setupCombat("pa_c", "pa_a", seed = caseIdx.toLong() + 1L, enemiesToSpawn = kinds, config = r.config)
        val turn = 1 + g.int(6)
        val enemies = if (g.chance(8)) emptyList<EnemyCombatState>().also { cover += "sem_inimigos" } else base.enemies.map { e ->
            val hp = when (g.int(10)) { 0 -> 0; 1 -> 1; 2 -> 2 + g.int(6); else -> 5 + g.int(80) }
            e.copy(
                hp = minOf(hp, e.maxHp),
                guard = g.pick(listOf(0, 0, 4, 12, 40)),
                resistanceUntilEndOfTurn = maxOf(0, when (g.int(4)) { 0 -> turn; 1 -> turn + 1; 2 -> turn - 1; else -> 0 }),
                scorchStacks = g.int(4),
                hasShatter = g.chance(25),
                isControlledThisTurn = g.chance(10)
            )
        }
        if (enemies.isNotEmpty() && enemies.none { it.isAlive }) cover += "inimigos_todos_mortos"
        if (enemies.any { it.isAlive && it.guard > 0 }) cover += "inimigo_com_guarda"
        if (enemies.any { it.isAlive && it.resistanceUntilEndOfTurn >= turn }) cover += "inimigo_com_resistencia"
        val living = enemies.filter { it.isAlive }

        val config = r.config
        fun hero(h: HeroId, hs: HeroCombatState, hand: List<HandStack>): HeroCombatState {
            val fallen = g.chance(if (h == actor) 6 else 12)
            val ready = g.chance(15)
            return hs.copy(
                hp = if (fallen) 0 else 1 + g.int(hs.maxHp),
                guard = g.pick(listOf(0, 0, 5, 10)),
                hand = hand,
                sparks = g.int(config.sparkMeterMax + 1),
                sparksGainedThisTurn = g.int(config.sparkTurnCapPerHero + 1),
                careerSparksGained = g.int(8),
                ultimateState = if (ready) UltimateState.READY else UltimateState.INACTIVE,
                ultimateTurnsRemaining = if (ready) 1 + g.int(2) else 0,
                usedUltimateThisTurn = g.chance(8),
                hasSootCurrentTurn = g.chance(15),
                nextAttackBonusFixed = g.pick(listOf(0, 0, 4))
            )
        }
        val actorState = hero(actor, base.hero(actor), actorHand)
        val partnerState = hero(partnerId, base.hero(partnerId), partnerHand)
        if (actorState.isFallen) cover += "ator_caido"
        if (partnerState.isFallen) cover += "parceiro_caido"
        if (actorState.hasSootCurrentTurn) cover += "fuligem"
        if (actorState.ultimateState == UltimateState.READY) cover += "supremo_pronto"

        // Own plan: free move, 0..3 paid slots (this card, other cards, the other Elo, moves, Ponte, Supremo), free discard.
        val partnerIds = partnerHand.flatMap { s -> s.members.map { it.id } }
        fun promotionTargets(): ActionTarget.PromotionTargets =
            ActionTarget.PromotionTargets(if (partnerIds.isEmpty()) emptyList() else (0..g.int(3)).map { g.pick(partnerIds) }.distinct())
        fun playTarget(): ActionTarget = when (g.int(6)) {
            0, 1 -> ActionTarget.EnemyTarget(if (living.isNotEmpty()) g.pick(living).instanceId else "")
            2 -> ActionTarget.HeroTarget(actor)
            3 -> ActionTarget.HeroTarget(partnerId)
            4 -> promotionTargets()
            else -> ActionTarget.None
        }
        fun moveTarget(): MoveTarget = if (g.chance(40)) MoveTarget.ToStart else MoveTarget.AfterAnchor(g.pick(actorHand).primaryPhysicalId)
        val paid = MutableList(3) { PlannedAction.pass() }
        for (slot in 0 until 3) {
            if (!g.chance(45)) continue
            val s = if (g.chance(25)) underTest else g.pick(actorHand)
            paid[slot] = when (g.int(20)) {
                in 0..11 -> PlannedAction(ActionVerb.PLAY, s.primaryPhysicalId, playTarget())
                in 12..14 -> PlannedAction(ActionVerb.PAID_MOVE, s.primaryPhysicalId, ActionTarget.MoveDestination(moveTarget()))
                in 15..17 -> PlannedAction(ActionVerb.BRIDGE, s.primaryPhysicalId, ActionTarget.HeroTarget(partnerId))
                else -> PlannedAction(ActionVerb.ULTIMATE)
            }
            if (s === underTest) cover += "slot_com_esta_carta"
        }
        if (otherElo != null) {
            paid[g.int(3)] = PlannedAction(ActionVerb.PLAY, otherElo.primaryPhysicalId, promotionTargets())
            cover += "plano_com_outro_elo"
        }
        if (paid.all { it.verb != ActionVerb.PASS }) cover += "slots_todos_ocupados"
        val plan = HeroTurnPlan(
            heroId = actor,
            freeMove = if (g.chance(20)) PlannedAction(ActionVerb.FREE_MOVE, g.pick(actorHand).primaryPhysicalId, ActionTarget.MoveDestination(moveTarget())) else null,
            paidActions = paid,
            freeDiscardPhysicalCardId = if (g.chance(10)) g.pick(actorHand).primaryPhysicalId else null
        )
        val partnerPings = when (g.int(10)) { in 0..3 -> listOf(PingType.BRIDGE); 4 -> listOf(PingType.ATTACK, PingType.BRIDGE); 5 -> listOf(PingType.FREEZE); else -> emptyList() }
        if (PingType.BRIDGE in partnerPings) cover += "parceiro_sinalizou_ponte"
        val partnerPlan = HeroTurnPlan(heroId = partnerId, pings = partnerPings)

        val state = base.copy(
            turnNumber = turn,
            initiative = g.pick(HeroId.entries),
            enemies = enemies,
            modifiers = r.journeyModifiers,
            eloResolvedThisTurn = g.chance(10),
            bridgeBonusDamageFixed = g.pick(listOf(0, 0, 4))
        ).updateHero(actor) { actorState }.updateHero(partnerId) { partnerState }
            .updatePlan(actor) { plan }.updatePlan(partnerId) { partnerPlan }
        check(RulesetCatalogue.configFor(state) == r.config) { "config do estado difere de ${r.label}" }

        val extra = g.int(3) to PlannedAction(ActionVerb.PLAY, underTest.primaryPhysicalId, promotionTargets())
        val selected = when (g.int(10)) { in 0..2 -> underTest.primaryPhysicalId; 3 -> "carta_inexistente"; else -> null }
        return Case(state, actor, plan, underTest, selected, extra, cover)
    }

    private companion object {
        const val CASES = 200
        val REQUIRED_COVERAGE = listOf(
            "ponte_por_ilsa", "carta_em_transito", "plano_com_outro_elo", "sem_inimigos", "inimigos_todos_mortos", "inimigo_com_guarda",
            "inimigo_com_resistencia", "ator_caido", "parceiro_caido", "fuligem", "supremo_pronto", "slot_com_esta_carta",
            "slots_todos_ocupados", "parceiro_sinalizou_ponte",
            // outcomes actually reached (oracle side)
            "risco_fusao_elo", "aviso_jogar", "pode_jogar", "elo_sem_alvo", "mover_quebra_acao", "fusao_na_mao",
            "aviso_publico_elo", "aviso_publico_ponte"
        )
    }
}
