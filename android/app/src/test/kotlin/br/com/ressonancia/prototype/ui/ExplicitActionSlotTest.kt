package br.com.ressonancia.prototype.ui

import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.GameEngine
import br.com.ressonancia.prototype.persistence.SaveRepository
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ExplicitActionSlotTest {
    @get:Rule val temp = TemporaryFolder()

    @Test fun secondActionCanBePlannedFirstAndKeepsItsPositionAfterReload() {
        val dir = temp.newFolder("gap")
        val vm = RessonanciaViewModel(SaveRepository(dir))
        vm.startReferenceScenario("VISUAL_COMBAT", GameMode.SOLO_BOT, HeroId.RHEN)
        val before = vm.uiState.value.activeCombat!!
        val attack = before.rhen.hand.first { it.cardType == CardType.ATTACK }
        val chosen = PlannedAction(ActionVerb.PLAY, attack.primaryPhysicalId,
            ActionTarget.EnemyTarget(before.enemies.single().instanceId))
        assertTrue(vm.setPlannedActionInSlot(1, chosen).isValid)
        val restored = RessonanciaViewModel(SaveRepository(dir)).uiState.value.activeCombat!!
        val actions = restored.planRhen.normalizedPaidActions()
        assertEquals(ActionVerb.PASS, actions[0].verb)
        assertEquals(chosen, actions[1])
        assertEquals(ActionVerb.PASS, actions[2].verb)
        assertEquals(before.rhen.hand, restored.rhen.hand)
        assertEquals(before.enemies, restored.enemies)
        assertEquals(before.rng, restored.rng)
        assertTrue(GameEngine.preview(restored, restored.planRhen).actionPreviews[1].isValidInPreview)
    }

    @Test fun secondActionAfterPostureUsesTheMergedPhysicalAttackWithoutReplacingFirstAction() {
        val vm = RessonanciaViewModel(SaveRepository(temp.newFolder("posture")))
        vm.startReferenceScenario("VISUAL_COMBAT", GameMode.SOLO_BOT, HeroId.RHEN)
        val before = vm.uiState.value.activeCombat!!
        val posture = before.rhen.hand.first { it.abilityId == CardAbilityId.POSTURA_LEAO }
        val first = PlannedAction(ActionVerb.PLAY, posture.primaryPhysicalId, ActionTarget.HeroTarget(HeroId.RHEN))
        assertTrue(vm.setPlannedActionInSlot(0, first).isValid)
        val current = vm.uiState.value.activeCombat!!
        val attack = GameEngine.preview(current, current.planRhen).simulatedHandAfterPlan
            .first { it.abilityId == CardAbilityId.IMPACTO_ALVORECER }
        assertEquals(CardRank.SILVER, attack.rank)
        val second = PlannedAction(ActionVerb.PLAY, attack.primaryPhysicalId,
            ActionTarget.EnemyTarget(before.enemies.single().instanceId))
        assertTrue(vm.setPlannedActionInSlot(1, second).isValid)
        val planned = vm.uiState.value.activeCombat!!
        assertEquals(first, planned.planRhen.normalizedPaidActions()[0])
        assertEquals(second, planned.planRhen.normalizedPaidActions()[1])
        assertEquals(before.enemies, planned.enemies)
        assertEquals(before.rhen.hand, planned.rhen.hand)
        assertTrue(GameEngine.preview(planned, planned.planRhen).actionPreviews[1].isValidInPreview)
    }
}
