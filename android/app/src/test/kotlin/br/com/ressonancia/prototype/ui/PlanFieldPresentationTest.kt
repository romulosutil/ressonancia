package br.com.ressonancia.prototype.ui

import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.AnnouncedThreat
import br.com.ressonancia.core.rules.AnnouncedThreatSource
import br.com.ressonancia.core.rules.EnemyForecast
import br.com.ressonancia.core.rules.EnemyPlanOutcome
import br.com.ressonancia.core.rules.ForecastAlternative
import br.com.ressonancia.core.rules.ForecastCaveat
import br.com.ressonancia.core.rules.ForecastStep
import br.com.ressonancia.core.rules.GameEngine
import br.com.ressonancia.core.rules.IntentionForecast
import br.com.ressonancia.core.rules.PlanOutcomeRules
import org.junit.Assert.*
import org.junit.Test

/**
 * Rodada 2, lote 1. L1-2 "O plano no campo" (UX-1 ≡ MOB-3 + DS-1) e L1-6 "Prenúncio do ciclo" (CG-3): a tela só formata o que
 * GameEngine.planOutcome, PlanOutcomeRules.announcedThreatOn e EnemyForecast entregam; um prenúncio incerto nunca aparece como certo.
 */
class PlanFieldPresentationTest {
    private val rules = RulesetCatalogue.journeyRuleset

    private fun outcome(hpBefore: Int = 20, guardBefore: Int = 0, hpAfter: Int = hpBefore, guardAfter: Int = guardBefore,
        falls: Boolean = false, cancelled: Boolean = false, avoided: Int = 0) =
        EnemyPlanOutcome("lobo-1", hpBefore, guardBefore, hpAfter, guardAfter, falls, cancelled, avoided)

    @Test fun untouchedEnemyHasNoGhostNorLine() {
        assertNull(enemyPlanFieldPt(outcome()))
    }

    @Test fun damageLineCarriesTheEnginesLossesAndTheSeuPlanoLabel() {
        val plan = enemyPlanFieldPt(outcome(hpBefore = 20, guardBefore = 3, hpAfter = 12, guardAfter = 0))!!
        assertEquals("Seu plano: \u22128 · \u22123 Guarda", plan.linePt)
        assertFalse(plan.strikesIntention)
        assertEquals("Seu plano: tira 8 de Vida, de 20 para 12, tira 3 de Guarda", plan.descriptionPt)
    }

    @Test fun fallingEnemyStrikesItsIntentionAndSaysWhatItAvoids() {
        val plan = enemyPlanFieldPt(outcome(hpBefore = 4, hpAfter = 0, falls = true, avoided = 12))!!
        assertEquals("Seu plano: Cai antes de agir · evita 12", plan.linePt)
        assertTrue(plan.strikesIntention)
        assertTrue(plan.descriptionPt.contains("cai antes de agir") && plan.descriptionPt.contains("evita 12 de dano anunciado"))
        // No avoided damage (a non-attacking intention): no "evita 0".
        assertEquals("Seu plano: Cai antes de agir", enemyPlanFieldPt(outcome(hpBefore = 4, hpAfter = 0, falls = true))!!.linePt)
        val cancelled = enemyPlanFieldPt(outcome(cancelled = true, avoided = 6))!!
        assertEquals("Seu plano: Intenção cancelada · evita 6", cancelled.linePt)
        assertTrue(cancelled.strikesIntention)
    }

    private fun threat(hero: HeroId, vararg sources: Pair<String, Int>) = AnnouncedThreat(hero, sources.sumOf { it.second },
        sources.map { (enemy, damage) -> AnnouncedThreatSource(enemy, "mordida", "Mordida", damage, isSpecial = false) })

    @Test fun heroThreatSaysAnunciadoAndOnlyShowsAChangeTheOwnPlanMakes() {
        assertNull(heroThreatPt("Rhen", threat(HeroId.RHEN), null))
        val two = threat(HeroId.RHEN, "lobo-1" to 12, "lobo-2" to 12)
        assertEquals("24 anunciado", heroThreatPt("Rhen", two, null)!!.shortPt)
        assertEquals("Golpes anunciados contra Rhen: 24, de 2 inimigos", heroThreatPt("Rhen", two, null)!!.descriptionPt)
        assertEquals("24 anunciado", heroThreatPt("Rhen", two, two)!!.shortPt)
        val after = threat(HeroId.RHEN, "lobo-2" to 12)
        val changed = heroThreatPt("Rhen", two, after)!!
        assertEquals("24\u219212 anunciado", changed.shortPt)
        assertEquals("Golpes anunciados contra Rhen: 24, de 2 inimigos. Com seu plano: 12", changed.descriptionPt)
        assertEquals("12 anunciado", heroThreatPt("Ilsa", threat(HeroId.ILSA, "lobo-1" to 12), null)!!.shortPt)
    }

    private val uivo = ForecastStep("uivo", "Uivo", isCharged = false)
    private val chamado = ForecastStep("chamado", "Resposta ao Chamado", isCharged = true)

    @Test fun certainForecastIsPlainAndUncertainOneIsConditional() {
        val certain = forecastLinePt(IntentionForecast("lobo-1", uivo, null, emptyList()))
        assertEquals("Depois: Uivo", certain.shortPt)
        assertTrue(certain.certain)
        assertTrue(certain.descriptionPt.endsWith("Nenhuma ação muda essa previsão"))

        val caller = IntentionForecast("lobo-2", chamado, 1, listOf(ForecastAlternative(ForecastCaveat.CALLER_FALLS, 0, uivo, null)))
        val line = forecastLinePt(caller, callerLabelPt = "Lobo Alfa")
        assertEquals("Depois: Resposta ao Chamado · se Lobo Alfa seguir de pé", line.shortPt)
        assertFalse(line.certain)
        assertTrue(line.charged)
        assertTrue(line.descriptionPt.contains("Só se Lobo Alfa seguir de pé"))

        val elite = IntentionForecast("sentinela", uivo, 3, listOf(
            ForecastAlternative(ForecastCaveat.CHARGE_CUT, 1, uivo, 4),
            ForecastAlternative(ForecastCaveat.CHARGE_CUT, 2, uivo, 5)))
        assertEquals("Depois: Uivo · golpe carregado em 3 turnos · se a Carga não for cortada", forecastLinePt(elite).shortPt)
        // The own plan already freezes it: the engine's CONTROL reading applies, still tied to the plan.
        val frozen = IntentionForecast("sentinela", chamado, 1, listOf(ForecastAlternative(ForecastCaveat.CONTROL, 0, uivo, 2)))
        val withPlan = forecastLinePt(frozen, ownPlanCancels = true)
        assertEquals("Depois: Uivo · golpe carregado em 2 turnos · com seu plano", withPlan.shortPt)
        assertFalse(withPlan.certain)
        assertEquals("Depois: Resposta ao Chamado · se não for congelado nem atordoado", forecastLinePt(frozen).shortPt)
    }

    @Test fun ownPlanReadingKeepsEveryOtherCaveat() {
        // A-1 (R2 review): the plan freezes the elite, but its Carga can still be cut. Both conditions stay.
        val elite = IntentionForecast("sentinela", chamado, 1, listOf(
            ForecastAlternative(ForecastCaveat.CONTROL, 0, uivo, 2),
            ForecastAlternative(ForecastCaveat.CHARGE_CUT, 1, uivo, 3)))
        val line = forecastLinePt(elite, ownPlanCancels = true)
        assertEquals("Depois: Uivo · golpe carregado em 2 turnos · com seu plano e se a Carga não for cortada", line.shortPt)
        assertFalse(line.certain)
        assertTrue(line.descriptionPt.endsWith("Se seu plano for cumprido e se a Carga não for cortada"))
        val caller = IntentionForecast("lobo-2", chamado, 1, listOf(
            ForecastAlternative(ForecastCaveat.CONTROL, 0, uivo, null),
            ForecastAlternative(ForecastCaveat.CALLER_FALLS, 0, uivo, null)))
        assertEquals("Depois: Uivo · com seu plano e se Lobo Alfa seguir de pé",
            forecastLinePt(caller, callerLabelPt = "Lobo Alfa", ownPlanCancels = true).shortPt)
    }

    /** Every condition the line must carry for [f]: all caveats, with CONTROL read as "com seu plano" when the plan cancels the intention. */
    private fun assertLineKeepsEveryCaveat(f: IntentionForecast, callerLabel: String?, ownPlanCancels: Boolean, where: String) {
        val line = forecastLinePt(f, callerLabel, ownPlanCancels).shortPt
        val usesPlan = ownPlanCancels && f.alternative(ForecastCaveat.CONTROL) != null
        if (usesPlan) assertTrue("$where: $line", line.contains("com seu plano"))
        for (caveat in f.alternatives.map { it.caveat }.distinct()) {
            if (usesPlan && caveat == ForecastCaveat.CONTROL) continue
            assertTrue("$where: falta \"${conditionPtOf(caveat, callerLabel)}\" em \"$line\"", line.contains(conditionPtOf(caveat, callerLabel)))
        }
        if (f.isCertain) assertFalse("$where: certo sem condição", line.contains(" · se ") || line.contains("com seu plano"))
    }

    @Test fun realJ5SentinelAndPackKeepEveryCaveatWithAndWithoutTheOwnPlan() {
        val j5 = RulesetCatalogue.rulesetJ5
        // How often each set of caveats shows up: the sweep must reach CONTROL (the "com seu plano" path) and CALLER_FALLS / CHARGE_CUT.
        val seen = mutableMapOf<Set<ForecastCaveat>, Int>()
        val setups = buildList {
            for (seed in listOf(77L, 7L, 20261220L)) {
                for (charge in 0..3) for (kind in listOf(EnemyKind.SENTINELA_ANCESTRAL, EnemyKind.EXECUTOR_CROMO))
                    add("${kind.code}-$charge-$seed" to GameEngine.setupCombat("a1-${kind.code}-$charge", "a1", seed, listOf(kind),
                        bossOpeningCharge = charge, config = j5))
                add("matilha-$seed" to GameEngine.setupCombat("a1-matilha", "a1", seed,
                    listOf(EnemyKind.LOBO_ALFA, EnemyKind.ECO_LOBO, EnemyKind.ECO_LOBO), config = j5))
            }
        }
        for ((name, start) in setups) {
            var state = start
            for (turn in 0 until 8) {
                if (state.phase != CombatPhase.PLANNING) break
                val labels = combatEnemyLabelsPt(state.enemies)
                val alfa = state.enemies.singleOrNull { it.isAlive && it.kind == EnemyKind.LOBO_ALFA }?.let { labels[it.instanceId] }
                for (f in EnemyForecast.forecast(state)) {
                    val kinds = f.alternatives.map { it.caveat }.toSet()
                    seen[kinds] = (seen[kinds] ?: 0) + 1
                    for (cancels in listOf(false, true)) assertLineKeepsEveryCaveat(f, alfa, cancels, "$name turno ${state.turnNumber}")
                }
                state = GameEngine.resolveTurn(state, HeroTurnPlan(HeroId.RHEN), HeroTurnPlan(HeroId.ILSA), "a1-$name-$turn",
                    setOf(HeroId.RHEN, HeroId.ILSA), j5).nextState
            }
        }
        println("A-1 varredura J.5: $seen")
        for (caveat in ForecastCaveat.entries) assertTrue("a varredura precisa ver $caveat: $seen", seen.keys.any { caveat in it })
    }

    @Test fun realPlanAgainstWolvesMatchesTheEngine() {
        val id = CardAbilityId.INVESTIDA_RUBRA
        val type = RulesetCatalogue.cardDefinition(id, rules).cardType
        val card = HandStack(id, type, CardRank.BRONZE, listOf(PhysicalCard("${id.code}-x", HeroId.RHEN, id, type)))
        val base = GameEngine.setupCombat("plan-field", "a1", 20261220L, List(3) { EnemyKind.ECO_LOBO }, config = rules)
            .updateHero(HeroId.RHEN) { it.copy(hand = listOf(card)) }
        val combat = base.copy(enemies = base.enemies.mapIndexed { i, e -> if (i == 0) e.copy(hp = 1) else e })
        val target = combat.enemies.first().instanceId
        val plan = HeroTurnPlan(HeroId.RHEN, paidActions = listOf(
            PlannedAction(ActionVerb.PLAY, "${id.code}-x", ActionTarget.EnemyTarget(target)), PlannedAction.pass(), PlannedAction.pass()))

        val outcome = GameEngine.planOutcome(combat, plan)
        val fields = enemyPlanFieldsPt(outcome)
        val engineTarget = outcome.enemy(target)!!
        assertTrue("o lobo com 1 de Vida cai antes de agir", engineTarget.fallsBeforeActing)
        assertEquals(setOf(target), fields.keys)
        assertEquals("Seu plano: Cai antes de agir" + (engineTarget.avoidedAnnouncedDamage.takeIf { it > 0 }?.let { " · evita $it" } ?: ""),
            fields.getValue(target).linePt)

        val before = HeroId.entries.associateWith { PlanOutcomeRules.announcedThreatOn(combat, it) }
        val threats = heroThreatsPt(before, outcome.threatAfterPlan)
        for ((hero, threat) in before) {
            val shown = threats[hero]
            if (threat.total == 0 && outcome.threatAfterPlan.getValue(hero).total == 0) assertNull(shown) else {
                assertNotNull(shown)
                assertTrue(shown!!.shortPt.startsWith("${threat.total}"))
                assertTrue(shown.shortPt.contains("anunciado"))
            }
        }

        val forecasts = EnemyForecast.forecast(combat)
        assertEquals(combat.enemies.map { it.instanceId }, forecasts.map { it.enemyInstanceId })
        val lines = forecastLinesPt(combat, forecasts, combatEnemyLabelsPt(combat.enemies))
        for (f in forecasts) {
            val line = lines.getValue(f.enemyInstanceId)
            assertTrue(line.shortPt.startsWith("Depois: ${f.next.titlePt}"))
            assertEquals(f.isCertain, line.certain)
            if (!f.isCertain) assertTrue("incerto é condicional", line.shortPt.contains(" · se "))
        }
    }

    @Test fun noForecastOutsidePlanning() {
        val combat = GameEngine.setupCombat("plan-field-2", "a1", 7L, listOf(EnemyKind.ECO_LOBO), config = rules)
        assertTrue(EnemyForecast.forecast(combat.copy(phase = CombatPhase.AWAITING_EXCESS_DISCARD)).isEmpty())
    }
}
