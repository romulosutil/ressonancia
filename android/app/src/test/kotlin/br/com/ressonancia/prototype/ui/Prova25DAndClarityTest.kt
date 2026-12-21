package br.com.ressonancia.prototype.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import br.com.ressonancia.core.model.AnnouncedDamageComponent
import br.com.ressonancia.core.model.EnemyCombatState
import br.com.ressonancia.core.model.EnemyIntention
import br.com.ressonancia.core.model.EnemyKind
import br.com.ressonancia.core.model.HeroId
import br.com.ressonancia.prototype.ui.vfx.sealRingHitTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Prova25DAndClarityTest {

    @Test
    fun compactEnemyIntentionPreservesDamageTargetAndSpecialFlagsWithoutVerboseProse() {
        val attack = EnemyCombatState(
            instanceId = "e1",
            kind = EnemyKind.ECO_LOBO,
            maxHp = 40,
            hp = 40,
            positionIndex = 0,
            currentIntention = EnemyIntention(
                intentionId = "mordida",
                titlePt = "Mordida Rápida",
                damageComponents = listOf(AnnouncedDamageComponent(HeroId.RHEN, 14))
            )
        )
        assertEquals("14 → Rhen", compactEnemyIntentionPt(attack))

        val cancelled = attack.copy(currentIntention = attack.currentIntention.copy(isCancelled = true))
        assertEquals("Cancelado", compactEnemyIntentionPt(cancelled))

        val special = attack.copy(
            kind = EnemyKind.KAEL,
            specialMitigationPoints = 1,
            currentIntention = EnemyIntention(
                intentionId = "juizo",
                titlePt = "Juízo das Cinzas",
                isSpecial = true,
                damageComponents = listOf(
                    AnnouncedDamageComponent(HeroId.RHEN, 18, appliesSoot = true),
                    AnnouncedDamageComponent(HeroId.ILSA, 8)
                )
            )
        )
        val compact = compactEnemyIntentionPt(special)
        assertTrue(compact.contains("18 → Rhen (enfraquecido) + Fuligem"))
        assertTrue(compact.contains("8 → Ilsa (enfraquecido)"))

        val guardOnly = attack.copy(
            currentIntention = EnemyIntention(intentionId = "postura", titlePt = "Escudo", guardGain = 10)
        )
        assertEquals("+10 Guarda", compactEnemyIntentionPt(guardOnly))
    }

    @Test
    fun sealRingHitTestMapsConcentricRingsAndLeftRightDirectionsAccurately() {
        val canvas = Size(200f, 200f)
        val radius = 100f * 0.92f // 92f
        // Center / core (< 0.19 * radius) -> null
        assertNull(sealRingHitTest(Offset(100f, 100f), canvas))
        // Outside (> 1.05 * radius) -> null
        assertNull(sealRingHitTest(Offset(100f, 0f), canvas))
        // Outer ring (0.72..1.05 * radius): right = +1, left = -1
        assertEquals(0 to 1, sealRingHitTest(Offset(100f + radius * 0.85f, 100f), canvas))
        assertEquals(0 to -1, sealRingHitTest(Offset(100f - radius * 0.85f, 100f), canvas))
        // Middle ring (0.46..0.72 * radius)
        assertEquals(1 to 1, sealRingHitTest(Offset(100f + radius * 0.58f, 100f), canvas))
        assertEquals(1 to -1, sealRingHitTest(Offset(100f - radius * 0.58f, 100f), canvas))
        // Inner ring (0.19..0.46 * radius)
        assertEquals(2 to 1, sealRingHitTest(Offset(100f + radius * 0.32f, 100f), canvas))
        assertEquals(2 to -1, sealRingHitTest(Offset(100f - radius * 0.32f, 100f), canvas))
    }

    @Test
    fun compactSealOffsetIndicatorReflectsAlignmentAndSteps() {
        assertEquals("Alinhado", compactSealOffsetPt(0))
        assertEquals("Alinhado", compactSealOffsetPt(6))
        assertEquals("2 passos", compactSealOffsetPt(2))
        assertEquals("3 passos", compactSealOffsetPt(3))
        assertEquals("2 passos", compactSealOffsetPt(4))
        assertEquals("1 passo", compactSealOffsetPt(5))
    }
}
