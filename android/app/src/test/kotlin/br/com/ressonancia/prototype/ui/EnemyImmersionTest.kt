package br.com.ressonancia.prototype.ui

import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.GameEngine
import org.junit.Assert.*
import org.junit.Test
import kotlin.math.PI

class EnemyImmersionTest {
    @Test fun paintingsDriveTheIncidentLightAndRearRowContrast() {
        val r = br.com.ressonancia.prototype.R.drawable.bg_vila_combat
        val ruins = br.com.ressonancia.prototype.R.drawable.bg_ato4_ruinas_sentinela
        assertEquals(ArenaGround.of(r), ArenaGround.of(ruins))
        assertNotEquals(ArenaLighting.of(r), ArenaLighting.of(ruins))
        assertEquals(ArenaLighting.RUINS, ArenaLighting.of(ruins))
        assertTrue(ArenaLighting.of(r).castDirection > 0f)
        assertTrue(ArenaLighting.of(br.com.ressonancia.prototype.R.drawable.bg_volteria_estacao).castDirection < 0f)
        assertTrue(aerialVeil(enemyGroundPose(1, 2).depth) > aerialVeil(enemyGroundPose(0, 2).depth))
    }

    private fun spec(kind: EnemyKind) = EnemyVisualRegistry.of(kind)
    private fun enemy(kind: EnemyKind) = GameEngine.setupCombat("immersion", "a", 7L, listOf(kind)).enemies.single()

    private fun kael(charge: Int = 0, hp: Int? = null, special: Boolean = false, cancelled: Boolean = false): EnemyCombatState {
        val base = enemy(EnemyKind.KAEL)
        val intention = if (special) EnemyIntention("kael_juizo", "Juízo das Cinzas", isSpecial = true,
            targetRule = IntentionTargetRule.HIGHEST_HP_AND_OTHER, isCancelled = cancelled,
            damageComponents = listOf(AnnouncedDamageComponent(HeroId.ILSA, 14), AnnouncedDamageComponent(HeroId.RHEN, 8)))
        else base.currentIntention
        return base.copy(charge = charge, hp = hp ?: base.hp, currentIntention = intention)
    }

    private val glow = spec(EnemyKind.KAEL).personality.glow

    @Test fun glowAlphaPulsesSlowlyWithPerEnemyPhaseAndStaysInRange() {
        // One glow cycle in seconds of the 3.6 s idle clock: 2-3 s.
        val seconds = 3.6f / EnemyGlowTuning.clockFactor
        assertTrue("cycle $seconds s", seconds in 2f..3f)
        for (kind in EnemyKind.values()) for (level in listOf(0f, .5f, 1f)) {
            val profile = spec(kind).personality.glow
            var lo = 1f; var hi = 0f
            var t = 0f
            while (t < 20f) { val a = enemyGlowAlpha(t, 1.1f, level, false, profile); assertTrue(a in 0f..1f); lo = minOf(lo, a); hi = maxOf(hi, a); t += .05f }
            assertTrue("$kind level $level pulses ($lo..$hi)", hi - lo > .25f)
        }
        assertNotEquals(enemyGlowAlpha(2f, 0f, .3f, false, glow), enemyGlowAlpha(2f, 2.4f, .3f, false, glow), 1e-3f)
    }

    @Test fun glowIsConstantUnderReducedMotionAndStrongerWithMoreCarga() {
        val values = (0..50).map { enemyGlowAlpha(it * .7f, it * .3f, .4f, true, glow) }
        assertEquals(1, values.distinct().size)
        assertTrue(values.first() in .3f..8f / 10f)
        assertTrue(enemyGlowAlpha(0f, 0f, 1f, true, glow) > enemyGlowAlpha(0f, 0f, 0f, true, glow))
    }

    @Test fun glowLevelFollowsConfirmedCargaPhaseAndPendingSpecialOnly() {
        val kaelSpec = spec(EnemyKind.KAEL)
        assertEquals(0f, enemyGlowLevel(kael(0), kaelSpec), 0f)
        val levels = (0..3).map { enemyGlowLevel(kael(it), kaelSpec) }
        assertEquals(levels.sorted(), levels)
        assertTrue(levels[1] > levels[0] && levels[3] > levels[1])
        val base = kael(0)
        assertTrue("phase 2 burns brighter", enemyGlowLevel(kael(0, hp = base.maxHp / 2), kaelSpec) > 0f)
        assertEquals(1f, enemyGlowLevel(kael(3, special = true), kaelSpec), 0f)
        assertTrue("a cancelled special no longer flares", enemyGlowLevel(kael(3, special = true, cancelled = true), kaelSpec) < 1f)
        assertEquals(0f, enemyGlowLevel(kael(3, hp = 0), kaelSpec), 0f)
        val wolf = enemy(EnemyKind.ECO_LOBO)
        assertEquals("a wolf has no Carga to show", 0f, enemyGlowLevel(wolf.copy(charge = 3), spec(EnemyKind.ECO_LOBO)), 0f)
    }

    @Test fun cargaTelegraphIsDrivenByTheSpecAndOnlyWhileAlive() {
        assertEquals(2, cargaToShow(kael(2), spec(EnemyKind.KAEL)))
        assertEquals(0, cargaToShow(kael(2, hp = 0), spec(EnemyKind.KAEL)))
        assertEquals(3, cargaToShow(kael(7), spec(EnemyKind.KAEL)))
        val wolf = enemy(EnemyKind.ECO_LOBO)
        assertEquals(0, cargaToShow(wolf.copy(charge = 2), spec(EnemyKind.ECO_LOBO)))
        val ancestral = enemy(EnemyKind.SENTINELA_ANCESTRAL)
        assertEquals(1, cargaToShow(ancestral.copy(charge = 1), spec(EnemyKind.SENTINELA_ANCESTRAL)))
        // Kael and the Ancestral (and their skins of Voltéria, which reuse the sheet) are the only ones whose sheet declares a Carga
        // telegraph; only the Ancestral's profile has a chest core.
        val profileOf = br.com.ressonancia.core.content.EnemySkinCatalogue::profileOf
        assertEquals(setOf(EnemyKind.KAEL, EnemyKind.SENTINELA_ANCESTRAL), EnemyVisualRegistry.all.filter { it.personality.carga != null }.map { profileOf(it.kind) }.toSet())
        assertEquals(setOf(EnemyKind.SENTINELA_ANCESTRAL), EnemyVisualRegistry.all.filter { it.personality.carga?.core != null }.map { profileOf(it.kind) }.toSet())
        assertEquals(setOf(EnemyKind.KAEL, EnemyKind.SENTINELA_ANCESTRAL, EnemyKind.AURORA_PERPETUA, EnemyKind.EXECUTOR_CROMO),
            EnemyVisualRegistry.all.filter { it.personality.carga != null }.map { it.kind }.toSet())
    }

    @Test fun specialTelegraphMapsPrimaryAndSecondaryTargetsAndIgnoresCancelledOrNormalIntentions() {
        assertNull(specialTelegraph(listOf(kael(2))))
        assertNull(specialTelegraph(listOf(kael(3, special = true, cancelled = true))))
        assertNull(specialTelegraph(listOf(kael(3, special = true, hp = 0))))
        val telegraph = specialTelegraph(listOf(kael(3, special = true)))!!
        assertEquals("Juízo das Cinzas", telegraph.titlePt)
        assertEquals(HeroId.ILSA, telegraph.primary)
        assertEquals(HeroId.RHEN, telegraph.secondary)
        assertEquals(TargetMarker.PRIMARY, telegraph.markerFor(HeroId.ILSA))
        assertEquals(TargetMarker.SECONDARY, telegraph.markerFor(HeroId.RHEN))
        assertEquals("alvo principal", TargetMarker.PRIMARY.describedAs)
        assertEquals("secundário", TargetMarker.SECONDARY.describedAs)
        // A fallen partner leaves only the primary target.
        val solo = kael(3, special = true).let { it.copy(currentIntention = it.currentIntention.copy(damageComponents = it.currentIntention.damageComponents.take(1))) }
        specialTelegraph(listOf(solo))!!.let { assertEquals(TargetMarker.NONE, it.markerFor(HeroId.RHEN)); assertNull(it.secondary) }
    }

    @Test fun defeatLookIsTheOldFadedOneAtTheEndAndASimpleFadeUnderReducedMotion() {
        for (kind in EnemyKind.values()) {
            val duration = spec(kind).personality.defeat.durationMs
            val total = EnemyDeathTuning.total(duration)
            // Dissolve phase keeps the sprite fully opaque (the noise erases it), then the faded ghost eases in to the previous final look.
            assertEquals(1f, defeatedAlpha(.4f, total, false), 0f)
            assertEquals("$kind", EnemyDeathTuning.ghostAlpha, defeatedAlpha(total, total, false), 1e-6f)
            assertTrue(defeatedAlpha(1.02f, total, false) < EnemyDeathTuning.ghostAlpha)
            // Reduced motion: monotone fade 1 -> .08, no noise.
            val fade = (0..14).map { defeatedAlpha(it / 10f, total, true) }
            assertEquals(1f, fade.first(), 0f)
            assertEquals(EnemyDeathTuning.ghostAlpha, fade.last(), 1e-6f)
            assertEquals(fade.sortedDescending(), fade)
        }
        assertEquals(.08f, EnemyDeathTuning.ghostAlpha, 0f)
    }

    @Test fun lightCracksComeBeforeTheDissolveOnlyForTheStyleThatAsksForThem() {
        val kaelDefeat = spec(EnemyKind.KAEL).personality.defeat
        assertEquals(DefeatStyle.LIGHT_CRACKS_ASH, kaelDefeat.style)
        assertTrue(kaelDefeat.crackFraction > 0f)
        assertEquals(0f, dissolveAfterCracks(kaelDefeat.crackFraction * .9f, kaelDefeat.crackFraction), 0f)
        assertEquals(1f, dissolveAfterCracks(1f, kaelDefeat.crackFraction), 1e-6f)
        assertEquals(0f, crackLevel(kaelDefeat.crackFraction, kaelDefeat.crackFraction), 0f)
        assertTrue(crackLevel(kaelDefeat.crackFraction * .5f, kaelDefeat.crackFraction) in .4f..0.6f)
        assertEquals(0f, crackLevel(.9f, kaelDefeat.crackFraction), 0f)
        // Without cracks the dissolve is the raw progress.
        assertEquals(.3f, dissolveAfterCracks(.3f, 0f), 1e-6f)
        assertEquals(0f, crackLevel(.3f, 0f), 0f)
    }

    @Test fun clockSecondsFollowsTheIdleClockPeriod() {
        assertEquals(3.6f, clockSeconds(2 * PI.toFloat()), 1e-4f)
        assertEquals(0f, clockSeconds(0f), 0f)
    }

    @Test fun restCanvasRectStaysInvariantWhenPosesAddExtraSideOrExtraTop() {
        val aspectRest = 952f / 1536f
        val base = restCanvasRect(400f, 600f, aspectRest, extraTop = 0f, extraSide = 0f)
        val extraTop = .20f
        val extraSide = .25f
        val poseAspect = aspectRest * (1f + 2f * extraSide) / (1f + extraTop)
        val expanded = restCanvasRect(
            boxWidth = 400f * (1f + 2f * extraSide),
            boxHeight = 600f * (1f + extraTop),
            poseAspect = poseAspect,
            extraTop = extraTop,
            extraSide = extraSide
        )
        assertEquals(base.width, expanded.width, .5f)
        assertEquals(base.height, expanded.height, .5f)
        // Em Voltéria, EXECUTOR_CROMO herda as poses da Ancestral com tint.glow aplicado também no coreOverride.
        val executor = spec(EnemyKind.EXECUTOR_CROMO)
        val tint = requireNotNull(executor.tint)
        assertEquals(tint.glow, executor.art(EnemyPose.PREPARO).coreOverride?.color)
        assertEquals(tint.glow, executor.art(EnemyPose.GOLPE).coreOverride?.color)
    }
}
