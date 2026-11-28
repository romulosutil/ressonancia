package br.com.ressonancia.core.rules.effects

import br.com.ressonancia.core.content.CardDefinition
import br.com.ressonancia.core.content.CardRankSpec
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.GameEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/**
 * 0.6.0 Etapa 2, passo 1 (itens 2, 3 e 8): o compilador recusa campo do spec que ele não consome, nunca emite Damage(0), e o intérprete
 * recusa Damage com amount <= 0. Specs sintéticas, um campo por vez (nenhuma carta real do catálogo é usada aqui).
 */
class CompilerSpecFieldsTest {

    private fun spec(
        baseDamage: Int = 0,
        hitsAllEnemies: Boolean = false,
        removesGuardBeforeHit: Boolean = false,
        secondaryEnemyDamage: Int = 0,
        appliesStun: Boolean = false,
        appliesShatter: Boolean = false,
        allyGuardGain: Int = 0,
        allHeroesGuardGain: Int = 0,
        veilReflectionAmount: Int = 0,
        appliesVeilDebuffProtection: Boolean = false,
        postureDamageReductionPct: Int = 0,
        rhenNextAttackBonusFixed: Int = 0,
        promotionMaxTargets: Int = 0,
        promotionOnlyBronzeTargets: Boolean = false
    ) = CardRankSpec(
        rank = CardRank.BRONZE,
        baseDamage = baseDamage,
        hitsAllEnemies = hitsAllEnemies,
        removesGuardBeforeHit = removesGuardBeforeHit,
        secondaryEnemyDamage = secondaryEnemyDamage,
        appliesStun = appliesStun,
        appliesShatter = appliesShatter,
        allyGuardGain = allyGuardGain,
        allHeroesGuardGain = allHeroesGuardGain,
        veilReflectionAmount = veilReflectionAmount,
        appliesVeilDebuffProtection = appliesVeilDebuffProtection,
        postureDamageReductionPct = postureDamageReductionPct,
        rhenNextAttackBonusFixed = rhenNextAttackBonusFixed,
        promotionMaxTargets = promotionMaxTargets,
        promotionOnlyBronzeTargets = promotionOnlyBronzeTargets,
        effectTextPt = "Carta sintética.",
        targetSummaryPt = "1 ação"
    )

    private fun card(type: CardType, s: CardRankSpec) = CardDefinition(
        abilityId = CardAbilityId.CORTE_SOLAR,
        namePt = "Carta Sintética",
        cardType = type,
        flavorTextPt = "",
        ranks = mapOf(CardRank.BRONZE to s),
        allyGuardTarget = if (type == CardType.GUARD) HeroTargetSpec.CHOSEN_HERO else HeroTargetSpec.PARTNER
    )

    private fun expectRefused(field: String, type: CardType, s: CardRankSpec) {
        try {
            val ops = LegacyCardCompiler.compile(card(type, s), CardRank.BRONZE)
            fail("$type com $field deveria ser recusado, compilou: $ops")
        } catch (e: IllegalArgumentException) {
            assertTrue("a mensagem deve citar o campo $field: ${e.message}", e.message.orEmpty().contains(field))
        }
    }

    @Test
    fun everyIgnoredFieldIsRefusedWithItsName() {
        // Véu Ouro (proteção da dupla): sem alvo escolhido, Guarda/reflexo de um herói seriam descartados.
        expectRefused("allyGuardGain", CardType.GUARD, spec(allHeroesGuardGain = 6, appliesVeilDebuffProtection = true, allyGuardGain = 4))
        expectRefused("veilReflectionAmount", CardType.GUARD, spec(allHeroesGuardGain = 6, appliesVeilDebuffProtection = true, veilReflectionAmount = 3))
        // Campos que só modificam um golpe, sem baseDamage.
        expectRefused("removesGuardBeforeHit", CardType.ATTACK, spec(removesGuardBeforeHit = true, appliesShatter = true))
        expectRefused("removesGuardBeforeHit", CardType.CONTROL, spec(removesGuardBeforeHit = true, appliesStun = true))
        expectRefused("secondaryEnemyDamage", CardType.ATTACK, spec(secondaryEnemyDamage = 4, appliesStun = true))
        expectRefused("hitsAllEnemies", CardType.ATTACK, spec(hitsAllEnemies = true))
        // promotionOnlyBronzeTargets sem promoção, ou num tipo que não promove.
        expectRefused("promotionOnlyBronzeTargets", CardType.INSPIRATION, spec(promotionOnlyBronzeTargets = true, rhenNextAttackBonusFixed = 4))
        expectRefused("promotionOnlyBronzeTargets", CardType.POSTURE, spec(postureDamageReductionPct = 20, promotionOnlyBronzeTargets = true))
        expectRefused("promotionOnlyBronzeTargets", CardType.GUARD, spec(baseDamage = 6, allyGuardGain = 4, promotionOnlyBronzeTargets = true))
        expectRefused("promotionOnlyBronzeTargets", CardType.GUARD, spec(allyGuardGain = 4, promotionOnlyBronzeTargets = true))
        expectRefused("promotionOnlyBronzeTargets", CardType.ATTACK, spec(baseDamage = 6, promotionOnlyBronzeTargets = true))
        expectRefused("promotionOnlyBronzeTargets", CardType.BRIDGE, spec(baseDamage = 6, promotionOnlyBronzeTargets = true))
    }

    @Test
    fun theSameFieldsCompileWhereTheyAreConsumed() {
        val removes = LegacyCardCompiler.compile(card(CardType.ATTACK, spec(baseDamage = 8, removesGuardBeforeHit = true)), CardRank.BRONZE)
        assertTrue(removes.filterIsInstance<EffectOp.Damage>().single().removesGuardBeforeHit)
        val splash = LegacyCardCompiler.compile(card(CardType.ATTACK, spec(baseDamage = 8, secondaryEnemyDamage = 4)), CardRank.BRONZE)
        assertEquals(4, splash.filterIsInstance<EffectOp.SplashOthers>().single().amount)
        val all = LegacyCardCompiler.compile(card(CardType.ATTACK, spec(baseDamage = 8, hitsAllEnemies = true)), CardRank.BRONZE)
        assertEquals(EnemyTargetSpec.ALL_ENEMIES, all.filterIsInstance<EffectOp.Damage>().single().target)
        val promote = LegacyCardCompiler.compile(card(CardType.INSPIRATION, spec(promotionMaxTargets = 1, promotionOnlyBronzeTargets = true)), CardRank.BRONZE)
        assertTrue(promote.filterIsInstance<EffectOp.Promote>().single().onlyBronzeTargets)
    }

    /** Proteção da dupla: cada op sai do seu campo (DebuffShield só com appliesVeilDebuffProtection, GainGuard só com Guarda > 0). */
    @Test
    fun pairProtectionOpsComeFromTheirOwnFields() {
        val guardOnly = LegacyCardCompiler.compile(card(CardType.GUARD, spec(allHeroesGuardGain = 6)), CardRank.BRONZE)
        assertEquals(6, guardOnly.filterIsInstance<EffectOp.GainGuard>().single().amount)
        assertTrue("sem DebuffShield sem appliesVeilDebuffProtection: $guardOnly", guardOnly.none { it is EffectOp.DebuffShield })
        // O rótulo da Guarda usa o rank (não "(Ouro)" fixo).
        assertEquals("Carta Sintética (Bronze)", guardOnly.filterIsInstance<EffectOp.GainGuard>().single().sourceLabelOverride)
        val shieldOnly = LegacyCardCompiler.compile(card(CardType.GUARD, spec(appliesVeilDebuffProtection = true)), CardRank.BRONZE)
        assertTrue(shieldOnly.any { it is EffectOp.DebuffShield })
        assertTrue("sem GainGuard(0): $shieldOnly", shieldOnly.none { it is EffectOp.GainGuard })
    }

    /** Nenhuma carta de nenhum ruleset (candidatos incluídos) compila Damage com amount <= 0. */
    @Test
    fun noRulesetCompilesADamageOfZero() {
        var checked = 0
        for (config in RulesetCatalogue.supportedRulesets.values + RulesetCatalogue.candidateRulesets.values) {
            for ((ability, def) in RulesetCatalogue.cardsFor(config)) for (rank in CardRank.entries) {
                val ops = LegacyCardCompiler.compile(def, rank, config)
                assertTrue("${config.rulesetVersion} ${ability.code} $rank: $ops", ops.filterIsInstance<EffectOp.Damage>().all { it.amount > 0 })
                assertTrue("${config.rulesetVersion} ${ability.code} $rank: $ops", ops.filterIsInstance<EffectOp.MultiHit>().all { it.hits >= 2 && it.perHit > 0 })
                checked++
            }
        }
        assertTrue(checked > 0)
    }

    private fun combat(): CombatState = GameEngine.setupCombat(
        combatId = "fields", attemptId = "a1", seed = 7L, enemiesToSpawn = listOf(EnemyKind.SENTINELA_LASCA),
        config = RulesetCatalogue.rulesetJ2
    )

    private fun run(state: CombatState, actor: HeroId, target: ActionTarget, ops: List<EffectOp>, events: MutableList<CombatDomainEvent>) =
        EffectInterpreter.interpret(
            state = state, heroId = actor, cardType = CardType.GUARD, slotLabel = "1", originId = "x_1", target = target,
            cardNamePt = "Carta Sintética", rank = CardRank.BRONZE, playMotion = CardMotion(listOf("x_1"), CardMotionEndpoint(CardMotionZone.HAND, actor, handIndex = 0),
                CardMotionEndpoint(CardMotionZone.DISCARD_PILE, actor)), abilityId = null, ops = ops,
            eventsOut = events, config = RulesetCatalogue.rulesetJ2
        )

    @Test
    fun interpreterRefusesADamageOfZero() {
        val state = combat()
        for (amount in listOf(0, -3)) {
            try {
                run(state, HeroId.RHEN, ActionTarget.EnemyTarget(state.enemies.first().instanceId), listOf(EffectOp.Damage(amount)), mutableListOf())
                fail("Damage($amount) deveria ser recusado")
            } catch (e: IllegalArgumentException) {
                assertTrue(e.message.orEmpty().contains("Damage($amount)"))
            }
        }
    }

    /** resolveHeroTargets: ALL_STANDING_HEROES deixa os Caídos de fora; RequireHeroStanding(ALL) só falha sem ninguém de pé. */
    @Test
    fun heroTargetsResolveOnceAndAllStandingSkipsTheFallen() {
        val base = combat()
        val rhenDown = base.copy(rhen = base.rhen.copy(hp = 0))
        assertEquals(listOf(HeroId.RHEN, HeroId.ILSA), EffectInterpreter.resolveHeroTargets(HeroTargetSpec.ALL_STANDING_HEROES, HeroId.RHEN, null, base))
        assertEquals(listOf(HeroId.ILSA), EffectInterpreter.resolveHeroTargets(HeroTargetSpec.ALL_STANDING_HEROES, HeroId.RHEN, null, rhenDown))
        // CHOSEN_HERO sem HeroTarget: regra explícita, vai para quem jogou.
        assertEquals(listOf(HeroId.ILSA), EffectInterpreter.resolveHeroTargets(HeroTargetSpec.CHOSEN_HERO, HeroId.ILSA, ActionTarget.EnemyTarget("e"), base))
        assertEquals(listOf(HeroId.RHEN), EffectInterpreter.resolveHeroTargets(HeroTargetSpec.CHOSEN_HERO, HeroId.ILSA, ActionTarget.HeroTarget(HeroId.RHEN), base))

        val ops = listOf(EffectOp.RequireHeroStanding(HeroTargetSpec.ALL_STANDING_HEROES), EffectOp.GainGuard(5, HeroTargetSpec.ALL_STANDING_HEROES))
        val events = mutableListOf<CombatDomainEvent>()
        val after = run(rhenDown, HeroId.ILSA, ActionTarget.HeroTarget(HeroId.ILSA), ops, events)
        assertTrue("Rhen Caído não impede quem está de pé: $events", events.none { it is CombatDomainEvent.ActionFailed })
        assertEquals(5, after.ilsa.guard)
        assertEquals(listOf(HeroId.ILSA), events.filterIsInstance<CombatDomainEvent.GuardGainedByHero>().map { it.heroId })

        val bothDown = rhenDown.copy(ilsa = rhenDown.ilsa.copy(hp = 0))
        val failed = mutableListOf<CombatDomainEvent>()
        run(bothDown, HeroId.ILSA, ActionTarget.HeroTarget(HeroId.ILSA), ops, failed)
        assertTrue(failed.single() is CombatDomainEvent.ActionFailed)
    }

    /** Ops de limite e consumo por tipo: ConsumeAttackBonuses sse ATTACK (uma vez, depois das ops de dano, antes da Guarda); marcador sse INSPIRATION. */
    @Test
    fun attackConsumeAndInspirationMarkerFollowTheCardType() {
        val damageOps = setOf(EffectOp.Damage::class, EffectOp.MultiHit::class, EffectOp.Scorch::class, EffectOp.Freeze::class, EffectOp.Stun::class,
            EffectOp.Shatter::class, EffectOp.SplashOthers::class)
        for (config in RulesetCatalogue.supportedRulesets.values + RulesetCatalogue.candidateRulesets.values) {
            for ((ability, def) in RulesetCatalogue.cardsFor(config)) for (rank in CardRank.entries) {
                val ops = LegacyCardCompiler.compile(def, rank, config)
                val where = "${config.rulesetVersion} ${ability.code} $rank: $ops"
                val consume = ops.indexOf(EffectOp.ConsumeAttackBonuses)
                assertEquals(where, if (def.cardType == CardType.ATTACK) 1 else 0, ops.count { it == EffectOp.ConsumeAttackBonuses })
                if (consume >= 0) {
                    assertTrue(where, ops.drop(consume + 1).none { it::class in damageOps })
                    assertTrue(where, ops.take(consume).none { it is EffectOp.GainGuard })
                }
                assertEquals(where, def.cardType == CardType.INSPIRATION, ops.usesInspirationLimit())
                assertFalse(where, ops.count { it == EffectOp.MarkInspirationUsedThisTurn } > 1)
            }
        }
    }
}
