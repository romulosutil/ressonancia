package br.com.ressonancia.prototype.ui

import br.com.ressonancia.core.content.DeckSelection
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.GameEngine
import br.com.ressonancia.core.rules.LegalEnemyTargetPreview
import br.com.ressonancia.core.rules.PlanAssistanceRules
import org.junit.Assert.*
import org.junit.Test

/**
 * 0.6.0 Etapa 5, Passo 5: a prévia "12 · 18 em sincronia" e "10 no fim do turno" lida dos campos do motor (nenhuma conta no app), a marca
 * da Sentença nas linhas de status e no replay (os dois eventos novos projetados na cópia visual), a redução de Carga pelo
 * BossChargeChanged que já existe e a cor das partículas (P9) pela tinta do inimigo.
 */
class VolteriaCombatTextsTest {
    private val j2 = RulesetCatalogue.rulesetJ2
    private var seq = 0

    private fun stack(owner: HeroId, ability: CardAbilityId, rank: CardRank = CardRank.BRONZE): HandStack {
        val def = RulesetCatalogue.cardDefinition(ability, j2)
        return HandStack(ability, def.cardType, rank, listOf(PhysicalCard("${owner.name.lowercase()}_${ability.code}_${seq++}", owner, ability, def.cardType)))
    }

    /** A J.2 fight with empty piles, no Guarda and every intention cancelled (the enemies do nothing). */
    private fun fight(rhenHand: List<HandStack> = emptyList(), ilsaHand: List<HandStack> = emptyList(), deck: DeckSelection? = null,
        enemies: List<EnemyKind> = listOf(EnemyKind.SENTINELA_LASCA, EnemyKind.ECO_LOBO)): CombatState {
        val base = GameEngine.setupCombat("vct", "a1", 7L, enemies, config = j2, deck = deck)
        return base.copy(
            rhen = base.rhen.copy(hand = rhenHand, drawPile = emptyList(), discardPile = emptyList()),
            ilsa = base.ilsa.copy(hand = ilsaHand, drawPile = emptyList(), discardPile = emptyList()),
            enemies = base.enemies.map { it.copy(guard = 0, currentIntention = it.currentIntention.copy(isCancelled = true)) }
        )
    }

    private fun preview(enemyId: String, predicted: Int, sync: Int? = null, delayed: Int? = null) = LegalEnemyTargetPreview(
        enemyId = enemyId, enemyNamePt = "Drone", currentHp = 30, currentGuard = 0, predictedReceivedDamage = predicted,
        predictedGuardAbsorbed = 0, predictedHpLost = predicted, removesGuardBeforeHit = false, willDefeatEnemy = false,
        freezeBlockedByResistance = false, syncDamage = sync, delayedDamage = delayed)

    @Test fun thePreviewTextsComeFromTheCoreFieldsOnly() {
        assertEquals("12 · 18 em sincronia", enemyPreviewDamagePt(preview("e", 12, sync = 18)))
        assertEquals("10 no fim do turno", enemyPreviewDamagePt(preview("e", 0, delayed = 10)))
        assertEquals("8 · 10 no fim do turno", enemyPreviewDamagePt(preview("e", 8, delayed = 10)))
        assertEquals("12", enemyPreviewDamagePt(preview("e", 12)))
        assertEquals("uma carta sem Sincronia nem marca não muda o rótulo", "", enemyPreviewExtraPt(preview("e", 12)))
        assertEquals(" · 12 · 18 em sincronia", enemyPreviewExtraPt(preview("e", 12, sync = 18)))
        assertEquals("12 de dano agora; 18 se Ilsa atingir este inimigo antes, neste turno.",
            enemyPreviewDamageDescriptionPt(preview("e", 12, sync = 18), HeroId.ILSA))
        assertEquals("10 de dano no fim do turno, depois dos inimigos.", enemyPreviewDamageDescriptionPt(preview("e", 0, delayed = 10), HeroId.RHEN))
    }

    @Test fun theAlvoradaPreviewShowsBothValuesFromTheEngineAndTheDragLabelCarriesThem() {
        val alv = stack(HeroId.RHEN, CardAbilityId.ALVORADA_DUPLA)
        val s0 = fight(rhenHand = listOf(alv), deck = DeckSelection.default().withBridge(CardAbilityId.ALVORADA_DUPLA))
        val options = PlanAssistanceRules.evaluateCardOptions(s0, HeroId.RHEN, HeroTurnPlan(HeroId.RHEN), alv, j2)
        val p = options.enemyTargetPreviews.first()
        val sync = assertNotNullAndGet(p.syncDamage)
        assertEquals("${p.predictedReceivedDamage} · $sync em sincronia", enemyPreviewDamagePt(p))
        val choices = legalCombatDragChoices(alv, options, CombatDropDestination.Enemy(p.enemyId), HeroTurnPlan(HeroId.RHEN), HeroId.RHEN, j2)
        assertTrue(choices.map { it.label }.toString(),
            choices.any { it.label == "Jogar em ${p.enemyNamePt} · ${p.predictedReceivedDamage} · $sync em sincronia · 1 ação" })
    }

    @Test fun theSentencaBronzePreviewSaysTenAtTheEndOfTheTurn() {
        val sentenca = stack(HeroId.ILSA, CardAbilityId.SENTENCA_EM_CONTAGEM)
        val s0 = fight(ilsaHand = listOf(sentenca))
        val p = PlanAssistanceRules.evaluateCardOptions(s0, HeroId.ILSA, HeroTurnPlan(HeroId.ILSA), sentenca, j2).enemyTargetPreviews.first()
        assertEquals("${p.delayedDamage} no fim do turno", enemyPreviewDamagePt(p))
        assertEquals(RulesetCatalogue.cardDefinition(CardAbilityId.SENTENCA_EM_CONTAGEM, j2).spec(CardRank.BRONZE).delayedDamage, p.delayedDamage)
    }

    @Test fun theMarkShowsOnTheEnemyFromThePlayToItsDetonationInTheReplay() {
        val sentenca = stack(HeroId.ILSA, CardAbilityId.SENTENCA_EM_CONTAGEM)
        val s0 = fight(ilsaHand = listOf(sentenca))
        val target = s0.enemies.first().instanceId
        val result = GameEngine.resolveTurn(s0, HeroTurnPlan(HeroId.RHEN),
            HeroTurnPlan(HeroId.ILSA, paidActions = listOf(PlannedAction(ActionVerb.PLAY, sentenca.primaryPhysicalId, ActionTarget.EnemyTarget(target)))),
            config = j2)
        val frames = CombatPresentation.frames(result)
        val marked = frames.first { it.event is CombatDomainEvent.DelayedStrikeMarked }
        val detonated = frames.first { it.event is CombatDomainEvent.DelayedStrikeDetonated }
        assertTrue(marked.isFeatured && detonated.isFeatured)
        assertTrue(marked.index < detonated.index)
        val markedEnemy = marked.after.enemies.first { it.instanceId == target }
        assertEquals(1, markedEnemy.delayedStrikes.size)
        assertEquals("⏳ Sentença", delayedMarkChipPt(markedEnemy))
        assertEquals("⏳", delayedMarkChipPt(markedEnemy, tight = true))
        assertEquals("Sentença em Contagem de Ilsa: detona no fim do turno", delayedMarkDescriptionPt(markedEnemy))
        assertEquals("⏳ Ilsa marca ${markedEnemy.kind.displayName}", marked.title)
        // Between the play and the detonation the mark stays on every frame.
        assertTrue(frames.filter { it.index in marked.index until detonated.index }.all { f -> f.after.enemies.first { it.instanceId == target }.delayedStrikes.isNotEmpty() })
        assertTrue(detonated.after.enemies.first { it.instanceId == target }.delayedStrikes.isEmpty())
        assertEquals("⏳ Sentença em Contagem detona", detonated.title)
        // The hit of the detonation shows the mark's label, not the last card Ilsa played.
        val hit = frames.first { it.index > detonated.index && it.event is CombatDomainEvent.DamageDealtToEnemy }
        assertNull(hit.card)
        assertTrue(hit.title, hit.title.startsWith("Sentença em Contagem"))
        // The end is the engine's state, with no mark left.
        assertTrue(CombatPresentation.stateAt(result, frames, frames.size, false).enemies.all { it.delayedStrikes.isEmpty() })
        assertNull("sem marca, nenhum selo", delayedMarkChipPt(s0.enemies.first()))
    }

    @Test fun theGaiolaCargaCutReachesTheBossBarThroughTheExistingEvent() {
        val gaiola = stack(HeroId.ILSA, CardAbilityId.GAIOLA_DE_PRISMAS)
        val s0 = fight(ilsaHand = listOf(gaiola), enemies = listOf(EnemyKind.SENTINELA_ANCESTRAL))
            .let { s -> s.copy(enemies = s.enemies.map { it.copy(charge = 2) }) }
        val target = s0.enemies.single().instanceId
        val result = GameEngine.resolveTurn(s0, HeroTurnPlan(HeroId.RHEN),
            HeroTurnPlan(HeroId.ILSA, paidActions = listOf(PlannedAction(ActionVerb.PLAY, gaiola.primaryPhysicalId, ActionTarget.EnemyTarget(target)))),
            config = j2)
        val frames = CombatPresentation.frames(result)
        val cut = frames.firstOrNull { it.event is CombatDomainEvent.BossChargeChanged }
        assertNotNull("a Gaiola reduz a Carga pelo evento que já existe", cut)
        val ev = cut!!.event as CombatDomainEvent.BossChargeChanged
        assertTrue(ev.newCharge < ev.oldCharge)
        assertEquals(ev.newCharge, cut.after.enemies.single().charge)
        // The next featured beat after the cut already shows the lower Carga.
        val next = frames.firstOrNull { it.index > cut.index && it.isFeatured }
        if (next != null) assertTrue(next.before.enemies.single().charge <= ev.newCharge)
    }

    @Test fun particlesTakeTheEnemyTintAndKeepTodaysColoursWithoutOne() {
        val drone = EnemyVisualRegistry.of(EnemyKind.DRONE_VARREDURA)
        assertEquals(drone.tint!!.glow, particleTintOf(drone))
        assertEquals(VolteriaEnemyTints.byKind.getValue(EnemyKind.AURORA_PERPETUA).glow, particleTintOf(EnemyVisualRegistry.of(EnemyKind.AURORA_PERPETUA)))
        assertNull(particleTintOf(EnemyVisualRegistry.of(EnemyKind.KAEL)))
        assertNull(particleTintOf(EnemyVisualRegistry.of(EnemyKind.ECO_LOBO)))
    }

    private fun <T : Any> assertNotNullAndGet(value: T?): T {
        assertNotNull(value)
        return value!!
    }
}
