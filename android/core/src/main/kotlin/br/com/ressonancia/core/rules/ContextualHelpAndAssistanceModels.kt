@file:OptIn(ExperimentalSerializationApi::class)

package br.com.ressonancia.core.rules

import br.com.ressonancia.core.content.RhenImpetoMode
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.model.*
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable

/**
 * Help texts quote numbers from the ruleset of the combat being played (T.1 saves/rooms keep T.1 numbers).
 * Topics without numbers ignore the config.
 */
enum class ContextualHelpTopic(
    val id: String,
    val titlePt: String,
    private val badge: (RulesetConfig) -> String,
    private val summary: (RulesetConfig) -> String,
    private val tacticalTip: (RulesetConfig) -> String
) {
    PONTE(
        id = "ponte",
        titlePt = "Ponte Flamejante",
        badge = { "Coop · 1 Ação" },
        summary = { "Enviar pela Ponte coloca a pilha na extrema esquerda da mão da dupla com o selo Em trânsito (disponível para jogar/mover a partir do próximo turno). Cada carta física preserva seu dono original quando for descartada." },
        tacticalTip = { "Se a carta enviada tocar outra Ponte Flamejante desbloqueada na mão receptora, elas se fundem na hora e AMBOS os heróis ganham +1 Centelha (respeitando o teto de 2/turno)." }
    ),
    FUSAO(
        id = "fusao",
        titlePt = "Fusão e Movimento",
        badge = { "Bronze ★1 → Prata ★2 → Ouro ★3" },
        summary = { "Duas cartas adjacentes da mesma habilidade abaixo de Ouro e sem estado Inspirada fundem-se automaticamente da esquerda para a direita. Você tem 1 Movimento Grátis (M) por turno (exceto sob Fuligem) e pode usar ações pagas para mover." },
        tacticalTip = { "Qualquer movimento ou saída de carta que provoque uma ou mais fusões concede +1 Centelha ao dono da mão. Fusões na compra inicial ou ao expirar Inspirada concedem 0 Centelhas." }
    ),
    CENTELHAS(
        id = "centelhas",
        titlePt = "Centelhas e Passivas",
        badge = { r -> "Medidor 0/${r.sparkMeterMax} · Teto +${r.sparkTurnCapPerHero}/turno" },
        summary = { r -> "Cada herói ganha no máximo ${r.sparkTurnCapPerHero} Centelhas por turno (fusões de ação/Ponte e passiva Calmaria). Rhen tem Brasa Crescente: +${r.rhenBrasaPctPerSpark}% de dano em cartas de Ataque por Centelha ganha no combate (até +${r.rhenBrasaMaxPct}% com ${r.rhenBrasaMaxPct / r.rhenBrasaPctPerSpark} Centelhas)." },
        tacticalTip = { r -> "Ilsa tem Calmaria: a partir do turno 2, ganha +1 Centelha no início do turno se nenhum herói perdeu Vida no turno anterior (dano 100% absorvido na Guarda preserva a Calmaria!)." +
            when (r.rhenImpetoMode) {
                RhenImpetoMode.OFF -> ""
                RhenImpetoMode.EVERY_TURN -> " Rhen tem Ímpeto: ganha +1 Centelha no início do turno se causou dano no turno anterior."
                RhenImpetoMode.EVERY_OTHER_TURN -> " Rhen tem Ímpeto: ganha +1 Centelha no início do turno se causou dano no turno anterior, no máximo uma vez a cada 2 turnos."
            } }
    ),
    SLOT_U(
        id = "slot_u",
        titlePt = "Slot U e Ressonância Dupla",
        badge = { "Supremo · Janela de 2 Turnos" },
        summary = { r -> "Terminar um turno com ${r.sparkMeterMax}/${r.sparkMeterMax} Centelhas acende o Slot U no início do turno seguinte por até 2 turnos (custo: 1 ação paga). Usar o Supremo zera o medidor e bloqueia novos ganhos naquele turno; se expirar sem uso, volta para ${r.ultimateExpiredResetSparks}/${r.sparkMeterMax}." },
        tacticalTip = { r -> "Se Rhen (Sol Absoluto) e Ilsa (Reescrever Destino) usarem seus Supremos no mesmo turno, o segundo dispara a Ressonância Dupla: +${r.resonanceFixedDamage} de dano fixo e Atordoar que ignora Resistência!" }
    ),
    INTENCOES(
        id = "intencoes",
        titlePt = "Intenções, Carga e Fúria",
        badge = { "Ameaça Inimiga" },
        summary = { "Os inimigos anunciam sua ação e alvo no início do turno. Chefes acumulam +1 Carga no fim do turno e anunciam seu Especial ao atingir Carga 3 (ex.: Juízo das Cinzas de Kael)." },
        tacticalTip = { r -> "Reduzir a Carga depois que o Especial foi anunciado não cancela o golpe, mas reduz seu dano em ${r.specialMitigationPctPerChargeRemoved}% por ponto removido (até ${r.specialMitigationPctPerChargeRemoved * r.specialMitigationMaxPoints}%), somando com Postura até o teto de ${r.defensiveReductionPctCap}%. A partir do turno ${r.furiaStartTurn}, a Fúria soma +${r.furiaDamagePerTurn} de dano por turno." }
    ),
    ESTADOS(
        id = "estados",
        titlePt = "Estados de Combate",
        badge = { "Guarda · Controle · Debuffs" },
        summary = { r -> "Guarda absorve dano antes da Vida. Provocar redireciona golpes de alvo único para Rhen. Chamuscar aumenta o dano recebido pelo inimigo em +${r.scorchPctPerStack}% por acúmulo (máx. ${r.scorchMaxStacks} por ${r.scorchDurationTurns} turnos). Estilhaçar dá +${r.shatterBonusPct}% ao próximo Ataque." },
        tacticalTip = { r -> "Congelar cancela a intenção inimiga e cria Resistência até o fim do turno T+${r.resistanceFutureTurnsAfterApplication} (impedindo novo Congelar comum até T+${r.resistanceFutureTurnsAfterApplication + 1}). Fuligem bloqueia apenas o Movimento Grátis (M) no próximo turno (evitada por Postura Ouro ou Véu Ouro)." }
    );

    fun badgePt(config: RulesetConfig): String = badge(config)
    fun summaryPt(config: RulesetConfig): String = summary(config)
    fun tacticalTipPt(config: RulesetConfig): String = tacticalTip(config)

    /** Title naming [bridgeNamePt], the Ponte in play ([GameEngine.bridgeNameInPlay]); identical to [titlePt] with the base Ponte. */
    fun titlePt(bridgeNamePt: String): String = br.com.ressonancia.core.content.RulesetCatalogue.withBridgeNamePt(titlePt, bridgeNamePt)

    /** [tacticalTipPt] naming [bridgeNamePt], the Ponte in play; identical with the base Ponte. */
    fun tacticalTipPt(config: RulesetConfig, bridgeNamePt: String): String =
        br.com.ressonancia.core.content.RulesetCatalogue.withBridgeNamePt(tacticalTip(config), bridgeNamePt)
}

data class NextStepGuidance(
    val stepTitlePt: String,
    val stepSubtitlePt: String,
    val canConfirmImmediately: Boolean,
    val filledPaidSlotsCount: Int,
    val hasMergeOpportunityWithFreeMove: Boolean
)

@Serializable
data class LegalEnemyTargetPreview(
    val enemyId: String,
    val enemyNamePt: String,
    val currentHp: Int,
    val currentGuard: Int,
    val predictedReceivedDamage: Int,
    val predictedGuardAbsorbed: Int,
    val predictedHpLost: Int,
    val removesGuardBeforeHit: Boolean,
    val willDefeatEnemy: Boolean,
    val freezeBlockedByResistance: Boolean,
    val warningPt: String? = null,
    val modifierBreakdownPt: List<String> = emptyList(),
    val predictedOverkillDamage: Int = 0,
    /**
     * OP-1 Sincronia (0.6.0 Etapa 5, B5.3): the damage if the partner hits this enemy first this turn ("12 · 18 em sincronia"); null for a
     * card without Sincronia ([EncodeDefault] NEVER: absent from every other preview, removed for 0.2.2 clients).
     */
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val syncDamage: Int? = null,
    /**
     * OP-3 golpe adiado (0.6.0 Etapa 5, B5.4): the damage the mark would deal at the end of the turn ("10 no fim do turno"), with the
     * target as it is now; null for a card without one ([EncodeDefault] NEVER: absent from every other preview, removed for 0.2.2).
     */
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val delayedDamage: Int? = null
)

@Serializable
data class LegalPromotionTargetPreview(
    val physicalCardId: String,
    val cardNamePt: String,
    val currentRank: CardRank,
    val promotedRank: CardRank?,
    val isEligible: Boolean,
    val invalidReasonPt: String? = null,
    // Public-only warning: Rhen may fuse this card before the Elo resolves.
    val fusionRiskPt: String? = null
)

@Serializable
data class MoveDestinationOption(
    val labelPt: String,
    val moveTarget: MoveTarget,
    val triggersMerge: Boolean,
    val resultingMergeRank: CardRank? = null,
    val mergedCardNamePt: String? = null,
    val grantsSpark: Boolean = false,
    // Set when this destination makes another own planned action fail or change rank (preview-checked).
    val breaksOwnActionPt: String? = null
)

@Serializable
data class HandMergeOpportunity(
    val originPhysicalCardId: String,
    val anchorPhysicalCardId: String?,
    val moveTarget: MoveTarget,
    val cardNamePt: String,
    val resultingRank: CardRank,
    val canUseFreeMove: Boolean,
    val grantsSpark: Boolean = false
)

@Serializable
data class CardActionEvaluation(
    val physicalCardId: String,
    val cardNamePt: String,
    val rank: CardRank,
    val inTransit: Boolean,
    val inspired: Boolean,
    val scheduledSlotLabels: List<String>,
    val markedForFreeDiscard: Boolean,
    val nextOpenPaidSlotIndex: Int?,
    val canPlay: Boolean,
    val playCostLabelPt: String,
    val playInvalidReasonPt: String?,
    val playConsequencePt: String,
    val canSendBridge: Boolean,
    val isBridgeCard: Boolean,
    val bridgeCostLabelPt: String,
    val bridgeInvalidReasonPt: String?,
    val bridgeConsequencePt: String,
    val canFreeMove: Boolean,
    val freeMoveInvalidReasonPt: String?,
    val canPaidMove: Boolean,
    val paidMoveInvalidReasonPt: String?,
    val bestMergeMoveOption: MoveDestinationOption?,
    val moveDestinations: List<MoveDestinationOption>,
    val canFreeDiscard: Boolean,
    val freeDiscardInvalidReasonPt: String?,
    val enemyTargetPreviews: List<LegalEnemyTargetPreview>,
    val promotionTargetPreviews: List<LegalPromotionTargetPreview>,
    val bridgeSummaryPt: String = "",
    // Paid-move destinations read on the hand right before the paid slot (moveDestinations follows the
    // move the UI offers first: M when available, otherwise the paid move).
    val paidMoveDestinations: List<MoveDestinationOption> = emptyList(),
    val playWarningPt: String? = null,
    val bridgeWarningPt: String? = null,
    val warningsPt: List<String> = emptyList(),
    // Legal ally targets for a hero-targeted play (Véu Bronze/Prata): standing heroes only.
    val allyTargetHeroIds: List<HeroId> = emptyList()
)
