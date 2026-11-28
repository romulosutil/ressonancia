package br.com.ressonancia.core.playtest

import br.com.ressonancia.core.bot.BotPolicyId
import br.com.ressonancia.core.content.CardRankSpec
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.CardAbilityId
import br.com.ressonancia.core.model.CardRank
import br.com.ressonancia.core.playtest.SidegradeParity.Arm
import br.com.ressonancia.core.playtest.SidegradeParity.BOSS_DEFEAT_LIMIT_PP
import br.com.ressonancia.core.playtest.SidegradeParity.BOOTSTRAP_RESAMPLES
import br.com.ressonancia.core.playtest.SidegradeParity.BOOTSTRAP_SEED
import br.com.ressonancia.core.playtest.SidegradeParity.BotVariant
import br.com.ressonancia.core.playtest.SidegradeParity.Cell
import br.com.ressonancia.core.playtest.SidegradeParity.Duo
import br.com.ressonancia.core.playtest.SidegradeParity.ENV
import br.com.ressonancia.core.playtest.SidegradeParity.ENV_ADJUST
import br.com.ressonancia.core.playtest.SidegradeParity.Era
import br.com.ressonancia.core.playtest.SidegradeParity.FightRow
import br.com.ressonancia.core.playtest.SidegradeParity.NO_POWER_BASE_DEFEAT_PCT
import br.com.ressonancia.core.playtest.SidegradeParity.Role
import br.com.ressonancia.core.playtest.SidegradeParity.Run
import br.com.ressonancia.core.playtest.SidegradeParity.TOL_DEFEAT_PP
import br.com.ressonancia.core.playtest.SidegradeParity.TOL_TURNS
import br.com.ressonancia.core.playtest.SidegradeParity.Verdict
import br.com.ressonancia.core.playtest.SidegradeParity.config
import br.com.ressonancia.core.playtest.SidegradeParity.f
import java.io.File
import java.time.LocalDate

/**
 * Etapa 9 (B9.1, regra de ouro 5): as saídas da paridade por era, em nomes novos. Nada é escrito em
 * `entregas/evidencias-0.6.0/sidegrade-*` (a evidência de 01/11): [outputDir] recusa essa pasta.
 * - Presente (a regressão): `etapa-9-medicao/presente-<bot>/` com os nomes de 01/11 (`sidegrade-paridade.csv`…), para a comparação byte a
 *   byte do `sidegrade-paridade.csv`, mais `sidegrade-metricas.csv` (as métricas novas, só relatório).
 * - Voltéria: `etapa-9-medicao/sidegrade-volteria.md`, `sidegrade-volteria-paridade.csv`, `-fights.csv`, `-jogadas.csv`, `-metricas.csv`;
 *   os ajustes à parte com `-ajuste-<rótulo>`; a Crônica da sensibilidade com `-cronica-<tag>`; a P19 em `alvorada-p19.csv` e `.md`.
 */
object SidegradeParityEvidence {
    /** A pasta de 01/11 (só leitura nesta etapa). */
    fun legacyDir(root: File = SidegradeParity.projectRoot()) = File(root, "entregas/evidencias-0.6.0")

    fun outputDir(settings: SidegradeParity.Settings, root: File = SidegradeParity.projectRoot()): File {
        val dir = settings.outDir?.let { File(root, it) } ?: when (settings.era) {
            Era.PRESENTE -> File(root, "entregas/evidencias-0.6.0/etapa-9-medicao/presente-" +
                (if (settings.botVariant == null && settings.competentPolicy == BotPolicyId.BRIDGE_7) "bridge7" else "bridge8"))
            Era.VOLTERIA -> File(root, "entregas/evidencias-0.6.0/etapa-9-medicao")
            Era.TECNICAS_J4 -> File(root, "entregas/evidencias-0.7.0/etapa-b-medicao")
        }
        check(dir.canonicalFile != legacyDir(root).canonicalFile) { "regra de ouro 5: a pasta de 01/11 (${legacyDir(root)}) não recebe saída desta etapa" }
        return dir
    }

    /** Prefixo dos CSVs: o de 01/11 no Presente (a regressão compara byte a byte), o da era em Voltéria. */
    fun csvPrefix(era: Era) = if (era == Era.PRESENTE) "sidegrade-" else "sidegrade-${era.code}-"

    /** Sufixo de uma rodada: ajuste à parte e/ou Crônica da sensibilidade; vazio na rodada principal. */
    fun suffix(run: Run) = (run.adjustment?.let { "-ajuste-${it.label}" } ?: "") + (run.settings.chronicleTag?.let { "-cronica-$it" } ?: "") +
        (run.settings.botVariant?.let { "-bot-${it.code}" } ?: "")

    fun writeEvidence(run: Run) {
        val out = outputDir(run.settings).apply { mkdirs() }
        val cells = SidegradeParity.cells(run)
        val verdicts = SidegradeParity.verdicts(cells)
        val sfx = suffix(run)
        val pre = csvPrefix(run.era)
        File(out, "sidegrade-${run.era.code}$sfx.md").writeText(render(run, cells, verdicts) + (if (sfx.isEmpty()) adjustmentIndex(out, run.era) else ""))
        File(out, "${pre}paridade$sfx.csv").writeText(cellsCsv(cells))
        File(out, "${pre}fights$sfx.csv").writeText(fightsCsv(run.rows))
        File(out, "${pre}jogadas$sfx.csv").writeText(playsCsv(run.rows))
        File(out, "${pre}metricas$sfx.csv").writeText(extrasCsv(cells))
        println("Paridade de sidegrade (${run.era.labelPt}): ${run.rows.size} lutas medidas em ${run.journeys} jornadas, ${run.millis / 1000}s; gravado em ${out.absolutePath}")
        for (v in verdicts) println("  ${v.pair.id}: (1) ${ok(v.c1)} (2) ${ok(v.c2)} (3) ${v.c3Text}")
    }

    /**
     * Índice das rodadas de ajuste à parte já gravadas na pasta (cada uma é um arquivo próprio, com data e números próprios): só lê o
     * veredito que aquele arquivo calculou; nada é recalculado nem escrito à mão aqui.
     */
    fun adjustmentIndex(out: File, era: Era): String {
        val files = out.listFiles { f -> f.name.startsWith("sidegrade-${era.code}-ajuste-") && f.name.endsWith(".md") }.orEmpty().sortedBy { it.name }
        if (files.isEmpty()) return ""
        val boss = SidegradeParity.bossName(era)
        val sb = StringBuilder("\n## 9 Ajustes rodados à parte (arquivos próprios, sem gravar no catálogo)\n\n")
        sb.appendLine("Rodados com `$ENV_ADJUST`; cada linha repete o veredito calculado no arquivo indicado (data e números dele).")
        sb.appendLine()
        sb.appendLine("| arquivo | gerado em | ajuste | (1) | (2) | (3) | pior Δ mediana / pior Δ derrota | Δ derrota $boss nov+nov |")
        sb.appendLine("|---|---|---|---|---|---|---|---|")
        for (f in files) {
            val text = f.readText()
            val date = Regex("""Gerado em (\S+)""").find(text)?.groupValues?.get(1) ?: "?"
            val change = Regex("""\*\*Ajuste à parte \(não gravado no catálogo\):\*\* ([^.]+)\.""").find(text)?.groupValues?.get(1) ?: "?"
            val row = text.lines().firstOrNull { it.startsWith("| ") && "(nova)" in it || it.startsWith("| ") && "(já vendida)" in it } ?: continue
            // "—" = (3) não medido (rodada sem nov+nov, B5); os arquivos gravados antes da correção trazem PASSA nesse lugar.
            val verdicts = Regex("""\*\*(PASSA|FALHA|—)\*\*""").findAll(row).map { it.groupValues[1] }.toList()
            val worst = Regex("""pior Δ mediana ([^(]+)\([^)]*\); pior Δ derrota ([^(]+)\(""").find(row)?.let { "${it.groupValues[1].trim()} / ${it.groupValues[2].trim()}" } ?: "?"
            val b = Regex("""Δ derrota $boss nov\+nov ([^(]+)\(""").find(row)?.groupValues?.get(1)?.trim() ?: "?"
            sb.appendLine("| `${f.name}` | $date | $change | ${verdicts.getOrNull(0)} | ${verdicts.getOrNull(1)} | ${verdicts.getOrNull(2)} | $worst | $b |")
        }
        return sb.toString()
    }

    private fun ok(b: Boolean) = if (b) "PASSA" else "FALHA"

    /** O formato de 01/11, coluna a coluna (a regressão do Presente compara este arquivo byte a byte). */
    fun cellsCsv(cells: List<Cell>): String {
        val sb = StringBuilder("pair,alt,base,duo,encounter,n_paired,unpaired," +
            "base_turns_mean,alt_turns_mean,base_turns_median_interp,alt_turns_median_interp,d_median_turns,d_median_lo,d_median_hi,d_mean_turns,d_mean_lo,d_mean_hi," +
            "base_defeat_pct,alt_defeat_pct,d_defeat_pp,d_defeat_lo,d_defeat_hi,base_hp_loss_pct,alt_hp_loss_pct,d_hp_loss_pp,d_hp_lo,d_hp_hi," +
            "base_arrival_pct,alt_arrival_pct,base_u_share,alt_u_share,base_first_u_mean,alt_first_u_mean,base_resonance_share,alt_resonance_share," +
            "base_res_dmg_mean,alt_res_dmg_mean,plays_A_in_base,plays_C_in_alt,better_beyond_tol,within_tol\n")
        for (c in cells) {
            val s = c.stats
            sb.appendLine(listOf(c.pair.id, c.pair.alt.code, c.pair.base.code, c.duo.code, c.enc.code, s.n, c.unpaired,
                f(c.base.turnsMean, 3), f(c.alt.turnsMean, 3), f(c.base.turnsMedian, 3), f(c.alt.turnsMedian, 3),
                f(s.dMedianTurns.est, 3), f(s.dMedianTurns.lo, 3), f(s.dMedianTurns.hi, 3), f(s.dMeanTurns.est, 3), f(s.dMeanTurns.lo, 3), f(s.dMeanTurns.hi, 3),
                f(c.base.defeatPct, 2), f(c.alt.defeatPct, 2), f(s.dDefeatPp.est, 2), f(s.dDefeatPp.lo, 2), f(s.dDefeatPp.hi, 2),
                f(c.base.hpLossPct, 2), f(c.alt.hpLossPct, 2), f(s.dHpLossPp.est, 2), f(s.dHpLossPp.lo, 2), f(s.dHpLossPp.hi, 2),
                f(c.base.arrivalPct, 1), f(c.alt.arrivalPct, 1), f(c.base.uShare, 1), f(c.alt.uShare, 1), f(c.base.firstUMean, 2), f(c.alt.firstUMean, 2),
                f(c.base.resonanceShare, 1), f(c.alt.resonanceShare, 1), f(c.base.resDmgMean, 1), f(c.alt.resDmgMean, 1),
                f(c.base.playsBaseMean, 3), f(c.alt.playsAltMean, 3), c.betterBeyondTolerance, c.withinTolerance).joinToString(","))
        }
        return sb.toString()
    }

    private fun pct(num: Int, den: Int, d: Int = 1) = if (den == 0) "" else f(100.0 * num / den, d)
    private fun perFight(x: Int, n: Int, d: Int = 3) = if (n == 0) "" else f(x.toDouble() / n, d)

    /**
     * B9.7, B9.8 e B9.10 (só relatório), uma linha por célula: o critério e a marca "sem poder de medida", quedas por luta de cada herói,
     * Sentença (marcas e perdidas), Canhão (jogadas e em Ouro), Alvorada (jogadas, com Sincronia, com um único inimigo vivo) e envios de
     * Ponte por luta, nos dois braços.
     */
    fun extrasCsv(cells: List<Cell>): String {
        val sb = StringBuilder("pair,duo,encounter,in_criteria,n_paired,base_defeat_pct,no_power_defeat," +
            "base_falls_rhen_per_fight,alt_falls_rhen_per_fight,base_falls_ilsa_per_fight,alt_falls_ilsa_per_fight," +
            "base_sentenca_marks,base_sentenca_lost,base_sentenca_lost_pct,alt_sentenca_marks,alt_sentenca_lost,alt_sentenca_lost_pct," +
            "base_canhao_plays,base_canhao_gold,base_canhao_gold_pct,alt_canhao_plays,alt_canhao_gold,alt_canhao_gold_pct," +
            "base_alvorada_plays,base_alvorada_sync,base_alvorada_sync_pct,alt_alvorada_plays,alt_alvorada_sync,alt_alvorada_sync_pct," +
            "alt_alvorada_single_enemy_pct,base_bridge_sends_per_fight,alt_bridge_sends_per_fight,base_failed_A,alt_failed_C,base_failed_all,alt_failed_all\n")
        for (c in cells) {
            val b = c.base.extras; val a = c.alt.extras; val nb = c.base.n; val na = c.alt.n
            val bridgeBase = RulesetCatalogue.defaultBridgeAbility.code
            val bridgeAlt = if (c.pair.owner == null) c.pair.alt.code else bridgeBase
            sb.appendLine(listOf(c.pair.id, c.duo.code, c.enc.code, c.inCriteria, c.stats.n, f(c.base.defeatPct, 2), c.noPowerForDefeat,
                perFight(b.fallsRhen, nb), perFight(a.fallsRhen, na), perFight(b.fallsIlsa, nb), perFight(a.fallsIlsa, na),
                b.sentencaMarks, b.sentencaLost, pct(b.sentencaLost, b.sentencaMarks), a.sentencaMarks, a.sentencaLost, pct(a.sentencaLost, a.sentencaMarks),
                b.canhaoPlays, b.canhaoGold, pct(b.canhaoGold, b.canhaoPlays), a.canhaoPlays, a.canhaoGold, pct(a.canhaoGold, a.canhaoPlays),
                b.alvoradaPlays, b.alvoradaSync, pct(b.alvoradaSync, b.alvoradaPlays), a.alvoradaPlays, a.alvoradaSync, pct(a.alvoradaSync, a.alvoradaPlays),
                pct(a.alvoradaSingleEnemy, a.alvoradaPlays), perFight(b.sends[bridgeBase] ?: 0, nb), perFight(a.sends[bridgeAlt] ?: 0, na),
                b.failed[c.pair.base.code] ?: 0, a.failed[c.pair.alt.code] ?: 0, b.failed.values.sum(), a.failed.values.sum()
            ).joinToString(","))
        }
        return sb.toString()
    }

    fun playsCsv(rows: List<FightRow>): String {
        val sb = StringBuilder("pair,duo,encounter,arm,ability,plays_per_fight\n")
        for ((k, m) in SidegradeParity.playsPerFight(rows).entries.sortedBy { it.key.joinToString("|") }) for ((ab, v) in m)
            sb.appendLine(listOf(k[0], (k[1] as Duo).code, (k[2] as SidegradeParity.Encounter).code, k[3], ab, f(v, 3)).joinToString(","))
        return sb.toString()
    }

    fun fightsCsv(rows: List<FightRow>): String {
        val sb = StringBuilder("pair,arm,duo,encounter,seed,turns,defeat,hp_loss,hp_loss_pct,arrival_pct,first_u_turn,resonance,res_dmg,plays_C,plays_A,kael_charge\n")
        for (r in rows.sortedWith(compareBy({ it.pair }, { it.duo }, { it.enc }, { it.arm }, { it.seed })))
            sb.appendLine(listOf(r.pair, r.arm, r.duo.code, r.enc.code, r.seed, r.turns, if (r.defeat) 1 else 0, r.hpLoss, f(r.hpLossPct, 2), f(r.arrivalPct, 1),
                r.firstU ?: "", if (r.resonance) 1 else 0, r.resDmg, r.playsAlt, r.playsBase, r.kaelCharge).joinToString(","))
        return sb.toString()
    }

    private fun duoDescription(run: Run, duo: Duo): String {
        val (r, i) = run.settings.pairOf(duo)
        val seeds = run.settings.seedsFor(duo)
        return "`${duo.code}` (Rhen ${r.code}, Ilsa ${i.code}${duo.humanHero?.let { ", solo com o humano em ${it.displayName}" } ?: ", dupla no mesmo aparelho"}" +
            "${if (duo.inVerdict) "" else ", fora do veredito (PS-2 A)"}) com $seeds jornadas por braço"
    }

    fun render(run: Run, cells: List<Cell>, verdicts: List<Verdict>): String {
        val sb = StringBuilder()
        val adj = run.adjustment
        val era = run.era
        val st = run.settings
        val rs = era.ruleset
        sb.appendLine("# Paridade de sidegrade — ${era.labelPt} (${rs.rulesetVersion})" + (adj?.let { " — AJUSTE À PARTE ${it.label}" } ?: "") +
            (st.chronicleTag?.let { " — Crônica `$it` (sensibilidade)" } ?: ""))
        sb.appendLine()
        sb.appendLine("Gerado em ${LocalDate.now()} por `SidegradeParityHarness` (`${ENV}=1`, `SIDEGRADE_ERA=${era.eraId}`" + (adj?.let { ", `$ENV_ADJUST=${it.text}`" } ?: "") + "). " +
            "Ruleset `${rs.rulesetVersion}` (conteúdo `${rs.contentVersion}`). **Simulação com substitutos heurísticos de jogadores, não teste com pessoas.** " +
            "Todos os números abaixo saem das lutas simuladas; nenhum texto foi escrito à mão sobre o resultado.")
        sb.appendLine()
        val policy = st.botVariant?.labelPt ?: st.competentPolicy.version
        sb.appendLine("**Bot das duplas com bot nesta rodada: ${st.botProfile.code} ($policy).** PB-6 em A: o Presente é medido com o `bridge-7-elo-janela`, Voltéria e Técnicas (5.0-J.4) com o `bridge-8-utilidade`.")
        sb.appendLine()
        if (adj != null) {
            sb.appendLine("**Ajuste à parte (não gravado no catálogo):** ${RulesetCatalogue.cardDefinitionOrNull(adj.card)!!.namePt}: ${adj.describePt(rs)}. " +
                "Aplicado só ao config de cada luta (`fightConfig`), nos dois braços; o braço BASE não tem a carta.")
            sb.appendLine()
        }
        sb.appendLine("## 1 Método")
        sb.appendLine()
        sb.appendLine("- Jornadas completas de `${era.definition.id}` (${era.labelPt}) pelo motor de produção (`JourneyPlaytestHarness.runJourney`: `AdventureEngine`/`JourneyDirector`, luta por `CoopPlaytestHarness.fight`), **sem Provas**, com a Crônica ${st.chronicleTag?.let { "`$it`" } ?: "vazia"}; rotas e bênçãos sorteadas pela seed. Cada luta sai do `JourneyDirector` no ato e nível dela (modifiers da era, Vida por nível, Carga de abertura do chefe pelas escolhas da rota, Vida que passa de uma luta para a outra).")
        sb.appendLine("- Perfis de encontro = lutas da jornada, na **1ª tentativa**, quando a rota passa por elas: " + era.encounters.joinToString("; ") { "`${it.code}` = ${it.labelPt}" } + ".")
        sb.appendLine("- Pares derivados do catálogo (toda carta com `alternativeTo` da era): braço BASE = decks-base + Ponte Flamejante; braço ALT = só C no lugar de A no deck do dono (Ponte: a mesma Ponte nos dois decks). Mesma coleção em todos os braços (" +
            when (era) {
                Era.PRESENTE -> "base + as cartas C do Presente"
                Era.VOLTERIA -> "base + as cartas C das duas eras, porque a jornada de Voltéria empresta cartas do Presente"
                Era.TECNICAS_J4 -> "kit base 5.0-J.4 + as cartas C do Presente + as 18 técnicas do 5.0-J.4"
            } +
            "), mesmo rótulo de cenário, logo as mesmas seeds de jornada, de luta e dos bots nos dois braços." +
            (st.seedLabelFor(Duo.NOV)?.let { " Rótulo das seeds: `etapa9/${era.code}/<dupla>`, sem o código do perfil (as configurações do bot saem pareadas entre si)." } ?: ""))
        sb.appendLine("- Perfil NOVATO (só código de teste, `PlayerProfiles`): nenhum ajuste do NOVATO foi necessário nesta etapa. A regra das cartas novas vem da Etapa 2: a Inspiração que mira inimigo entra no último recurso do novato no mesmo lugar do Elo Bronze, no alvo da esquerda; o NOVATO mira sempre o inimigo da esquerda.")
        sb.appendLine("- Duplas: " + run.duos.joinToString("; ") { duoDescription(run, it) } + ". Seeds a partir de ${st.seedStart}. " +
            "Total: ${run.journeys} jornadas, ${run.rows.size} lutas medidas, ${run.millis / 1000} s com ${st.threads} threads. " +
            "Empréstimos vistos nos braços: ${run.loans.size} (esperado 0). " +
            "Braços BASE de pares diferentes que não saíram idênticos: ${SidegradeParity.baseArmsIdentical(run)} (esperado 0). Violações de invariante da jornada: ${run.violations.size}" + (run.violations.take(3).takeIf { it.isNotEmpty() }?.joinToString("; ", " (", ")") ?: "") + ".")
        sb.appendLine("- Estatística: diferenças pareadas por seed (ALT − BASE). Turnos = mediana interpolada (dados inteiros agrupados: `(m − 0,5) + (n/2 − #abaixo)/#em m`) e média. IC95 por bootstrap pareado ($BOOTSTRAP_RESAMPLES reamostras das seeds, `Random($BOOTSTRAP_SEED)`). Derrota por braço com IC95 de Wilson. Célula com derrota BASE < ${f(NO_POWER_BASE_DEFEAT_PCT, 0)}% = \"sem poder de medida\" para derrota (continua no critério).")
        sb.appendLine()
        sb.appendLine("### Leitura dos critérios B (§7.1), calculados no código (D1-A)")
        sb.appendLine()
        val nCrit = era.encounters.count { it.role.inCriteria }
        sb.appendLine("1. **Sem dominância.** Numa célula (perfil × dupla), C é \"melhor que A além da tolerância\" quando melhora a mediana de turnos em mais de $TOL_TURNS turno **ou** a derrota em mais de ${f(TOL_DEFEAT_PP, 0)} pp, sem piorar nenhuma das duas além da tolerância. FALHA se, em alguma dupla do veredito, isso vale nos $nCrit perfis.")
        sb.appendLine("2. **Tolerância.** Limite bilateral em **todas** as células dos $nCrit perfis × duplas do veredito (`nov+nov` e `bot+bot`): |Δ mediana interpolada de turnos| ≤ $TOL_TURNS e |Δ derrota na 1ª tentativa| ≤ ${f(TOL_DEFEAT_PP, 0)} pp. Decide a estimativa pontual; \"IC cruza\" marca as decisões frágeis.")
        sb.appendLine("3. **Chefe.** |Δ derrota nov+nov na 1ª tentativa de ${SidegradeParity.bossName(era)}| ≤ ${f(BOSS_DEFEAT_LIMIT_PP, 0)} pp.")
        sb.appendLine()

        // Linha de base
        sb.appendLine("## 2 Linha de base (braço BASE, decks-base)")
        sb.appendLine()
        val refPair = run.pairs.first()
        sb.appendLine("Do par `${refPair.id}` (os braços BASE são os mesmos em todos os pares; ver a conferência na §1).")
        sb.appendLine()
        sb.appendLine("| dupla | perfil | N | turnos média | mediana interp. | derrota 1ª [IC95 Wilson] | Vida perdida % | Vida na chegada % | sem poder de medida (derrota)? |")
        sb.appendLine("|---|---|---|---|---|---|---|---|---|")
        for (c in cells.filter { it.pair == refPair }) {
            val b = c.base
            sb.appendLine("| ${c.duo.code} | ${c.enc.code} | ${b.n} | ${f(b.turnsMean, 2)} | ${f(b.turnsMedian, 2)} | ${f(b.defeatPct, 1)}% [${f(b.defeatWilson.first, 1)}; ${f(b.defeatWilson.second, 1)}] | ${f(b.hpLossPct, 1)} | ${f(b.arrivalPct, 1)} | ${if (c.noPowerForDefeat) "SIM" else "não"} |")
        }
        sb.appendLine()

        // Veredito
        sb.appendLine("## 3 Veredito por carta (D1-A)")
        sb.appendLine()
        sb.appendLine("| carta C (nova?) | contra A | à venda no ${if (era == Era.TECNICAS_J4) "J.4" else "J.2"} | (1) sem dominância | (2) tolerância ±$TOL_TURNS t / ±${f(TOL_DEFEAT_PP, 0)} pp | (3) ${SidegradeParity.bossName(era)} nov+nov ≤ ${f(BOSS_DEFEAT_LIMIT_PP, 0)} pp |")
        sb.appendLine("|---|---|---|---|---|---|")
        for (v in verdicts) {
            sb.appendLine("| ${v.pair.altName} (${if (v.pair.isNew) "nova" else "já vendida"}) | ${v.pair.baseName} | ${if (v.pair.onSale) "sim" else "não"} | " +
                "**${ok(v.c1)}** — ${v.c1Why} | **${ok(v.c2)}** — ${v.c2Why} | **${v.c3Text}** — ${v.c3Why} |")
        }
        sb.appendLine()

        // Tabela completa
        sb.appendLine("## 4 Tabela completa (${run.pairs.size} pares × ${era.encounters.size} perfis × ${run.duos.size} duplas)")
        sb.appendLine()
        sb.appendLine("Δ = ALT − BASE, pareado por seed, com IC95 bootstrap. \"jog./luta\" = jogadas (ActionExecuted PLAY) por luta: A no braço BASE e C no braço ALT. 1º U = turno médio do primeiro Supremo usado (entre as lutas com Supremo; % de lutas com Supremo ao lado). Ress. = % de lutas com Ressonância. \"só rel.\" = célula fora do critério (dupla `nov+bot` ou 5º perfil). \"s/ poder\" = derrota BASE < ${f(NO_POWER_BASE_DEFEAT_PCT, 0)}%.")
        sb.appendLine()
        sb.appendLine("| par | dupla | perfil | N | mediana B→A | Δ mediana [IC] | Δ média [IC] | derrota B→A | Δ derrota pp [IC] | Vida perd. % B→A | Δ Vida pp [IC] | 1º U B→A (%U) | Ress. % B→A | jog./luta A(B) · C(A) | além da tol.? |")
        sb.appendLine("|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|")
        for (c in cells) {
            val s = c.stats; val b = c.base; val a = c.alt
            val flag = when {
                c.betterBeyondTolerance -> "C melhor"
                !c.withinTolerance -> "fora (" + listOfNotNull("t".takeIf { Math.abs(s.dMedianTurns.est) > TOL_TURNS }, "d".takeIf { Math.abs(s.dDefeatPp.est) > TOL_DEFEAT_PP }).joinToString("+") + ")"
                s.dMedianTurns.crosses(TOL_TURNS) || s.dDefeatPp.crosses(TOL_DEFEAT_PP) -> "dentro (IC cruza)"
                else -> "dentro"
            } + (if (c.inCriteria) "" else ", só rel.") + (if (c.noPowerForDefeat) ", s/ poder" else "")
            sb.appendLine("| ${c.pair.altName} vs ${c.pair.baseName} | ${c.duo.code} | ${c.enc.code} | ${s.n}${if (c.unpaired > 0) " (+${c.unpaired} sem par)" else ""} | " +
                "${f(b.turnsMedian, 2)}→${f(a.turnsMedian, 2)} | ${s.dMedianTurns.fmt(2)} | ${s.dMeanTurns.fmt(2)} | ${f(b.defeatPct, 1)}→${f(a.defeatPct, 1)} | ${s.dDefeatPp.fmt(1)} | " +
                "${f(b.hpLossPct, 1)}→${f(a.hpLossPct, 1)} | ${s.dHpLossPp.fmt(1)} | ${f(b.firstUMean, 2)}→${f(a.firstUMean, 2)} (${f(b.uShare, 0)}→${f(a.uShare, 0)}%) | " +
                "${f(b.resonanceShare, 0)}→${f(a.resonanceShare, 0)} | ${f(b.playsBaseMean, 2)} · ${f(a.playsAltMean, 2)} | $flag |")
        }
        sb.appendLine()

        // Jogadas por carta (todas as cartas do deck), para ver o que a troca desloca
        sb.appendLine("### Jogadas por luta de cada carta do deck (cartas novas; BASE → ALT)")
        sb.appendLine()
        val plays = SidegradeParity.playsPerFight(run.rows)
        val playEncs = if (era == Era.PRESENTE) era.encounters.filter { it.role == Role.BOSS || it.role == Role.ELITE }.sortedByDescending { it.role.ordinal }
            else era.encounters
        for (p in run.pairs.filter { it.isNew }) {
            for (duo in run.duos) for (enc in playEncs) {
                val b = plays[listOf(p.id, duo, enc, Arm.BASE)].orEmpty(); val a = plays[listOf(p.id, duo, enc, Arm.ALT)].orEmpty()
                val keys = (b.keys + a.keys).sorted()
                sb.appendLine("- ${p.altName}, ${duo.code}, ${enc.code}: " + keys.joinToString("; ") { k ->
                    "${RulesetCatalogue.cardDefinitionOrNull(CardAbilityId.entries.first { it.code == k })?.namePt ?: k} ${f(b[k] ?: 0.0, 2)}→${f(a[k] ?: 0.0, 2)}"
                })
            }
        }
        sb.appendLine()

        // Métricas novas (B9.8), por par e dupla, somadas nos perfis do critério
        sb.appendLine("## 5 Métricas novas (só relatório; B9.8)")
        sb.appendLine()
        sb.appendLine("Somadas nos ${nCrit} perfis do critério, BASE → ALT. Quedas = heróis Caídos por luta. Sentença: % das marcas que não detonaram no turno (alvo morto antes). Canhão: % das jogadas em Ouro. Alvorada: % das jogadas com Sincronia (o 1º golpe dela num inimigo que o parceiro já acertou no turno, definição da etapa-8-medicao §1, para qualquer herói) e % com um único inimigo vivo no início do turno. Por célula, em `${csvPrefix(era)}metricas${suffix(run)}.csv`.")
        sb.appendLine()
        sb.appendLine("| par | dupla | quedas Rhen/luta B→A | quedas Ilsa/luta B→A | Sentença perdida % (marcas) | Canhão em Ouro % (jogadas) | Alvorada c/ Sincronia % (jogadas) | Alvorada c/ 1 inimigo % |")
        sb.appendLine("|---|---|---|---|---|---|---|---|")
        for (p in run.pairs) for (duo in run.duos) {
            val cs = cells.filter { it.pair == p && it.duo == duo && it.enc.role.inCriteria }
            val b = cs.fold(SidegradeParity.FightExtras()) { acc, c -> acc + c.base.extras }
            val a = cs.fold(SidegradeParity.FightExtras()) { acc, c -> acc + c.alt.extras }
            val nb = cs.sumOf { it.base.n }; val na = cs.sumOf { it.alt.n }
            fun share(x: Int, d: Int) = if (d == 0) "—" else "${f(100.0 * x / d, 1)} ($d)"
            sb.appendLine("| ${p.altName} vs ${p.baseName} | ${duo.code} | ${perFight(b.fallsRhen, nb).ifEmpty { "—" }}→${perFight(a.fallsRhen, na).ifEmpty { "—" }} | " +
                "${perFight(b.fallsIlsa, nb).ifEmpty { "—" }}→${perFight(a.fallsIlsa, na).ifEmpty { "—" }} | ${share(b.sentencaLost, b.sentencaMarks)}→${share(a.sentencaLost, a.sentencaMarks)} | " +
                "${share(b.canhaoGold, b.canhaoPlays)}→${share(a.canhaoGold, a.canhaoPlays)} | ${share(b.alvoradaSync, b.alvoradaPlays)}→${share(a.alvoradaSync, a.alvoradaPlays)} | " +
                "${share(a.alvoradaSingleEnemy, a.alvoradaPlays)} |")
        }
        sb.appendLine()

        // Caso-limite do Presente (Etapa 2); os de Voltéria são da B9.11 (Passo 2), à parte.
        sb.appendLine("## 6 Caso-limite")
        sb.appendLine()
        if (era != Era.PRESENTE) {
            sb.appendLine("Os casos-limite de Voltéria (B9.11) são medidos à parte, num braço próprio fora dos pares, e não nesta rodada.")
        } else if (run.pairs.none { it.alt == CardAbilityId.RUNA_DA_FISSURA }) {
            sb.appendLine("Runa da Fissura Bronze + Impacto do Alvorecer Ouro: não medido nesta rodada (o par da Runa não foi rodado).")
        } else {
            val l = run.limit
            val impactoGold = RulesetCatalogue.cardDefinition(CardAbilityId.IMPACTO_ALVORECER, config).spec(CardRank.GOLD).baseDamage
            val runaBronze: CardRankSpec = RulesetCatalogue.cardDefinition(CardAbilityId.RUNA_DA_FISSURA, config).spec(CardRank.BRONZE)
            val theory = impactoGold * (100 + config.shatterBonusPct) / 100.0
            sb.appendLine("Runa da Fissura Bronze (Estilhaçar) + Impacto do Alvorecer Ouro no mesmo alvo. Números do catálogo: Impacto Ouro `baseDamage` = $impactoGold; Estilhaçar `shatterBonusPct` = ${config.shatterBonusPct}% → teórico $impactoGold × ${f(1 + config.shatterBonusPct / 100.0, 2)} = ${f(theory, 1)} antes de Guarda/Resistências (Runa Bronze: `baseDamage` = ${runaBronze.baseDamage}, `appliesShatter` = ${runaBronze.appliesShatter}).")
            sb.appendLine()
            sb.appendLine("Medido no braço ALT do par da Runa (todas as lutas e tentativas das jornadas, todas as duplas): ${l.turns} turnos; Runa Bronze jogada em ${l.runaBronzeTurns} (${f(100.0 * l.runaBronzeTurns / maxOf(1, l.turns), 2)}%); " +
                "Impacto Ouro jogado em ${l.impactoGoldTurns} (${f(100.0 * l.impactoGoldTurns / maxOf(1, l.turns), 2)}%); **Runa Bronze seguida de Impacto Ouro no mesmo alvo com o Estilhaçar pendente: ${l.comboTurns} turnos (${f(100.0 * l.comboTurns / maxOf(1, l.turns), 3)}%), ${l.comboHits} golpes**. " +
                (if (l.comboHits > 0) "Pico real desses golpes: dano bruto ${l.peakRaw}, recebido ${l.peakReceived}, aplicado (Vida + Guarda) ${l.peakApplied}. " +
                    "Golpes com dano bruto abaixo de ${f(theory, 0)}: ${l.rawHistogram.filterKeys { it < theory }.values.sum()}; igual: ${l.rawHistogram.filterKeys { it.toDouble() == theory }.values.sum()}; acima: ${l.rawHistogram.filterKeys { it > theory }.values.sum()} " +
                    "(o dano bruto do evento já inclui os outros modificadores ativos na luta). Distribuição (dano bruto: golpes): " + l.rawHistogram.entries.joinToString(", ") { "${it.key}: ${it.value}" } + "."
                else "Sem ocorrência, então não há pico medido."))
        }
        sb.appendLine()
        val sfx = suffix(run)
        val pre = csvPrefix(era)
        sb.appendLine("## 7 Arquivos")
        sb.appendLine()
        sb.appendLine("- `${pre}paridade$sfx.csv`: uma linha por célula (par × dupla × perfil) com todas as métricas e ICs (formato de 01/11).")
        sb.appendLine("- `${pre}fights$sfx.csv`: uma linha por luta medida (par, braço, dupla, perfil, seed).")
        sb.appendLine("- `${pre}jogadas$sfx.csv`: jogadas por luta de cada carta, por par, dupla, perfil e braço.")
        sb.appendLine("- `${pre}metricas$sfx.csv`: as métricas novas da Etapa 9 (B9.7, B9.8, B9.10), uma linha por célula.")
        return sb.toString()
    }

    // ------------------------------------------------------------------ P19 (B9.10)

    /** Por seed, nas células do critério de [duo]: (Alvoradas com Sincronia, Alvoradas jogadas) no braço ALT. */
    private fun syncBySeed(run: Run, duo: Duo): Map<Long, Pair<Int, Int>> =
        run.rows.filter { it.arm == Arm.ALT && it.duo == duo && it.enc.role.inCriteria }.groupBy { it.seed }
            .mapValues { (_, l) -> l.sumOf { it.extras.alvoradaSync } to l.sumOf { it.extras.alvoradaPlays } }

    class P19Line(val variant: BotVariant, val c1: Boolean, val c2: Boolean, val c3: Boolean, val full: Verdict, val syncVsI: Map<Duo, SidegradeParity.Ci>) {
        /** (1) e (2) nas células de bot+bot; (3) de nov+nov (o mesmo em todas as configurações). */
        val passesBotCriteria get() = c1 && c2 && c3
    }

    fun p19Lines(p19: SidegradeParity.P19): List<P19Line> {
        val novCells = SidegradeParity.cells(p19.nov)
        val ref = p19.byVariant.getValue(BotVariant.CATALOGUE)
        return p19.byVariant.map { (v, run) ->
            val cells = SidegradeParity.cells(run)
            val full = SidegradeParity.verdicts(novCells + cells).single()
            val bot = SidegradeParity.verdicts(cells.filter { it.duo == Duo.COMP }).single()
            val sync = run.duos.associateWith { d -> SidegradeParity.pairedRatioDiff(syncBySeed(ref, d), syncBySeed(run, d)) }
            P19Line(v, bot.c1, bot.c2, full.c3, full, sync)
        }
    }

    /**
     * PS-3 A (B9.10): a Alvorada passa só se passar em (i) (o veredito completo) e em (ii) ((1) e (2) em bot+bot, (3) de nov+nov). Se o
     * IC95 da diferença pareada de Sincronia (ii) − (i) em bot+bot incluir 0, a (ii) não teve efeito e a (iii) entra no lugar dela; se a
     * (iii) também não tiver efeito, "inconclusivo para a P19". Calculado aqui, a decisão é do autor.
     */
    fun ps3a(lines: List<P19Line>): String {
        val i = lines.first { it.variant == BotVariant.CATALOGUE }
        val ii = lines.first { it.variant == BotVariant.G0H0 }
        val iii = lines.first { it.variant == BotVariant.G0H0M0 }
        fun effect(l: P19Line) = l.syncVsI[Duo.COMP]?.let { !it.includesZero() && !it.lo.isNaN() } ?: false
        val stress = when {
            effect(ii) -> ii
            effect(iii) -> iii
            else -> return "INCONCLUSIVO PARA A P19: nem (ii) nem (iii) mudaram a Sincronia em bot+bot (IC95 inclui 0); vai ao autor. (i) ${ok(i.full.passesAll)}."
        }
        val note = if (stress == ii) "" else " ((ii) sem efeito; usada a (iii))"
        return "${if (i.full.passesAll && stress.passesBotCriteria) "PASSA" else "FALHA"}: (i) ${ok(i.full.passesAll)}; ${stress.variant.code} ${ok(stress.passesBotCriteria)}$note."
    }

    fun writeP19(p19: SidegradeParity.P19) {
        val out = outputDir(p19.settings).apply { mkdirs() }
        val lines = p19Lines(p19)
        val csv = StringBuilder("config,duo,encounter,in_criteria,n_paired,d_median_turns,d_median_lo,d_median_hi,d_defeat_pp,d_defeat_lo,d_defeat_hi,base_defeat_pct,no_power_defeat," +
            "alt_alvorada_plays_per_fight,base_bridge_plays_per_fight,alt_alvorada_sends_per_fight,base_bridge_sends_per_fight," +
            "alt_alvorada_plays,alt_alvorada_sync,alt_alvorada_sync_pct,alt_alvorada_single_enemy_pct,better_beyond_tol,within_tol\n")
        val bridge = RulesetCatalogue.defaultBridgeAbility.code
        val alv = CardAbilityId.ALVORADA_DUPLA.code
        val runs = listOf("nov" to p19.nov) + p19.byVariant.map { (v, r) -> v.code to r }
        for ((code, run) in runs) for (c in SidegradeParity.cells(run)) {
            val a = c.alt.extras; val b = c.base.extras; val s = c.stats
            csv.appendLine(listOf(code, c.duo.code, c.enc.code, c.inCriteria, s.n, f(s.dMedianTurns.est, 3), f(s.dMedianTurns.lo, 3), f(s.dMedianTurns.hi, 3),
                f(s.dDefeatPp.est, 2), f(s.dDefeatPp.lo, 2), f(s.dDefeatPp.hi, 2), f(c.base.defeatPct, 2), c.noPowerForDefeat,
                f(c.alt.playsAltMean, 3), f(c.base.playsBaseMean, 3), perFight(a.sends[alv] ?: 0, c.alt.n), perFight(b.sends[bridge] ?: 0, c.base.n),
                a.alvoradaPlays, a.alvoradaSync, pct(a.alvoradaSync, a.alvoradaPlays), pct(a.alvoradaSingleEnemy, a.alvoradaPlays),
                c.betterBeyondTolerance, c.withinTolerance).joinToString(","))
        }
        val sfx = p19.settings.chronicleTag?.let { "-cronica-$it" } ?: ""
        File(out, "alvorada-p19$sfx.csv").writeText(csv.toString())
        val md = StringBuilder("# P19 — Alvorada Dupla × Ponte Flamejante nas configurações do bot (B9.10)\n\n")
        md.appendLine("Gerado em ${LocalDate.now()} por `SidegradeParityHarness` (`${SidegradeParity.ENV_P19}=1`). Simulação, não partida com pessoas. " +
            "Jornadas de Voltéria sem Provas, Crônica ${p19.settings.chronicleTag?.let { "`$it`" } ?: "vazia"}; as configurações saem pareadas (o mesmo rótulo de seeds). " +
            "(ii) é um bot sem valor PRÓPRIO para o foco e a Sincronia: ainda concentra golpes quando (a) e (b) mandam e na chave de desempate do quase-empate; não é \"um bot que espalha golpes\".")
        md.appendLine()
        md.appendLine("| config | (1) bot+bot | (2) bot+bot | (3) nov+nov | veredito completo (nov+nov e bot+bot) | Δ Sincronia vs (i), bot+bot, pp [IC95] | Δ Sincronia vs (i), nov+bot (R / I) |")
        md.appendLine("|---|---|---|---|---|---|---|")
        for (l in lines) {
            fun ci(d: Duo) = l.syncVsI[d]?.fmt(1) ?: "—"
            md.appendLine("| ${l.variant.labelPt} | ${ok(l.c1)} | ${ok(l.c2)} | ${ok(l.c3)} | ${ok(l.full.passesAll)} — ${l.full.c2Why} | ${ci(Duo.COMP)} | ${ci(Duo.NOV_BOT)} / ${ci(Duo.BOT_NOV)} |")
        }
        md.appendLine()
        md.appendLine("**PS-3 A (calculado):** ${ps3a(lines)}")
        md.appendLine()
        md.appendLine("Tempos: nov+nov ${p19.nov.millis / 1000} s; " + p19.byVariant.entries.joinToString("; ") { "${it.key.code} ${it.value.millis / 1000} s" } + ". Por célula: `alvorada-p19$sfx.csv`.")
        File(out, "alvorada-p19$sfx.md").writeText(md.toString())
        println(md)
    }
}
