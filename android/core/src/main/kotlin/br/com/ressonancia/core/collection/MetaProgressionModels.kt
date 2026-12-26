@file:OptIn(ExperimentalSerializationApi::class)

package br.com.ressonancia.core.collection

import br.com.ressonancia.core.model.CardAbilityId
import br.com.ressonancia.core.model.HeroId
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable

/**
 * Classificação de desempenho de um combate ou jornada (Onda 1):
 * recompensa eficiência e execução limpa sem premiar stalling (Overkill não pontua).
 */
@Serializable
enum class CombatGrade(val labelPt: String, val multiplierPct: Int) {
    S("S", 150),
    A("A", 125),
    B("B", 100),
    C("C", 80)
}

/** Resultado detalhado da avaliação de um combate vencido. */
@Serializable
data class CombatGradeResult(
    val grade: CombatGrade,
    val baseEmbers: Int,
    val streakMultiplierPct: Int,
    val riftMultiplierPct: Int,
    val bonusEmbers: Int,
    val totalEmbers: Int,
    val reasonsPt: List<String>
)

/**
 * Calculadora pura e determinística da nota pós-combate e das **Cinzas do Elo**.
 *
 * Guardrails anti-frustração e anti-farm:
 * - Overkill NÃO pontua (evita stalling artificial em inimigos fracos).
 * - Se `retriesUsedInFight > 0`, a nota fica travada no máximo em [CombatGrade.B] e a Chama do Elo cai para 100%.
 * - Multiplicador de Chama linear com teto de +30% (130%).
 * - Multiplicador de Fenda cresce +10% por grau (até 200% na Fenda 10).
 */
object CombatGradeCalculator {
    const val BASE_EMBERS_COMMON = 15
    const val BASE_EMBERS_ELITE = 25
    const val BASE_EMBERS_BOSS = 45
    const val MICRO_BONUS_CAP_COMMON = 5
    const val MICRO_BONUS_CAP_HIGH = 10
    const val MAX_STREAK_BONUS_PCT = 30
    const val STREAK_STEP_PCT = 10
    const val RIFT_STEP_PCT = 10

    fun defaultTargetTurns(isElite: Boolean, isBoss: Boolean): Int = when {
        isBoss -> 6
        isElite -> 5
        else -> 4
    }

    fun streakMultiplierPct(eloStreak: Int): Int =
        100 + (eloStreak.coerceAtLeast(0) * STREAK_STEP_PCT).coerceAtMost(MAX_STREAK_BONUS_PCT)

    fun riftMultiplierPct(riftLevel: Int): Int =
        100 + (riftLevel.coerceIn(0, 10) * RIFT_STEP_PCT)

    fun evaluate(
        turnsTaken: Int,
        targetTurns: Int = defaultTargetTurns(isElite = false, isBoss = false),
        heroHpPctRemaining: Int,
        fallenCount: Int,
        retriesUsedInFight: Int,
        resonanceCount: Int,
        duoBreakCount: Int,
        isElite: Boolean,
        isBoss: Boolean,
        eloStreak: Int,
        riftLevel: Int
    ): CombatGradeResult {
        val reasons = mutableListOf<String>()
        var score = 0
        if (turnsTaken <= targetTurns) {
            score += 2
            reasons += "Ritmo rápido (${turnsTaken}t)"
        } else if (turnsTaken <= targetTurns + 2) {
            score += 1
        }
        if (fallenCount == 0) {
            score += 1
            reasons += "Sem quedas"
        }
        if (heroHpPctRemaining >= 70) {
            score += 1
            reasons += "Vida preservada ($heroHpPctRemaining%)"
        }
        if (resonanceCount > 0) {
            score += 1
            reasons += "Ressonância Dupla"
        }
        if (duoBreakCount > 0) {
            score += 1
            reasons += "Quebra em Dupla"
        }

        val rawGrade = when {
            score >= 4 && fallenCount == 0 -> CombatGrade.S
            score >= 3 && fallenCount == 0 -> CombatGrade.A
            score >= 1 || fallenCount <= 1 -> CombatGrade.B
            else -> CombatGrade.C
        }
        val grade = if (retriesUsedInFight > 0 && rawGrade.ordinal < CombatGrade.B.ordinal) {
            reasons += "Teto B (repetiu a luta)"
            CombatGrade.B
        } else {
            rawGrade
        }

        val base = when {
            isBoss -> BASE_EMBERS_BOSS
            isElite -> BASE_EMBERS_ELITE
            else -> BASE_EMBERS_COMMON
        }
        val microCap = if (isBoss || isElite) MICRO_BONUS_CAP_HIGH else MICRO_BONUS_CAP_COMMON
        val microBonus = ((if (turnsTaken <= targetTurns) 2 else 0) +
            (if (resonanceCount > 0) 3 else 0) +
            (if (duoBreakCount > 0) 3 else 0) +
            (if (fallenCount == 0 && heroHpPctRemaining >= 80) 2 else 0)).coerceAtMost(microCap)

        val effectiveStreakPct = if (retriesUsedInFight > 0) 100 else streakMultiplierPct(eloStreak)
        val riftPct = riftMultiplierPct(riftLevel)

        // Arredondamento inteiro explícito (sem float drift).
        val scaledBase = (base + microBonus) * grade.multiplierPct / 100
        val withStreak = scaledBase * effectiveStreakPct / 100
        val total = (withStreak * riftPct / 100).coerceAtLeast(1)

        return CombatGradeResult(
            grade = grade,
            baseEmbers = base,
            streakMultiplierPct = effectiveStreakPct,
            riftMultiplierPct = riftPct,
            bonusEmbers = microBonus,
            totalEmbers = total,
            reasonsPt = reasons
        )
    }
}

/** Preset nomeado de baralho salvo fora da luta (não altera o limite de 12 cartas em combate). */
@Serializable
data class SavedDeckPreset(
    val name: String,
    val abilities: List<CardAbilityId>,
    val bridge: CardAbilityId = CardAbilityId.PONTE_FLAMEJANTE
)

/** Tipos de contratos diários determinísticos (100% offline/local na Onda 1). */
@Serializable
enum class DailyContractKind {
    WIN_FIGHTS,
    CLEAN_VICTORY_A_PLUS,
    PLAY_BRIDGES,
    TRIGGER_RESONANCE,
    COMPLETE_PROVA,
    COMPLETE_ACT
}

@Serializable
data class DailyContractProgress(
    val id: String,
    val kind: DailyContractKind,
    val titlePt: String,
    val target: Int,
    val current: Int = 0,
    val rewardEmbers: Int,
    val rewardPassXp: Int,
    val claimed: Boolean = false
) {
    val isComplete: Boolean get() = current >= target
}

/**
 * Estado persistente de meta-progressão do perfil (Cinzas do Elo, Nível do Portador, Maestria de Herói/Carta,
 * Cosméticos visuais, Presets de deck, Streak/Contratos Diários, Passe do Elo Permanente e Escada da Fenda).
 *
 * Todos os campos possuem default e `@EncodeDefault(NEVER)` para compatibilidade total com perfis antigos.
 * Zero vantagem de combate em qualquer item pago ou cosmético.
 */
@Serializable
data class MetaProgressionState(
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val masteryEmbers: Int = 0,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val bearerXp: Int = 0,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val heroMasteryXp: Map<HeroId, Int> = emptyMap(),
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val cardMasteryUses: Map<CardAbilityId, Int> = emptyMap(),
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val unlockedCosmetics: Set<String> = emptySet(),
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val equippedCardBackId: String? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val equippedFrameId: String? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val equippedBridgeTrailId: String? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val savedDeckPresets: Map<HeroId, List<SavedDeckPreset>> = emptyMap(),
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val extraDeckSlotsUnlocked: Int = 0,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val dailyStreakDays: Int = 0,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val lastActiveEpochDay: Long? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val maxEpochDaySeen: Long = 0L,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val streakShields: Int = 0,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val streakClaimedEpochDay: Long? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val dailyContractsEpochDay: Long? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val dailyContracts: List<DailyContractProgress> = emptyList(),
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val eloPassXp: Int = 0,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val eloPassClaimedFreeMilestones: Set<Int> = emptySet(),
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val eloPassPremiumOwned: Boolean = false,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val eloPassClaimedPremiumMilestones: Set<Int> = emptySet(),
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val highestRiftClearedByEra: Map<String, Int> = emptyMap(),
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val completedChronicleCycles: Int = 0,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val claimedRiftFirstClears: Set<String> = emptySet(),
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val processedMetaGrantIds: Set<String> = emptySet(),
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val lastCombatGrade: CombatGrade? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val totalCombatsGraded: Int = 0,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val totalSGrades: Int = 0,
    /** Onda 2: Clube do Super Narrador ativo (assinatura verificada). */
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val clubSuperNarratorOwned: Boolean = false,
    /** Onda 2: versão do último snapshot sincronizado na nuvem (controle otimista de conflito). */
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val cloudSyncVersion: Long = 0L,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val lastCloudSyncEpochMs: Long = 0L,
    /** Onda 2: último epochDay confirmado pelo relógio do servidor. */
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val lastTrustedEpochDay: Long = 0L,
    /** Onda 2 / ECA Digital (Lei 15.211/2025): exigir confirmação extra antes de iniciar compra. */
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val parentalConfirmPurchases: Boolean = false
) {
    init {
        require(masteryEmbers >= 0) { "Cinzas do Elo não podem ser negativas ($masteryEmbers)." }
        require(bearerXp >= 0) { "XP do Portador não pode ser negativo ($bearerXp)." }
        require(extraDeckSlotsUnlocked >= 0) { "Slots extras inválidos ($extraDeckSlotsUnlocked)." }
    }

    /** Nível derivado do Portador (150 XP por nível, começando no Nível 1). */
    val bearerLevel: Int get() = 1 + (bearerXp / XP_PER_BEARER_LEVEL)

    /** XP dentro do nível atual (0..149). */
    val bearerXpIntoLevel: Int get() = bearerXp % XP_PER_BEARER_LEVEL

    fun heroLevel(heroId: HeroId): Int = 1 + ((heroMasteryXp[heroId] ?: 0) / XP_PER_HERO_LEVEL)

    fun heroXpIntoLevel(heroId: HeroId): Int = (heroMasteryXp[heroId] ?: 0) % XP_PER_HERO_LEVEL

    fun maxDeckPresetsPerHero(): Int = FREE_DECK_PRESETS_PER_HERO + extraDeckSlotsUnlocked

    fun highestRiftCleared(eraId: String): Int = highestRiftClearedByEra[eraId] ?: 0

    companion object {
        const val XP_PER_BEARER_LEVEL = 150
        const val XP_PER_HERO_LEVEL = 120
        const val FREE_DECK_PRESETS_PER_HERO = 3
        const val MAX_EXTRA_DECK_SLOTS = 2
    }
}
