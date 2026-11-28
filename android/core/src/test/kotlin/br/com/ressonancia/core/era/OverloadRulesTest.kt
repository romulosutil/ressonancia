package br.com.ressonancia.core.era

import br.com.ressonancia.core.content.EraCatalogue
import br.com.ressonancia.core.content.JourneyBalance
import br.com.ressonancia.core.content.OverloadCatalogue
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.DamageAndEffectsRules
import br.com.ressonancia.core.rules.GameEngine
import br.com.ressonancia.core.rules.HeroGuardRules
import br.com.ressonancia.core.rules.OverloadRules
import br.com.ressonancia.core.rules.PlanAssistanceRules
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Sobrecarga (W-1; Etapa 4, Passo 1, B4.5): ritmo da Rede (turnos 4, 8 e 12; a cada 2 na Fase 2 pela torção), ordem Rede -> Carga ->
 * revelação no passo 7, +25% só na primeira carta de Ataque de cada herói dentro do teto, Guarda `g − ⌊g/3⌋` em todas as fontes e na
 * prévia, a torção de Guarda na intenção só no turno de Sobrecarga, prévia = resolução = bot, salvar e carregar no meio do turno e
 * eventos emitidos uma vez. As torções por inimigo usam aqui um mapeamento só de teste (Kael e Sentinela de Lasca): os inimigos de
 * Voltéria são do Passo 2.
 */
class OverloadRulesTest {
    private val json = Json { encodeDefaults = true; ignoreUnknownKeys = true }
    private val base = RulesetCatalogue.localJourneyRuleset

    /** Luta de jornada de nível 1 na era de Voltéria, com Vida alta para atravessar 12 turnos só passando. */
    private val volteriaMods: CombatModifiers =
        JourneyBalance.modifiersFor(1, emptyList(), 999, 999, eraId = EraCatalogue.FUTURO_VOLTERIA)

    private fun fight(enemies: List<EnemyKind>, mods: CombatModifiers = volteriaMods, seed: Long = 3L): CombatState =
        GameEngine.setupCombat("ov_fight", "a1", seed, enemies, config = JourneyBalance.deriveConfig(base, mods)).copy(modifiers = mods)

    private fun cfg(state: CombatState): RulesetConfig = RulesetCatalogue.configFor(state)

    private fun withTwist(config: RulesetConfig, phase2: Map<EnemyKind, Int> = emptyMap(), intentGuard: Map<EnemyKind, Int> = emptyMap()) =
        config.copy(overload = config.overload!!.copy(phase2RiseByKind = phase2, overloadIntentGuardBonusByKind = intentGuard))

    private fun resolve(state: CombatState, rhen: HeroTurnPlan = HeroTurnPlan(HeroId.RHEN), ilsa: HeroTurnPlan = HeroTurnPlan(HeroId.ILSA),
                        config: RulesetConfig = cfg(state)): TurnResolutionResult =
        GameEngine.resolveTurn(state, rhen, ilsa, autoDiscardExcessForHeroes = setOf(HeroId.RHEN, HeroId.ILSA), config = config)

    private data class Run(val redeAtStart: List<Int>, val overloadTurns: List<Int>, val events: List<CombatDomainEvent>, val last: CombatState)

    /** Passa [turns] turnos (sem ações), anotando a Rede no início de cada turno e os turnos de Sobrecarga. [beforeTurn] mexe no estado. */
    private fun passTurns(start: CombatState, turns: Int, config: RulesetConfig? = null, beforeTurn: (Int, CombatState) -> CombatState = { _, s -> s }): Run {
        var s = start
        val rede = mutableListOf<Int>(); val over = mutableListOf<Int>(); val events = mutableListOf<CombatDomainEvent>()
        for (t in 1..turns) {
            s = beforeTurn(t, s)
            assertEquals(t, s.turnNumber)
            rede += s.gridMeter!!
            if (s.overloadThisTurn) over += t
            val r = resolve(s, config = config ?: cfg(s))
            events += r.events
            s = r.nextState
            assertEquals("turno $t", CombatPhase.PLANNING, s.phase)
        }
        return Run(rede, over, events, s)
    }

    @Test fun withoutModifierTheOverloadFallsOnTurns4_8And12AndTheMeterStaysBetween0And3() {
        val run = passTurns(fight(listOf(EnemyKind.ECO_LOBO, EnemyKind.ECO_LOBO)), 12)
        assertEquals(listOf(0, 1, 2, 3, 0, 1, 2, 3, 0, 1, 2, 3), run.redeAtStart)
        assertEquals(listOf(4, 8, 12), run.overloadTurns)
        assertTrue(run.redeAtStart.all { it in 0..3 })
        // Eventos: uma subida por turno comum, uma volta por turno de Sobrecarga, um início por turno de Sobrecarga.
        assertEquals(listOf(4, 8, 12), run.events.filterIsInstance<CombatDomainEvent.OverloadStarted>().map { it.turnNumber })
        assertEquals(9, run.events.count { it is CombatDomainEvent.GridMeterRose })
        assertEquals(List(3) { CombatDomainEvent.GridMeterReset(3, 0) }, run.events.filterIsInstance<CombatDomainEvent.GridMeterReset>())
        assertEquals(0, run.last.gridMeter)
    }

    @Test fun inPhase2WithTheRiseTwistTheOverloadComesEveryTwoTurns() {
        val twist = withTwist(cfg(fight(listOf(EnemyKind.KAEL))), phase2 = mapOf(EnemyKind.KAEL to OverloadCatalogue.PHASE2_RISE_PER_TURN))
        val halfHp: (CombatState) -> CombatState = { s -> s.copy(enemies = s.enemies.map { it.copy(hp = it.maxHp / 2) }) }

        // Fase 2 desde o turno 1.
        val fromStart = passTurns(halfHp(fight(listOf(EnemyKind.KAEL))), 10, twist)
        assertTrue(fromStart.last.enemies.single().isPhase2)
        assertEquals(listOf(0, 2, 3, 1, 3, 1, 3, 1, 3, 1), fromStart.redeAtStart)
        assertEquals(listOf(3, 5, 7, 9), fromStart.overloadTurns)
        assertTrue(fromStart.events.filterIsInstance<CombatDomainEvent.GridMeterReset>().all { it.newValue == 1 })

        // Entrada na Fase 2 no meio da luta (início do turno 5, depois da primeira Sobrecarga).
        val midFight = passTurns(fight(listOf(EnemyKind.KAEL)), 9, twist) { t, s -> if (t == 5) halfHp(s) else s }
        assertEquals(listOf(0, 1, 2, 3, 0, 2, 3, 1, 3), midFight.redeAtStart)
        assertEquals(listOf(4, 7, 9), midFight.overloadTurns)
        assertTrue((fromStart.redeAtStart + midFight.redeAtStart).all { it in 0..3 })

        // Sem a torção (catálogo vazio até o Passo 2), a Fase 2 do Kael não muda o ritmo.
        val noTwist = passTurns(halfHp(fight(listOf(EnemyKind.KAEL))), 8)
        assertEquals(listOf(0, 1, 2, 3, 0, 1, 2, 3), noTwist.redeAtStart)
    }

    @Test fun step7OrderIsRedeThenCargaThenReveal() {
        var s = fight(listOf(EnemyKind.KAEL))
        for (t in 1..3) {
            val r = resolve(s)
            val rose = r.events.indexOfFirst { it is CombatDomainEvent.GridMeterRose }
            val charge = r.events.indexOfFirst { it is CombatDomainEvent.BossChargeChanged && it.reasonPt == "+1 de Carga de fim de turno" }
            val started = r.events.indexOfFirst { it is CombatDomainEvent.TurnStarted }
            assertTrue("turno $t: $rose < $charge < $started", rose in 0 until charge && charge < started)
            if (t == 3) {
                // O turno 4 começa em Sobrecarga: o anúncio vem logo depois do início do turno.
                assertEquals(started + 1, r.events.indexOfFirst { it is CombatDomainEvent.OverloadStarted })
            }
            s = r.nextState
        }
        assertTrue(s.overloadThisTurn)
    }

    @Test fun theGuardIntentionTwistAppliesOnlyToTheIntentionRevealedForAnOverloadTurn() {
        val start = fight(listOf(EnemyKind.SENTINELA_LASCA))
        val twist = withTwist(cfg(start), intentGuard = mapOf(EnemyKind.SENTINELA_LASCA to OverloadCatalogue.OVERLOAD_INTENT_GUARD_BONUS))
        val g = twist.sentinelaGuardGain
        val announced = mutableListOf<Int>(); val gained = mutableListOf<Int>()
        var s = start
        for (t in 1..10) {
            announced += s.enemies.single().currentIntention.guardGain
            val r = resolve(s, config = twist)
            gained += r.events.filterIsInstance<CombatDomainEvent.GuardGainedByEnemy>().sumOf { it.amount }
            s = r.nextState
        }
        // A Sentinela ergue Guarda nos turnos 1, 4, 7 e 10; só o 4 é de Sobrecarga, inclusive no anúncio e na resolução.
        val expected = listOf(g, 0, 0, g + 5, 0, 0, g, 0, 0, g)
        assertEquals(expected, announced)
        assertEquals(expected, gained)
        // Sem a torção no dado, a mesma intenção fica igual.
        var plain = start
        repeat(3) { plain = resolve(plain).nextState }
        assertTrue(plain.overloadThisTurn)
        assertEquals(g, plain.enemies.single().currentIntention.guardGain)
    }

    // ---- turno de Sobrecarga com cartas ----

    private val corte = PhysicalCard("ov_corte", HeroId.RHEN, CardAbilityId.CORTE_SOLAR, CardType.ATTACK)
    private val investida = PhysicalCard("ov_investida", HeroId.RHEN, CardAbilityId.INVESTIDA_RUBRA, CardType.ATTACK)
    private val bigorna = PhysicalCard("ov_bigorna", HeroId.RHEN, CardAbilityId.BIGORNA_FIRME, CardType.POSTURE)
    private val ponte = PhysicalCard("ov_ponte", HeroId.RHEN, CardAbilityId.PONTE_FLAMEJANTE, CardType.BRIDGE)
    private val lanca = PhysicalCard("ov_lanca", HeroId.ILSA, CardAbilityId.LANCA_DE_CRISTAL, CardType.ATTACK)

    private fun stackOf(card: PhysicalCard, rank: CardRank) = HandStack(card.abilityId, card.cardType, rank, listOf(card))

    private val rhenHand = listOf(stackOf(corte, CardRank.BRONZE), stackOf(investida, CardRank.SILVER), stackOf(bigorna, CardRank.BRONZE), stackOf(ponte, CardRank.BRONZE))
    private val ilsaHand = listOf(stackOf(lanca, CardRank.BRONZE))

    /** O turno 4 (Sobrecarga) de uma luta contra dois Eco-Lobos, com mãos conhecidas e pilhas vazias. */
    private fun overloadTurn(mods: CombatModifiers = volteriaMods): CombatState {
        var s = fight(listOf(EnemyKind.ECO_LOBO, EnemyKind.ECO_LOBO), mods)
        repeat(3) { s = resolve(s).nextState }
        assertEquals(4, s.turnNumber)
        assertTrue(s.overloadThisTurn)
        assertEquals(3, s.gridMeter)
        return s.copy(
            rhen = s.rhen.copy(hand = rhenHand, drawPile = emptyList(), discardPile = emptyList()),
            ilsa = s.ilsa.copy(hand = ilsaHand, drawPile = emptyList(), discardPile = emptyList())
        )
    }

    private fun play(card: PhysicalCard, enemyId: String? = null) =
        PlannedAction(ActionVerb.PLAY, card.id, enemyId?.let { ActionTarget.EnemyTarget(it) } ?: ActionTarget.None)

    @Test fun onlyTheFirstAttackCardOfEachHeroGetsThePlus25InsideTheCap() {
        val s = overloadTurn()
        val config = cfg(s)
        val enemy = s.enemies.first()
        fun hit(st: CombatState, hero: HeroId, attack: Boolean = true, c: RulesetConfig = config) =
            DamageAndEffectsRules.computeHeroHitAgainstEnemy(st, hero, enemy, 10, isAttackCard = attack, isBridgeCard = false, removesGuardBeforeHit = false, config = c)
        val off = s.copy(overloadThisTurn = false)
        for (hero in HeroId.entries) {
            assertEquals(hit(off, hero).offensivePctApplied + 25, hit(s, hero).offensivePctApplied)
            assertTrue(hit(s, hero).breakdownPt.contains("Sobrecarga +25%"))
            // Uma carta que não é de Ataque não recebe o bônus.
            assertEquals(hit(off, hero, attack = false), hit(s, hero, attack = false))
        }
        // Rhen já gastou o dele: só Ilsa ainda recebe.
        val rhenSpent = s.copy(overloadAttackBonusSpentBy = listOf(HeroId.RHEN))
        assertEquals(hit(off, HeroId.RHEN), hit(rhenSpent, HeroId.RHEN))
        assertEquals(hit(s, HeroId.ILSA), hit(rhenSpent, HeroId.ILSA))
        // Dentro do teto de bônus percentuais.
        val capped = config.copy(offensivePctCap = 20)
        assertEquals(minOf(20, hit(off, HeroId.RHEN, c = capped).offensivePctApplied + 25), hit(s, HeroId.RHEN, c = capped).offensivePctApplied)
        assertEquals(20, hit(s, HeroId.RHEN, c = capped).offensivePctApplied)

        // Na resolução: Rhen joga duas cartas de Ataque e Ilsa uma; só a primeira de cada um muda.
        val (w1, w2) = s.enemies.map { it.instanceId }
        val rhenPlan = HeroTurnPlan(HeroId.RHEN, paidActions = listOf(play(corte, w1), play(investida, w1), PlannedAction.pass()))
        val ilsaPlan = HeroTurnPlan(HeroId.ILSA, paidActions = listOf(play(lanca, w2), PlannedAction.pass(), PlannedAction.pass()))
        fun damages(r: TurnResolutionResult, hero: HeroId) =
            r.events.filterIsInstance<CombatDomainEvent.DamageDealtToEnemy>().filter { it.sourceHeroId == hero && !it.isReaction && !it.isResonance }.map { it.rawDamage }
        val on = resolve(s, rhenPlan, ilsaPlan)
        val offResult = resolve(off, rhenPlan, ilsaPlan, config)
        val rhenOn = damages(on, HeroId.RHEN); val rhenOff = damages(offResult, HeroId.RHEN)
        assertEquals(2, rhenOn.size)
        assertTrue("$rhenOn vs $rhenOff", rhenOn[0] > rhenOff[0])
        assertEquals(rhenOff[1], rhenOn[1])
        assertTrue(damages(on, HeroId.ILSA).single() > damages(offResult, HeroId.ILSA).single())
        // Exemplo do relatório: o primeiro golpe de Rhen tem exatamente o número da prévia com o bônus.
        val preview = GameEngine.previewCardHitAgainstEnemy(s, HeroId.RHEN, rhenHand[0], s.enemies.first(), config)!!
        assertEquals(preview.rawDamage, rhenOn[0])
        println("overloadExample turn=${s.turnNumber} rede=${s.gridMeter} corteSolarBronze base=${preview.baseDamage} pct=${preview.offensivePctApplied} " +
            "raw=${rhenOn[0]} (sem Sobrecarga ${rhenOff[0]}) investidaPrata raw=${rhenOn[1]} breakdown=${preview.breakdownPt}")
        // O bônus do turno não passa para o turno seguinte.
        assertTrue(on.nextState.overloadAttackBonusSpentBy.isEmpty())
        assertFalse(on.nextState.overloadThisTurn)
    }

    private fun guardEvents(r: TurnResolutionResult) = r.events.filterIsInstance<CombatDomainEvent.GuardGainedByHero>()
    private fun reductions(r: TurnResolutionResult) = r.events.filterIsInstance<CombatDomainEvent.GuardReducedByOverload>()

    @Test fun guardLosesAThirdRoundedDownOnCardsBridgeProtectionAndSupremo() {
        // Cartas: Investida Rubra Prata (8 -> 6) e Bigorna Firme Bronze (4 -> 3).
        val s = overloadTurn()
        val (w1, _) = s.enemies.map { it.instanceId }
        val investidaRes = resolve(s, HeroTurnPlan(HeroId.RHEN, paidActions = listOf(play(investida, w1), PlannedAction.pass(), PlannedAction.pass())))
        assertEquals(listOf(6), guardEvents(investidaRes).map { it.amount })
        assertEquals(listOf(CombatDomainEvent.GuardReducedByOverload(HeroId.RHEN, 8, 6, "Investida Rubra (Prata)")), reductions(investidaRes))
        val bigornaRes = resolve(s, HeroTurnPlan(HeroId.RHEN, paidActions = listOf(play(bigorna), PlannedAction.pass(), PlannedAction.pass())))
        assertEquals(listOf(3), guardEvents(bigornaRes).map { it.amount })
        assertEquals(listOf(4 to 3), reductions(bigornaRes).map { it.gainBefore to it.gainAfter })
        // Fora da Sobrecarga, a mesma carta dá a Guarda inteira e não há evento de redução.
        val off = s.copy(overloadThisTurn = false)
        val investidaOff = resolve(off, HeroTurnPlan(HeroId.RHEN, paidActions = listOf(play(investida, w1), PlannedAction.pass(), PlannedAction.pass())), config = cfg(s))
        assertEquals(listOf(8), guardEvents(investidaOff).map { it.amount })
        assertTrue(reductions(investidaOff).isEmpty())

        // Ponte Protetora (4 -> 3 para quem recebe), com a bênção vinda pelo mesmo caminho das bênçãos.
        val withPerk = JourneyBalance.modifiersFor(1, listOf(JourneyPerkId.DUPLA_PONTE_PROTETORA), 999, 999, eraId = EraCatalogue.FUTURO_VOLTERIA)
        val sp = overloadTurn(withPerk)
        val bridgeRes = resolve(sp, HeroTurnPlan(HeroId.RHEN, paidActions = listOf(PlannedAction(ActionVerb.BRIDGE, ponte.id), PlannedAction.pass(), PlannedAction.pass())))
        val bridgeGuard = guardEvents(bridgeRes).single()
        assertEquals(HeroId.ILSA, bridgeGuard.heroId)
        assertEquals(JourneyBalance.PERK_BRIDGE_RECEIVED_GUARD - JourneyBalance.PERK_BRIDGE_RECEIVED_GUARD / 3, bridgeGuard.amount)
        assertEquals(listOf(CombatDomainEvent.GuardReducedByOverload(HeroId.ILSA, 4, 3, "Ponte Protetora")), reductions(bridgeRes))

        // Supremo de Ilsa (Guarda aos dois heróis: 15 -> 10 cada).
        val config = cfg(s)
        val ready = s.copy(ilsa = s.ilsa.copy(ultimateState = UltimateState.READY, ultimateTurnsRemaining = 2, sparks = config.sparkMeterMax))
        val ult = RulesetCatalogue.ultimateDefinition(HeroId.ILSA, config)
        val ultRes = resolve(ready, ilsa = HeroTurnPlan(HeroId.ILSA, paidActions = listOf(PlannedAction(ActionVerb.ULTIMATE, null, ActionTarget.EnemyTarget(w1)), PlannedAction.pass(), PlannedAction.pass())))
        val g = ult.allHeroesGuardGain
        assertEquals(15, g)
        assertEquals(listOf(HeroId.RHEN to 10, HeroId.ILSA to 10), guardEvents(ultRes).map { it.heroId to it.amount })
        assertEquals(listOf(15 to 10, 15 to 10), reductions(ultRes).map { it.gainBefore to it.gainAfter })
        println("overloadGuardExample investida 8->6 bigorna 4->3 ponteProtetora 4->${bridgeGuard.amount} supremo ${ult.namePt} 15->10")
    }

    @Test fun theCentralGuardGainCoversTheDawnShieldWithoutEvent() {
        val s = overloadTurn()
        val config = cfg(s)
        val shield = JourneyBalance.PERK_START_GUARD
        val reduced = HeroGuardRules.grantGuard(s, HeroId.RHEN, shield, "Escudo do Alvorecer", eventsOut = null, config = config)
        assertEquals(s.rhen.guard + shield - shield / 3, reduced.rhen.guard)
        // No turno 1 da luta (Rede 0, onde o Escudo cai de verdade) a Guarda é inteira; com lista de eventos, a redução é anunciada.
        val turn1 = fight(listOf(EnemyKind.ECO_LOBO))
        assertEquals(turn1.rhen.guard + shield, HeroGuardRules.grantGuard(turn1, HeroId.RHEN, shield, "Escudo do Alvorecer", null, config).rhen.guard)
        val events = mutableListOf<CombatDomainEvent>()
        HeroGuardRules.grantGuard(s, HeroId.ILSA, shield, "Escudo do Alvorecer", events, config)
        assertEquals(listOf(
            CombatDomainEvent.GuardGainedByHero(HeroId.ILSA, 6, s.ilsa.guard + 6, "Escudo do Alvorecer"),
            CombatDomainEvent.GuardReducedByOverload(HeroId.ILSA, 8, 6, "Escudo do Alvorecer")
        ), events)
        // Sem a regra na config, nem um turno marcado reduz nada (Presente).
        val present = RulesetCatalogue.localJourneyRuleset
        assertEquals(shield, HeroGuardRules.guardGainFor(s, shield, present))
        assertEquals(0, OverloadRules.attackBonusPct(s, HeroId.RHEN, true, present))
    }

    @Test fun previewResolutionAndBotSeeTheSameNumbersForEveryCardInAnOverloadTurn() {
        val s = overloadTurn()
        val config = cfg(s)
        val target = s.enemies.first().instanceId
        val off = s.copy(overloadThisTurn = false)
        val cards = listOf(HeroId.RHEN to rhenHand[0], HeroId.RHEN to rhenHand[1], HeroId.RHEN to rhenHand[3], HeroId.ILSA to ilsaHand[0])
        for ((hero, stack) in cards) {
            val card = stack.members.single()
            val action = play(card, target)
            val enemyBefore = s.enemies.first()
            val preview = GameEngine.previewCardHitAgainstEnemy(s, hero, stack, enemyBefore, config)!!
            val previewOff = GameEngine.previewCardHitAgainstEnemy(off, hero, stack, off.enemies.first(), config)!!
            val bot = GameEngine.simulateOwnActionForBot(s, hero, "1", action, config)
            val plan = HeroTurnPlan(hero, paidActions = listOf(action, PlannedAction.pass(), PlannedAction.pass()))
            val res = if (hero == HeroId.RHEN) resolve(s, rhen = plan) else resolve(s, ilsa = plan)
            val resolved = res.events.filterIsInstance<CombatDomainEvent.DamageDealtToEnemy>().first { it.sourceHeroId == hero }
            val botEnemy = bot.enemies.first { it.instanceId == target }
            assertEquals(card.abilityId.name, preview.receivedDamage, resolved.receivedDamage)
            assertEquals(card.abilityId.name, enemyBefore.hp - botEnemy.hp, resolved.hpLost)
            assertEquals(card.abilityId.name, preview.hpLost, resolved.hpLost)
            if (stack.cardType == CardType.ATTACK) {
                assertTrue(card.abilityId.name, preview.rawDamage > previewOff.rawDamage)
                assertEquals(listOf(hero), bot.overloadAttackBonusSpentBy)
            } else {
                assertEquals(card.abilityId.name, previewOff.rawDamage, preview.rawDamage)
            }
            // Guarda: o bot e a resolução recebem o mesmo, e a prévia da carta diz esse número.
            val gained = guardEvents(res).filter { it.heroId == hero }.sumOf { it.amount }
            assertEquals(card.abilityId.name, gained, bot.hero(hero).guard - s.hero(hero).guard)
            if (gained > 0) {
                val text = PlanAssistanceRules.evaluateCardOptions(s, hero, HeroTurnPlan(hero), stack, config).playConsequencePt
                assertTrue(text, text.contains("+$gained Guarda"))
            }
        }
        // A prévia de uma carta sem dano diz a Guarda reduzida.
        val bigornaText = PlanAssistanceRules.evaluateCardOptions(s, HeroId.RHEN, HeroTurnPlan(HeroId.RHEN), rhenHand[2], config).playConsequencePt
        assertTrue(bigornaText, bigornaText.endsWith(" Sobrecarga: 3 de Guarda em vez de 4."))
        val bigornaOff = PlanAssistanceRules.evaluateCardOptions(off, HeroId.RHEN, HeroTurnPlan(HeroId.RHEN), rhenHand[2], config).playConsequencePt
        assertFalse(bigornaOff, bigornaOff.contains("Sobrecarga"))
        val investidaOff = PlanAssistanceRules.evaluateCardOptions(off, HeroId.RHEN, HeroTurnPlan(HeroId.RHEN), rhenHand[1], config).playConsequencePt
        assertTrue(investidaOff, investidaOff.contains("+8 Guarda"))
    }

    @Test fun savingAndLoadingInTheMiddleOfAnOverloadTurnChangesNothing() {
        val s = overloadTurn()
        val config = cfg(s)
        val (w1, w2) = s.enemies.map { it.instanceId }
        val rhenPlan = HeroTurnPlan(HeroId.RHEN, paidActions = listOf(play(corte, w1), play(investida, w1), PlannedAction.pass()))
        val ilsaPlan = HeroTurnPlan(HeroId.ILSA, paidActions = listOf(play(lanca, w2), PlannedAction.pass(), PlannedAction.pass()))
        val planned = s.copy(planRhen = rhenPlan, planIlsa = ilsaPlan)
        val text = json.encodeToString(CombatState.serializer(), planned)
        assertTrue(text.contains("\"gridMeter\":3"))
        assertTrue(text.contains("\"overloadThisTurn\":true"))
        val loaded = json.decodeFromString(CombatState.serializer(), text)
        assertEquals(planned, loaded)
        val a = resolve(planned, rhenPlan, ilsaPlan)
        val b = resolve(loaded, rhenPlan, ilsaPlan)
        assertEquals(a.events, b.events)
        assertEquals(a.nextState, b.nextState)
        // Um estado com o bônus já gasto por um herói (simulação no meio do turno) também ida e volta igual.
        val midTurn = GameEngine.simulateOwnActionForBot(planned, HeroId.RHEN, "1", play(corte, w1), config)
        assertEquals(listOf(HeroId.RHEN), midTurn.overloadAttackBonusSpentBy)
        assertEquals(midTurn, json.decodeFromString(CombatState.serializer(), json.encodeToString(CombatState.serializer(), midTurn)))
    }

    @Test fun overloadEventsAreEmittedOnceAndARepeatedTurnEmitsNothing() {
        var s = fight(listOf(EnemyKind.ECO_LOBO, EnemyKind.ECO_LOBO))
        repeat(2) { s = resolve(s).nextState }
        val r3 = resolve(s)
        assertEquals(1, r3.events.count { it is CombatDomainEvent.GridMeterRose })
        assertEquals(1, r3.events.count { it is CombatDomainEvent.OverloadStarted })
        // Repetir a confirmação do mesmo turno não reemite nem mexe na Rede.
        val again = GameEngine.resolveTurn(r3.nextState, HeroTurnPlan(HeroId.RHEN), HeroTurnPlan(HeroId.ILSA), r3.resultId)
        assertTrue(again.events.isEmpty())
        assertEquals(r3.nextState, again.nextState)
        // Recarregar o estado salvo e resolver o turno 4 emite a volta da Rede uma vez.
        val reloaded = json.decodeFromString(CombatState.serializer(), json.encodeToString(CombatState.serializer(), r3.nextState))
        val r4 = resolve(reloaded)
        assertEquals(listOf(CombatDomainEvent.GridMeterReset(3, 0)), r4.events.filterIsInstance<CombatDomainEvent.GridMeterReset>())
        assertTrue(r4.events.none { it is CombatDomainEvent.OverloadStarted || it is CombatDomainEvent.GridMeterRose })
        assertNotNull(r4.headlineSummariesPt.firstOrNull { it == "A Rede voltou a 0." })
        assertTrue(r3.headlineSummariesPt.any { it.startsWith("Sobrecarga!") })
    }
}
