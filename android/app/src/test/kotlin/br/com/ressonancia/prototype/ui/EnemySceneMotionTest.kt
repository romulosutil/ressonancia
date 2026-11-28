package br.com.ressonancia.prototype.ui

import androidx.compose.ui.geometry.Offset
import org.junit.Assert.*
import org.junit.Test
import kotlin.math.abs

class EnemySceneMotionTest {
    @Test fun groundYControlsDepthAndScaleWithoutUsingTheAirborneOffset() {
        val rear = enemyGroundPose(1, 2)
        val front = enemyGroundPose(0, 2)
        assertTrue(rear.y < front.y)
        assertTrue(rear.zIndex < front.zIndex)
        assertTrue(rear.scale < front.scale)
        assertEquals(rear.scale, front.copy(y = rear.y).scale, 0f)
        assertEquals(.5f, enemyGroundPose(0, 1).x, 0f)
    }

    @Test fun perEnemyPhaseIsStableDistinctAndDoesNotChangeMechanicalRng() {
        val state = br.com.ressonancia.core.rules.GameEngine.setupCombat("depth", "attempt", 20261022L,
            listOf(br.com.ressonancia.core.model.EnemyKind.ECO_LOBO, br.com.ressonancia.core.model.EnemyKind.ECO_LOBO))
        val rng = state.rng
        val phases = state.enemies.map { enemyIdlePhase(it.instanceId) }
        assertTrue(abs(phases[0] - phases[1]) > .05f)
        assertEquals(phases, state.enemies.map { enemyIdlePhase(it.instanceId) })
        assertEquals(rng, state.rng)
    }

    @Test fun theWolfApproachesFromCoverAndTouchesTheFloorBeforeSettling() {
        val origin = enemyArrival(0f, 1, AttackStyle.ARC_LEAP)
        val halfway = enemyArrival(.34f, 1, AttackStyle.ARC_LEAP)
        val contact = enemyArrival(.68f, 1, AttackStyle.ARC_LEAP)
        assertEquals(0f, origin.visibility, 0f)
        assertTrue(origin.groundOffset.x < halfway.groundOffset.x)
        assertTrue(origin.groundOffset.y < halfway.groundOffset.y)
        assertTrue(halfway.lift > 0f)
        assertEquals(Offset.Zero, contact.groundOffset)
        assertEquals(0f, contact.lift, 0f)
        assertEquals(0f, contact.contact, 1e-4f)
        assertEquals(EnemyArrival(), enemyArrival(1f, 1, AttackStyle.ARC_LEAP))
    }

    @Test fun theStoneEntranceStaysInContactWithTheTerrain() {
        for (part in 0..20) {
            val arrival = enemyArrival(part / 20f, -1, AttackStyle.GROUND_SLAM)
            assertEquals(0f, arrival.lift, 0f)
            assertTrue(arrival.groundOffset.x >= 0f)
        }
    }

    @Test fun damageImpulseReboundsOnTheGroundAndSettlesExactly() {
        assertEquals(0f, enemySpringImpulse(BATTLE_IMPACT), 0f)
        val first = enemyImpactPose(.60f, -1f, true, false)
        assertTrue(first.offset.x < 0f)
        assertEquals(0f, first.offset.y, 0f)
        assertTrue(first.flash > 0f)
        assertTrue((57..99).any { enemySpringImpulse(it / 100f) < 0f })
        assertTrue(abs(enemySpringImpulse(.95f)) < .01f)
        assertEquals(EnemyImpactPose(), enemyImpactPose(1f, 1f, true, false))
        assertEquals(EnemyImpactPose(), enemyImpactPose(.6f, 1f, false, false))
        assertEquals(first, enemyImpactPose(.60f, -1f, true, false))
    }

    @Test fun reducedMotionKeepsDamageFeedbackWithNoDisplacement() {
        val hit = enemyImpactPose(BATTLE_IMPACT + .02f, 1f, true, true)
        assertEquals(Offset.Zero, hit.offset)
        assertTrue(hit.flash > 0f)
    }

    @Test fun hurtPersonalityScalesTheRecoilButNotTheFlash() {
        val pose = enemyImpactPose(.7f, 1f, true, false)
        assertTrue(pose.offset.x != 0f && pose.flash > 0f)
        val stone = pose.withRecoilScale(.12f)
        assertEquals(pose.offset.x * .12f, stone.offset.x, 1e-6f)
        assertEquals(pose.flash, stone.flash, 0f)
        assertSame(pose, pose.withRecoilScale(1f))
        assertEquals(EnemyImpactPose(), enemyImpactPose(.7f, 1f, true, true).withRecoilScale(2f).copy(flash = 0f))
    }
}
