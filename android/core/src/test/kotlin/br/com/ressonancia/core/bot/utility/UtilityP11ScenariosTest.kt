package br.com.ressonancia.core.bot.utility

import br.com.ressonancia.core.content.BotUtilityCatalogue.Consideration
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.model.CardAbilityId.*
import br.com.ressonancia.core.rules.GameEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 0.6.0 Etapa 8 (B8.8): os itens da P11 como cenários fixos, montados à mão. Em cada um o bridge-7 falha e o bridge-8 acerta, e o teste
 * confere as duas coisas (exceto (5b), só rastro, e a conferência extra de (2)). Em nenhum cenário o bridge-8 escolhe um plano com uma
 * queda que outro plano avaliado evitava. O rastro de cada cenário é impresso (vai para o relatório da etapa).
 */
class UtilityP11ScenariosTest {
    private val s = UtilityScene()

    private fun report(name: String, b7: HeroTurnPlan, b8: UtilityBotPlanner.Result) {
        println("P11 $name | bridge-7: ${b7.describe()}")
        println("P11 $name | bridge-8: ${b8.plan.describe()} | quedas=${b8.chosen?.falls} U=${b8.chosen?.utility} sims=${b8.simulations}")
        b8.chosen?.let { c -> println("P11 $name | considerações: " + Consideration.entries.joinToString(", ") { "${it.code}=${c.value(it)}(${c.weighted(it)})" }) }
        for (t in b8.traces) println("P11 $name | rastro: ${t.linePt()}")
    }

    private fun assertNoAvoidableFall(b8: UtilityBotPlanner.Result) {
        val minFalls = b8.evaluated.minOf { it.falls }
        assertEquals("o bridge-8 escolheu um plano com queda evitável", minFalls, b8.chosen!!.falls)
    }

    // ---------------------------------------------------------------- (1) Último Compasso Bronze / Prata

    private fun ultimoCompasso(rank: CardRank) {
        val uc = s.stack(HeroId.RHEN, ULTIMO_COMPASSO, rank)
        val attack = s.stack(HeroId.RHEN, IMPACTO_ALVORECER, CardRank.BRONZE)
        val state = s.state(
            rhenHand = listOf(uc, attack),
            ilsaHand = listOf(s.stack(HeroId.ILSA, VEU_ESPELHADO, CardRank.BRONZE)),
            foes = listOf(UtilityScene.Foe(EnemyKind.ECO_LOBO, hp = 40, intention = s.hit(HeroId.ILSA, 10))),
            rhenHp = 60, ilsaHp = 5
        )
        val b7 = s.bridge7(state, HeroId.RHEN)
        val b8 = s.bridge8(state, HeroId.RHEN)
        report("(1) Último Compasso $rank", b7, b8)
        assertEquals("bridge-7 não joga o Último Compasso (desviar aumenta a Vida perdida somada)", -1, b7.slotOf(uc))
        assertTrue("bridge-8 joga o Último Compasso", b8.plan.slotOf(uc) >= 0)
        assertEquals("ninguém cai com o bridge-8", 0, b8.chosen!!.falls)
        assertNoAvoidableFall(b8)
    }

    @Test fun ultimoCompassoBronzeSavesIlsa() = ultimoCompasso(CardRank.BRONZE)
    @Test fun ultimoCompassoPrataSavesIlsa() = ultimoCompasso(CardRank.SILVER)

    // ---------------------------------------------------------------- (2) Fornalha antes do Ataque

    private fun fornalhaBeforeAttack(rank: CardRank) {
        val fornalha = s.stack(HeroId.RHEN, FORNALHA_AZUL, rank)
        val a1 = s.stack(HeroId.RHEN, IMPACTO_ALVORECER, CardRank.BRONZE)
        val a2 = s.stack(HeroId.RHEN, CORTE_SOLAR, CardRank.BRONZE)
        val state = s.state(
            rhenHand = listOf(a1, fornalha, a2),
            ilsaHand = listOf(s.stack(HeroId.ILSA, VEU_ESPELHADO, CardRank.BRONZE)),
            foes = listOf(UtilityScene.Foe(EnemyKind.SENTINELA_LASCA, hp = 90, intention = s.hit(HeroId.RHEN, 8)))
        )
        val b7 = s.bridge7(state, HeroId.RHEN)
        val b8 = s.bridge8(state, HeroId.RHEN)
        report("(2) Fornalha $rank", b7, b8)
        val f7 = b7.slotOf(fornalha)
        assertTrue("bridge-7: Fornalha depois dos dois Ataques ou fora do plano", f7 == -1 || (f7 > b7.slotOf(a1) && f7 > b7.slotOf(a2)))
        val f8 = b8.plan.slotOf(fornalha)
        assertTrue("bridge-8 joga a Fornalha", f8 >= 0)
        assertTrue("bridge-8: um Ataque depois da Fornalha", b8.plan.slotOf(a1) > f8 || b8.plan.slotOf(a2) > f8)
        // The bonus is consumed in the same turn: nothing pending at the reading point (it would be waste, f).
        val sim = GameEngine.stateBeforePaidSlot(state, b8.plan, b8.plan.paidActions.size)
        assertTrue("bônus da Fornalha consumido no turno", (sim.selfNextAttackBonusFixed[HeroId.RHEN] ?: 0) == 0)
        assertNoAvoidableFall(b8)
    }

    @Test fun fornalhaBronzeBeforeAnAttack() = fornalhaBeforeAttack(CardRank.BRONZE)
    @Test fun fornalhaPrataBeforeAnAttack() = fornalhaBeforeAttack(CardRank.SILVER)

    @Test
    fun fornalhaWithoutAttackAndWithoutHitIsNotPlayed() {
        val fornalha = s.stack(HeroId.RHEN, FORNALHA_AZUL, CardRank.BRONZE)
        val state = s.state(
            rhenHand = listOf(fornalha),
            ilsaHand = listOf(s.stack(HeroId.ILSA, VEU_ESPELHADO, CardRank.BRONZE)),
            foes = listOf(UtilityScene.Foe(EnemyKind.SENTINELA_LASCA, hp = 90, intention = s.hit(HeroId.ILSA, 6)))
        )
        val b8 = s.bridge8(state, HeroId.RHEN)
        report("(2) Fornalha sem Ataque", s.bridge7(state, HeroId.RHEN), b8)
        assertEquals("sem Ataque e sem golpe no Rhen, a Fornalha seria perda (f)", -1, b8.plan.slotOf(fornalha))
    }

    // ---------------------------------------------------------------- (3) Sentença em Contagem

    @Test
    fun sentencaMarksTheEnemyThatSurvives() {
        val sentenca = s.stack(HeroId.ILSA, SENTENCA_EM_CONTAGEM, CardRank.BRONZE)
        val attack = s.stack(HeroId.ILSA, PRISAO_CRISTAL, CardRank.BRONZE)
        val state = s.state(
            rhenHand = listOf(s.stack(HeroId.RHEN, POSTURA_LEAO, CardRank.BRONZE)),
            ilsaHand = listOf(sentenca, attack),
            foes = listOf(
                UtilityScene.Foe(EnemyKind.ECO_LOBO, hp = 8, intention = s.hit(HeroId.RHEN, 14)),
                UtilityScene.Foe(EnemyKind.SENTINELA_LASCA, hp = 50, intention = s.hit(HeroId.ILSA, 6))
            )
        )
        val a = state.enemies[0].instanceId
        val b = state.enemies[1].instanceId
        val b7 = s.bridge7(state, HeroId.ILSA)
        val b8 = s.bridge8(state, HeroId.ILSA)
        report("(3) Sentença", b7, b8)
        fun targetOf(plan: HeroTurnPlan, st: HandStack) = (plan.paidActions.firstOrNull { it.originPhysicalCardId == st.primaryPhysicalId }?.target as? ActionTarget.EnemyTarget)?.enemyInstanceId
        assertEquals("bridge-7 marca A (alvo de controle)", a, targetOf(b7, sentenca))
        assertEquals("bridge-7 mata A depois (marca perdida)", a, targetOf(b7, attack))
        assertEquals("bridge-8 marca B", b, targetOf(b8.plan, sentenca))
        assertEquals("bridge-8 mata A", a, targetOf(b8.plan, attack))
        assertNoAvoidableFall(b8)
    }

    // ---------------------------------------------------------------- (4) Gaiola Bronze no chefe

    @Test
    fun gaiolaBronzeCutsTheEliteCharge() {
        val gaiola = s.stack(HeroId.ILSA, GAIOLA_DE_PRISMAS, CardRank.BRONZE)
        val state = s.state(
            rhenHand = listOf(s.stack(HeroId.RHEN, POSTURA_LEAO, CardRank.BRONZE)),
            ilsaHand = listOf(gaiola),
            foes = listOf(
                UtilityScene.Foe(EnemyKind.EXECUTOR_CROMO, hp = 100, intention = s.hit(HeroId.RHEN, 10), charge = 2),
                UtilityScene.Foe(EnemyKind.DRONE_VARREDURA, hp = 20, intention = s.hit(HeroId.ILSA, 5))
            )
        )
        val elite = state.enemies[0].instanceId
        val minion = state.enemies[1].instanceId
        val b7 = s.bridge7(state, HeroId.ILSA)
        val b8 = s.bridge8(state, HeroId.ILSA)
        report("(4) Gaiola Bronze", b7, b8)
        fun target(plan: HeroTurnPlan) = (plan.paidActions.first { it.originPhysicalCardId == gaiola.primaryPhysicalId }.target as ActionTarget.EnemyTarget).enemyInstanceId
        assertEquals("bridge-7 joga a Gaiola no lacaio de menor Vida", minion, target(b7))
        assertEquals("bridge-8 joga a Gaiola no elite (corte de Carga, d)", elite, target(b8.plan))
        assertNoAvoidableFall(b8)
    }

    // ---------------------------------------------------------------- (5a) Guarda do Fio

    private fun fioGuard(rank: CardRank, hit: Int) {
        val fio = s.stack(HeroId.ILSA, FIO_CONDUTOR, rank)
        val state = s.state(
            rhenHand = listOf(s.stack(HeroId.RHEN, POSTURA_LEAO, CardRank.BRONZE), s.stack(HeroId.RHEN, PONTE_FLAMEJANTE, CardRank.GOLD)),
            ilsaHand = listOf(fio, s.stack(HeroId.ILSA, PRISAO_CRISTAL, CardRank.BRONZE)),
            foes = listOf(UtilityScene.Foe(EnemyKind.SENTINELA_LASCA, hp = 60, intention = s.hit(HeroId.RHEN, hit))),
            rhenHp = 10
        )
        val b7 = s.bridge7(state, HeroId.ILSA)
        val b8 = s.bridge8(state, HeroId.ILSA)
        report("(5a) Fio $rank", b7, b8)
        assertEquals("bridge-7 não joga o Fio", -1, b7.slotOf(fio))
        val slot = b8.plan.slotOf(fio)
        assertTrue("bridge-8 joga o Fio", slot >= 0)
        assertEquals("no Rhen", ActionTarget.HeroTarget(HeroId.RHEN), b8.plan.paidActions[slot].target)
        assertEquals("o Rhen não cai", 0, b8.chosen!!.falls)
        assertNoAvoidableFall(b8)
    }

    @Test fun fioPrataGuardSavesRhen() = fioGuard(CardRank.SILVER, hit = 12)
    @Test fun fioOuroGuardSavesRhen() = fioGuard(CardRank.GOLD, hit = 15)

    // ---------------------------------------------------------------- (5b) Ignição Ouro: só o rastro

    @Test
    fun ignicaoOuroTraceShowsThePartnerBonus() {
        val ignicao = s.stack(HeroId.ILSA, IGNICAO_COMPARTILHADA, CardRank.GOLD)
        val state = s.state(
            rhenHand = listOf(s.stack(HeroId.RHEN, IMPACTO_ALVORECER, CardRank.BRONZE), s.stack(HeroId.RHEN, POSTURA_LEAO, CardRank.BRONZE)),
            ilsaHand = listOf(ignicao, s.stack(HeroId.ILSA, VEU_ESPELHADO, CardRank.BRONZE)),
            foes = listOf(UtilityScene.Foe(EnemyKind.SENTINELA_LASCA, hp = 60, intention = s.hit(HeroId.RHEN, 6)))
        )
        val b8 = s.bridge8(state, HeroId.ILSA)
        report("(5b) Ignição Ouro", s.bridge7(state, HeroId.ILSA), b8)
        val slot = b8.plan.slotOf(ignicao)
        assertTrue("a coordenação escolhe a Ignição Ouro", slot >= 0)
        val trace = b8.traces.first { it.slot == slot + 1 }
        assertEquals(BotDecisionTrace.CHOSEN_BY_COORDINATION, trace.chosenBy)
        val ePrime = trace.topConsiderations.firstOrNull { it.id == Consideration.PARTNER_BONUS.code }
        assertTrue("(e') positiva no rastro: ${trace.linePt()}", ePrime != null && ePrime.value > 0)
    }

    // ---------------------------------------------------------------- (5c) Alvorada com Sincronia

    private fun alvoradaState(twoEnemies: Boolean): Pair<CombatState, HandStack> {
        val alvorada = s.stack(HeroId.ILSA, ALVORADA_DUPLA, CardRank.SILVER)
        val foes = mutableListOf(UtilityScene.Foe(EnemyKind.SENTINELA_LASCA, hp = 90, intention = s.hit(HeroId.RHEN, 6)))
        if (twoEnemies) foes += UtilityScene.Foe(EnemyKind.ECO_LOBO, hp = 90, intention = s.hit(HeroId.RHEN, 6))
        val base = s.state(
            rhenHand = listOf(s.stack(HeroId.RHEN, IMPACTO_ALVORECER, CardRank.BRONZE), s.stack(HeroId.RHEN, POSTURA_LEAO, CardRank.BRONZE)),
            ilsaHand = listOf(alvorada, s.stack(HeroId.ILSA, PRISAO_CRISTAL, CardRank.BRONZE), s.stack(HeroId.ILSA, LANCA_DE_CRISTAL, CardRank.BRONZE)),
            foes = foes, initiative = HeroId.RHEN, syncTracking = true
        )
        return s.withPartnerPlan(base, HeroId.RHEN, pings = listOf(PingType.ATTACK)) to alvorada
    }

    @Test
    fun alvoradaGoesToTheLastSlotWithOneEnemy() {
        val (state, alvorada) = alvoradaState(twoEnemies = false)
        val b7 = s.bridge7(state, HeroId.ILSA)
        val b8 = s.bridge8(state, HeroId.ILSA)
        report("(5c) Alvorada, 1 inimigo", b7, b8)
        assertEquals("bridge-7 joga a Alvorada no primeiro slot livre", 0, b7.slotOf(alvorada))
        assertEquals("bridge-8 põe a Alvorada no último slot pago", b8.plan.paidActions.lastIndex, b8.plan.slotOf(alvorada))
        assertTrue("(h) > 0", b8.chosen!!.value(Consideration.SYNC) > 0)
    }

    @Test
    fun alvoradaHasNoExpectedSyncWithTwoEnemies() {
        val (state, _) = alvoradaState(twoEnemies = true)
        val b8 = s.bridge8(state, HeroId.ILSA)
        report("(5c) Alvorada, 2 inimigos", s.bridge7(state, HeroId.ILSA), b8)
        assertEquals("(h) = 0 com dois inimigos vivos", 0L, b8.chosen!!.value(Consideration.SYNC))
        assertTrue(b8.evaluated.all { it.value(Consideration.SYNC) == 0L })
        assertTrue(b8.traces.all { t -> t.topConsiderations.none { it.id == Consideration.SYNC.code } })
    }

    // ---------------------------------------------------------------- (6) sem tartaruga

    /** Damage of the plan's own actions on the enemies (same executor as the resolution, before the enemies act). */
    private fun damageOf(state: CombatState, plan: HeroTurnPlan): Int {
        val after = GameEngine.stateBeforePaidSlot(state, plan, plan.paidActions.size)
        return state.enemies.sumOf { it.hp } - after.enemies.sumOf { it.hp.coerceAtLeast(0) }
    }

    @Test
    fun noTurtleAgainstKael() {
        val state = s.state(
            rhenHand = listOf(
                s.stack(HeroId.RHEN, IMPACTO_ALVORECER, CardRank.BRONZE), s.stack(HeroId.RHEN, POSTURA_LEAO, CardRank.BRONZE),
                s.stack(HeroId.RHEN, CORTE_SOLAR, CardRank.BRONZE)
            ),
            ilsaHand = listOf(s.stack(HeroId.ILSA, VEU_ESPELHADO, CardRank.BRONZE)),
            foes = listOf(UtilityScene.Foe(EnemyKind.KAEL, hp = 540, intention = s.hit(HeroId.RHEN, 12)))
        )
        val b7 = s.bridge7(state, HeroId.RHEN)
        val b8 = s.bridge8(state, HeroId.RHEN)
        report("(6) sem tartaruga", b7, b8)
        val d7 = damageOf(state, b7)
        val d8 = damageOf(state, b8.plan)
        println("P11 (6) dano bridge-7=$d7 bridge-8=$d8")
        assertTrue("dano do bridge-8 ($d8) ≥ do bridge-7 ($d7)", d8 >= d7)
    }

    @Test
    fun noTurtleAgainstKaelWithTwoDefenses() {
        val state = s.state(
            rhenHand = listOf(
                s.stack(HeroId.RHEN, IMPACTO_ALVORECER, CardRank.BRONZE), s.stack(HeroId.RHEN, POSTURA_LEAO, CardRank.BRONZE),
                s.stack(HeroId.RHEN, CORTE_SOLAR, CardRank.BRONZE), s.stack(HeroId.RHEN, BIGORNA_FIRME, CardRank.BRONZE)
            ),
            ilsaHand = listOf(s.stack(HeroId.ILSA, VEU_ESPELHADO, CardRank.BRONZE)),
            foes = listOf(UtilityScene.Foe(EnemyKind.KAEL, hp = 540, intention = s.hit(HeroId.RHEN, 12)))
        )
        val b7 = s.bridge7(state, HeroId.RHEN)
        val b8 = s.bridge8(state, HeroId.RHEN)
        report("(6) sem tartaruga, duas defesas", b7, b8)
        val d7 = damageOf(state, b7)
        val d8 = damageOf(state, b8.plan)
        println("P11 (6b) dano bridge-7=$d7 bridge-8=$d8")
        assertTrue("dano do bridge-8 ($d8) ≥ do bridge-7 ($d7)", d8 >= d7)
    }

    // ---------------------------------------------------------------- (7) pedido de promoção do parceiro (B8.14)

    @Test
    fun partnerPromotionRequestIsRespected() {
        val x = s.stack(HeroId.RHEN, IMPACTO_ALVORECER, CardRank.BRONZE)
        val base = s.state(
            rhenHand = listOf(x, s.stack(HeroId.RHEN, CORTE_SOLAR, CardRank.BRONZE), s.stack(HeroId.RHEN, INVESTIDA_RUBRA, CardRank.BRONZE)),
            ilsaHand = listOf(s.stack(HeroId.ILSA, ELO_INSPIRACAO, CardRank.SILVER), s.stack(HeroId.ILSA, VEU_ESPELHADO, CardRank.BRONZE)),
            foes = listOf(UtilityScene.Foe(EnemyKind.SENTINELA_LASCA, hp = 90, intention = s.hit(HeroId.RHEN, 6))),
            initiative = HeroId.ILSA
        )
        val state = s.withPartnerPlan(base, HeroId.ILSA, request = PromotionRequest(2, listOf(x.primaryPhysicalId)))
        val b7 = s.bridge7(state, HeroId.RHEN)
        val b8 = s.bridge8(state, HeroId.RHEN)
        report("(7) pedido de promoção", b7, b8)
        assertEquals("bridge-7 joga X na ação 1", 0, b7.slotOf(x))
        val slot = b8.plan.slotOf(x)
        assertNotEquals("bridge-8 não joga X antes da ação 2 da Ilsa (que tem a Iniciativa)", 0, slot)
        assertFalse(b8.plan.paidActions.take(1).any { it.originPhysicalCardId == x.primaryPhysicalId })
    }

    // ---------------------------------------------------------------- (P18) Sentença em Contagem contra alvo único baixo com parceiro atacando

    @Test
    fun p18SentencaAvoidsLowSingleEnemyWhenPartnerSignalsAttackAndPlaysNormallyOnBoss() {
        val sentenca = s.stack(HeroId.ILSA, SENTENCA_EM_CONTAGEM, CardRank.SILVER) // delayed 15
        val prisao = s.stack(HeroId.ILSA, PRISAO_CRISTAL, CardRank.GOLD) // 15 imediato
        val lowBase = s.state(
            rhenHand = listOf(s.stack(HeroId.RHEN, IMPACTO_ALVORECER, CardRank.BRONZE)),
            ilsaHand = listOf(sentenca, prisao),
            foes = listOf(UtilityScene.Foe(EnemyKind.ECO_LOBO, hp = 15, intention = s.idle())),
            initiative = HeroId.ILSA
        )
        // Sem sinal de ataque do parceiro, ambas matam (15 == 15) e o desempate por posição na mão (índice 0) escolhe a Sentença.
        val resNoPing = s.bridge8(s.withPartnerPlan(lowBase, HeroId.RHEN, pings = emptyList()), HeroId.ILSA)
        assertEquals("sem sinal do parceiro, desempate escolhe índice 0", 0, resNoPing.plan.slotOf(sentenca))

        // Com PingType.ATTACK, o risco de o parceiro abater antes da detonação penaliza (f) e o bot escolhe a Prisão imediata.
        val lowWithAttackPing = s.withPartnerPlan(lowBase, HeroId.RHEN, pings = listOf(PingType.ATTACK))
        val resLow = s.bridge8(lowWithAttackPing, HeroId.ILSA)
        println("P18 alvo único baixo (HP=15, ping ATTACK): ${resLow.plan.describe()}")
        assertEquals("P18: evita Sentença no único inimigo com Vida baixa quando parceiro sinaliza Atacar", -1, resLow.plan.slotOf(sentenca))
        assertTrue("P18: joga Prisão imediata", resLow.plan.slotOf(prisao) >= 0)

        // Com chefe de Vida alta (400), o parceiro não abate antes da detonação: a Sentença continua sendo jogada normalmente.
        val bossBase = s.state(
            rhenHand = listOf(s.stack(HeroId.RHEN, IMPACTO_ALVORECER, CardRank.BRONZE)),
            ilsaHand = listOf(sentenca, prisao),
            foes = listOf(UtilityScene.Foe(EnemyKind.AURORA_PERPETUA, hp = 400, intention = s.hit(HeroId.RHEN, 12))),
            initiative = HeroId.ILSA
        )
        val bossWithAttackPing = s.withPartnerPlan(bossBase, HeroId.RHEN, pings = listOf(PingType.ATTACK))
        val resBoss = s.bridge8(bossWithAttackPing, HeroId.ILSA)
        println("P18 chefe (HP=400, ping ATTACK): ${resBoss.plan.describe()}")
        assertTrue("P18: contra chefe de Vida alta, joga a Sentença normalmente", resBoss.plan.slotOf(sentenca) >= 0)
    }
}
