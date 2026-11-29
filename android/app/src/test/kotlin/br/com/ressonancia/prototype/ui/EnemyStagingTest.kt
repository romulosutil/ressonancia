package br.com.ressonancia.prototype.ui

import androidx.compose.ui.geometry.Offset
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.replay.ReferenceScenarios
import br.com.ressonancia.core.rules.GameEngine
import org.junit.Assert.*
import org.junit.Test

/** 0.4.0 W12: attack staging, shake, frame cues (sounds, hitstop, slow motion) and the boss entrance rules. Pure functions: no rules involved. */
class EnemyStagingTest {
    private val lensTravel = 16f

    @Test fun everyStyleAnticipatesWithPreparoThenStrikesWithGolpeThenRests() {
        for (style in AttackStyle.values()) {
            assertEquals("$style anticipation", EnemyPose.PREPARO, enemyAttackStaging(style, .2f, lensTravel, false, 800).pose)
            assertEquals("$style impact", EnemyPose.GOLPE, enemyAttackStaging(style, BATTLE_IMPACT + .01f, lensTravel, false, 800).pose)
            assertNull("$style resting", enemyAttackStaging(style, .95f, lensTravel, false, 800).pose)
        }
    }

    @Test fun reducedMotionSwitchesPosesButNeverMoves() {
        for (style in AttackStyle.values()) for (i in 0..20) {
            val staging = enemyAttackStaging(style, i / 20f, lensTravel, true, 800)
            assertEquals(AttackStaging(pose = staging.pose), staging)
        }
        assertEquals(0f, stageShakeDp(8f, .1f, true), 0f)
    }

    @Test fun wolfSurgesInDepthAndSettlesWithoutMovingDownTheArena() {
        fun at(p: Float) = enemyAttackStaging(AttackStyle.ARC_LEAP, p, lensTravel, false, 800)
        assertEquals(Offset.Zero, at(0f).groundOffset)
        assertTrue(at(.16f).squash > .08f)
        val lens = at(BATTLE_IMPACT)
        assertEquals(1.38f, lens.lensScale, .001f)
        assertEquals(0f, lens.groundOffset.y, 0f)
        assertTrue(lens.groundOffset.x in 1f..lensTravel)
        assertTrue(lens.lift > 12f)
        assertTrue(at(.80f).lensScale in 1f..lens.lensScale)
        assertEquals(AttackStaging.None, at(1f))
        assertTrue(enemyAttackStaging(AttackStyle.ARC_LEAP, BATTLE_IMPACT, -lensTravel, false, 800).groundOffset.x < 0f)
    }

    @Test fun sentinelAndBossUseDifferentLensesAndPreserveContactCues() {
        val slam = enemyAttackStaging(AttackStyle.GROUND_SLAM, BATTLE_IMPACT, lensTravel, false, 800)
        val cleave = enemyAttackStaging(AttackStyle.SLASH_HITSTOP, BATTLE_IMPACT, lensTravel, false, 900)
        assertEquals(1.28f, slam.lensScale, .001f)
        assertEquals(1.32f, cleave.lensScale, .001f)
        assertTrue(slam.lift < cleave.lift)
        assertEquals(Offset.Zero, slam.contactOffset)
        assertEquals(0f, slam.sinceImpact, .001f)
        assertTrue(cleave.slash in 0f..1f)
    }

    @Test fun shakeIsAtMostEightDpFor250MsAndDecays() {
        var peak = 0f
        var t = 0f
        while (t <= .25f) { peak = maxOf(peak, kotlin.math.abs(stageShakeDp(20f, t, false))); t += .002f }
        assertTrue("peak $peak", peak in 1f..EnemyStagingTuning.SHAKE_MAX_DP)
        assertEquals(0f, stageShakeDp(8f, -1f, false), 0f)
        assertEquals(0f, stageShakeDp(8f, .26f, false), 0f)
        assertEquals(0f, stageShakeDp(0f, .1f, false), 0f)
    }

    @Test fun lethalBlowOnKaelIsSlowMotionWithTheFallSoundAndEveryKaelBlowHasHitstop() {
        val kael = ReferenceScenarios.createVisualCombatScenario()
        val dying = kael.copy(enemies = listOf(kael.enemies.single().copy(hp = 3, guard = 0)))
        val killTurn = GameEngine.resolveTurn(dying, HeroTurnPlan(HeroId.RHEN, paidActions = listOf(
            PlannedAction(ActionVerb.PLAY, dying.rhen.hand.first().primaryPhysicalId, ActionTarget.EnemyTarget(dying.enemies.single().instanceId)))), HeroTurnPlan(HeroId.ILSA))
        val killFrame = CombatPresentation.frames(killTurn).first { it.event is CombatDomainEvent.DamageDealtToEnemy }
        val cues = enemyFrameCues(killFrame)
        assertEquals("sfx_boss_fall", cues.fall)
        assertEquals(EnemyStagingTuning.BOSS_SLOW_MOTION, cues.slowMotion, 0f)
        // A non-lethal blow on the boss is neither slow nor falls.
        val tough = kael
        val hitTurn = GameEngine.resolveTurn(tough, HeroTurnPlan(HeroId.RHEN, paidActions = listOf(
            PlannedAction(ActionVerb.PLAY, tough.rhen.hand.first().primaryPhysicalId, ActionTarget.EnemyTarget(tough.enemies.single().instanceId)))), HeroTurnPlan(HeroId.ILSA))
        val frames = CombatPresentation.frames(hitTurn)
        val hit = enemyFrameCues(frames.first { it.event is CombatDomainEvent.DamageDealtToEnemy })
        assertNull(hit.fall); assertEquals(1f, hit.slowMotion, 0f)
        // Kael's own blow: heavy impact sound and a 60-80 ms hitstop; the Juízo rumble only when the special was announced.
        val kaelHit = frames.firstOrNull { it.event is CombatDomainEvent.DamageDealtToHero }
        if (kaelHit != null) {
            val c = enemyFrameCues(kaelHit)
            assertEquals("sfx_boss_heavy_hit", c.impact)
            assertTrue(c.hitstopMs in 60..80)
            assertEquals(kaelHit.before.enemies.single().currentIntention.isSpecial, c.windup != null)
        }
    }

    @Test fun cuesNeverChangeAnythingForNonCombatFrames() {
        val state = ReferenceScenarios.createVisualCombatScenario()
        val turn = GameEngine.resolveTurn(state, HeroTurnPlan(HeroId.RHEN), HeroTurnPlan(HeroId.ILSA))
        for (frame in CombatPresentation.frames(turn)) {
            if (frame.event !is CombatDomainEvent.DamageDealtToHero && frame.event !is CombatDomainEvent.DamageDealtToEnemy)
                assertEquals(EnemyFrameCues(), enemyFrameCues(frame))
        }
    }

    @Test fun everySoundIdOfEverySheetIsAnExistingRawResource() {
        val raw = br.com.ressonancia.prototype.R.raw::class.java
        for (spec in EnemyVisualRegistry.all) {
            val s = spec.personality.sounds
            listOfNotNull(s.attack, s.hurt, s.defeat, s.windup, s.impact, s.intro, s.fall).forEach {
                assertNotNull("$it of ${spec.kind}", runCatching { raw.getField(it) }.getOrNull())
            }
        }
        assertNotNull(raw.getField("music_boss_drone"))
    }

    @Test fun firstEntranceOfABossIsLongAndRepeatsAreShort() {
        BossIntroMemory.forget()
        assertEquals(BossIntroVariant.LONG, BossIntroMemory.variantFor("adv-1:KAEL"))
        assertEquals(BossIntroVariant.SHORT, BossIntroMemory.variantFor("adv-1:KAEL"))
        assertEquals("another adventure has its own first time", BossIntroVariant.LONG, BossIntroMemory.variantFor("adv-2:KAEL"))
        assertEquals(2500, BossIntroVariant.LONG.durationMs)
        assertEquals(800, BossIntroVariant.SHORT.durationMs)
        BossIntroMemory.forget()
    }
    // 0.5.1 "Olhar do Inverno": the frost chip reads the engine's own state (no rule of its own).
    @Test fun frostChipCountsTheTurnsTheEngineStillTreatsAsFrosted() {
        val base = GameEngine.setupCombat("frost-ui", "a1", 7L, listOf(EnemyKind.ECO_LOBO, EnemyKind.ECO_LOBO))
        val withPerk = base.copy(modifiers = br.com.ressonancia.core.content.JourneyBalance.modifiersFor(2, listOf(JourneyPerkId.DANO_ILSA), 90, 68))
        val target = withPerk.enemies.first()
        val (frozen, ok) = br.com.ressonancia.core.rules.DamageAndEffectsRules.applyControlToEnemy(withPerk, target.instanceId, false, "Congelar",
            mutableListOf(), isFreeze = true)
        assertTrue(ok)
        val t0 = frozen.turnNumber
        val linger = br.com.ressonancia.core.content.JourneyBalance.PERK_FROZEN_TARGET_ILSA_LINGER_TURNS
        for (turn in t0..t0 + linger + 2) {
            val st = frozen.copy(turnNumber = turn, enemies = frozen.enemies.map { it.copy(isControlledThisTurn = false, controlIsFreeze = false) })
            val enemy = st.enemies.first()
            val left = enemyFrostTurnsLeft(st, enemy)
            // Shown exactly while the engine still applies the bonus, with the turns that remain (this one included).
            assertEquals("turn $turn", st.perkTriggers.isFrosted(enemy, turn), left != null)
            if (left != null) assertEquals(t0 + linger - turn + 1, left)
            assertNull("the other enemy was not frozen", enemyFrostTurnsLeft(st, st.enemies[1]))
        }
        assertEquals(linger, enemyFrostTurnsLeft(frozen.copy(turnNumber = t0 + 1), frozen.enemies.first()))
        // Without the blessing there is no frost state, and a defeated enemy shows none.
        assertNull(enemyFrostTurnsLeft(base, base.enemies.first()))
        assertNull(enemyFrostTurnsLeft(frozen, frozen.enemies.first().copy(hp = 0)))
        assertTrue(frostDescriptionPt(1).contains("1 turno"))
        assertTrue(frostDescriptionPt(2).contains("2 turnos"))
    }
}
