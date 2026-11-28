package br.com.ressonancia.prototype.ui

import br.com.ressonancia.core.model.EnemyKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * "Kael escondido a 360 dp": the boss stands entirely under the boss bar, in every pose, and never rises behind the header. Pure geometry of
 * [bossSpriteBoxHeight] / [bossPoseHeadroom] (the stage feeds them the measured bar); the on-screen check is BossStagingVisualTest.
 */
class BossStageTest {
    private val kael = EnemyVisualRegistry.of(EnemyKind.KAEL)
    private val pad = BossStageTuning.SPRITE_FLOOR_PADDING_DP

    /** Highest point (dp from the plane top) of [pose] for a box [box] tall standing on [footY]. */
    private fun poseTop(footY: Float, box: Float, pose: EnemyPose): Float {
        val rest = box - pad
        val reach = kael.art(pose).extraTop
        return (footY - box) - rest * reach
    }

    @Test fun headroomCoversTheRaisedSwordAndTheStrike() {
        val headroom = bossPoseHeadroom(kael)
        assertEquals(kael.art(EnemyPose.GOLPE).extraTop, headroom, 1e-4f)
        EnemyPose.values().forEach { pose ->
            assertTrue("$pose fits the headroom", kael.art(pose).extraTop <= headroom)
        }
    }

    @Test fun everyPoseStaysUnderTheBarAtPhoneSizes() {
        // Ground planes measured on the stage: 360x640 combat (~176 dp), the visual-test frame (173), the playback (~130), and 414x736 (~272).
        for ((plane, bar) in listOf(176f to 42f, 173f to 42f, 130f to 42f, 272f to 42f, 176f to 58f /* two-line intention */)) {
            val footY = plane - BossStageTuning.FEET_ABOVE_PLANE_DP
            val box = bossSpriteBoxHeight(footY, bar, plane * EnemySceneTuning.spriteHeightFraction * kael.framing.displayScale, bossPoseHeadroom(kael))
            assertTrue("box must be positive at plane $plane", box > 0f)
            EnemyPose.values().forEach { pose ->
                val top = poseTop(footY, box, pose)
                assertTrue("$pose at plane $plane: top $top must be under the bar $bar", top >= bar + BossStageTuning.BAR_GAP_DP - .01f)
            }
            // The fit is tight: the strike (the tallest pose) reaches the gap under the bar, so no height is wasted.
            assertEquals(bar + BossStageTuning.BAR_GAP_DP, poseTop(footY, box, EnemyPose.GOLPE), .05f)
        }
    }

    @Test fun kaelKeepsAPresenceAndGrowsWithTheScreen() {
        fun painting(plane: Float, bar: Float = 42f): Float {
            val footY = plane - BossStageTuning.FEET_ABOVE_PLANE_DP
            return bossSpriteBoxHeight(footY, bar, plane * EnemySceneTuning.spriteHeightFraction * kael.framing.displayScale, bossPoseHeadroom(kael)) - pad
        }
        assertTrue("360x640 combat: ${painting(176f)}", painting(176f) >= 105f)
        assertTrue("414x736 combat: ${painting(272f)}", painting(272f) >= 190f)
        assertTrue("a taller bar costs height", painting(176f, 58f) < painting(176f, 42f))
    }

    // ---------------------------------------------------------------------------------------------- 0.5.1: the boss bar in the header

    /** Painting height (dp) with the bar in the screen header: the limit is the top of the plane, with [attackPoses] as the stage passes it. */
    private fun headerPainting(plane: Float, attackPoses: Boolean): Float {
        val footY = plane - BossStageTuning.FEET_ABOVE_PLANE_DP
        return bossSpriteBoxHeight(footY, 0f, plane * EnemySceneTuning.spriteHeightFraction * kael.framing.displayScale,
            bossPoseHeadroom(kael, attackPoses), BossStageTuning.HEADER_GAP_DP) - pad
    }

    @Test fun planningViewUsesTheFullRestingCanvas() {
        assertEquals(0f, bossPoseHeadroom(kael, attackPoses = false), 1e-5f)
        assertTrue(bossPoseHeadroom(kael, attackPoses = false) < bossPoseHeadroom(kael))
    }

    @Test fun withTheBarInTheHeaderKaelIsBigAndWhole() {
        // Planes with the bar in the header (0.5.1): 360x640 combat ~180 dp (header row 48, 2 dp to the stage), the playback ~130, 414x736 ~276.
        val combat360 = headerPainting(180f, attackPoses = false)
        val playback360 = headerPainting(130f, attackPoses = true)
        val combat414 = headerPainting(276f, attackPoses = false)
        println("Kael painting with the bar in the header: combat 360 $combat360 dp, playback 360 $playback360 dp, combat 414 $combat414 dp")
        assertTrue("360x640 combat: $combat360", combat360 >= 160f)
        assertTrue("360x640 playback: $playback360 (was ~67 with the bar in the stage)", playback360 >= 100f)
        assertTrue("414x736 combat: $combat414", combat414 >= 250f)
        // Every pose that can show stays inside the stage (top >= 0): the resting ones in planning, all of them in the playback.
        for ((plane, attack) in listOf(180f to false, 177f to false, 130f to true, 276f to false, 276f to true)) {
            val footY = plane - BossStageTuning.FEET_ABOVE_PLANE_DP
            val box = headerPainting(plane, attack) + pad
            EnemyPose.values().filter { attack || it in BOSS_REST_POSES }.forEach { pose ->
                assertTrue("$pose at plane $plane (attack $attack) must stay in the stage", poseTop(footY, box, pose) >= -.01f)
            }
        }
    }

    @Test fun shortNameForTheHeaderBar() {
        val kaelState = br.com.ressonancia.core.rules.GameEngine.setupCombat("short", "a1", 1L, listOf(EnemyKind.KAEL)).enemies.single()
        assertEquals("Kael", bossShortName(kaelState))
    }

    @Test fun theDisplayScaleStillCapsTheBox() {
        assertEquals(120f, bossSpriteBoxHeight(400f, 40f, 120f, bossPoseHeadroom(kael)), 0f)
        assertEquals(0f, bossSpriteBoxHeight(20f, 40f, 300f, bossPoseHeadroom(kael)), 0f)
    }
}
