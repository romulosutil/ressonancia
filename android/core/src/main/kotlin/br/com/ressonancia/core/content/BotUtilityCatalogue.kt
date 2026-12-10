package br.com.ressonancia.core.content

/**
 * 0.6.0 Etapa 8 (B8.3, B8.5, B8.6, regra de ouro 5): todos os números da política `bridge-8-utilidade`
 * ([br.com.ressonancia.core.bot.utility.UtilityBotPlanner]): pesos, curvas, limiares, largura do feixe, teto de simulações e margem de
 * histerese. O planejador não tem literal próprio; o teste-manifesto (`BotUtilityCatalogueManifestTest`) prende cada valor.
 *
 * Tudo em inteiros (regra de ouro 3): uma consideração vale de 0 a [SCALE] (milésimos de 1), as curvas são tabelas de pontos interpoladas
 * em inteiro ([ResponseCurve]) e a utilidade de um plano é `Σ peso × valor` (Long), sem divisão final. Nada de ponto flutuante, `exp`,
 * `pow` ou `log`: o mesmo plano na JVM dos testes e no ART do aparelho.
 *
 * Os valores são B (decisão padrão sem validação de balanceamento); o Passo 2 mede e, se preciso, ajusta só aqui.
 */
object BotUtilityCatalogue {
    /** Versão dos números (vai no relatório da etapa; não entra em save nem no fio). */
    const val VERSION = "bridge-8-utilidade/catalogo-3"

    /** 1 inteiro de uma consideração = [SCALE] milésimos. */
    const val SCALE = 1000L

    // ------------------------------------------------------------------ busca (B8.3)

    /**
     * Planos parciais mantidos por slot pago. B inicial 4; rodada de ajuste 1 (B8.3(5)): 6, porque com 4 o cenário (5c) da B8.8 perdia por
     * poda (os planos que guardam a Alvorada para o último slot só aparecem depois de dois prefixos sem ela, o 5º e o 6º do 2º slot).
     */
    const val BEAM_WIDTH = 6

    /** Teto determinístico de simulações de fim de turno por planejamento; ao atingi-lo vale o melhor plano completo já avaliado. */
    const val MAX_SIMULATIONS_PER_TURN = 400

    // ------------------------------------------------------------------ histerese (B8.6)

    /**
     * Margem de quase-empate, na unidade da utilidade (peso × milésimo): os planos com utilidade ≥ melhor − margem formam o conjunto de
     * quase-empate, decidido pela chave estável. Nunca entra num comparador. 3.000 = 3 milésimos de uma consideração de peso 1.000.
     */
    const val HYSTERESIS_MARGIN = 3_000L

    // ------------------------------------------------------------------ limiares da coordenação (B8.2; os mesmos do bridge-7)

    /** "Inimigo principal com pouca Vida" para o Supremo, o Elo antecipado e a janela pública do Supremo: Vida ≤ 20% da Vida máx. */
    const val ULTIMATE_LOW_HP_PCT = 20

    /** Limite de pilhas do mesmo tipo na avaliação pública de fusão (acima dele, "pode fundir sem limite"), como o bridge-7. */
    const val PUBLIC_FUSION_SUBSET_LIMIT = 12

    /** Sinais por plano (GDD: até dois). */
    const val MAX_PINGS = 2

    /** Considerações de maior contribuição registradas no rastro de cada decisão (B8.12). */
    const val TRACE_TOP_CONSIDERATIONS = 3

    /**
     * Linhas de rastro guardadas no relatório da aventura (B8.12, Implementação 04/11): o app mantém só as [TRACE_MAX_ENTRIES] mais
     * recentes, para o save não crescer sem limite numa campanha longa (até 3 linhas por turno do bot; 300 ≈ 100 turnos). B.
     */
    const val TRACE_MAX_ENTRIES = 300

    // ------------------------------------------------------------------ considerações (B8.5): ids estáveis e pesos

    /** Ids estáveis das considerações (vão no rastro da decisão). A ordem do enum é a ordem de soma e de desempate do rastro. */
    enum class Consideration(val code: String) {
        /** (a) Progresso de abate: Vida tirada ÷ Vida somada dos inimigos vivos no início do turno, mais bônus por abate. */
        KILL_PROGRESS("a"),
        /** (b) Prioridade do alvo: progresso de cada inimigo (÷ a Vida dele) ponderado pela ameaça pública. */
        TARGET_PRIORITY("b"),
        /** (c) Perda de segurança dos dois heróis (curva côncava da fração de Vida), somada e dividida por 2; peso negativo. */
        SAFETY_LOSS("c"),
        /** (d) Carga dos chefes e elites vivos no ponto de leitura ÷ 3; peso negativo. */
        BOSS_CHARGE("d"),
        /** (e) O que sobra para o próximo turno: Estilhaçar em inimigo vivo e Chamuscar que ainda dura. */
        LEFTOVER("e"),
        /** (e') Bônus de próximo Ataque dado ao parceiro com Ataque público e janela depois. */
        PARTNER_BONUS("e'"),
        /** (f) Desperdício: golpe adiado perdido, dano excedente e bônus próprio pendente; peso negativo. */
        WASTE("f"),
        /** (g) Foco: ações no inimigo já atingido por uma ação anterior do mesmo plano. */
        FOCUS("g"),
        /** (h) Sincronia esperada (B8.4), na escala de (a). */
        SYNC("h")
    }

    /**
     * Peso de cada consideração (utilidade = Σ peso × valor em milésimos). Rodada de ajuste 3 (Passo 2, medição): (d) −400 → −800. Com −400
     * a métrica da Gaiola da P11 (em chefe/elite com Carga ≥ 1) empatava com o bridge-7 no formato "200 lutas por carta" bot+bot
     * (94,7% × 94,7%, +0,05 pp); com −800, 98,1% (+3,4 pp, IC95 [0,6; 6,2]), sem piorar as outras métricas
     * (`entregas/evidencias-0.6.0/etapa-8-medicao.md`).
     */
    fun weight(c: Consideration): Long = when (c) {
        Consideration.KILL_PROGRESS -> 1_000L
        Consideration.TARGET_PRIORITY -> 600L
        Consideration.SAFETY_LOSS -> -3_000L
        Consideration.BOSS_CHARGE -> -800L
        Consideration.LEFTOVER -> 150L
        Consideration.PARTNER_BONUS -> 300L
        Consideration.WASTE -> -300L
        Consideration.FOCUS -> 50L
        Consideration.SYNC -> 1_000L
    }

    // ------------------------------------------------------------------ parâmetros das considerações

    /** (a) e (h): curva côncava do progresso (fração da Vida somada dos inimigos), para 20 de dano num chefe de 540 não valer quase nada. */
    val PROGRESS_CURVE = ResponseCurve(
        listOf(0 to 0, 25 to 150, 50 to 260, 100 to 420, 200 to 620, 400 to 850, 1_000 to 1_000)
    )

    /**
     * (b): curva do progresso de cada inimigo (Vida tirada ÷ a Vida dele; abate = 1.000). Linear: uma curva côncava aqui premiava espalhar o
     * dano entre os inimigos (rodada de ajuste 2: a côncava inicial fazia o cenário de dois inimigos da Alvorada dividir os golpes).
     */
    val TARGET_PROGRESS_CURVE = ResponseCurve(listOf(0 to 0, 1_000 to 1_000))

    /** (a): bônus por inimigo abatido no turno, em milésimos (somado antes da curva). */
    const val KILL_BONUS_MILLI = 150L

    /** (b): ameaça de um inimigo = piso + dano intencionado público (não cancelado) + bônus de chefe ou elite. */
    const val THREAT_FLOOR = 4L
    const val THREAT_BOSS_OR_ELITE_BONUS = 10L

    /** (c): curva côncava da fração de Vida de um herói (Caído = ponto 0): perder Vida com pouca Vida custa mais. */
    val SAFETY_CURVE = ResponseCurve(
        listOf(0 to 0, 100 to 350, 250 to 600, 500 to 820, 750 to 950, 1_000 to 1_000)
    )

    /** (d): Carga máxima de um chefe (o denominador "÷ 3"). */
    const val BOSS_CHARGE_MAX = 3L

    /** (e): valor de um Estilhaçar em inimigo vivo e de cada acúmulo de Chamuscar por turno que ainda resta, em milésimos (já descontados). */
    const val LEFTOVER_SHATTER_MILLI = 250L
    const val LEFTOVER_SCORCH_STACK_TURN_MILLI = 100L

    /** (f): dano desperdiçado que vale a consideração inteira (1.000). */
    const val WASTE_FULL_DAMAGE = 30L

    /**
     * P18: quando resta um único inimigo vivo antes da detonação dos golpes adiados e o parceiro sinalizou Ataque ou tem Supremo pronto,
     * abaixo dessa Vida o parceiro pode abatê-lo antes do fim do turno e desperdiçar a marca.
     */
    const val DELAYED_MARK_PARTNER_ATTACK_RISK_HP = 25
    const val DELAYED_MARK_PARTNER_ULT_RISK_HP = 45
}

/**
 * Curva de resposta em inteiros: pontos (x, y) em milésimos, x crescente, interpolados linearmente (divisão inteira, truncada para 0).
 * Abaixo do primeiro x vale o primeiro y; acima do último, o último.
 */
class ResponseCurve(val points: List<Pair<Int, Int>>) {
    private val xs: IntArray
    private val ys: IntArray

    init {
        require(points.size >= 2) { "curva com menos de 2 pontos" }
        xs = IntArray(points.size) { points[it].first }
        ys = IntArray(points.size) { points[it].second }
        for (i in 1 until xs.size) {
            require(xs[i - 1] < xs[i]) { "x da curva não é crescente" }
        }
    }

    fun at(x: Long): Long {
        if (x <= xs[0]) return ys[0].toLong()
        for (i in 1 until xs.size) {
            if (x <= xs[i]) {
                val x0 = xs[i - 1]
                val y0 = ys[i - 1]
                val dx = (xs[i] - x0).toLong()
                return y0 + (ys[i] - y0).toLong() * (x - x0) / dx
            }
        }
        return ys[ys.lastIndex].toLong()
    }
}
