package br.com.ressonancia.prototype.ui

import org.junit.Assert.*
import org.junit.Test

class ArenaParticlesTest {
    private fun snapshot(kind: ParticleKind, seed: Long, slots: Int, time: Float): List<List<Float>> {
        val s = ParticleSample()
        return (0 until ArenaParticles.slots(kind, slots)).mapNotNull { slot ->
            if (ArenaParticles.sample(kind, seed, slot, time, s)) listOf(s.x, s.y, s.sizeDp, s.alpha, s.heat) else null
        }
    }

    @Test fun sameSeedAndTimeGiveTheSamePictureAndAnotherSeedDiffers() {
        for (kind in ParticleKind.values()) {
            val a = snapshot(kind, 42L, 48, 3.7f)
            assertEquals(kind.name, a, snapshot(kind, 42L, 48, 3.7f))
        }
        assertNotEquals(snapshot(ParticleKind.EMBER_RISING, 1L, 22, 3.7f), snapshot(ParticleKind.EMBER_RISING, 2L, 22, 3.7f))
        // The seed of a combat comes from its identifier only: stable and distinct.
        assertEquals(ArenaParticles.seedOf("combat-a"), ArenaParticles.seedOf("combat-a"))
        assertNotEquals(ArenaParticles.seedOf("combat-a"), ArenaParticles.seedOf("combat-b"))
    }

    @Test fun poolIsBoundedWhateverIsRequestedAndTheWorstCaseStaysUnderTheCap() {
        ParticleKind.values().forEach { assertTrue(ArenaParticles.slots(it, 10_000) <= ArenaParticles.MAX_LIVE) }
        assertEquals(0, ArenaParticles.slots(ParticleKind.EMBER_RISING, -5))
        assertTrue("all layers together: ${ArenaParticles.worstCaseLive}", ArenaParticles.worstCaseLive <= ArenaParticles.MAX_LIVE)
        assertTrue(AmbientParticleStyle.values().all { it.emberSlots + it.ashSlots <= ArenaParticles.AMBIENT_BUDGET })
        assertEquals(0, ArenaParticles.auraSlots(0))
        assertTrue((1..3).map { ArenaParticles.auraSlots(it) }.let { it == it.sorted() && it.last() <= ArenaParticles.AURA_BUDGET })
        // Counting live ones over a long time never exceeds the slots.
        var peak = 0
        var t = 0f
        while (t < 120f) { peak = maxOf(peak, snapshot(ParticleKind.EMBER_RISING, 7L, 48, t).size); t += .37f }
        assertTrue(peak in 1..ArenaParticles.AMBIENT_BUDGET)
    }

    @Test fun particlesStayInsideTheirDocumentedRangesForTwoMinutes() {
        val s = ParticleSample()
        for (kind in ParticleKind.values()) {
            var t = 0f
            while (t < 120f) {
                for (slot in 0 until ArenaParticles.slots(kind, 48)) if (ArenaParticles.sample(kind, 99L, slot, t, s)) {
                    assertTrue("$kind alpha ${s.alpha}", s.alpha in 0f..1f)
                    assertTrue("$kind heat ${s.heat}", s.heat in 0f..1f)
                    assertTrue("$kind size ${s.sizeDp}", s.sizeDp in .5f..4.5f)
                    assertTrue("$kind x ${s.x}", s.x in -.2f..1.3f)
                    assertTrue("$kind y ${s.y}", s.y in -.9f..1.4f)
                }
                t += .53f
            }
        }
    }

    @Test fun burstKindsAreSingleShotAndOverWithinTheirSecondsWhileAmbientLoopsForever() {
        val bursts = ParticleKind.values().filter { it.isBurst }
        assertEquals(setOf(ParticleKind.ASH_BURST, ParticleKind.HURT_CHIP, ParticleKind.HURT_SPARK, ParticleKind.CRUMBLE, ParticleKind.GROUND_DUST), bursts.toSet())
        for (kind in bursts) {
            for (slot in 0 until ArenaParticles.BURST_BUDGET) {
                val s = ParticleSample()
                assertFalse("$kind $slot", ArenaParticles.sample(kind, 5L, slot, ArenaParticles.BURST_SECONDS + .01f, s))
                assertFalse(ArenaParticles.sample(kind, 5L, slot, -.1f, s))
            }
            val airborne = (0..12).any { snapshot(kind, 5L, 6, it * .045f).isNotEmpty() }
            assertTrue("$kind throws something during its burst", airborne)
        }
        assertTrue(snapshot(ParticleKind.EMBER_RISING, 5L, 22, 10_000f).isNotEmpty())
    }
}
