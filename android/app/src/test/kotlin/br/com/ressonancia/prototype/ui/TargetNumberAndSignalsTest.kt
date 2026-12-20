package br.com.ressonancia.prototype.ui

import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.GameEngine
import br.com.ressonancia.core.rules.PlanAssistanceRules
import org.junit.Assert.*
import org.junit.Test

/**
 * Lote 1 da rodada 2 do time de gameplay.
 * L1-1 (UX-2 + A8): o número junto ao ◎ é o `predictedReceivedDamage` do motor para aquele alvo, e o resumo rápido lê o alvo escolhido
 * (nunca o primeiro inimigo por padrão). L1-3 (UX-3 + UX-5): sinais públicos do parceiro e o botão de confirmar honesto.
 */
class TargetNumberAndSignalsTest {
    private val rules = RulesetCatalogue.journeyRuleset

    private fun stack(id: CardAbilityId, owner: HeroId, rank: CardRank = CardRank.BRONZE): HandStack {
        val type = RulesetCatalogue.cardDefinition(id, rules).cardType
        return HandStack(id, type, rank, listOf(PhysicalCard("${id.code}-x", owner, id, type)))
    }

    private fun fight(enemies: Int, card: HandStack): CombatState =
        GameEngine.setupCombat("target-number-$enemies", "a1", 20261220L, List(enemies) { EnemyKind.ECO_LOBO }, config = rules)
            .updateHero(HeroId.RHEN) { it.copy(hand = listOf(card)) }

    private fun legalEnemies(combat: CombatState, card: HandStack) =
        PlanAssistanceRules.evaluateCardOptions(combat, HeroId.RHEN, combat.planRhen, card).let { options ->
            options to options.enemyTargetPreviews.map { it.enemyId }.filter { id ->
                legalCombatDragChoices(card, options, CombatDropDestination.Enemy(id), combat.planRhen, HeroId.RHEN, rules).isNotEmpty()
            }.toSet()
        }

    @Test fun chipShowsTheEnginesReceivedDamageOnEveryTargetWithTwoAndThreeEnemies() {
        val card = stack(CardAbilityId.INVESTIDA_RUBRA, HeroId.RHEN)
        for (count in listOf(2, 3)) {
            val base = fight(count, card)
            // The last enemy is about to fall, so "cai" must come from the engine's willDefeatEnemy, not from a UI sum.
            val combat = base.copy(enemies = base.enemies.mapIndexed { i, e -> if (i == base.enemies.lastIndex) e.copy(hp = 1) else e })
            val (options, legal) = legalEnemies(combat, card)
            assertEquals("um alvo por inimigo vivo ($count)", combat.enemies.map { it.instanceId }.toSet(), legal)
            val chips = enemyTargetOutcomesPt(options, legal)
            assertEquals(legal, chips.keys)
            for (preview in options.enemyTargetPreviews) {
                assertTrue("o motor prevê dano em ${preview.enemyId}", preview.predictedReceivedDamage > 0)
                val expected = "\u2212${preview.predictedReceivedDamage}" + if (preview.willDefeatEnemy) " · cai" else ""
                assertEquals("chip = predictedReceivedDamage ($count inimigos)", expected, chips.getValue(preview.enemyId).shortPt)
                assertEquals("◎ $expected", enemyTargetChipTextPt(chips[preview.enemyId], compact = true))
                assertTrue(enemyTargetChipDescriptionPt(chips[preview.enemyId])
                    .startsWith("Escolher alvo, ${preview.predictedReceivedDamage} de dano"))
            }
            assertTrue("o inimigo com 1 de Vida cai", chips.getValue(combat.enemies.last().instanceId).shortPt.endsWith(" · cai"))
            assertFalse(chips.getValue(combat.enemies.first().instanceId).shortPt.endsWith(" · cai"))
        }
    }

    @Test fun chipKeepsThePlainMarkWithoutANumberAndOnlyForLegalTargets() {
        assertEquals("◎", enemyTargetChipTextPt(null, compact = true))
        assertEquals("◎ Alvo", enemyTargetChipTextPt(null, compact = false))
        assertEquals("Escolher alvo", enemyTargetChipDescriptionPt(null))
        val card = stack(CardAbilityId.INVESTIDA_RUBRA, HeroId.RHEN)
        val (options, legal) = legalEnemies(fight(3, card), card)
        val onlyOne = setOf(legal.first())
        assertEquals(onlyOne, enemyTargetOutcomesPt(options, onlyOne).keys)
        assertTrue(enemyTargetOutcomesPt(null, legal).isEmpty())
        // A control/defense card with no damage keeps the plain ◎ (no invented number).
        val zero = options.enemyTargetPreviews.first().copy(predictedReceivedDamage = 0, delayedDamage = null)
        assertNull(enemyTargetOutcomePt(zero))
        assertEquals("10 no fim", enemyTargetOutcomePt(zero.copy(delayedDamage = 10))!!.shortPt)
    }

    @Test fun quickSummaryReadsTheChosenTargetNotTheFirstEnemy() {
        val card = stack(CardAbilityId.INVESTIDA_RUBRA, HeroId.RHEN)
        val (real, legal) = legalEnemies(fight(2, card), card)
        // Make the two targets differ (e.g. one weakened): the summary must follow the target, not the list order.
        val first = real.enemyTargetPreviews[0]
        val second = real.enemyTargetPreviews[1].let { it.copy(predictedReceivedDamage = it.predictedReceivedDamage + 5) }
        val options = real.copy(enemyTargetPreviews = listOf(first, second))
        assertTrue(quickCardEffectSummaryPt(card, rules, options, targetEnemyId = second.enemyId, legalEnemyIds = legal)
            .startsWith("${second.predictedReceivedDamage} de dano"))
        assertTrue(quickCardEffectSummaryPt(card, rules, options, targetEnemyId = first.enemyId, legalEnemyIds = legal)
            .startsWith("${first.predictedReceivedDamage} de dano"))
        // Only one legal target: its own number.
        assertTrue(quickCardEffectSummaryPt(card, rules, options, legalEnemyIds = setOf(second.enemyId))
            .startsWith("${second.predictedReceivedDamage} de dano"))
        // No choice yet and two different values: the range, never the first enemy's value alone.
        assertEquals("${first.predictedReceivedDamage} a ${second.predictedReceivedDamage} de dano",
            quickCardEffectSummaryPt(card, rules, options, legalEnemyIds = legal))
        // Same value on every target: that value.
        assertTrue(quickCardEffectSummaryPt(card, rules, real, legalEnemyIds = legal)
            .startsWith("${first.predictedReceivedDamage} de dano"))
    }

    @Test fun confirmSaysPassarAVezQuietlyOnlyWithAnEmptyPlan() {
        val empty = combatConfirmLabelPt(0, hasFreeMove = false, fallen = false, waitingLabel = null, heroNamePt = "Rhen")
        assertEquals(CombatConfirmLabelPt("Passar a vez", GameActionEmphasis.SECONDARY), empty)
        assertEquals(CombatConfirmLabelPt("Lutar", GameActionEmphasis.PRIMARY), combatConfirmLabelPt(1, false, false, null, "Rhen"))
        assertEquals(CombatConfirmLabelPt("Lutar", GameActionEmphasis.PRIMARY), combatConfirmLabelPt(3, true, false, null, "Rhen"))
        assertEquals(CombatConfirmLabelPt("Confirmar", GameActionEmphasis.PRIMARY), combatConfirmLabelPt(0, true, false, null, "Rhen"))
        assertEquals("Rhen caiu", combatConfirmLabelPt(0, false, true, null, "Rhen").textPt)
        assertEquals("Aguardando", combatConfirmLabelPt(0, false, false, "Aguardando", "Rhen").textPt)
        for (label in listOf(empty.textPt, "Lutar", "Confirmar")) assertFalse(label, label.contains("◆"))
    }

    @Test fun partnerSignalsComeOnlyFromThePublicStateAndReadInFull() {
        val card = stack(CardAbilityId.INVESTIDA_RUBRA, HeroId.RHEN)
        val combat = fight(2, card)
        assertTrue(partnerSignalLinesPt(combat.publicPartnerStateFor(HeroId.ILSA)).isEmpty())
        assertNull(partnerSignalChipPt(combat.publicPartnerStateFor(HeroId.ILSA)))
        // Rhen planned first: an attack (secret) and two public signals.
        val enemy = combat.enemies.first().instanceId
        val planned = combat.copy(planRhen = combat.planRhen.copy(
            paidActions = listOf(PlannedAction(ActionVerb.PLAY, card.primaryPhysicalId, ActionTarget.EnemyTarget(enemy))),
            pings = listOf(PingType.ATTACK, PingType.DEFEND)))
        val publicRhen = planned.publicPartnerStateFor(HeroId.ILSA)
        assertEquals(listOf("Vou atacar", "Vou proteger"), partnerSignalLinesPt(publicRhen))
        val chip = partnerSignalChipPt(publicRhen)!!
        assertEquals("Vou atacar +1", chip.shortPt)
        assertEquals("Rhen sinalizou: Vou atacar, Vou proteger", chip.spokenPt)
        val all = partnerSignalLinesPt(publicRhen).joinToString() + chip.spokenPt
        assertFalse("o plano secreto nunca aparece", all.contains(card.primaryPhysicalId) || all.contains("Investida"))
    }

    @Test fun actionPipsReadAsTheTextGuideSays() {
        assertEquals("3 ações disponíveis", actionBudgetDescriptionPt(3))
        assertEquals("1 ação disponível", actionBudgetDescriptionPt(1))
        assertEquals("Sem ações disponíveis", actionBudgetDescriptionPt(0))
    }
}
