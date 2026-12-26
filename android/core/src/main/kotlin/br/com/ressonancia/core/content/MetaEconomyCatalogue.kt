package br.com.ressonancia.core.content

import br.com.ressonancia.core.collection.DailyContractKind
import br.com.ressonancia.core.collection.DailyContractProgress
import kotlin.math.abs

enum class CosmeticSlot(val labelPt: String) {
    CARD_BACK("Verso de carta"),
    HERO_FRAME("Moldura de herói"),
    BRIDGE_TRAIL("Trilha da Ponte")
}

/** Item cosmético puro (zero vantagem em combate), comprável com Cinzas do Elo. */
data class CosmeticItem(
    val id: String,
    val slot: CosmeticSlot,
    val namePt: String,
    val descriptionPt: String,
    val emberPrice: Int,
    val accentHex: Long,
    val requiredBearerLevel: Int = 1
)

/** Marco do Passe do Elo Permanente (sem expiração / sem FOMO). */
data class EloPassMilestone(
    val level: Int,
    val xpRequired: Int,
    val freeTitlePt: String,
    val freeEmbers: Int,
    val freeDiamonds: Int = 0,
    val freeCosmeticId: String? = null,
    val premiumTitlePt: String,
    val premiumEmbers: Int,
    val premiumCosmeticId: String? = null
)

/** Dia da trilha de Streak Diário (D1–D7). */
data class DailyStreakDaySpec(
    val day: Int,
    val rewardEmbers: Int,
    val rewardPassXp: Int,
    val grantsShield: Boolean = false,
    val labelPt: String
)

enum class CardMasteryTier(val level: Int, val minUses: Int, val labelPt: String) {
    NONE(0, 0, "Base"),
    INICIADA(1, 5, "Iniciada"),
    FORJADA(2, 20, "Forjada"),
    LENDARIA(3, 50, "Lendária"),
    ETERNA(4, 100, "Eterna")
}

/**
 * Catálogo central da economia secundária (**Cinzas do Elo**), cosméticos, Passe do Elo Permanente,
 * Contratos Diários, Streak de 7 dias e Maestria de Carta.
 *
 * Preços em 3 degraus (Red-Team):
 * - Degrau 1 (150–250 Cinzas): acessíveis nas primeiras 2 jornadas.
 * - Degrau 2 (450–700 Cinzas): metas de médio prazo e slot de deck #4.
 * - Degrau 3 (1.200–2.000 Cinzas): metas de prestígio e ralo contínuo.
 */
object MetaEconomyCatalogue {
    const val TECHNIQUE_BUNDLE_FULL_DIAMONDS = 60
    const val TECHNIQUE_BUNDLE_PER_MISSING_DIAMONDS = 20
    const val CHRONICLE_CYCLE_BONUS_EMBERS = 200
    const val PROVA_OPTIMAL_BONUS_EMBERS = 30
    const val PROVA_COMPLETE_EMBERS = 20
    const val PROVA_COMPLETE_PASS_XP = 35
    const val COMBAT_WIN_BEARER_XP = 40
    const val COMBAT_WIN_HERO_XP = 35
    const val COMBAT_WIN_PASS_XP = 30
    const val JOURNEY_COMPLETE_BEARER_XP = 100
    const val JOURNEY_COMPLETE_PASS_XP = 80

    val deckSlotPricesEmbers: List<Int> = listOf(500, 800)

    val cosmetics: List<CosmeticItem> = listOf(
        // Degrau 1 (150–250 Cinzas)
        CosmeticItem(
            id = "back_brasa_antiga",
            slot = CosmeticSlot.CARD_BACK,
            namePt = "Verso Brasa Antiga",
            descriptionPt = "Laca escura com runas âmbar de Solvarra.",
            emberPrice = 150,
            accentHex = 0xFFD97736L
        ),
        CosmeticItem(
            id = "frame_bronze_vivo",
            slot = CosmeticSlot.HERO_FRAME,
            namePt = "Moldura Bronze Vivo",
            descriptionPt = "Aro forjado quente nos retratos da dupla.",
            emberPrice = 180,
            accentHex = 0xFFC58B4AL
        ),
        CosmeticItem(
            id = "trail_faisca_alba",
            slot = CosmeticSlot.BRIDGE_TRAIL,
            namePt = "Trilha Faísca da Alba",
            descriptionPt = "Centelhas douradas na travessia da Ponte.",
            emberPrice = 240,
            accentHex = 0xFFE9B949L
        ),
        // Degrau 2 (450–700 Cinzas)
        CosmeticItem(
            id = "back_geada_real",
            slot = CosmeticSlot.CARD_BACK,
            namePt = "Verso Geada Real",
            descriptionPt = "Cristal prateado com reflexo glacial.",
            emberPrice = 450,
            accentHex = 0xFF7DD3FCL,
            requiredBearerLevel = 2
        ),
        CosmeticItem(
            id = "frame_cobalto_elo",
            slot = CosmeticSlot.HERO_FRAME,
            namePt = "Moldura Cobalto do Elo",
            descriptionPt = "Brilho frio de estudiosa para Rhen e Ilsa.",
            emberPrice = 550,
            accentHex = 0xFF60A5FAL,
            requiredBearerLevel = 3
        ),
        CosmeticItem(
            id = "trail_aurora_ciano",
            slot = CosmeticSlot.BRIDGE_TRAIL,
            namePt = "Trilha Aurora Ciano",
            descriptionPt = "Arco elétrico de Voltéria ao enviar a Ponte.",
            emberPrice = 680,
            accentHex = 0xFF22D3EEL,
            requiredBearerLevel = 3
        ),
        // Degrau 3 (1.200–2.000 Cinzas)
        CosmeticItem(
            id = "back_sino_partido",
            slot = CosmeticSlot.CARD_BACK,
            namePt = "Verso Sino Partido",
            descriptionPt = "Relíquia dourada com selo do Alvorecer.",
            emberPrice = 1200,
            accentHex = 0xFFF5C542L,
            requiredBearerLevel = 5
        ),
        CosmeticItem(
            id = "frame_sol_absoluto",
            slot = CosmeticSlot.HERO_FRAME,
            namePt = "Moldura Sol Absoluto",
            descriptionPt = "Relevo solar de prestígio para a dupla.",
            emberPrice = 1500,
            accentHex = 0xFFFB923CL,
            requiredBearerLevel = 6
        ),
        CosmeticItem(
            id = "trail_ressonancia_dourada",
            slot = CosmeticSlot.BRIDGE_TRAIL,
            namePt = "Trilha Ressonância Dourada",
            descriptionPt = "Rastro duplo de brasa e cristal no elo.",
            emberPrice = 1900,
            accentHex = 0xFFFACC15L,
            requiredBearerLevel = 8
        )
    )

    private val cosmeticById: Map<String, CosmeticItem> = cosmetics.associateBy { it.id }

    fun cosmeticOf(id: String?): CosmeticItem? = id?.let { cosmeticById[it] }

    fun cosmeticsBySlot(slot: CosmeticSlot): List<CosmeticItem> = cosmetics.filter { it.slot == slot }

    /** Preço em Cinzas do próximo slot de deck extra (null se atingiu o teto). */
    fun nextDeckSlotPrice(extraUnlocked: Int): Int? = deckSlotPricesEmbers.getOrNull(extraUnlocked)

    /** Nível de maestria de uma carta pelos usos reais confirmados. */
    fun cardMasteryTier(uses: Int): CardMasteryTier =
        CardMasteryTier.entries.lastOrNull { uses >= it.minUses } ?: CardMasteryTier.NONE

    fun nextCardMasteryUses(uses: Int): Int? =
        CardMasteryTier.entries.firstOrNull { uses < it.minUses }?.minUses

    /** Trilha de Streak Diário (7 dias). */
    val dailyStreakRewards: List<DailyStreakDaySpec> = listOf(
        DailyStreakDaySpec(1, 25, 20, labelPt = "Dia 1"),
        DailyStreakDaySpec(2, 35, 25, labelPt = "Dia 2"),
        DailyStreakDaySpec(3, 50, 35, labelPt = "Dia 3"),
        DailyStreakDaySpec(4, 60, 40, grantsShield = true, labelPt = "Dia 4 · +Brasa"),
        DailyStreakDaySpec(5, 75, 45, labelPt = "Dia 5"),
        DailyStreakDaySpec(6, 90, 55, labelPt = "Dia 6"),
        DailyStreakDaySpec(7, 150, 100, labelPt = "Dia 7 · Grande Marco")
    )

    fun streakRewardForDay(streakDay: Int): DailyStreakDaySpec {
        val index = ((streakDay.coerceAtLeast(1) - 1) % dailyStreakRewards.size)
        return dailyStreakRewards[index]
    }

    /**
     * Passe do Elo Permanente (25 marcos, sem expiração nem FOMO).
     * Trilha gratuita dá Cinzas + marcos pontuais de Diamantes em múltiplos limpos de 20 ◆ + cosmético no nível 25.
     * Trilha Dourada fica como prévia na Onda 1 (compra BRL via Google Play Billing na Onda 2).
     */
    val eloPassMilestones: List<EloPassMilestone> = (1..25).map { level ->
        val xp = level * 100
        val freeDiamonds = if (level in listOf(5, 10, 15, 20, 25)) 20 else 0
        val freeEmbers = if (level % 5 == 0) 100 else 40 + (level / 5) * 15
        val freeCosmetic = if (level == 25) "back_sino_partido" else null
        val premiumCosmetic = when (level) {
            1 -> "frame_bronze_vivo"
            10 -> "trail_aurora_ciano"
            25 -> "trail_ressonancia_dourada"
            else -> null
        }
        EloPassMilestone(
            level = level,
            xpRequired = xp,
            freeTitlePt = when {
                freeCosmetic != null -> "Verso Sino Partido"
                freeDiamonds > 0 -> "+$freeDiamonds ◆ e +$freeEmbers Cinzas"
                else -> "+$freeEmbers Cinzas"
            },
            freeEmbers = freeEmbers,
            freeDiamonds = freeDiamonds,
            freeCosmeticId = freeCosmetic,
            premiumTitlePt = when {
                premiumCosmetic != null -> cosmeticOf(premiumCosmetic)?.namePt ?: "Cosmético Dourado"
                else -> "+${freeEmbers + 60} Cinzas"
            },
            premiumEmbers = freeEmbers + 60,
            premiumCosmeticId = premiumCosmetic
        )
    }

    fun passLevelForXp(xp: Int): Int =
        eloPassMilestones.lastOrNull { xp >= it.xpRequired }?.level ?: 0

    /** Gerador determinístico de 3 Contratos Diários por dia local (sem RNG global). */
    fun generateDailyContracts(epochDay: Long): List<DailyContractProgress> {
        val rot = abs(epochDay) % 3L
        val c1 = DailyContractProgress(
            id = "dc_${epochDay}_fights",
            kind = DailyContractKind.WIN_FIGHTS,
            titlePt = "Vença 2 lutas em qualquer era",
            target = 2,
            rewardEmbers = 45,
            rewardPassXp = 40
        )
        val c2 = when (rot) {
            0L -> DailyContractProgress(
                id = "dc_${epochDay}_clean",
                kind = DailyContractKind.CLEAN_VICTORY_A_PLUS,
                titlePt = "Conquiste 1 vitória com nota A ou S",
                target = 1,
                rewardEmbers = 55,
                rewardPassXp = 50
            )
            1L -> DailyContractProgress(
                id = "dc_${epochDay}_bridges",
                kind = DailyContractKind.PLAY_BRIDGES,
                titlePt = "Envie ou use 2 Pontes em combate",
                target = 2,
                rewardEmbers = 50,
                rewardPassXp = 45
            )
            else -> DailyContractProgress(
                id = "dc_${epochDay}_resonance",
                kind = DailyContractKind.TRIGGER_RESONANCE,
                titlePt = "Ative 1 Ressonância Dupla",
                target = 1,
                rewardEmbers = 60,
                rewardPassXp = 55
            )
        }
        val c3 = if (epochDay % 2L == 0L) {
            DailyContractProgress(
                id = "dc_${epochDay}_prova",
                kind = DailyContractKind.COMPLETE_PROVA,
                titlePt = "Conclua 1 Prova na jornada",
                target = 1,
                rewardEmbers = 55,
                rewardPassXp = 50
            )
        } else {
            DailyContractProgress(
                id = "dc_${epochDay}_act",
                kind = DailyContractKind.COMPLETE_ACT,
                titlePt = "Avance 2 atos numa jornada",
                target = 2,
                rewardEmbers = 50,
                rewardPassXp = 45
            )
        }
        return listOf(c1, c2, c3)
    }
}
