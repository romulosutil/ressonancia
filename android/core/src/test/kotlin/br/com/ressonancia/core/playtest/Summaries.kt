package br.com.ressonancia.core.playtest

import java.util.Locale

object Summaries {
    private fun f1(x: Double) = if (x.isNaN()) "—" else String.format(Locale.ROOT, "%.1f", x)
    private fun f2(x: Double) = if (x.isNaN()) "—" else String.format(Locale.ROOT, "%.2f", x)
    private fun pct(n: Int, d: Int) = if (d == 0) "—" else String.format(Locale.ROOT, "%.1f%%", 100.0 * n / d)
    private fun mean(xs: List<Number>) = if (xs.isEmpty()) Double.NaN else xs.sumOf { it.toDouble() } / xs.size
    private fun q(xs: List<Int>, p: Double): String {
        if (xs.isEmpty()) return "—"
        val s = xs.sorted(); val i = ((s.size - 1) * p).toInt(); return s[i].toString()
    }

    fun render(variant: String, advs: List<AdvRec>, combats: List<CombatRec>): String {
        val pairs = advs.map { it.pair }.distinct()
        val sb = StringBuilder()
        sb.appendLine("# PT3 resumo — variante `$variant`")
        sb.appendLine()
        sb.appendLine("Aventuras por par: ${advs.count { it.pair == pairs.first() }} (seeds × 2 rotas × fogueiras). Até ${CoopPlaytestHarness.MAX_ATTEMPTS} tentativas por luta.")
        sb.appendLine()

        // A — resultado
        sb.appendLine("## A. Resultado e retries")
        sb.appendLine("| par (Rhen+Ilsa) | N | arco concluído | abandono no encontro | encontro venceu 1ª | Kael venceu 1ª | retries/aventura | aventuras c/ ≥1 retry |")
        sb.appendLine("|---|---|---|---|---|---|---|---|")
        for (p in pairs) {
            val a = advs.filter { it.pair == p }
            val enc1 = combats.filter { it.pair == p && it.node == "enc" && it.attempt == 1 }
            val k1 = combats.filter { it.pair == p && it.node == "kael" && it.attempt == 1 }
            val retries = a.map { (it.encAttempts - 1) + maxOf(0, it.kaelAttempts - 1) }
            sb.appendLine("| $p | ${a.size} | ${pct(a.count { it.completed }, a.size)} | ${pct(a.count { it.kaelAttempts == 0 }, a.size)} | " +
                "${pct(enc1.count { it.outcome == "V" }, enc1.size)} | ${pct(k1.count { it.outcome == "V" }, k1.size)} | ${f2(mean(retries))} | ${pct(retries.count { it > 0 }, a.size)} |")
        }
        sb.appendLine()

        // B — duração
        sb.appendLine("## B. Duração (1ª tentativa; turnos)")
        sb.appendLine("| par | encontro mediana (p10–p90) | Kael mediana (p10–p90) | Kael vitória: mediana | Kael ≥10 (Fúria) | turnos totais/aventura (média) |")
        sb.appendLine("|---|---|---|---|---|---|")
        for (p in pairs) {
            val e = combats.filter { it.pair == p && it.node == "enc" && it.attempt == 1 }.map { it.turns }
            val k = combats.filter { it.pair == p && it.node == "kael" && it.attempt == 1 }
            val kv = k.filter { it.outcome == "V" }.map { it.turns }
            sb.appendLine("| $p | ${q(e, .5)} (${q(e, .1)}–${q(e, .9)}) | ${q(k.map { it.turns }, .5)} (${q(k.map { it.turns }, .1)}–${q(k.map { it.turns }, .9)}) | ${q(kv, .5)} | " +
                "${pct(k.count { it.turns >= 10 }, k.size)} | ${f1(mean(advs.filter { it.pair == p }.map { it.totalTurns }))} |")
        }
        sb.appendLine()

        // C — pressão
        sb.appendLine("## C. Pressão e risco (1ª tentativa)")
        sb.appendLine("| par | Vida perdida encontro (R/I) | Vida perdida Kael (R/I) | lutas com Caído enc/Kael | quedas súbitas /100 lutas | encontro trivial (0 Vida e ≤3 t) | Kael vencido perdendo ≤20% da Vida total |")
        sb.appendLine("|---|---|---|---|---|---|---|")
        for (p in pairs) {
            val e = combats.filter { it.pair == p && it.node == "enc" && it.attempt == 1 }
            val k = combats.filter { it.pair == p && it.node == "kael" && it.attempt == 1 }
            val all = e + k
            sb.appendLine("| $p | ${f1(mean(e.map { it.m.hpLoss[0] }))}/${f1(mean(e.map { it.m.hpLoss[1] }))} | ${f1(mean(k.map { it.m.hpLoss[0] }))}/${f1(mean(k.map { it.m.hpLoss[1] }))} | " +
                "${pct(e.count { it.m.falls > 0 }, e.size)} / ${pct(k.count { it.m.falls > 0 }, k.size)} | ${f1(100.0 * all.sumOf { it.m.sudden } / maxOf(1, all.size))} | " +
                "${pct(e.count { it.m.hpLoss.sum() == 0 && it.turns <= 3 }, e.size)} | ${pct(k.count { it.outcome == "V" && it.m.hpLoss.sum() * 5 <= 140 }, k.size)} |")
        }
        sb.appendLine()

        // D — participação e agência
        sb.appendLine("## D. Participação e agência (Kael, 1ª tentativa)")
        sb.appendLine("| par | % dano de Rhen | lutas c/ herói ≥75% do dano | dano Ressonância/luta | Guarda dada Ilsa/luta | cancelamentos Ilsa/Rhen por luta | turnos ociosos R/I | ações passadas R/I | ações falhas/luta | turnos sem carta de dano R/I |")
        sb.appendLine("|---|---|---|---|---|---|---|---|---|---|")
        for (p in pairs) {
            val k = combats.filter { it.pair == p && it.node == "kael" && it.attempt == 1 }
            val share = k.filter { it.m.dmg.sum() > 0 }.map { it.m.dmg[0].toDouble() / it.m.dmg.sum() }
            val ht = intArrayOf(k.sumOf { it.m.heroTurns[0] }, k.sumOf { it.m.heroTurns[1] })
            sb.appendLine("| $p | ${f1(100 * mean(share))}% | ${pct(share.count { it >= .75 || it <= .25 }, share.size)} | ${f1(mean(k.map { it.m.resDmg }))} | ${f1(mean(k.map { it.m.ilsaGuardGiven }))} | " +
                "${f2(mean(k.map { it.m.ilsaCancels }))}/${f2(mean(k.map { it.m.rhenStuns }))} | ${pct(k.sumOf { it.m.idle[0] }, ht[0])}/${pct(k.sumOf { it.m.idle[1] }, ht[1])} | " +
                "${pct(k.sumOf { it.m.passes[0] }, 3 * ht[0])}/${pct(k.sumOf { it.m.passes[1] }, 3 * ht[1])} | ${f2(mean(k.map { it.m.failed.sum() }))} | " +
                "${pct(k.sumOf { it.m.noDmgHand[0] }, ht[0])}/${pct(k.sumOf { it.m.noDmgHand[1] }, ht[1])} |")
        }
        sb.appendLine()

        // E — mecânicas coop
        sb.appendLine("## E. Mecânicas cooperativas (Kael, 1ª tentativa; por luta)")
        sb.appendLine("| par | envios Ponte R/I | fusões de Ponte | Ponte jogada como dano | Centelhas: movimento / Ponte / Calmaria / recusadas | Elo jogados | promoções ok / inválidas | Postura | U usado R/I (% lutas) | U expirado R/I | Ressonância | 1º U usado R/I (mediana) |")
        sb.appendLine("|---|---|---|---|---|---|---|---|---|---|---|---|")
        for (p in pairs) {
            val k = combats.filter { it.pair == p && it.node == "kael" && it.attempt == 1 }
            sb.appendLine("| $p | ${f2(mean(k.map { it.m.sends[0] }))}/${f2(mean(k.map { it.m.sends[1] }))} | ${f2(mean(k.map { it.m.bridgeMerges }))} | ${f2(mean(k.map { it.m.bridgePlayedDmg.sum() }))} | " +
                "${f1(mean(k.map { it.m.sparkMove.sum() }))} / ${f1(mean(k.map { it.m.sparkBridge.sum() }))} / ${f1(mean(k.map { it.m.sparkCalm.sum() }))} / ${f1(mean(k.map { it.m.sparkRefused.sum() }))} | " +
                "${f2(mean(k.map { it.m.elo }))} | ${f2(mean(k.map { it.m.promos }))} / ${f2(mean(k.map { it.m.promoInvalid }))} | ${f2(mean(k.map { it.m.postura }))} | " +
                "${pct(k.count { it.m.uUsed[0] > 0 }, k.size)}/${pct(k.count { it.m.uUsed[1] > 0 }, k.size)} | ${f2(mean(k.map { it.end.rhen.ultimateExpiredCount }))}/${f2(mean(k.map { it.end.ilsa.ultimateExpiredCount }))} | " +
                "${pct(k.count { it.resonance }, k.size)} | ${q(k.mapNotNull { it.rhenFirstUsed }, .5)}/${q(k.mapNotNull { it.ilsaFirstUsed }, .5)} |")
        }
        sb.appendLine()

        // F — frustração
        sb.appendLine("## F. Eventos frustrantes (todas as tentativas; por luta)")
        sb.appendLine("| par | descarte forçado de excesso R/I | Fuligem R/I | Fuligem 2 turnos seguidos (% lutas) | Kael cancelado (% turnos) | Kael travado ≥2 turnos seguidos (% lutas) | Kael ≥3 seguidos | ações falhas/luta |")
        sb.appendLine("|---|---|---|---|---|---|---|---|")
        for (p in pairs) {
            val all = combats.filter { it.pair == p }
            val k = all.filter { it.node == "kael" }
            sb.appendLine("| $p | ${f2(mean(all.map { it.m.excess[0] }))}/${f2(mean(all.map { it.m.excess[1] }))} | ${f2(mean(k.map { it.m.soot[0] }))}/${f2(mean(k.map { it.m.soot[1] }))} | " +
                "${pct(k.count { it.m.sootStreak2 > 0 }, k.size)} | ${pct(k.sumOf { it.m.bossCancels }, k.sumOf { it.turns })} | ${pct(k.count { it.m.bossLockMax >= 2 }, k.size)} | ${pct(k.count { it.m.bossLockMax >= 3 }, k.size)} | " +
                "${f2(mean(all.map { it.m.failed.sum() }))} |")
        }
        sb.appendLine()

        // G — por rota e fogueira (Kael 1ª tentativa)
        sb.appendLine("## G. Rota × fogueira (todos os pares)")
        sb.appendLine("| rota | fogueira | encontro 1ª vitória | Vida após encontro R/I | Kael 1ª vitória | Kael mediana turnos | concluído |")
        sb.appendLine("|---|---|---|---|---|---|---|")
        for (route in listOf("vila", "rastros")) for (camp in advs.map { it.camp }.distinct()) {
            val e = combats.filter { it.route == route && it.camp == camp && it.node == "enc" && it.attempt == 1 }
            val k = combats.filter { it.route == route && it.camp == camp && it.node == "kael" && it.attempt == 1 }
            val a = advs.filter { it.route == route && it.camp == camp }
            val ac = a.filter { it.hpRAfterEnc >= 0 }
            sb.appendLine("| $route | $camp | ${pct(e.count { it.outcome == "V" }, e.size)} | ${f1(mean(ac.map { it.hpRAfterEnc }))}/${f1(mean(ac.map { it.hpIAfterEnc }))} | " +
                "${pct(k.count { it.outcome == "V" }, k.size)} | ${q(k.map { it.turns }, .5)} | ${pct(a.count { it.completed }, a.size)} |")
        }
        sb.appendLine()

        // H — comparações pareadas (mesma seed/rota/fogueira)
        fun keyed(p: String) = combats.filter { it.pair == p && it.node == "kael" && it.attempt == 1 }.associateBy { Triple(it.seed, it.route, it.camp) }
        val cmp = mutableListOf<Pair<String, String>>()
        if ("bot+bot" in pairs) pairs.filter { it != "bot+bot" }.forEach { cmp += it to "bot+bot" }
        if ("coop+coop" in pairs && "ego+ego" in pairs) cmp += "coop+coop" to "ego+ego"
        if ("coop+ego" in pairs && "ego+ego" in pairs) cmp += "coop+ego" to "ego+ego"
        if ("ego+coop" in pairs && "ego+ego" in pairs) cmp += "ego+coop" to "ego+ego"
        if ("nov+coop" in pairs && "nov+nov" in pairs) cmp += "nov+coop" to "nov+nov"
        if ("nov+bot" in pairs && "nov+nov" in pairs) cmp += "nov+bot" to "nov+nov"
        if (cmp.isNotEmpty()) {
            sb.appendLine("## H. Comparação pareada no Kael (1ª tentativa, mesmas seeds/rota/fogueira)")
            sb.appendLine("| par A vs par B | Δ turnos médio (A−B) | A mais rápido | A mais lento | Δ Vida perdida média (A−B) | Δ Ressonância (pp) |")
            sb.appendLine("|---|---|---|---|---|---|")
            for ((a, b) in cmp) {
                val ka = keyed(a); val kb = keyed(b)
                val ks = ka.keys.intersect(kb.keys)
                val dt = ks.map { ka.getValue(it).turns - kb.getValue(it).turns }
                val dh = ks.map { ka.getValue(it).m.hpLoss.sum() - kb.getValue(it).m.hpLoss.sum() }
                val dr = 100.0 * (ks.count { ka.getValue(it).resonance } - ks.count { kb.getValue(it).resonance }) / maxOf(1, ks.size)
                sb.appendLine("| $a vs $b | ${f2(mean(dt))} | ${pct(dt.count { it < 0 }, ks.size)} | ${pct(dt.count { it > 0 }, ks.size)} | ${f1(mean(dh))} | ${f1(dr)} |")
            }
            sb.appendLine()
        }

        // I — motivos de falha
        sb.appendLine("## I. Motivos de promoção inválida e ação falha (todas as tentativas; total)")
        sb.appendLine("| par | promoção inválida | ação falha com custo |")
        sb.appendLine("|---|---|---|")
        for (p in pairs) {
            val all = combats.filter { it.pair == p }
            val pr = mutableMapOf<String, Int>(); val fr = mutableMapOf<String, Int>()
            all.forEach { c -> c.m.promoReasons.forEach { (k, v) -> pr.merge(k, v, Int::plus) }; c.m.failReasons.forEach { (k, v) -> fr.merge(k, v, Int::plus) } }
            sb.appendLine("| $p | ${pr.entries.sortedByDescending { it.value }.joinToString { "${it.key} ${it.value}" }.ifEmpty { "—" }} | ${fr.entries.sortedByDescending { it.value }.joinToString { "${it.key} ${it.value}" }.ifEmpty { "—" }} |")
        }
        sb.appendLine()

        // J — instrumentação T.3 (Kael, 1ª tentativa; D1 §7 P0.3)
        sb.appendLine("## J. Instrumentação T.3 (Kael, 1ª tentativa)")
        sb.appendLine("| par | Juízo anunciado/luta | Juízo executado (% dos anunciados) | Juízo cancelado (%) | T4 sem dano (% das lutas vivas no T4) | intenções F1 / F2 por luta | lutas com ≥2 intenções na F2 | Fúria executada (% lutas) | parcela do dano bruto recebido Rhen | alvo principal repete (%) | Vida perdida vila / rastros |")
        sb.appendLine("|---|---|---|---|---|---|---|---|---|---|---|")
        for (p in pairs) {
            val k = combats.filter { it.pair == p && it.node == "kael" && it.attempt == 1 }
            val ann = k.sumOf { it.m.juizoAnnounced }
            val raw = k.sumOf { it.m.rawRecv[0] + it.m.rawRecv[1] }
            fun route(r: String) = f1(mean(k.filter { it.route == r }.map { it.m.hpLoss.sum() }))
            sb.appendLine("| $p | ${f2(mean(k.map { it.m.juizoAnnounced }))} | ${pct(k.sumOf { it.m.juizoExecuted }, ann)} | ${pct(k.sumOf { it.m.juizoCancelled }, ann)} | " +
                "${pct(k.sumOf { it.m.t4NoDmg }, k.sumOf { it.m.t4Alive })} | ${f2(mean(k.map { it.m.kaelP1Exec }))} / ${f2(mean(k.map { it.m.kaelP2Exec }))} | " +
                "${pct(k.count { it.m.kaelP2Exec >= 2 }, k.size)} | ${pct(k.count { it.m.furiaExec > 0 }, k.size)} | ${pct(k.sumOf { it.m.rawRecv[0] }, raw)} | " +
                "${pct(k.sumOf { it.m.tgtRepeat }, k.sumOf { it.m.tgtPairs })} | ${route("vila")} / ${route("rastros")} |")
        }
        sb.appendLine()
        return sb.toString()
    }
}
