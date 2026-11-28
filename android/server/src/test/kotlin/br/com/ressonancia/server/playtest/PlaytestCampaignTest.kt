package br.com.ressonancia.server.playtest

import br.com.ressonancia.core.model.HeroId
import org.junit.Test
import java.nio.file.Files
import java.nio.file.Path

/**
 * PT1 harness: many complete remote co-op adventures between two simulated phones.
 * Env: PT_SEEDS (default 3; campanha longa: 30) seeds x 10 profile pairs; PT_HTTP_SEEDS seeds also run over real HTTP.
 * Output: server/build/playtest/summary.txt and games.csv. Never fails on findings: it measures.
 */
class PlaytestCampaignTest {
    private val pairs = listOf(
        Profile.BOT to Profile.BOT, Profile.BOT to Profile.GREEDY, Profile.GREEDY to Profile.BOT,
        Profile.GREEDY to Profile.RANDOM, Profile.RANDOM to Profile.PASSER, Profile.SLOW to Profile.BOT,
        Profile.SPAMMER to Profile.GREEDY, Profile.PASSER to Profile.SPAMMER, Profile.RANDOM to Profile.RANDOM,
        Profile.BOT to Profile.SLOW)

    @Test fun playManyRemoteAdventures() {
        val seeds = System.getenv("PT_SEEDS")?.toInt() ?: 3
        val httpSeeds = System.getenv("PT_HTTP_SEEDS")?.toInt() ?: 1
        val stats = Stats()
        val outcomes = mutableListOf<GameOutcome>()
        val started = System.currentTimeMillis()
        for (seed in 1L..seeds.toLong()) for ((index, pair) in pairs.withIndex()) {
            val chaos = (seed + index) % 2 == 0L
            val cfg = GameConfig(seed = 1000 + seed, rhen = pair.first, ilsa = pair.second,
                route = if (seed % 2 == 0L) "opt_rota_vila" else "opt_rota_rastros",
                campfire = if ((seed / 2) % 2 == 0L) "opt_fogueira_ponte" else "opt_fogueira_descansar",
                owner = if (index % 2 == 0) HeroId.RHEN else HeroId.ILSA,
                chaos = chaos, concurrent = !chaos && (seed + index) % 3 == 0L, durable = chaos && seed % 3 == 0L,
                http = seed <= httpSeeds)
            outcomes += PlaytestGame(cfg, stats).run()
        }
        // Determinism: identical config, no faults, played twice.
        for (seed in 1L..minOf(6, seeds).toLong()) {
            val cfg = GameConfig(5000 + seed, Profile.BOT, Profile.BOT, if (seed % 2 == 0L) "opt_rota_vila" else "opt_rota_rastros",
                "opt_fogueira_ponte", HeroId.RHEN, chaos = false, concurrent = false, durable = false, http = false, privacySample = 0.0)
            val a = PlaytestGame(cfg, stats).run(); val b = PlaytestGame(cfg, stats).run()
            stats.inc("determinism.pairs")
            if (a.combatSummaries.map { Triple(it.turnsTaken, it.rhenEndHp, it.ilsaEndHp) } != b.combatSummaries.map { Triple(it.turnsTaken, it.rhenEndHp, it.ilsaEndHp) } ||
                a.history != b.history)
                stats.anomaly("NONDETERMINISTIC_SAME_SEED", "seed=${cfg.seed} a=${a.combatSummaries.map { "${it.turnsTaken}t ${it.rhenEndHp}/${it.ilsaEndHp} v=${it.victory}" }} b=${b.combatSummaries.map { "${it.turnsTaken}t ${it.rhenEndHp}/${it.ilsaEndHp} v=${it.victory}" }} firstDiff=${a.history.zip(b.history).indexOfFirst { it.first != it.second }}")
        }
        write(outcomes, stats, System.currentTimeMillis() - started)
    }

    private fun write(outcomes: List<GameOutcome>, stats: Stats, millis: Long) {
        val out = Path.of("build/playtest").also { Files.createDirectories(it) }
        val csv = StringBuilder("seed,rhen,ilsa,routeCfg,routeChosen,campfire,owner,chaos,concurrent,http,durable,outcome,ticks,commands,turns,attempts,restarts,combats,maxViewBytes,roomBytes,receipts,ms\n")
        outcomes.forEach { o -> val c = o.cfg
            csv.append(listOf(c.seed, c.rhen, c.ilsa, c.route, o.routeChosen, o.campfireChosen, c.owner, c.chaos, c.concurrent, c.http, c.durable, o.outcome, o.ticks,
                o.commands, o.turns, o.attempts, o.restarts, o.combatSummaries.joinToString("|") { "${it.nodeId}:${if (it.victory) "V" else "D"}${it.turnsTaken}" },
                o.maxViewBytes, o.roomBytes, o.receipts, o.millis).joinToString(",")).append('\n') }
        Files.writeString(out.resolve("games.csv"), csv)
        val s = StringBuilder()
        s.append("PT1 playtest: ${outcomes.size} jogos em ${millis / 1000}s\n")
        s.append("Resultados: ${outcomes.groupingBy { it.outcome }.eachCount()}\n")
        s.append("HTTP: ${outcomes.count { it.cfg.http }} jogos; caos: ${outcomes.count { it.cfg.chaos }}; concorrentes: ${outcomes.count { it.cfg.concurrent }}; fsync real: ${outcomes.count { it.cfg.durable }}\n")
        s.append("Comandos: ${outcomes.sumOf { it.commands }}; turnos resolvidos: ${outcomes.sumOf { it.turns }}; reinícios: ${outcomes.sumOf { it.restarts }}\n")
        s.append("Rotas escolhidas: ${outcomes.groupingBy { it.routeChosen }.eachCount()}; fogueira: ${outcomes.groupingBy { it.campfireChosen }.eachCount()}\n")
        s.append("Max view JSON bytes: ${outcomes.maxOf { it.maxViewBytes }}; room JSON bytes max/avg: ${outcomes.maxOf { it.roomBytes }}/${outcomes.map { it.roomBytes }.average().toInt()}; receipts max: ${outcomes.maxOf { it.receipts }}\n\n")
        s.append("Por par de perfis (R/I): jogos, vitórias, abandonos(>6 tentativas), outros, derrotas totais, turnos médios por combate vencido\n")
        outcomes.groupBy { "${it.cfg.rhen}/${it.cfg.ilsa}" }.forEach { (k, list) ->
            val defeats = list.sumOf { o -> o.combatSummaries.count { !it.victory } }
            val wonTurns = list.flatMap { o -> o.combatSummaries.filter { it.victory }.map { it.turnsTaken } }
            s.append("  $k: ${list.size}, W=${list.count { it.outcome == "WIN" }}, A=${list.count { it.outcome == "ABANDONED_RETRIES" }}, " +
                "X=${list.count { it.outcome !in setOf("WIN", "ABANDONED_RETRIES") }}, derrotas=$defeats, turnos/combate=${"%.1f".format(wonTurns.average())}\n")
        }
        s.append("\nDerrotas por nó: ${outcomes.flatMap { o -> o.combatSummaries.filter { !it.victory }.map { it.nodeId } }.groupingBy { it }.eachCount()}\n")
        s.append("Vitórias por nó: ${outcomes.flatMap { o -> o.combatSummaries.filter { it.victory }.map { it.nodeId } }.groupingBy { it }.eachCount()}\n")
        s.append("\nVitórias por perfil e nó: turnos médios / Vida final média R/I\n")
        outcomes.groupBy { "${it.cfg.rhen}/${it.cfg.ilsa}" }.forEach { (k, list) ->
            val wins = list.flatMap { it.combatSummaries.filter { c -> c.victory } }.groupBy { it.nodeId }
            s.append("  $k: " + wins.entries.joinToString("; ") { (n, l) -> "$n ${"%.1f".format(l.map { it.turnsTaken }.average())}t ${l.map { it.rhenEndHp }.average().toInt()}/${l.map { it.ilsaEndHp }.average().toInt()} (${l.size})" } + "\n")
        }
        s.append("\n== Contadores ==\n")
        stats.counters.forEach { (k, v) -> s.append("$k = $v\n") }
        s.append("\n== Anomalias (contagem e até 4 exemplos) ==\n")
        stats.anomalyCounts.forEach { (k, v) -> s.append("[$v] $k\n"); stats.anomalies[k]?.forEach { s.append("     - $it\n") } }
        Files.writeString(out.resolve("summary.txt"), s)
        println(s)
    }
}
