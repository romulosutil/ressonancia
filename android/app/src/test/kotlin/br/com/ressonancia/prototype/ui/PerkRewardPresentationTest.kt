package br.com.ressonancia.prototype.ui

import br.com.ressonancia.core.content.JourneyBalance
import br.com.ressonancia.core.model.JourneyPerkId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * JVM tests for [PerkRewardScreen] presentation helpers:
 * - all [JourneyPerkId.entries] mapped in [perkHeadlineEffectPt] using [JourneyBalance] constants;
 * - 3D reveal/flip timing curves, responsive 3-column vs 1.5x layout switch, and TalkBack semantics.
 */
class PerkRewardPresentationTest {

    @Test
    fun allPerkIdsHaveHeadlineWithExactJourneyBalanceConstantsAndShortLength() {
        val bridgeDefault = "Ponte Flamejante"
        val bridgeAlt = "Alvorada Dupla"

        val expectedNumbersByPerk: Map<JourneyPerkId, List<Int>> = mapOf(
            JourneyPerkId.DANO_RHEN to listOf(JourneyBalance.PERK_GRUDGE_NEXT_ATTACK_PCT),
            JourneyPerkId.DANO_ILSA to listOf(
                JourneyBalance.PERK_FROZEN_TARGET_ILSA_PCT,
                JourneyBalance.PERK_FROZEN_TARGET_ILSA_LINGER_TURNS
            ),
            JourneyPerkId.DANO_DUPLA to listOf(JourneyBalance.PERK_SECOND_HIT_SAME_TARGET_PCT),
            JourneyPerkId.VIDA_MAXIMA to listOf(JourneyBalance.PERK_MAX_HP),
            JourneyPerkId.PONTE_FORTE to listOf(JourneyBalance.PERK_BRIDGE_FIXED),
            JourneyPerkId.ESTILHACAR_FORTE to listOf(JourneyBalance.PERK_SHATTER_BONUS_PCT),
            JourneyPerkId.CENTELHA_INICIAL to listOf(JourneyBalance.PERK_START_SPARKS),
            JourneyPerkId.GUARDA_INICIAL to listOf(JourneyBalance.PERK_START_GUARD),
            JourneyPerkId.ELO_BRONZE to listOf(JourneyBalance.PERK_ELO_BRONZE_BONUS_FIXED),
            JourneyPerkId.DUPLA_GELO_E_BRASA to listOf(JourneyBalance.PERK_FREEZE_FOLLOWUP_PCT),
            JourneyPerkId.DUPLA_PONTE_PROTETORA to listOf(JourneyBalance.PERK_BRIDGE_RECEIVED_GUARD),
            JourneyPerkId.LUZ_FATUA to listOf(
                JourneyBalance.PERK_LAST_STAND_HP,
                JourneyBalance.PERK_LAST_STAND_MIN_HP_PCT
            )
        )

        assertEquals(JourneyPerkId.entries.toSet(), expectedNumbersByPerk.keys)

        for (id in JourneyPerkId.entries) {
            val perk = JourneyBalance.perk(id)
            val headline = perkHeadlineEffectPt(perk, bridgeDefault)
            assertTrue("${id.name}: headline vazia", headline.isNotBlank())
            assertTrue("${id.name}: headline muito longa (${headline.length}): $headline", headline.length <= 58)
            assertFalse("${id.name}: não pode ter emoji: $headline", headline.any { Character.getType(it) == Character.OTHER_SYMBOL.toInt() })

            val fullRule = perk.descriptionFor(bridgeDefault)
            for (expectedNumber in expectedNumbersByPerk.getValue(id)) {
                assertTrue(
                    "${id.name}: constante $expectedNumber ausente em '$headline'",
                    Regex("(?<!\\d)$expectedNumber(?!\\d)").containsMatchIn(headline)
                )
                assertTrue(
                    "${id.name}: constante $expectedNumber divergente da regra '$fullRule'",
                    Regex("(?<!\\d)$expectedNumber(?!\\d)").containsMatchIn(fullRule)
                )
            }
        }

        assertTrue(perkHeadlineEffectPt(JourneyBalance.perk(JourneyPerkId.PONTE_FORTE), bridgeAlt).contains(bridgeAlt))
        assertTrue(perkHeadlineEffectPt(JourneyBalance.perk(JourneyPerkId.DUPLA_PONTE_PROTETORA), bridgeAlt).contains(bridgeAlt))
    }

    @Test
    fun revealTimingAnd3DFlipCurvesProgressMonotonically() {
        assertEquals(0f, perkSealPulseProgress(0f), 0.001f)
        assertEquals(1f, perkSealPulseProgress(PERK_SEAL_BURST_END), 0.001f)
        assertEquals(0f, perkBurstGlowAlpha(0f), 0.001f)
        assertTrue(perkBurstGlowAlpha(0.22f) > 0.7f)
        assertEquals(0f, perkBurstGlowAlpha(1f), 0.001f)

        assertEquals(0f, perkCardFlipProgress(0f, 0), 0.001f)
        assertTrue(perkCardFlipProgress(0.55f, 0) > perkCardFlipProgress(0.55f, 1))
        assertTrue(perkCardFlipProgress(0.55f, 1) >= perkCardFlipProgress(0.55f, 2))
        assertEquals(1f, perkCardFlipProgress(1f, 0), 0.001f)
        assertEquals(1f, perkCardFlipProgress(1f, 1), 0.001f)
        assertEquals(1f, perkCardFlipProgress(1f, 2), 0.001f)

        assertEquals(180f, perkCardRotationY(0f), 0.001f)
        assertEquals(90f, perkCardRotationY(0.5f), 0.001f)
        assertEquals(0f, perkCardRotationY(1f), 0.001f)
    }

    @Test
    fun gridAdaptsForStandardAndLargeFontAndTalkBackKeepsFullRuleAndLore() {
        assertTrue(shouldUseThreeColumnPerkGrid(336f, 1.0f))
        assertTrue(shouldUseThreeColumnPerkGrid(360f, 1.0f))
        assertFalse(shouldUseThreeColumnPerkGrid(360f, 1.3f))
        assertFalse(shouldUseThreeColumnPerkGrid(360f, 1.5f))
        assertFalse(shouldUseThreeColumnPerkGrid(320f, 1.0f))

        val perk = JourneyBalance.perk(JourneyPerkId.DUPLA_GELO_E_BRASA)
        val desc = perkTalkBackDescriptionPt(perk, "Ponte Flamejante", selected = true)
        assertTrue(desc.contains(perk.namePt))
        assertTrue(desc.contains("Só em cooperação"))
        assertTrue(desc.contains(perkHeadlineEffectPt(perk, "Ponte Flamejante")))
        assertTrue(desc.contains(perk.descriptionFor("Ponte Flamejante")))
        assertTrue(desc.contains(perk.lorePt))
        assertTrue(desc.contains("Selecionada"))
    }
}
