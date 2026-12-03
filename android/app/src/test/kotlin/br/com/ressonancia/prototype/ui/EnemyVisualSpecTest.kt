package br.com.ressonancia.prototype.ui

import br.com.ressonancia.core.model.EnemyKind
import org.junit.Assert.*
import org.junit.Test
import kotlin.math.abs

class EnemyVisualSpecTest {
    @Test fun everyEnemyKindHasExactlyOneSheetWithTheMandatoryRestingPose() {
        for (kind in EnemyKind.values()) {
            val spec = EnemyVisualRegistry.of(kind)
            assertEquals(kind, spec.kind)
            assertTrue(EnemyPose.ESPERA in spec.poses)
        }
        assertEquals(EnemyKind.values().size, EnemyVisualRegistry.all.size)
    }

    /** Etapa 4, Passo 2: each skin of Voltéria has its own sheet, the profile's poses and motion, and never Kael's entrance art. */
    @Test fun everySkinOfVolteriaReusesItsProfilesSheetUnderItsOwnKind() {
        val skins = br.com.ressonancia.core.content.EnemySkinCatalogue.skins
        assertEquals(setOf(EnemyKind.DRONE_VARREDURA, EnemyKind.SEGURANCA_CROMADO, EnemyKind.EXECUTOR_CROMO, EnemyKind.AURORA_PERPETUA), skins.map { it.kind }.toSet())
        for (skin in skins) {
            val spec = EnemyVisualRegistry.of(skin.kind)
            val profile = EnemyVisualRegistry.of(skin.profile)
            assertEquals(skin.kind, spec.kind)
            assertEquals(profile.role, spec.role)
            assertEquals(profile.poses.keys, spec.poses.keys)
            val tint = requireNotNull(spec.tint) { "${skin.kind}: pele de Voltéria sem tinta" }
            for ((pose, profArt) in profile.poses) {
                val skinArt = spec.poses.getValue(pose)
                assertEquals(profArt.spriteRes, skinArt.spriteRes)
                assertEquals(profArt.glowRes, skinArt.glowRes)
                assertEquals(profArt.extraTop, skinArt.extraTop, 0f)
                assertEquals(profArt.extraSide, skinArt.extraSide, 0f)
                assertEquals(profArt.footPadding, skinArt.footPadding, 0f)
                assertEquals(profArt.contactX, skinArt.contactX, 0f)
                assertEquals(profArt.pawContacts, skinArt.pawContacts)
                assertEquals(profArt.coreOverride?.copy(color = tint.glow), skinArt.coreOverride)
            }
            assertEquals(profile.framing, spec.framing)
            // B4.9 (Passo 4): the same motion, defeat and sounds; only the colours (glow, Carga ring and core) come from Voltéria's tint.
            val p = profile.personality
            assertEquals(p.copy(glow = p.glow.copy(color = tint.glow),
                carga = p.carga?.let { c -> c.copy(ringColor = tint.ring, core = c.core?.copy(color = tint.glow)) }), spec.personality)
            assertNull("perfil de Solvarra sem tinta", profile.tint)
            assertNull("${skin.kind}: sem a arte de entrada do perfil", spec.introArtRes)
        }
        assertEquals("A Mente da Rede", EnemyVisualRegistry.of(EnemyKind.AURORA_PERPETUA).introSubtitlePt)
        assertNotEquals(EnemyVisualRegistry.of(EnemyKind.KAEL).introSubtitlePt, EnemyVisualRegistry.of(EnemyKind.AURORA_PERPETUA).introSubtitlePt)
    }

    @Test fun missingPosesFallBackToTheNearestOneThatExists() {
        val rest = PoseArt(1, 10)
        val prep = PoseArt(2, 20)
        val phase2 = PoseArt(3, 30)
        val base = EnemyVisualRegistry.of(EnemyKind.KAEL)
        val spec = base.copy(poses = mapOf(EnemyPose.ESPERA to rest, EnemyPose.PREPARO to prep, EnemyPose.FASE2_ESPERA to phase2))
        assertSame(rest, spec.art(EnemyPose.ESPERA))
        assertSame(prep, spec.art(EnemyPose.PREPARO))
        assertSame("no GOLPE art: use the wind-up", prep, spec.art(EnemyPose.GOLPE))
        assertSame("no FERIDO art: rest", rest, spec.art(EnemyPose.FERIDO))
        assertSame(phase2, spec.art(EnemyPose.FASE2_ESPERA))
        assertSame("no phase 2 wind-up: phase 2 rest", phase2, spec.art(EnemyPose.FASE2_PREPARO))
        val onlyRest = base.copy(poses = mapOf(EnemyPose.ESPERA to rest))
        EnemyPose.values().forEach { assertSame(rest, onlyRest.art(it)) }
        assertThrows(IllegalArgumentException::class.java) { base.copy(poses = mapOf(EnemyPose.PREPARO to prep)) }
    }

    @Test fun rolesAndFramingMatchTheDirection() {
        assertEquals(EnemyRole.COMUM, EnemyVisualRegistry.of(EnemyKind.ECO_LOBO).role)
        assertEquals(EnemyRole.COMUM, EnemyVisualRegistry.of(EnemyKind.SENTINELA_LASCA).role)
        assertEquals(EnemyRole.ELITE, EnemyVisualRegistry.of(EnemyKind.SENTINELA_ANCESTRAL).role)
        assertEquals(EnemyRole.CHEFE, EnemyVisualRegistry.of(EnemyKind.KAEL).role)
        // 0.4.0 W12 scales (deliberate changes from W11: the whole-painting wolf 1.0 -> 1.25, the Lasca 1.1 -> 1.3 so it stays bigger than the wolf,
        // Kael 2.0 -> 3.0 with the label moved to the boss bar; the Ancestral keeps 1.5).
        assertEquals(1.25f, EnemyVisualRegistry.of(EnemyKind.ECO_LOBO).framing.displayScale, 0f)
        assertEquals(1.3f, EnemyVisualRegistry.of(EnemyKind.SENTINELA_LASCA).framing.displayScale, 0f)
        assertEquals(1.5f, EnemyVisualRegistry.of(EnemyKind.SENTINELA_ANCESTRAL).framing.displayScale, 0f)
        assertEquals(3f, EnemyVisualRegistry.of(EnemyKind.KAEL).framing.displayScale, 0f)
        // 0.5.x, on purpose: the boss no longer rises behind the header and the boss bar (Kael was hidden at 360 dp); see BossStageTest.
        assertEquals("the boss stands under its bar", 0f, EnemyVisualRegistry.of(EnemyKind.KAEL).framing.riseDp, 0f)
        assertEquals("Portador da Lasca", EnemyVisualRegistry.of(EnemyKind.KAEL).introSubtitlePt)
        assertNull("only a boss has an entrance", EnemyVisualRegistry.of(EnemyKind.ECO_LOBO).introSubtitlePt)
        EnemyVisualRegistry.all.forEach { assertTrue(it.framing.facing == -1 || it.framing.facing == 1) }
    }

    @Test fun personalitiesFollowTheDirection() {
        val wolf = EnemyVisualRegistry.of(EnemyKind.ECO_LOBO).personality
        val lasca = EnemyVisualRegistry.of(EnemyKind.SENTINELA_LASCA).personality
        val ancestral = EnemyVisualRegistry.of(EnemyKind.SENTINELA_ANCESTRAL).personality
        val kael = EnemyVisualRegistry.of(EnemyKind.KAEL).personality
        // Hit reactions: wolf recoils, stone hardly moves and throws chips, Kael staggers and throws sparks.
        assertEquals(HurtStyle.QUICK_RECOIL, wolf.hurt.style)
        assertTrue(wolf.hurt.recoilScale > 1f && wolf.hurt.particle == null)
        assertEquals(HurtStyle.BARELY_MOVES_CHIPS, lasca.hurt.style)
        assertTrue(lasca.hurt.recoilScale < .2f && lasca.hurt.particle == ParticleKind.HURT_CHIP)
        assertEquals(HurtStyle.STAGGER_SPARKS, kael.hurt.style)
        assertTrue(kael.hurt.recoilScale in .3f..1f && kael.hurt.particle == ParticleKind.HURT_SPARK)
        // Defeats.
        assertEquals(DefeatStyle.ASH_SCATTER, wolf.defeat.style)
        assertEquals(DefeatStyle.CRUMBLE_BLOCKS, lasca.defeat.style)
        assertTrue(lasca.defeat.coarseNoise && lasca.defeat.sinkFraction > 0f && ancestral.defeat.coarseNoise)
        assertEquals(DefeatStyle.LIGHT_CRACKS_ASH, kael.defeat.style)
        // Attack styles (read by the playback since W12): only Kael shakes the stage; a stone slam raises dust instead.
        assertTrue(lasca.attack.shakeDp == 0f && ancestral.attack.shakeDp == 0f && kael.attack.shakeDp in 1f..8f)
        assertEquals(AttackStyle.ARC_LEAP, wolf.attack.style)
        assertEquals(AttackStyle.GROUND_SLAM, lasca.attack.style)
        assertEquals(AttackStyle.SLASH_HITSTOP, kael.attack.style)
        assertTrue(kael.attack.hitstopMs in 60..80)
        // Sounds are named sfx; the optional extras exist as raw resources (checked by EnemyStagingTest names).
        EnemyVisualRegistry.all.forEach { assertTrue(it.personality.sounds.hurt.startsWith("sfx_")) }
        assertEquals("sfx_wolf_snarl", wolf.sounds.windup)
        assertEquals("sfx_stone_slam", lasca.sounds.impact)
        assertEquals("sfx_stone_slam", ancestral.sounds.impact)
        assertEquals(setOf("sfx_juizo_charge", "sfx_boss_heavy_hit", "sfx_boss_intro_boom", "sfx_boss_fall"),
            with(kael.sounds) { setOf(windup, impact, intro, fall) })
        assertTrue("the Juízo rumble belongs to the special only", kael.sounds.windupOnlyForSpecial && !wolf.sounds.windupOnlyForSpecial)
    }

    @Test fun floorContactAccountsForTheDifferentBottomMarginsOfThePaintings() {
        val ancestral = EnemyVisualRegistry.of(EnemyKind.SENTINELA_ANCESTRAL).art(EnemyPose.ESPERA)
        val kael = EnemyVisualRegistry.of(EnemyKind.KAEL)
        assertTrue(ancestral.footPadding > .05f)
        assertTrue(kael.art(EnemyPose.GOLPE).footPadding > kael.art(EnemyPose.ESPERA).footPadding)
        for (spec in EnemyVisualRegistry.all) for (art in spec.poses.values) {
            assertTrue(art.footPadding in 0f.. .06f)
            assertTrue(art.contactX in 0f..1f)
        }
    }

    @Test fun everyKindsDefeatAndPulseFitTheGeneralBudgets() {
        for (spec in EnemyVisualRegistry.all) {
            val p = spec.personality
            assertTrue("${spec.kind} dissolve ~600-1000 ms", p.defeat.durationMs in 500..1000)
            assertTrue(p.defeat.crackFraction in 0f..(.6f))
            assertTrue(p.glow.base + p.glow.gain + p.glow.amplitude + p.glow.amplitudeGain >= .8f)
            assertTrue(p.glow.base - p.glow.amplitude > 0f)
            p.carga?.core?.let { assertTrue(it.x in 0f..1f && it.y in 0f..1f && it.radiusFraction in .03f..300f) }
        }
        assertTrue(abs(1f - EnemyDeathTuning.total(600) * 600 / 840f) < .01f)
    }

    @Test fun lote5PosesAreWiredAndKeepTheRestingCanvas() {
        val kael = EnemyVisualRegistry.of(EnemyKind.KAEL)
        assertEquals(setOf(EnemyPose.ESPERA, EnemyPose.PREPARO, EnemyPose.GOLPE, EnemyPose.FASE2_ESPERA, EnemyPose.FASE2_PREPARO), kael.poses.keys)
        assertNotNull("the boss entrance has its key art", kael.introArtRes)
        assertTrue(kael.isPhase2Art(kael.art(EnemyPose.FASE2_ESPERA)) && kael.isPhase2Art(kael.art(EnemyPose.FASE2_PREPARO)))
        assertFalse(kael.isPhase2Art(kael.art(EnemyPose.GOLPE)))
        val wolf = EnemyVisualRegistry.of(EnemyKind.ECO_LOBO)
        assertEquals(br.com.ressonancia.prototype.R.drawable.sprite_eco_lobo_repouso, wolf.art(EnemyPose.ESPERA).spriteRes)
        val paws = wolf.art(EnemyPose.ESPERA).pawContacts
        assertEquals(4, paws.size)
        assertTrue(paws.zipWithNext().all { (left, right) -> right.x - left.x > .1f })
        assertTrue(paws.all { it.x in 0f..1f && it.y in 0f.. .01f })
        assertTrue(wolf.art(EnemyPose.GOLPE).pawContacts.isEmpty())
        assertSame("the bite lunge covers the leap and the bite", wolf.art(EnemyPose.PREPARO), wolf.art(EnemyPose.GOLPE))
        assertNotSame(wolf.art(EnemyPose.ESPERA), wolf.art(EnemyPose.PREPARO))
        val lasca = EnemyVisualRegistry.of(EnemyKind.SENTINELA_LASCA)
        assertSame("hammer down again at the impact", lasca.art(EnemyPose.ESPERA), lasca.art(EnemyPose.GOLPE))
        assertNotSame(lasca.art(EnemyPose.ESPERA), lasca.art(EnemyPose.PREPARO))
        val ancestral = EnemyVisualRegistry.of(EnemyKind.SENTINELA_ANCESTRAL)
        assertEquals(setOf(EnemyPose.ESPERA, EnemyPose.PREPARO, EnemyPose.GOLPE), ancestral.poses.keys)
        assertNotSame(ancestral.art(EnemyPose.ESPERA), ancestral.art(EnemyPose.PREPARO))
        assertNotSame(ancestral.art(EnemyPose.ESPERA), ancestral.art(EnemyPose.GOLPE))
        assertNotSame(ancestral.art(EnemyPose.PREPARO), ancestral.art(EnemyPose.GOLPE))
        assertNotNull(ancestral.art(EnemyPose.PREPARO).glowRes)
        assertNotNull(ancestral.art(EnemyPose.GOLPE).glowRes)
    }

    /** The margins in the sheet must be the real ones of the sprites (scripts/art/key_lote5.py prints them), or the swap would jump. */
    @Test fun poseMarginsMatchThePaintings() {
        val dir = java.io.File("src/main/res/drawable-nodpi")
        org.junit.Assume.assumeTrue("resources not reachable from the test working dir", dir.isDirectory)
        // Width and height straight from the PNG (IHDR) or lossless WebP (VP8L/VP8X) header: no image library on the unit-test classpath.
        fun size(name: String): Pair<Int, Int> {
            val webp = java.io.File(dir, "$name.webp")
            if (webp.isFile) {
                val b = webp.inputStream().use { it.readNBytes(30) }
                val chunk = String(b, 12, 4, Charsets.US_ASCII)
                return when (chunk) {
                    "VP8L" -> {
                        val v = (b[21].toInt() and 0xFF) or
                            ((b[22].toInt() and 0xFF) shl 8) or
                            ((b[23].toInt() and 0xFF) shl 16) or
                            ((b[24].toInt() and 0xFF) shl 24)
                        ((v and 0x3FFF) + 1) to (((v shr 14) and 0x3FFF) + 1)
                    }
                    "VP8X" -> {
                        val w = ((b[24].toInt() and 0xFF) or ((b[25].toInt() and 0xFF) shl 8) or ((b[26].toInt() and 0xFF) shl 16)) + 1
                        val h = ((b[27].toInt() and 0xFF) or ((b[28].toInt() and 0xFF) shl 8) or ((b[29].toInt() and 0xFF) shl 16)) + 1
                        w to h
                    }
                    else -> error("Unsupported WebP chunk $chunk in ${webp.name}")
                }
            }
            val b = java.io.File(dir, "$name.png").inputStream().use { it.readNBytes(24) }
            fun int(at: Int) = (0 until 4).fold(0) { acc, k -> (acc shl 8) or (b[at + k].toInt() and 0xFF) }
            return int(16) to int(20)
        }
        val cases = listOf(
            Triple(EnemyKind.KAEL, EnemyPose.PREPARO, "sprite_kael_preparo" to "sprite_kael_v2"),
            Triple(EnemyKind.KAEL, EnemyPose.GOLPE, "sprite_kael_golpe" to "sprite_kael_v2"),
            Triple(EnemyKind.KAEL, EnemyPose.FASE2_ESPERA, "sprite_kael_fase2" to "sprite_kael_v2"),
            Triple(EnemyKind.KAEL, EnemyPose.FASE2_PREPARO, "sprite_kael_fase2_preparo" to "sprite_kael_v2"),
            Triple(EnemyKind.ECO_LOBO, EnemyPose.PREPARO, "sprite_eco_lobo_bote" to "sprite_eco_lobo_repouso"),
            Triple(EnemyKind.SENTINELA_LASCA, EnemyPose.PREPARO, "sprite_sentinela_golpe" to "sprite_sentinela_v2"),
            Triple(EnemyKind.SENTINELA_ANCESTRAL, EnemyPose.PREPARO, "sprite_sentinela_ancestral_preparo" to "sprite_sentinela_ancestral"),
            Triple(EnemyKind.SENTINELA_ANCESTRAL, EnemyPose.GOLPE, "sprite_sentinela_ancestral_golpe" to "sprite_sentinela_ancestral")
        )
        for ((kind, pose, names) in cases) {
            val art = EnemyVisualRegistry.of(kind).art(pose)
            val (pw, ph) = size(names.first)
            val (rw, rh) = size(names.second)
            assertEquals("${names.first} top margin", (ph - rh).toFloat() / rh, art.extraTop, 1.5f / rh)
            assertEquals("${names.first} side margin", (pw - rw) / 2f / rw, art.extraSide, 1.5f / rw)
        }
    }
}
