package br.com.ressonancia.prototype.ui

import br.com.ressonancia.core.content.EnemySkinCatalogue
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.GameEngine
import br.com.ressonancia.core.rules.PlanAssistanceRules
import br.com.ressonancia.core.rules.effects.EffectOp
import br.com.ressonancia.core.rules.effects.HeroTargetSpec
import java.io.File
import org.junit.Assert.*
import org.junit.Test

/**
 * Lote 2, trilha A2 (tela de planejamento): UX-6 (glossário), UX-8 (acessibilidade do inimigo), CG-6 (sinal "Curar"), DS-2 itens 2 e 4
 * (selo e marcas do Supremo), DS-5 (função na faixa exposta) e os achados A-6/A-7 da R2. Só funções puras: o aparelho vem depois.
 */
class PlanningGlossaryAndAccessibilityTest {
    private val rules = RulesetCatalogue.journeyRuleset

    private fun wolves(count: Int): CombatState =
        GameEngine.setupCombat("a2-glossary-$count", "a1", 20261220L, List(count) { EnemyKind.ECO_LOBO }, config = rules)

    private fun uiSourceDir(): File =
        listOf(File("src/main/kotlin/br/com/ressonancia/prototype/ui"), File("app/src/main/kotlin/br/com/ressonancia/prototype/ui"))
            .first { it.isDirectory }

    private fun stack(id: CardAbilityId, owner: HeroId): HandStack {
        val type = RulesetCatalogue.cardDefinition(id, rules).cardType
        return HandStack(id, type, CardRank.BRONZE, listOf(PhysicalCard("${id.code}-a2", owner, id, type)))
    }

    // ------------------------------------------------------------------------------------------------ UX-6

    @Test fun supremoButtonNamesTheCentelhasWhileCharging() {
        val hero = wolves(1).rhen
        val max = rules.sparkMeterMax
        assertEquals(UltimateButtonLabelPt("Centelhas", "0/$max", charging = true),
            ultimateButtonLabelPt(hero.copy(sparks = 0, ultimateState = UltimateState.INACTIVE), rules, false))
        assertEquals(UltimateButtonLabelPt("Centelhas", "2/$max", charging = true),
            ultimateButtonLabelPt(hero.copy(sparks = 2, ultimateState = UltimateState.INACTIVE), rules, partnerUltimateReady = true))
        assertEquals(UltimateButtonLabelPt("Supremo", "Próx. turno", charging = false),
            ultimateButtonLabelPt(hero.copy(sparks = max, ultimateState = UltimateState.INACTIVE), rules, false))
        assertEquals(UltimateButtonLabelPt("Supremos", "1 turno", charging = false),
            ultimateButtonLabelPt(hero.copy(ultimateState = UltimateState.READY, ultimateTurnsRemaining = 1), rules, true))
        assertEquals("2 turnos", ultimateButtonLabelPt(hero.copy(ultimateState = UltimateState.READY, ultimateTurnsRemaining = 2), rules, false).detailPt)
        // The hero card says the unit too, never "· 0/6 U" / "U pronto".
        assertEquals("· Centelhas 3/$max", heroBarUltimatePt(hero.copy(sparks = 3, ultimateState = UltimateState.INACTIVE), rules))
        assertEquals("· Supremo pronto", heroBarUltimatePt(hero.copy(ultimateState = UltimateState.READY, ultimateTurnsRemaining = 2), rules))
    }

    @Test fun queuedActionNamesTheEnemyAsTheFieldDoes() {
        val combat = wolves(2)
        val labels = combatEnemyLabelsPt(combat.enemies)
        val second = combat.enemies[1]
        val text = queuedActionTargetPt(ActionTarget.EnemyTarget(second.instanceId), combat.enemies, labels)
        assertEquals(labels.getValue(second.instanceId), text)
        assertFalse("nunca \"Alvo 2\"", text.startsWith("Alvo"))
        assertEquals("Ilsa", queuedActionTargetPt(ActionTarget.HeroTarget(HeroId.ILSA), combat.enemies, labels))
        assertEquals(second.kind.displayName, queuedActionTargetPt(ActionTarget.EnemyTarget(second.instanceId), combat.enemies, emptyMap()))
        // A boss keeps the short name of the header, not the epithet.
        val kael = GameEngine.setupCombat("a2-kael", "a1", 20261220L, listOf(EnemyKind.KAEL), config = rules).enemies.single()
        assertEquals(EnemySkinCatalogue.shortNamePt(kael.kind), queuedActionTargetPt(ActionTarget.EnemyTarget(kael.instanceId), listOf(kael),
            combatEnemyLabelsPt(listOf(kael))))
        // R-9: the short name comes from the catalogue, never from cutting at the first ",": a common enemy keeps its whole name.
        assertEquals("Eco-Lobo, o Velho", queuedActionTargetPt(ActionTarget.EnemyTarget(second.instanceId), combat.enemies,
            mapOf(second.instanceId to "Eco-Lobo, o Velho")))
        val source = File(uiSourceDir(), "CombatQuickSelection.kt").readText()
        assertFalse("sem corte por pontuação", source.contains("substringBefore(',')"))
    }

    @Test fun talkBackReadsTheArrowAsAtaca() {
        val combat = wolves(1)
        val wolf = combat.enemies.single().copy(currentIntention = EnemyIntention("bite", "Mordida",
            damageComponents = listOf(AnnouncedDamageComponent(HeroId.RHEN, 12))))
        val shown = compactEnemyIntentionPt(wolf, rules)
        assertTrue("a placa mostra a seta: $shown", shown.contains("→"))
        val spoken = enemyIntentionSpokenPt(wolf, rules)
        assertEquals("ataca Rhen com 12", spoken)
        assertFalse(spoken.contains("→"))
        val soot = wolf.copy(currentIntention = wolf.currentIntention.copy(isSpecial = true,
            damageComponents = listOf(AnnouncedDamageComponent(HeroId.ILSA, 8, appliesSoot = true))), specialMitigationPoints = 1)
        assertEquals("ataca Ilsa com 8 e aplica Fuligem, enfraquecido", enemyIntentionSpokenPt(soot, rules.copy(duoBreak = null)))
        assertEquals("intenção cancelada", enemyIntentionSpokenPt(wolf.copy(isControlledThisTurn = true), rules))
        assertEquals("ganha 6 de Guarda", enemyIntentionSpokenPt(wolf.copy(currentIntention = EnemyIntention("cover", "Cobrir", guardGain = 6)), rules))
    }

    @Test fun mGratisLeftThePlanningTexts() {
        val ui = uiSourceDir()
        // R-10: also the reference scenarios of the home screen.
        for (name in listOf("CombatDecisionDialogs.kt", "CombatTouchDrag.kt", "CoopSignals.kt", "CombatQuickSelection.kt",
            "BattlefieldStage.kt", "CombatScreen.kt", "HomeAndAdventureScreens.kt")) {
            val text = File(ui, name).readText()
            assertFalse("$name ainda diz \"M grátis\"", text.contains("M grátis"))
            assertFalse("$name ainda diz \"U pronto\"", text.contains("U pronto"))
            assertFalse("$name ainda diz \"Alvo \${\"", text.contains("\"Alvo \${"))
        }
    }

    // ------------------------------------------------------------------------------------------------ R-8

    @Test fun signalLimitHasOneSource() {
        assertTrue(coopSignalsIntroPt().startsWith("Mande até ${CoopSignalsCatalogue.MAX_PINGS_PER_PLAN} sinais"))
        val vm = File(uiSourceDir(), "RessonanciaViewModel.kt").readText()
        assertTrue(vm.contains("currentPings.size >= CoopSignalsCatalogue.MAX_PINGS_PER_PLAN"))
        assertFalse(vm.contains("currentPings.size >= 2"))
        assertFalse(File(uiSourceDir(), "CombatScreen.kt").readText().contains("Mande até 2 sinais"))
    }

    // ------------------------------------------------------------------------------------------------ UX-8

    @Test fun enemyPlateIsOneSentenceWithNameLifeAndIntention() {
        val combat = wolves(2)
        val labels = combatEnemyLabelsPt(combat.enemies)
        val wolf = combat.enemies.first().copy(hp = 55, maxHp = 55, guard = 0,
            currentIntention = EnemyIntention("bite", "Mordida", damageComponents = listOf(AnnouncedDamageComponent(HeroId.RHEN, 12))))
        val label = labels.getValue(wolf.instanceId)
        // The plate merges its own description with the intention line's spoken text (one TalkBack stop).
        val sentence = listOf(enemyPlateDescriptionPt(label, wolf), enemyIntentionSpokenPt(wolf, rules)).joinToString(", ")
        assertEquals("$label, 55 de 55, ataca Rhen com 12", sentence)
        assertTrue("rótulo do campo, como \"Eco-Lobo 1\": $label", label.matches(Regex(".+ 1")))
        // R-4: the replay sprite (not a target) speaks in words too, with no "→".
        assertEquals("$label, 55 de 55, ataca Rhen com 12", enemySpriteDescriptionPt(label, wolf, rules))
        val ui = uiSourceDir()
        assertTrue(File(ui, "EnemySceneVisuals.kt").readText().contains("Modifier.clearAndSetSemantics {}.clickable(onClick = onClick)"))
        assertTrue(File(ui, "BattlefieldStage.kt").readText().contains("Modifier.clearAndSetSemantics {}.clickable("))
        assertFalse(enemySpriteDescriptionPt(label, wolf, rules, "Quebra em Dupla").contains("→"))
        assertEquals("$label, 40 de 55, 6 de Guarda", enemyPlateDescriptionPt(label, wolf.copy(hp = 40, guard = 6)))
        assertEquals("Escolher alvo", ENEMY_TARGET_CLICK_LABEL_PT)
        // The real announced intention of a fresh fight reads the same way: the number on the plate, the hero by name.
        val real = combat.enemies.first()
        real.currentIntention.damageComponents.forEach { comp ->
            assertTrue(enemyIntentionSpokenPt(real, rules).contains("ataca ${comp.targetHeroId.displayName} com ${comp.basePlusFuriaDamage}"))
        }
    }

    // ------------------------------------------------------------------------------------------------ CG-6

    @Test fun healSignalHiddenOnlyOnScreenWhileNoCardHeals() {
        assertTrue("o enum continua com o valor (protocolo e save)", PingType.entries.any { it.name == "HEAL" })
        for (config in listOf(RulesetCatalogue.defaultRuleset, RulesetCatalogue.journeyRuleset, RulesetCatalogue.localJourneyRuleset)) {
            assertFalse("nenhuma carta cura em ${config.rulesetVersion}", rulesetHealsInCombat(config))
            val offered = PingType.entries - PingType.BREAK
            val visible = visibleCoopPings(offered, config)
            assertEquals(offered - PingType.HEAL, visible)
        }
        // R-11: read from the effect model, never from the text. A card whose text says it heals, with no heal operation, does not count.
        val base = RulesetCatalogue.cardDefinition(CardAbilityId.INVESTIDA_RUBRA, rules)
        val healText = base.copy(ranks = base.ranks.mapValues { (_, spec) -> spec.copy(effectTextPt = "Cura 6 de Vida de um aliado.") })
        val withHealText = rules.copy(cardOverrides = rules.cardOverrides + (CardAbilityId.INVESTIDA_RUBRA to healText))
        assertFalse("o texto PT não decide", rulesetHealsInCombat(withHealText))
        assertFalse(EffectOp.GainGuard(amount = 5, target = HeroTargetSpec.SELF).restoresHeroVida())
        // An operation classified as healing (here, as a stand-in, Guarda gain) is found through the compiled cards of the ruleset.
        assertTrue(rulesetHealsInCombat(rules) { it is EffectOp.GainGuard })
        assertFalse(rulesetHealsInCombat(rules) { false })
        // A "Curar" already in the plan (old save) stays listed, so the player can take it out.
        assertTrue(PingType.HEAL in visibleCoopPings(PingType.entries - PingType.BREAK, rules, chosen = listOf(PingType.HEAL)))
        val source = File(uiSourceDir(), "CoopSignals.kt").readText()
        assertFalse("sem regex de texto", source.contains("Regex(") || source.contains("effectTextPt"))
        // A partner's (or an old save's) "Curar" still has its label.
        assertEquals("Cura · em breve", PingType.HEAL.coopLabel)
    }

    // ------------------------------------------------------------------------------------------------ DS-2 (2 e 4)

    @Test fun supremoSealLightsOnlyInTheTurnItBecomesReadyAndRestsAfter() {
        val hero = wolves(1).rhen
        val lit = hero.copy(ultimateState = UltimateState.READY, ultimateTurnsRemaining = rules.ultimateWindowTurns)
        val later = hero.copy(ultimateState = UltimateState.READY, ultimateTurnsRemaining = rules.ultimateWindowTurns - 1)
        val full = hero.copy(ultimateState = UltimateState.INACTIVE, sparks = rules.sparkMeterMax)
        assertTrue(ultimateLitThisTurn(lit, rules))
        assertFalse(ultimateLitThisTurn(later, rules))
        assertFalse("medidor cheio ainda não acende: só no início do turno seguinte", ultimateLitThisTurn(full, rules))
        assertEquals(UltimateSealStage.LIGHTING, ultimateSealStage(ready = true, litThisTurn = true, reducedMotion = false))
        assertEquals("movimento reduzido: só o estado final", UltimateSealStage.RESTING,
            ultimateSealStage(ready = true, litThisTurn = true, reducedMotion = true))
        assertEquals(UltimateSealStage.RESTING, ultimateSealStage(ready = true, litThisTurn = false, reducedMotion = false))
        assertEquals(UltimateSealStage.NONE, ultimateSealStage(ready = false, litThisTurn = false, reducedMotion = false))
        // R-14: once played for (hero, turn), switching heroes in the local duo shows only the final state.
        assertEquals(UltimateSealStage.RESTING, ultimateSealStage(ready = true, litThisTurn = true, reducedMotion = false, alreadyLit = true))
        assertNotEquals(ultimateSealPlayKey(HeroId.RHEN, 3), ultimateSealPlayKey(HeroId.ILSA, 3))
        assertNotEquals(ultimateSealPlayKey(HeroId.RHEN, 3), ultimateSealPlayKey(HeroId.RHEN, 4))
        val screen = File(uiSourceDir(), "CombatScreen.kt").readText()
        assertTrue("guardado acima da barra", screen.contains("var playedUltimateSeals by rememberSaveable"))
    }

    @Test fun sixPipsKeepTheRhythmOfTheThreeActionPips() {
        // The approved action budget: 22 dp, 3 bars, gap 12% of the width.
        val three = progressPipBarWidth(22f, 3)
        assertEquals(22f, three * 3 + three * .474f * 2, .01f)
        assertEquals(.12f * 22f, three * .474f, .02f)
        val six = progressPipBarWidth(36f, 6)
        assertEquals(36f, six * 6 + six * .474f * 5, .01f)
        assertTrue("seis marcas legíveis (≥ 3 dp cada)", six >= 3f)
    }

    @Test fun supremoSealAndPipsUsePaintedSpritesAndNoVectorSeal() {
        val ui = listOf(File("src/main/kotlin/br/com/ressonancia/prototype/ui"), File("app/src/main/kotlin/br/com/ressonancia/prototype/ui"))
            .first { it.isDirectory }
        val glow = File(ui, "CombatReadyGlow.kt").readText()
        assertTrue(glow.contains("R.drawable.vfx_blessing_seal"))
        assertTrue(glow.contains("rememberVfxRenderKit()"))
        assertTrue(glow.contains("arcaneAura"))
        assertFalse("sem aro vetorial", Regex("""\bStroke\s*\(""").containsMatchIn(glow))
        assertFalse(Regex("""\bdrawLine\s*\(""").containsMatchIn(glow))
        assertFalse(glow.contains("drawCircle("))
    }

    // ------------------------------------------------------------------------------------------------ DS-5

    @Test fun fanShowsTheNameOnlyWhereTheWholePlaqueShows() {
        assertEquals(1.2f, FAN_ROLE_ICON_SCALE, 0.001f)
        assertFalse(fanCardShowsTitle(0, 6, selected = false))
        assertFalse(fanCardShowsTitle(4, 6, selected = false))
        assertTrue("a última carta fica inteira", fanCardShowsTitle(5, 6, selected = false))
        assertTrue("a selecionada sobe inteira", fanCardShowsTitle(2, 6, selected = true))
        assertTrue(fanCardShowsTitle(0, 1, selected = false))
    }

    // ------------------------------------------------------------------------------------------------ A-6 e A-7

    @Test fun rememberedTargetIsForgottenWhenTheSelectionChanges() {
        val aimed = "card-1" to "wolf-2"
        assertEquals(aimed, aimedEnemyForSelection(aimed, "card-1"))
        assertNull("outra carta", aimedEnemyForSelection(aimed, "card-2"))
        assertNull("carta desmarcada", aimedEnemyForSelection(aimed, null))
        assertNull(aimedEnemyForSelection(null, "card-1"))
    }

    @Test fun sameDamageOnEveryTargetKeepsExtrasNeutralUnlessCommon() {
        val card = stack(CardAbilityId.INVESTIDA_RUBRA, HeroId.RHEN)
        val combat = wolves(2).updateHero(HeroId.RHEN) { it.copy(hand = listOf(card)) }
        val options = PlanAssistanceRules.evaluateCardOptions(combat, HeroId.RHEN, combat.planRhen, card)
        val legal = options.enemyTargetPreviews.map { it.enemyId }.toSet()
        val (a, b) = options.enemyTargetPreviews
        val hit = a.predictedReceivedDamage
        assertEquals(hit, b.predictedReceivedDamage)
        // Only the first target would break a Guarda and have Sincronia: with no target chosen, neither extra is claimed.
        val mixed = options.copy(enemyTargetPreviews = listOf(a.copy(removesGuardBeforeHit = true, syncDamage = hit + 6),
            b.copy(removesGuardBeforeHit = false, syncDamage = null)))
        val neutral = quickCardEffectSummaryPt(card, rules, mixed, legalEnemyIds = legal)
        assertTrue(neutral, neutral.startsWith("$hit de dano"))
        assertFalse(neutral, neutral.contains("quebra Guarda"))
        assertFalse(neutral, neutral.contains("sinc."))
        // Chosen target: its own extras.
        val chosen = quickCardEffectSummaryPt(card, rules, mixed, targetEnemyId = a.enemyId, legalEnemyIds = legal)
        assertTrue(chosen, chosen.contains("quebra Guarda") && chosen.contains("+${hit + 6} c/ sinc."))
        // Shared by every target: shown.
        val common = options.copy(enemyTargetPreviews = listOf(a.copy(removesGuardBeforeHit = true, syncDamage = hit + 6),
            b.copy(removesGuardBeforeHit = true, syncDamage = hit + 6)))
        val shared = quickCardEffectSummaryPt(card, rules, common, legalEnemyIds = legal)
        assertTrue(shared, shared.contains("quebra Guarda") && shared.contains("+${hit + 6} c/ sinc."))
    }
}
