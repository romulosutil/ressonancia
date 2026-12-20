package br.com.ressonancia.core.rules.effects

import br.com.ressonancia.core.content.CollectionCatalogue
import br.com.ressonancia.core.content.JourneyBalance
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.playtest.GoldenDigestFiles
import br.com.ressonancia.core.rules.DeterministicRng
import br.com.ressonancia.core.rules.GameEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Parity of the 0.6.0 interpreter ([GameEngine.resolveCardPlayEffect] = [LegacyCardCompiler] + [EffectInterpreter]) against a
 * literal copy of the pre-refactor code ([LegacyCardPlayOracle]): 1000 generated states per (ruleset × card × rank), each compared on
 * the resulting state AND the emitted events. The generator draws every input independently (perk triggers, follow-up flags, missing
 * modifiers, wrong-type targets, Elo already resolved, the Ponte played by either hero, boss/elite enemies), so no two inputs are
 * correlated by construction.
 */
class EffectInterpreterParityTest {

    /** A ruleset under test. [journeyModifiers]: the modifiers a journey fight of this derived config carries (null = not a journey level). */
    private data class RulesetUnderTest(val label: String, val config: RulesetConfig, val journeyModifiers: CombatModifiers? = null)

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
    ) + RulesetCatalogue.candidateRulesets.values
        // J.4 (abaixo) e a candidata 5.0-J.5, que tem exatamente as cartas do J.4 (DuoBreakJourneyTest), ficam fora desta lista e do golden.
        .filter { !it.baseKitJ4 }
        .map { RulesetUnderTest(it.rulesetVersion, it) } + listOf(
        // A journey fight as the app builds it: J.1 derived for level 3 with blessings (Elo Bronze +2, Estilhaçar 60%...).
        RulesetUnderTest("5.0-J.1@nivel3+bencaos", JourneyBalance.deriveConfig(RulesetCatalogue.rulesetJ1, journeyLevelMods), journeyLevelMods),
        RulesetUnderTest("5.0-J.2", RulesetCatalogue.rulesetJ2),
        // 0.7.0: J.4 vai sempre por último para manter card-ops-5.0.txt estritamente aditivo.
        RulesetUnderTest("5.0-J.4", RulesetCatalogue.rulesetJ4)
    )

    private val parityRulesets = rulesets.filter { it.label != "5.0-J.2" && it.label != "5.0-J.4" }

    /** Cards each ruleset lists (journey-only cards appear only in J.1), stable order. */
    private fun cardsOf(r: RulesetUnderTest): List<CardAbilityId> = RulesetCatalogue.cardsFor(r.config).keys.sortedBy { it.name }

    @Test
    fun effectInterpreterDoesNotCiteCardAbilityIdWithDot() {
        val candidates = listOf(
            File("src/main/kotlin/br/com/ressonancia/core/rules/effects/EffectInterpreter.kt"),
            File("core/src/main/kotlin/br/com/ressonancia/core/rules/effects/EffectInterpreter.kt"),
            File("android/core/src/main/kotlin/br/com/ressonancia/core/rules/effects/EffectInterpreter.kt")
        )
        val file = candidates.firstOrNull { it.exists() }
            ?: error("EffectInterpreter.kt source file not found")
        val source = file.readText()
        assertFalse(
            "EffectInterpreter.kt must not cite 'CardAbilityId.' anywhere in source",
            source.contains("CardAbilityId.")
        )
    }

    /** Golden of the compiled ops per (ruleset × card × rank). Missing golden fails; CARD_OPS_WRITE=1 rewrites it on purpose. */
    @Test
    fun cardOpsGoldenDigestMatchesAcrossRulesets() {
        val lines = mutableListOf<String>()
        for (r in rulesets) {
            for (ability in cardsOf(r)) {
                val cardDef = RulesetCatalogue.cardDefinition(ability, r.config)
                for (rank in CardRank.entries) {
                    val ops = LegacyCardCompiler.compile(cardDef, rank, r.config)
                    lines += "${r.label} ${ability.code} ${rank.name}: ${ops.joinToString(", ")}"
                }
            }
        }
        GoldenDigestFiles.checkOrWrite("card-ops-5.0.txt", lines, "CARD_OPS_WRITE")
    }

    /**
     * The compiler runs over every card × rank × ruleset (candidates and J.2 included) without tripping validateNoIgnoredFields: no
     * non-zero spec field is silently ignored by its branch (the refusals themselves are in [CompilerSpecFieldsTest]).
     */
    @Test
    fun compilerConsumesAllSpecFieldsAcrossAllCardsRanksRulesets() {
        var count = 0
        for (r in rulesets) {
            for (ability in cardsOf(r)) {
                val cardDef = RulesetCatalogue.cardDefinition(ability, r.config)
                for (rank in CardRank.entries) {
                    val ops = LegacyCardCompiler.compile(cardDef, rank, r.config)
                    assertTrue("ops não vazias para ${r.label} ${ability.code} $rank", ops.isNotEmpty())
                    count++
                }
            }
        }
        assertTrue("Compilador executado sobre todas as cartas e rulesets", count > 0)
    }

    /** The exile marker is emitted for every card type, exactly when the rank spec asks for it (not only by the Elo branch). */
    @Test
    fun exileOpIffSpecExilesForEveryCardRankRuleset() {
        var checked = 0
        for (config in RulesetCatalogue.supportedRulesets.values + RulesetCatalogue.candidateRulesets.values) {
            for ((ability, cardDef) in RulesetCatalogue.cardsFor(config)) {
                for (rank in CardRank.entries) {
                    val ops = LegacyCardCompiler.compile(cardDef, rank, config)
                    assertEquals("${config.rulesetVersion} ${ability.code} $rank: $ops",
                        cardDef.spec(rank).exilesEntireStackOnPlay, ops.any { it is EffectOp.ExileStackOnPlay })
                    checked++
                }
            }
        }
        assertTrue("nenhuma carta verificada", checked > 0)
    }

    /** Comparisons per ruleset: cards × 3 ranks × 1000. Pinned so a card silently leaving a ruleset is noticed. */
    private val expectedComparisons = mapOf(
        "5.0-T.1" to 24_000,
        "5.0-T.2" to 24_000,
        "5.0-J.1" to 39_000,
        "5.0-T.3-cand" to 24_000,
        "5.0-T.3-cand2" to 24_000,
        "5.0-T.3-cand3" to 24_000,
        "5.0-T.3-cand4" to 24_000,
        "5.0-J.1@nivel3+bencaos" to 39_000
    )

    @Test
    fun parityOracleVsInterpreter1000StatesPerCardRankRuleset() {
        val counts = linkedMapOf<String, Int>()
        val coverage = sortedMapOf<String, Int>()
        val divergences = mutableListOf<String>()

        for (r in parityRulesets) {
            for (ability in cardsOf(r)) {
                val cardDef = RulesetCatalogue.cardDefinition(ability, r.config)
                for (rank in CardRank.entries) {
                    val rankSpec = cardDef.spec(rank)
                    var rng = DeterministicRng.create(
                        r.label.hashCode().toLong() * 31L + ability.ordinal * 1009L + rank.ordinal * 7919L + 42L
                    )
                    for (caseIdx in 0 until CASES) {
                        val gen = Gen(rng)
                        val case = generateCase(caseIdx, gen, r, ability, cardDef.cardType, rank)
                        rng = gen.snapshot
                        case.cover.forEach { coverage.merge(it, 1, Int::plus) }

                        val oracleEvents = mutableListOf<CombatDomainEvent>()
                        val newEvents = mutableListOf<CombatDomainEvent>()
                        val oracleNext = LegacyCardPlayOracle.resolveCardPlayEffect(
                            state = case.state, heroId = case.actor, slotLabel = case.slotLabel, originId = case.playedStack.primaryPhysicalId,
                            originHandIndex = case.handIndex, playedStack = case.playedStack, cardDef = cardDef, rankSpec = rankSpec,
                            target = case.target, eventsOut = oracleEvents, config = r.config
                        )
                        // Production path: compile (as GameEngine.playCard does) + interpret.
                        val newNext = GameEngine.resolveCardPlayEffect(
                            state = case.state, heroId = case.actor, slotLabel = case.slotLabel, originId = case.playedStack.primaryPhysicalId,
                            originHandIndex = case.handIndex, playedStack = case.playedStack, cardDef = cardDef,
                            ops = LegacyCardCompiler.compile(cardDef, case.playedStack.rank),
                            target = case.target, eventsOut = newEvents, config = r.config
                        )
                        if (oracleNext != newNext || oracleEvents != newEvents) {
                            divergences += "${r.label} ${ability.code} $rank case=$caseIdx ${case.describe()}\n" +
                                "    estado igual=${oracleNext == newNext} eventos iguais=${oracleEvents == newEvents}\n" +
                                "    oráculo: ${oracleEvents.joinToString(" | ")}\n    novo:    ${newEvents.joinToString(" | ")}"
                        }
                        oracleEvents.map { "ev:" + it.javaClass.simpleName }.distinct().forEach { coverage.merge(it, 1, Int::plus) }
                        if (oracleNext.phase != case.state.phase) coverage.merge("fase_mudou", 1, Int::plus)
                        counts.merge(r.label, 1, Int::plus)
                    }
                }
            }
        }

        println("Paridade oráculo × intérprete (comparações por ruleset): $counts; total=${counts.values.sum()}")
        println("Cobertura do gerador: $coverage")
        assertTrue("divergências oráculo × intérprete: ${divergences.size}\n" + divergences.take(8).joinToString("\n"), divergences.isEmpty())

        assertEquals(expectedComparisons, counts)
        for (r in parityRulesets) assertEquals("comparações de ${r.label}", cardsOf(r).size * 3 * CASES, counts[r.label])

        // The generator really produces the de-correlated inputs the review asked for (overall, across rulesets).
        for (key in REQUIRED_COVERAGE) assertTrue("gerador não produziu '$key' (cobertura: $coverage)", (coverage[key] ?: 0) > 0)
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
        val playedStack: HandStack,
        val target: ActionTarget,
        val slotLabel: String,
        val handIndex: Int,
        val cover: List<String>,
        val notes: List<String>
    ) {
        fun describe(): String = "ator=$actor alvo=$target notas=$notes mods=${state.modifiers} gatilhos=${state.perkTriggers} " +
            "elo=${state.eloResolvedThisTurn} inimigos=${state.enemies.map { "${it.instanceId}/${it.kind}:hp${it.hp}g${it.guard}r${it.resistanceUntilEndOfTurn}f${it.followupArmed}" }}"
    }

    private fun generateCase(caseIdx: Int, g: Gen, r: RulesetUnderTest, ability: CardAbilityId, cardType: CardType, rank: CardRank): Case {
        val cover = mutableListOf<String>()
        val notes = mutableListOf<String>()

        // Executor: the owner; a card with no owner (Ponte) alternates RHEN/ILSA, and its physical card may belong to either hero.
        val owner = CollectionCatalogue.ownerOf(ability)
        val actor = owner ?: if (caseIdx % 2 == 0) HeroId.RHEN else HeroId.ILSA
        val partnerId = actor.partner()
        if (owner == null && actor == HeroId.ILSA) cover += "ponte_por_ilsa"
        val physicalOwner = owner ?: if (g.chance(50)) actor else partnerId
        val memberCount = 1 + g.int(3)
        val playedStack = HandStack(
            abilityId = ability, cardType = cardType, rank = rank,
            members = (1..memberCount).map { PhysicalCard("${physicalOwner.name.lowercase()}_play_$it", physicalOwner, ability, cardType) }
        )

        // Enemies: 1..3 of any kind (Kael and the Sentinela Ancestral are boss/elite).
        val kinds = (0..g.int(3)).map { g.pick(listOf(EnemyKind.ECO_LOBO, EnemyKind.SENTINELA_LASCA, EnemyKind.SENTINELA_ANCESTRAL, EnemyKind.KAEL)) }
        val base = GameEngine.setupCombat("par_c", "par_a", seed = caseIdx.toLong() + 1L, enemiesToSpawn = kinds, config = r.config)
        if (kinds.any { it.isBossOrElite }) cover += "chefe_ou_elite"
        val turn = 1 + g.int(6)
        val enemies = base.enemies.map { e ->
            val hp = when (g.int(10)) { 0 -> 0; 1 -> 1; 2 -> 2 + g.int(6); else -> 5 + g.int(80) }
            val resistance = when (g.int(4)) { 0 -> turn; 1 -> turn + 1; 2 -> turn - 1; else -> 0 }
            val frozen = g.chance(15)
            e.copy(
                hp = minOf(hp, e.maxHp),
                guard = g.pick(listOf(0, 0, 4, 12, 40)),
                resistanceUntilEndOfTurn = maxOf(0, resistance),
                scorchStacks = g.int(4),
                scorchTurnsRemaining = g.int(3),
                hasShatter = g.chance(25),
                isControlledThisTurn = frozen,
                controlIsFreeze = frozen && g.chance(50),
                charge = if (e.kind.isBossOrElite) g.int(4) else 0,
                followupArmed = g.chance(20)
            )
        }
        val armedCount = enemies.count { it.followupArmed }
        if (armedCount in 1 until enemies.size) cover += "followup_em_parte_dos_inimigos"

        // Heroes.
        val actorHand = listOf(
            HandStack(CardAbilityId.CORTE_SOLAR, CardType.ATTACK, CardRank.BRONZE, listOf(PhysicalCard("a_bronze_1", actor, CardAbilityId.CORTE_SOLAR, CardType.ATTACK)))
        )
        val partnerHand = listOf(
            HandStack(CardAbilityId.CORTE_SOLAR, CardType.ATTACK, CardRank.BRONZE, listOf(PhysicalCard("p_bronze_1", partnerId, CardAbilityId.CORTE_SOLAR, CardType.ATTACK))),
            HandStack(CardAbilityId.CORTE_SOLAR, CardType.ATTACK, CardRank.BRONZE, listOf(PhysicalCard("p_bronze_transit", partnerId, CardAbilityId.CORTE_SOLAR, CardType.ATTACK)), inTransit = true),
            HandStack(CardAbilityId.IMPACTO_ALVORECER, CardType.ATTACK, CardRank.SILVER, listOf(PhysicalCard("p_silver_1", partnerId, CardAbilityId.IMPACTO_ALVORECER, CardType.ATTACK))),
            HandStack(CardAbilityId.INVESTIDA_RUBRA, CardType.ATTACK, CardRank.GOLD, listOf(PhysicalCard("p_gold_1", partnerId, CardAbilityId.INVESTIDA_RUBRA, CardType.ATTACK)))
        ).let { hand -> if (g.chance(15)) emptyList<HandStack>().also { notes += "mao_parceiro_vazia" } else hand }

        fun hero(h: HeroId, hs: HeroCombatState): HeroCombatState {
            val fallen = g.chance(if (h == actor) 5 else 8)
            return hs.copy(
                hp = if (fallen) 0 else 1 + g.int(hs.maxHp),
                guard = g.pick(listOf(0, 0, 5, 10)),
                hasProvoke = g.chance(15),
                postureDamageReductionPct = g.pick(listOf(0, 0, 30)),
                postureCounterAttack = g.pick(listOf(0, 0, 6)),
                postureDebuffImmunity = g.chance(15),
                veilReflection = g.pick(listOf(0, 0, 4)),
                veilDebuffProtection = g.chance(15),
                nextAttackBonusFixed = g.pick(listOf(0, 0, 0, 4, 6, 8)),
                weakenAmount = g.pick(listOf(0, 0, 2)),
                hand = when (h) { partnerId -> partnerHand; else -> actorHand }
            )
        }
        val rhen = hero(HeroId.RHEN, base.rhen)
        val ilsa = hero(HeroId.ILSA, base.ilsa)
        if (rhen.nextAttackBonusFixed > 0) cover += "bonus_fixo_rhen"
        if (ilsa.nextAttackBonusFixed > 0) cover += "bonus_fixo_ilsa"

        // Modifiers: null in part of the cases (the real case of T.1/T.2/candidates), each trigger drawn independently.
        val isJourneyRuleset = r.config.collectibleAbilities.isNotEmpty()
        val nullPct = when { r.journeyModifiers != null -> 10; isJourneyRuleset -> 25; else -> 60 }
        val modifiers: CombatModifiers? = if (g.chance(nullPct)) null else {
            val m0 = r.journeyModifiers ?: CombatModifiers(level = 1 + g.int(5))
            m0.copy(
                freezeFollowupPct = g.pick(listOf(0, JourneyBalance.PERK_FREEZE_FOLLOWUP_PCT, 25)),
                grudgeNextAttackPct = g.pick(listOf(0, JourneyBalance.PERK_GRUDGE_NEXT_ATTACK_PCT)),
                frozenTargetIlsaPct = g.pick(listOf(0, JourneyBalance.PERK_FROZEN_TARGET_ILSA_PCT)),
                frozenTargetIlsaLingerTurns = g.int(3),
                secondHitSameTargetPct = g.pick(listOf(0, JourneyBalance.PERK_SECOND_HIT_SAME_TARGET_PCT)),
                rhenDamagePct = g.pick(listOf(0, 0, 10)),
                ilsaDamagePct = g.pick(listOf(0, 0, 10)),
                announcePerks = g.chance(50),
                lastStand = g.chance(20)
            )
        }
        if (modifiers == null) cover += "modifiers_null"

        // Perk triggers, independent of the modifiers (armed with pct 0, pct > 0 disarmed, ...).
        val living = enemies.filter { it.isAlive }
        val perkTriggers = PerkTriggerState(
            grudgeArmed = g.chance(40),
            hitsTurn = if (g.chance(70)) turn else turn - 1,
            firstHitterByEnemy = enemies.filter { g.chance(30) }.associate { it.instanceId to g.pick(HeroId.entries) },
            secondHitPaid = enemies.filter { g.chance(15) }.map { it.instanceId }.toSet(),
            frostUntilTurnByEnemy = enemies.filter { g.chance(20) }.associate { it.instanceId to turn - 1 + g.int(3) }
        )
        val grudgePct = modifiers?.grudgeNextAttackPct ?: 0
        if (perkTriggers.grudgeArmed && grudgePct == 0) cover += "rancor_armado_pct0"
        if (!perkTriggers.grudgeArmed && grudgePct > 0) cover += "rancor_pct_desarmado"
        if (perkTriggers.grudgeArmed && grudgePct > 0) cover += "rancor_armado_pct"

        val eloResolved = g.chance(15)
        if (eloResolved) cover += "elo_ja_resolvido"

        val state = base.copy(
            turnNumber = turn,
            rhen = rhen,
            ilsa = ilsa,
            enemies = enemies,
            modifiers = modifiers,
            perkTriggers = perkTriggers,
            eloResolvedThisTurn = eloResolved,
            bridgeBonusDamageFixed = g.pick(listOf(0, 0, 4))
        )

        // Target: mostly the right type for the card, sometimes a wrong type.
        fun enemyTarget(): ActionTarget.EnemyTarget = when (g.int(6)) {
            0 -> ActionTarget.EnemyTarget(enemies.first().instanceId)
            1 -> ActionTarget.EnemyTarget(enemies.last().instanceId)
            2 -> ActionTarget.EnemyTarget(if (living.isNotEmpty()) g.pick(living).instanceId else enemies.first().instanceId)
            3 -> ActionTarget.EnemyTarget("nonexistent_enemy")
            4 -> ActionTarget.EnemyTarget("")
            else -> ActionTarget.EnemyTarget(g.pick(enemies).instanceId)
        }
        fun wrongType(): ActionTarget = when (g.int(5)) {
            0 -> ActionTarget.None
            1 -> ActionTarget.HeroTarget(actor)
            2 -> ActionTarget.HeroTarget(partnerId)
            3 -> enemyTarget()
            else -> ActionTarget.PromotionTargets(listOf("p_bronze_1"))
        }
        val target: ActionTarget = when (ability) {
            CardAbilityId.POSTURA_LEAO -> if (g.chance(70)) ActionTarget.HeroTarget(actor) else wrongType().also { notes += "alvo_tipo_errado" }
            CardAbilityId.VEU_ESPELHADO -> when (g.int(10)) {
                in 0..3 -> ActionTarget.HeroTarget(actor)
                in 4..7 -> ActionTarget.HeroTarget(partnerId)
                8 -> enemyTarget().also { notes += "alvo_tipo_errado"; cover += "veu_ou_elo_com_inimigo" }
                else -> ActionTarget.None.also { notes += "alvo_tipo_errado" }
            }
            CardAbilityId.ELO_INSPIRACAO -> when {
                g.chance(15) -> (if (g.chance(50)) enemyTarget() else ActionTarget.None).also { notes += "alvo_tipo_errado"; cover += "veu_ou_elo_com_inimigo" }
                rank == CardRank.BRONZE -> if (g.chance(80)) ActionTarget.HeroTarget(partnerId) else ActionTarget.HeroTarget(actor)
                else -> ActionTarget.PromotionTargets(
                    when (g.int(10)) {
                        0 -> emptyList()
                        1 -> listOf("absent_card_id")
                        2 -> listOf("p_bronze_transit")
                        3 -> listOf("p_gold_1")
                        4 -> listOf("p_silver_1")
                        5 -> listOf("p_bronze_1", "p_bronze_1").also { cover += "elo_alvo_duplicado" }
                        6 -> listOf("p_bronze_1", "p_silver_1", "p_gold_1", "p_extra")
                        7 -> listOf("a_bronze_1")
                        8 -> listOf("p_silver_1", "p_bronze_1")
                        else -> listOf("p_bronze_1")
                    }
                )
            }
            else -> if (g.chance(85)) enemyTarget() else wrongType().also { notes += "alvo_tipo_errado"; if (it is ActionTarget.HeroTarget) cover += "ataque_com_heroi" }
        }

        val explicit = (target as? ActionTarget.EnemyTarget)?.let { t -> enemies.firstOrNull { it.instanceId == t.enemyInstanceId } }
        if ((modifiers?.freezeFollowupPct ?: 0) > 0 && explicit != null && explicit.isAlive && explicit.resistanceUntilEndOfTurn < turn)
            cover += "gelo_brasa_alvo_valido_sem_resistencia"
        if (explicit != null && explicit.kind.isBossOrElite) cover += "alvo_chefe_ou_elite"

        return Case(state, actor, playedStack, target, slotLabel = g.pick(listOf("1", "2")), handIndex = g.int(4), cover = cover, notes = notes)
    }

    private companion object {
        const val CASES = 1000
        val REQUIRED_COVERAGE = listOf(
            "ponte_por_ilsa", "chefe_ou_elite", "alvo_chefe_ou_elite", "followup_em_parte_dos_inimigos", "bonus_fixo_rhen", "bonus_fixo_ilsa",
            "modifiers_null", "rancor_armado_pct0", "rancor_pct_desarmado", "rancor_armado_pct", "elo_ja_resolvido",
            "veu_ou_elo_com_inimigo", "ataque_com_heroi", "elo_alvo_duplicado", "gelo_brasa_alvo_valido_sem_resistencia",
            // outcomes actually reached (events emitted by the oracle)
            "ev:PerkTriggered", "ev:ActionFailed", "ev:CardPromoted", "ev:PromotionInvalid", "ev:StatusAppliedToEnemy",
            "ev:GuardRemovedBeforeHit", "ev:EnemyDefeated", "fase_mudou"
        )
    }
}
