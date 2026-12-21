package br.com.ressonancia.core.playtest.candidate

import br.com.ressonancia.core.bot.BotPolicies
import br.com.ressonancia.core.bot.BotPolicyId
import br.com.ressonancia.core.content.JourneyCatalogue
import br.com.ressonancia.core.content.JourneyConsequence
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.content.withEncounters
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.playtest.DuoPlaytestRun
import br.com.ressonancia.core.playtest.GoldenDigestFiles
import br.com.ressonancia.core.playtest.PlaytestStats
import br.com.ressonancia.core.playtest.pt2RunConfig
import br.com.ressonancia.core.remote.RemoteProtocol
import br.com.ressonancia.core.remote.RoomRegistration
import br.com.ressonancia.core.rules.GameEngine
import br.com.ressonancia.core.rules.availableIn
import kotlinx.serialization.encodeToString
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * BE-6 (rodada 3, Lote 2): o molde de um ruleset CANDIDATO, a norma escrita do padrão da J.5 (bloco opcional, estado lateral
 * `@EncodeDefault(NEVER)`, sinais por `PingType.availableIn`, encontros por chave de luta). Uma candidata nova ganha um teste só:
 *
 * ```
 * class MinhaCandidataRulesetTest : CandidateRulesetTemplate() {
 *     override val candidate = RulesetCatalogue.rulesetX
 *     override val parent = RulesetCatalogue.rulesetY             // de quem ela é `copy`
 *     override val declaredDifferences = setOf("campoNovo")        // o que ela muda no RulesetConfig, e nada mais
 *     override val candidateFight = listOf(EnemyKind.ECO_LOBO)     // uma luta em que o que é novo aparece
 *     override val newStateJsonKeys = setOf("estadoNovo")          // chaves de JSON que só ela pode gravar
 *     override val newPings = setOf(PingType.NOVO)
 *     override val newEnemyKinds = setOf(EnemyKind.NOVO)
 * }
 * ```
 *
 * O que o molde prova, para TODO ruleset suportado (os que o servidor, o save e a sala remota conhecem):
 * 1. **Registro.** A candidata está em `candidateRulesets` e fora de `supportedRulesets`; `isSupported`/`rulesetFor` a recusam. São
 *    exatamente as portas do servidor (`RoomService`: restauração de salas, `register` e a checagem do pedido de sala), por isso a recusa
 *    do servidor é provada aqui pelo core; o `:server:test` (`RulesetRoomsTest`) cobre o caminho HTTP.
 * 2. **Diferenças declaradas.** Campo a campo do `RulesetConfig`, a candidata difere do [parent] só em [declaredDifferences].
 * 3. **Goldens antigos.** As 3 primeiras sementes dos goldens de dupla do T.1, do T.2 e do J.4 recalculadas byte a byte. É uma amostra
 *    rápida: os 18 goldens inteiros rodam nos seus próprios testes do `:core:test` (RulesetDigestRegressionTest, J4DigestGoldenTest,
 *    JourneyDigestGoldenTest, VolteriaDigestGoldenTest, BehaviorDigestGoldenTest...).
 * 4. **Estado novo não serializado fora dela.** Lutas de cada ruleset suportado, jogadas pela bridge-7 e gravadas com o JSON do protocolo
 *    (`encodeDefaults = true`): nenhuma traz as [newStateJsonKeys]. Na [candidateFight] da candidata elas aparecem (o teste vale).
 * 5. **Sinais novos recusados fora dela**, por `PingType.availableIn` e por `GameEngine.validatePlan` (a mesma porta do servidor).
 * 6. **Inimigos novos recusados fora dela**: nenhuma jornada de um ruleset suportado os traz, e `setupCombat` os recusa.
 */
abstract class CandidateRulesetTemplate {
    abstract val candidate: RulesetConfig
    abstract val parent: RulesetConfig
    abstract val declaredDifferences: Set<String>
    abstract val candidateFight: List<EnemyKind>
    open val newStateJsonKeys: Set<String> = emptySet()
    open val newPings: Set<PingType> = emptySet()
    open val newEnemyKinds: Set<EnemyKind> = emptySet()

    protected val supported: Collection<RulesetConfig> get() = RulesetCatalogue.supportedRulesets.values

    @Test
    fun isACandidateThatTheServerGatesRefuse() {
        val v = candidate.rulesetVersion
        assertSame(candidate, RulesetCatalogue.candidateRulesets[v])
        assertFalse(v in RulesetCatalogue.supportedRulesets)
        assertFalse(RulesetCatalogue.isSupported(v, candidate.contentVersion))
        assertNull(RulesetCatalogue.rulesetFor(v))
        assertNull(RulesetCatalogue.rulesetFor(v, candidate.contentVersion))
        assertSame("o motor ainda a resolve pela versão", candidate, RulesetCatalogue.configForVersion(v))
        assertFalse("nenhum padrão aponta para a candidata", RoomRegistration(requestId = "molde").rulesetVersion == v)
        assertFalse(RulesetCatalogue.defaultRuleset.rulesetVersion == v)
    }

    @Test
    fun differsFromItsParentOnlyInTheDeclaredFields() {
        val fields = RulesetConfig::class.java.declaredFields.filter { !java.lang.reflect.Modifier.isStatic(it.modifiers) }
            .onEach { it.isAccessible = true }
        assertTrue(fields.size > 50)
        val changed = fields.filter { it.get(candidate) != it.get(parent) }.map { it.name }.toSet() - setOf("rulesetVersion", "contentVersion")
        assertEquals("campos do RulesetConfig mudados em relação a ${parent.rulesetVersion}", declaredDifferences, changed)
        // A new optional block (null in the parent, as `duoBreak`) is null in every supported ruleset: nothing old can switch it on.
        for (f in fields.filter { it.name in declaredDifferences && it.get(parent) == null }) {
            for (s in supported) assertNull("${f.name} vazou para ${s.rulesetVersion}", f.get(s))
        }
    }

    @Test
    fun oldGoldensKeepTheirFirstSeeds() {
        fun firstLines(name: String, n: Int) = File(GoldenDigestFiles.srcDigestDir(), name).readLines().map { it.trimEnd('\r') }.filter { it.isNotBlank() }.take(n)
        val stats = PlaytestStats()
        for ((config, golden) in listOf(RulesetCatalogue.rulesetT1 to "duo-5.0-T.1-seeds-1-200.txt", RulesetCatalogue.rulesetT2 to "duo-5.0-T.2-seeds-1-200.txt")) {
            val actual = (0 until SAMPLE).map { i -> DuoPlaytestRun(pt2RunConfig(1L, i), stats, config).run().let { "${it.config.seed} ${it.outcome} ${it.digest}" } }
            assertEquals("golden $golden", firstLines(golden, SAMPLE), actual)
        }
        val j4 = (0 until SAMPLE).map { i -> DuoPlaytestRun(pt2RunConfig(1L, i), stats, RulesetCatalogue.rulesetJ4).run().let { "${it.config.seed} ${it.outcome} ${it.turns} ${it.behaviorDigest}" } }
        assertEquals("golden behavior-5.0-J.4.txt", firstLines("behavior-5.0-J.4.txt", SAMPLE), j4)
        assertTrue("violações: ${stats.violations.take(3)}", stats.violations.isEmpty())
    }

    /** JSON (protocol, defaults encoded) of every state and result of a short bridge-7 fight against [enemies] under [config]. */
    protected fun fightJson(config: RulesetConfig, enemies: List<EnemyKind>, seed: Long): List<String> {
        var state = GameEngine.setupCombat("molde_${config.rulesetVersion}_$seed", "a1", seed, enemies,
            bossOpeningCharge = if (enemies.any { it.isBossOrElite }) 2 else 0, config = config)
        val out = mutableListOf(RemoteProtocol.json.encodeToString(state))
        repeat(TURNS) { t ->
            if (state.phase != CombatPhase.PLANNING) return out
            val r = BotPolicies.plan(BotPolicyId.BRIDGE_7, state, HeroId.RHEN, config = config)
            val i = BotPolicies.plan(BotPolicyId.BRIDGE_7, state, HeroId.ILSA, config = config)
            val result = GameEngine.resolveTurn(state, r, i, "molde_$t", setOf(HeroId.RHEN, HeroId.ILSA), config)
            out += RemoteProtocol.json.encodeToString(result)
            state = result.nextState
        }
        return out
    }

    @Test
    fun newStateIsNeverSerializedOutsideTheCandidate() {
        val fights = listOf(listOf(EnemyKind.ECO_LOBO, EnemyKind.ECO_LOBO), listOf(EnemyKind.SENTINELA_LASCA, EnemyKind.ECO_LOBO), listOf(EnemyKind.KAEL))
        for (config in supported) for ((k, enemies) in fights.withIndex()) for (json in fightJson(config, enemies, 7L + k)) {
            for (key in newStateJsonKeys) assertFalse("\"$key\" gravado no ${config.rulesetVersion}", json.contains("\"$key\":"))
        }
        val own = fightJson(candidate, candidateFight, 7L)
        for (key in newStateJsonKeys) assertTrue("\"$key\" nunca aparece na própria candidata: o teste não provaria nada", own.any { it.contains("\"$key\":") })
    }

    @Test
    fun newSignalsAreRefusedOutsideTheCandidate() {
        for (ping in newPings) {
            assertTrue(ping in PingType.availableIn(candidate))
            val own = GameEngine.setupCombat("molde_ping", "a1", 1L, candidateFight, config = candidate)
            assertTrue(GameEngine.validatePlan(own, HeroTurnPlan(HeroId.RHEN, pings = listOf(ping)), candidate).isValid)
            for (config in supported) {
                assertFalse("${ping.name} disponível no ${config.rulesetVersion}", ping in PingType.availableIn(config))
                val state = GameEngine.setupCombat("molde_ping", "a1", 1L, listOf(EnemyKind.ECO_LOBO), config = config)
                assertFalse("${ping.name} aceito no ${config.rulesetVersion}", GameEngine.validatePlan(state, HeroTurnPlan(HeroId.RHEN, pings = listOf(ping)), config).isValid)
            }
        }
    }

    @Test
    fun newEnemiesAreRefusedOutsideTheCandidate() {
        fun journeyEnemies(config: RulesetConfig): Set<EnemyKind> = listOf(JourneyCatalogue.world1, JourneyCatalogue.volteria).flatMap { d ->
            d.acts.map { a -> config.duoBreak?.let { a.withEncounters(it.encounters) } ?: a }
        }.flatMap { a -> a.options.flatMap { it.consequences } }.filterIsInstance<JourneyConsequence.Combat>().flatMap { it.enemies }.toSet()
        for (kind in newEnemyKinds) {
            assertTrue("a candidata não usa ${kind.name}", kind in candidateFight || kind in journeyEnemies(candidate))
            GameEngine.setupCombat("molde_inimigo", "a1", 1L, listOf(kind), config = candidate)
            for (config in supported) {
                assertFalse("${kind.name} numa jornada do ${config.rulesetVersion}", kind in journeyEnemies(config))
                assertTrue("${kind.name} aceito pelo setupCombat do ${config.rulesetVersion}",
                    runCatching { GameEngine.setupCombat("molde_inimigo", "a1", 1L, listOf(kind), config = config) }.isFailure)
            }
        }
    }

    private companion object {
        const val SAMPLE = 3
        const val TURNS = 4
    }
}

/** O molde aplicado à Quebra em Dupla (5.0-J.5): o bloco `duoBreak`, o sinal "Quebrar" e o Lobo Alfa. */
class J5CandidateRulesetTest : CandidateRulesetTemplate() {
    override val candidate = RulesetCatalogue.rulesetJ5
    override val parent = RulesetCatalogue.rulesetJ4
    override val declaredDifferences = setOf("duoBreak")
    override val candidateFight = listOf(EnemyKind.LOBO_ALFA, EnemyKind.ECO_LOBO, EnemyKind.ECO_LOBO)
    override val newStateJsonKeys = setOf("duoBreak")
    override val newPings = setOf(PingType.BREAK)
    override val newEnemyKinds = setOf(EnemyKind.LOBO_ALFA)
}

/** O molde aplicado ao 5.0-T.3-cand4: só números (abertura de Kael nos rastros e dano da Ressonância). Nada de estado, sinal ou inimigo novo. */
class T3Cand4CandidateRulesetTest : CandidateRulesetTemplate() {
    override val candidate = RulesetCatalogue.rulesetT3Cand4
    override val parent = RulesetCatalogue.rulesetT3Cand3
    override val declaredDifferences = setOf("kaelOpeningChargeRastros", "resonanceFixedDamage")
    override val candidateFight = listOf(EnemyKind.KAEL)
}
