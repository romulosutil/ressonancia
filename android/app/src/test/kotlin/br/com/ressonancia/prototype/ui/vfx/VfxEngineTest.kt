package br.com.ressonancia.prototype.ui.vfx

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawContext
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.DrawStyle
import androidx.compose.ui.graphics.drawscope.DrawTransform
import androidx.compose.ui.graphics.Canvas as ComposeCanvas
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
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
import br.com.ressonancia.prototype.ui.BattleImpactInk
import br.com.ressonancia.prototype.ui.battleAnchorInViewport
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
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

    @Test
    fun boundedColorCacheReutilizaInstanciaEEvitaCrescimentoIlimitado() {
        val cache = BoundedColorCache<Any>(maxEntries = VFX_COLOR_CACHE_CAPACITY)

        // Color.Transparent tem value.toLong() == 0L e não pode colidir com slots vazios.
        assertNull(cache[Color.Transparent])
        val transparentVal = Any()
        cache.put(Color.Transparent, transparentVal)
        assertSame(transparentVal, cache[Color.Transparent])
        assertEquals(1, cache.size)

        val entries = mutableListOf<Pair<Color, Any>>()
        entries += Color.Transparent to transparentVal
        for (i in 1 until VFX_COLOR_CACHE_CAPACITY) {
            val c = Color(0xFF000000 or i.toLong())
            val v = Any()
            cache.put(c, v)
            entries += c to v
        }
        assertEquals(VFX_COLOR_CACHE_CAPACITY, cache.size)
        entries.forEach { (c, expected) ->
            assertSame("Cache deve reutilizar instância para $c", expected, cache[c])
        }

        // Inserir além do limite mantém o teto de 32 entradas e despeja as mais antigas.
        val overflowColor = Color(0xFF123456)
        val overflowVal = Any()
        cache.put(overflowColor, overflowVal)
        assertEquals(VFX_COLOR_CACHE_CAPACITY, cache.size)
        assertSame(overflowVal, cache[overflowColor])
        assertNull("Entrada mais antiga deve ter sido despejada", cache[Color.Transparent])
        assertSame("Segunda entrada ainda deve permanecer no cache", entries[1].second, cache[entries[1].first])
    }

    @Test
    fun battleImpactInkReutilizaBrushDeGroundWaveERespeitaLimite() {
        val ink = BattleImpactInk(density = 2f)
        val ember = Color(0xFFFF6E2E)
        val first = ink.groundWaveBrush(ember)
        val second = ink.groundWaveBrush(ember)
        assertSame("GroundWave deve reutilizar o mesmo Brush para a mesma cor", first, second)
        assertEquals(1, ink.groundWaveBrushCacheSize)

        for (i in 1..48) {
            ink.groundWaveBrush(Color(0xFF010000 or i.toLong()))
        }
        assertEquals(VFX_COLOR_CACHE_CAPACITY, ink.groundWaveBrushCacheSize)
        val recreated = ink.groundWaveBrush(ember)
        assertNotSame("Cor despejada deve recriar Brush ao reentrar no cache", first, recreated)
        assertEquals(VFX_COLOR_CACHE_CAPACITY, ink.groundWaveBrushCacheSize)
    }

    @Test
    fun vfxModulateTintFilterReutilizaFiltroERespeitaLimite() {
        clearVfxModulateTintFilterCache()
        val cyan = VfxPalette.IlsaCyan
        val first = vfxModulateTintFilter(cyan)
        val second = vfxModulateTintFilter(cyan)
        assertSame("ColorFilter de tint deve ser reutilizado para a mesma cor", first, second)
        assertEquals(1, vfxModulateTintFilterCacheSize())

        for (i in 1..48) {
            vfxModulateTintFilter(Color(0xFF020000 or i.toLong()))
        }
        assertEquals(VFX_COLOR_CACHE_CAPACITY, vfxModulateTintFilterCacheSize())
        val recreated = vfxModulateTintFilter(cyan)
        assertNotSame("Filtro despejado deve ser recriado ao reentrar no cache", first, recreated)
        assertEquals(VFX_COLOR_CACHE_CAPACITY, vfxModulateTintFilterCacheSize())
        clearVfxModulateTintFilterCache()
    }

    @Test
    fun drawVfxCueComProgressEFlashExplicitosGeraAmostragemIdenticaACueCopy() {
        val explicitKit = testVfxRenderKit()
        val copyKit = testVfxRenderKit()
        val cues = listOf(
            VfxCue(
                kind = VfxEffectKind.RHEN_FLAME_STRIKE,
                origin = Offset(120f, 520f),
                target = Offset(240f, 180f),
                groundOriginY = 540f,
                groundTargetY = 220f,
                progress = 0f,
                flashStrength = 0f,
                hitCount = 2,
                emphasized = true,
                seed = 101
            ),
            VfxCue(
                kind = VfxEffectKind.ILSA_RESONANCE_WAVE,
                origin = Offset(280f, 520f),
                target = Offset(220f, 180f),
                groundOriginY = 540f,
                groundTargetY = 220f,
                progress = 0f,
                seed = 202
            ),
            VfxCue(
                kind = VfxEffectKind.DUET_RESONANCE,
                origin = Offset(110f, 520f),
                target = Offset(210f, 180f),
                groundOriginY = 540f,
                groundTargetY = 220f,
                secondaryOrigin = Offset(310f, 520f),
                progress = 0f,
                flashStrength = 0f,
                seed = 303
            ),
            VfxCue(
                kind = VfxEffectKind.ENEMY_BOSS_CLEAVE,
                origin = Offset(210f, 180f),
                target = Offset(130f, 520f),
                groundOriginY = 220f,
                groundTargetY = 540f,
                progress = 0f,
                flashStrength = 0f,
                cameraStrike = CameraStrike(HeroId.RHEN, CameraGuard.BROKEN),
                seed = 404
            ),
            VfxCue(
                kind = VfxEffectKind.ILSA_CRYSTAL,
                origin = Offset(280f, 520f),
                target = Offset(220f, 180f),
                groundOriginY = 540f,
                groundTargetY = 220f,
                progress = 0f,
                seed = 505
            ),
            VfxCue(
                kind = VfxEffectKind.BRIDGE_TRANSFER,
                origin = Offset(120f, 540f),
                target = Offset(300f, 540f),
                groundOriginY = 560f,
                groundTargetY = 560f,
                progress = 0f,
                seed = 606
            ),
            VfxCue(
                kind = VfxEffectKind.RANK_ARRIVAL,
                origin = Offset(160f, 540f),
                target = Offset(160f, 540f),
                groundOriginY = 560f,
                groundTargetY = 560f,
                progress = 0f,
                seed = 707
            ),
            VfxCue(
                kind = VfxEffectKind.GUARD_SHIELD,
                origin = Offset(280f, 520f),
                target = Offset(120f, 520f),
                groundOriginY = 540f,
                groundTargetY = 540f,
                progress = 0f,
                seed = 808
            ),
            VfxCue(
                kind = VfxEffectKind.HEAL_RESTORE,
                origin = Offset(200f, 480f),
                target = Offset(200f, 480f),
                groundOriginY = 520f,
                groundTargetY = 520f,
                progress = 0f,
                seed = 909
            ),
            VfxCue(
                kind = VfxEffectKind.VICTORY_CELEBRATION,
                origin = Offset(200f, 300f),
                target = Offset(200f, 300f),
                groundOriginY = 520f,
                groundTargetY = 520f,
                progress = 0f,
                seed = 777
            ),
            VfxCue(
                kind = VfxEffectKind.SEQUENCE_COMPLETE,
                origin = Offset(200f, 300f),
                target = Offset(200f, 300f),
                groundOriginY = 520f,
                groundTargetY = 520f,
                progress = 0f,
                seed = 333
            )
        )

        val samples = listOf(0.22f to 0f, 0.64f to 0.78f, 0.88f to 0.12f)
        for (cue in cues) {
            for ((p, flash) in samples) {
                val explicitScope = RecordingDrawScope()
                explicitScope.drawVfxCue(cue, explicitKit, progress = p, flashStrength = flash)

                val copyScope = RecordingDrawScope()
                copyScope.drawVfxCue(cue.copy(progress = p, flashStrength = flash), copyKit)

                assertEquals(
                    "drawVfxCue com progress=$p e flash=$flash deve ser idêntico a cue.copy para ${cue.kind}",
                    copyScope.commands,
                    explicitScope.commands
                )
            }
        }
    }

    @Test
    fun sessentaFramesDeCombateEVitoriaReutilizamCachesSemNovasEntradas() {
        clearVfxModulateTintFilterCache()
        val ink = BattleImpactInk(density = 2f)
        val kit = testVfxRenderKit()
        val combatCue = VfxCue(
            kind = VfxEffectKind.DUET_RESONANCE,
            origin = Offset(110f, 520f),
            target = Offset(210f, 180f),
            groundOriginY = 540f,
            groundTargetY = 220f,
            secondaryOrigin = Offset(310f, 520f),
            progress = 0f,
            seed = 77
        )
        val victoryCue = VfxCue(
            kind = VfxEffectKind.VICTORY_CELEBRATION,
            origin = Offset(200f, 300f),
            target = Offset(200f, 300f),
            groundOriginY = 520f,
            groundTargetY = 520f,
            progress = 0f,
            seed = 777
        )

        val combatTints = listOf(VfxPalette.IlsaCyan, VfxPalette.IlsaGold, VfxPalette.CardGoldHot, VfxPalette.GuardGlow)
        val initialBrushes = combatTints.map { ink.groundWaveBrush(it) }
        val initialFilters = combatTints.map { vfxModulateTintFilter(it) }

        val scope = RecordingDrawScope()
        for (frame in 0 until 60) {
            val p = frame / 59f
            val flash = if (frame in 33..36) 0.85f else 0f
            scope.commands.clear()
            scope.drawVfxCue(combatCue, kit, progress = p, flashStrength = flash)
            assertTrue("Frame de combate $frame deve emitir comandos de desenho", scope.commands.isNotEmpty())
            combatTints.forEachIndexed { idx, tint ->
                assertSame(initialBrushes[idx], ink.groundWaveBrush(tint))
                assertSame(initialFilters[idx], vfxModulateTintFilter(tint))
            }
        }
        assertEquals(combatTints.size, ink.groundWaveBrushCacheSize)
        assertEquals(combatTints.size, vfxModulateTintFilterCacheSize())

        for (frame in 0 until 60) {
            val p = frame / 60f
            scope.commands.clear()
            scope.drawVfxCue(victoryCue, kit, progress = p)
            assertTrue("Frame de vitória $frame deve emitir comandos de desenho", scope.commands.isNotEmpty())
        }
        clearVfxModulateTintFilterCache()
    }
}

private fun testVfxRenderKit(): VfxRenderKit {
    val kit = VfxRenderKit(density = 2f)
    listOf("primaryPath", "secondaryPath", "ribbonPath").forEach { fieldName ->
        val field = VfxRenderKit::class.java.getDeclaredField(fieldName)
        field.isAccessible = true
        field.set(kit, stubComposePath())
    }
    return kit
}

private fun stubComposePath(): Path = java.lang.reflect.Proxy.newProxyInstance(
    Path::class.java.classLoader,
    arrayOf(Path::class.java)
) { _, method, _ ->
    when (method.returnType) {
        Boolean::class.javaPrimitiveType -> false
        Int::class.javaPrimitiveType -> 0
        Float::class.javaPrimitiveType -> 0f
        else -> null
    }
} as Path

private class RecordingDrawScope(
    override val size: Size = Size(400f, 640f),
    override val density: Float = 2f,
    override val fontScale: Float = 1f,
    override val layoutDirection: LayoutDirection = LayoutDirection.Ltr
) : DrawScope {
    val commands = mutableListOf<String>()

    private val recordingTransform = object : DrawTransform {
        override val size: Size get() = this@RecordingDrawScope.size
        override val center: Offset get() = Offset(size.width * 0.5f, size.height * 0.5f)
        override fun inset(left: Float, top: Float, right: Float, bottom: Float) {
            this@RecordingDrawScope.commands += "inset($left,$top,$right,$bottom)"
        }
        override fun clipRect(left: Float, top: Float, right: Float, bottom: Float, clipOp: ClipOp) {
            this@RecordingDrawScope.commands += "clipRect($left,$top,$right,$bottom,$clipOp)"
        }
        override fun clipPath(path: Path, clipOp: ClipOp) {
            this@RecordingDrawScope.commands += "clipPath($clipOp)"
        }
        override fun translate(left: Float, top: Float) {
            this@RecordingDrawScope.commands += "translate($left,$top)"
        }
        override fun rotate(degrees: Float, pivot: Offset) {
            this@RecordingDrawScope.commands += "rotate($degrees,$pivot)"
        }
        override fun scale(scaleX: Float, scaleY: Float, pivot: Offset) {
            this@RecordingDrawScope.commands += "scale($scaleX,$scaleY,$pivot)"
        }
        override fun transform(matrix: androidx.compose.ui.graphics.Matrix) {
            this@RecordingDrawScope.commands += "transform"
        }
    }

    private val dummyCanvas = object : ComposeCanvas {
        override fun save() { this@RecordingDrawScope.commands += "save" }
        override fun restore() { this@RecordingDrawScope.commands += "restore" }
        override fun saveLayer(bounds: androidx.compose.ui.geometry.Rect, paint: androidx.compose.ui.graphics.Paint) {}
        override fun translate(dx: Float, dy: Float) {}
        override fun scale(sx: Float, sy: Float) {}
        override fun rotate(degrees: Float) {}
        override fun skew(sx: Float, sy: Float) {}
        override fun concat(matrix: androidx.compose.ui.graphics.Matrix) {}
        override fun clipRect(left: Float, top: Float, right: Float, bottom: Float, clipOp: ClipOp) {}
        override fun clipPath(path: Path, clipOp: ClipOp) {}
        override fun drawLine(p1: Offset, p2: Offset, paint: androidx.compose.ui.graphics.Paint) {}
        override fun drawRect(left: Float, top: Float, right: Float, bottom: Float, paint: androidx.compose.ui.graphics.Paint) {}
        override fun drawRoundRect(left: Float, top: Float, right: Float, bottom: Float, radiusX: Float, radiusY: Float, paint: androidx.compose.ui.graphics.Paint) {}
        override fun drawOval(left: Float, top: Float, right: Float, bottom: Float, paint: androidx.compose.ui.graphics.Paint) {}
        override fun drawCircle(center: Offset, radius: Float, paint: androidx.compose.ui.graphics.Paint) {}
        override fun drawArc(left: Float, top: Float, right: Float, bottom: Float, startAngle: Float, sweepAngle: Float, useCenter: Boolean, paint: androidx.compose.ui.graphics.Paint) {}
        override fun drawPath(path: Path, paint: androidx.compose.ui.graphics.Paint) {}
        override fun drawImage(image: ImageBitmap, topLeftOffset: Offset, paint: androidx.compose.ui.graphics.Paint) {}
        override fun drawImageRect(image: ImageBitmap, srcOffset: IntOffset, srcSize: IntSize, dstOffset: IntOffset, dstSize: IntSize, paint: androidx.compose.ui.graphics.Paint) {}
        override fun drawPoints(pointMode: PointMode, points: List<Offset>, paint: androidx.compose.ui.graphics.Paint) {}
        override fun drawRawPoints(pointMode: PointMode, points: FloatArray, paint: androidx.compose.ui.graphics.Paint) {}
        override fun drawVertices(vertices: androidx.compose.ui.graphics.Vertices, blendMode: BlendMode, paint: androidx.compose.ui.graphics.Paint) {}
        override fun enableZ() {}
        override fun disableZ() {}
    }

    override val drawContext: DrawContext = object : DrawContext {
        override var canvas: ComposeCanvas = dummyCanvas
        override var size: Size = this@RecordingDrawScope.size
        override val transform: DrawTransform = recordingTransform
    }

    override fun drawLine(brush: Brush, start: Offset, end: Offset, strokeWidth: Float, cap: StrokeCap, pathEffect: PathEffect?, alpha: Float, colorFilter: ColorFilter?, blendMode: BlendMode) {
        commands += "lineBrush($start,$end,$strokeWidth,$alpha,$blendMode)"
    }
    override fun drawLine(color: Color, start: Offset, end: Offset, strokeWidth: Float, cap: StrokeCap, pathEffect: PathEffect?, alpha: Float, colorFilter: ColorFilter?, blendMode: BlendMode) {
        commands += "lineColor($color,$start,$end,$strokeWidth,$alpha,$blendMode)"
    }
    override fun drawRect(brush: Brush, topLeft: Offset, size: Size, alpha: Float, style: DrawStyle, colorFilter: ColorFilter?, blendMode: BlendMode) {
        commands += "rectBrush($topLeft,$size,$alpha,$blendMode)"
    }
    override fun drawRect(color: Color, topLeft: Offset, size: Size, alpha: Float, style: DrawStyle, colorFilter: ColorFilter?, blendMode: BlendMode) {
        commands += "rectColor($color,$topLeft,$size,$alpha,$blendMode)"
    }
    override fun drawImage(image: ImageBitmap, topLeft: Offset, alpha: Float, style: DrawStyle, colorFilter: ColorFilter?, blendMode: BlendMode) {
        commands += "image($topLeft,$alpha,$blendMode)"
    }
    @Deprecated("Deprecated in DrawScope")
    override fun drawImage(image: ImageBitmap, srcOffset: IntOffset, srcSize: IntSize, dstOffset: IntOffset, dstSize: IntSize, alpha: Float, style: DrawStyle, colorFilter: ColorFilter?, blendMode: BlendMode) {
        commands += "imageRect($dstOffset,$dstSize,$alpha,$blendMode)"
    }
    override fun drawRoundRect(brush: Brush, topLeft: Offset, size: Size, cornerRadius: CornerRadius, alpha: Float, style: DrawStyle, colorFilter: ColorFilter?, blendMode: BlendMode) {
        commands += "roundRectBrush($topLeft,$size,$alpha,$blendMode)"
    }
    override fun drawRoundRect(color: Color, topLeft: Offset, size: Size, cornerRadius: CornerRadius, style: DrawStyle, alpha: Float, colorFilter: ColorFilter?, blendMode: BlendMode) {
        commands += "roundRectColor($color,$topLeft,$size,$alpha,$blendMode)"
    }
    override fun drawCircle(brush: Brush, radius: Float, center: Offset, alpha: Float, style: DrawStyle, colorFilter: ColorFilter?, blendMode: BlendMode) {
        commands += "circleBrush($radius,$center,$alpha,$blendMode)"
    }
    override fun drawCircle(color: Color, radius: Float, center: Offset, alpha: Float, style: DrawStyle, colorFilter: ColorFilter?, blendMode: BlendMode) {
        commands += "circleColor($color,$radius,$center,$alpha,$blendMode)"
    }
    override fun drawOval(brush: Brush, topLeft: Offset, size: Size, alpha: Float, style: DrawStyle, colorFilter: ColorFilter?, blendMode: BlendMode) {
        commands += "ovalBrush($topLeft,$size,$alpha,$blendMode)"
    }
    override fun drawOval(color: Color, topLeft: Offset, size: Size, alpha: Float, style: DrawStyle, colorFilter: ColorFilter?, blendMode: BlendMode) {
        commands += "ovalColor($color,$topLeft,$size,$alpha,$blendMode)"
    }
    override fun drawArc(brush: Brush, startAngle: Float, sweepAngle: Float, useCenter: Boolean, topLeft: Offset, size: Size, alpha: Float, style: DrawStyle, colorFilter: ColorFilter?, blendMode: BlendMode) {
        commands += "arcBrush($startAngle,$sweepAngle,$topLeft,$size,$alpha,$blendMode)"
    }
    override fun drawArc(color: Color, startAngle: Float, sweepAngle: Float, useCenter: Boolean, topLeft: Offset, size: Size, alpha: Float, style: DrawStyle, colorFilter: ColorFilter?, blendMode: BlendMode) {
        commands += "arcColor($color,$startAngle,$sweepAngle,$topLeft,$size,$alpha,$blendMode)"
    }
    override fun drawPath(path: Path, color: Color, alpha: Float, style: DrawStyle, colorFilter: ColorFilter?, blendMode: BlendMode) {
        commands += "pathColor($color,$alpha,$blendMode)"
    }
    override fun drawPath(path: Path, brush: Brush, alpha: Float, style: DrawStyle, colorFilter: ColorFilter?, blendMode: BlendMode) {
        commands += "pathBrush($alpha,$blendMode)"
    }
    override fun drawPoints(points: List<Offset>, pointMode: PointMode, color: Color, strokeWidth: Float, cap: StrokeCap, pathEffect: PathEffect?, alpha: Float, colorFilter: ColorFilter?, blendMode: BlendMode) {
        commands += "pointsColor(${points.size},$alpha)"
    }
    override fun drawPoints(points: List<Offset>, pointMode: PointMode, brush: Brush, strokeWidth: Float, cap: StrokeCap, pathEffect: PathEffect?, alpha: Float, colorFilter: ColorFilter?, blendMode: BlendMode) {
        commands += "pointsBrush(${points.size},$alpha)"
    }
}
