package br.com.ressonancia.prototype.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.MotionDurationScale
import br.com.ressonancia.core.model.CardAbilityId
import br.com.ressonancia.core.model.CardRank
import br.com.ressonancia.core.model.CombatDomainEvent
import br.com.ressonancia.prototype.R

/**
 * Arte por nível (0.7.0 E1): a ilustração da carta muda quando ela sobe de Bronze para Prata e para Ouro.
 * Só apresentação: nenhuma regra, número, catálogo ou evento do motor é lido ou alterado aqui.
 *
 * Contrato de arquivos em `res/drawable-nodpi`:
 * - `art_<id>.jpg` é a arte base (a de sempre): Coleção, montagem de baralho e todo nível sem arte própria.
 * - `art_<id>_bronze.jpg`, `art_<id>_prata.jpg` e `art_<id>_ouro.jpg` são opcionais. Uma carta pode ter 0, 1, 2 ou 3 deles:
 *   a arte base ocupa o nível em que melhor se encaixa, e esse nível fica sem arquivo próprio.
 */
internal data class CardTierArtEntry(val abilityId: CardAbilityId, val rank: CardRank, val res: Int)

/** Sufixo do arquivo de arte de cada nível (`art_<id>_<sufixo>.jpg`). */
internal fun tierArtFileSuffix(rank: CardRank): String = when (rank) {
    CardRank.BRONZE -> "bronze"
    CardRank.SILVER -> "prata"
    CardRank.GOLD -> "ouro"
}

/**
 * Tabela carta + nível → recurso. É injetável (os testes montam a sua) e não conhece a arte base: quem chama passa a base, e a tabela
 * só responde quando o nível tem arte própria.
 */
internal class CardTierArtTable(val entries: List<CardTierArtEntry>) {
    private val byKey: Map<Pair<CardAbilityId, CardRank>, Int>

    init {
        val repeated = entries.groupBy { it.abilityId to it.rank }.filterValues { it.size > 1 }.keys
        require(repeated.isEmpty()) { "arte de nível ligada duas vezes: $repeated" }
        byKey = entries.associate { (it.abilityId to it.rank) to it.res }
    }

    /** Arte própria do nível, ou null quando esse nível usa a base. */
    fun tierRes(abilityId: CardAbilityId, rank: CardRank): Int? = byKey[abilityId to rank]

    /** Verdadeiro quando a carta tem ao menos uma arte de nível própria. */
    fun hasTierArt(abilityId: CardAbilityId): Boolean = entries.any { it.abilityId == abilityId }

    /** [rank] null (nível desconhecido: Coleção, baralho, cenas) ou nível sem arte própria devolvem [baseRes]. */
    fun resolve(abilityId: CardAbilityId, rank: CardRank?, baseRes: Int): Int = rank?.let { tierRes(abilityId, it) } ?: baseRes
}

/**
 * A ÚNICA tabela de artes de nível do jogo. Uma linha por arquivo `art_<id>_{bronze,prata,ouro}.jpg` de `drawable-nodpi`.
 *
 * Para ligar um arquivo novo, acrescente a linha dele aqui (referência `R.drawable.*` explícita: o R8/shrinkResources descarta
 * recursos achados só por nome, por isso nada de `getIdentifier`). O `CardArtAssetsTest` falha enquanto um arquivo da pasta
 * estiver fora desta tabela, ou enquanto uma linha daqui não tiver arquivo com o nome `<arte base da carta>_<nível>`.
 */
internal val SolvarraCardTierArt = CardTierArtTable(listOf(
    // (carta, nível, arquivo), em ordem de carta e, dentro dela, Bronze, Prata, Ouro. Modelo de linha:
    // CardTierArtEntry(CardAbilityId.MURALHA_RUBRA, CardRank.GOLD, R.drawable.art_muralha_rubra_ouro),
    // O nível que falta em cada carta é o da arte base (`art_<id>.jpg`), conforme `entregas/arte-flow-0.7.0/MAPA.md`.
    CardTierArtEntry(CardAbilityId.MURALHA_RUBRA, CardRank.BRONZE, R.drawable.art_muralha_rubra_bronze),
    CardTierArtEntry(CardAbilityId.MURALHA_RUBRA, CardRank.SILVER, R.drawable.art_muralha_rubra_prata),
    CardTierArtEntry(CardAbilityId.CLAMOR_DA_FORJA, CardRank.BRONZE, R.drawable.art_clamor_da_forja_bronze),
    CardTierArtEntry(CardAbilityId.CLAMOR_DA_FORJA, CardRank.SILVER, R.drawable.art_clamor_da_forja_prata),
    CardTierArtEntry(CardAbilityId.AGULHA_DE_CRISTAL, CardRank.BRONZE, R.drawable.art_agulha_de_cristal_bronze),
    CardTierArtEntry(CardAbilityId.AGULHA_DE_CRISTAL, CardRank.GOLD, R.drawable.art_agulha_de_cristal_ouro),
    CardTierArtEntry(CardAbilityId.ELO_DE_RESSONANCIA, CardRank.BRONZE, R.drawable.art_elo_de_ressonancia_bronze),
    CardTierArtEntry(CardAbilityId.ELO_DE_RESSONANCIA, CardRank.GOLD, R.drawable.art_elo_de_ressonancia_ouro),
    CardTierArtEntry(CardAbilityId.CORTE_DO_OGRO, CardRank.BRONZE, R.drawable.art_corte_do_ogro_bronze),
    CardTierArtEntry(CardAbilityId.CORTE_DO_OGRO, CardRank.SILVER, R.drawable.art_corte_do_ogro_prata),
    CardTierArtEntry(CardAbilityId.LAMINA_DE_FERRO_NEGRO, CardRank.BRONZE, R.drawable.art_lamina_de_ferro_negro_bronze),
    CardTierArtEntry(CardAbilityId.LAMINA_DE_FERRO_NEGRO, CardRank.SILVER, R.drawable.art_lamina_de_ferro_negro_prata),
    CardTierArtEntry(CardAbilityId.CRUZ_DO_AMANHECER, CardRank.BRONZE, R.drawable.art_cruz_do_amanhecer_bronze),
    CardTierArtEntry(CardAbilityId.CRUZ_DO_AMANHECER, CardRank.GOLD, R.drawable.art_cruz_do_amanhecer_ouro),
    CardTierArtEntry(CardAbilityId.DRAGAO_DO_CREPUSCULO, CardRank.SILVER, R.drawable.art_dragao_do_crepusculo_prata),
    CardTierArtEntry(CardAbilityId.DRAGAO_DO_CREPUSCULO, CardRank.GOLD, R.drawable.art_dragao_do_crepusculo_ouro),
    CardTierArtEntry(CardAbilityId.TRANSMUTACAO_DE_BATALHA, CardRank.SILVER, R.drawable.art_transmutacao_de_batalha_prata),
    CardTierArtEntry(CardAbilityId.TRANSMUTACAO_DE_BATALHA, CardRank.GOLD, R.drawable.art_transmutacao_de_batalha_ouro),
    CardTierArtEntry(CardAbilityId.GUARDIAO_RUBI, CardRank.BRONZE, R.drawable.art_guardiao_rubi_bronze),
    CardTierArtEntry(CardAbilityId.GUARDIAO_RUBI, CardRank.GOLD, R.drawable.art_guardiao_rubi_ouro),
    CardTierArtEntry(CardAbilityId.MURALHA_ALQUIMICA, CardRank.BRONZE, R.drawable.art_muralha_alquimica_bronze),
    CardTierArtEntry(CardAbilityId.MURALHA_ALQUIMICA, CardRank.GOLD, R.drawable.art_muralha_alquimica_ouro),
    CardTierArtEntry(CardAbilityId.PACTO_ANTIGO, CardRank.BRONZE, R.drawable.art_pacto_antigo_bronze),
    CardTierArtEntry(CardAbilityId.PACTO_ANTIGO, CardRank.GOLD, R.drawable.art_pacto_antigo_ouro),
    CardTierArtEntry(CardAbilityId.TROCA_EQUIVALENTE, CardRank.SILVER, R.drawable.art_troca_equivalente_prata),
    CardTierArtEntry(CardAbilityId.TROCA_EQUIVALENTE, CardRank.GOLD, R.drawable.art_troca_equivalente_ouro),
))

/** O que a janela de arte de uma carta desenha num instante: a arte de cima e, durante uma troca, a de baixo. */
internal data class CardArtLayers(val underRes: Int?, val topRes: Int, val topAlpha: Float) {
    /** O recurso que domina a janela (o de cima a partir da metade da troca). */
    val shownRes: Int get() = if (underRes != null && topAlpha < .5f) underRes else topRes
}

/**
 * Camadas de arte de uma carta no nível [rank]. Com [fromRank] e [blend] abaixo de 1 a arte do nível anterior fica embaixo e a nova entra
 * por cima com opacidade [blend] (a troca da promoção). Sem nível anterior, com a troca terminada ou quando os dois níveis usam o mesmo
 * recurso, é uma camada só. [artOf] devolve o recurso de um nível (null = arte base).
 */
internal fun cardArtLayers(artOf: (CardRank?) -> Int, rank: CardRank?, fromRank: CardRank? = null, blend: Float = 1f): CardArtLayers {
    val top = artOf(rank)
    val under = if (fromRank == null || blend >= 1f) null else artOf(fromRank).takeIf { it != top }
    return if (under == null) CardArtLayers(null, top, 1f) else CardArtLayers(under, top, blend.coerceIn(0f, 1f))
}

/** Ponto do quadro (0..1) em que a troca de arte termina: sobra um instante com a arte nova inteira antes do quadro seguinte. */
internal const val RANK_UP_ART_SWAP_END = .88f

/**
 * Quanto da arte do nível novo já aparece num quadro de promoção ou fusão: 0 até o impacto confirmado ([BATTLE_IMPACT], quando a carta
 * promovida surge e o brilho pulsa) e 1 em [RANK_UP_ART_SWAP_END]. A troca usa o mesmo relógio da animação que já existe. Com movimento
 * reduzido, ou com as animações do sistema desligadas, a troca é direta: sempre 1.
 */
internal fun rankUpArtBlend(progress: Float, motionOff: Boolean): Float =
    if (motionOff) 1f else ((progress - BATTLE_IMPACT) / (RANK_UP_ART_SWAP_END - BATTLE_IMPACT)).coerceIn(0f, 1f)

/**
 * Nível que a carta do quadro tinha antes de subir: o da promoção pelo Elo, ou o mais alto entre as cartas que se fundem.
 * Null nos quadros em que nenhuma carta sobe de nível.
 */
internal val BattleFrame.artRankBefore: CardRank? get() = when (val ev = event) {
    is CombatDomainEvent.CardPromoted -> ev.fromRank
    is CombatDomainEvent.HandMerged -> mergeInputs.maxByOrNull { it.rank.stars }?.rank
    else -> null
}?.takeIf { it != card?.rank }

/**
 * Animações do sistema em 0 ("Escala de duração do animador" desligada nas opções do desenvolvedor ou "Remover animações" na
 * acessibilidade): a mesma escala que o Compose aplica às animações desta composição.
 */
@Composable
internal fun systemAnimationsOff(): Boolean =
    rememberCoroutineScope().coroutineContext[MotionDurationScale]?.scaleFactor == 0f
