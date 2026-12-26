package br.com.ressonancia.core.content

/**
 * Especificação de um grau da **Escada da Fenda (Ascensão)**.
 *
 * - Grau `0`: Jornada Padrão acessível (retry ilimitado grátis, sem Cicatriz; retry apenas apaga a Chama do Elo e limita a nota a B).
 * - Graus `1..10`: punições crescentes reais e recompensas proporcionais em Cinzas do Elo e Diamantes de primeira conclusão.
 */
data class RiftTierSpec(
    val level: Int,
    val namePt: String,
    val enemyHpBonusPct: Int,
    val furyStartTurnOverride: Int?,
    val bossOpeningChargeBonus: Int,
    val fallenRecoveryPctOverride: Int?,
    val retryScarHpPenaltyPct: Int,
    val retryReducesPerkOffer: Boolean,
    val retriesAllowed: Int?,
    val emberMultiplierPct: Int,
    val firstClearDiamonds: Int,
    val summaryPt: String
) {
    val allowsUnlimitedRetries: Boolean get() = retriesAllowed == null
}

object RiftEscalationCatalogue {
    const val MIN_RIFT_LEVEL = 0
    const val MAX_RIFT_LEVEL = 10

    val tiers: List<RiftTierSpec> = listOf(
        RiftTierSpec(
            level = 0,
            namePt = "Jornada Padrão",
            enemyHpBonusPct = 0,
            furyStartTurnOverride = null,
            bossOpeningChargeBonus = 0,
            fallenRecoveryPctOverride = null,
            retryScarHpPenaltyPct = 0,
            retryReducesPerkOffer = false,
            retriesAllowed = null,
            emberMultiplierPct = 100,
            firstClearDiamonds = 0,
            summaryPt = "Repetir luta é grátis, mas apaga a Chama do Elo e trava a nota em B."
        ),
        RiftTierSpec(
            level = 1,
            namePt = "Fenda I · Brasa Densa",
            enemyHpBonusPct = 15,
            furyStartTurnOverride = null,
            bossOpeningChargeBonus = 0,
            fallenRecoveryPctOverride = null,
            retryScarHpPenaltyPct = 0,
            retryReducesPerkOffer = false,
            retriesAllowed = null,
            emberMultiplierPct = 110,
            firstClearDiamonds = 10,
            summaryPt = "Inimigos +15% Vida · +10% Cinzas · +10 ◆ na 1ª conclusão."
        ),
        RiftTierSpec(
            level = 2,
            namePt = "Fenda II · Eco Persistente",
            enemyHpBonusPct = 25,
            furyStartTurnOverride = null,
            bossOpeningChargeBonus = 0,
            fallenRecoveryPctOverride = null,
            retryScarHpPenaltyPct = 0,
            retryReducesPerkOffer = false,
            retriesAllowed = null,
            emberMultiplierPct = 120,
            firstClearDiamonds = 10,
            summaryPt = "Inimigos +25% Vida · +20% Cinzas · +10 ◆ na 1ª conclusão."
        ),
        RiftTierSpec(
            level = 3,
            namePt = "Fenda III · Cicatriz",
            enemyHpBonusPct = 25,
            furyStartTurnOverride = null,
            bossOpeningChargeBonus = 0,
            fallenRecoveryPctOverride = null,
            retryScarHpPenaltyPct = 15,
            retryReducesPerkOffer = true,
            retriesAllowed = 2,
            emberMultiplierPct = 130,
            firstClearDiamonds = 10,
            summaryPt = "Repetir dá Cicatriz (−15% Vida máx.) e bênçãos 3→2 · máx. 2 retries."
        ),
        RiftTierSpec(
            level = 4,
            namePt = "Fenda IV · Peso das Cinzas",
            enemyHpBonusPct = 30,
            furyStartTurnOverride = null,
            bossOpeningChargeBonus = 0,
            fallenRecoveryPctOverride = null,
            retryScarHpPenaltyPct = 15,
            retryReducesPerkOffer = true,
            retriesAllowed = 2,
            emberMultiplierPct = 140,
            firstClearDiamonds = 10,
            summaryPt = "Inimigos +30% Vida · Cicatriz no retry · +40% Cinzas."
        ),
        RiftTierSpec(
            level = 5,
            namePt = "Fenda V · Fôlego Curto",
            enemyHpBonusPct = 30,
            furyStartTurnOverride = null,
            bossOpeningChargeBonus = 0,
            fallenRecoveryPctOverride = 1,
            retryScarHpPenaltyPct = 15,
            retryReducesPerkOffer = true,
            retriesAllowed = 1,
            emberMultiplierPct = 150,
            firstClearDiamonds = 10,
            summaryPt = "Caído volta com 1 de Vida · máx. 1 retry · +50% Cinzas."
        ),
        RiftTierSpec(
            level = 6,
            namePt = "Fenda VI · Lâmina Dura",
            enemyHpBonusPct = 35,
            furyStartTurnOverride = null,
            bossOpeningChargeBonus = 0,
            fallenRecoveryPctOverride = 1,
            retryScarHpPenaltyPct = 15,
            retryReducesPerkOffer = true,
            retriesAllowed = 1,
            emberMultiplierPct = 160,
            firstClearDiamonds = 10,
            summaryPt = "Inimigos +35% Vida · caído volta com 1 HP · +60% Cinzas."
        ),
        RiftTierSpec(
            level = 7,
            namePt = "Fenda VII · Carga Antecipada",
            enemyHpBonusPct = 35,
            furyStartTurnOverride = null,
            bossOpeningChargeBonus = 1,
            fallenRecoveryPctOverride = 1,
            retryScarHpPenaltyPct = 15,
            retryReducesPerkOffer = true,
            retriesAllowed = 1,
            emberMultiplierPct = 170,
            firstClearDiamonds = 10,
            summaryPt = "Chefe abre com +1 Carga · máx. 1 retry · +70% Cinzas."
        ),
        RiftTierSpec(
            level = 8,
            namePt = "Fenda VIII · Pressão do Sino",
            enemyHpBonusPct = 40,
            furyStartTurnOverride = 9,
            bossOpeningChargeBonus = 1,
            fallenRecoveryPctOverride = 1,
            retryScarHpPenaltyPct = 15,
            retryReducesPerkOffer = true,
            retriesAllowed = 1,
            emberMultiplierPct = 180,
            firstClearDiamonds = 10,
            summaryPt = "Inimigos +40% Vida · Fúria no Turno 9 · +80% Cinzas."
        ),
        RiftTierSpec(
            level = 9,
            namePt = "Fenda IX · Sem Retorno",
            enemyHpBonusPct = 45,
            furyStartTurnOverride = 8,
            bossOpeningChargeBonus = 1,
            fallenRecoveryPctOverride = 1,
            retryScarHpPenaltyPct = 15,
            retryReducesPerkOffer = true,
            retriesAllowed = 0,
            emberMultiplierPct = 190,
            firstClearDiamonds = 10,
            summaryPt = "0 retries · Fúria no Turno 8 · +90% Cinzas."
        ),
        RiftTierSpec(
            level = 10,
            namePt = "Fenda X · Fenda Perpétua",
            enemyHpBonusPct = 50,
            furyStartTurnOverride = 8,
            bossOpeningChargeBonus = 1,
            fallenRecoveryPctOverride = 1,
            retryScarHpPenaltyPct = 15,
            retryReducesPerkOffer = true,
            retriesAllowed = 0,
            emberMultiplierPct = 200,
            firstClearDiamonds = 10,
            summaryPt = "0 retries · Inimigos +50% Vida · Fúria T8 · 2× Cinzas e Selo Perpétuo."
        )
    )

    fun specOf(level: Int): RiftTierSpec = tiers[level.coerceIn(MIN_RIFT_LEVEL, MAX_RIFT_LEVEL)]

    /** Total de Diamantes de 1ª conclusão na Escada da Fenda (graus 1..10 = 100 ◆). */
    val totalFirstClearDiamonds: Int = tiers.sumOf { it.firstClearDiamonds }

    /** Aplica o bônus percentual de HP da Fenda sem afetar o grau 0. */
    fun scaleEnemyHp(baseHp: Int, level: Int): Int {
        val bonus = specOf(level).enemyHpBonusPct
        if (bonus <= 0) return baseHp
        return baseHp * (100 + bonus) / 100
    }

    /** Aplica a penalidade acumulada de Cicatrizes ao HP máximo do herói (piso >= 50%). */
    fun applyScarPenalty(maxHp: Int, scarStacks: Int, level: Int): Int {
        if (scarStacks <= 0 || level <= 0) return maxHp
        val pct = (scarStacks * specOf(level).retryScarHpPenaltyPct).coerceAtMost(50)
        return (maxHp * (100 - pct) / 100).coerceAtLeast(maxHp / 2).coerceAtLeast(1)
    }
}
