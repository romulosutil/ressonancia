package br.com.ressonancia.core.rules

import br.com.ressonancia.core.content.CardDefinition
import br.com.ressonancia.core.content.CardRankSpec
import br.com.ressonancia.core.content.CollectionCatalogue
import br.com.ressonancia.core.content.OverloadRule
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.effects.EffectOp
import br.com.ressonancia.core.rules.effects.HeroTargetSpec
import br.com.ressonancia.core.rules.effects.LegacyCardCompiler
import br.com.ressonancia.core.shop.ShopCatalogue
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.File
import java.text.Normalizer
import java.util.Locale

/**
 * 0.7.0 Etapa 1, Passo 3 (B6–B8, Regra 8, B5.2a): todas as 18 técnicas de Rhen e Ilsa, extensões EXT-1/3/4/5 do compilador
 * aceitas apenas no 5.0-J.4, regra P-1 da reflexão, Vontade do Rei (Carga + Atordoar/Resistência), golpes adiados (Onda, Dragão,
 * Sentença), R7 em Nevasca/Transmutação, Exílio da Troca Equivalente Ouro, prévia = resolução, não dominância e regra de ouro 8.
 */
class TechniquesJ4Test {
    private val j2 = RulesetCatalogue.rulesetJ2
    private val j4 = RulesetCatalogue.rulesetJ4
    private val json = Json { encodeDefaults = false; ignoreUnknownKeys = true }
    private var seq = 0

    private fun stack(hero: HeroId, id: CardAbilityId, rank: CardRank, config: RulesetConfig = j4): HandStack {
        val type = RulesetCatalogue.cardDefinition(id, config).cardType
        return HandStack(id, type, rank, listOf(PhysicalCard("${hero.name.lowercase()}_${id.code}_t${seq++}", hero, id, type)))
    }

    private fun fight(
        enemies: List<EnemyKind> = listOf(EnemyKind.ECO_LOBO, EnemyKind.ECO_LOBO),
        config: RulesetConfig = j4,
        rhenHand: List<HandStack> = emptyList(),
        ilsaHand: List<HandStack> = emptyList(),
        enemiesAct: Boolean = false
    ): CombatState {
        val base = GameEngine.setupCombat("tech_j4", "a1", 77L, enemies, config = config)
        return base.copy(
            initiative = HeroId.RHEN,
            rhen = base.rhen.copy(hand = rhenHand, drawPile = emptyList(), discardPile = emptyList(), sparks = 0, careerSparksGained = 0),
            ilsa = base.ilsa.copy(hand = ilsaHand, drawPile = emptyList(), discardPile = emptyList(), sparks = 0, careerSparksGained = 0),
            enemies = base.enemies.mapIndexed { idx, e ->
                val clean = e.copy(hp = 60, maxHp = 60, guard = 0, positionIndex = idx)
                if (enemiesAct) clean else clean.copy(currentIntention = clean.currentIntention.copy(isCancelled = true))
            }
        )
    }

    @Test
    fun all18TechniquesMatchSection12SpecsAndPacks() {
        val packs = CollectionCatalogue.j4TechniquePacks
        assertEquals(6, packs.size)
        val packedIds = packs.flatMap { it.abilities }
        assertEquals(18, packedIds.size)
        assertEquals(packedIds.toSet(), RulesetCatalogue.j4TechniqueAbilities)
        assertEquals(9, CollectionCatalogue.j4TechniqueAbilities(HeroId.RHEN).size)
        assertEquals(9, CollectionCatalogue.j4TechniqueAbilities(HeroId.ILSA).size)

        for (pack in packs) {
            assertEquals(3, pack.abilities.size)
            for (id in pack.abilities) {
                val def = RulesetCatalogue.cardDefinition(id, j4)
                assertEquals(pack.packId, def.packId)
                assertEquals("tecnicas", def.lineId)
                assertNull(def.eraId)
                assertTrue("${id.code} deve ter isTechniquePack=true", def.isTechniquePack)
                assertNotNull("${id.code} sem alternativeTo", def.alternativeTo)
                assertFalse("${id.code} sem tradeoffTextPt", def.tradeoffTextPt.isNullOrBlank())
                assertEquals(pack.heroId, CollectionCatalogue.ownerOf(id))
            }
        }

        fun spec(id: CardAbilityId, rank: CardRank): CardRankSpec = RulesetCatalogue.cardDefinition(id, j4).spec(rank)

        // Rhen — Fúria de Ki
        spec(CardAbilityId.ONDA_DO_SOL_NASCENTE, CardRank.BRONZE).also {
            assertEquals(16, it.delayedDamage); assertEquals(1, it.selfGuardGain); assertFalse(it.delayedAppliesShatter); assertEquals(0, it.baseDamage)
        }
        spec(CardAbilityId.ONDA_DO_SOL_NASCENTE, CardRank.SILVER).also {
            assertEquals(22, it.delayedDamage); assertEquals(1, it.selfGuardGain); assertFalse(it.delayedAppliesShatter)
        }
        spec(CardAbilityId.ONDA_DO_SOL_NASCENTE, CardRank.GOLD).also {
            assertEquals(31, it.delayedDamage); assertEquals(1, it.selfGuardGain); assertTrue(it.delayedAppliesShatter)
        }

        spec(CardAbilityId.DESPERTAR_RUBRO, CardRank.BRONZE).also {
            assertEquals(4 to 3, it.rhenNextAttackBonusFixed to it.selfNextAttackBonusFixed)
        }
        spec(CardAbilityId.DESPERTAR_RUBRO, CardRank.SILVER).also {
            assertEquals(5 to 4, it.rhenNextAttackBonusFixed to it.selfNextAttackBonusFixed)
        }
        spec(CardAbilityId.DESPERTAR_RUBRO, CardRank.GOLD).also {
            assertEquals(6 to 5, it.rhenNextAttackBonusFixed to it.selfNextAttackBonusFixed)
            assertEquals(4, it.allyGuardGain)
        }

        spec(CardAbilityId.FORTALEZA_DA_TERRA, CardRank.BRONZE).also {
            assertTrue(it.appliesProvoke); assertEquals(10 to 3, it.postureDamageReductionPct to it.selfGuardGain)
        }
        spec(CardAbilityId.FORTALEZA_DA_TERRA, CardRank.SILVER).also {
            assertTrue(it.appliesProvoke); assertEquals(30 to 4, it.postureDamageReductionPct to it.selfGuardGain)
        }
        spec(CardAbilityId.FORTALEZA_DA_TERRA, CardRank.GOLD).also {
            assertTrue(it.appliesProvoke); assertEquals(40 to 6, it.postureDamageReductionPct to it.selfGuardGain)
            assertTrue(it.appliesPostureDebuffImmunity)
        }

        // Rhen — Lâmina Lendária
        spec(CardAbilityId.GATILHO_CONTINUO, CardRank.BRONZE).also {
            assertEquals(2 to 4, it.hits to it.baseDamage); assertEquals(6, it.syncBonusFixed)
        }
        spec(CardAbilityId.GATILHO_CONTINUO, CardRank.SILVER).also {
            assertEquals(3 to 4, it.hits to it.baseDamage); assertEquals(10, it.syncBonusFixed)
        }
        spec(CardAbilityId.GATILHO_CONTINUO, CardRank.GOLD).also {
            assertTrue(it.removesGuardBeforeHit); assertEquals(4 to 5, it.hits to it.baseDamage); assertEquals(12, it.syncBonusFixed)
        }

        spec(CardAbilityId.CRUZ_DO_AMANHECER, CardRank.BRONZE).also {
            assertEquals(4 to 3, it.baseDamage to it.rhenNextAttackBonusFixed)
        }
        spec(CardAbilityId.CRUZ_DO_AMANHECER, CardRank.SILVER).also {
            assertEquals(5 to 5, it.baseDamage to it.rhenNextAttackBonusFixed)
        }
        spec(CardAbilityId.CRUZ_DO_AMANHECER, CardRank.GOLD).also {
            assertEquals(7 to 7, it.baseDamage to it.rhenNextAttackBonusFixed); assertEquals(4, it.allyGuardGain)
        }

        spec(CardAbilityId.GUARDA_LARGA, CardRank.BRONZE).also {
            assertTrue(it.appliesProvoke); assertEquals(1, it.selfGuardGain); assertEquals(8, it.postureCounterAttack); assertEquals(20, it.postureDamageReductionPct)
        }
        spec(CardAbilityId.GUARDA_LARGA, CardRank.SILVER).also {
            assertTrue(it.appliesProvoke); assertEquals(2, it.selfGuardGain); assertEquals(30 to 12, it.postureDamageReductionPct to it.postureCounterAttack)
        }
        spec(CardAbilityId.GUARDA_LARGA, CardRank.GOLD).also {
            assertTrue(it.appliesProvoke); assertEquals(3, it.selfGuardGain); assertEquals(40 to 18, it.postureDamageReductionPct to it.postureCounterAttack)
            assertTrue(it.appliesPostureDebuffImmunity)
        }

        // Rhen — Grande Rota
        spec(CardAbilityId.CORTE_DO_OGRO, CardRank.BRONZE).also { assertTrue(it.removesGuardBeforeHit); assertEquals(11, it.baseDamage) }
        spec(CardAbilityId.CORTE_DO_OGRO, CardRank.SILVER).also { assertTrue(it.removesGuardBeforeHit); assertEquals(16, it.baseDamage) }
        spec(CardAbilityId.CORTE_DO_OGRO, CardRank.GOLD).also { assertTrue(it.removesGuardBeforeHit); assertEquals(30, it.baseDamage) }

        spec(CardAbilityId.LAMINA_DE_FERRO_NEGRO, CardRank.BRONZE).also {
            assertTrue(it.appliesProvoke); assertEquals(4 to 5, it.selfGuardGain to it.veilReflectionAmount)
        }
        spec(CardAbilityId.LAMINA_DE_FERRO_NEGRO, CardRank.SILVER).also {
            assertTrue(it.appliesProvoke); assertEquals(10, it.postureDamageReductionPct); assertEquals(10 to 5, it.selfGuardGain to it.veilReflectionAmount)
        }
        spec(CardAbilityId.LAMINA_DE_FERRO_NEGRO, CardRank.GOLD).also {
            assertTrue(it.appliesProvoke); assertEquals(20, it.postureDamageReductionPct)
            assertEquals(13 to 9, it.selfGuardGain to it.veilReflectionAmount); assertTrue(it.appliesPostureDebuffImmunity)
        }

        spec(CardAbilityId.VONTADE_DO_REI, CardRank.BRONZE).also {
            assertEquals(4 to 1, it.rhenNextAttackBonusFixed to it.bossChargeReduction); assertFalse(it.appliesStun)
        }
        spec(CardAbilityId.VONTADE_DO_REI, CardRank.SILVER).also {
            assertEquals(6 to 1, it.rhenNextAttackBonusFixed to it.bossChargeReduction); assertFalse(it.appliesStun)
        }
        spec(CardAbilityId.VONTADE_DO_REI, CardRank.GOLD).also {
            assertEquals(5 to 1, it.rhenNextAttackBonusFixed to it.bossChargeReduction); assertTrue(it.appliesStun)
        }

        // Ilsa — Gelo Sagrado
        spec(CardAbilityId.NEVASCA_DE_DIAMANTES, CardRank.BRONZE).also {
            assertEquals(7 to 3, it.baseDamage to it.secondaryEnemyDamage); assertEquals(0, it.selfGuardGain); assertFalse(it.appliesFreeze)
        }
        spec(CardAbilityId.NEVASCA_DE_DIAMANTES, CardRank.SILVER).also {
            assertEquals(10 to 5, it.baseDamage to it.secondaryEnemyDamage); assertEquals(1, it.selfGuardGain); assertFalse(it.appliesFreeze); assertFalse(it.appliesShatter)
        }
        spec(CardAbilityId.NEVASCA_DE_DIAMANTES, CardRank.GOLD).also {
            assertEquals(13 to 7, it.baseDamage to it.secondaryEnemyDamage); assertEquals(1, it.selfGuardGain); assertTrue(it.appliesFreeze); assertTrue(it.appliesShatter)
        }

        spec(CardAbilityId.SENTENCA_DA_AURORA, CardRank.BRONZE).also {
            assertEquals(8, it.delayedDamage); assertFalse(it.delayedAppliesShatter)
        }
        spec(CardAbilityId.SENTENCA_DA_AURORA, CardRank.SILVER).also {
            assertEquals(10, it.delayedDamage); assertTrue(it.delayedAppliesShatter)
        }
        spec(CardAbilityId.SENTENCA_DA_AURORA, CardRank.GOLD).also {
            assertEquals(15, it.delayedDamage); assertTrue(it.delayedAppliesShatter)
        }

        spec(CardAbilityId.RELICARIO_DE_CRISTAL, CardRank.BRONZE).also { assertEquals(5 to 0, it.allyGuardGain to it.veilReflectionAmount) }
        spec(CardAbilityId.RELICARIO_DE_CRISTAL, CardRank.SILVER).also { assertEquals(8 to 0, it.allyGuardGain to it.veilReflectionAmount) }
        spec(CardAbilityId.RELICARIO_DE_CRISTAL, CardRank.GOLD).also { assertEquals(13 to 2, it.allyGuardGain to it.veilReflectionAmount) }

        // Ilsa — Invocações
        spec(CardAbilityId.DRAGAO_DO_CREPUSCULO, CardRank.BRONZE).also {
            assertEquals(13, it.delayedDamage); assertEquals(2, it.selfGuardGain); assertFalse(it.delayedAppliesShatter)
        }
        spec(CardAbilityId.DRAGAO_DO_CREPUSCULO, CardRank.SILVER).also {
            assertEquals(18, it.delayedDamage); assertEquals(2, it.selfGuardGain); assertTrue(it.delayedAppliesShatter)
        }
        spec(CardAbilityId.DRAGAO_DO_CREPUSCULO, CardRank.GOLD).also {
            assertEquals(25, it.delayedDamage); assertEquals(3, it.selfGuardGain); assertTrue(it.delayedAppliesShatter)
        }

        spec(CardAbilityId.GUARDIAO_RUBI, CardRank.BRONZE).also { assertEquals(5 to 3, it.allyGuardGain to it.veilReflectionAmount) }
        spec(CardAbilityId.GUARDIAO_RUBI, CardRank.SILVER).also { assertEquals(8 to 5, it.allyGuardGain to it.veilReflectionAmount) }
        spec(CardAbilityId.GUARDIAO_RUBI, CardRank.GOLD).also { assertEquals(11 to 7, it.allyGuardGain to it.veilReflectionAmount) }

        spec(CardAbilityId.PACTO_ANTIGO, CardRank.BRONZE).also { assertEquals(5 to 3, it.rhenNextAttackBonusFixed to it.allyGuardGain) }
        spec(CardAbilityId.PACTO_ANTIGO, CardRank.SILVER).also { assertEquals(8 to 4, it.rhenNextAttackBonusFixed to it.allyGuardGain) }
        spec(CardAbilityId.PACTO_ANTIGO, CardRank.GOLD).also { assertEquals(11 to 6, it.rhenNextAttackBonusFixed to it.allyGuardGain) }

        // Ilsa — Alquimia
        spec(CardAbilityId.TRANSMUTACAO_DE_BATALHA, CardRank.BRONZE).also {
            assertEquals(6, it.baseDamage); assertEquals(0, it.syncBonusFixed); assertEquals(3, it.selfGuardGain); assertTrue(it.hitsAllEnemies); assertFalse(it.removesGuardBeforeHit)
        }
        spec(CardAbilityId.TRANSMUTACAO_DE_BATALHA, CardRank.SILVER).also {
            assertEquals(10, it.baseDamage); assertEquals(2, it.syncBonusFixed); assertEquals(5, it.selfGuardGain); assertTrue(it.hitsAllEnemies); assertTrue(it.removesGuardBeforeHit)
        }
        spec(CardAbilityId.TRANSMUTACAO_DE_BATALHA, CardRank.GOLD).also {
            assertEquals(14, it.baseDamage); assertEquals(4, it.syncBonusFixed); assertEquals(7, it.selfGuardGain); assertTrue(it.hitsAllEnemies); assertTrue(it.removesGuardBeforeHit)
        }

        spec(CardAbilityId.MURALHA_ALQUIMICA, CardRank.BRONZE).also {
            assertEquals(3, it.allHeroesGuardGain); assertFalse(it.appliesVeilDebuffProtection)
        }
        spec(CardAbilityId.MURALHA_ALQUIMICA, CardRank.SILVER).also {
            assertEquals(4, it.allHeroesGuardGain); assertTrue(it.appliesVeilDebuffProtection)
        }
        spec(CardAbilityId.MURALHA_ALQUIMICA, CardRank.GOLD).also {
            assertEquals(12, it.allHeroesGuardGain); assertTrue(it.appliesVeilDebuffProtection)
        }

        spec(CardAbilityId.TROCA_EQUIVALENTE, CardRank.BRONZE).also {
            assertEquals(1, it.promotionMaxTargets); assertTrue(it.promotionOnlyBronzeTargets); assertFalse(it.exilesEntireStackOnPlay)
        }
        spec(CardAbilityId.TROCA_EQUIVALENTE, CardRank.SILVER).also {
            assertEquals(2, it.promotionMaxTargets); assertTrue(it.promotionOnlyBronzeTargets); assertFalse(it.exilesEntireStackOnPlay)
        }
        spec(CardAbilityId.TROCA_EQUIVALENTE, CardRank.GOLD).also {
            assertEquals(2, it.promotionMaxTargets); assertFalse(it.promotionOnlyBronzeTargets); assertTrue(it.exilesEntireStackOnPlay)
        }
    }

    @Test
    fun compilerExtensionsAcceptedInJ4AndRefusedInJ2() {
        val cases = listOf(
            // EXT-1: selfNextAttackBonusFixed em INSPIRATION
            Triple(CardAbilityId.DESPERTAR_RUBRO, CardRank.BRONZE, "selfNextAttackBonusFixed"),
            // EXT-3: veilReflectionAmount em POSTURE
            Triple(CardAbilityId.LAMINA_DE_FERRO_NEGRO, CardRank.BRONZE, "veilReflectionAmount"),
            // EXT-4: bossChargeReduction + appliesStun em INSPIRATION
            Triple(CardAbilityId.VONTADE_DO_REI, CardRank.BRONZE, "bossChargeReduction"),
            Triple(CardAbilityId.VONTADE_DO_REI, CardRank.GOLD, "appliesStun"),
            // EXT-5: delayedDamage + delayedAppliesShatter em INSPIRATION
            Triple(CardAbilityId.SENTENCA_DA_AURORA, CardRank.BRONZE, "delayedDamage"),
            Triple(CardAbilityId.SENTENCA_DA_AURORA, CardRank.SILVER, "delayedAppliesShatter")
        )
        for ((abilityId, rank, field) in cases) {
            val def = RulesetCatalogue.cardDefinition(abilityId, j4)
            assertTrue("${abilityId.code} $rank deve compilar no J.4", LegacyCardCompiler.compile(def, rank, j4).isNotEmpty())
            for (badCfg in listOf(null, j2)) {
                try {
                    LegacyCardCompiler.compile(def, rank, badCfg)
                    fail("${abilityId.code} $rank devia recusar $field quando config=${badCfg?.rulesetVersion}")
                } catch (e: IllegalArgumentException) {
                    assertTrue("${abilityId.code}: ${e.message}", e.message.orEmpty().contains("em "))
                }
            }
        }
        // Excluir `entireEffectOnPartner` nas técnicas de Inspiração com efeito próprio ou no inimigo:
        for (id in listOf(CardAbilityId.DESPERTAR_RUBRO, CardAbilityId.CRUZ_DO_AMANHECER, CardAbilityId.VONTADE_DO_REI, CardAbilityId.SENTENCA_DA_AURORA)) {
            val ops = LegacyCardCompiler.compile(id, CardRank.GOLD, j4)
            assertTrue("${id.code} não exige parceiro de pé", ops.none { it is br.com.ressonancia.core.rules.effects.EffectOp.RequireHeroStanding })
        }
        // Técnicas cujo efeito inteiro vai ao parceiro mantêm a checagem de parceiro de pé:
        for (id in listOf(CardAbilityId.PACTO_ANTIGO, CardAbilityId.TROCA_EQUIVALENTE)) {
            val ops = LegacyCardCompiler.compile(id, CardRank.BRONZE, j4)
            assertTrue("${id.code} exige parceiro de pé", ops.any { it is br.com.ressonancia.core.rules.effects.EffectOp.RequireHeroStanding })
        }
    }

    @Test
    fun despertarRubroBoostsPartnerAndSelfEvenIfPartnerIsFallen() {
        val despGold = stack(HeroId.RHEN, CardAbilityId.DESPERTAR_RUBRO, CardRank.GOLD)
        val agulhaBronze = stack(HeroId.ILSA, CardAbilityId.AGULHA_DE_CRISTAL, CardRank.BRONZE) // 8
        val base = fight(rhenHand = listOf(despGold), ilsaHand = listOf(agulhaBronze))
        val targetId = base.enemies[0].instanceId
        val res = GameEngine.resolveTurn(
            base,
            HeroTurnPlan(HeroId.RHEN, paidActions = listOf(PlannedAction(ActionVerb.PLAY, despGold.primaryPhysicalId, ActionTarget.HeroTarget(HeroId.ILSA)))),
            HeroTurnPlan(HeroId.ILSA, paidActions = listOf(PlannedAction(ActionVerb.PLAY, agulhaBronze.primaryPhysicalId, ActionTarget.EnemyTarget(targetId)))),
            "desp_duo",
            config = j4
        )
        // Ilsa ganhou +6 do Despertar (+4 de Guarda no Ouro também veio na resolução antes do fim de turno) e bate 8+6=14
        val ilsaHit = res.events.filterIsInstance<CombatDomainEvent.DamageDealtToEnemy>().single { it.sourceHeroId == HeroId.ILSA }
        assertEquals(14, ilsaHit.receivedDamage)
        val guardEvt = res.events.filterIsInstance<CombatDomainEvent.GuardGainedByHero>().first { it.heroId == HeroId.ILSA && it.amount == 4 }
        assertEquals(4, guardEvt.newGuard)

        // Com Ilsa Caída, Rhen ainda resolve o bônus próprio no mesmo turno e consome a Inspiração dele neste turno:
        val despSilver = stack(HeroId.RHEN, CardAbilityId.DESPERTAR_RUBRO, CardRank.SILVER) // +5 parceiro, +4 próprio
        val corteBronze = stack(HeroId.RHEN, CardAbilityId.CORTE_DO_OGRO, CardRank.BRONZE) // 11
        val despExtra = stack(HeroId.RHEN, CardAbilityId.DESPERTAR_RUBRO, CardRank.BRONZE) // 2ª Inspiração do mesmo herói falha
        val baseFallen = fight(rhenHand = listOf(despSilver, corteBronze, despExtra)).let {
            it.copy(ilsa = it.ilsa.copy(hp = 0))
        }
        val resFallen = GameEngine.resolveTurn(
            baseFallen,
            HeroTurnPlan(
                HeroId.RHEN,
                paidActions = listOf(
                    PlannedAction(ActionVerb.PLAY, despSilver.primaryPhysicalId, ActionTarget.HeroTarget(HeroId.ILSA)),
                    PlannedAction(ActionVerb.PLAY, corteBronze.primaryPhysicalId, ActionTarget.EnemyTarget(targetId)),
                    PlannedAction(ActionVerb.PLAY, despExtra.primaryPhysicalId, ActionTarget.HeroTarget(HeroId.ILSA))
                )
            ),
            HeroTurnPlan(HeroId.ILSA),
            "desp_fallen",
            config = j4
        )
        val rhenHit = resFallen.events.filterIsInstance<CombatDomainEvent.DamageDealtToEnemy>().single { it.sourceHeroId == HeroId.RHEN }
        assertEquals(11 + 4, rhenHit.receivedDamage)
        assertTrue(resFallen.events.any { it is CombatDomainEvent.ActionFailed && it.heroId == HeroId.RHEN && it.slotLabel == "3" })
        assertFalse(GameEngine.inspirationSpentBy(resFallen.nextState, HeroId.RHEN, j4))
    }

    @Test
    fun laminaDeFerroNegroReflectionTakesMaxWithVeilAndClearsAtTurnEnd() {
        val laminaGold = stack(HeroId.RHEN, CardAbilityId.LAMINA_DE_FERRO_NEGRO, CardRank.GOLD) // Provoke, -20%, 12 G, refl 9, imune
        val guardiaoBronze = stack(HeroId.ILSA, CardAbilityId.GUARDIAO_RUBI, CardRank.BRONZE) // 6 G, refl 3 no parceiro
        val base = fight(rhenHand = listOf(laminaGold), ilsaHand = listOf(guardiaoBronze), enemiesAct = true).let { s ->
            // Garante inimigo vivo causando dano de ataque normal em Rhen:
            s.copy(
                enemies = s.enemies.mapIndexed { i, e ->
                    if (i == 0) e.copy(
                        currentIntention = EnemyIntention(
                            intentionId = "bite",
                            titlePt = "Mordida",
                            targetRule = IntentionTargetRule.HIGHEST_HP,
                            damageComponents = listOf(AnnouncedDamageComponent(HeroId.RHEN, 10))
                        )
                    ) else e.copy(currentIntention = e.currentIntention.copy(isCancelled = true))
                }
            )
        }
        val res = GameEngine.resolveTurn(
            base,
            HeroTurnPlan(HeroId.RHEN, paidActions = listOf(PlannedAction(ActionVerb.PLAY, laminaGold.primaryPhysicalId, ActionTarget.HeroTarget(HeroId.RHEN)))),
            HeroTurnPlan(HeroId.ILSA, paidActions = listOf(PlannedAction(ActionVerb.PLAY, guardiaoBronze.primaryPhysicalId, ActionTarget.HeroTarget(HeroId.RHEN)))),
            "lamina_refl",
            config = j4
        )
        // P-1: max(9, 3) = 9 (nunca soma para 12)
        val reflected = res.events.filterIsInstance<CombatDomainEvent.DamageDealtToEnemy>().single { it.targetEnemyId == base.enemies[0].instanceId }
        assertEquals(9, reflected.receivedDamage)
        // Ao fim do turno, a reflexão volta a 0:
        assertEquals(0, res.nextState.rhen.veilReflection)
    }

    @Test
    fun vontadeDoReiCutsBossChargeAndStunsUnlessBlockedByResistance() {
        val vontadeBronze = stack(HeroId.RHEN, CardAbilityId.VONTADE_DO_REI, CardRank.BRONZE)
        val vontadeGold = stack(HeroId.RHEN, CardAbilityId.VONTADE_DO_REI, CardRank.GOLD)
        val agulha = stack(HeroId.ILSA, CardAbilityId.AGULHA_DE_CRISTAL, CardRank.BRONZE) // 8
        val base = fight(
            enemies = listOf(EnemyKind.SENTINELA_ANCESTRAL),
            rhenHand = listOf(vontadeBronze, vontadeGold),
            ilsaHand = listOf(agulha)
        )
        val boss = base.enemies[0].copy(
            charge = 2,
            resistanceUntilEndOfTurn = 0,
            currentIntention = EnemyIntention(
                intentionId = "smash",
                titlePt = "Golpe Pesado",
                targetRule = IntentionTargetRule.ALL_STANDING,
                damageComponents = listOf(AnnouncedDamageComponent(HeroId.RHEN, 12))
            )
        )
        val stateReady = base.copy(enemies = listOf(boss))
        val target = ActionTarget.EnemyTarget(boss.instanceId)

        // 1) Ouro: dá +5 ao parceiro, corta 1 de Carga e Atordoa quando sem Resistência
        val resGold = GameEngine.resolveTurn(
            stateReady,
            HeroTurnPlan(HeroId.RHEN, paidActions = listOf(PlannedAction(ActionVerb.PLAY, vontadeGold.primaryPhysicalId, target))),
            HeroTurnPlan(HeroId.ILSA, paidActions = listOf(PlannedAction(ActionVerb.PLAY, agulha.primaryPhysicalId, target))),
            "vontade_stun",
            config = j4
        )
        assertTrue(resGold.events.any { it is CombatDomainEvent.StatusAppliedToEnemy && it.enemyId == boss.instanceId && it.statusNamePt.contains("Atordoar", ignoreCase = true) })
        val ilsaHit = resGold.events.filterIsInstance<CombatDomainEvent.DamageDealtToEnemy>().single { it.sourceHeroId == HeroId.ILSA }
        assertEquals(8 + 5, ilsaHit.receivedDamage)
        val chargeEvent = resGold.events.filterIsInstance<CombatDomainEvent.BossChargeChanged>().first { it.enemyId == boss.instanceId && it.newCharge < it.oldCharge }
        assertEquals(2 to 1, chargeEvent.oldCharge to chargeEvent.newCharge)

        // 2) Com Resistência ativa neste turno: Atordoar é bloqueado, mas bônus +5 e corte de Carga resolvem normalmente:
        val stateResisted = stateReady.copy(enemies = listOf(boss.copy(resistanceUntilEndOfTurn = stateReady.turnNumber)))
        val resBlocked = GameEngine.resolveTurn(
            stateResisted,
            HeroTurnPlan(HeroId.RHEN, paidActions = listOf(PlannedAction(ActionVerb.PLAY, vontadeGold.primaryPhysicalId, target))),
            HeroTurnPlan(HeroId.ILSA),
            "vontade_resisted",
            config = j4
        )
        assertTrue(resBlocked.events.any { it is CombatDomainEvent.ControlBlockedByResistance && it.enemyId == boss.instanceId })
        assertTrue(resBlocked.events.none { it is CombatDomainEvent.StatusAppliedToEnemy && it.statusNamePt.contains("Atordoar", ignoreCase = true) })
        assertEquals(1, resBlocked.events.filterIsInstance<CombatDomainEvent.BossChargeChanged>().first { it.enemyId == boss.instanceId && it.newCharge < it.oldCharge }.newCharge)
    }

    @Test
    fun delayedStrikesAttackVsInspirationFreezeConsumeGuardAndSaveLoadOnce() {
        val overload = OverloadRule(id = "ov_j4", threshold = 3, attackBonusPct = 50, guardLossDivisor = 3, risePerTurn = 1)
        val ovConfig = j4.copy(overload = overload)

        // A) ONDA_DO_SOL_NASCENTE Ouro (ATTACK, delayed 31, selfGuard 1, delayedAppliesShatter=true):
        // Com +11 de Clamor + 50% Sobrecarga, congela e consome bônus + Sobrecarga ao jogar,
        // não consome Estilhaçar já presente no alvo, Guarda inimiga reduz o impacto na detonação, e Estilhaçar do Ouro fica p/ próximo turno.
        val ondaGold = stack(HeroId.RHEN, CardAbilityId.ONDA_DO_SOL_NASCENTE, CardRank.GOLD, config = ovConfig)
        val golpeFollow = stack(HeroId.RHEN, CardAbilityId.GOLPE_DE_FORJA, CardRank.BRONZE, config = ovConfig) // 12
        val baseAttack = fight(config = ovConfig, rhenHand = listOf(ondaGold, golpeFollow)).let { s ->
            s.copy(
                overloadThisTurn = true,
                enemies = listOf(
                    s.enemies[0].copy(hp = 100, maxHp = 100, guard = 10, hasShatter = true),
                    s.enemies[1]
                ),
                rhen = s.rhen.copy(nextAttackBonusFixed = 11)
            )
        }
        val targetId = baseAttack.enemies[0].instanceId
        val otherId = baseAttack.enemies[1].instanceId
        val planOnda = HeroTurnPlan(
            HeroId.RHEN,
            paidActions = listOf(
                PlannedAction(ActionVerb.PLAY, ondaGold.primaryPhysicalId, ActionTarget.EnemyTarget(targetId)),
                PlannedAction(ActionVerb.PLAY, golpeFollow.primaryPhysicalId, ActionTarget.EnemyTarget(otherId))
            )
        )
        val previewOnda = GameEngine.previewDelayedStrikeAgainstEnemy(baseAttack, HeroId.RHEN, ondaGold, baseAttack.enemies[0], ovConfig)!!
        val resOnda = GameEngine.resolveTurn(baseAttack, planOnda, HeroTurnPlan(HeroId.ILSA), "onda_gold", config = ovConfig)

        // Na detonação: ((31 + 11) * 150) / 100 = 63; Guarda 10 absorve -> 53 de Vida perdida; Estilhaçar original não foi consumido nem usado
        val delayedHit = resOnda.events.withIndex()
            .first { it.value is CombatDomainEvent.DelayedStrikeDetonated }
            .let { (idx, _) -> resOnda.events.drop(idx + 1).filterIsInstance<CombatDomainEvent.DamageDealtToEnemy>().first() }
        assertEquals(previewOnda.receivedDamage, delayedHit.receivedDamage)
        assertEquals(63, delayedHit.receivedDamage)
        assertEquals(10, delayedHit.absorbedByGuard)
        assertEquals(53, delayedHit.hpLost)
        assertTrue(resOnda.nextState.enemies[0].hasShatter)
        assertEquals(0, resOnda.nextState.rhen.nextAttackBonusFixed)
        // O Golpe de Forja seguinte no mesmo turno já não recebe Clamor (+11) nem Sobrecarga (+50%), pois Onda os consumiu ao jogar:
        val secondAttackHit = resOnda.events.filterIsInstance<CombatDomainEvent.DamageDealtToEnemy>()
            .single { it.sourceHeroId == HeroId.RHEN && it.targetEnemyId == otherId }
        assertEquals(12, secondAttackHit.receivedDamage)

        // Salvar e carregar após o turno confirmado não pode detonar pela segunda vez:
        val reloaded = json.decodeFromString<CombatState>(json.encodeToString(resOnda.nextState))
        assertTrue(reloaded.enemies.all { it.delayedStrikes.isEmpty() })
        val secondTurnSameId = GameEngine.resolveTurn(reloaded, HeroTurnPlan(HeroId.RHEN), HeroTurnPlan(HeroId.ILSA), "onda_gold", config = ovConfig)
        assertEquals(resOnda.nextState.enemies[0].hp, secondTurnSameId.nextState.enemies[0].hp)

        // B) SENTENCA_DA_AURORA Prata (INSPIRATION, delayed 10, delayedAppliesShatter=true):
        // Não congela/consome Sobrecarga nem bônus de Ataque da Ilsa:
        val sentencaSilver = stack(HeroId.ILSA, CardAbilityId.SENTENCA_DA_AURORA, CardRank.SILVER, config = ovConfig)
        val agulhaBronze = stack(HeroId.ILSA, CardAbilityId.AGULHA_DE_CRISTAL, CardRank.BRONZE, config = ovConfig)
        val baseInsp = fight(config = ovConfig, ilsaHand = listOf(sentencaSilver, agulhaBronze)).let { s ->
            s.copy(
                overloadThisTurn = true,
                ilsa = s.ilsa.copy(nextAttackBonusFixed = 5),
                enemies = listOf(s.enemies[0].copy(hp = 80, maxHp = 80, guard = 0))
            )
        }
        val targetInsp = baseInsp.enemies[0].instanceId
        val resInsp = GameEngine.resolveTurn(
            baseInsp,
            HeroTurnPlan(HeroId.RHEN),
            HeroTurnPlan(
                HeroId.ILSA,
                paidActions = listOf(
                    PlannedAction(ActionVerb.PLAY, sentencaSilver.primaryPhysicalId, ActionTarget.EnemyTarget(targetInsp)),
                    PlannedAction(ActionVerb.PLAY, agulhaBronze.primaryPhysicalId, ActionTarget.EnemyTarget(targetInsp))
                )
            ),
            "sentenca_insp",
            config = ovConfig
        )
        // Agulha consumiu os +5 e +50% (Sobrecarga): ((8 + 5) * 150) / 100 = 19; Sentença detonou com base pura 10 e aplicou Estilhaçar:
        val hitsInsp = resInsp.events.filterIsInstance<CombatDomainEvent.DamageDealtToEnemy>()
        assertEquals(19, hitsInsp[0].receivedDamage)
        assertEquals(10, hitsInsp[1].receivedDamage)
        assertTrue(resInsp.nextState.enemies[0].hasShatter)
    }

    @Test
    fun r7AppliesFixedBonusOnlyToMainTargetForNevascaAndTransmutacao() {
        for (abilityId in listOf(CardAbilityId.NEVASCA_DE_DIAMANTES, CardAbilityId.TRANSMUTACAO_DE_BATALHA)) {
            val attack = stack(HeroId.ILSA, abilityId, CardRank.BRONZE)
            val base = fight(ilsaHand = listOf(attack)).let { s ->
                s.copy(
                    ilsa = s.ilsa.copy(nextAttackBonusFixed = 11),
                    enemies = listOf(s.enemies[0].copy(hp = 50), s.enemies[1].copy(hp = 50))
                )
            }
            val expectedBase = RulesetCatalogue.cardDefinition(abilityId, j4).spec(CardRank.BRONZE).baseDamage
            val expectedOther = if (abilityId == CardAbilityId.NEVASCA_DE_DIAMANTES) 3 else expectedBase
            val res = GameEngine.resolveTurn(
                base,
                HeroTurnPlan(HeroId.RHEN),
                HeroTurnPlan(HeroId.ILSA, paidActions = listOf(PlannedAction(ActionVerb.PLAY, attack.primaryPhysicalId, ActionTarget.EnemyTarget(base.enemies[0].instanceId)))),
                "r7_${abilityId.code}",
                config = j4
            )
            val hits = res.events.filterIsInstance<CombatDomainEvent.DamageDealtToEnemy>().filter { it.sourceHeroId == HeroId.ILSA }
            assertEquals(2, hits.size)
            assertEquals("${abilityId.code} principal", expectedBase + 11, hits[0].receivedDamage)
            assertEquals("${abilityId.code} secundário", expectedOther, hits[1].receivedDamage)
        }
    }

    @Test
    fun trocaEquivalenteSilverOnlyBronzeAndGoldPromotesNonGoldAndExilesStack() {
        val trocaSilver = stack(HeroId.ILSA, CardAbilityId.TROCA_EQUIVALENTE, CardRank.SILVER)
        val trocaGold = stack(HeroId.ILSA, CardAbilityId.TROCA_EQUIVALENTE, CardRank.GOLD)
        val rBronze = stack(HeroId.RHEN, CardAbilityId.GOLPE_DE_FORJA, CardRank.BRONZE)
        val rSilver = stack(HeroId.RHEN, CardAbilityId.MURALHA_RUBRA, CardRank.SILVER)
        val rGold = stack(HeroId.RHEN, CardAbilityId.CLAMOR_DA_FORJA, CardRank.GOLD)

        val base = fight(rhenHand = listOf(rBronze, rSilver, rGold), ilsaHand = listOf(trocaSilver, trocaGold))
        // Prata só aceita Bronze: tentar incluir a Prata do Rhen falha/recusa no PromotionInvalid ou promove só o Bronze
        val silverInvalid = GameEngine.resolveTurn(
            base,
            HeroTurnPlan(HeroId.RHEN),
            HeroTurnPlan(
                HeroId.ILSA,
                paidActions = listOf(
                    PlannedAction(
                        ActionVerb.PLAY,
                        trocaSilver.primaryPhysicalId,
                        ActionTarget.PromotionTargets(listOf(rBronze.primaryPhysicalId, rSilver.primaryPhysicalId))
                    )
                )
            ),
            "troca_silver_check",
            config = j4
        )
        assertEquals(CardRank.SILVER, silverInvalid.nextState.rhen.findStackByPhysicalId(rBronze.primaryPhysicalId)!!.rank)
        assertEquals(CardRank.SILVER, silverInvalid.nextState.rhen.findStackByPhysicalId(rSilver.primaryPhysicalId)!!.rank)

        val resGold = GameEngine.resolveTurn(
            base,
            HeroTurnPlan(HeroId.RHEN),
            HeroTurnPlan(
                HeroId.ILSA,
                paidActions = listOf(
                    PlannedAction(
                        ActionVerb.PLAY,
                        trocaGold.primaryPhysicalId,
                        ActionTarget.PromotionTargets(listOf(rBronze.primaryPhysicalId, rSilver.primaryPhysicalId))
                    )
                )
            ),
            "troca_gold",
            config = j4
        )
        assertEquals(CardRank.SILVER, resGold.nextState.rhen.findStackByPhysicalId(rBronze.primaryPhysicalId)!!.rank)
        assertEquals(CardRank.GOLD, resGold.nextState.rhen.findStackByPhysicalId(rSilver.primaryPhysicalId)!!.rank)
        assertTrue("Troca Equivalente Ouro deve exilar a própria pilha", resGold.nextState.ilsa.exilePile.any { it.physicalCard.abilityId == CardAbilityId.TROCA_EQUIVALENTE })
        assertTrue(resGold.nextState.ilsa.discardPile.none { it.abilityId == CardAbilityId.TROCA_EQUIVALENTE })
    }

    @Test
    fun previewMatchesResolutionOnPrimaryTargetAcrossTechniques() {
        val immediateCards = listOf(
            HeroId.RHEN to CardAbilityId.GATILHO_CONTINUO,
            HeroId.RHEN to CardAbilityId.CORTE_DO_OGRO,
            HeroId.RHEN to CardAbilityId.CRUZ_DO_AMANHECER,
            HeroId.ILSA to CardAbilityId.NEVASCA_DE_DIAMANTES,
            HeroId.ILSA to CardAbilityId.TRANSMUTACAO_DE_BATALHA
        )
        for ((hero, id) in immediateCards) {
            for (rank in CardRank.entries) {
                val card = stack(hero, id, rank)
                val base = fight(
                    rhenHand = if (hero == HeroId.RHEN) listOf(card) else emptyList(),
                    ilsaHand = if (hero == HeroId.ILSA) listOf(card) else emptyList()
                ).let { s ->
                    s.copy(
                        enemies = listOf(s.enemies[0].copy(hp = 40, guard = 6, scorchStacks = 1, scorchTurnsRemaining = 2), s.enemies[1]),
                        rhen = s.rhen.copy(nextAttackBonusFixed = 4),
                        ilsa = s.ilsa.copy(nextAttackBonusFixed = 4)
                    )
                }
                val targetId = base.enemies[0].instanceId
                val action = PlannedAction(ActionVerb.PLAY, card.primaryPhysicalId, ActionTarget.EnemyTarget(targetId))
                val plan = HeroTurnPlan(hero, paidActions = listOf(action))
                val preview = GameEngine.preview(base, plan, j4).actionPreviews[0]
                val res = GameEngine.resolveTurn(
                    base,
                    if (hero == HeroId.RHEN) plan else HeroTurnPlan(HeroId.RHEN),
                    if (hero == HeroId.ILSA) plan else HeroTurnPlan(HeroId.ILSA),
                    "prev_${id.code}_$rank",
                    config = j4
                )
                val primaryHit = res.events.filterIsInstance<CombatDomainEvent.DamageDealtToEnemy>()
                    .first { it.sourceHeroId == hero && it.targetEnemyId == targetId }
                assertEquals("prévia == resolução ${id.code}/$rank", preview.predictedDamage, primaryHit.receivedDamage)
            }
        }
        // Técnicas adiadas: previewDelayedStrikeAgainstEnemy e PlanAssistanceRules == resolução na detonação
        for ((hero, id) in listOf(
            HeroId.RHEN to CardAbilityId.ONDA_DO_SOL_NASCENTE,
            HeroId.ILSA to CardAbilityId.DRAGAO_DO_CREPUSCULO,
            HeroId.ILSA to CardAbilityId.SENTENCA_DA_AURORA
        )) {
            for (rank in CardRank.entries) {
                val card = stack(hero, id, rank)
                val base = fight(
                    rhenHand = if (hero == HeroId.RHEN) listOf(card) else emptyList(),
                    ilsaHand = if (hero == HeroId.ILSA) listOf(card) else emptyList()
                ).let { s ->
                    s.copy(enemies = listOf(s.enemies[0].copy(hp = 60, guard = 3), s.enemies[1]))
                }
                val target = base.enemies[0]
                val previewDelayed = GameEngine.previewDelayedStrikeAgainstEnemy(base, hero, card, target, j4)!!
                val plan = HeroTurnPlan(hero, paidActions = listOf(PlannedAction(ActionVerb.PLAY, card.primaryPhysicalId, ActionTarget.EnemyTarget(target.instanceId))))
                val eval = PlanAssistanceRules.evaluateCardOptions(base, hero, HeroTurnPlan(hero), card, j4)
                assertEquals(previewDelayed.receivedDamage, eval.enemyTargetPreviews.first { it.enemyId == target.instanceId }.delayedDamage)
                val res = GameEngine.resolveTurn(
                    base,
                    if (hero == HeroId.RHEN) plan else HeroTurnPlan(HeroId.RHEN),
                    if (hero == HeroId.ILSA) plan else HeroTurnPlan(HeroId.ILSA),
                    "prev_del_${id.code}_$rank",
                    config = j4
                )
                val hit = res.events.withIndex()
                    .first { it.value is CombatDomainEvent.DelayedStrikeDetonated }
                    .let { (idx, _) -> res.events.drop(idx + 1).filterIsInstance<CombatDomainEvent.DamageDealtToEnemy>().first() }
                assertEquals("adiada prévia == resolução ${id.code}/$rank", previewDelayed.receivedDamage, hit.receivedDamage)
            }
        }
    }

    @Test
    fun noRankOfATechniqueIsDominatedByItsAlternativeInJ4() {
        fun components(def: CardDefinition, rank: CardRank): Map<String, Int> {
            val s = def.spec(rank)
            fun b(v: Boolean) = if (v) 1 else 0
            val chosen = def.allyGuardTarget == HeroTargetSpec.CHOSEN_HERO
            return mapOf(
                "dano no alvo" to s.hits * s.baseDamage,
                "transbordo" to b(s.hits > 1),
                "dano nos outros" to if (s.hitsAllEnemies) s.baseDamage else s.secondaryEnemyDamage,
                "remove Guarda" to b(s.removesGuardBeforeHit),
                "Chamuscar" to s.scorchStacksToApply,
                "Congelar" to b(s.appliesFreeze),
                "Atordoar" to b(s.appliesStun),
                "Estilhaçar" to b(s.appliesShatter),
                "Guarda própria/escolhida" to s.selfGuardGain + s.allHeroesGuardGain + if (chosen) s.allyGuardGain else 0,
                "Guarda do outro" to s.allHeroesGuardGain + if (chosen) 0 else s.allyGuardGain,
                "reflexão" to s.veilReflectionAmount,
                "anula efeito" to b(s.appliesVeilDebuffProtection),
                "Provocar" to b(s.appliesProvoke),
                "redução" to s.postureDamageReductionPct,
                "contra-ataque" to s.postureCounterAttack,
                "imunidade" to b(s.appliesPostureDebuffImmunity),
                "bônus do parceiro" to s.rhenNextAttackBonusFixed,
                "bônus próprio" to s.selfNextAttackBonusFixed,
                "Sincronia" to s.syncBonusFixed,
                "corte de Carga" to s.bossChargeReduction,
                "dano adiado" to s.delayedDamage,
                "Estilhaçar adiado" to b(s.delayedAppliesShatter),
                "alvos de promoção" to s.promotionMaxTargets,
                "promove além do Bronze" to b(s.promotionMaxTargets > 0 && !s.promotionOnlyBronzeTargets),
                "sem Exílio" to b(!s.exilesEntireStackOnPlay)
            )
        }
        val dominated = mutableSetOf<Pair<CardAbilityId, CardRank>>()
        val dominatesBase = mutableSetOf<Pair<CardAbilityId, CardRank>>()
        for (id in RulesetCatalogue.j4TechniqueAbilities) for (rank in CardRank.entries) {
            val def = RulesetCatalogue.cardDefinition(id, j4)
            val a = components(def, rank)
            val b = components(RulesetCatalogue.cardDefinition(def.alternativeTo!!, j4), rank)
            if (a.keys.all { b.getValue(it) >= a.getValue(it) } && a.keys.any { b.getValue(it) > a.getValue(it) }) {
                dominated += id to rank
            }
            if (a.keys.all { a.getValue(it) >= b.getValue(it) } && a.keys.any { a.getValue(it) > b.getValue(it) }) {
                dominatesBase += id to rank
            }
        }
        assertEquals("Nenhum rank das 18 técnicas pode ser dominado pelo substituto base no J.4", emptySet<Pair<CardAbilityId, CardRank>>(), dominated)
        assertEquals("P23: nenhum rank das 18 técnicas pode dominar o substituto base no J.4", emptySet<Pair<CardAbilityId, CardRank>>(), dominatesBase)
    }

    @Test
    fun rule8NoFranchiseAnimeTermsAndNoDigitsInSynergyPt() {
        fun normalize(raw: String): String = Normalizer.normalize(raw, Normalizer.Form.NFD)
            .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
            .lowercase(Locale.ROOT)

        val forbidden = listOf(
            "bleach", "getsuga", "tensho", "bankai", "ichigo",
            "dragon ball", "kamehameha", "goku", "gohan",
            "cavaleiros", "zodiaco", "saint seiya", "hyoga", "camus", "po de diamante", "execucao aurora", "esquife de gelo",
            "digimon", "terra force", "forca terra", "war greymon", "wargreymon",
            "final fantasy", "squall", "renzokuken", "bahamut", "carbuncle", "luz rubi",
            "one piece", "zoro", "oni giri", "onigiri", "haki", "luffy",
            "fullmetal", "alchemist", "edward", "elric", "alphonse",
            "jojo", "ora ora",
            "naruto", "chidori", "kage bunshin", "kunai",
            "no estilo de"
        )

        val surfaces = mutableListOf<Pair<String, String>>()
        for (cfg in listOf(j2, j4)) {
            for ((id, def) in RulesetCatalogue.cardsFor(cfg)) {
                surfaces += "card:${id.code}:namePt" to def.namePt
                surfaces += "card:${id.code}:flavor" to def.flavorTextPt
                def.synergyPt?.let { surfaces += "card:${id.code}:synergyPt" to it }
                def.supplementaryRulePt?.let { surfaces += "card:${id.code}:supp" to it }
                def.tradeoffTextPt?.let { surfaces += "card:${id.code}:tradeoff" to it }
                def.packId?.let { surfaces += "card:${id.code}:packId" to it }
                def.lineId?.let { surfaces += "card:${id.code}:lineId" to it }
                for ((rank, spec) in def.ranks) {
                    surfaces += "card:${id.code}:$rank:effect" to spec.effectTextPt
                    surfaces += "card:${id.code}:$rank:target" to spec.targetSummaryPt
                }
            }
        }
        for (id in RulesetCatalogue.j4TechniqueAbilities) {
            val synergy = RulesetCatalogue.cardDefinition(id, j4).synergyPt
            assertFalse("${id.code} tem synergyPt vazia", synergy.isNullOrBlank())
            assertFalse("${id.code} synergyPt contém dígitos: \"$synergy\"", Regex("[0-9]").containsMatchIn(synergy!!))
        }
        for (pack in CollectionCatalogue.j4TechniquePacks) {
            surfaces += "pack:${pack.packId}:namePt" to pack.namePt
            surfaces += "pack:${pack.packId}:packId" to pack.packId
        }
        for (sku in ShopCatalogue.skus) {
            surfaces += "sku:${sku.id.value}" to sku.id.value
            surfaces += "sku:${sku.id.value}:contentsPt" to sku.contentsPt
        }
        val appStrings = listOf(File("../app/src/main/res/values/strings.xml"), File("android/app/src/main/res/values/strings.xml"))
            .firstOrNull { it.isFile }
        assertNotNull("strings.xml do app não encontrado", appStrings)
        surfaces += "strings.xml" to appStrings!!.readText()

        val drawableDirs = listOf(File("../app/src/main/res"), File("android/app/src/main/res"))
            .filter { it.isDirectory }
            .flatMap { res -> res.listFiles()?.filter { it.isDirectory && it.name.startsWith("drawable") }.orEmpty() }
        assertTrue("pastas drawable não encontradas", drawableDirs.isNotEmpty())
        for (dir in drawableDirs) {
            for (f in dir.listFiles().orEmpty()) {
                surfaces += "drawable:${f.name}" to f.name
            }
        }

        val violations = mutableListOf<String>()
        for ((where, raw) in surfaces) {
            val norm = normalize(raw)
            for (term in forbidden) {
                if (Regex("\\b${Regex.escape(term)}\\b").containsMatchIn(norm)) {
                    violations += "$where contém termo proibido \"$term\""
                }
            }
        }
        assertEquals("Regra de ouro 8 violada:\n" + violations.joinToString("\n"), emptyList<String>(), violations)
    }
}
