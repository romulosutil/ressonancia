package br.com.ressonancia.core.collection

import br.com.ressonancia.core.content.CosmeticSlot
import br.com.ressonancia.core.content.MetaEconomyCatalogue
import br.com.ressonancia.core.content.RiftEscalationCatalogue
import br.com.ressonancia.core.model.CardAbilityId
import br.com.ressonancia.core.model.HeroId

enum class MetaActionStatus {
    SUCCESS,
    ALREADY_PROCESSED,
    INSUFFICIENT_EMBERS,
    ALREADY_OWNED,
    LEVEL_TOO_LOW,
    NOT_FOUND,
    NOT_READY,
    INVALID
}

data class MetaActionOutcome(
    val collection: PlayerCollection,
    val status: MetaActionStatus,
    val embersDelta: Int = 0,
    val diamondsDelta: Int = 0,
    val messagePt: String = ""
)

/**
 * Motor puro, determinístico e idempotente para todas as operações de meta-progressão (Onda 1):
 * - Cinzas do Elo, Nível do Portador, Maestria de Herói e Carta;
 * - Contratos Diários determinísticos e Streak de 7 dias com Brasa de Proteção e proteção `maxEpochDaySeen`;
 * - Passe do Elo Permanente (sem expiração/FOMO);
 * - Cosméticos visíveis (Verso, Moldura, Trilha da Ponte) e Presets de Deck salvos;
 * - Escada da Fenda (1ª conclusão paga Diamantes em múltiplos limpos) e Ciclos da Crônica.
 */
object MetaProgressionEngine {

    /** Garante que os 3 contratos do dia [epochDay] estejam inicializados e protege contra retrocesso de relógio. */
    fun ensureDailyState(collection: PlayerCollection, epochDay: Long): PlayerCollection {
        val m = collection.meta
        val safeDay = maxOf(epochDay, m.maxEpochDaySeen)
        val contractsUpToDate = m.dailyContractsEpochDay == safeDay && m.dailyContracts.isNotEmpty()
        val nextContracts = if (contractsUpToDate) m.dailyContracts else MetaEconomyCatalogue.generateDailyContracts(safeDay)
        val nextMeta = m.copy(
            maxEpochDaySeen = safeDay,
            dailyContractsEpochDay = safeDay,
            dailyContracts = nextContracts
        )
        return if (nextMeta == m) collection else collection.copy(meta = nextMeta)
    }

    /**
     * Registra uma vitória de combate na meta-progressão (idempotente por [grantId]):
     * credita Cinzas do Elo, XP de Portador/Herói/Passe, usos de Maestria das cartas no deck e avança Contratos Diários.
     */
    fun recordCombatVictory(
        collection: PlayerCollection,
        grantId: String,
        epochDay: Long,
        gradeResult: CombatGradeResult,
        embersToCreditNow: Int,
        usedCardsByHero: Map<HeroId, List<CardAbilityId>>,
        bridgesPlayed: Int,
        resonancesTriggered: Int
    ): MetaActionOutcome {
        if (grantId in collection.meta.processedMetaGrantIds) {
            return MetaActionOutcome(collection, MetaActionStatus.ALREADY_PROCESSED)
        }
        val synced = ensureDailyState(collection, epochDay)
        val m = synced.meta
        val safeEmbers = embersToCreditNow.coerceAtLeast(0)
        val nextHeroXp = m.heroMasteryXp.toMutableMap()
        val nextCardUses = m.cardMasteryUses.toMutableMap()
        for (hero in HeroId.entries) {
            nextHeroXp[hero] = (nextHeroXp[hero] ?: 0) + MetaEconomyCatalogue.COMBAT_WIN_HERO_XP
            for (card in usedCardsByHero[hero].orEmpty().distinct()) {
                nextCardUses[card] = (nextCardUses[card] ?: 0) + 1
            }
        }
        val isCleanAPlus = gradeResult.grade == CombatGrade.S || gradeResult.grade == CombatGrade.A
        val updatedContracts = m.dailyContracts.map { c ->
            if (c.claimed) c else when (c.kind) {
                DailyContractKind.WIN_FIGHTS -> c.copy(current = (c.current + 1).coerceAtMost(c.target))
                DailyContractKind.CLEAN_VICTORY_A_PLUS -> if (isCleanAPlus) c.copy(current = (c.current + 1).coerceAtMost(c.target)) else c
                DailyContractKind.PLAY_BRIDGES -> if (bridgesPlayed > 0) c.copy(current = (c.current + bridgesPlayed).coerceAtMost(c.target)) else c
                DailyContractKind.TRIGGER_RESONANCE -> if (resonancesTriggered > 0) c.copy(current = (c.current + resonancesTriggered).coerceAtMost(c.target)) else c
                DailyContractKind.COMPLETE_PROVA, DailyContractKind.COMPLETE_ACT -> c
            }
        }
        val nextMeta = m.copy(
            masteryEmbers = m.masteryEmbers + safeEmbers,
            bearerXp = m.bearerXp + MetaEconomyCatalogue.COMBAT_WIN_BEARER_XP,
            heroMasteryXp = nextHeroXp,
            cardMasteryUses = nextCardUses,
            eloPassXp = m.eloPassXp + MetaEconomyCatalogue.COMBAT_WIN_PASS_XP,
            dailyContracts = updatedContracts,
            lastCombatGrade = gradeResult.grade,
            totalCombatsGraded = m.totalCombatsGraded + 1,
            totalSGrades = m.totalSGrades + if (gradeResult.grade == CombatGrade.S) 1 else 0,
            processedMetaGrantIds = m.processedMetaGrantIds + grantId
        )
        return MetaActionOutcome(
            collection = synced.copy(meta = nextMeta),
            status = MetaActionStatus.SUCCESS,
            embersDelta = safeEmbers,
            messagePt = "Nota ${gradeResult.grade.labelPt} · +$safeEmbers Cinzas do Elo"
        )
    }

    /** Registra avanço de ato nos contratos diários (idempotente por [grantId]). */
    fun recordActAdvanced(collection: PlayerCollection, grantId: String, epochDay: Long): PlayerCollection {
        if (grantId in collection.meta.processedMetaGrantIds) return collection
        val synced = ensureDailyState(collection, epochDay)
        val updatedContracts = synced.meta.dailyContracts.map { c ->
            if (!c.claimed && c.kind == DailyContractKind.COMPLETE_ACT) c.copy(current = (c.current + 1).coerceAtMost(c.target)) else c
        }
        return synced.copy(
            meta = synced.meta.copy(
                dailyContracts = updatedContracts,
                processedMetaGrantIds = synced.meta.processedMetaGrantIds + grantId
            )
        )
    }

    /** Registra conclusão de Prova (idempotente por [grantId]). */
    fun recordProvaCompleted(collection: PlayerCollection, grantId: String, epochDay: Long, optimal: Boolean = false): MetaActionOutcome {
        if (grantId in collection.meta.processedMetaGrantIds) {
            return MetaActionOutcome(collection, MetaActionStatus.ALREADY_PROCESSED)
        }
        val synced = ensureDailyState(collection, epochDay)
        val embers = MetaEconomyCatalogue.PROVA_COMPLETE_EMBERS + if (optimal) MetaEconomyCatalogue.PROVA_OPTIMAL_BONUS_EMBERS else 0
        val updatedContracts = synced.meta.dailyContracts.map { c ->
            if (!c.claimed && c.kind == DailyContractKind.COMPLETE_PROVA) c.copy(current = (c.current + 1).coerceAtMost(c.target)) else c
        }
        val nextMeta = synced.meta.copy(
            masteryEmbers = synced.meta.masteryEmbers + embers,
            eloPassXp = synced.meta.eloPassXp + MetaEconomyCatalogue.PROVA_COMPLETE_PASS_XP,
            dailyContracts = updatedContracts,
            processedMetaGrantIds = synced.meta.processedMetaGrantIds + grantId
        )
        return MetaActionOutcome(synced.copy(meta = nextMeta), MetaActionStatus.SUCCESS, embersDelta = embers)
    }

    /** Registra conclusão de jornada inteira: libera o Pote da Jornada, credita XP e paga 1ª conclusão da Fenda. */
    fun recordJourneyCompleted(
        collection: PlayerCollection,
        grantId: String,
        eraId: String,
        riftLevel: Int,
        emberPotReleased: Int
    ): MetaActionOutcome {
        if (grantId in collection.meta.processedMetaGrantIds) {
            return MetaActionOutcome(collection, MetaActionStatus.ALREADY_PROCESSED)
        }
        val m = collection.meta
        val safePot = emberPotReleased.coerceAtLeast(0)
        val clampedRift = riftLevel.coerceIn(RiftEscalationCatalogue.MIN_RIFT_LEVEL, RiftEscalationCatalogue.MAX_RIFT_LEVEL)
        val prevBest = m.highestRiftCleared(eraId)
        val nextBest = maxOf(prevBest, clampedRift)
        val riftKey = "$eraId:rift:$clampedRift"
        val riftDiamonds = if (clampedRift > 0 && riftKey !in m.claimedRiftFirstClears) {
            RiftEscalationCatalogue.specOf(clampedRift).firstClearDiamonds
        } else 0
        val nextClaimedRifts = if (riftDiamonds > 0) m.claimedRiftFirstClears + riftKey else m.claimedRiftFirstClears
        val nextMeta = m.copy(
            masteryEmbers = m.masteryEmbers + safePot,
            bearerXp = m.bearerXp + MetaEconomyCatalogue.JOURNEY_COMPLETE_BEARER_XP,
            eloPassXp = m.eloPassXp + MetaEconomyCatalogue.JOURNEY_COMPLETE_PASS_XP,
            highestRiftClearedByEra = m.highestRiftClearedByEra + (eraId to nextBest),
            claimedRiftFirstClears = nextClaimedRifts,
            processedMetaGrantIds = m.processedMetaGrantIds + grantId
        )
        return MetaActionOutcome(
            collection = collection.copy(diamonds = collection.diamonds + riftDiamonds, meta = nextMeta),
            status = MetaActionStatus.SUCCESS,
            embersDelta = safePot,
            diamondsDelta = riftDiamonds,
            messagePt = buildString {
                if (safePot > 0) append("+$safePot Cinzas do Pote")
                if (riftDiamonds > 0) {
                    if (isNotEmpty()) append(" · ")
                    append("+$riftDiamonds ◆ (1ª vez na Fenda $clampedRift)")
                }
            }
        )
    }

    /** Resgata a recompensa diária de Streak (com Brasa de Proteção e proteção anti-retrocesso). */
    fun claimDailyStreak(collection: PlayerCollection, epochDay: Long): MetaActionOutcome {
        val synced = ensureDailyState(collection, epochDay)
        val m = synced.meta
        val safeDay = maxOf(epochDay, m.maxEpochDaySeen)
        if (m.streakClaimedEpochDay == safeDay) {
            return MetaActionOutcome(synced, MetaActionStatus.ALREADY_PROCESSED)
        }
        val last = m.lastActiveEpochDay
        var shields = m.streakShields
        val nextStreakDay = when {
            last == null -> 1
            safeDay == last -> m.dailyStreakDays.coerceAtLeast(1)
            safeDay == last + 1L -> m.dailyStreakDays + 1
            safeDay == last + 2L && shields > 0 -> {
                shields -= 1
                m.dailyStreakDays + 1
            }
            safeDay == last + 2L -> (m.dailyStreakDays - 1).coerceAtLeast(1)
            else -> 1
        }
        val spec = MetaEconomyCatalogue.streakRewardForDay(nextStreakDay)
        if (spec.grantsShield) shields += 1
        val nextMeta = m.copy(
            masteryEmbers = m.masteryEmbers + spec.rewardEmbers,
            eloPassXp = m.eloPassXp + spec.rewardPassXp,
            dailyStreakDays = nextStreakDay,
            lastActiveEpochDay = safeDay,
            maxEpochDaySeen = safeDay,
            streakShields = shields,
            streakClaimedEpochDay = safeDay
        )
        return MetaActionOutcome(
            collection = synced.copy(meta = nextMeta),
            status = MetaActionStatus.SUCCESS,
            embersDelta = spec.rewardEmbers,
            messagePt = "${spec.labelPt}: +${spec.rewardEmbers} Cinzas e +${spec.rewardPassXp} XP do Passe"
        )
    }

    /** Resgata um Contrato Diário concluído. */
    fun claimDailyContract(collection: PlayerCollection, contractId: String): MetaActionOutcome {
        val m = collection.meta
        val target = m.dailyContracts.firstOrNull { it.id == contractId }
            ?: return MetaActionOutcome(collection, MetaActionStatus.NOT_FOUND)
        if (target.claimed) return MetaActionOutcome(collection, MetaActionStatus.ALREADY_PROCESSED)
        if (!target.isComplete) return MetaActionOutcome(collection, MetaActionStatus.NOT_READY)
        val updated = m.dailyContracts.map { if (it.id == contractId) it.copy(claimed = true) else it }
        val nextMeta = m.copy(
            masteryEmbers = m.masteryEmbers + target.rewardEmbers,
            eloPassXp = m.eloPassXp + target.rewardPassXp,
            dailyContracts = updated
        )
        return MetaActionOutcome(
            collection = collection.copy(meta = nextMeta),
            status = MetaActionStatus.SUCCESS,
            embersDelta = target.rewardEmbers,
            messagePt = "Contrato concluído: +${target.rewardEmbers} Cinzas"
        )
    }

    /** Resgata um marco gratuito (ou dourado, se possuído) do Passe do Elo Permanente. */
    fun claimEloPassMilestone(collection: PlayerCollection, level: Int, premium: Boolean = false): MetaActionOutcome {
        val milestone = MetaEconomyCatalogue.eloPassMilestones.firstOrNull { it.level == level }
            ?: return MetaActionOutcome(collection, MetaActionStatus.NOT_FOUND)
        val m = collection.meta
        if (m.eloPassXp < milestone.xpRequired) return MetaActionOutcome(collection, MetaActionStatus.NOT_READY)
        if (premium) {
            if (!m.eloPassPremiumOwned) return MetaActionOutcome(collection, MetaActionStatus.INVALID, messagePt = "Trilha Dourada ainda não ativa.")
            if (level in m.eloPassClaimedPremiumMilestones) return MetaActionOutcome(collection, MetaActionStatus.ALREADY_PROCESSED)
            val nextCosmetics = milestone.premiumCosmeticId?.let { m.unlockedCosmetics + it } ?: m.unlockedCosmetics
            val nextMeta = m.copy(
                masteryEmbers = m.masteryEmbers + milestone.premiumEmbers,
                unlockedCosmetics = nextCosmetics,
                eloPassClaimedPremiumMilestones = m.eloPassClaimedPremiumMilestones + level
            )
            return MetaActionOutcome(collection.copy(meta = nextMeta), MetaActionStatus.SUCCESS, embersDelta = milestone.premiumEmbers)
        } else {
            if (level in m.eloPassClaimedFreeMilestones) return MetaActionOutcome(collection, MetaActionStatus.ALREADY_PROCESSED)
            val nextCosmetics = milestone.freeCosmeticId?.let { m.unlockedCosmetics + it } ?: m.unlockedCosmetics
            val nextMeta = m.copy(
                masteryEmbers = m.masteryEmbers + milestone.freeEmbers,
                unlockedCosmetics = nextCosmetics,
                eloPassClaimedFreeMilestones = m.eloPassClaimedFreeMilestones + level
            )
            return MetaActionOutcome(
                collection = collection.copy(diamonds = collection.diamonds + milestone.freeDiamonds, meta = nextMeta),
                status = MetaActionStatus.SUCCESS,
                embersDelta = milestone.freeEmbers,
                diamondsDelta = milestone.freeDiamonds,
                messagePt = "Marco $level: ${milestone.freeTitlePt}"
            )
        }
    }

    /** Compra um cosmético usando exclusivamente Cinzas do Elo (zero P2W). */
    fun purchaseCosmetic(collection: PlayerCollection, cosmeticId: String): MetaActionOutcome {
        val item = MetaEconomyCatalogue.cosmeticOf(cosmeticId)
            ?: return MetaActionOutcome(collection, MetaActionStatus.NOT_FOUND)
        val m = collection.meta
        if (cosmeticId in m.unlockedCosmetics) return MetaActionOutcome(collection, MetaActionStatus.ALREADY_OWNED)
        if (m.bearerLevel < item.requiredBearerLevel) {
            return MetaActionOutcome(collection, MetaActionStatus.LEVEL_TOO_LOW, messagePt = "Exige Nível de Portador ${item.requiredBearerLevel}.")
        }
        if (m.masteryEmbers < item.emberPrice) {
            return MetaActionOutcome(collection, MetaActionStatus.INSUFFICIENT_EMBERS, messagePt = "Faltam ${item.emberPrice - m.masteryEmbers} Cinzas do Elo.")
        }
        val equipped = when (item.slot) {
            CosmeticSlot.CARD_BACK -> m.copy(equippedCardBackId = cosmeticId)
            CosmeticSlot.HERO_FRAME -> m.copy(equippedFrameId = cosmeticId)
            CosmeticSlot.BRIDGE_TRAIL -> m.copy(equippedBridgeTrailId = cosmeticId)
        }
        val nextMeta = equipped.copy(
            masteryEmbers = m.masteryEmbers - item.emberPrice,
            unlockedCosmetics = m.unlockedCosmetics + cosmeticId
        )
        return MetaActionOutcome(
            collection = collection.copy(meta = nextMeta),
            status = MetaActionStatus.SUCCESS,
            embersDelta = -item.emberPrice,
            messagePt = "${item.namePt} desbloqueado e equipado!"
        )
    }

    /** Equipa um cosmético já desbloqueado (ou null para voltar ao padrão). */
    fun equipCosmetic(collection: PlayerCollection, slot: CosmeticSlot, cosmeticId: String?): MetaActionOutcome {
        val m = collection.meta
        if (cosmeticId != null) {
            val item = MetaEconomyCatalogue.cosmeticOf(cosmeticId) ?: return MetaActionOutcome(collection, MetaActionStatus.NOT_FOUND)
            if (item.slot != slot || cosmeticId !in m.unlockedCosmetics) return MetaActionOutcome(collection, MetaActionStatus.INVALID)
        }
        val nextMeta = when (slot) {
            CosmeticSlot.CARD_BACK -> m.copy(equippedCardBackId = cosmeticId)
            CosmeticSlot.HERO_FRAME -> m.copy(equippedFrameId = cosmeticId)
            CosmeticSlot.BRIDGE_TRAIL -> m.copy(equippedBridgeTrailId = cosmeticId)
        }
        return MetaActionOutcome(collection.copy(meta = nextMeta), MetaActionStatus.SUCCESS)
    }

    /** Desbloqueia um preset de deck extra usando exclusivamente Cinzas do Elo. */
    fun unlockExtraDeckSlot(collection: PlayerCollection): MetaActionOutcome {
        val m = collection.meta
        val price = MetaEconomyCatalogue.nextDeckSlotPrice(m.extraDeckSlotsUnlocked)
            ?: return MetaActionOutcome(collection, MetaActionStatus.ALREADY_OWNED, messagePt = "Limite máximo de slots atingido.")
        if (m.masteryEmbers < price) {
            return MetaActionOutcome(collection, MetaActionStatus.INSUFFICIENT_EMBERS, messagePt = "Faltam ${price - m.masteryEmbers} Cinzas.")
        }
        val nextMeta = m.copy(
            masteryEmbers = m.masteryEmbers - price,
            extraDeckSlotsUnlocked = m.extraDeckSlotsUnlocked + 1
        )
        return MetaActionOutcome(
            collection = collection.copy(meta = nextMeta),
            status = MetaActionStatus.SUCCESS,
            embersDelta = -price,
            messagePt = "Novo slot de baralho desbloqueado!"
        )
    }

    /** Salva um preset nomeado para [heroId] respeitando o limite de slots do perfil. */
    fun saveDeckPreset(collection: PlayerCollection, heroId: HeroId, preset: SavedDeckPreset): MetaActionOutcome {
        val m = collection.meta
        val current = m.savedDeckPresets[heroId].orEmpty().toMutableList()
        val existingIndex = current.indexOfFirst { it.name.equals(preset.name, ignoreCase = true) }
        if (existingIndex >= 0) {
            current[existingIndex] = preset
        } else {
            if (current.size >= m.maxDeckPresetsPerHero()) {
                return MetaActionOutcome(collection, MetaActionStatus.INVALID, messagePt = "Sem slots livres. Desbloqueie um slot extra com Cinzas.")
            }
            current += preset
        }
        val nextMeta = m.copy(savedDeckPresets = m.savedDeckPresets + (heroId to current))
        return MetaActionOutcome(collection.copy(meta = nextMeta), MetaActionStatus.SUCCESS, messagePt = "Baralho \"${preset.name}\" salvo.")
    }

    /** Premia um ciclo completo da Crônica antes de reescrevê-la. */
    fun recordChronicleCycle(collection: PlayerCollection, cycleKey: String): MetaActionOutcome {
        if (cycleKey in collection.meta.processedMetaGrantIds) {
            return MetaActionOutcome(collection, MetaActionStatus.ALREADY_PROCESSED)
        }
        val m = collection.meta
        val bonus = MetaEconomyCatalogue.CHRONICLE_CYCLE_BONUS_EMBERS
        val nextMeta = m.copy(
            masteryEmbers = m.masteryEmbers + bonus,
            completedChronicleCycles = m.completedChronicleCycles + 1,
            processedMetaGrantIds = m.processedMetaGrantIds + cycleKey
        )
        return MetaActionOutcome(
            collection = collection.copy(meta = nextMeta),
            status = MetaActionStatus.SUCCESS,
            embersDelta = bonus,
            messagePt = "Ciclo da Crônica registrado! +$bonus Cinzas do Elo"
        )
    }

    /** Onda 2: ativa permanentemente a Trilha Dourada do Passe do Elo após verificação da compra. */
    fun activateEloPassPremium(collection: PlayerCollection, grantId: String): MetaActionOutcome {
        if (grantId in collection.meta.processedMetaGrantIds || collection.meta.eloPassPremiumOwned) {
            return MetaActionOutcome(collection, MetaActionStatus.ALREADY_PROCESSED, messagePt = "Passe Dourado já está ativo.")
        }
        val nextMeta = collection.meta.copy(
            eloPassPremiumOwned = true,
            processedMetaGrantIds = collection.meta.processedMetaGrantIds + grantId
        )
        return MetaActionOutcome(
            collection = collection.copy(meta = nextMeta),
            status = MetaActionStatus.SUCCESS,
            messagePt = "Trilha Dourada do Passe do Elo ativada permanentemente!"
        )
    }

    /** Onda 2: ativa o Clube do Super Narrador após verificação de assinatura. */
    fun activateClubSuperNarrator(collection: PlayerCollection, grantId: String): MetaActionOutcome {
        if (grantId in collection.meta.processedMetaGrantIds && collection.meta.clubSuperNarratorOwned) {
            return MetaActionOutcome(collection, MetaActionStatus.ALREADY_PROCESSED, messagePt = "Clube do Super Narrador já ativo.")
        }
        val nextMeta = collection.meta.copy(
            clubSuperNarratorOwned = true,
            processedMetaGrantIds = collection.meta.processedMetaGrantIds + grantId
        )
        return MetaActionOutcome(
            collection = collection.copy(meta = nextMeta),
            status = MetaActionStatus.SUCCESS,
            messagePt = "Clube do Super Narrador ativado!"
        )
    }

    /** Onda 2 / ECA Digital: liga/desliga confirmação parental adicional antes de abrir a loja externa. */
    fun setParentalPurchaseGuard(collection: PlayerCollection, enabled: Boolean): PlayerCollection =
        collection.copy(meta = collection.meta.copy(parentalConfirmPurchases = enabled))

    /** Onda 2: avança de forma monotônica o último dia confiável informado pelo servidor. */
    fun applyTrustedEpochDay(collection: PlayerCollection, trustedEpochDay: Long): PlayerCollection {
        val m = collection.meta
        if (trustedEpochDay <= m.lastTrustedEpochDay && trustedEpochDay <= m.maxEpochDaySeen) return collection
        return collection.copy(
            meta = m.copy(
                lastTrustedEpochDay = maxOf(m.lastTrustedEpochDay, trustedEpochDay),
                maxEpochDaySeen = maxOf(m.maxEpochDaySeen, trustedEpochDay)
            )
        )
    }
}
