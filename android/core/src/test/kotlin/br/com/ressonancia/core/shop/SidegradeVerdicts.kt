package br.com.ressonancia.core.shop

import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.model.CardAbilityId
import br.com.ressonancia.core.model.CardAbilityId.*
import br.com.ressonancia.core.playtest.CardSpecFields
import java.security.MessageDigest

/**
 * 0.6.0 Etapa 9 (B9.14): a tabela de veredictos da paridade de sidegrade, como DADO DE TESTE (nada em `main` lê isto). A trava de venda
 * ([SidegradeSaleGateTest]) e a fração grátis com as aptas ([FreeFractionTest], B9.15) leem daqui.
 *
 * Cada linha guarda o veredito pela D1-A (a tolerância vigente), a data e o arquivo da evidência, o ruleset e o resumo dos números da carta
 * e do seu `alternativeTo` naquele ruleset ([numbersDigest]): um número mudado depois derruba o `PASSA` até uma medição nova. Se o autor
 * escolher outra opção da D1, a tabela muda junto, com a data.
 *
 * Voltéria: preenchida no Passo 2 da Etapa 9 (05/11/2026) pela D1-A; 4 aptas. A venda segue a PS-1 (em A: nenhuma à venda).
 */
internal object SidegradeVerdicts {
    enum class Outcome { PASSA, FALHA }

    data class Entry(
        val card: CardAbilityId,
        val outcome: Outcome,
        /** Data da medição (aaaa-mm-dd). */
        val date: String,
        /** Arquivo da evidência, relativo à raiz do repositório. */
        val evidence: String,
        val rulesetVersion: String,
        /** [numbersDigest] da carta e do seu `alternativeTo` no ruleset medido. */
        val numbersDigest: String
    )

    const val PRESENTE_EVIDENCE = "entregas/evidencias-0.6.0/sidegrade-presente.md"

    /** O ruleset medido (5.0-J.2). */
    val measuredRuleset: RulesetConfig get() = RulesetCatalogue.rulesetJ2

    /**
     * As 5 cartas já vendidas antes da regra que falham na D1-A (todas pela derrota nov+nov no Kael). Ficam à venda pela regra de
     * `sidegrade-presente.md` §3 ("carta já vendida não sai") até a D1; continuam em choque com eras §2.3 até lá. Lista exata.
     */
    val soldBeforeTheRule: Set<CardAbilityId> = setOf(LAMINA_ASCENDENTE, BRADO_RUBRO, LANCA_DE_CRISTAL, NEVASCA_FINA, GEADA_PROTETORA)

    /**
     * Presente: a rodada de 01/11 (bridge-7, 1.000 + 1.000 sementes), pela D1-A. Os resumos foram gravados em 04/11/2026 a partir do
     * catálogo de hoje; valem para os números de 01/11 porque a regressão do Presente da Etapa 9 (Passo 1) reproduz o
     * `sidegrade-paridade.csv` de 01/11 byte a byte com eles.
     */
    val presente: List<Entry> = listOf(
        Entry(CORTE_SOLAR, Outcome.PASSA, "2026-11-01", PRESENTE_EVIDENCE, "5.0-J.2", "dbecbe9586da2edc94b62ab4c43d849a8ad2d6f1e49d85beaf578fc2f241aa83"),
        Entry(LAMINA_ASCENDENTE, Outcome.FALHA, "2026-11-01", PRESENTE_EVIDENCE, "5.0-J.2", "7f549b75e1deb68dbf114d3c2944e5b9d857fdb5b053b1151ea5cf8017d9a5c8"),
        Entry(BRADO_RUBRO, Outcome.FALHA, "2026-11-01", PRESENTE_EVIDENCE, "5.0-J.2", "ca2c364596ea510961328f14bd5d1badacab3434a1ba580523684e0708a827ad"),
        Entry(LANCA_DE_CRISTAL, Outcome.FALHA, "2026-11-01", PRESENTE_EVIDENCE, "5.0-J.2", "57701763f768fb547e1817c202af3faa4f277f25a15239ed962664bc87e5bf05"),
        Entry(NEVASCA_FINA, Outcome.FALHA, "2026-11-01", PRESENTE_EVIDENCE, "5.0-J.2", "0519845087f390080c8dd565002ac01be8b518e046c5159f027470c425a08554"),
        Entry(GEADA_PROTETORA, Outcome.FALHA, "2026-11-01", PRESENTE_EVIDENCE, "5.0-J.2", "9fd8da34e759d43b8d509e12a012bf4e7cf92503e5f49310d22998ae772708b8"),
        Entry(BIGORNA_FIRME, Outcome.PASSA, "2026-11-01", PRESENTE_EVIDENCE, "5.0-J.2", "1517416046710a55069fa0eb254d6172448e61e9f1090a37dd10090582071d78"),
        Entry(RUNA_DA_FISSURA, Outcome.FALHA, "2026-11-01", PRESENTE_EVIDENCE, "5.0-J.2", "98562af87ac5b351c08cec94704449dd73e619ae647aafc773dd5bdc2c78a6fb"),
        Entry(PONTE_DE_GEADA, Outcome.FALHA, "2026-11-01", PRESENTE_EVIDENCE, "5.0-J.2", "b88622a4762b30afb155055591e477eca0e8390fbba53e6e33e87978e3eb58f8")
    )

    const val VOLTERIA_EVIDENCE = "entregas/evidencias-0.6.0/etapa-9-medicao/sidegrade-volteria.md"

    /**
     * Voltéria: a rodada principal da Etapa 9, Passo 2 (05/11/2026; bridge-8, 3.000 jornadas por braço e dupla, sem Provas, Crônica
     * vazia), pela D1-A. Aptas: Fornalha Azul, Último Compasso, Fio Condutor e Ignição Compartilhada. As outras 9 falham: 8 delas na
     * derrota nov+nov na Aurora (critérios (2) e/ou (3)); a Queda da Bigorna pelos turnos dessa mesma luta (−0,71, critério (2)), com a
     * derrota dentro do limite; a Sentença também na elite nov+nov. A Alvorada também falha pela PS-3 A ((i) falha; (ii) passa nos critérios de bot+bot). Marcas, D1-B…E e ajustes à parte:
     * `etapa-9-medicao/d1-alternativas.md` e `sidegrade-volteria-ajustes.md`. Com a PS-1 A nenhuma vai à venda nesta etapa.
     */
    val volteria: List<Entry> = listOf(
        Entry(CANHAO_DE_FORJA, Outcome.FALHA, "2026-11-05", VOLTERIA_EVIDENCE, "5.0-J.2", "b87df05dcfbd9d6cd51ed078ac5d272c75da372fd4efb948bec7daada7ea1dbe"),
        Entry(NUCLEO_GIRATORIO, Outcome.FALHA, "2026-11-05", VOLTERIA_EVIDENCE, "5.0-J.2", "4dee05df2c69d41b755aecf1d3888488f9294ea6288b0127ec69e34629ba3882"),
        Entry(QUEDA_DA_BIGORNA, Outcome.FALHA, "2026-11-05", VOLTERIA_EVIDENCE, "5.0-J.2", "f50ba18c8b4f9a41524e28754fa3015570ff1f90163b1324f95b3384d1301205"),
        Entry(MARTELO_DO_COLOSSO, Outcome.FALHA, "2026-11-05", VOLTERIA_EVIDENCE, "5.0-J.2", "641bf75740458e7cd692e9e586d87aabcc79037efd83c901a5c7b7b1b0ca7b43"),
        Entry(FORNALHA_AZUL, Outcome.PASSA, "2026-11-05", VOLTERIA_EVIDENCE, "5.0-J.2", "3a0f479688a5352cff1e69e16d7b8bd3dfced8fc31f08db960cc985625d19634"),
        Entry(ULTIMO_COMPASSO, Outcome.PASSA, "2026-11-05", VOLTERIA_EVIDENCE, "5.0-J.2", "8a378f1ab76ec913e68ba8f53d47caa39b682f1e765d721f3c63d07c10c4df68"),
        Entry(GAIOLA_DE_PRISMAS, Outcome.FALHA, "2026-11-05", VOLTERIA_EVIDENCE, "5.0-J.2", "84b11b2cfebe00745ed656aa4b04149bd7f9d84f2629fffde56b48307b2c5fad"),
        Entry(FIO_CONDUTOR, Outcome.PASSA, "2026-11-05", VOLTERIA_EVIDENCE, "5.0-J.2", "2196c2f44f1d3d7295bf28788aef8b8aa1944556c8eb0b221e4fa91d085abc8d"),
        Entry(IGNICAO_COMPARTILHADA, Outcome.PASSA, "2026-11-05", VOLTERIA_EVIDENCE, "5.0-J.2", "28cfa0520b6100b69f21271a14d242ad34d2db645cb49980fd970c0d31e3df43"),
        Entry(COLMEIA_DE_LUZ, Outcome.FALHA, "2026-11-05", VOLTERIA_EVIDENCE, "5.0-J.2", "24f7c39131fbcba5f4a1e0e2535a676dffa314c5e4f96c67fed3d1746feaaaba"),
        Entry(ESPELHO_REVERSO, Outcome.FALHA, "2026-11-05", VOLTERIA_EVIDENCE, "5.0-J.2", "e365e981298152b4b1ec828f1e5932087741a7b36e3d26e142459615934ddf1e"),
        Entry(ALVORADA_DUPLA, Outcome.FALHA, "2026-11-05", VOLTERIA_EVIDENCE, "5.0-J.2", "c14919f315489e09f269d35e530bacc56c0e4ac49d5e019ce787907f3dbe50d9"),
        Entry(SENTENCA_EM_CONTAGEM, Outcome.FALHA, "2026-11-05", VOLTERIA_EVIDENCE, "5.0-J.2", "cada167144d072724b1fb15d60952b497a76abb12c82ccd9888c18f910745637")
    )

    val all: List<Entry> get() = presente + volteria + tecnicasJ4

    const val TECNICAS_J4_EVIDENCE = "entregas/evidencias-0.7.0/etapa-b-sidegrade-j4.md"

    /**
     * Técnicas (5.0-J.4): rodada da Etapa B (24/11/2026; bridge-8-utilidade, 2.400 jornadas por braço e dupla, sem Provas, Crônica
     * vazia), pela D1-A. Aptas (7): Gatilho Contínuo, Despertar Rubro, Fortaleza da Terra, Vontade do Rei, Sentença da Aurora, Pacto
     * Antigo e Troca Equivalente. As outras 11 falham (7 fracas em Kael nov+nov, com Transmutação também fora em turnos bot+bot; e 4
     * fortes demais em Kael nov+nov). Sem ajustes T aplicados no catálogo sem aprovação do autor.
     */
    val tecnicasJ4: List<Entry> = listOf(
        Entry(GATILHO_CONTINUO, Outcome.PASSA, "2026-11-24", TECNICAS_J4_EVIDENCE, "5.0-J.4", "2f5a252b5cd853292e73f4cb88299193568595332be111e2f3ed98c7c5d9b3cb"),
        Entry(ONDA_DO_SOL_NASCENTE, Outcome.FALHA, "2026-11-24", TECNICAS_J4_EVIDENCE, "5.0-J.4", "009d1e5b135c3f9c5a6b9e5d6a073166372faedf46c8f59b6a994776af44eab6"),
        Entry(DESPERTAR_RUBRO, Outcome.PASSA, "2026-11-24", TECNICAS_J4_EVIDENCE, "5.0-J.4", "b6a2172194e65796f35d74f37b31a4719c8c18a29b7ddc29c16da86ef6e28a5a"),
        Entry(FORTALEZA_DA_TERRA, Outcome.PASSA, "2026-11-24", TECNICAS_J4_EVIDENCE, "5.0-J.4", "defc19ea447125cf4c004d914dc8a1d1f159556052f579dbef8016dce7c7f658"),
        Entry(CRUZ_DO_AMANHECER, Outcome.FALHA, "2026-11-24", TECNICAS_J4_EVIDENCE, "5.0-J.4", "b6fb7c9ae2504f24ef4486d89fb365f5e65ba8d33794f2b8036837ad97e965c9"),
        Entry(GUARDA_LARGA, Outcome.FALHA, "2026-11-24", TECNICAS_J4_EVIDENCE, "5.0-J.4", "03c588a4297362911b368a4d42bbf76684f1929cc68321164ca3a0d3cedc4160"),
        Entry(CORTE_DO_OGRO, Outcome.FALHA, "2026-11-24", TECNICAS_J4_EVIDENCE, "5.0-J.4", "1e895ba7a46aea0c8698df5236adde319d000922fcddf0ab6525d1fe1022b383"),
        Entry(LAMINA_DE_FERRO_NEGRO, Outcome.FALHA, "2026-11-24", TECNICAS_J4_EVIDENCE, "5.0-J.4", "a325a1ac852e6ece3527e3869423b27e82d0190d9902d7d99355e00221f8118c"),
        Entry(VONTADE_DO_REI, Outcome.PASSA, "2026-11-24", TECNICAS_J4_EVIDENCE, "5.0-J.4", "c31527b93e076eb8fb3b0670c341face0da65b389a88c9fee6aceee7885c79be"),
        Entry(NEVASCA_DE_DIAMANTES, Outcome.FALHA, "2026-11-24", TECNICAS_J4_EVIDENCE, "5.0-J.4", "536b3924fc694b7b2eeeab01cb59b7ec9c88cc009f51d933da96db8d1f86d186"),
        Entry(SENTENCA_DA_AURORA, Outcome.PASSA, "2026-11-24", TECNICAS_J4_EVIDENCE, "5.0-J.4", "a5ff36ff748ec0b2b46c03bae2963f04b13c43124f98ca11c30a3126a777eea6"),
        Entry(RELICARIO_DE_CRISTAL, Outcome.FALHA, "2026-11-24", TECNICAS_J4_EVIDENCE, "5.0-J.4", "1e8027b49b414f44a32341e2c5434097c4981abc4712f656c413db9d0fb37cce"),
        Entry(DRAGAO_DO_CREPUSCULO, Outcome.FALHA, "2026-11-24", TECNICAS_J4_EVIDENCE, "5.0-J.4", "bf6e4d050f27a5a12889c5e801a66417e0c0c6b77e5caa4b3f2d8dd5af9fce54"),
        Entry(GUARDIAO_RUBI, Outcome.FALHA, "2026-11-24", TECNICAS_J4_EVIDENCE, "5.0-J.4", "3b0aee5423a9d4cfea1d772f68f1cb9c90d219b04c65cf78a65a808c6ed01b59"),
        Entry(PACTO_ANTIGO, Outcome.PASSA, "2026-11-24", TECNICAS_J4_EVIDENCE, "5.0-J.4", "47398b630a4c4fe5cd66ec5b200f14077066c2d8ebb892d309196055e0a06a65"),
        Entry(TRANSMUTACAO_DE_BATALHA, Outcome.FALHA, "2026-11-24", TECNICAS_J4_EVIDENCE, "5.0-J.4", "8caf5edf9db770f68029604cc909f90a906d0403557391c535d4ff9d1deef9a7"),
        Entry(MURALHA_ALQUIMICA, Outcome.FALHA, "2026-11-24", TECNICAS_J4_EVIDENCE, "5.0-J.4", "8be52776d724054f2aad0594e1b0a7217c07487dec64c2ad5770a3cd7803d48e"),
        Entry(TROCA_EQUIVALENTE, Outcome.PASSA, "2026-11-24", TECNICAS_J4_EVIDENCE, "5.0-J.4", "f1a327f27707e8a86072014ae09b89363ba06d2593395f0b60e53c93f4fdad18")
    )

    fun measuredRulesetFor(card: CardAbilityId): RulesetConfig =
        if (card in RulesetCatalogue.j4TechniqueAbilities) RulesetCatalogue.rulesetJ4 else measuredRuleset

    fun entryOf(card: CardAbilityId): Entry? = all.firstOrNull { it.card == card }

    /** As técnicas de Voltéria aptas à venda (PASSA na D1-A), na ordem do catálogo. */
    fun volteriaApt(): List<CardAbilityId> = RulesetCatalogue.volteriaAbilities.filter { c -> volteria.any { it.card == c && it.outcome == Outcome.PASSA } }

    /** As técnicas J.4 aptas à venda (PASSA na D1-A), na ordem da tabela medida. */
    fun tecnicasJ4Apt(): List<CardAbilityId> = tecnicasJ4.filter { it.outcome == Outcome.PASSA }.map { it.card }

    /**
     * Resumo dos números de [card] e do seu `alternativeTo` em [config]: SHA-256 dos campos numéricos de cada rank ([CardSpecFields]),
     * sem os textos. Muda quando qualquer número da carta ou da carta-base muda.
     */
    fun numbersDigest(card: CardAbilityId, config: RulesetConfig = measuredRuleset): String {
        val def = RulesetCatalogue.cardDefinition(card, config)
        val alt = def.alternativeTo ?: error("${card.code} não tem alternativeTo")
        val text = listOf(card, alt).joinToString("\n") { id ->
            "${id.code}=" + CardSpecFields.digest(RulesetCatalogue.cardDefinition(id, config).ranks.values.toList())
        }
        return MessageDigest.getInstance("SHA-256").digest(text.toByteArray()).joinToString("") { "%02x".format(it) }
    }
}
