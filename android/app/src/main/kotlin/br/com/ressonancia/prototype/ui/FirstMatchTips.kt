package br.com.ressonancia.prototype.ui

import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.EnemyRules

internal data class FirstMatchTip(val key: String, val title: String, val body: String)

/** Read-only, own-hand/public-state cues. This never inspects the partner's plan. */
internal fun nextCombatTip(state: RessonanciaUiState, selected: HandStack? = null): FirstMatchTip? {
    val adventure = state.adventure ?: return null
    val combat = adventure.activeCombat ?: return null
    if (!state.firstMatchTips.isActiveFor(adventure.adventureId) || combat.isReferenceScenario ||
        combat.phase != CombatPhase.PLANNING || combat.awaitingPassDeviceScreen ||
        state.activeTurnResolutionModal != null) return null
    val heroId = state.activeHumanPlannerHero()
    val hero = combat.hero(heroId)
    if (hero.isFallen) return null
    val plan = combat.planFor(heroId)
    if (plan.isConfirmed) return null
    val rules = RulesetCatalogue.configFor(combat)
    val candidates = buildList {
        add(FirstMatchTip("intentions", "Leia a intenção", "Os ícones nos inimigos mostram dano e alvo. Vocês agem antes deles."))
        if (hero.ultimateState == UltimateState.READY) add(FirstMatchTip("ultimate", "Seu Supremo está pronto", "Custa 1 ação e dura ${rules.ultimateWindowTurns} turnos. Dois Supremos no mesmo turno disparam a Ressonância."))
        if (combat.enemies.any { it.isAlive && it.currentIntention.isSpecial }) add(FirstMatchTip("charge", "O Especial foi anunciado", "Cortar Carga reduz o dano em ${rules.specialMitigationPctPerChargeRemoved}% por ponto (até ${EnemyRules.maxSpecialMitigationPct(rules)}%)."))
        if (selected?.inTransit == true) add(FirstMatchTip("transit", "Chegou pela Ponte", "Em trânsito neste turno: funde se juntar par, mas só age no próximo turno."))
        if (selected?.inspired == true) add(FirstMatchTip("inspired", "Promovida, sem fusão", "Subiu de rank sem cópias. Pode jogar agora; só volta a fundir no próximo turno."))
        when (selected?.abilityId) {
            CardAbilityId.PONTE_FLAMEJANTE -> add(FirstMatchTip("bridge", "Jogar ou enviar?", "Ataque um inimigo ou envie para a borda esquerda do parceiro (1 ação). Fundir lá gera Centelhas."))
            CardAbilityId.ELO_INSPIRACAO -> add(FirstMatchTip("inspiration", "Fortaleça Rhen", "Bronze aumenta o próximo Ataque; Prata e Ouro promovem cartas. Só 1 Elo resolve por turno."))
            CardAbilityId.ELO_DE_RESSONANCIA, CardAbilityId.CLAMOR_DA_FORJA -> add(
                FirstMatchTip(
                    "inspiration_j4",
                    "Fortaleça o parceiro",
                    "Bronze aumenta o próximo Ataque; Prata e Ouro promovem cartas. 1 Inspiração por herói por turno."
                )
            )
            CardAbilityId.PRISAO_CRISTAL, CardAbilityId.AGULHA_DE_CRISTAL -> add(FirstMatchTip("control", "Controle começa em Prata", "Prata e Ouro congelam e cancelam a intenção. O inimigo fica resistente por ${rules.resistanceFutureTurnsAfterApplication} turnos depois."))
            CardAbilityId.VEU_ESPELHADO, CardAbilityId.POSTURA_LEAO, CardAbilityId.MURALHA_RUBRA, CardAbilityId.INVESTIDA_RUBRA,
            CardAbilityId.BRADO_RUBRO, CardAbilityId.GEADA_PROTETORA -> add(FirstMatchTip("defense", "Prepare a proteção", "Guarda absorve dano antes da Vida até o próximo turno. Posturas reduzem dano recebido."))
            else -> Unit
        }
        // MOB-6: only four tips are always on the list (intention, card→target, fusion→Centelha, Lutar). The others wait until their term
        // shows up in this hero's own fight. The keys did not change, so a progress saved before this change still marks what was read.
        if (plan.normalizedPaidActions().any { it.verb != ActionVerb.PASS }) add(FirstMatchTip("confirm", "Escolher ainda é preparar", "As ações alternam por Iniciativa. Confira seus alvos e toque em Lutar."))
        add(FirstMatchTip("actions", "Carta, depois alvo", "Arraste uma carta até a arena ou toque para escolher. Você tem ${rules.paidActionsPerTurn} ações por turno."))
        add(FirstMatchTip("sparks", "Fusão alimenta o Supremo", "Cartas iguais vizinhas fundem sozinhas até Ouro. Cada ação com fusão dá até 1 Centelha (teto ${rules.sparkTurnCapPerHero}/turno). Com ${rules.sparkMeterMax}, o Supremo acende."))
        if (hasSeparatedPair(hero.hand)) add(FirstMatchTip("merge", "Aproxime cartas iguais", "Cartas iguais vizinhas fundem automaticamente até Ouro. Use Mover grátis para juntá-las."))
        if (heroId == HeroId.RHEN && hero.sparks > 0) add(FirstMatchTip("passive", "Sua brasa continua crescendo", "Cada Centelha ganha dá +${rules.rhenBrasaPctPerSpark}% nos Ataques (até ${rules.rhenBrasaMaxPct}%)."))
        if (heroId == HeroId.ILSA && combat.turnNumber > 1 && !combat.anyHeroLostHpLastTurn) add(FirstMatchTip("passive", "Proteção traz Calmaria", "Se ninguém perder Vida no turno, Ilsa ganha ${rules.ilsaCalmariaSparks} Centelha no próximo início."))
        if (selected != null && combat.turnNumber > 1) add(FirstMatchTip("discard", "Renove uma carta no fim", "Em Ler, marque 1 carta para descarte livre no fim do turno."))
        if (combat.turnNumber > 1) add(FirstMatchTip("coop", "Combinem a próxima jogada", "Toque em Combinar para enviar até ${CoopSignalsCatalogue.MAX_PINGS_PER_PLAN} sinais rápidos para a dupla."))
    }
    return candidates.map { it.copy(key = "${heroId.name}:${it.key}") }
        .firstOrNull { it.key !in state.firstMatchTips.acknowledged }
}

/** MOB-6: the always-on tips of the first fight, in this order (the rest only when their term shows up). */
internal val CORE_FIRST_FIGHT_TIP_KEYS = listOf("intentions", "actions", "sparks", "confirm")

/** Two equal cards that could still fuse but are apart in the hand: the moment "Mover grátis para juntá-las" means something. */
private fun hasSeparatedPair(hand: List<HandStack>): Boolean =
    hand.filter { it.canMergeAutomatically && !it.inTransit }.groupBy { it.abilityId to it.rank }.values.any { it.size >= 2 }

internal fun nextAdventureTip(state: RessonanciaUiState): FirstMatchTip? {
    val adventure = state.adventure ?: return null
    if (!state.firstMatchTips.isActiveFor(adventure.adventureId) || adventure.activeCombat != null ||
        adventure.duoVoteState.awaitingPassDeviceForVote) return null
    val rules = RulesetCatalogue.configFor(adventure)
    val tip = when (adventure.currentNode) {
        AdventureNodeId.TAVERNA_DO_ELO -> FirstMatchTip("route", "Sua escolha muda o encontro", "Selecione uma rota para ver sua consequência antes de confirmar. Em dupla, cada pessoa vota em segredo; se os votos divergirem, vale a escolha da liderança indicada na cena.")
        AdventureNodeId.FOGUEIRA -> FirstMatchTip("camp", "Vida segue para a próxima luta", "Descansar restaura toda a Vida. Preparar a Ponte cura ${rules.campfirePrepareHealAmount} em cada herói, até o máximo, e dá +${rules.campfirePrepareBridgeBonusFixed} de dano por Ponte contra Kael. Mãos e Centelhas começam de novo a cada combate.")
        else -> return null
    }
    val key = if (adventure.mode == GameMode.LOCAL_DUO) "${adventure.duoVoteState.currentVoter.name}:${tip.key}" else tip.key
    return tip.copy(key = key).takeIf { key !in state.firstMatchTips.acknowledged }
}
