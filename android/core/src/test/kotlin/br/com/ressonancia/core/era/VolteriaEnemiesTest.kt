package br.com.ressonancia.core.era

import br.com.ressonancia.core.adventure.JourneyDirector
import br.com.ressonancia.core.content.EnemySkinCatalogue
import br.com.ressonancia.core.content.EraCatalogue
import br.com.ressonancia.core.content.JourneyBalance
import br.com.ressonancia.core.content.OverloadCatalogue
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.playtest.CoopPlaytestHarness
import br.com.ressonancia.core.playtest.Profile
import br.com.ressonancia.core.rules.GameEngine
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Random

/**
 * Peles de Voltéria (Etapa 4, Passo 2, B4.4): cada pele joga exatamente como o seu perfil (mesma seed, mesmos eventos a menos dos nomes),
 * inclusive a Vida e o papel dos Drones, a Carga inicial e a Fase 2 da Aurora; nenhum texto de luta da Aurora diz "Kael"; e as duas
 * torções da Sobrecarga com os inimigos reais (Segurança Cromado +Guarda só na intenção de um turno de Sobrecarga; Aurora na Fase 2 com
 * a Rede subindo +2), que o Passo 1 só tinha coberto com um mapeamento de teste.
 */
class VolteriaEnemiesTest {
    private val json = Json { encodeDefaults = true; ignoreUnknownKeys = true }
    private val base = RulesetCatalogue.localJourneyRuleset
    private val events = ListSerializer(CombatDomainEvent.serializer())

    /** The profile's name on screen of each intention id (the names the skins replace). */
    private val profileTitles = mapOf(
        "eco_lobo_mordida" to "Mordida", "eco_lobo_uivo" to "Uivo",
        "sentinela_guarda" to "Erguer Lasca", "sentinela_golpe" to "Golpe de Lasca",
        "sentinela_ancestral_escudo" to "Erguer Escudo Ancestral", "sentinela_ancestral_golpe" to "Golpe Ancestral",
        "sentinela_ancestral_marco" to "Marco Ancestral",
        "kael_lamina_cinzenta" to "Lâmina Cinzenta", "kael_varredura" to "Varredura", "kael_muralha" to "Muralha",
        "kael_brasa_fria" to "Brasa Fria", "kael_carga_dobrada" to "Carga Dobrada", "kael_juizo" to "Juízo das Cinzas"
    )

    private fun heroMax(level: Int) = (80 + (level - 1) * JourneyBalance.RHEN_HP_PER_LEVEL) to (60 + (level - 1) * JourneyBalance.ILSA_HP_PER_LEVEL)

    private fun mods(level: Int, eraId: String): CombatModifiers {
        val (r, i) = heroMax(level)
        return JourneyBalance.modifiersFor(level, emptyList(), r, i, eraId = eraId)
    }

    private fun fight(kinds: List<EnemyKind>, level: Int, eraId: String, seed: Long, openingCharge: Int = 0): CombatState {
        val m = mods(level, eraId)
        return GameEngine.setupCombat("vk_fight", "a1", seed, kinds, bossOpeningCharge = openingCharge, config = JourneyBalance.deriveConfig(base, m))
            .copy(modifiers = m)
    }

    private fun cfg(state: CombatState): RulesetConfig = RulesetCatalogue.configFor(state)

    /** [text] of a fight of skins rewritten with the names of their profiles (kind, code, name and intention names). */
    private fun asProfile(text: String): String {
        var t = text
        for (skin in EnemySkinCatalogue.skins) {
            t = t.replace("\"${skin.kind.name}\"", "\"${skin.profile.name}\"")
                .replace(skin.kind.code + "_", skin.profile.code + "_")
                .replace(skin.kind.displayName, skin.profile.displayName)
            for ((id, title) in skin.intentionTitlesPt.entries.sortedByDescending { it.value.length }) t = t.replace(title, profileTitles.getValue(id))
        }
        return t
    }

    private data class Played(val events: String, val last: String, val raw: List<CombatDomainEvent>, val state: CombatState)

    private fun play(start: CombatState, seed: Long): Played {
        val all = mutableListOf<CombatDomainEvent>()
        val f = CoopPlaytestHarness.fight(start, Profile.BOT to Profile.BOT, cfg(start), Random(seed)) { _, ev -> all += ev }
        return Played(json.encodeToString(events, all), json.encodeToString(CombatState.serializer(), f.state), all, f.state)
    }

    /** The encounters of Voltéria next to their profile's, at the level of the act where they appear (Aurora with its opening Carga). */
    private val pairs: List<Triple<List<EnemyKind>, List<EnemyKind>, Pair<Int, Int>>> = listOf(
        Triple(listOf(EnemyKind.DRONE_VARREDURA, EnemyKind.DRONE_VARREDURA), listOf(EnemyKind.ECO_LOBO, EnemyKind.ECO_LOBO), 1 to 0),
        Triple(listOf(EnemyKind.SEGURANCA_CROMADO, EnemyKind.DRONE_VARREDURA), listOf(EnemyKind.SENTINELA_LASCA, EnemyKind.ECO_LOBO), 1 to 0),
        Triple(List(3) { EnemyKind.DRONE_VARREDURA }, List(3) { EnemyKind.ECO_LOBO }, 2 to 0),
        Triple(listOf(EnemyKind.EXECUTOR_CROMO, EnemyKind.DRONE_VARREDURA), listOf(EnemyKind.SENTINELA_ANCESTRAL, EnemyKind.ECO_LOBO), 4 to 0),
        Triple(listOf(EnemyKind.AURORA_PERPETUA), listOf(EnemyKind.KAEL), 5 to JourneyBalance.KAEL_BASE_OPENING_CHARGE)
    )

    @Test fun withoutOverloadEverySkinPlaysExactlyLikeItsProfile() {
        var auroraPhase2 = 0
        for ((skins, profiles, levelCharge) in pairs) for (seed in 1L..6L) {
            val (level, charge) = levelCharge
            val label = "$skins nível $level seed $seed"
            val skinStart = fight(skins, level, EraCatalogue.PRESENTE, seed, charge)
            val profileStart = fight(profiles, level, EraCatalogue.PRESENTE, seed, charge)
            assertEquals("$label: sem Sobrecarga", null, skinStart.gridMeter)
            // Vida, papel na matilha, ciclo e Carga inicial do perfil.
            assertEquals(label, profileStart.enemies.map { it.maxHp }, skinStart.enemies.map { it.maxHp })
            assertEquals(label, profileStart.enemies.map { it.targetsLowestHp }, skinStart.enemies.map { it.targetsLowestHp })
            assertEquals(label, profileStart.enemies.map { it.cycleStep }, skinStart.enemies.map { it.cycleStep })
            assertEquals(label, profileStart.enemies.map { it.charge }, skinStart.enemies.map { it.charge })
            assertEquals(label, skins, skinStart.enemies.map { it.kind })
            assertEquals(label, asProfile(json.encodeToString(CombatState.serializer(), skinStart)), json.encodeToString(CombatState.serializer(), profileStart))
            val s = play(skinStart, seed)
            val p = play(profileStart, seed)
            assertEquals("$label: eventos", p.events, asProfile(s.events))
            assertEquals("$label: estado final", p.last, asProfile(s.last))
            assertNotEquals("$label: os nomes da pele aparecem", p.events, s.events)
            if (skins == listOf(EnemyKind.AURORA_PERPETUA)) {
                val entered = s.raw.filterIsInstance<CombatDomainEvent.BossPhase2Entered>()
                if (entered.isNotEmpty()) {
                    auroraPhase2++
                    assertEquals(EnemyKind.AURORA_PERPETUA.displayName, entered.single().enemyNamePt)
                    assertEquals(JourneyBalance.kaelLevel5.maxHp / 2, entered.single().thresholdHp)
                }
            }
        }
        assertTrue("a Aurora entrou na Fase 2 em alguma seed", auroraPhase2 > 0)
    }

    @Test fun theDronesHaveTheWolvesVidaAndPackRoles() {
        val drones = fight(List(3) { EnemyKind.DRONE_VARREDURA }, 2, EraCatalogue.FUTURO_VOLTERIA, 5L)
        val c = cfg(drones)
        assertEquals(List(3) { c.ecoLoboMaxHp }, drones.enemies.map { it.maxHp })
        assertEquals(listOf(false, c.ecoLoboComplementaryTargets, false), drones.enemies.map { it.targetsLowestHp })
        // O ciclo (já avançado pela revelação do turno 1) é o da matilha de Eco-Lobos com a mesma seed.
        val wolves = fight(List(3) { EnemyKind.ECO_LOBO }, 2, EraCatalogue.FUTURO_VOLTERIA, 5L)
        assertEquals(wolves.enemies.map { it.cycleStep }, drones.enemies.map { it.cycleStep })
        assertEquals(wolves.enemies.map { it.currentIntention.damageComponents }, drones.enemies.map { it.currentIntention.damageComponents })
        assertEquals(listOf("drone_varredura_1", "drone_varredura_2", "drone_varredura_3"), drones.enemies.map { it.instanceId })
        assertTrue(drones.enemies.all { !it.kind.isBossOrElite && it.charge == 0 })
        // Os nomes das intenções são da pele (o ciclo Mordida, Mordida, Uivo do perfil vira Disparo, Disparo, Sincronizar).
        val titles = mutableSetOf<String>()
        var s = drones
        repeat(3) { titles += s.enemies.map { it.currentIntention.titlePt }; s = resolve(s).nextState }
        assertEquals(setOf("Disparo de Varredura", "Sincronizar"), titles)
    }

    @Test fun theAuroraTakesKaelsOpeningCargaAndPhase2() {
        for (charge in 0..3) {
            val aurora = fight(listOf(EnemyKind.AURORA_PERPETUA), 5, EraCatalogue.FUTURO_VOLTERIA, 2L, charge)
            assertEquals(charge, aurora.enemies.single().charge)
            assertEquals(JourneyBalance.kaelLevel5.maxHp, aurora.enemies.single().maxHp)
        }
        assertTrue(JourneyDirector.takesOpeningCharge(EnemyKind.AURORA_PERPETUA))
        assertFalse(JourneyDirector.takesOpeningCharge(EnemyKind.EXECUTOR_CROMO))
        assertEquals(EnemyKind.AURORA_PERPETUA, JourneyDirector.openingChargeBoss(br.com.ressonancia.core.content.JourneyCatalogue.volteria))
        assertEquals(EnemyKind.KAEL, JourneyDirector.openingChargeBoss(br.com.ressonancia.core.content.JourneyCatalogue.world1))
        val start = fight(listOf(EnemyKind.AURORA_PERPETUA), 5, EraCatalogue.FUTURO_VOLTERIA, 2L)
        val half = start.copy(enemies = start.enemies.map { it.copy(hp = it.maxHp / 2) })
        assertFalse(start.enemies.single().isPhase2)
        assertTrue(half.enemies.single().isPhase2)
        assertEquals(EnemyKind.KAEL, EnemySkinCatalogue.profileOf(EnemyKind.AURORA_PERPETUA))
    }

    @Test fun noFightTextOfTheAuroraSaysKael() {
        for (seed in 1L..4L) {
            val start = fight(listOf(EnemyKind.AURORA_PERPETUA), 5, EraCatalogue.FUTURO_VOLTERIA, seed, JourneyBalance.KAEL_BASE_OPENING_CHARGE)
            val played = play(start, seed)
            assertTrue("seed $seed: a luta teve Sobrecarga", played.raw.any { it is CombatDomainEvent.OverloadStarted })
            for (text in listOf(played.events, played.last, json.encodeToString(CombatState.serializer(), start))) {
                assertFalse("seed $seed: \"Kael\" num texto da Aurora", text.contains("Kael"))
                assertFalse("seed $seed: \"Juízo\" num texto da Aurora", text.contains("Juízo"))
            }
            assertTrue(played.events.contains("Aurora Perpétua"))
        }
        // Os nomes de todas as intenções da Aurora são os da tabela da cartas-mundos §2.2.
        assertEquals(
            setOf("Lâmina de Dados", "Varredura de Feixe", "Firewall", "Pulso de Fuligem", "Reinicialização", "Dia Perfeito"),
            EnemySkinCatalogue.skinOf(EnemyKind.AURORA_PERPETUA)!!.intentionTitlesPt.values.toSet()
        )
    }

    // ---- Sobrecarga com os inimigos reais ----

    private fun resolve(state: CombatState, config: RulesetConfig = cfg(state)): TurnResolutionResult =
        GameEngine.resolveTurn(state, HeroTurnPlan(HeroId.RHEN), HeroTurnPlan(HeroId.ILSA), autoDiscardExcessForHeroes = setOf(HeroId.RHEN, HeroId.ILSA), config = config)

    /** A level-1 Voltéria fight with high Vida (12 turns of passing). */
    private fun tough(kinds: List<EnemyKind>, seed: Long = 3L): CombatState {
        val m = JourneyBalance.modifiersFor(1, emptyList(), 999, 999, eraId = EraCatalogue.FUTURO_VOLTERIA)
        return GameEngine.setupCombat("vk_tough", "a1", seed, kinds, config = JourneyBalance.deriveConfig(base, m)).copy(modifiers = m)
    }

    @Test fun theSegurancaCromadoGetsItsGuardBonusOnlyOnTheIntentionRevealedForAnOverloadTurn() {
        val start = tough(listOf(EnemyKind.SEGURANCA_CROMADO))
        val g = cfg(start).sentinelaGuardGain
        val announced = mutableListOf<Int>(); val gained = mutableListOf<Int>(); val names = mutableSetOf<String>()
        var s = start
        for (t in 1..10) {
            announced += s.enemies.single().currentIntention.guardGain
            val r = resolve(s)
            r.events.filterIsInstance<CombatDomainEvent.GuardGainedByEnemy>().forEach { gained += it.amount; names += it.enemyNamePt }
            if (r.events.none { it is CombatDomainEvent.GuardGainedByEnemy }) gained += 0
            s = r.nextState
        }
        // Escudo Cromado nos turnos 1, 4, 7 e 10; só o 4 é de Sobrecarga: +5 no anúncio e na resolução, nunca no turno seguinte.
        val expected = listOf(g, 0, 0, g + OverloadCatalogue.OVERLOAD_INTENT_GUARD_BONUS, 0, 0, g, 0, 0, g)
        assertEquals(expected, announced)
        assertEquals(expected, gained)
        assertEquals(setOf(EnemyKind.SEGURANCA_CROMADO.displayName), names)
        // O perfil (Sentinela de Lasca) na mesma era não tem a torção: a torção é da pele.
        var lasca = tough(listOf(EnemyKind.SENTINELA_LASCA))
        repeat(3) { lasca = resolve(lasca).nextState }
        assertTrue(lasca.overloadThisTurn)
        assertEquals(g, lasca.enemies.single().currentIntention.guardGain)
        // Fora de Voltéria (sem Rede), o Segurança é a Sentinela de Lasca.
        var presente = fight(listOf(EnemyKind.SEGURANCA_CROMADO), 1, EraCatalogue.PRESENTE, 3L)
        val plain = mutableListOf<Int>()
        repeat(4) { plain += presente.enemies.single().currentIntention.guardGain; presente = resolve(presente).nextState }
        assertEquals(listOf(g, 0, 0, g), plain)
    }

    private fun redeRun(start: CombatState, turns: Int, beforeTurn: (Int, CombatState) -> CombatState = { _, s -> s }): Pair<List<Int>, List<Int>> {
        var s = start
        val rede = mutableListOf<Int>(); val over = mutableListOf<Int>()
        for (t in 1..turns) {
            s = beforeTurn(t, s)
            rede += s.gridMeter!!
            if (s.overloadThisTurn) over += t
            s = resolve(s).nextState
            assertEquals("turno $t", CombatPhase.PLANNING, s.phase)
        }
        return rede to over
    }

    @Test fun inPhase2TheAuroraMakesTheRedeRiseTwoPerTurn() {
        val halfHp: (CombatState) -> CombatState = { s -> s.copy(enemies = s.enemies.map { it.copy(hp = it.maxHp / 2) }) }
        val (rede, over) = redeRun(halfHp(tough(listOf(EnemyKind.AURORA_PERPETUA))), 10)
        assertEquals(listOf(0, 2, 3, 1, 3, 1, 3, 1, 3, 1), rede)
        assertEquals(listOf(3, 5, 7, 9), over)
        // Entrada na Fase 2 no início do turno 5 (depois da primeira Sobrecarga).
        val (mid, midOver) = redeRun(tough(listOf(EnemyKind.AURORA_PERPETUA)), 9) { t, s -> if (t == 5) halfHp(s) else s }
        assertEquals(listOf(0, 1, 2, 3, 0, 2, 3, 1, 3), mid)
        assertEquals(listOf(4, 7, 9), midOver)
        assertTrue((rede + mid).all { it in 0..OverloadCatalogue.STANDARD_THRESHOLD })
        // Antes da Fase 2 o ritmo é o comum; o Kael (perfil) na mesma era não tem a torção.
        assertEquals(listOf(0, 1, 2, 3, 0, 1, 2, 3), redeRun(tough(listOf(EnemyKind.AURORA_PERPETUA)), 8).first)
        assertEquals(listOf(0, 1, 2, 3, 0, 1, 2, 3), redeRun(halfHp(tough(listOf(EnemyKind.KAEL))), 8).first)
    }

    @Test fun savingAndLoadingInTheMiddleOfAnOverloadTurnWithTheRealEnemiesChangesNothing() {
        for (kinds in listOf(listOf(EnemyKind.SEGURANCA_CROMADO, EnemyKind.DRONE_VARREDURA), listOf(EnemyKind.AURORA_PERPETUA))) {
            var s = tough(kinds, seed = 9L)
            if (EnemyKind.AURORA_PERPETUA in kinds) s = s.copy(enemies = s.enemies.map { it.copy(hp = it.maxHp / 2) }) // Fase 2: a Rede sobe +2
            while (!s.overloadThisTurn) s = resolve(s).nextState
            val reloaded = json.decodeFromString(CombatState.serializer(), json.encodeToString(CombatState.serializer(), s))
            assertEquals(kinds.toString(), s, reloaded)
            val a = resolve(s); val b = resolve(reloaded)
            assertEquals(kinds.toString(), a.events, b.events)
            assertEquals(kinds.toString(), a.nextState, b.nextState)
            assertEquals(1, a.events.count { it is CombatDomainEvent.GridMeterReset })
        }
    }
}
