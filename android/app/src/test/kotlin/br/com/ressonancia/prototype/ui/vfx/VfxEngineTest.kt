package br.com.ressonancia.prototype.ui.vfx

import androidx.compose.ui.geometry.Offset
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.ActionVerb
import br.com.ressonancia.core.model.CardAbilityId
import br.com.ressonancia.core.model.CardRank
import br.com.ressonancia.core.model.CauseAndEffectEntry
import br.com.ressonancia.core.model.CombatDomainEvent
import br.com.ressonancia.core.model.HeroId
import br.com.ressonancia.core.replay.ReferenceScenarios
import br.com.ressonancia.prototype.ui.BATTLE_IMPACT
import br.com.ressonancia.prototype.ui.BattleCardVisual
import br.com.ressonancia.prototype.ui.BattleFrame
import br.com.ressonancia.prototype.ui.battleAnchorInViewport
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Testes unitários para matemática 2.5D, curvas de easing e roteamento de eventos do [VfxEngine]. */
class VfxEngineTest {

    private fun frameFor(
        event: CombatDomainEvent,
        card: BattleCardVisual? = null,
        hpLost: Int = 0,
        guardLost: Int = 0,
        guardGained: Int = 0
    ): BattleFrame {
        val state = ReferenceScenarios.createVisualCombatScenario()
        return BattleFrame(
            index = 1,
            step = CauseAndEffectEntry(
                stepIndex = 1,
                actorHeroId = card?.heroId,
                causeTitlePt = "Teste",
                effectSummaryPt = "Resumo",
                damageToHp = hpLost,
                damageToGuard = guardLost,
                guardGained = guardGained,
                confirmedEvent = event
            ),
            before = state,
            after = state,
            card = card
        )
    }

    @Test
    fun curvasDeEasingE25DMantemLimitesEEscalaDecrescente() {
        assertEquals(0f, vfxEaseOutBack(0f), 0.001f)
        assertTrue("EaseOutBack deve gerar overshoot acima de 1f antes de assentar", vfxEaseOutBack(0.62f) > 1f)
        assertEquals(1f, vfxEaseOutBack(1f), 0.001f)

        assertEquals(0f, vfxEaseInExpo(0f), 0.001f)
        assertEquals(1f, vfxEaseInExpo(1f), 0.001f)
        assertEquals(0f, vfxEaseOutExpo(0f), 0.001f)
        assertEquals(1f, vfxEaseOutExpo(1f), 0.001f)

        assertTrue("Mola subamortecida deve ultrapassar 1f no pico inicial", vfxSpringPop(0.24f) > 1f)
        assertEquals(1f, vfxSpringPop(1f), 0.001f)

        assertEquals(1f, vfxTwoFrameFlash(0f), 0.001f)
        assertTrue(vfxTwoFrameFlash(16f) in 0.4f..0.6f)
        assertEquals(0f, vfxTwoFrameFlash(40f), 0.001f)

        val origin = Offset(180f, 520f)
        val target = Offset(200f, 180f)
        val near = vfxArcSample25D(origin, target, 540f, 220f, 0.05f, 80f, 30f)
        val mid = vfxArcSample25D(origin, target, 540f, 220f, 0.50f, 80f, 30f)
        val far = vfxArcSample25D(origin, target, 540f, 220f, 0.95f, 80f, 30f)

        assertTrue("Escala Z deve diminuir da carta até o inimigo", near.scale > mid.scale && mid.scale > far.scale)
        assertTrue("Arco Bézier deve elevar o projétil acima da linha do chão", mid.screen.y < mid.ground.y)
    }

    @Test
    fun roteiaRhenIlsaDuetGuardaEVitoriaCorretamente() {
        val rules = RulesetCatalogue.defaultRuleset
        val rhenCard = BattleCardVisual(CardAbilityId.CORTE_SOLAR, CardRank.GOLD, HeroId.RHEN, listOf("r1"), rules = rules)
        val ilsaCard = BattleCardVisual(CardAbilityId.PRISAO_CRISTAL, CardRank.SILVER, HeroId.ILSA, listOf("i1"), rules = rules)
        val eloCard = BattleCardVisual(CardAbilityId.ELO_INSPIRACAO, CardRank.SILVER, HeroId.ILSA, listOf("i2"), rules = rules)

        val rhenHit = frameFor(
            CombatDomainEvent.DamageDealtToEnemy(HeroId.RHEN, "Corte Solar", "e1", "Eco-Lobo", 26, 26, 0, 26, 10, 0),
            card = rhenCard,
            hpLost = 26
        )
        assertEquals(VfxEffectKind.RHEN_FLAME_STRIKE, VfxEngine.resolveEffectKind(rhenHit))

        val ilsaHit = frameFor(
            CombatDomainEvent.DamageDealtToEnemy(HeroId.ILSA, "Prisão de Cristal", "e1", "Eco-Lobo", 10, 10, 0, 10, 20, 0),
            card = ilsaCard,
            hpLost = 10
        )
        assertEquals(VfxEffectKind.ILSA_CRYSTAL, VfxEngine.resolveEffectKind(ilsaHit))

        val resonanceHit = frameFor(
            CombatDomainEvent.DamageDealtToEnemy(null, "Ressonância Dupla", "e1", "Kael", 50, 50, 0, 50, 100, 0, isResonance = true),
            hpLost = 50
        )
        assertEquals(VfxEffectKind.DUET_RESONANCE, VfxEngine.resolveEffectKind(resonanceHit))

        val promotion = frameFor(
            CombatDomainEvent.CardPromoted(HeroId.RHEN, "r1", CardRank.BRONZE, CardRank.SILVER),
            card = eloCard
        )
        assertEquals(VfxEffectKind.RANK_ARRIVAL, VfxEngine.resolveEffectKind(promotion))

        val guard = frameFor(
            CombatDomainEvent.GuardGainedByHero(HeroId.RHEN, 12, 12, "Véu Espelhado"),
            guardGained = 12
        )
        assertEquals(VfxEffectKind.GUARD_SHIELD, VfxEngine.resolveEffectKind(guard))

        val victory = frameFor(CombatDomainEvent.CombatEnded(victory = true, turnNumber = 4))
        assertEquals(VfxEffectKind.VICTORY_CELEBRATION, VfxEngine.resolveEffectKind(victory))

        val defeat = frameFor(CombatDomainEvent.CombatEnded(victory = false, turnNumber = 4))
        assertNull(VfxEngine.resolveEffectKind(defeat))

        val move = frameFor(
            CombatDomainEvent.ActionExecuted(HeroId.RHEN, "M", ActionVerb.FREE_MOVE, summaryPt = "Move")
        )
        assertNull(VfxEngine.resolveEffectKind(move))
    }

    @Test
    fun roteiaAtaquesDeInimigosPorEstiloEIdentidadeDeEra() {
        val wolfState = br.com.ressonancia.core.rules.GameEngine.setupCombat(
            "npc-wolf", "a1", 42L,
            listOf(br.com.ressonancia.core.model.EnemyKind.ECO_LOBO, br.com.ressonancia.core.model.EnemyKind.SENTINELA_LASCA)
        )
        val wolfHit = BattleFrame(
            index = 2,
            step = CauseAndEffectEntry(
                stepIndex = 2,
                actorHeroId = null,
                causeTitlePt = "Bote",
                effectSummaryPt = "Dano",
                damageToHp = 8,
                confirmedEvent = CombatDomainEvent.DamageDealtToHero(
                    wolfState.enemies[0].instanceId, "Eco-Lobo", HeroId.RHEN, 8, 8, 0, 8, 72, 0
                )
            ),
            before = wolfState,
            after = wolfState,
            card = null
        )
        assertEquals(VfxEffectKind.ENEMY_BEAST_CLAW, VfxEngine.resolveEffectKind(wolfHit))

        val sentinelHit = wolfHit.copy(
            step = wolfHit.step.copy(
                confirmedEvent = CombatDomainEvent.DamageDealtToHero(
                    wolfState.enemies[1].instanceId, "Sentinela de Lasca", HeroId.RHEN, 12, 12, 0, 12, 60, 0
                )
            )
        )
        assertEquals(VfxEffectKind.ENEMY_HEAVY_SLAM, VfxEngine.resolveEffectKind(sentinelHit))

        val kaelState = ReferenceScenarios.createVisualCombatScenario()
        val kaelHit = BattleFrame(
            index = 3,
            step = CauseAndEffectEntry(
                stepIndex = 3,
                actorHeroId = null,
                causeTitlePt = "Corte",
                effectSummaryPt = "Dano",
                damageToHp = 18,
                confirmedEvent = CombatDomainEvent.DamageDealtToHero(
                    kaelState.enemies.single().instanceId, "Kael", HeroId.ILSA, 18, 18, 0, 18, 42, 0
                )
            ),
            before = kaelState,
            after = kaelState,
            card = null
        )
        assertEquals(VfxEffectKind.ENEMY_BOSS_CLEAVE, VfxEngine.resolveEffectKind(kaelHit))
        val kaelCue = VfxEngine.cueForFrame(kaelHit, Offset(180f, 180f), Offset(260f, 520f), 220f, 540f, progress = BATTLE_IMPACT)
        assertNotNull(kaelCue)
        assertTrue(kaelCue!!.emphasized)
        assertNull(kaelCue.accentOverride)

        val volteriaState = br.com.ressonancia.core.rules.GameEngine.setupCombat(
            "npc-volteria", "v5", 42L,
            listOf(br.com.ressonancia.core.model.EnemyKind.AURORA_PERPETUA)
        )
        val auroraHit = BattleFrame(
            index = 4,
            step = CauseAndEffectEntry(
                stepIndex = 4,
                actorHeroId = null,
                causeTitlePt = "Descarga",
                effectSummaryPt = "Dano",
                damageToHp = 18,
                confirmedEvent = CombatDomainEvent.DamageDealtToHero(
                    volteriaState.enemies.single().instanceId, "Aurora Perpétua", HeroId.RHEN, 18, 18, 0, 18, 62, 0
                )
            ),
            before = volteriaState,
            after = volteriaState,
            card = null
        )
        assertEquals(VfxEffectKind.ENEMY_BOSS_CLEAVE, VfxEngine.resolveEffectKind(auroraHit))
        val auroraCue = VfxEngine.cueForFrame(auroraHit, Offset(180f, 180f), Offset(100f, 520f), 220f, 540f, progress = BATTLE_IMPACT)
        assertNotNull(auroraCue)
        assertNotNull("Skins de Voltéria devem carregar acento próprio no cue", auroraCue!!.accentOverride)
    }

    @Test
    fun cameraStrikePreservesGuardResultDirectionAndAnchorsOutsideTheArena() {
        val source = battleAnchorInViewport(Offset(105f, 619f), Offset(10f, 25f))
        val target = battleAnchorInViewport(Offset(310f, 640f), Offset(10f, 25f))
        val full = frameFor(CombatDomainEvent.DamageDealtToHero(
            "e1", "Kael", HeroId.ILSA, 12, 12, 12, 0, 60, 0), guardLost = 12)
        val partial = frameFor(CombatDomainEvent.DamageDealtToHero(
            "e1", "Kael", HeroId.RHEN, 12, 12, 4, 8, 52, 0), hpLost = 8, guardLost = 4)
        val fullCue = VfxEngine.cueForFrame(full, source, target, 260f, 310f, progress = BATTLE_IMPACT)!!
        val partialCue = VfxEngine.cueForFrame(partial, source, target, 260f, 310f, progress = BATTLE_IMPACT, reducedMotion = true)!!
        assertEquals(Offset(95f, 594f), fullCue.origin)
        assertEquals(Offset(300f, 615f), fullCue.target)
        assertEquals(CameraStrike(HeroId.ILSA, CameraGuard.ABSORBED), fullCue.cameraStrike)
        assertEquals(1f, fullCue.cameraStrike!!.side, 0f)
        assertEquals(CameraStrike(HeroId.RHEN, CameraGuard.BROKEN), partialCue.cameraStrike)
        assertEquals(-1f, partialCue.cameraStrike!!.side, 0f)
        assertTrue(partialCue.reducedMotion)
        assertEquals(listOf("−12 Guarda", "Bloqueado"), VfxEngine.floatingNumbersFor(full).map { it.text })
        assertEquals(listOf("−8 Vida", "−4 Guarda"), VfxEngine.floatingNumbersFor(partial).map { it.text })
    }

    @Test
    fun geraNumerosFlutuantesEstilizadosEPreservaReducedMotion() {
        val rules = RulesetCatalogue.defaultRuleset
        val card = BattleCardVisual(CardAbilityId.CORTE_SOLAR, CardRank.GOLD, HeroId.RHEN, listOf("r1"), rules = rules)
        val hit = frameFor(
            CombatDomainEvent.DamageDealtToEnemy(HeroId.RHEN, "Corte Solar", "e1", "Kael", 26, 26, 6, 20, 100, 0),
            card = card,
            hpLost = 20,
            guardLost = 6
        )

        val cue = VfxEngine.cueForFrame(
            frame = hit,
            origin = Offset(100f, 500f),
            target = Offset(180f, 180f),
            groundOriginY = 520f,
            groundTargetY = 210f,
            progress = BATTLE_IMPACT,
            flashStrength = 0.8f,
            hitCount = 1,
            reducedMotion = true
        )
        assertNotNull(cue)
        assertTrue(cue!!.reducedMotion)
        assertTrue(cue.emphasized)

        val popups = VfxEngine.floatingNumbersFor(hit, healAmount = 5)
        assertEquals(3, popups.size)
        assertEquals("−20 Vida", popups[0].text)
        assertEquals(VfxPopupKind.DAMAGE, popups[0].kind)
        assertEquals("−6 Guarda", popups[1].text)
        assertEquals(VfxPopupKind.GUARD_LOST, popups[1].kind)
        assertEquals("+5 Vida", popups[2].text)
        assertEquals(VfxPopupKind.HEAL, popups[2].kind)

        val blocked = frameFor(
            CombatDomainEvent.DamageDealtToEnemy(HeroId.RHEN, "Corte Solar", "e1", "Kael", 0, 0, 0, 0, 100, 10)
        )
        val blockedPopups = VfxEngine.floatingNumbersFor(blocked)
        assertEquals(1, blockedPopups.size)
        assertEquals("Bloqueado", blockedPopups.single().text)
        assertEquals(VfxPopupKind.BLOCKED, blockedPopups.single().kind)
    }
}
