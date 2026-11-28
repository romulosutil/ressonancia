package br.com.ressonancia.prototype.ui

import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.*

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
        add(FirstMatchTip("intentions", "Leia a intenção", "Veja nos inimigos quem será atingido e o que eles farão. Sua dupla age antes deles: ataque, proteja ou use controle para preparar a resposta."))
        if (hero.ultimateState == UltimateState.READY) add(FirstMatchTip("ultimate", "Seu Supremo está pronto", "O Supremo fica fora da mão e custa 1 ação. Depois de acender, você tem ${rules.ultimateWindowTurns} turnos para usá-lo. Se os dois Supremos resolverem neste turno e a luta continuar, a dupla dispara a Ressonância."))
        if (combat.enemies.any { it.isAlive && it.currentIntention.isSpecial }) add(FirstMatchTip("charge", "O Especial foi anunciado", "Reduzir Carga agora enfraquece o dano em ${rules.specialMitigationPctPerChargeRemoved}% por ponto removido, até ${rules.specialMitigationMaxPoints * rules.specialMitigationPctPerChargeRemoved}%. O ataque continua anunciado. Congelar só cancela a intenção se o inimigo não estiver resistente."))
        if (selected?.inTransit == true) add(FirstMatchTip("transit", "Chegou pela Ponte", "Esta carta está Em trânsito até o fim do turno. Ela pode se fundir automaticamente, mas ainda não pode ser jogada, movida, reenviada ou promovida."))
        if (selected?.inspired == true) add(FirstMatchTip("inspired", "Promovida, sem fusão", "A carta Inspirada subiu de rank sem ganhar cópias ou Centelhas. Ela pode ser jogada, mas só volta a fundir no próximo início de turno."))
        when (selected?.abilityId) {
            CardAbilityId.PONTE_FLAMEJANTE -> add(FirstMatchTip("bridge", "Jogar ou enviar?", "Ponte pode atacar um inimigo ou ser enviada à borda esquerda da mão do parceiro, por 1 ação. Se fundir com a Ponte de lá, cada pessoa pode ganhar 1 Centelha dentro do próprio teto. A pilha chega Em trânsito."))
            CardAbilityId.ELO_INSPIRACAO -> add(FirstMatchTip("inspiration", "Fortaleça Rhen", "Leia o efeito do rank: Bronze fortalece o próximo Ataque de Rhen neste turno; Prata e Ouro promovem cartas escolhidas. Só 1 Elo resolve por turno. Se a carta marcada sair, a promoção falha sem trocar de alvo. Elo Ouro vai ao Exílio com suas cópias até o fim da luta."))
            CardAbilityId.ELO_DE_RESSONANCIA, CardAbilityId.CLAMOR_DA_FORJA -> add(
                FirstMatchTip(
                    "inspiration_j4",
                    "Fortaleça o parceiro",
                    "Leia o efeito do rank: Bronze fortalece o próximo Ataque do parceiro neste turno; Prata e Ouro também podem promover cartas escolhidas ou somar bônus. Cada herói pode resolver 1 Inspiração por turno."
                )
            )
            CardAbilityId.PRISAO_CRISTAL, CardAbilityId.AGULHA_DE_CRISTAL -> add(FirstMatchTip("control", "Controle começa em Prata", "Bronze causa dano. Prata e Ouro também podem congelar, cancelando uma intenção. Após receber controle, o inimigo resiste a novos controles comuns até o fim dos ${rules.resistanceFutureTurnsAfterApplication} turnos seguintes. A Ressonância ignora essa resistência."))
            CardAbilityId.VEU_ESPELHADO, CardAbilityId.POSTURA_LEAO, CardAbilityId.MURALHA_RUBRA, CardAbilityId.INVESTIDA_RUBRA,
            CardAbilityId.BRADO_RUBRO, CardAbilityId.GEADA_PROTETORA -> add(FirstMatchTip("defense", "Prepare a proteção", "Guarda absorve dano antes da Vida e a dos heróis acaba no próximo início de turno. Postura provoca e reduz dano até o fim deste turno. Consulte o rank: cada técnica protege de um jeito."))
            else -> Unit
        }
        if (plan.normalizedPaidActions().any { it.verb != ActionVerb.PASS }) add(FirstMatchTip("confirm", "Escolher ainda é preparar", "Sua mão mostra a prévia das próprias ações; a jogada do parceiro ainda pode mudá-la. Confira ordem e alvos antes de Lutar. As ações alternam entre os heróis, começando pela Iniciativa. Espaços vazios viram passar."))
        add(FirstMatchTip("actions", "Carta, depois alvo", "Toque uma carta e depois seu alvo, ou arraste até ele. Você tem ${rules.paidActionsPerTurn} ações por turno. Mover grátis reorganiza a mão antes delas; ele não joga o efeito da carta. Abra Ler para ver efeitos e opções."))
        add(FirstMatchTip("merge", "Aproxime cartas iguais", "Cartas vizinhas da mesma técnica fundem automaticamente abaixo de Ouro, se nenhuma estiver Inspirada. Os ranks se somam até Ouro. Experimente Mover grátis: a prévia mostra a nova mão antes de confirmar."))
        add(FirstMatchTip("sparks", "Fusão alimenta o Supremo", "Uma ação com fusões concede no máximo 1 Centelha ao dono da mão; a fusão de Ponte pode dar 1 para cada pessoa. O teto é ${rules.sparkTurnCapPerHero} por herói/turno. Fusões da compra ou ao retirar Inspirada não dão Centelhas. Com ${rules.sparkMeterMax}, o Supremo acende no próximo início de turno."))
        add(FirstMatchTip("passive", if (heroId == HeroId.RHEN) "Sua brasa continua crescendo" else "Proteção traz Calmaria", if (heroId == HeroId.RHEN) "Cada Centelha realmente ganha nesta luta aumenta o dano das suas cartas de Ataque em ${rules.rhenBrasaPctPerSpark}%, até ${rules.rhenBrasaMaxPct}%. O bônus permanece após usar o Supremo; Ponte e Supremo não recebem esse bônus." else "Se ninguém perdeu Vida no turno anterior, Ilsa ganha ${rules.ilsaCalmariaSparks} Centelha no início, dentro do teto do turno. Guarda pode ajudar. Calmaria não ativa no turno inicial nem acende o Supremo no mesmo início em que entrega a última Centelha."))
        add(FirstMatchTip("discard", "Renove uma carta no fim", "Em Ler, você pode marcar uma pilha para descarte livre no fim do turno. Isso não usa ação nem dá Centelha. A reposição só vem no próximo início; cartas jogadas voltam como Bronze ao descarte dos seus donos."))
        add(FirstMatchTip("coop", "Combinem a próxima jogada", "Use Combinar para indicar até dois sinais de intenção. Eles ajudam o parceiro a decidir, mas não garantem o efeito. Na mão dele, você vê tipo, rank e estados; as técnicas se revelam quando são jogadas."))
    }
    return candidates.map { it.copy(key = "${heroId.name}:${it.key}") }
        .firstOrNull { it.key !in state.firstMatchTips.acknowledged }
}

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
