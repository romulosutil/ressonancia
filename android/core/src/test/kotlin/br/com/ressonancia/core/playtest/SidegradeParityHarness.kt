package br.com.ressonancia.core.playtest

import br.com.ressonancia.core.bot.BotPolicyId
import br.com.ressonancia.core.chronicle.Chronicle
import br.com.ressonancia.core.content.CardDefinition
import br.com.ressonancia.core.content.CardRankSpec
import br.com.ressonancia.core.content.CollectionCatalogue
import br.com.ressonancia.core.content.DeckSelection
import br.com.ressonancia.core.content.EraCatalogue
import br.com.ressonancia.core.content.JourneyBalance
import br.com.ressonancia.core.content.JourneyCatalogue
import br.com.ressonancia.core.content.JourneyDefinition
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.model.*
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File
import java.util.Random
import java.util.concurrent.Callable
import java.util.concurrent.Executors

/**
 * Paridade de sidegrade (docs/cartas-mundos-0.6.md §7.1): Etapa 2 (o Presente) e Etapa 9 (Voltéria, B9.1–B9.10).
 *
 * Opt-in: só roda com SIDEGRADE_PARITY=1 (sem a variável o teste é ignorado). A era vem de `SIDEGRADE_ERA` (`presente`, o padrão, ou
 * `futuro_volteria`). Grava em `<raiz>/entregas/evidencias-0.6.0/etapa-9-medicao/` (Voltéria) ou `.../etapa-9-medicao/presente-<bot>/`
 * (a regressão do Presente), resolvido pela raiz do projeto (a pasta com AGENTS.md); NUNCA na pasta de 01/11 (regra de ouro 5).
 * O teste só falha por erro de execução: violação de invariante da jornada, braços BASE diferentes entre pares, empréstimo em algum braço
 * ou perfil de bot sem política declarada. O veredito dos critérios é calculado e escrito, nunca afirmado.
 *
 * Variáveis (todas opcionais): `SIDEGRADE_ERA`; `SIDEGRADE_SEEDS_NOV`, `SIDEGRADE_SEEDS_COMP`, `SIDEGRADE_SEEDS_SOLO` (jornadas por braço
 * de nov+nov, bot+bot e de cada orientação de nov+bot), `SIDEGRADE_SEED_START`; `SIDEGRADE_DUOS` (ex.: `nov+nov,bot+bot`);
 * `SIDEGRADE_PAIRS` (códigos das cartas C); `SIDEGRADE_BOT_POLICY` (diagnóstico); `SIDEGRADE_ADJUST` (ajustes à parte, B9.12);
 * `SIDEGRADE_P19=1` (o par da Alvorada nas 4 configurações do bot, B9.10); `SIDEGRADE_BOT_VARIANT` (`i`…`iv`: uma configuração da P19 numa
 * rodada comum, para os ajustes da Alvorada em (ii), B9.12); `SIDEGRADE_CHRONICLE` (uma Crônica de
 * `volteriaGoldenChronicles()`, sensibilidade B9.6); `SIDEGRADE_THREADS`; `SIDEGRADE_OUT` (pasta relativa à raiz).
 *
 * Método (tudo pelo caminho real da jornada, [JourneyPlaytestHarness.runJourney] + [CoopPlaytestHarness.fight]):
 * - Jornadas completas da era no ruleset 5.0-J.2, sem Provas, rotas/bênçãos sorteadas pela seed; cada luta montada pelo JourneyDirector
 *   no ato e nível certos (modifiers da era, Vida por nível, Carga de abertura do chefe, Vida que passa de uma luta para a outra).
 * - Os perfis de encontro são lutas da jornada da era, na 1ª tentativa, quando a rota passa por elas ([Encounter]).
 * - Pares da era derivados do catálogo ([pairs]): BASE = decks-base com a Ponte Flamejante; ALT = só C no lugar de A no deck do dono
 *   (Ponte: a mesma nos dois decks). A mesma coleção em todos os braços ([ownedFor]) e o mesmo rótulo de cenário: as mesmas seeds de
 *   jornada, de luta e de bot nos dois braços.
 */
class SidegradeParityHarness {
    @Test
    fun sidegradeParity() {
        assumeTrue("paridade de sidegrade é opt-in: defina ${SidegradeParity.ENV}=1", System.getenv(SidegradeParity.ENV) == "1")
        val settings = SidegradeParity.Settings.fromEnv()
        val problems = mutableListOf<String>()
        when {
            System.getenv(SidegradeParity.ENV_P19) == "1" -> {
                val p19 = SidegradeParity.runP19(settings)
                SidegradeParityEvidence.writeP19(p19)
                p19.allRuns().forEach { problems += SidegradeParity.executionProblems(it) }
            }
            settings.adjustments.isEmpty() -> {
                val run = SidegradeParity.run(settings)
                SidegradeParityEvidence.writeEvidence(run)
                problems += SidegradeParity.executionProblems(run)
            }
            else -> for (a in settings.adjustments) {
                val run = SidegradeParity.run(settings, a)
                SidegradeParityEvidence.writeEvidence(run)
                problems += SidegradeParity.executionProblems(run)
            }
        }
        check(problems.isEmpty()) { "paridade com erro de execução (evidência gravada para inspeção):\n" + problems.joinToString("\n") }
    }
}

object SidegradeParity {
    const val ENV = "SIDEGRADE_PARITY"
    /**
     * Ajustes rodados À PARTE, sem gravar no catálogo: "<carta>:<rank>:<campo>=<valor>", vários separados por ';'
     * (ex.: runa_da_fissura:SILVER:baseDamage=0;ponte_de_geada:GOLD:baseDamage=20). Cada um gera os seus arquivos "-ajuste-...".
     * Um ajuste de dois números da mesma carta junta os dois com '+'. Campos: os de [CardSpecFields] (booleanos como 0/1).
     */
    const val ENV_ADJUST = "SIDEGRADE_ADJUST"
    const val ENV_P19 = "SIDEGRADE_P19"

    // Critérios B da §7.1 (os números estão aqui, uma vez).
    const val TOL_TURNS = 0.5
    const val TOL_DEFEAT_PP = 3.0
    const val BOSS_DEFEAT_LIMIT_PP = 5.0
    const val BOOTSTRAP_SEED = 20261101L
    const val BOOTSTRAP_RESAMPLES = 2000
    /** B9.7 (regra da Etapa 8): célula cuja derrota no braço BASE é menor que isto (%) fica "sem poder de medida" para derrota. */
    const val NO_POWER_BASE_DEFEAT_PCT = 2.0

    val config: RulesetConfig get() = RulesetCatalogue.rulesetJ2

    // ------------------------------------------------------------------ era, perfis, duplas (B9.1, B9.2, B9.4, B9.5)

    /** B9.1: a era fixa a jornada, os perfis, os pares, a política competente padrão e as saídas. */
    enum class Era(val eraId: String, val code: String, val labelPt: String) {
        PRESENTE(EraCatalogue.PRESENTE, "presente", "Presente"),
        VOLTERIA(EraCatalogue.FUTURO_VOLTERIA, "volteria", "Voltéria"),
        TECNICAS_J4("tecnicas_j4", "tecnicas-j4", "Técnicas (5.0-J.4)");

        val ruleset: RulesetConfig get() = if (this == TECNICAS_J4) RulesetCatalogue.rulesetJ4 else config
        val definition: JourneyDefinition get() = if (this == VOLTERIA) JourneyCatalogue.volteria else JourneyCatalogue.world1
        val encounters: List<Encounter> get() = Encounter.entries.filter { it.era == this }
        /** B9.4 (PB-6 em A): o Presente com o bridge-7, Voltéria e Técnicas (5.0-J.4) com o bridge-8. */
        val defaultPolicy: BotPolicyId get() = if (this == PRESENTE) BotPolicyId.BRIDGE_7 else BotPolicyId.UTILITY_8
        /** B9.5: o Presente com as duas duplas de 01/11 (a regressão); Voltéria e Técnicas (5.0-J.4) com as duas da §7.1 e as duas orientações de nov+bot. */
        val defaultDuos: List<Duo> get() = if (this == PRESENTE) listOf(Duo.NOV, Duo.COMP) else Duo.entries.toList()
        /** B9.7: o Presente com 1.000 + 1.000 (01/11); Voltéria com 2.200 e Técnicas (5.0-J.4) com 2.400 para cada célula de rota passar de 1.000 (~50% das rotas). */
        val defaultSeeds: Int get() = when (this) {
            PRESENTE -> 1000
            VOLTERIA -> 2200
            TECNICAS_J4 -> 2400
        }
        val boss: Encounter get() = encounters.first { it.role == Role.BOSS }

        companion object {
            fun parse(text: String?): Era = when (text?.trim()?.lowercase()) {
                null, "", "presente" -> PRESENTE
                "futuro_volteria", "volteria" -> VOLTERIA
                "tecnicas_j4", "tecnicas-j4", "j4" -> TECNICAS_J4
                else -> error("SIDEGRADE_ERA desconhecida: $text (presente | futuro_volteria | tecnicas_j4)")
            }
        }
    }

    /** O papel do perfil na §7.1: os 4 dos critérios e o 5º perfil "só relatório" (B9.2, o mercado de Voltéria). */
    enum class Role(val inCriteria: Boolean) { HIGH_GUARD(true), PACK(true), ELITE(true), BOSS(true), EXTRA(false) }

    /**
     * Perfis de encontro por era (lutas que existem na jornada, 1ª tentativa). Os códigos do Presente e a ordem são os de 01/11: a
     * regressão sai byte a byte igual.
     */
    enum class Encounter(val era: Era, val role: Role, val code: String, val labelPt: String, val combatKey: String, val act: Int) {
        HIGH_GUARD(Era.PRESENTE, Role.HIGH_GUARD, "guarda_alta", "Guarda alta: Sentinela da Lasca + Eco-Lobo (ato 1, rastros)", "rastros", 1),
        PACK(Era.PRESENTE, Role.PACK, "matilha", "Matilha de 3 Eco-Lobos (ato 2, caravana)", "caravana", 2),
        ELITE(Era.PRESENTE, Role.ELITE, "elite", "Elite: Sentinela Ancestral + Eco-Lobo (ato 4)", "sentinela", 4),
        BOSS(Era.PRESENTE, Role.BOSS, "chefe", "Chefe com Carga: Kael (ato 5)", "kael", 5),
        V_HIGH_GUARD(Era.VOLTERIA, Role.HIGH_GUARD, "guarda_alta", "Guarda alta: Segurança Cromado + Drone de Varredura (ato 1, sinal)", "sinal", 1),
        V_PACK(Era.VOLTERIA, Role.PACK, "matilha", "Matilha de 3 Drones de Varredura (ato 2, bonde)", "bonde", 2),
        V_ELITE(Era.VOLTERIA, Role.ELITE, "elite", "Elite: Executor Cromo + Drone de Varredura (ato 4)", "executor", 4),
        V_BOSS(Era.VOLTERIA, Role.BOSS, "chefe", "Chefe com Carga: Aurora Perpétua (ato 5)", "aurora", 5),
        V_MARKET(Era.VOLTERIA, Role.EXTRA, "mercado", "2 Drones de Varredura (ato 1, mercado; 5º perfil, só relatório)", "mercado", 1),
        J4_HIGH_GUARD(Era.TECNICAS_J4, Role.HIGH_GUARD, "guarda_alta", "Guarda alta: Sentinela da Lasca + Eco-Lobo (ato 1, rastros)", "rastros", 1),
        J4_PACK(Era.TECNICAS_J4, Role.PACK, "matilha", "Matilha de 3 Eco-Lobos (ato 2, caravana)", "caravana", 2),
        J4_ELITE(Era.TECNICAS_J4, Role.ELITE, "elite", "Elite: Sentinela Ancestral + Eco-Lobo (ato 4)", "sentinela", 4),
        J4_BOSS(Era.TECNICAS_J4, Role.BOSS, "chefe", "Chefe com Carga: Kael (ato 5)", "kael", 5)
    }

    /**
     * Duplas (B9.5). As duas primeiras são as da §7.1 e entram no veredito; `nov+bot` (o `Scenario` solo com `forcedHumanHero`, como na
     * Etapa 8) é medido e relatado, fora do veredito oficial (PS-2 A). A ordem das duas primeiras é a de 01/11.
     */
    enum class Duo(val code: String, val inVerdict: Boolean, val humanHero: HeroId?) {
        NOV("nov+nov", true, null),
        COMP("bot+bot", true, null),
        NOV_BOT("nov(R)+bot(I)", false, HeroId.RHEN),
        BOT_NOV("bot(R)+nov(I)", false, HeroId.ILSA);

        val usesBot: Boolean get() = this != NOV
        val mode: GameMode get() = if (humanHero != null) GameMode.SOLO_BOT else GameMode.LOCAL_DUO

        companion object {
            fun parse(text: String): Duo = when (text.trim().lowercase()) {
                "nov+nov", "nov" -> NOV
                "bot+bot", "bot", "comp" -> COMP
                "nov(r)+bot(i)", "novbot" -> NOV_BOT
                "bot(r)+nov(i)", "botnov" -> BOT_NOV
                else -> error("dupla desconhecida: $text")
            }
        }
    }

    /**
     * B9.10 (P19): a configuração do bot nas duplas com bot. (i) o catálogo de produção; (ii) (g) = (h) = 0; (iii) (g) = (h) = 0 e margem
     * de histerese 0 (diagnóstico); (iv) o bridge-7 (referência). Os perfis (ii)–(iv) só existem em `src/test`.
     */
    enum class BotVariant(val code: String, val labelPt: String, val profile: Profile) {
        CATALOGUE("i", "(i) catálogo de produção (`catalogo-2`)", Profile.BOT_UTILITY),
        G0H0("ii", "(ii) (g) = (h) = 0", Profile.BOT_UTILITY_G0H0),
        G0H0M0("iii", "(iii) (g) = (h) = 0 e margem de histerese 0 (diagnóstico)", Profile.BOT_UTILITY_G0H0M0),
        BRIDGE7("iv", "(iv) bridge-7 (referência)", Profile.BOT)
    }

    data class Settings(
        val era: Era = Era.PRESENTE,
        val seedsNov: Int = era.defaultSeeds,
        val seedsComp: Int = era.defaultSeeds,
        /** Jornadas por braço de cada orientação de nov+bot. */
        val seedsSolo: Int = seedsComp,
        val seedStart: Long = 1L,
        val threads: Int = Runtime.getRuntime().availableProcessors(),
        /** Ajustes rodados à parte (cada um numa rodada própria, só com o par da carta); vazio = a rodada principal. */
        val adjustments: List<Adjustment> = emptyList(),
        /** B9.4: política da dupla competente. Padrão: a da era (PB-6 A). `SIDEGRADE_BOT_POLICY` força outra (diagnóstico). */
        val competentPolicy: BotPolicyId = era.defaultPolicy,
        /** B9.10: uma configuração do bot da P19 no lugar da política (null = [competentPolicy]). */
        val botVariant: BotVariant? = null,
        val duos: List<Duo> = era.defaultDuos,
        /** Só estes pares (pelas cartas C); null = todos os da era. Para rodadas reduzidas e a P19. */
        val pairFilter: Set<CardAbilityId>? = null,
        /** B9.6: a Crônica da jornada (tag de `volteriaGoldenChronicles()`); null = vazia. */
        val chronicleTag: String? = null,
        /** Pasta de saída relativa à raiz; null = a da era ([SidegradeParityEvidence.outputDir]). */
        val outDir: String? = null,
        /** 5.0-J.5: outro ruleset nas mesmas jornadas e pares da era (só por código, [DuoBreakMeasurementHarness]); null = o da era. */
        val rulesetOverride: RulesetConfig? = null,
        /** 5.0-J.5 (só por código): números da Quebra em Dupla trocados em cada luta, nos dois braços ([LevelTuning]); null = os do ruleset. */
        val fightSetup: ((CombatState, RulesetConfig) -> Pair<CombatState, RulesetConfig>)? = null
    ) {
        val ruleset: RulesetConfig get() = rulesetOverride ?: era.ruleset

        /** O perfil do bot nas duplas com bot: a variante da P19 ou o da política. */
        val botProfile: Profile get() = botVariant?.profile ?: if (competentPolicy == BotPolicyId.UTILITY_8) Profile.BOT_UTILITY else Profile.BOT

        /** O par de perfis (Rhen, Ilsa) de [duo] nesta rodada. */
        fun pairOf(duo: Duo): Pair<Profile, Profile> = when (duo) {
            Duo.NOV -> Profile.NOVATO to Profile.NOVATO
            Duo.COMP -> botProfile to botProfile
            Duo.NOV_BOT -> Profile.NOVATO to botProfile
            Duo.BOT_NOV -> botProfile to Profile.NOVATO
        }

        fun seedsFor(duo: Duo): Int = when (duo) {
            Duo.NOV -> seedsNov
            Duo.COMP -> seedsComp
            Duo.NOV_BOT, Duo.BOT_NOV -> seedsSolo
        }

        /**
         * O rótulo que semeia a jornada. Presente: nulo (o rótulo do cenário, como em 01/11, para a regressão sair byte a byte igual).
         * Voltéria: fixo por dupla, sem o código do perfil, para as configurações do bot da P19 saírem pareadas entre si (B9.10).
         */
        fun seedLabelFor(duo: Duo): String? = if (era == Era.PRESENTE) null else "etapa9/${era.code}/${duo.code}"

        val chronicle: Chronicle get() = chronicleTag?.let { tag ->
            br.com.ressonancia.core.bot.utility.volteriaGoldenChronicles().firstOrNull { it.first == tag }?.second
                ?: error("Crônica desconhecida: $tag (${br.com.ressonancia.core.bot.utility.volteriaGoldenChronicles().joinToString { it.first }})")
        } ?: Chronicle()

        companion object {
            fun fromEnv(env: (String) -> String? = System::getenv): Settings {
                val era = Era.parse(env("SIDEGRADE_ERA"))
                fun int(name: String, def: Int) = env(name)?.toIntOrNull() ?: def
                val comp = int("SIDEGRADE_SEEDS_COMP", era.defaultSeeds)
                return Settings(
                    era = era,
                    seedsNov = int("SIDEGRADE_SEEDS_NOV", era.defaultSeeds),
                    seedsComp = comp,
                    seedsSolo = int("SIDEGRADE_SEEDS_SOLO", comp),
                    seedStart = env("SIDEGRADE_SEED_START")?.toLongOrNull() ?: 1L,
                    threads = int("SIDEGRADE_THREADS", Runtime.getRuntime().availableProcessors()),
                    adjustments = env(ENV_ADJUST).orEmpty().split(';').map { it.trim() }.filter { it.isNotEmpty() }.map { Adjustment.parse(it) },
                    competentPolicy = BotPolicyId.fromVersion(env("SIDEGRADE_BOT_POLICY")) ?: era.defaultPolicy,
                    duos = env("SIDEGRADE_DUOS")?.takeIf { it.isNotBlank() }?.split(',')?.map { Duo.parse(it) }?.distinct()
                        ?.sortedBy { it.ordinal } ?: era.defaultDuos,
                    pairFilter = env("SIDEGRADE_PAIRS")?.takeIf { it.isNotBlank() }?.split(',')
                        ?.map { c -> CardAbilityId.entries.first { it.code == c.trim() } }?.toSet(),
                    chronicleTag = env("SIDEGRADE_CHRONICLE")?.takeIf { it.isNotBlank() },
                    botVariant = env("SIDEGRADE_BOT_VARIANT")?.takeIf { it.isNotBlank() }?.let { c -> BotVariant.entries.first { it.code == c.trim() } },
                    outDir = env("SIDEGRADE_OUT")?.takeIf { it.isNotBlank() }
                )
            }
        }
    }

    // ------------------------------------------------------------------ ajustes à parte (B9.12)

    /** Um número de um rank de uma carta, trocado só na simulação ([JourneyPlaytestHarness.runJourney] `fightConfig`). */
    data class Change(val card: CardAbilityId, val rank: CardRank, val field: String, val value: Int) {
        init { CardSpecFields.of(field) }
        val label get() = "${card.code}-${rank.name.lowercase()}-$field-$value"
        val text get() = "${card.code}:${rank}:$field=$value"
        fun apply(cfg: RulesetConfig): RulesetConfig {
            val def: CardDefinition = RulesetCatalogue.cardDefinition(card, cfg)
            val changed: CardRankSpec = CardSpecFields.of(field).set(def.spec(rank), value)
            return cfg.copy(cardOverrides = cfg.cardOverrides + (card to def.copy(ranks = def.ranks + (rank to changed))))
        }
        /** O valor do catálogo no ruleset [cfg], nunca o do config ajustado. */
        fun originalValue(cfg: RulesetConfig = config): Int = CardSpecFields.of(field).get(RulesetCatalogue.cardDefinition(card, cfg).spec(rank))
        companion object {
            fun parse(text: String): Change {
                val (card, rank, assign) = text.split(':').also { require(it.size == 3) { "ajuste inválido: $text" } }
                val (field, value) = assign.split('=')
                return Change(CardAbilityId.entries.first { it.code == card }, CardRank.valueOf(rank.uppercase()), field, value.toInt())
            }
        }
    }

    /** Um ajuste rodado à parte: uma ou mais [Change] da MESMA carta ("a+b" na variável). O mínimo pedido é uma só. */
    data class Adjustment(val changes: List<Change>) {
        init { require(changes.isNotEmpty() && changes.map { it.card }.distinct().size == 1) { "um ajuste mexe numa carta só" } }
        val card get() = changes.first().card
        val label get() = changes.joinToString("+") { it.label }
        val text get() = changes.joinToString("+") { it.text }
        fun apply(cfg: RulesetConfig): RulesetConfig = changes.fold(cfg) { c, ch -> ch.apply(c) }
        fun describePt(cfg: RulesetConfig = config) = changes.joinToString("; ") { "${it.rank} `${it.field}` ${it.originalValue(cfg)} → ${it.value}" }
        companion object {
            fun parse(text: String) = Adjustment(text.split('+').map { Change.parse(it.trim()) })
        }
    }

    // ------------------------------------------------------------------ pares e coleção (B9.3)

    enum class Arm { BASE, ALT }

    data class CardPair(val alt: CardAbilityId, val base: CardAbilityId, val owner: HeroId?, val isNew: Boolean, val onSale: Boolean) {
        val id get() = "${alt.code}_vs_${base.code}"
        val altName get() = RulesetCatalogue.cardDefinitionOrNull(alt)!!.namePt
        val baseName get() = RulesetCatalogue.cardDefinitionOrNull(base)!!.namePt
    }

    /**
     * B9.3: os pares da era, derivados do catálogo: toda carta com `alternativeTo` cuja `eraId` é a da era (ou as 18 técnicas do 5.0-J.4),
     * que existe na jornada local. Ordem: a de [CardAbilityId].
     */
    fun pairs(era: Era): List<CardPair> = CardAbilityId.entries.mapNotNull { id ->
        if (era == Era.TECNICAS_J4) {
            if (id !in RulesetCatalogue.j4TechniqueAbilities) return@mapNotNull null
            val def = RulesetCatalogue.cardDefinition(id, era.ruleset)
            val base = def.alternativeTo ?: return@mapNotNull null
            return@mapNotNull CardPair(id, base, CollectionCatalogue.ownerOf(id), isNew = true, onSale = id in era.ruleset.collectibleAbilities)
        }
        val def = RulesetCatalogue.cardDefinitionOrNull(id) ?: return@mapNotNull null
        val base = def.alternativeTo ?: return@mapNotNull null
        if (def.eraId != era.eraId) return@mapNotNull null
        val isNew = id !in RulesetCatalogue.rulesetJ1.collectibleAbilities
        val onSale = id in config.collectibleAbilities
        if (!isNew && !onSale) return@mapNotNull null
        CardPair(id, base, CollectionCatalogue.ownerOf(id), isNew, onSale)
    }

    /**
     * B9.3 (Revisão GD 04/11), coleção por era: Presente = base + as C do Presente; Voltéria = base + Presente + Voltéria;
     * Técnicas (5.0-J.4) = kit base J.4 + alternativas do Presente + as 18 técnicas. Com tudo desbloqueado não há empréstimo.
     */
    fun collectionPairs(era: Era): List<CardPair> = when (era) {
        Era.PRESENTE -> pairs(Era.PRESENTE)
        Era.VOLTERIA -> pairs(Era.PRESENTE) + pairs(Era.VOLTERIA)
        Era.TECNICAS_J4 -> pairs(Era.PRESENTE) + pairs(Era.TECNICAS_J4)
    }

    private fun deckFor(pair: CardPair, arm: Arm, era: Era): DeckSelection {
        val abilities = HeroId.entries.associateWith { h ->
            val base = CollectionCatalogue.baseAbilities(h, era.ruleset)
            if (arm == Arm.ALT && pair.owner == h) base.map { if (it == pair.base) pair.alt else it } else base
        }
        val bridge = if (arm == Arm.ALT && pair.owner == null) pair.alt else RulesetCatalogue.defaultBridgeAbility
        return DeckSelection(abilities, bridge)
    }

    /** A mesma coleção em TODOS os braços de todos os pares: base + as cartas C dadas (a Ponte nos dois heróis). */
    fun ownedFor(all: List<CardPair>, cfg: RulesetConfig = config): Map<HeroId, Set<CardAbilityId>> = HeroId.entries.associateWith { h ->
        CollectionCatalogue.baseAbilities(h, cfg).toSet() + all.filter { it.owner == h || it.owner == null }.map { it.alt }
    }

    // ------------------------------------------------------------------ medição

    /** Uma luta (1ª tentativa) de um perfil, num braço. */
    data class FightRow(
        val pair: String, val arm: Arm, val duo: Duo, val enc: Encounter, val seed: Long,
        val turns: Int, val defeat: Boolean, val hpLoss: Int, val hpLossPct: Double, val arrivalPct: Double,
        val firstU: Int?, val resonance: Boolean, val resDmg: Int, val playsAlt: Int, val playsBase: Int, val kaelCharge: Int,
        /** Jogadas (ActionExecuted PLAY) de cada carta na luta, por código. */
        val played: Map<String, Int> = emptyMap(),
        /** Etapa 9 (B9.8, só relatório): os números lidos dos eventos da luta. */
        val extras: FightExtras = FightExtras()
    )

    /**
     * B9.8 e B9.10 (só relatório), lidos dos eventos do motor (nada calculado aqui): quedas por herói; marcas da Sentença e as perdidas
     * (não detonaram no turno, definição da etapa-8-medicao §1); Canhão jogado e em Ouro; Alvorada jogada, com Sincronia (o 1º golpe dela
     * acerta um inimigo que o parceiro já acertou no turno, sem reação nem Ressonância: a definição da etapa-8-medicao §1, aqui para
     * QUALQUER herói, também o novato) e com um único inimigo vivo no início do turno; envios de Ponte por carta.
     */
    data class FightExtras(
        val fallsRhen: Int = 0, val fallsIlsa: Int = 0,
        val sentencaMarks: Int = 0, val sentencaLost: Int = 0,
        val canhaoPlays: Int = 0, val canhaoGold: Int = 0,
        val alvoradaPlays: Int = 0, val alvoradaSync: Int = 0, val alvoradaSingleEnemy: Int = 0,
        val sends: Map<String, Int> = emptyMap(),
        /** B9.5: ações recusadas pelo motor (ActionFailed) por carta (a da mão no início do turno; "?" se não estava lá). */
        val failed: Map<String, Int> = emptyMap()
    ) {
        operator fun plus(o: FightExtras) = FightExtras(
            fallsRhen + o.fallsRhen, fallsIlsa + o.fallsIlsa, sentencaMarks + o.sentencaMarks, sentencaLost + o.sentencaLost,
            canhaoPlays + o.canhaoPlays, canhaoGold + o.canhaoGold, alvoradaPlays + o.alvoradaPlays, alvoradaSync + o.alvoradaSync,
            alvoradaSingleEnemy + o.alvoradaSingleEnemy, merge(sends, o.sends), merge(failed, o.failed)
        )

        companion object {
            private fun merge(a: Map<String, Int>, b: Map<String, Int>): Map<String, Int> =
                if (b.isEmpty()) a else if (a.isEmpty()) b else (a.keys + b.keys).toSortedSet().associateWith { (a[it] ?: 0) + (b[it] ?: 0) }

            /** Lê um turno resolvido: [before] (estado no início do turno) e os eventos, em ordem. */
            fun ofTurn(before: CombatState, ev: List<CombatDomainEvent>): FightExtras {
                var fr = 0; var fi = 0; var cp = 0; var cg = 0; var ap = 0; var asy = 0; var a1 = 0
                val sends = sortedMapOf<String, Int>()
                val failed = sortedMapOf<String, Int>()
                val singleEnemy = before.enemies.count { it.isAlive } == 1
                for ((i, e) in ev.withIndex()) when (e) {
                    is CombatDomainEvent.HeroFallen -> if (e.heroId == HeroId.RHEN) fr++ else fi++
                    is CombatDomainEvent.ActionFailed -> {
                        val card = e.originPhysicalCardId?.let { id -> before.hero(e.heroId).hand.firstOrNull { it.containsPhysicalId(id) }?.abilityId?.code }
                        failed.merge(card ?: "?", 1, Int::plus)
                    }
                    is CombatDomainEvent.ActionExecuted -> {
                        if (e.verb == ActionVerb.BRIDGE && e.abilityId != null) sends.merge(e.abilityId.code, 1, Int::plus)
                        if (e.verb == ActionVerb.PLAY && e.abilityId == CardAbilityId.CANHAO_DE_FORJA) {
                            cp++; if (e.resolvedRank == CardRank.GOLD) cg++
                        }
                        if (e.verb == ActionVerb.PLAY && e.abilityId == CardAbilityId.ALVORADA_DUPLA) {
                            ap++
                            if (singleEnemy) a1++
                            val later = ev.subList(i + 1, ev.size)
                            val hit = later.takeWhile { it !is CombatDomainEvent.ActionExecuted }
                                .firstOrNull { it is CombatDomainEvent.DamageDealtToEnemy && it.sourceHeroId == e.heroId } as CombatDomainEvent.DamageDealtToEnemy?
                            val partner = e.heroId.partner()
                            if (hit != null && ev.subList(0, i).any {
                                    it is CombatDomainEvent.DamageDealtToEnemy && it.sourceHeroId == partner && !it.isReaction && !it.isResonance &&
                                        it.targetEnemyId == hit.targetEnemyId
                                }) asy++
                        }
                    }
                    else -> Unit
                }
                val detonated = ev.filterIsInstance<CombatDomainEvent.DelayedStrikeDetonated>().map { it.effectId }.toSet()
                val marks = ev.filterIsInstance<CombatDomainEvent.DelayedStrikeMarked>()
                return FightExtras(fr, fi, marks.size, marks.count { it.effectId !in detonated }, cp, cg, ap, asy, a1, sends, failed)
            }
        }
    }

    /** Caso-limite Runa Bronze (Estilhaçar) + Impacto do Alvorecer Ouro no mesmo alvo, no mesmo turno (Presente, Etapa 2). */
    class LimitCase {
        var turns = 0L; var runaBronzeTurns = 0L; var impactoGoldTurns = 0L; var comboTurns = 0L; var comboHits = 0L
        var peakRaw = 0; var peakReceived = 0; var peakApplied = 0
        /** Golpes do combo por dano bruto (para comparar com o teórico do catálogo). */
        val rawHistogram = sortedMapOf<Int, Long>()
        fun merge(o: LimitCase) {
            o.rawHistogram.forEach { (k, v) -> rawHistogram.merge(k, v, Long::plus) }
            turns += o.turns; runaBronzeTurns += o.runaBronzeTurns; impactoGoldTurns += o.impactoGoldTurns; comboTurns += o.comboTurns
            comboHits += o.comboHits; peakRaw = maxOf(peakRaw, o.peakRaw); peakReceived = maxOf(peakReceived, o.peakReceived); peakApplied = maxOf(peakApplied, o.peakApplied)
        }

        /** Lê só os eventos do turno, em ordem: Estilhaçar posto pela Runa Bronze e o golpe do Impacto Ouro que vem depois no mesmo alvo. */
        fun observe(events: List<CombatDomainEvent>) {
            turns++
            val pending = mutableSetOf<String>()
            var lastPlay: CombatDomainEvent.ActionExecuted? = null
            var awaitingRunaShatter = false
            var awaitingFirstHit = false
            var sawRuna = false; var sawImpacto = false; var combo = false
            for (e in events) when (e) {
                is CombatDomainEvent.ActionExecuted -> {
                    lastPlay = e.takeIf { it.verb == ActionVerb.PLAY }
                    awaitingRunaShatter = e.verb == ActionVerb.PLAY && e.abilityId == CardAbilityId.RUNA_DA_FISSURA && e.resolvedRank == CardRank.BRONZE
                    if (awaitingRunaShatter) sawRuna = true
                    awaitingFirstHit = e.verb == ActionVerb.PLAY
                    if (e.verb == ActionVerb.PLAY && e.abilityId == CardAbilityId.IMPACTO_ALVORECER && e.resolvedRank == CardRank.GOLD) sawImpacto = true
                }
                is CombatDomainEvent.StatusAppliedToEnemy -> if (awaitingRunaShatter && e.statusNamePt == "Estilhaçar") {
                    pending += e.enemyId; awaitingRunaShatter = false
                }
                is CombatDomainEvent.DamageDealtToEnemy -> if (!e.isResonance && !e.isReaction && awaitingFirstHit) {
                    awaitingFirstHit = false
                    val play = lastPlay
                    val isImpactoGold = play?.abilityId == CardAbilityId.IMPACTO_ALVORECER && play.resolvedRank == CardRank.GOLD
                    if (isImpactoGold && e.targetEnemyId in pending) {
                        combo = true; comboHits++
                        rawHistogram.merge(e.rawDamage, 1L, Long::plus)
                        peakRaw = maxOf(peakRaw, e.rawDamage); peakReceived = maxOf(peakReceived, e.receivedDamage)
                        peakApplied = maxOf(peakApplied, e.hpLost + e.absorbedByGuard)
                    }
                    // O Estilhaçar vale para a próxima carta de Ataque usada no alvo: qualquer Ataque que acerta o alvo o consome.
                    val playType = play?.abilityId?.let { RulesetCatalogue.cardDefinitionOrNull(it)?.cardType }
                    if (playType == CardType.ATTACK) pending -= e.targetEnemyId
                }
                else -> Unit
            }
            if (sawRuna) runaBronzeTurns++
            if (sawImpacto) impactoGoldTurns++
            if (combo) comboTurns++
        }
    }

    class ArmResult(val rows: List<FightRow>, val limit: LimitCase, val violations: List<String>, val journeys: Int, val loans: List<String>)

    class Run(
        val settings: Settings,
        val adjustment: Adjustment?,
        val pairs: List<CardPair>,
        val rows: List<FightRow>,
        val limit: LimitCase,
        val violations: List<String>,
        val journeys: Int,
        val millis: Long,
        /** B9.3: cada empréstimo visto num braço ("par/braço/dupla/seed: cartas"); esperado vazio. */
        val loans: List<String> = emptyList()
    ) {
        val era: Era get() = settings.era
        val duos: List<Duo> get() = settings.duos
    }

    /** B9.10: os perfis de bot de uma rodada declaram a política (o empréstimo pós-luta do harness cairia no bridge-7 sem dizer). */
    fun checkBotProfiles(settings: Settings) {
        for (duo in settings.duos) for (p in settings.pairOf(duo).toList()) if (p.isBot) {
            val expected = settings.botVariant?.let { if (it == BotVariant.BRIDGE7) BotPolicyId.BRIDGE_7 else BotPolicyId.UTILITY_8 } ?: settings.competentPolicy
            check(p.botPolicy == expected) { "perfil ${p.code} declara ${p.botPolicy}, esperado $expected" }
        }
    }

    internal fun runArm(
        pair: CardPair, arm: Arm, duo: Duo, seeds: Int, seedStart: Long, adjustment: Adjustment?, owned: Map<HeroId, Set<CardAbilityId>>,
        settings: Settings
    ): ArmResult {
        val era = settings.era
        val scenario = JourneyPlaytestHarness.Scenario(
            settings.pairOf(duo), duo.mode, JourneyPlaytestHarness.DeckPolicy.DEFAULT, JourneyPlaytestHarness.OwnedPolicy.BASE,
            deckOverride = deckFor(pair, arm, era), ownedOverride = owned, seedLabel = settings.seedLabelFor(duo), forcedHumanHero = duo.humanHero
        )
        val rows = mutableListOf<FightRow>()
        val limit = LimitCase()
        val violations = mutableListOf<String>()
        val loans = mutableListOf<String>()
        val wanted = era.encounters.associateBy { it.combatKey }
        val measureLimit = pair.alt == CardAbilityId.RUNA_DA_FISSURA && arm == Arm.ALT
        val chronicle = settings.chronicle
        for (seed in seedStart until seedStart + seeds) {
            val extras = HashMap<String, FightExtras>()
            val r = JourneyPlaytestHarness.runJourney(
                seed, scenario, definition = era.definition, config = settings.ruleset,
                fightConfig = adjustment?.let { a -> { cfg: RulesetConfig -> a.apply(cfg) } },
                onTurn = { act, key, attempt, before, ev ->
                    if (measureLimit) limit.observe(ev)
                    val k = "$act/$key/$attempt"
                    extras[k] = (extras[k] ?: FightExtras()) + FightExtras.ofTurn(before, ev)
                },
                chronicle = chronicle,
                fightSetup = settings.fightSetup
            )
            violations += r.violations
            r.finalAdventure.journey?.let { j ->
                val lent = HeroId.entries.flatMap { h -> j.loanedFor(h).map { "${h.name}:${it.code}" } } + j.loanedBridges.map { "ponte:${it.code}" }
                if (lent.isNotEmpty()) loans += "${pair.id}/$arm/${duo.code}/seed=$seed: ${lent.joinToString(",")}"
            }
            val kaelCharge = (JourneyBalance.KAEL_BASE_OPENING_CHARGE + (r.finalAdventure.journey?.kaelChargeDelta ?: 0)).coerceIn(0, 3)
            for (log in r.combats) {
                if (log.attempt != 1) continue
                val enc = wanted[log.combatKey] ?: continue
                if (log.act != enc.act) continue
                val maxTotal = log.maxRhen + log.maxIlsa
                val loss = log.hpLossRhen + log.hpLossIlsa
                rows += FightRow(
                    pair.id, arm, duo, enc, seed, log.turns, log.outcome != "V", loss,
                    if (maxTotal > 0) 100.0 * loss / maxTotal else 0.0,
                    if (maxTotal > 0) 100.0 * (log.startRhen + log.startIlsa) / maxTotal else 0.0,
                    log.firstUltimateUsedTurn, log.resonance, log.resonanceDamage,
                    log.played[pair.alt.code] ?: 0, log.played[pair.base.code] ?: 0,
                    if (enc.role == Role.BOSS) kaelCharge else 0,
                    log.played,
                    extras["${log.act}/${log.combatKey}/${log.attempt}"] ?: FightExtras()
                )
            }
        }
        return ArmResult(rows, limit, violations, seeds, loans)
    }

    /** Rodada principal (todos os pares da era, ou os de [Settings.pairFilter]) ou um ajuste à parte (só o par da carta ajustada). */
    fun run(settings: Settings, adjustment: Adjustment? = null): Run {
        val t0 = System.currentTimeMillis()
        checkBotProfiles(settings)
        val all = pairs(settings.era)
        val owned = ownedFor(collectionPairs(settings.era), settings.ruleset)
        val chosen = adjustment?.let { a -> all.filter { it.alt == a.card } }
            ?: settings.pairFilter?.let { f -> all.filter { it.alt in f } } ?: all
        require(chosen.isNotEmpty()) { "nenhum par para medir (era ${settings.era.code})" }
        val pool = Executors.newFixedThreadPool(maxOf(1, settings.threads))
        try {
            // Uma tarefa por (par, dupla, bloco de seeds, braço): ordem fixa de junção, resultado independente do número de threads.
            val block = 50
            val tasks = mutableListOf<Callable<ArmResult>>()
            for (p in chosen) for (duo in settings.duos) {
                val n = settings.seedsFor(duo)
                var s = settings.seedStart
                while (s < settings.seedStart + n) {
                    val size = minOf(block.toLong(), settings.seedStart + n - s).toInt()
                    val start = s
                    for (arm in Arm.entries) tasks += Callable { runArm(p, arm, duo, size, start, adjustment, owned, settings) }
                    s += size
                }
            }
            val results = pool.invokeAll(tasks).map { it.get() }
            val limit = LimitCase().also { l -> results.forEach { l.merge(it.limit) } }
            return Run(settings, adjustment, chosen, results.flatMap { it.rows }, limit, results.flatMap { it.violations },
                results.sumOf { it.journeys }, System.currentTimeMillis() - t0, results.flatMap { it.loans })
        } finally {
            pool.shutdown()
        }
    }

    /** Regra de ouro 7: os erros de execução de uma rodada (vazio = nenhum). */
    fun executionProblems(run: Run): List<String> {
        val out = mutableListOf<String>()
        if (run.violations.isNotEmpty()) out += "violações de invariante: ${run.violations.size} (${run.violations.take(3).joinToString("; ")})"
        val diff = baseArmsIdentical(run)
        if (diff != 0) out += "braços BASE de pares diferentes que não saíram idênticos: $diff"
        if (run.loans.isNotEmpty()) out += "empréstimos em braços: ${run.loans.size} (${run.loans.take(3).joinToString("; ")})"
        return out
    }

    // ------------------------------------------------------------------ P19 (B9.10)

    class P19(
        val settings: Settings,
        /** nov+nov (não depende do bot): o critério (3) de todas as configurações. */
        val nov: Run,
        /** Cada configuração do bot, nas duplas com bot da rodada. */
        val byVariant: Map<BotVariant, Run>
    ) {
        fun allRuns(): List<Run> = listOf(nov) + byVariant.values
    }

    /** B9.10: o par Alvorada × Ponte Flamejante, nos dois braços, em (i)–(iv); nov+nov uma vez. As seeds saem pareadas entre as configurações. */
    fun runP19(settings: Settings): P19 {
        val base = settings.copy(era = Era.VOLTERIA, pairFilter = setOf(CardAbilityId.ALVORADA_DUPLA), adjustments = emptyList())
        val botDuos = base.duos.filter { it.usesBot }.ifEmpty { listOf(Duo.COMP, Duo.NOV_BOT, Duo.BOT_NOV) }
        val nov = run(base.copy(duos = listOf(Duo.NOV), botVariant = null))
        val byVariant = BotVariant.entries.associateWith { v -> run(base.copy(duos = botDuos, botVariant = v)) }
        return P19(base, nov, byVariant)
    }

    // ------------------------------------------------------------------ estatística

    /**
     * Mediana interpolada de dados inteiros (fórmula de dados agrupados, classes de largura 1): com m = mediana comum,
     * med = (m − 0,5) + (n/2 − #{x < m}) / #{x = m}. Dá resolução abaixo de 1 turno (necessária para a tolerância de ±0,5).
     */
    fun interpolatedMedian(xs: IntArray): Double {
        if (xs.isEmpty()) return Double.NaN
        val sorted = xs.sortedArray()
        val half = sorted.size / 2.0
        var i = 0
        while (i < sorted.size) {
            var j = i
            while (j < sorted.size && sorted[j] == sorted[i]) j++
            // classe [v − 0,5; v + 0,5) com i observações abaixo e (j − i) nela: é a classe da mediana quando i < n/2 ≤ j
            if (j >= half) return (sorted[i] - 0.5) + (half - i) / (j - i)
            i = j
        }
        return sorted.last().toDouble()
    }

    data class Ci(val est: Double, val lo: Double, val hi: Double) {
        fun fmt(d: Int = 2, unit: String = "") = "${f(est, d)}$unit [${f(lo, d)}; ${f(hi, d)}]"
        fun crosses(limit: Double) = (lo < -limit && hi > -limit) || (lo < limit && hi > limit)
        fun includesZero() = lo <= 0.0 && hi >= 0.0
    }

    /** Diferenças pareadas ALT − BASE de uma célula, com IC95 por bootstrap pareado (seed fixa, reamostra as seeds). */
    class CellStats(val base: List<FightRow>, val alt: List<FightRow>) {
        val n = base.size
        val dMedianTurns: Ci
        val dMeanTurns: Ci
        val dDefeatPp: Ci
        val dHpLossPp: Ci
        init {
            require(base.size == alt.size)
            val bt = IntArray(n) { base[it].turns }; val at = IntArray(n) { alt[it].turns }
            val bd = IntArray(n) { if (base[it].defeat) 1 else 0 }; val ad = IntArray(n) { if (alt[it].defeat) 1 else 0 }
            val bh = DoubleArray(n) { base[it].hpLossPct }; val ah = DoubleArray(n) { alt[it].hpLossPct }
            fun stat(idx: IntArray): DoubleArray {
                val x = IntArray(idx.size) { bt[idx[it]] }; val y = IntArray(idx.size) { at[idx[it]] }
                var dt = 0.0; var dd = 0.0; var dh = 0.0
                for (i in idx) { dt += at[i] - bt[i]; dd += ad[i] - bd[i]; dh += ah[i] - bh[i] }
                return doubleArrayOf(interpolatedMedian(y) - interpolatedMedian(x), dt / idx.size, 100.0 * dd / idx.size, dh / idx.size)
            }
            val point = stat(IntArray(n) { it })
            val rnd = Random(BOOTSTRAP_SEED)
            val samples = Array(4) { DoubleArray(BOOTSTRAP_RESAMPLES) }
            if (n > 0) for (b in 0 until BOOTSTRAP_RESAMPLES) {
                val s = stat(IntArray(n) { rnd.nextInt(n) })
                for (k in 0 until 4) samples[k][b] = s[k]
            }
            fun ci(k: Int): Ci {
                if (n == 0) return Ci(Double.NaN, Double.NaN, Double.NaN)
                val sorted = samples[k].sortedArray()
                return Ci(point[k], sorted[(0.025 * (BOOTSTRAP_RESAMPLES - 1)).toInt()], sorted[(0.975 * (BOOTSTRAP_RESAMPLES - 1)).toInt()])
            }
            dMedianTurns = ci(0); dMeanTurns = ci(1); dDefeatPp = ci(2); dHpLossPp = ci(3)
        }
    }

    /**
     * B9.10 (validade da variante): diferença pareada por seed de uma razão de somas, b − a, em pp, com IC95 por bootstrap pareado
     * (`Random(BOOTSTRAP_SEED)`). [a] e [b] dão (numerador, denominador) por seed; as seeds dos dois lados têm de ser as mesmas.
     */
    fun pairedRatioDiff(a: Map<Long, Pair<Int, Int>>, b: Map<Long, Pair<Int, Int>>): Ci {
        val seeds = (a.keys + b.keys).sorted()
        val n = seeds.size
        if (n == 0) return Ci(Double.NaN, Double.NaN, Double.NaN)
        val an = IntArray(n) { a[seeds[it]]?.first ?: 0 }; val ad = IntArray(n) { a[seeds[it]]?.second ?: 0 }
        val bn = IntArray(n) { b[seeds[it]]?.first ?: 0 }; val bd = IntArray(n) { b[seeds[it]]?.second ?: 0 }
        fun stat(idx: IntArray): Double {
            var sa = 0L; var da = 0L; var sb = 0L; var db = 0L
            for (i in idx) { sa += an[i]; da += ad[i]; sb += bn[i]; db += bd[i] }
            if (da == 0L || db == 0L) return Double.NaN
            return 100.0 * sb / db - 100.0 * sa / da
        }
        val point = stat(IntArray(n) { it })
        val rnd = Random(BOOTSTRAP_SEED)
        val samples = DoubleArray(BOOTSTRAP_RESAMPLES) { stat(IntArray(n) { rnd.nextInt(n) }) }.filter { !it.isNaN() }.sorted()
        if (samples.isEmpty()) return Ci(point, Double.NaN, Double.NaN)
        return Ci(point, samples[(0.025 * (samples.size - 1)).toInt()], samples[(0.975 * (samples.size - 1)).toInt()])
    }

    data class ArmSummary(
        val n: Int, val turnsMean: Double, val turnsMedian: Double, val defeatPct: Double, val defeatWilson: Pair<Double, Double>,
        val hpLossPct: Double, val arrivalPct: Double, val uShare: Double, val firstUMean: Double, val resonanceShare: Double,
        val resDmgMean: Double, val playsAltMean: Double, val playsBaseMean: Double,
        /** Etapa 9 (B9.8): os números só de relatório, somados nas lutas da célula. */
        val extras: FightExtras = FightExtras()
    )

    fun summarize(rows: List<FightRow>): ArmSummary {
        val n = rows.size
        val withU = rows.mapNotNull { it.firstU }
        val d = rows.count { it.defeat }
        return ArmSummary(
            n, rows.map { it.turns }.average(), interpolatedMedian(rows.map { it.turns }.toIntArray()), 100.0 * d / maxOf(1, n), wilson(d, n),
            rows.map { it.hpLossPct }.average(), rows.map { it.arrivalPct }.average(),
            100.0 * withU.size / maxOf(1, n), if (withU.isEmpty()) Double.NaN else withU.average(),
            100.0 * rows.count { it.resonance } / maxOf(1, n), rows.map { it.resDmg }.average(),
            rows.map { it.playsAlt }.average(), rows.map { it.playsBase }.average(),
            rows.fold(FightExtras()) { acc, r -> acc + r.extras }
        )
    }

    /** IC95 de Wilson para uma proporção, em %. */
    fun wilson(k: Int, n: Int): Pair<Double, Double> {
        if (n == 0) return Double.NaN to Double.NaN
        val z = 1.96; val p = k.toDouble() / n
        val den = 1 + z * z / n
        val c = (p + z * z / (2 * n)) / den
        val h = z * Math.sqrt(p * (1 - p) / n + z * z / (4.0 * n * n)) / den
        return 100 * maxOf(0.0, c - h) to 100 * minOf(1.0, c + h)
    }

    // ------------------------------------------------------------------ critérios (B9.9, D1-A: os de 01/11)

    class Cell(val pair: CardPair, val duo: Duo, val enc: Encounter, val base: ArmSummary, val alt: ArmSummary, val stats: CellStats, val unpaired: Int) {
        /** C melhor que A além da tolerância: melhora turnos (mais rápida) OU derrota além da tolerância, sem piorar nenhum além dela. */
        val betterBeyondTolerance: Boolean get() {
            val dt = stats.dMedianTurns.est; val dd = stats.dDefeatPp.est
            val improves = dt < -TOL_TURNS || dd < -TOL_DEFEAT_PP
            val worsens = dt > TOL_TURNS || dd > TOL_DEFEAT_PP
            return improves && !worsens
        }
        val withinTolerance: Boolean get() = Math.abs(stats.dMedianTurns.est) <= TOL_TURNS && Math.abs(stats.dDefeatPp.est) <= TOL_DEFEAT_PP
        /** B9.7: derrota no braço BASE abaixo de [NO_POWER_BASE_DEFEAT_PCT] — "sem poder de medida" para derrota (continua contando). */
        val noPowerForDefeat: Boolean get() = base.defeatPct < NO_POWER_BASE_DEFEAT_PCT
        /** Entra nos critérios: dupla do veredito (§7.1) e um dos 4 perfis. */
        val inCriteria: Boolean get() = duo.inVerdict && enc.role.inCriteria
    }

    /**
     * [c3Measured] = false quando a rodada não mediu `nov+nov` (ex.: os ajustes `-bot-ii`, só `bot+bot`): o (3) não foi medido, [c3] fica
     * `true` só para não reprovar no cálculo e a saída imprime "—" ([c3Text]), nunca PASSA (auditoria da Etapa 9, B5).
     */
    class Verdict(val pair: CardPair, val c1: Boolean, val c1Why: String, val c2: Boolean, val c2Why: String, val c3: Boolean, val c3Why: String,
                  val c3Measured: Boolean = true) {
        val passesAll get() = c1 && c2 && c3
        val c3Text: String get() = if (!c3Measured) "—" else if (c3) "PASSA" else "FALHA"
    }

    fun cells(run: Run): List<Cell> {
        val byKey = run.rows.groupBy { Triple(it.pair, it.duo, it.enc) }
        val out = mutableListOf<Cell>()
        for (p in run.pairs) for (duo in run.duos) for (enc in run.era.encounters) {
            val rows = byKey[Triple(p.id, duo, enc)].orEmpty()
            val b = rows.filter { it.arm == Arm.BASE }.associateBy { it.seed }
            val a = rows.filter { it.arm == Arm.ALT }.associateBy { it.seed }
            val seeds = b.keys.intersect(a.keys).sorted()
            val unpaired = (b.keys + a.keys).size - seeds.size
            val bl = seeds.map { b.getValue(it) }; val al = seeds.map { a.getValue(it) }
            out += Cell(p, duo, enc, summarize(bl), summarize(al), CellStats(bl, al), unpaired)
        }
        return out
    }

    /** O nome do chefe da era no texto do critério (3). */
    fun bossName(era: Era): String = if (era == Era.VOLTERIA) "Aurora" else "Kael"

    /**
     * Os três critérios vigentes (D1-A), só nas células do critério ([Cell.inCriteria]): as duplas do veredito e os 4 perfis. Com as duas
     * duplas e os 4 perfis do Presente, é exatamente o cálculo de 01/11.
     */
    fun verdicts(cells: List<Cell>): List<Verdict> = cells.groupBy { it.pair }.map { (p, all) ->
        val cs = all.filter { it.inCriteria }
        val era = all.first().enc.era
        val nCriteria = era.encounters.count { it.role.inCriteria }
        val verdictDuos = cs.map { it.duo }.distinct().sortedBy { it.ordinal }
        // (1) Sem dominância: por dupla, C não pode ser melhor além da tolerância nos 4 perfis.
        val perDuo = verdictDuos.associateWith { d -> cs.filter { it.duo == d } }
        val dominantDuos = perDuo.filter { (_, l) -> l.size == nCriteria && l.all { it.betterBeyondTolerance } }.keys
        val c1Why = verdictDuos.joinToString("; ") { d ->
            val l = perDuo.getValue(d)
            "${d.code}: melhor além da tolerância em ${l.count { it.betterBeyondTolerance }}/$nCriteria" +
                (l.filter { it.betterBeyondTolerance }.takeIf { it.isNotEmpty() }?.joinToString(", ", " (", ")") { it.enc.code } ?: "")
        }
        // (2) Tolerância: |Δ mediana de turnos| ≤ 0,5 e |Δ derrota| ≤ 3 pp em todas as células (4 perfis × duplas do veredito).
        val worstT = cs.maxBy { Math.abs(it.stats.dMedianTurns.est) }
        val worstD = cs.maxBy { Math.abs(it.stats.dDefeatPp.est) }
        val outT = cs.filter { Math.abs(it.stats.dMedianTurns.est) > TOL_TURNS }
        val outD = cs.filter { Math.abs(it.stats.dDefeatPp.est) > TOL_DEFEAT_PP }
        val c2Why = "pior Δ mediana ${worstT.stats.dMedianTurns.fmt(2, " t")} (${worstT.enc.code}, ${worstT.duo.code}); " +
            "pior Δ derrota ${worstD.stats.dDefeatPp.fmt(1, " pp")} (${worstD.enc.code}, ${worstD.duo.code})" +
            (if (outT.isNotEmpty() || outD.isNotEmpty()) "; fora: " + (outT.map { "turnos ${it.enc.code}/${it.duo.code}" } + outD.map { "derrota ${it.enc.code}/${it.duo.code}" }).joinToString(", ") else "")
        // (3) Chefe nov+nov: |Δ derrota na 1ª tentativa do chefe| ≤ 5 pp.
        val boss = cs.firstOrNull { it.duo == Duo.NOV && it.enc.role == Role.BOSS }
        val c3 = boss?.let { Math.abs(it.stats.dDefeatPp.est) <= BOSS_DEFEAT_LIMIT_PP } ?: true
        val c3Why = boss?.let { "Δ derrota ${bossName(era)} nov+nov ${it.stats.dDefeatPp.fmt(1, " pp")} (base ${f(it.base.defeatPct, 1)}%, N=${it.stats.n})" }
            ?: "nov+nov não medido nesta rodada"
        Verdict(p, dominantDuos.isEmpty(), c1Why, outT.isEmpty() && outD.isEmpty(), c2Why, c3, c3Why, c3Measured = boss != null)
    }

    /**
     * Conferência do pareamento: os braços BASE de todos os pares têm os mesmos decks e a mesma coleção, então as lutas devem sair
     * idênticas (turnos, desfecho, Vida perdida, jogadas). Devolve o número de pares cujo BASE difere do primeiro (esperado: 0).
     */
    fun baseArmsIdentical(run: Run): Int {
        fun key(r: FightRow) = listOf(r.duo, r.enc, r.seed, r.turns, r.defeat, r.hpLoss, r.played).joinToString("|")
        val byPair = run.rows.filter { it.arm == Arm.BASE }.groupBy { it.pair }.mapValues { (_, l) -> l.map(::key).sorted() }
        val ref = byPair.values.firstOrNull() ?: return 0
        return byPair.values.count { it != ref }
    }

    /** Jogadas por luta de cada carta, por (par, dupla, perfil, braço). */
    fun playsPerFight(rows: List<FightRow>): Map<List<Any>, Map<String, Double>> =
        rows.groupBy { listOf(it.pair, it.duo, it.enc, it.arm) }.mapValues { (_, l) ->
            val sum = sortedMapOf<String, Int>()
            for (r in l) r.played.forEach { (k, v) -> sum.merge(k, v, Int::plus) }
            sum.mapValues { (_, v) -> v.toDouble() / l.size }
        }

    internal fun f(x: Double, d: Int) = if (x.isNaN()) "—" else String.format(java.util.Locale.ROOT, "%.${d}f", x)

    /** Raiz do projeto: sobe a partir das classes de teste até a pasta com AGENTS.md (independe do diretório de trabalho). */
    fun projectRoot(): File {
        var dir: File? = File(SidegradeParity::class.java.protectionDomain.codeSource.location.toURI()).absoluteFile
        while (dir != null) {
            if (File(dir, "AGENTS.md").isFile && File(dir, "android").isDirectory) return dir
            dir = dir.parentFile
        }
        error("raiz do projeto (pasta com AGENTS.md e android/) não encontrada a partir das classes de teste")
    }
}
