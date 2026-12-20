package br.com.ressonancia.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class HeroId(val displayName: String) {
    RHEN("Rhen"),
    ILSA("Ilsa");

    fun partner(): HeroId = when (this) { RHEN -> ILSA; ILSA -> RHEN }
}

@Serializable
enum class CardAbilityId(val code: String) {
    CORTE_SOLAR("corte_solar"),
    IMPACTO_ALVORECER("impacto_alvorecer"),
    POSTURA_LEAO("postura_leao"),
    INVESTIDA_RUBRA("investida_rubra"),
    PRISAO_CRISTAL("prisao_cristal"),
    ELO_INSPIRACAO("elo_inspiracao"),
    VEU_ESPELHADO("veu_espelhado"),
    PONTE_FLAMEJANTE("ponte_flamejante"),

    // 0.3.0 (ruleset 5.0-J.1 only): alternative cards unlocked through the collection. Never in a T.1/T.2 deck or catalogue.
    LAMINA_ASCENDENTE("lamina_ascendente"),
    BRADO_RUBRO("brado_rubro"),
    LANCA_DE_CRISTAL("lanca_de_cristal"),
    NEVASCA_FINA("nevasca_fina"),
    GEADA_PROTETORA("geada_protetora"),

    // 0.6.0 (ruleset 5.0-J.2 only): alternative cards of the Present for Postura, Elo and Ponte.
    BIGORNA_FIRME("bigorna_firme"),
    RUNA_DA_FISSURA("runa_da_fissura"),
    PONTE_DE_GEADA("ponte_de_geada"),

    // 0.6.0 Etapa 5 (ruleset 5.0-J.2 only): técnicas de Voltéria (cartas-mundos §4.2, era futuro_volteria). Out of the shop
    // (unsoldAbilities); they reach a deck only as a loan of the Voltéria journey.
    CANHAO_DE_FORJA("canhao_de_forja"),
    NUCLEO_GIRATORIO("nucleo_giratorio"),
    QUEDA_DA_BIGORNA("queda_da_bigorna"),
    MARTELO_DO_COLOSSO("martelo_do_colosso"),
    FORNALHA_AZUL("fornalha_azul"),
    ULTIMO_COMPASSO("ultimo_compasso"),
    GAIOLA_DE_PRISMAS("gaiola_de_prismas"),
    FIO_CONDUTOR("fio_condutor"),
    IGNICAO_COMPARTILHADA("ignicao_compartilhada"),
    COLMEIA_DE_LUZ("colmeia_de_luz"),
    ESPELHO_REVERSO("espelho_reverso"),
    ALVORADA_DUPLA("alvorada_dupla"),
    // Passo 2 of Etapa 5: the OP-3 card (golpe adiado), last so no older entry moves.
    SENTENCA_EM_CONTAGEM("sentenca_em_contagem"),

    // 0.7.0 Etapa 1 (ruleset 5.0-J.4 only): novo kit base de Rhen e Ilsa (B4).
    GOLPE_DE_FORJA("golpe_de_forja"),
    MURALHA_RUBRA("muralha_rubra"),
    CLAMOR_DA_FORJA("clamor_da_forja"),
    AGULHA_DE_CRISTAL("agulha_de_cristal"),
    ELO_DE_RESSONANCIA("elo_de_ressonancia"),

    // 0.7.0 Etapa 1, Passo 2 (ruleset 5.0-J.4 only): técnica OP-2 (golpes múltiplos).
    GATILHO_CONTINUO("gatilho_continuo"),
    // 0.7.0 Etapa 1, Passo 3 (ruleset 5.0-J.4 only): outras 17 técnicas de Rhen e Ilsa.
    ONDA_DO_SOL_NASCENTE("onda_do_sol_nascente"),
    DESPERTAR_RUBRO("despertar_rubro"),
    FORTALEZA_DA_TERRA("fortaleza_da_terra"),
    CRUZ_DO_AMANHECER("cruz_do_amanhecer"),
    GUARDA_LARGA("guarda_larga"),
    CORTE_DO_OGRO("corte_do_ogro"),
    LAMINA_DE_FERRO_NEGRO("lamina_de_ferro_negro"),
    VONTADE_DO_REI("vontade_do_rei"),
    NEVASCA_DE_DIAMANTES("nevasca_de_diamantes"),
    SENTENCA_DA_AURORA("sentenca_da_aurora"),
    RELICARIO_DE_CRISTAL("relicario_de_cristal"),
    DRAGAO_DO_CREPUSCULO("dragao_do_crepusculo"),
    GUARDIAO_RUBI("guardiao_rubi"),
    PACTO_ANTIGO("pacto_antigo"),
    TRANSMUTACAO_DE_BATALHA("transmutacao_de_batalha"),
    MURALHA_ALQUIMICA("muralha_alquimica"),
    TROCA_EQUIVALENTE("troca_equivalente")
}

@Serializable
enum class UltimateId(val code: String, val heroId: HeroId) {
    SOL_ABSOLUTO("sol_absoluto", HeroId.RHEN),
    REESCREVER_DESTINO("reescrever_destino", HeroId.ILSA)
}

@Serializable
enum class CardType(val displayName: String) {
    ATTACK("Ataque"),
    POSTURE("Postura"),
    CONTROL("Controle"),
    INSPIRATION("Inspiração"),
    GUARD("Guarda"),
    BRIDGE("Ponte"),
    ULTIMATE("Golpe Supremo")
}

@Serializable
enum class CardRank(val stars: Int, val displayName: String) {
    BRONZE(1, "Bronze"),
    SILVER(2, "Prata"),
    GOLD(3, "Ouro");

    fun promoteByOne(): CardRank = when (this) {
        BRONZE -> SILVER
        SILVER -> GOLD
        GOLD -> GOLD
    }

    companion object {
        fun fromStars(stars: Int): CardRank = when {
            stars <= 1 -> BRONZE
            stars == 2 -> SILVER
            else -> GOLD
        }
    }
}

@Serializable
enum class CardRarity(val displayName: String) {
    COMMON("Comum"),
    RARE("Rara"),
    SIGNATURE("Assinatura")
}

@Serializable
enum class ActionVerb(val displayName: String, val isPaid: Boolean) {
    FREE_MOVE("Mover grátis", false),
    PAID_MOVE("Mover pago", true),
    PLAY("Jogar", true),
    BRIDGE("Enviar pela Ponte", true),
    ULTIMATE("Supremo", true),
    PASS("Passar", false)
}

@Serializable
enum class PingType(val displayName: String, val description: String) {
    ULTIMATE_READY("Supremo pronto", "Vai usar o Supremo neste turno."),
    FREEZE("Congelar", "Vai congelar um inimigo."),
    BRIDGE("Ponte", "Vai interagir com a Ponte."),
    DEFEND("Defender", "Vai proteger a dupla."),
    ATTACK("Atacar", "Vai causar dano a um inimigo."),
    HEAL("Curar", "Reservado para suporte de recuperação."),
    /** 5.0-J.5 only (Quebra em Dupla): which rulesets accept it is [br.com.ressonancia.core.rules.availableIn]. Every other one refuses it. */
    BREAK("Quebrar", "Vou acertar o inimigo do golpe carregado.");

    companion object
}

@Serializable
enum class EnemyKind(val code: String, val displayName: String, val isBossOrElite: Boolean) {
    ECO_LOBO("eco_lobo", "Eco-Lobo", false),
    SENTINELA_LASCA("sentinela_lasca", "Sentinela de Lasca", false),
    KAEL("kael", "Kael, General das Cinzas", true),

    /** 0.3.0 (ruleset 5.0-J.1 only): elite of the journey's act 4. A Sentinela with elite numbers, Carga and a Especial. */
    SENTINELA_ANCESTRAL("sentinela_ancestral", "Sentinela Ancestral", true),

    // 0.6.0 Etapa 4 (B4.4): skins of Voltéria. Each one delegates behaviour and numbers to a calibrated profile
    // (br.com.ressonancia.core.content.EnemySkinCatalogue.profileOf); only the name, the intention names and the twists of the era differ.
    /** Voltéria: the Eco-Lobo's profile (two or three per fight). */
    DRONE_VARREDURA("drone_varredura", "Drone de Varredura", false),
    /** Voltéria: the Sentinela de Lasca's profile; +Guarda on its Guarda intention revealed for a Sobrecarga turn. */
    SEGURANCA_CROMADO("seguranca_cromado", "Segurança Cromado", false),
    /** Voltéria: the Sentinela Ancestral's profile (elite of act 4). */
    EXECUTOR_CROMO("executor_cromo", "Executor Cromo", true),
    /** Voltéria: Kael's profile (boss of act 5); in Fase 2 the Rede rises faster. */
    AURORA_PERPETUA("aurora_perpetua", "Aurora Perpétua, a Mente da Rede", true),

    /** 5.0-J.5 only: leads the pack (Mordida / Chamado da Matilha / Mordida). Its numbers are in the ruleset's duoBreak block. */
    LOBO_ALFA("lobo_alfa", "Lobo Alfa", false)
}

@Serializable
enum class CombatPhase {
    PLANNING,
    AWAITING_EXCESS_DISCARD,
    VICTORY,
    DEFEAT
}

@Serializable
enum class UltimateState {
    INACTIVE,
    READY
}

@Serializable
enum class GameMode(val displayName: String) {
    SOLO_BOT("Solo com Bot"),
    LOCAL_DUO("Dupla no mesmo aparelho")
}

@Serializable
enum class RouteChoice(val code: String, val displayName: String) {
    VILA("vila", "Proteger a vila"),
    RASTROS("rastros", "Seguir os rastros")
}

@Serializable
enum class CampfireChoice(val code: String, val displayName: String) {
    DESCANSAR("descansar", "Descansar"),
    PREPARAR_PONTE("preparar_ponte", "Preparar a Ponte")
}

@Serializable
enum class ActionFailureReason(val explanationPt: String) {
    HERO_FALLEN("O herói estava Caído antes de agir."),
    ORIGIN_NOT_IN_HAND("A carta marcada saiu da mão. 1 ação foi gasta."),
    ORIGIN_IN_PARTNER_HAND("A carta marcada já estava na mão da dupla. 1 ação foi gasta."),
    ORIGIN_IN_TRANSIT("A carta está Em trânsito. Ela só poderá agir no próximo turno. 1 ação foi gasta."),
    FREE_MOVE_UNAVAILABLE_SOOT("Fuligem removeu o movimento grátis deste turno."),
    FREE_MOVE_ALREADY_USED("O movimento grátis já foi utilizado neste turno."),
    SAME_ORIGIN_AND_ANCHOR("A origem e a âncora estavam na mesma pilha; o movimento foi consumido sem alterar posições."),
    ANCHOR_MISSING_MOVED_TO_END("A pilha âncora saiu da mão; a carta foi movida para o fim da mão."),
    NOT_A_BRIDGE_CARD("Apenas cartas de Ponte podem ser enviadas à dupla. 1 ação foi gasta."),
    ELO_LIMIT_EXCEEDED("Apenas 1 Elo de Inspiração pode resolver por turno. 1 ação foi gasta."),
    TARGET_HERO_FALLEN("O herói alvo estava Caído. A carta foi descartada e 1 ação foi gasta."),
    PROMOTION_TARGET_NOT_IN_HAND("A carta marcada saiu da mão. A promoção não aconteceu."),
    PROMOTION_TARGET_IN_TRANSIT("A carta marcada estava Em trânsito e não pôde ser promovida."),
    PROMOTION_TARGET_RANK_INCOMPATIBLE("A carta marcada mudou de rank e não pôde ser promovida."),
    ULTIMATE_NOT_READY("O Supremo não estava pronto na resolução. 1 ação foi gasta."),
    NO_LIVING_ENEMIES("Não havia inimigos vivos restantes."),
    PARTNER_FALLEN_BRIDGE("A dupla estava Caída. A Ponte ficou na sua mão e 1 ação foi gasta."),
    ORIGIN_ALREADY_SCHEDULED("A carta já está agendada para sair da mão neste turno."),
    /** 0.6.0: the limit of 1 Inspiration per turn hit by an Inspiration other than the Elo (which keeps [ELO_LIMIT_EXCEEDED]). Local J.2 only. */
    INSPIRATION_LIMIT_EXCEEDED("Apenas 1 Inspiração pode resolver por turno. 1 ação foi gasta.")
}
