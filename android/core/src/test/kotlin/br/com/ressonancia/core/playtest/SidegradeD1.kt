package br.com.ressonancia.core.playtest

import br.com.ressonancia.core.content.AchievementCatalogue
import br.com.ressonancia.core.content.CollectionCatalogue
import br.com.ressonancia.core.content.EraCatalogue
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.CardAbilityId
import br.com.ressonancia.core.playtest.SidegradeParity.BOSS_DEFEAT_LIMIT_PP
import br.com.ressonancia.core.playtest.SidegradeParity.TOL_DEFEAT_PP
import br.com.ressonancia.core.playtest.SidegradeParity.TOL_TURNS
import br.com.ressonancia.core.playtest.SidegradeParity.f
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File
import java.time.LocalDate

/**
 * 0.6.0 Etapa 9, Passo 2 ("A D1 nesta etapa" e B9.9): os veredictos das duas eras pelas opções D1-A…D1-E, calculados das MESMAS linhas
 * de célula que o harness gravou (o Presente pela regressão do Passo 1, `etapa-9-medicao/presente-bridge7/sidegrade-paridade.csv`;
 * Voltéria pela rodada principal, `etapa-9-medicao/sidegrade-volteria-paridade.csv`), e as marcas só de relatório da B9.9 ("pouco uso",
 * "condicionado ao bot") e "frágil". Nada é medido de novo aqui e nada decide a loja: a D1 é do autor.
 *
 * Opt-in: `SIDEGRADE_D1=1`. Grava `etapa-9-medicao/d1-alternativas.csv` e `d1-alternativas.md`.
 */
class SidegradeD1Harness {
    @Test
    fun d1Alternatives() {
        assumeTrue("D1 é opt-in: defina SIDEGRADE_D1=1", System.getenv("SIDEGRADE_D1") == "1")
        SidegradeD1.write()
    }
}

object SidegradeD1 {
    /** B9.9: "pouco uso" quando a média dos 4 perfis de (jogadas de C no ALT ÷ jogadas de A no BASE) fica abaixo disto. */
    const val LOW_USE_RATIO = 0.5
    /** B9.9: "só fica dentro do limite por ≤ 0,1 turno ou ≤ 1 pp" (margem da marca "condicionado ao bot"). */
    const val NEAR_LIMIT_TURNS = 0.1
    const val NEAR_LIMIT_DEFEAT_PP = 1.0

    /** B9.9: as cartas tocadas por um defeito aberto do bot (P15–P19), com a pendência. */
    val botDefects: Map<CardAbilityId, String> = mapOf(
        CardAbilityId.SENTENCA_EM_CONTAGEM to "P18",
        CardAbilityId.IGNICAO_COMPARTILHADA to "P16",
        CardAbilityId.FIO_CONDUTOR to "P16",
        CardAbilityId.ALVORADA_DUPLA to "P19"
    )

    val criteriaEncounters = listOf("guarda_alta", "matilha", "elite", "chefe")
    const val BOSS = "chefe"
    const val NOV = "nov+nov"
    const val BOT = "bot+bot"
    val soloDuos = listOf("nov(R)+bot(I)", "bot(R)+nov(I)")

    data class Est(val est: Double, val lo: Double, val hi: Double)

    data class Cell(val card: CardAbilityId, val base: CardAbilityId, val duo: String, val enc: String, val n: Int,
                    val dt: Est, val dd: Est, val baseDefeat: Double, val playsA: Double, val playsC: Double)

    fun readCells(file: File): List<Cell> {
        val lines = file.readLines().filter { it.isNotBlank() }
        val h = lines.first().split(',').withIndex().associate { (i, n) -> n to i }
        fun d(r: List<String>, k: String) = r[h.getValue(k)].toDoubleOrNull() ?: Double.NaN
        return lines.drop(1).map { line ->
            val r = line.split(',')
            Cell(
                CardAbilityId.entries.first { it.code == r[h.getValue("alt")] }, CardAbilityId.entries.first { it.code == r[h.getValue("base")] },
                r[h.getValue("duo")], r[h.getValue("encounter")], r[h.getValue("n_paired")].toInt(),
                Est(d(r, "d_median_turns"), d(r, "d_median_lo"), d(r, "d_median_hi")),
                Est(d(r, "d_defeat_pp"), d(r, "d_defeat_lo"), d(r, "d_defeat_hi")),
                d(r, "base_defeat_pct"), d(r, "plays_A_in_base"), d(r, "plays_C_in_alt")
            )
        }
    }

    // ------------------------------------------------------------------ as opções

    enum class Option(val code: String, val rulePt: String) {
        A("D1-A", "vigente: estimativa pontual, bilateral, em todas as células de nov+nov e bot+bot"),
        B("D1-B", "mesmos limites, decididos pelo IC95 pareado inteiro além do limite (nos três critérios)"),
        C("D1-C", "(2) só em bot+bot; nov+nov responde só ao (3); (1) igual"),
        C2("D1-C/PS-2 C", "D1-C com nov+bot (as duas orientações) no lugar de nov+nov: (1) em bot+bot e nas duas de nov+bot; (2) só em bot+bot; (3) no chefe de cada orientação de nov+bot"),
        D("D1-D", "só reprova no (2) a carta melhor além da tolerância; pior além dela vira o aviso \"troca desfavorável\"; (1) e (3) iguais"),
        E("D1-E", "(2) na média simples dos Δ das 4 células de cada dupla (turnos e derrota); (1) e (3) iguais")
    }

    data class Decision(val c1: Boolean, val c2: Boolean, val c3: Boolean?, val why: String, val warning: String = "") {
        val passes get() = c1 && c2 && (c3 ?: true)
    }

    private fun out2Point(c: Cell) = Math.abs(c.dt.est) > TOL_TURNS || Math.abs(c.dd.est) > TOL_DEFEAT_PP
    private fun out2Ci(c: Cell) = c.dt.lo > TOL_TURNS || c.dt.hi < -TOL_TURNS || c.dd.lo > TOL_DEFEAT_PP || c.dd.hi < -TOL_DEFEAT_PP
    private fun betterPoint(c: Cell): Boolean {
        val improves = c.dt.est < -TOL_TURNS || c.dd.est < -TOL_DEFEAT_PP
        val worsens = c.dt.est > TOL_TURNS || c.dd.est > TOL_DEFEAT_PP
        return improves && !worsens
    }
    private fun betterCi(c: Cell): Boolean {
        val improves = c.dt.hi < -TOL_TURNS || c.dd.hi < -TOL_DEFEAT_PP
        val worsens = c.dt.lo > TOL_TURNS || c.dd.lo > TOL_DEFEAT_PP
        return improves && !worsens
    }
    private fun worsePoint(c: Cell) = c.dt.est > TOL_TURNS || c.dd.est > TOL_DEFEAT_PP
    private fun where(l: List<Cell>) = l.joinToString(", ") { "${it.enc}/${it.duo}" }

    /** (1) por dupla: FALHA se C é melhor além da tolerância nos 4 perfis de alguma das [duos]. */
    private fun c1(cs: List<Cell>, duos: List<String>, better: (Cell) -> Boolean): Pair<Boolean, String> {
        val dominant = duos.filter { d -> val l = cs.filter { it.duo == d }; l.size == criteriaEncounters.size && l.all(better) }
        return dominant.isEmpty() to (if (dominant.isEmpty()) "" else "(1) C melhor nos 4 perfis em ${dominant.joinToString()}")
    }

    fun decide(option: Option, cells: List<Cell>): Decision {
        val crit = cells.filter { it.enc in criteriaEncounters }
        val nov = crit.filter { it.duo == NOV }; val bot = crit.filter { it.duo == BOT }
        val verdictDuos = listOf(NOV, BOT).filter { d -> crit.any { it.duo == d } }
        val bossNov = nov.firstOrNull { it.enc == BOSS }
        fun c3Point(b: Cell?) = b?.let { Math.abs(it.dd.est) <= BOSS_DEFEAT_LIMIT_PP }
        val parts = mutableListOf<String>()
        return when (option) {
            Option.A -> {
                val (k1, w1) = c1(crit, verdictDuos, ::betterPoint)
                val out = crit.filter { it.duo in verdictDuos }.filter(::out2Point)
                val k3 = c3Point(bossNov)
                if (w1.isNotEmpty()) parts += w1
                if (out.isNotEmpty()) parts += "(2) fora em ${where(out)}"
                if (k3 == false) parts += "(3) Δ derrota chefe nov+nov ${f(bossNov!!.dd.est, 1)} pp"
                Decision(k1, out.isEmpty(), k3, parts.joinToString("; "))
            }
            Option.B -> {
                val (k1, w1) = c1(crit, verdictDuos, ::betterCi)
                val out = crit.filter { it.duo in verdictDuos }.filter(::out2Ci)
                val k3 = bossNov?.let { !(it.dd.lo > BOSS_DEFEAT_LIMIT_PP || it.dd.hi < -BOSS_DEFEAT_LIMIT_PP) }
                if (w1.isNotEmpty()) parts += w1
                if (out.isNotEmpty()) parts += "(2) IC inteiro fora em ${where(out)}"
                if (k3 == false) parts += "(3) IC inteiro do chefe nov+nov além de 5 pp [${f(bossNov!!.dd.lo, 1)}; ${f(bossNov.dd.hi, 1)}]"
                Decision(k1, out.isEmpty(), k3, parts.joinToString("; "))
            }
            Option.C -> {
                val (k1, w1) = c1(crit, verdictDuos, ::betterPoint)
                val out = bot.filter(::out2Point)
                val k3 = c3Point(bossNov)
                if (w1.isNotEmpty()) parts += w1
                if (out.isNotEmpty()) parts += "(2) fora em ${where(out)}"
                if (k3 == false) parts += "(3) Δ derrota chefe nov+nov ${f(bossNov!!.dd.est, 1)} pp"
                Decision(k1, out.isEmpty(), k3, parts.joinToString("; "))
            }
            Option.C2 -> {
                val solo = crit.filter { it.duo in soloDuos }
                if (solo.isEmpty()) return Decision(true, true, null, "não medido: a rodada desta era não tem nov+bot")
                val duos = listOf(BOT) + soloDuos.filter { d -> solo.any { it.duo == d } }
                val (k1, w1) = c1(crit, duos, ::betterPoint)
                val out = bot.filter(::out2Point)
                val bosses = solo.filter { it.enc == BOSS }
                val bad3 = bosses.filter { Math.abs(it.dd.est) > BOSS_DEFEAT_LIMIT_PP }
                if (w1.isNotEmpty()) parts += w1
                if (out.isNotEmpty()) parts += "(2) fora em ${where(out)}"
                if (bad3.isNotEmpty()) parts += "(3) Δ derrota chefe " + bad3.joinToString { "${it.duo} ${f(it.dd.est, 1)} pp" }
                Decision(k1, out.isEmpty(), bad3.isEmpty(), parts.joinToString("; "))
            }
            Option.D -> {
                val (k1, w1) = c1(crit, verdictDuos, ::betterPoint)
                val better = crit.filter { it.duo in verdictDuos }.filter { it.dt.est < -TOL_TURNS || it.dd.est < -TOL_DEFEAT_PP }
                val worse = crit.filter { it.duo in verdictDuos }.filter(::worsePoint)
                val k3 = c3Point(bossNov)
                if (w1.isNotEmpty()) parts += w1
                if (better.isNotEmpty()) parts += "(2) C melhor além da tolerância em ${where(better)}"
                if (k3 == false) parts += "(3) Δ derrota chefe nov+nov ${f(bossNov!!.dd.est, 1)} pp"
                Decision(k1, better.isEmpty(), k3, parts.joinToString("; "),
                    if (worse.isEmpty()) "" else "troca desfavorável: pior além da tolerância em ${where(worse)}")
            }
            Option.E -> {
                val (k1, w1) = c1(crit, verdictDuos, ::betterPoint)
                val bad = verdictDuos.mapNotNull { d ->
                    val l = crit.filter { it.duo == d }
                    val mt = l.map { it.dt.est }.average(); val md = l.map { it.dd.est }.average()
                    if (Math.abs(mt) > TOL_TURNS || Math.abs(md) > TOL_DEFEAT_PP) "$d (média Δt ${f(mt, 2)}, Δd ${f(md, 1)} pp)" else null
                }
                val k3 = c3Point(bossNov)
                if (w1.isNotEmpty()) parts += w1
                if (bad.isNotEmpty()) parts += "(2) média fora em ${bad.joinToString()}"
                if (k3 == false) parts += "(3) Δ derrota chefe nov+nov ${f(bossNov!!.dd.est, 1)} pp"
                Decision(k1, bad.isEmpty(), k3, parts.joinToString("; "))
            }
        }
    }

    // ------------------------------------------------------------------ marcas (B9.9, só relatório; pela D1-A)

    /** "pouco uso" por dupla do veredito: a média dos 4 perfis de (C no ALT ÷ A no BASE) < [LOW_USE_RATIO]. Devolve dupla → razão. */
    fun useRatio(cells: List<Cell>): Map<String, Double> = listOf(NOV, BOT).associateWith { d ->
        cells.filter { it.duo == d && it.enc in criteriaEncounters && it.playsA > 0 }.map { it.playsC / it.playsA }.ifEmpty { listOf(Double.NaN) }.average()
    }.filterValues { !it.isNaN() }

    /**
     * "condicionado ao bot" (B9.9): as células que decidem — as que saem do limite numa FALHA, ou as que só ficam dentro dele por
     * ≤ 0,1 turno / ≤ 1 pp num PASSA — são todas de dupla com bot, e a carta é tocada por um defeito aberto do bot. Null = sem marca.
     */
    fun botConditioned(card: CardAbilityId, cells: List<Cell>, a: Decision): String? {
        val pend = botDefects[card] ?: return null
        val crit = cells.filter { it.enc in criteriaEncounters && (it.duo == NOV || it.duo == BOT) }
        val decisive = if (!a.passes) {
            val out = crit.filter(::out2Point)
            val dom = listOf(NOV, BOT).filter { d -> val l = crit.filter { it.duo == d }; l.size == 4 && l.all(::betterPoint) }.flatMap { d -> crit.filter { it.duo == d } }
            val boss = if (a.c3 == false) crit.filter { it.duo == NOV && it.enc == BOSS } else emptyList()
            (out + dom + boss).distinct()
        } else crit.filter {
            (Math.abs(it.dt.est) > TOL_TURNS - NEAR_LIMIT_TURNS) || (Math.abs(it.dd.est) > TOL_DEFEAT_PP - NEAR_LIMIT_DEFEAT_PP)
        }
        if (decisive.isEmpty() || decisive.any { it.duo == NOV }) return null
        return "condicionado ao bot ($pend): ${if (a.passes) "dentro por pouco" else "fora"} só em ${where(decisive)}"
    }

    /**
     * "frágil": numa célula que decide, o IC95 cruza o limite (FALHA: as células fora; PASSA: qualquer célula do critério). A marca diz
     * QUAL critério é frágil — "(2)" (±0,5 t / ±3 pp) ou "(3)" (chefe nov+nov ±5 pp) —, porque a mesma célula pode ter o IC inteiro fora
     * do (2) e cruzar só o limite do (3) (auditoria da Etapa 9, B6).
     */
    fun fragile(cells: List<Cell>, a: Decision): String? {
        val crit = cells.filter { it.enc in criteriaEncounters && (it.duo == NOV || it.duo == BOT) }
        fun crosses(e: Est, lim: Double) = (e.lo < -lim && e.hi > -lim) || (e.lo < lim && e.hi > lim)
        val cand = if (!a.passes) crit.filter(::out2Point) else crit
        val hits = cand.filter { crosses(it.dt, TOL_TURNS) || crosses(it.dd, TOL_DEFEAT_PP) }
        val boss = crit.firstOrNull { it.duo == NOV && it.enc == BOSS }?.takeIf { crosses(it.dd, BOSS_DEFEAT_LIMIT_PP) && (a.passes || a.c3 == false) }
        val parts = listOfNotNull(
            hits.takeIf { it.isNotEmpty() }?.let { "(2) ${where(it)}" },
            boss?.let { "(3) ${where(listOf(it))}" }
        )
        return if (parts.isEmpty()) null else "frágil (IC cruza): ${parts.joinToString("; ")}"
    }

    // ------------------------------------------------------------------ C e r por opção

    data class Economy(val pt: String)

    /** Presente: a loja de hoje (as já vendidas não saem) + as fora da loja que passarem; e a leitura estrita de eras §2.3 (só as que passam). */
    fun presenteEconomy(apt: Set<CardAbilityId>, measured: List<CardAbilityId>): Economy {
        val p = AchievementCatalogue.budget(EraCatalogue.PRESENTE)
        val sold = CollectionCatalogue.forSale(RulesetCatalogue.rulesetJ2).toSet()
        val keep = sold + measured.filter { it in apt }
        val strict = sold.filter { it !in measured || it in apt }.toSet() + measured.filter { it in apt }
        fun cost(n: Int) = if (n == 0) 0 else CollectionCatalogue.FIRST_PURCHASE_PRICE + (n - 1) * CollectionCatalogue.CARD_PRICE
        fun r(n: Int) = if (n == 0) "—" else f(p.toDouble() / cost(n), 3)
        return Economy("loja mantida (já vendidas não saem) + as que voltam: ${keep.size} cartas, C = ${cost(keep.size)}, r = $p/${cost(keep.size)} = ${r(keep.size)}; " +
            "estrita (eras §2.3, só as que passam): ${strict.size}, C = ${cost(strict.size)}, r = ${r(strict.size)}")
    }

    fun volteriaEconomy(apt: Int): Economy {
        val p = AchievementCatalogue.budget(EraCatalogue.FUTURO_VOLTERIA)
        val c = apt * CollectionCatalogue.CARD_PRICE
        val c1 = if (apt == 0) 0 else CollectionCatalogue.FIRST_PURCHASE_PRICE + (apt - 1) * CollectionCatalogue.CARD_PRICE
        fun r(x: Int) = if (x == 0) "—" else f(p.toDouble() / x, 3)
        return Economy("$apt aptas: C = $c, r = $p/$c = ${r(c)}; com a 1ª compra a ${CollectionCatalogue.FIRST_PURCHASE_PRICE}: C = $c1, r = ${r(c1)}")
    }

    // ------------------------------------------------------------------ saída

    class EraResult(val era: String, val source: String, val cards: List<CardAbilityId>, val decisions: Map<Pair<CardAbilityId, Option>, Decision>,
                    val marks: Map<CardAbilityId, List<String>>, val useRatio: Map<CardAbilityId, Map<String, Double>>)

    fun evaluate(era: String, source: File): EraResult {
        val cells = readCells(source)
        val cards = cells.map { it.card }.distinct()
        val decisions = linkedMapOf<Pair<CardAbilityId, Option>, Decision>()
        val marks = linkedMapOf<CardAbilityId, List<String>>()
        val use = linkedMapOf<CardAbilityId, Map<String, Double>>()
        for (card in cards) {
            val cs = cells.filter { it.card == card }
            for (o in Option.entries) decisions[card to o] = decide(o, cs)
            val a = decisions.getValue(card to Option.A)
            val ratio = useRatio(cs)
            use[card] = ratio
            marks[card] = listOfNotNull(
                ratio.filterValues { it < LOW_USE_RATIO }.takeIf { it.isNotEmpty() }?.let { m -> "pouco uso (" + m.entries.joinToString { "${it.key} ${f(it.value, 2)}" } + ")" },
                botConditioned(card, cs, a), fragile(cs, a)
            )
        }
        return EraResult(era, source.path, cards, decisions, marks, use)
    }

    fun write(root: File = SidegradeParity.projectRoot()) {
        val dir = File(root, "entregas/evidencias-0.6.0/etapa-9-medicao")
        val eras = listOf(
            evaluate("presente", File(dir, "presente-bridge7/sidegrade-paridade.csv")),
            evaluate("volteria", File(dir, "sidegrade-volteria-paridade.csv"))
        )
        val csv = StringBuilder("era,card,alt_of,option,c1,c2,c3,passes,changes_vs_A,why,warning,marks_D1A\n")
        fun q(s: String) = "\"" + s.replace("\"", "'") + "\""
        for (e in eras) for (card in e.cards) for (o in Option.entries) {
            val d = e.decisions.getValue(card to o); val a = e.decisions.getValue(card to Option.A)
            val alt = RulesetCatalogue.cardDefinition(card, SidegradeParity.config).alternativeTo!!.code
            csv.appendLine(listOf(e.era, card.code, alt, o.code, d.c1, d.c2, d.c3?.toString() ?: "", d.passes, d.passes != a.passes, q(d.why), q(d.warning),
                q(if (o == Option.A) e.marks.getValue(card).joinToString(" | ") else "")).joinToString(","))
        }
        File(dir, "d1-alternativas.csv").writeText(csv.toString())

        val md = StringBuilder("# D1 — veredictos das duas eras pelas opções D1-A…D1-E\n\n")
        md.appendLine("Gerado em ${LocalDate.now()} por `SidegradeD1Harness` (`SIDEGRADE_D1=1`) a partir das linhas de célula já gravadas pelo harness (nenhuma luta nova): " +
            eras.joinToString("; ") { "${it.era} = `${File(it.source).relativeTo(root).invariantSeparatorsPath}`" } + ". " +
            "Presente com o `bridge-7`, Voltéria com o `bridge-8` (PB-6 A). Veredito oficial = D1-A; as outras são só para o autor (a loja não muda).")
        md.appendLine()
        for (o in Option.entries) md.appendLine("- **${o.code}**: ${o.rulePt}.")
        md.appendLine()
        md.appendLine("Marcas (só relatório, pela D1-A, B9.9): \"pouco uso\" = média dos 4 perfis de (jogadas de C no ALT ÷ jogadas de A no BASE) < ${f(LOW_USE_RATIO, 1)} numa dupla do veredito; " +
            "\"condicionado ao bot\" = as células que decidem (fora do limite, ou dentro por ≤ ${f(NEAR_LIMIT_TURNS, 1)} t / ≤ ${f(NEAR_LIMIT_DEFEAT_PP, 0)} pp) são todas de bot+bot e a carta é tocada por " +
            botDefects.entries.joinToString { "${it.key.code} (${it.value})" } + "; \"frágil\" = numa célula que decide, o IC95 cruza o limite (a marca diz qual: (2) ou (3)).")
        md.appendLine()
        for (e in eras) {
            md.appendLine("## ${if (e.era == "presente") "Presente (regressão do Passo 1, bridge-7)" else "Voltéria (rodada principal, bridge-8)"}")
            md.appendLine()
            md.appendLine("| carta | " + Option.entries.joinToString(" | ") { it.code } + " | marcas (D1-A) |")
            md.appendLine("|---|" + Option.entries.joinToString("") { "---|" } + "---|")
            for (card in e.cards) {
                val name = RulesetCatalogue.cardDefinitionOrNull(card)!!.namePt
                md.appendLine("| $name | " + Option.entries.joinToString(" | ") { o ->
                    val d = e.decisions.getValue(card to o)
                    if (o == Option.C2 && d.c3 == null) "—" else (if (d.passes) "PASSA" else "FALHA") + (if (d.warning.isNotEmpty()) " (troca desfavorável)" else "")
                } + " | ${e.marks.getValue(card).joinToString("; ").ifEmpty { "—" }} |")
            }
            md.appendLine()
            md.appendLine("Por que falha (cada opção):")
            md.appendLine()
            for (card in e.cards) for (o in Option.entries) {
                val d = e.decisions.getValue(card to o)
                if (!d.passes || d.warning.isNotEmpty()) md.appendLine("- ${RulesetCatalogue.cardDefinitionOrNull(card)!!.namePt}, ${o.code}: ${d.why.ifEmpty { "—" }}${if (d.warning.isNotEmpty()) "; ${d.warning}" else ""}")
            }
            md.appendLine()
            md.appendLine("Cartas que mudam de veredito em relação à D1-A, e C e r de cada opção:")
            md.appendLine()
            val measured = e.cards
            for (o in Option.entries) {
                val apt = e.cards.filter { e.decisions.getValue(it to o).passes }.toSet()
                val changed = e.cards.filter { e.decisions.getValue(it to o).passes != e.decisions.getValue(it to Option.A).passes }
                val na = o == Option.C2 && e.cards.all { e.decisions.getValue(it to o).c3 == null }
                if (na) { md.appendLine("- **${o.code}**: não medido nesta era (sem nov+bot)."); continue }
                val eco = if (e.era == "presente") presenteEconomy(apt, measured) else volteriaEconomy(apt.size)
                md.appendLine("- **${o.code}**: aptas ${apt.size} (${apt.sortedBy { it.ordinal }.joinToString { it.code }.ifEmpty { "nenhuma" }}); mudam: " +
                    changed.joinToString { "${it.code} → ${if (it in apt) "PASSA" else "FALHA"}" }.ifEmpty { "nenhuma" } + ". ${eco.pt}.")
            }
            md.appendLine()
            md.appendLine("Uso (C no ALT ÷ A no BASE, média dos 4 perfis): " + e.cards.joinToString("; ") { c ->
                "${c.code} " + e.useRatio.getValue(c).entries.joinToString(" / ") { "${it.key} ${f(it.value, 2)}" } })
            md.appendLine()
        }
        File(dir, "d1-alternativas.md").writeText(md.toString())
        println(md)
        // B9.12: o índice dos ajustes rodados à parte (cada um no seu arquivo; só lê o veredito que aquele arquivo calculou).
        File(dir, "sidegrade-volteria-ajustes.md").writeText("# Ajustes de Voltéria rodados à parte (B9.12)\n\nÍndice gerado em ${LocalDate.now()} por `SidegradeD1Harness`. " +
            "Os arquivos `-bot-ii` são a Alvorada com (g) = (h) = 0, só em bot+bot (o (3) é de nov+nov e vem do arquivo sem `-bot-ii`).\n" +
            SidegradeParityEvidence.adjustmentIndex(dir, SidegradeParity.Era.VOLTERIA))
        // B9.14: os resumos de hoje das cartas medidas, para a tabela da trava de venda (SidegradeVerdicts).
        for (e in eras) for (card in e.cards) println("B9.14 ${e.era} ${card.code} ${if (e.decisions.getValue(card to Option.A).passes) "PASSA" else "FALHA"} " +
            br.com.ressonancia.core.shop.SidegradeVerdicts.numbersDigest(card))
    }

    /** Avalia as 18 técnicas do 5.0-J.4 a partir do CSV da Etapa B (D1-A…D1-E) e imprime o resumo + digests. */
    fun summarizeTecnicasJ4(csvFile: File): EraResult = evaluate("tecnicas_j4", csvFile)
}
