package br.com.ressonancia.prototype.ui

import br.com.ressonancia.core.content.DeckSelection
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.CardPlayTargets
import br.com.ressonancia.core.rules.GameEngine
import br.com.ressonancia.core.rules.PlanAssistanceRules
import br.com.ressonancia.core.rules.PlayTargetKind
import org.junit.Assert.*
import org.junit.Test

/**
 * As cartas do Presente (J.2) no toque e no arrasto, decididas pelas ops da carta (nunca pelo id): Runa da Fissura Bronze (só Estilhaçar)
 * mira um inimigo, Bigorna Firme vai em quem joga, a Ponte de Geada ataca um inimigo e pode ser enviada à dupla como qualquer Ponte.
 */
class PresentCardsDragTest {
    private val j2 = RulesetCatalogue.rulesetJ2

    private fun stack(id: CardAbilityId, owner: HeroId, rank: CardRank = CardRank.BRONZE, physical: String = "${id.code}-x"): HandStack {
        val type = RulesetCatalogue.cardDefinition(id, j2).cardType
        return HandStack(id, type, rank, listOf(PhysicalCard(physical, owner, id, type)))
    }

    /** Uma luta J.2 com dois Eco-Lobos e a Ponte de Geada da dupla; a mão de [owner] passa a ser só [card]. */
    private fun fightWith(owner: HeroId, card: HandStack): CombatState {
        val base = GameEngine.setupCombat("present", "a1", 20261101L, listOf(EnemyKind.ECO_LOBO, EnemyKind.ECO_LOBO), config = j2,
            deck = DeckSelection.default().withBridge(CardAbilityId.PONTE_DE_GEADA))
        return base.updateHero(owner) { it.copy(hand = listOf(card)) }
    }

    private fun drops(combat: CombatState, owner: HeroId, card: HandStack, destination: CombatDropDestination): List<CombatDragChoice> {
        val plan = combat.planFor(owner)
        val options = PlanAssistanceRules.evaluateCardOptions(combat, owner, plan, card)
        return legalCombatDragChoices(card, options, destination, plan, owner, RulesetCatalogue.configFor(combat))
    }

    private fun CombatDragChoice.action() = (command as? CombatDragCommand.Plan)?.action

    @Test fun targetKindsComeFromTheOpsOfEveryRank() {
        val expected = mapOf(
            CardAbilityId.RUNA_DA_FISSURA to listOf(PlayTargetKind.CHOSEN_ENEMY, PlayTargetKind.CHOSEN_ENEMY, PlayTargetKind.CHOSEN_ENEMY),
            CardAbilityId.BIGORNA_FIRME to listOf(PlayTargetKind.SELF, PlayTargetKind.SELF, PlayTargetKind.SELF),
            CardAbilityId.PONTE_DE_GEADA to listOf(PlayTargetKind.CHOSEN_ENEMY, PlayTargetKind.CHOSEN_ENEMY, PlayTargetKind.CHOSEN_ENEMY),
            CardAbilityId.PONTE_FLAMEJANTE to listOf(PlayTargetKind.CHOSEN_ENEMY, PlayTargetKind.CHOSEN_ENEMY, PlayTargetKind.CHOSEN_ENEMY),
            CardAbilityId.POSTURA_LEAO to listOf(PlayTargetKind.SELF, PlayTargetKind.SELF, PlayTargetKind.SELF),
            CardAbilityId.ELO_INSPIRACAO to listOf(PlayTargetKind.PARTNER, PlayTargetKind.PROMOTION, PlayTargetKind.PROMOTION),
            CardAbilityId.VEU_ESPELHADO to listOf(PlayTargetKind.CHOSEN_HERO, PlayTargetKind.CHOSEN_HERO, PlayTargetKind.SELF),
            CardAbilityId.INVESTIDA_RUBRA to listOf(PlayTargetKind.CHOSEN_ENEMY, PlayTargetKind.CHOSEN_ENEMY, PlayTargetKind.ALL_ENEMIES)
        )
        for ((id, kinds) in expected) {
            val ranks = listOf(CardRank.BRONZE, CardRank.SILVER, CardRank.GOLD)
            assertEquals(id.code, kinds, ranks.map { CardPlayTargets.kindOf(id, it, j2) })
        }
        // O alvo do botão "Escolher para este turno" sai do mesmo dado.
        assertEquals(ActionTarget.HeroTarget(HeroId.RHEN), CardPlayTargets.targetFor(PlayTargetKind.SELF, HeroId.RHEN, "e1"))
        assertEquals(ActionTarget.HeroTarget(HeroId.RHEN), CardPlayTargets.targetFor(PlayTargetKind.PARTNER, HeroId.ILSA, "e1"))
        assertEquals(ActionTarget.EnemyTarget("e1"), CardPlayTargets.targetFor(PlayTargetKind.CHOSEN_ENEMY, HeroId.ILSA, "e1"))
    }

    @Test fun runaBronzeWithOnlyShatterIsDraggedToAnEnemy() {
        val runa = stack(CardAbilityId.RUNA_DA_FISSURA, HeroId.ILSA)
        val combat = fightWith(HeroId.ILSA, runa)
        val options = PlanAssistanceRules.evaluateCardOptions(combat, HeroId.ILSA, combat.planIlsa, runa)
        assertTrue(options.playInvalidReasonPt, options.canPlay)
        assertEquals("a assistência propõe os dois inimigos", 2, options.enemyTargetPreviews.size)
        for (enemy in combat.enemies) {
            val choice = drops(combat, HeroId.ILSA, runa, CombatDropDestination.Enemy(enemy.instanceId)).single()
            assertEquals(ActionTarget.EnemyTarget(enemy.instanceId), choice.action()!!.target)
        }
        assertTrue(drops(combat, HeroId.ILSA, runa, CombatDropDestination.Self).isEmpty())
        assertTrue("não é Ponte: não vai à dupla", drops(combat, HeroId.ILSA, runa, CombatDropDestination.Partner).isEmpty())
        // a ação escolhida é válida para o motor
        val action = drops(combat, HeroId.ILSA, runa, CombatDropDestination.Enemy(combat.enemies[1].instanceId)).single().action()!!
        val result = GameEngine.validatePlannedAction(combat, HeroId.ILSA, combat.planIlsa, 0, action)
        assertTrue(result.messagePt, result.isValid)
    }

    @Test fun bigornaGoesOnWhoPlaysItAndNeverOnAnEnemy() {
        val bigorna = stack(CardAbilityId.BIGORNA_FIRME, HeroId.RHEN)
        val combat = fightWith(HeroId.RHEN, bigorna)
        val self = drops(combat, HeroId.RHEN, bigorna, CombatDropDestination.Self).single()
        assertEquals(ActionTarget.HeroTarget(HeroId.RHEN), self.action()!!.target)
        assertEquals("Usar postura · 1 ação", self.label)
        for (enemy in combat.enemies) assertTrue(drops(combat, HeroId.RHEN, bigorna, CombatDropDestination.Enemy(enemy.instanceId)).isEmpty())
        assertTrue(drops(combat, HeroId.RHEN, bigorna, CombatDropDestination.Partner).isEmpty())
    }

    @Test fun ponteDeGeadaAttacksAnEnemyAndIsSentToThePairByItsType() {
        val geada = stack(CardAbilityId.PONTE_DE_GEADA, HeroId.RHEN)
        val combat = fightWith(HeroId.RHEN, geada)
        val options = PlanAssistanceRules.evaluateCardOptions(combat, HeroId.RHEN, combat.planRhen, geada)
        assertTrue(options.isBridgeCard)
        val onEnemy = drops(combat, HeroId.RHEN, geada, CombatDropDestination.Enemy(combat.enemies[0].instanceId)).single()
        assertEquals(ActionVerb.PLAY, onEnemy.action()!!.verb)
        val toPartner = drops(combat, HeroId.RHEN, geada, CombatDropDestination.Partner)
        assertEquals(options.canSendBridge, toPartner.any { it.action()?.verb == ActionVerb.BRIDGE })
        assertTrue("a Geada pode ser enviada", options.canSendBridge)
        assertEquals(ActionTarget.HeroTarget(HeroId.ILSA), toPartner.single { it.action()?.verb == ActionVerb.BRIDGE }.action()!!.target)
    }
}
