package br.com.ressonancia.core

import br.com.ressonancia.core.content.CollectionCatalogue
import br.com.ressonancia.core.content.DeckRules
import br.com.ressonancia.core.content.DeckSelection
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.GameEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 0.7.0 Etapa 1, Passo 1 (B1–B4): ruleset `5.0-J.4`, R1 (Inspiração por herói), R2 ("o parceiro"), kit base novo e mapa de `alternativeTo`.
 */
class RulesetJ4BaseKitTest {
    private val j2 = RulesetCatalogue.rulesetJ2
    private val j4 = RulesetCatalogue.rulesetJ4

    private fun stack(hero: HeroId, id: CardAbilityId, rank: CardRank, idx: Int = 1): HandStack {
        val type = RulesetCatalogue.cardDefinition(id, j4).cardType
        return HandStack(id, type, rank, listOf(PhysicalCard("${hero.name.lowercase()}_${id.code}_$idx", hero, id, type)))
    }

    @Test
    fun r1AllowsOneInspirationPerHeroInJ4AndRefusesSecondOfSameHero() {
        val base = GameEngine.setupCombat("r1_test", "a1", 101L, listOf(EnemyKind.KAEL), config = j4)
        val enemyId = base.enemies.first().instanceId
        val clamor = stack(HeroId.RHEN, CardAbilityId.CLAMOR_DA_FORJA, CardRank.BRONZE, 1)
        val clamor2 = stack(HeroId.RHEN, CardAbilityId.CLAMOR_DA_FORJA, CardRank.SILVER, 2)
        val elo = stack(HeroId.ILSA, CardAbilityId.ELO_DE_RESSONANCIA, CardRank.BRONZE, 1)
        val golpe = stack(HeroId.RHEN, CardAbilityId.GOLPE_DE_FORJA, CardRank.BRONZE, 3)
        val agulha = stack(HeroId.ILSA, CardAbilityId.AGULHA_DE_CRISTAL, CardRank.BRONZE, 2)

        // Iniciativa é de Ilsa: slot 1 -> Ilsa Elo (+8 em Rhen), Rhen Clamor (+7 em Ilsa);
        // slot 2 -> Ilsa Agulha (8+7 = 15), Rhen Golpe de Forja (12+8 = 20). Ambos resolvem no mesmo turno.
        val stateBoth = base.copy(
            enemies = base.enemies.map { it.copy(guard = 0) },
            rhen = base.rhen.copy(hand = listOf(clamor, golpe), drawPile = emptyList(), discardPile = emptyList()),
            ilsa = base.ilsa.copy(hand = listOf(elo, agulha), drawPile = emptyList(), discardPile = emptyList())
        )
        val rhenPlan = HeroTurnPlan(HeroId.RHEN, paidActions = listOf(
            PlannedAction(ActionVerb.PLAY, clamor.primaryPhysicalId, ActionTarget.HeroTarget(HeroId.ILSA)),
            PlannedAction(ActionVerb.PLAY, golpe.primaryPhysicalId, ActionTarget.EnemyTarget(enemyId))
        ))
        val ilsaPlan = HeroTurnPlan(HeroId.ILSA, paidActions = listOf(
            PlannedAction(ActionVerb.PLAY, elo.primaryPhysicalId, ActionTarget.HeroTarget(HeroId.RHEN)),
            PlannedAction(ActionVerb.PLAY, agulha.primaryPhysicalId, ActionTarget.EnemyTarget(enemyId))
        ))
        val bothRes = GameEngine.resolveTurn(stateBoth, rhenPlan, ilsaPlan, "r1_both", config = j4)
        assertTrue("nenhuma ação deve falhar quando cada herói joga 1 Inspiração: ${bothRes.events}",
            bothRes.events.none { it is CombatDomainEvent.ActionFailed })
        val hits = bothRes.events.filterIsInstance<CombatDomainEvent.DamageDealtToEnemy>()
        assertEquals(15, hits.first { it.sourceHeroId == HeroId.ILSA }.receivedDamage)
        assertEquals(20, hits.first { it.sourceHeroId == HeroId.RHEN }.receivedDamage)

        // Segunda Inspiração do MESMO herói falha com custo no J.4.
        val stateTwoOwn = base.copy(
            rhen = base.rhen.copy(hand = listOf(clamor, clamor2), drawPile = emptyList(), discardPile = emptyList()),
            ilsa = base.ilsa.copy(hand = emptyList(), drawPile = emptyList(), discardPile = emptyList())
        )
        val twoOwnPlan = HeroTurnPlan(HeroId.RHEN, paidActions = listOf(
            PlannedAction(ActionVerb.PLAY, clamor.primaryPhysicalId, ActionTarget.HeroTarget(HeroId.ILSA)),
            PlannedAction(ActionVerb.PLAY, clamor2.primaryPhysicalId, ActionTarget.HeroTarget(HeroId.ILSA))
        ))
        val vSecond = GameEngine.validatePlannedAction(stateTwoOwn, HeroId.RHEN, twoOwnPlan, 1, twoOwnPlan.paidActions[1], j4)
        assertFalse("o plano próprio deve recusar 2ª Inspiração do mesmo herói", vSecond.isValid)

        val twoRes = GameEngine.resolveTurn(stateTwoOwn, twoOwnPlan, HeroTurnPlan(HeroId.ILSA), "r1_own2", config = j4)
        val failed = twoRes.events.filterIsInstance<CombatDomainEvent.ActionFailed>()
        assertEquals(1, failed.size)
        assertTrue(failed.single().costSpent)

        // No J.2, a regra antiga continua valendo: se ambos jogam Inspiração, a 2ª falha (limite da dupla).
        val baseJ2 = GameEngine.setupCombat("r1_j2", "a1", 101L, listOf(EnemyKind.KAEL), config = j2)
        val runaJ2 = HandStack(CardAbilityId.RUNA_DA_FISSURA, CardType.INSPIRATION, CardRank.BRONZE,
            listOf(PhysicalCard("ilsa_runa_1", HeroId.ILSA, CardAbilityId.RUNA_DA_FISSURA, CardType.INSPIRATION)))
        val eloJ2 = HandStack(CardAbilityId.ELO_INSPIRACAO, CardType.INSPIRATION, CardRank.BRONZE,
            listOf(PhysicalCard("ilsa_elo_2", HeroId.ILSA, CardAbilityId.ELO_INSPIRACAO, CardType.INSPIRATION)))
        val stateJ2 = baseJ2.copy(
            ilsa = baseJ2.ilsa.copy(hand = listOf(runaJ2, eloJ2), drawPile = emptyList(), discardPile = emptyList())
        )
        val planJ2 = HeroTurnPlan(HeroId.ILSA, paidActions = listOf(
            PlannedAction(ActionVerb.PLAY, runaJ2.primaryPhysicalId, ActionTarget.EnemyTarget(stateJ2.enemies.first().instanceId)),
            PlannedAction(ActionVerb.PLAY, eloJ2.primaryPhysicalId, ActionTarget.HeroTarget(HeroId.RHEN))
        ))
        val resJ2 = GameEngine.resolveTurn(stateJ2, HeroTurnPlan(HeroId.RHEN), planJ2, "r1_j2_res", config = j2)
        assertEquals(1, resJ2.events.filterIsInstance<CombatDomainEvent.ActionFailed>().size)
    }

    @Test
    fun initialDeckInJ4UsesNewBaseKitAndJ2StaysUnchanged() {
        val rhenJ4 = RulesetCatalogue.buildInitialDeckFor(HeroId.RHEN, j4).map { it.abilityId }.distinct()
        val ilsaJ4 = RulesetCatalogue.buildInitialDeckFor(HeroId.ILSA, j4).map { it.abilityId }.distinct()
        assertEquals(
            listOf(CardAbilityId.GOLPE_DE_FORJA, CardAbilityId.MURALHA_RUBRA, CardAbilityId.CLAMOR_DA_FORJA, CardAbilityId.PONTE_FLAMEJANTE),
            rhenJ4
        )
        assertEquals(
            listOf(CardAbilityId.AGULHA_DE_CRISTAL, CardAbilityId.ELO_DE_RESSONANCIA, CardAbilityId.VEU_ESPELHADO, CardAbilityId.PONTE_FLAMEJANTE),
            ilsaJ4
        )
        assertFalse(CardAbilityId.ELO_INSPIRACAO in RulesetCatalogue.cardsFor(j4))

        val rhenJ2 = RulesetCatalogue.buildInitialDeckFor(HeroId.RHEN, j2).map { it.abilityId }.distinct()
        val ilsaJ2 = RulesetCatalogue.buildInitialDeckFor(HeroId.ILSA, j2).map { it.abilityId }.distinct()
        assertEquals(
            listOf(CardAbilityId.IMPACTO_ALVORECER, CardAbilityId.POSTURA_LEAO, CardAbilityId.INVESTIDA_RUBRA, CardAbilityId.PONTE_FLAMEJANTE),
            rhenJ2
        )
        assertEquals(
            listOf(CardAbilityId.PRISAO_CRISTAL, CardAbilityId.ELO_INSPIRACAO, CardAbilityId.VEU_ESPELHADO, CardAbilityId.PONTE_FLAMEJANTE),
            ilsaJ2
        )
    }

    @Test
    fun j4BaseKitAcceptedAsDerivedRightWithoutWritingToCollection() {
        val emptyUnlocked = HeroId.entries.associateWith { emptySet<CardAbilityId>() }
        assertEquals(
            emptyList<String>(),
            DeckRules.validate(HeroId.RHEN, CollectionCatalogue.baseAbilities(HeroId.RHEN, j4), j4, emptyUnlocked[HeroId.RHEN])
        )
        assertEquals(
            emptyList<String>(),
            DeckRules.validate(HeroId.ILSA, CollectionCatalogue.baseAbilities(HeroId.ILSA, j4), j4, emptyUnlocked[HeroId.ILSA])
        )
        val sel = DeckSelection.defaultFor(j4)
        assertEquals(emptyList<String>(), DeckRules.validate(sel, j4, emptyUnlocked))
    }

    @Test
    fun newBaseKitNumbersMatchSection12() {
        fun spec(id: CardAbilityId, rank: CardRank) = RulesetCatalogue.cardDefinition(id, j4).spec(rank)

        // Golpe de Forja: 12 | 16; S+4 | RG; 24; S+6
        assertEquals(12, spec(CardAbilityId.GOLPE_DE_FORJA, CardRank.BRONZE).baseDamage)
        assertEquals(16 to 4, spec(CardAbilityId.GOLPE_DE_FORJA, CardRank.SILVER).let { it.baseDamage to it.syncBonusFixed })
        spec(CardAbilityId.GOLPE_DE_FORJA, CardRank.GOLD).also {
            assertTrue(it.removesGuardBeforeHit); assertEquals(24, it.baseDamage); assertEquals(6, it.syncBonusFixed)
        }

        // Muralha Rubra: Provocar; 5G | -25%; 6G; CA 6 | -35%; 8G; CA 12; Imunidade
        spec(CardAbilityId.MURALHA_RUBRA, CardRank.BRONZE).also {
            assertTrue(it.appliesProvoke); assertEquals(5, it.selfGuardGain); assertEquals(0, it.postureDamageReductionPct)
        }
        spec(CardAbilityId.MURALHA_RUBRA, CardRank.SILVER).also {
            assertTrue(it.appliesProvoke); assertEquals(25, it.postureDamageReductionPct); assertEquals(6, it.selfGuardGain); assertEquals(6, it.postureCounterAttack)
        }
        spec(CardAbilityId.MURALHA_RUBRA, CardRank.GOLD).also {
            assertTrue(it.appliesProvoke); assertEquals(35, it.postureDamageReductionPct); assertEquals(8, it.selfGuardGain); assertEquals(12, it.postureCounterAttack); assertTrue(it.appliesPostureDebuffImmunity)
        }

        // Clamor da Forja: +7 | +9; 4G | +11; 6G
        spec(CardAbilityId.CLAMOR_DA_FORJA, CardRank.BRONZE).also {
            assertEquals(7, it.rhenNextAttackBonusFixed); assertEquals(0, it.allyGuardGain)
        }
        spec(CardAbilityId.CLAMOR_DA_FORJA, CardRank.SILVER).also {
            assertEquals(9, it.rhenNextAttackBonusFixed); assertEquals(4, it.allyGuardGain)
        }
        spec(CardAbilityId.CLAMOR_DA_FORJA, CardRank.GOLD).also {
            assertEquals(11, it.rhenNextAttackBonusFixed); assertEquals(6, it.allyGuardGain)
        }

        // Agulha de Cristal: 8 | 11; S+3 | 15; Congelar; Estilhaçar
        assertEquals(8, spec(CardAbilityId.AGULHA_DE_CRISTAL, CardRank.BRONZE).baseDamage)
        assertEquals(11 to 3, spec(CardAbilityId.AGULHA_DE_CRISTAL, CardRank.SILVER).let { it.baseDamage to it.syncBonusFixed })
        spec(CardAbilityId.AGULHA_DE_CRISTAL, CardRank.GOLD).also {
            assertEquals(15, it.baseDamage); assertTrue(it.appliesFreeze); assertTrue(it.appliesShatter)
        }

        // Elo de Ressonância: +8 | promover 1 qualquer | promover 1 qualquer; +6 (sem Exílio)
        assertEquals(8, spec(CardAbilityId.ELO_DE_RESSONANCIA, CardRank.BRONZE).rhenNextAttackBonusFixed)
        spec(CardAbilityId.ELO_DE_RESSONANCIA, CardRank.SILVER).also {
            assertEquals(1, it.promotionMaxTargets); assertFalse(it.promotionOnlyBronzeTargets)
        }
        spec(CardAbilityId.ELO_DE_RESSONANCIA, CardRank.GOLD).also {
            assertEquals(1, it.promotionMaxTargets); assertFalse(it.promotionOnlyBronzeTargets); assertEquals(6, it.rhenNextAttackBonusFixed); assertFalse(it.exilesEntireStackOnPlay)
        }
    }

    @Test
    fun alternativeToRemapInJ4MatchesB4() {
        val expected = mapOf(
            CardAbilityId.IMPACTO_ALVORECER to CardAbilityId.GOLPE_DE_FORJA,
            CardAbilityId.INVESTIDA_RUBRA to CardAbilityId.GOLPE_DE_FORJA,
            CardAbilityId.CORTE_SOLAR to CardAbilityId.GOLPE_DE_FORJA,
            CardAbilityId.LAMINA_ASCENDENTE to CardAbilityId.GOLPE_DE_FORJA,
            CardAbilityId.CANHAO_DE_FORJA to CardAbilityId.GOLPE_DE_FORJA,
            CardAbilityId.NUCLEO_GIRATORIO to CardAbilityId.GOLPE_DE_FORJA,
            CardAbilityId.QUEDA_DA_BIGORNA to CardAbilityId.GOLPE_DE_FORJA,
            CardAbilityId.MARTELO_DO_COLOSSO to CardAbilityId.GOLPE_DE_FORJA,
            CardAbilityId.POSTURA_LEAO to CardAbilityId.MURALHA_RUBRA,
            CardAbilityId.BIGORNA_FIRME to CardAbilityId.MURALHA_RUBRA,
            CardAbilityId.FORNALHA_AZUL to CardAbilityId.MURALHA_RUBRA,
            CardAbilityId.ULTIMO_COMPASSO to CardAbilityId.MURALHA_RUBRA,
            CardAbilityId.BRADO_RUBRO to CardAbilityId.CLAMOR_DA_FORJA,
            CardAbilityId.PRISAO_CRISTAL to CardAbilityId.AGULHA_DE_CRISTAL,
            CardAbilityId.LANCA_DE_CRISTAL to CardAbilityId.AGULHA_DE_CRISTAL,
            CardAbilityId.NEVASCA_FINA to CardAbilityId.AGULHA_DE_CRISTAL,
            CardAbilityId.GAIOLA_DE_PRISMAS to CardAbilityId.AGULHA_DE_CRISTAL,
            CardAbilityId.SENTENCA_EM_CONTAGEM to CardAbilityId.AGULHA_DE_CRISTAL,
            CardAbilityId.GEADA_PROTETORA to CardAbilityId.VEU_ESPELHADO,
            CardAbilityId.COLMEIA_DE_LUZ to CardAbilityId.VEU_ESPELHADO,
            CardAbilityId.ESPELHO_REVERSO to CardAbilityId.VEU_ESPELHADO,
            CardAbilityId.RUNA_DA_FISSURA to CardAbilityId.ELO_DE_RESSONANCIA,
            CardAbilityId.FIO_CONDUTOR to CardAbilityId.ELO_DE_RESSONANCIA,
            CardAbilityId.IGNICAO_COMPARTILHADA to CardAbilityId.ELO_DE_RESSONANCIA,
            CardAbilityId.PONTE_DE_GEADA to CardAbilityId.PONTE_FLAMEJANTE,
            CardAbilityId.ALVORADA_DUPLA to CardAbilityId.PONTE_FLAMEJANTE
        )
        for ((card, expectedAlt) in expected) {
            assertEquals("alternativeTo no J.4 para ${card.code}", expectedAlt, RulesetCatalogue.cardDefinition(card, j4).alternativeTo)
        }
        // R2: textos das cartas de Inspiração em J.4 não citam "Rhen".
        for (id in listOf(CardAbilityId.CLAMOR_DA_FORJA, CardAbilityId.ELO_DE_RESSONANCIA, CardAbilityId.RUNA_DA_FISSURA, CardAbilityId.FIO_CONDUTOR, CardAbilityId.IGNICAO_COMPARTILHADA)) {
            val def = RulesetCatalogue.cardDefinition(id, j4)
            assertFalse("${id.code}: $def", def.ranks.values.any { "Rhen" in it.effectTextPt })
            assertNotEquals(null, def)
        }
    }
}
