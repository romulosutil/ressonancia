package br.com.ressonancia.core

import br.com.ressonancia.core.adventure.AdventureEngine
import br.com.ressonancia.core.adventure.JourneyDirector
import br.com.ressonancia.core.content.CollectionCatalogue
import br.com.ressonancia.core.content.EnemySkinCatalogue
import br.com.ressonancia.core.content.EraCatalogue
import br.com.ressonancia.core.content.JourneyDefinition
import br.com.ressonancia.core.content.JourneyBalance
import br.com.ressonancia.core.content.JourneyCatalogue
import br.com.ressonancia.core.content.JourneyConsequence
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Jornada 0.3.0 (calibration round): every integer written in a blessing text or in the consequence text of a scene must come from
 * [JourneyBalance] / [CollectionCatalogue] / the level config, the same rule [CatalogueTextNumbersContractTest] applies to the cards.
 * Only tests: a divergence is listed, never fixed here.
 */
class JourneyTextNumbersContractTest {
    private fun ints(text: String): List<Int> = Regex("[0-9]+").findAll(text).map { it.value.toInt() }.toList()

    @Test fun blessingTextsQuoteTheirOwnNumbers() {
        val expected: Map<JourneyPerkId, List<Int>> = mapOf(
            // 0.5.0: the three damage blessings became triggers (Brasa Rancorosa, Olhar do Inverno, Martelo e Bigorna).
            JourneyPerkId.DANO_RHEN to listOf(JourneyBalance.PERK_GRUDGE_NEXT_ATTACK_PCT),
            JourneyPerkId.DANO_ILSA to listOf(JourneyBalance.PERK_FROZEN_TARGET_ILSA_LINGER_TURNS, JourneyBalance.PERK_FROZEN_TARGET_ILSA_PCT),
            JourneyPerkId.DANO_DUPLA to listOf(JourneyBalance.PERK_SECOND_HIT_SAME_TARGET_PCT),
            JourneyPerkId.LUZ_FATUA to listOf(JourneyBalance.PERK_LAST_STAND_MIN_HP_PCT, JourneyBalance.PERK_LAST_STAND_HP),
            JourneyPerkId.VIDA_MAXIMA to listOf(JourneyBalance.PERK_MAX_HP, JourneyBalance.PERK_MAX_HP),
            JourneyPerkId.PONTE_FORTE to listOf(JourneyBalance.PERK_BRIDGE_FIXED),
            JourneyPerkId.ESTILHACAR_FORTE to listOf(JourneyBalance.PERK_SHATTER_BONUS_PCT),
            JourneyPerkId.CENTELHA_INICIAL to listOf(JourneyBalance.PERK_START_SPARKS),
            JourneyPerkId.GUARDA_INICIAL to listOf(JourneyBalance.PERK_START_GUARD),
            JourneyPerkId.ELO_BRONZE to listOf(JourneyBalance.PERK_ELO_BRONZE_BONUS_FIXED),
            JourneyPerkId.DUPLA_GELO_E_BRASA to listOf(JourneyBalance.PERK_FREEZE_FOLLOWUP_PCT),
            JourneyPerkId.DUPLA_PONTE_PROTETORA to listOf(JourneyBalance.PERK_BRIDGE_RECEIVED_GUARD)
        )
        assertEquals("cada bênção tem a lista de números esperada", JourneyPerkId.entries.toSet(), expected.keys)
        for ((id, numbers) in expected) assertEquals(id.code, numbers, ints(JourneyBalance.perk(id).descriptionPt))
    }

    @Test fun startingGuardTextAdmitsItOnlyLastsThroughTheFirstTurn() {
        // The Guarda zeroes when the turn changes (GameEngine step 4a), so the blessing is a turn-1 shield and the text must say so.
        val text = JourneyBalance.perk(JourneyPerkId.GUARDA_INICIAL).descriptionPt
        assertTrue(text, text.contains("primeiro turno"))
        assertTrue(text, text.contains("${JourneyBalance.PERK_START_GUARD} de Guarda"))
    }

    @Test fun blessingNumbersReachTheCombatModifiers() {
        val all = JourneyPerkId.entries
        val m = JourneyBalance.modifiersFor(3, all, 100, 90)
        // 0.5.0: no flat damage % any more; the trigger numbers travel in their own fields.
        assertEquals(0, m.rhenDamagePct)
        assertEquals(0, m.ilsaDamagePct)
        assertEquals(JourneyBalance.PERK_GRUDGE_NEXT_ATTACK_PCT, m.grudgeNextAttackPct)
        assertEquals(JourneyBalance.PERK_FROZEN_TARGET_ILSA_PCT, m.frozenTargetIlsaPct)
        assertEquals(JourneyBalance.PERK_FROZEN_TARGET_ILSA_LINGER_TURNS, m.frozenTargetIlsaLingerTurns)
        assertEquals(0, JourneyBalance.modifiersFor(3, emptyList(), 100, 90).frozenTargetIlsaLingerTurns)
        assertEquals(JourneyBalance.PERK_SECOND_HIT_SAME_TARGET_PCT, m.secondHitSameTargetPct)
        assertTrue(m.lastStand)
        assertEquals(JourneyBalance.PERK_SHATTER_BONUS_PCT, m.shatterBonusPct)
        assertEquals(JourneyBalance.PERK_ELO_BRONZE_BONUS_FIXED, m.eloBronzeBonusFixed)
        assertEquals(JourneyBalance.PERK_FREEZE_FOLLOWUP_PCT, m.freezeFollowupPct)
        assertEquals(JourneyBalance.PERK_BRIDGE_RECEIVED_GUARD, m.bridgeReceivedGuard)
        assertEquals(JourneyBalance.PERK_BRIDGE_FIXED, JourneyBalance.bridgeBonusFixed(0, all))
        assertEquals(JourneyBalance.PERK_START_SPARKS, JourneyBalance.startSparks(all))
        assertEquals(JourneyBalance.PERK_START_GUARD, JourneyBalance.startGuard(all))
    }

    /** The scene of act [index] (0-based), by state surgery: the consequence texts only depend on the act, the level and the Vida. */
    private fun sceneOf(index: Int, world: JourneyDefinition = JourneyCatalogue.world1): Pair<AdventureState, List<br.com.ressonancia.core.model.SceneOptionProposal>> {
        val a0 = AdventureEngine.createNewJourney("t_txt", "s_txt", 7L, GameMode.SOLO_BOT, HeroId.RHEN, world)
        val a = a0.copy(journey = a0.journey!!.copy(actIndex = index, level = index + 1, phase = JourneyPhase.SCENE))
        return a to AdventureEngine.currentValidatedScene(a).options
    }

    @Test fun sceneConsequenceTextsQuoteOnlyCatalogueNumbers() = checkSceneTexts(JourneyCatalogue.world1)

    /**
     * Voltéria (Etapa 4, Passo 2): the same rule, with the numbers of each skin's profile, and no promise of Diamantes (B4.3: the era is
     * not payable, the preview says "sem Diamantes nesta versão").
     */
    @Test fun volteriaSceneTextsQuoteTheProfileNumbersAndPromiseNoDiamantes() {
        assertTrue(!EraCatalogue.isPayable(JourneyCatalogue.volteria.eraId))
        checkSceneTexts(JourneyCatalogue.volteria)
    }

    private fun checkSceneTexts(world: JourneyDefinition) {
        val pays = EraCatalogue.isPayable(world.eraId)
        val problems = mutableListOf<String>()
        for (index in world.acts.indices) {
            val (adv, options) = sceneOf(index, world)
            val s = JourneyBalance.enemyScale(index + 1)
            val cfg = JourneyBalance.levelConfig(RulesetCatalogue.journeyRuleset, index + 1)
            for ((option, proposal) in world.acts[index].options.zip(options)) {
                val text = proposal.mechanicalConsequencePt
                val where = "ato ${index + 1} ${option.optionId}"
                val required = mutableListOf<String>()
                val allowed = mutableSetOf(1, 2, 3, adv.rhenHp, adv.rhenMaxHp, adv.ilsaHp, adv.ilsaMaxHp)
                for (c in option.consequences) when (c) {
                    is JourneyConsequence.Combat -> {
                        val hps = c.enemies.toSet().map {
                            when (EnemySkinCatalogue.profileOf(it)) {
                                EnemyKind.ECO_LOBO -> cfg.ecoLoboMaxHp
                                EnemyKind.SENTINELA_LASCA -> cfg.sentinelaMaxHp
                                EnemyKind.SENTINELA_ANCESTRAL -> cfg.ancestralMaxHp
                                else -> cfg.kaelMaxHp
                            }
                        }
                        hps.forEach { required += "$it de Vida"; allowed += it }
                        val reward = CollectionCatalogue.rewardFor(c.reward)
                        if (pays) { required += "$reward Diamantes"; allowed += reward }
                        else { required += JourneyDirector.FIGHT_UNPAID_ERA_PT; if (text.contains("Diamantes pela vitória")) problems += "$where: promete Diamantes" }
                        if (c.enemies.any { EnemySkinCatalogue.profileOf(it) == EnemyKind.KAEL }) {
                            required += "Fase 2 aos ${cfg.kaelMaxHp / 2}"; allowed += cfg.kaelMaxHp / 2
                            assertEquals("$where: limiar da Fase 2 = metade da Vida", cfg.kaelMaxHp / 2, cfg.kaelPhase2ThresholdHp)
                        }
                    }
                    is JourneyConsequence.HpLossPct -> {
                        required += "${c.pct}%"; allowed += c.pct
                        allowed += adv.rhenMaxHp * c.pct / 100; allowed += adv.ilsaMaxHp * c.pct / 100
                    }
                    is JourneyConsequence.Heal -> if (!c.full) {
                        required += "${JourneyBalance.PARTIAL_HEAL_PCT}%"; allowed += JourneyBalance.PARTIAL_HEAL_PCT
                        allowed += adv.rhenMaxHp * JourneyBalance.PARTIAL_HEAL_PCT / 100; allowed += adv.ilsaMaxHp * JourneyBalance.PARTIAL_HEAL_PCT / 100
                    }
                    JourneyConsequence.BridgeBonus -> { required += "+${JourneyBalance.REST_BRIDGE_BONUS_FIXED} de dano fixo"; allowed += JourneyBalance.REST_BRIDGE_BONUS_FIXED }
                    is JourneyConsequence.BonusReward -> if (pays) { val r = CollectionCatalogue.rewardFor(c.kind); required += "+$r Diamantes"; allowed += r }
                        else required += JourneyDirector.BONUS_UNPAID_ERA_PT
                    is JourneyConsequence.KaelOpeningCharge -> allowed += kotlin.math.abs(c.delta)
                    is JourneyConsequence.SetPivot -> Unit // Crônica: no number, no text
                    else -> Unit
                }
                for (r in required) if (!text.contains(r)) problems += "$where: \"$r\" ausente em \"$text\""
                for (n in ints(text)) if (n !in allowed) problems += "$where: texto cita $n sem origem no catálogo em \"$text\""
                // The enemy table the text quotes is the one of the level of the act.
                if (option.combat?.enemies?.any { EnemySkinCatalogue.profileOf(it) == EnemyKind.ECO_LOBO } == true) assertTrue(where, text.contains("${s.ecoLoboMaxHp} de Vida"))
            }
        }
        assertTrue("Divergências texto x número na jornada:\n" + problems.joinToString("\n"), problems.isEmpty())
    }

    @Test fun kaelPhaseTwoIsHalfOfTheVidaAndTheCatalogueIsMonotone() {
        val cfg = JourneyBalance.levelConfig(RulesetCatalogue.journeyRuleset, JourneyBalance.KAEL_LEVEL)
        assertEquals(JourneyBalance.kaelLevel5.maxHp, cfg.kaelMaxHp)
        assertEquals(cfg.kaelMaxHp / 2, cfg.kaelPhase2ThresholdHp)
        // Explicit integers by level: the enemy numbers never go down from one level to the next (a custom journey may use any row).
        val s = JourneyBalance.enemyScales
        assertEquals((1..s.size).toList(), s.map { it.level })
        for ((a, b) in s.zipWithNext()) {
            assertTrue("Eco-Lobo Vida", b.ecoLoboMaxHp >= a.ecoLoboMaxHp)
            assertTrue("Eco-Lobo mordida", b.ecoLoboBiteDamage >= a.ecoLoboBiteDamage - 0)
            assertTrue("Sentinela Vida", b.sentinelaMaxHp >= a.sentinelaMaxHp)
            assertTrue("Ancestral Vida", b.ancestralMaxHp >= a.ancestralMaxHp)
            assertTrue("Ancestral golpe", b.ancestralStrikeDamage >= a.ancestralStrikeDamage)
            assertTrue("Marco Ancestral", b.ancestralMarkPrimaryDamage >= a.ancestralMarkPrimaryDamage)
        }
    }
}
