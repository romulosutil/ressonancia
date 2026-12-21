package br.com.ressonancia.prototype.ui.vfx

import androidx.compose.ui.geometry.Offset
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.ActionVerb
import br.com.ressonancia.core.model.CardAbilityId
import br.com.ressonancia.core.model.CardRank
import br.com.ressonancia.core.model.CardType
import br.com.ressonancia.core.model.CombatDomainEvent
import br.com.ressonancia.core.model.HeroId
import br.com.ressonancia.prototype.ui.AttackStyle
import br.com.ressonancia.prototype.ui.BATTLE_IMPACT
import br.com.ressonancia.prototype.ui.BattleFrame
import br.com.ressonancia.prototype.ui.BattleSignature
import br.com.ressonancia.prototype.ui.EnemyRole
import br.com.ressonancia.prototype.ui.EnemyVisualRegistry
import br.com.ressonancia.prototype.ui.battleSignature

/**
 * Orquestrador puro que traduz eventos confirmados do combate em ordens visuais ([VfxCue])
 * e números flutuantes ([VfxFloatingNumber]) para o [VfxCanvasOverlay].
 * Nunca executa regras de combate nem consome RNG mecânico.
 */
internal object VfxEngine {

    /**
     * Constrói o [VfxCue] correspondente ao quadro atual do replay, ou retorna `null`
     * quando o evento usa apenas a camada auxiliar (como movimento discreto na mão).
     */
    fun cueForFrame(
        frame: BattleFrame,
        origin: Offset,
        target: Offset,
        groundOriginY: Float,
        groundTargetY: Float,
        secondaryOrigin: Offset? = null,
        progress: Float,
        flashStrength: Float = 0f,
        hitCount: Int = 1,
        reducedMotion: Boolean = false
    ): VfxCue? {
        val kind = resolveEffectKind(frame) ?: return null
        val card = frame.card
        val enemyHitEvent = frame.event as? CombatDomainEvent.DamageDealtToHero
        val attacker = enemyHitEvent?.let { ev ->
            frame.before.enemies.firstOrNull { it.instanceId == ev.sourceEnemyId }
        }
        val attackerSpec = attacker?.let { EnemyVisualRegistry.of(it.kind) }
        val emphasized = card?.rank == CardRank.GOLD || card?.ultimate == true ||
            (frame.event as? CombatDomainEvent.DamageDealtToEnemy)?.isResonance == true ||
            frame.event is CombatDomainEvent.CombatEnded ||
            attacker?.currentIntention?.isSpecial == true ||
            attackerSpec?.role == EnemyRole.CHEFE
        return VfxCue(
            kind = kind,
            origin = origin,
            target = target,
            groundOriginY = groundOriginY,
            groundTargetY = groundTargetY,
            secondaryOrigin = secondaryOrigin,
            progress = progress.coerceIn(0f, 1f),
            impactProgress = BATTLE_IMPACT,
            flashStrength = flashStrength.coerceIn(0f, 1f),
            hitCount = hitCount.coerceAtLeast(1),
            emphasized = emphasized,
            reducedMotion = reducedMotion,
            seed = frame.index * 977 + (frame.step.stepIndex * 31),
            accentOverride = attackerSpec?.tint?.glow,
            cameraStrike = enemyHitEvent?.let {
                CameraStrike(it.targetHeroId, when {
                    it.absorbedByGuard <= 0 -> CameraGuard.NONE
                    it.hpLost == 0 -> CameraGuard.ABSORBED
                    else -> CameraGuard.BROKEN
                })
            }
        )
    }

    /**
     * DS-2 item 3: a Centelha ganha numa fusão não tem quadro próprio no replay (o `SparkGained` não fica em destaque). O mote dourado
     * pega carona no quadro da fusão que a gerou: quadro em destaque `HandMerged` → herói que recebeu a Centelha logo depois dele (antes
     * do próximo quadro em destaque). Só leitura dos quadros confirmados.
     */
    fun sparkMoteCarriers(frames: List<BattleFrame>): Map<Int, HeroId> {
        val out = linkedMapOf<Int, HeroId>()
        var carrier: BattleFrame? = null
        for (frame in frames) {
            if (frame.isFeatured) {
                carrier = frame.takeIf { it.event is CombatDomainEvent.HandMerged }
                continue
            }
            val spark = frame.event as? CombatDomainEvent.SparkGained ?: continue
            val merge = carrier ?: continue
            if (merge.index !in out) out[merge.index] = spark.heroId
        }
        return out
    }

    private val iceAttacks = setOf(
        CardAbilityId.PRISAO_CRISTAL, CardAbilityId.LANCA_DE_CRISTAL, CardAbilityId.NEVASCA_FINA,
        CardAbilityId.AGULHA_DE_CRISTAL, CardAbilityId.GAIOLA_DE_PRISMAS, CardAbilityId.NEVASCA_DE_DIAMANTES
    )

    /** Mapeia um [BattleFrame] confirmado para a categoria de VFX apropriada. */
    fun resolveEffectKind(frame: BattleFrame): VfxEffectKind? {
        val event = frame.event ?: return null
        val card = frame.card
        val cardType = card?.abilityId?.let { RulesetCatalogue.cardDefinition(it, card.rules).cardType }
        val signature = battleSignature(frame)

        return when (event) {
            is CombatDomainEvent.DamageDealtToEnemy -> when {
                event.isResonance -> VfxEffectKind.DUET_RESONANCE
                event.sourceHeroId == HeroId.RHEN -> VfxEffectKind.RHEN_FLAME_STRIKE
                event.sourceHeroId == HeroId.ILSA && card?.abilityId in iceAttacks -> VfxEffectKind.ILSA_CRYSTAL
                event.sourceHeroId == HeroId.ILSA -> VfxEffectKind.ILSA_RESONANCE_WAVE
                signature == BattleSignature.EMBER -> VfxEffectKind.RHEN_FLAME_STRIKE
                else -> VfxEffectKind.ILSA_RESONANCE_WAVE
            }
            is CombatDomainEvent.DamageDealtToHero -> {
                val attacker = frame.before.enemies.firstOrNull { it.instanceId == event.sourceEnemyId }
                val style = attacker?.let { EnemyVisualRegistry.of(it.kind).personality.attack.style }
                when (style) {
                    AttackStyle.GROUND_SLAM -> VfxEffectKind.ENEMY_HEAVY_SLAM
                    AttackStyle.SLASH_HITSTOP -> VfxEffectKind.ENEMY_BOSS_CLEAVE
                    AttackStyle.ARC_LEAP, AttackStyle.CHARGE, null -> VfxEffectKind.ENEMY_BEAST_CLAW
                }
            }
            is CombatDomainEvent.MultiHitOverflow -> when (event.sourceHeroId) {
                HeroId.RHEN -> VfxEffectKind.RHEN_FLAME_STRIKE
                HeroId.ILSA -> if (card?.abilityId in iceAttacks) VfxEffectKind.ILSA_CRYSTAL else VfxEffectKind.ILSA_RESONANCE_WAVE
            }
            is CombatDomainEvent.StatusAppliedToEnemy -> when {
                event.statusNamePt == "Chamuscar" -> VfxEffectKind.RHEN_FLAME_STRIKE
                event.statusNamePt.startsWith("Congelar") ||
                    event.statusNamePt == "Estilhaçar" -> VfxEffectKind.ILSA_CRYSTAL
                card?.heroId == HeroId.RHEN -> VfxEffectKind.RHEN_FLAME_STRIKE
                else -> VfxEffectKind.ILSA_RESONANCE_WAVE
            }
            is CombatDomainEvent.CardPromoted, is CombatDomainEvent.HandMerged -> VfxEffectKind.RANK_ARRIVAL
            is CombatDomainEvent.BridgeTransferred -> VfxEffectKind.BRIDGE_TRANSFER
            is CombatDomainEvent.DelayedStrikeMarked,
            is CombatDomainEvent.DelayedStrikeDetonated -> VfxEffectKind.ILSA_RESONANCE_WAVE
            is CombatDomainEvent.GuardGainedByHero,
            is CombatDomainEvent.GuardGainedByEnemy -> VfxEffectKind.GUARD_SHIELD
            is CombatDomainEvent.ActionExecuted -> when {
                event.verb == ActionVerb.FREE_MOVE || event.verb == ActionVerb.PAID_MOVE -> null
                cardType == CardType.POSTURE -> VfxEffectKind.GUARD_SHIELD
                cardType == CardType.INSPIRATION ||
                    event.abilityId == CardAbilityId.ELO_INSPIRACAO ||
                    event.abilityId == CardAbilityId.ELO_DE_RESSONANCIA -> VfxEffectKind.ILSA_RESONANCE_WAVE
                event.heroId == HeroId.RHEN -> VfxEffectKind.RHEN_FLAME_STRIKE
                event.heroId == HeroId.ILSA && event.abilityId in iceAttacks -> VfxEffectKind.ILSA_CRYSTAL
                event.heroId == HeroId.ILSA -> VfxEffectKind.ILSA_RESONANCE_WAVE
                else -> null
            }
            is CombatDomainEvent.EnemyBlowBroken -> VfxEffectKind.BLOW_BROKEN
            is CombatDomainEvent.CombatEnded -> if (event.victory) VfxEffectKind.VICTORY_CELEBRATION else null
            else -> null
        }
    }

    /**
     * Gera as linhas estilizadas de números flutuantes para Dano, Guarda, Cura e Bloqueio.
     * O parâmetro [healAmount] deixa o pipeline pronto para futuras cartas/efeitos de cura em combate.
     */
    fun floatingNumbersFor(frame: BattleFrame, healAmount: Int = 0): List<VfxFloatingNumber> {
        val event = frame.event
        val removed = (event as? CombatDomainEvent.GuardRemovedBeforeHit)?.removedGuard ?: 0
        val receivedGuard = frame.step.damageToGuard.coerceAtLeast(removed)
        val gainedGuard = frame.step.guardGained
        val hpLost = frame.step.damageToHp
        val isResonance = (event as? CombatDomainEvent.DamageDealtToEnemy)?.isResonance == true
        val baseEmphasis = (if (isResonance || frame.card?.ultimate == true) 0.16f else 0.08f) +
            ((hpLost + receivedGuard + healAmount).coerceAtMost(36) / 36f) * 0.12f

        if (!frame.isHit && gainedGuard <= 0 && receivedGuard <= 0 && healAmount <= 0) return emptyList()

        return buildList {
            if (hpLost > 0) {
                add(VfxFloatingNumber("−$hpLost Vida", VfxPopupKind.DAMAGE, baseEmphasis))
            }
            if (receivedGuard > 0) {
                add(VfxFloatingNumber("−$receivedGuard Guarda", VfxPopupKind.GUARD_LOST, baseEmphasis * 0.85f))
            }
            if (gainedGuard > 0) {
                add(VfxFloatingNumber("+$gainedGuard Guarda", VfxPopupKind.GUARD_GAINED, baseEmphasis * 0.9f))
            }
            if (healAmount > 0) {
                add(VfxFloatingNumber("+$healAmount Vida", VfxPopupKind.HEAL, baseEmphasis))
            }
            if (isEmpty() || (event is CombatDomainEvent.DamageDealtToHero && event.hpLost == 0 && event.absorbedByGuard > 0)) {
                add(VfxFloatingNumber("Bloqueado", VfxPopupKind.BLOCKED, 0.04f))
            }
        }
    }
}
