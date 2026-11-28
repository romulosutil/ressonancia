package br.com.ressonancia.core.bot.utility

import br.com.ressonancia.core.adventure.AdventureEngine
import br.com.ressonancia.core.bot.BotPlanner
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.GameEngine
import br.com.ressonancia.core.rules.effects.EffectOp
import br.com.ressonancia.core.rules.effects.LegacyCardCompiler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 0.6.0 Etapa 8: paridade da coordenação (B8.2) e dos sinais (B8.7) do `bridge-8-utilidade` com o `bridge-7-elo-janela`.
 *
 * Coordenação: em todos os estados de decisão das aventuras de `bot-5.0-T.1` (12 sementes, as do teste) e `behavior-bot-5.0-T.2` (25),
 * jogadas pelo bridge-7 como nos goldens, os dois planejam o mesmo estado e comparam movimento grátis, Supremo (slot e alvo), promoção (slot,
 * carta e alvos), decisão de envio, descarte grátis e pedido de promoção. Cada diferença é classificada:
 * - `portão de queda`: o bridge-7 previa uma queda no estado do slot (a sua prioridade "evitar queda" age antes do Elo e do envio), ou o
 *   bridge-8 adiou a promoção pelo portão;
 * - `envio obrigatório`: o bridge-7 decidiu enviar num slot e não chegou a enviar (prioridades acima do envio ocuparam os slots), o bridge-8
 *   envia num slot livre (B8.2, B8.15), ou o contrário (o envio ocupou o slot de uma ação que o bridge-7 fazia);
 * - `descarte`: o descarte grátis segue o resto do plano (só existe sem carta jogada);
 * - `estado do nó`: uma decisão que depende do estado do slot (Supremo por pouca Vida, alvos da promoção depois de outra ação) mudou porque as
 *   ações anteriores (por utilidade) mudaram.
 * O movimento grátis é decidido antes de qualquer ação: tem de ser idêntico em 100% dos estados. O Supremo por janela/parceiro (sem depender
 * da Vida do inimigo) e a promoção antecipada também. Os números vão para o relatório e as contagens por categoria ficam travadas
 * ([LOCKED_DIFFS]): categoria nova ou contagem maior falha.
 */
class UtilityParityTest {

    private data class Tally(val name: String) {
        var states = 0
        val diffs = sortedMapOf<String, Int>()
        val examples = mutableListOf<String>()
        /** Where the `envio obrigatório` differences are (turn, hero, fight), for the report (B8.15). */
        val sendWhere = sortedMapOf<String, Int>()
        fun add(kind: String, example: String) {
            diffs.merge(kind, 1, Int::plus)
            if (examples.size < 12) examples += "$kind: $example"
        }
    }

    private fun promotionSlot(plan: HeroTurnPlan) = plan.paidActions.indexOfFirst { it.target is ActionTarget.PromotionTargets }
    private fun ultimateSlot(plan: HeroTurnPlan) = plan.paidActions.indexOfFirst { it.verb == ActionVerb.ULTIMATE }
    private fun sendCard(plan: HeroTurnPlan) = plan.paidActions.firstOrNull { it.verb == ActionVerb.BRIDGE }?.originPhysicalCardId

    /** True when the bridge-7's "evitar queda" would look at this state: a standing hero falls to the announced intentions. */
    private fun fallPredicted(state: CombatState, config: RulesetConfig): Boolean {
        val end = GameEngine.simulateBotTurnEndUntilDetonation(state, config).state
        return HeroId.entries.any { !state.hero(it).isFallen && end.hero(it).isFallen }
    }

    private fun compare(state: CombatState, bot: HeroId, config: RulesetConfig, t: Tally) {
        val b7 = BotPlanner.plan(state, bot, config = config)
        val r8 = UtilityBotPlanner.planDetailed(state, bot, config = config)
        val b8 = r8.plan
        t.states++
        val tag = "T${state.turnNumber} ${bot.name} ${state.combatId}"
        assertEquals("movimento grátis $tag", b7.freeMove, b8.freeMove)

        // Fall gate: the bridge-7 predicted a fall in a slot state before its promotion/send (its states replay its own plan).
        val gateSlots = (0 until config.paidActionsPerTurn).filter { s ->
            fallPredicted(GameEngine.stateBeforePaidSlot(state.copy(planRhen = HeroTurnPlan(HeroId.RHEN), planIlsa = HeroTurnPlan(HeroId.ILSA)), b7, s), config)
        }
        val gate = gateSlots.isNotEmpty() || (r8.chosen?.promotionDelay ?: 0) > 0

        // Supremo.
        val hero = state.hero(bot)
        val partner = state.publicPartnerStateFor(bot)
        val windowUltimate = hero.ultimateState == UltimateState.READY && (partner.ultimateState == UltimateState.READY ||
            PingType.ULTIMATE_READY in partner.pings || hero.ultimateTurnsRemaining <= 1)
        val u7 = ultimateSlot(b7)
        val u8 = ultimateSlot(b8)
        if (u7 != u8 || (u7 >= 0 && b7.paidActions[u7].target != b8.paidActions[u8].target)) {
            if (windowUltimate && promotionSlot(b7) != 0) {
                error("Supremo por janela/parceiro diverge em $tag: ${b7.describe()} × ${b8.describe()}")
            }
            t.add("supremo/estado do nó", "$tag ${b7.describe()} × ${b8.describe()}")
        }

        // Promotion (slot, card, targets) and the request.
        val p7 = promotionSlot(b7)
        val p8 = promotionSlot(b8)
        if (p7 == 0 && hero.ultimateState == UltimateState.READY && bot == HeroId.ILSA) {
            assertEquals("promoção antecipada $tag", b7.paidActions[0], b8.paidActions[0])
        }
        if (p7 != p8 || (p7 >= 0 && b7.paidActions[p7] != b8.paidActions[p8])) {
            val kind = when {
                gate -> "promoção/portão de queda"
                p7 >= 0 && p8 >= 0 && b7.paidActions[p7].originPhysicalCardId == b8.paidActions[p8].originPhysicalCardId -> "promoção/estado do nó (alvos)"
                else -> "promoção/estado do nó"
            }
            t.add(kind, "$tag ${b7.describe()} × ${b8.describe()}")
        }
        if (b7.promotionRequest != b8.promotionRequest && !(p7 != p8 || (p7 >= 0 && b7.paidActions[p7] != b8.paidActions[p8]))) {
            error("pedido de promoção diverge sem a promoção divergir em $tag")
        }

        // Send decision (whether and which card; the slot is free in the bridge-8).
        val s7 = sendCard(b7)
        val s8 = sendCard(b8)
        if (s7 != s8 && !gate) {
            val how = when { s7 == null -> "só o b8 envia"; s8 == null -> "só o b7 envia"; else -> "outra Ponte física" }
            t.sendWhere.merge("T${state.turnNumber} ${bot.name} ${state.combatId.substringAfterLast('_')} ($how)", 1, Int::plus)
            if (state.turnNumber != 1) println("PARITY ${t.name} envio obrigatório fora do turno 1: $tag ${b7.describe()} × ${b8.describe()}")
        }
        if (s7 != s8) t.add(if (gate) "envio/portão de queda" else "envio obrigatório", "$tag ${b7.describe()} × ${b8.describe()}")
        else if (s7 != null && b7.paidActions.indexOfFirst { it.verb == ActionVerb.BRIDGE } != b8.paidActions.indexOfFirst { it.verb == ActionVerb.BRIDGE }) {
            t.diffs.merge("envio no mesmo plano, outro slot (B8.2: slot pela busca)", 1, Int::plus)
        }

        // Free discard.
        if (b7.freeDiscardPhysicalCardId != b8.freeDiscardPhysicalCardId) t.add("descarte", "$tag ${b7.describe()} × ${b8.describe()}")
    }

    private fun runAdventures(config: RulesetConfig, seeds: Long, t: Tally) {
        for (seed in 1L..seeds) for (route in listOf("vila", "rastros")) for (camp in listOf("descansar", "ponte")) {
            var adv = AdventureEngine.createNewAdventure("dg", "dg", seed, GameMode.SOLO_BOT, HeroId.ILSA, config)
            adv = AdventureEngine.commitChoice(adv, "opt_rota_$route", "route", config = config)
            for (fight in listOf("enc", "kael")) {
                var combat = adv.activeCombat!!
                var n = 0
                while (combat.phase == CombatPhase.PLANNING && n < 60) {
                    val public = combat.copy(planRhen = HeroTurnPlan(HeroId.RHEN), planIlsa = HeroTurnPlan(HeroId.ILSA))
                    for (bot in HeroId.entries) if (!public.hero(bot).isFallen) compare(public, bot, config, t)
                    val result = GameEngine.resolveTurn(public, BotPlanner.plan(public, HeroId.RHEN, config = config),
                        BotPlanner.plan(public, HeroId.ILSA, config = config), "${fight}_${n++}",
                        autoDiscardExcessForHeroes = setOf(HeroId.RHEN, HeroId.ILSA), config = config)
                    combat = result.nextState
                }
                if (combat.phase != CombatPhase.VICTORY) break
                adv = AdventureEngine.confirmCombatVictoryAndAdvance(adv.copy(activeCombat = combat), "win_$fight", config)
                if (fight == "enc") {
                    adv = AdventureEngine.commitChoice(adv, "opt_fogueira_$camp", "camp", config = config)
                    adv = AdventureEngine.commitChoice(adv, "opt_iniciar_kael", "kael", config = config)
                }
            }
        }
    }

    @Test
    fun coordinationMatchesBridge7OnGoldenDecisionStates() {
        val tallies = listOf(
            Tally("bot-5.0-T.1").also { runAdventures(RulesetCatalogue.rulesetT1, 12, it) },
            Tally("behavior-bot-5.0-T.2").also { runAdventures(RulesetCatalogue.rulesetT2, 25, it) }
        )
        for (t in tallies) {
            println("PARITY ${t.name}: ${t.states} estados de decisão; diferenças ${t.diffs}")
            println("PARITY ${t.name}: envio obrigatório por turno/herói/luta ${t.sendWhere}")
            t.examples.forEach { println("PARITY ${t.name} exemplo: $it") }
            assertTrue("${t.name}: nenhum estado", t.states > 0)
            // Counts locked (B8.15, Implementação 04/11): a new category or a count that rises fails; a count that falls only prints.
            val locked = LOCKED_DIFFS.getValue(t.name)
            val newKinds = t.diffs.keys - locked.keys
            assertTrue("${t.name}: categoria de diferença nova $newKinds (${t.diffs})", newKinds.isEmpty())
            for ((kind, count) in t.diffs) {
                assertTrue("${t.name}: '$kind' subiu de ${locked.getValue(kind)} para $count", count <= locked.getValue(kind))
                if (count < locked.getValue(kind)) println("PARITY ${t.name}: '$kind' caiu de ${locked.getValue(kind)} para $count (atualize LOCKED_DIFFS)")
            }
        }
    }

    /**
     * The differences by category measured on 04/11 (T.1: 752 states; T.2: 1.640). `envio obrigatório` is B8.15: the send decided by the
     * condition of `BotPlanner.kt:483-511` is mandatory even when the bridge-7 would not reach it for lack of a slot. Of the 26: 20 where
     * only the bridge-8 sends (Ilsa's turn 1, route fights) and 6 where both send another physical Ponte (Kael, Ilsa's turns 1 and 6, T.2).
     */
    private val LOCKED_DIFFS = mapOf(
        "bot-5.0-T.1" to mapOf(
            "envio no mesmo plano, outro slot (B8.2: slot pela busca)" to 32,
            "envio obrigatório" to 8,
            "supremo/estado do nó" to 2
        ),
        "behavior-bot-5.0-T.2" to mapOf(
            "envio no mesmo plano, outro slot (B8.2: slot pela busca)" to 60,
            "envio obrigatório" to 18,
            "promoção/estado do nó" to 6,
            "supremo/estado do nó" to 2
        )
    )

    // ---------------------------------------------------------------- signals (B8.7)

    /** The bridge-7's `when` by id (BotPlanner.kt :1063-1085), copied as the reference of the comparison. */
    private fun bridge7Role(a: CardAbilityId): PingType? = when (a) {
        CardAbilityId.POSTURA_LEAO, CardAbilityId.VEU_ESPELHADO, CardAbilityId.BRADO_RUBRO, CardAbilityId.GEADA_PROTETORA,
        CardAbilityId.BIGORNA_FIRME, CardAbilityId.FORNALHA_AZUL, CardAbilityId.ULTIMO_COMPASSO,
        CardAbilityId.COLMEIA_DE_LUZ, CardAbilityId.ESPELHO_REVERSO, CardAbilityId.MURALHA_RUBRA,
        CardAbilityId.FORTALEZA_DA_TERRA, CardAbilityId.GUARDA_LARGA, CardAbilityId.LAMINA_DE_FERRO_NEGRO,
        CardAbilityId.RELICARIO_DE_CRISTAL, CardAbilityId.GUARDIAO_RUBI, CardAbilityId.MURALHA_ALQUIMICA -> PingType.DEFEND
        CardAbilityId.IMPACTO_ALVORECER, CardAbilityId.CORTE_SOLAR, CardAbilityId.INVESTIDA_RUBRA, CardAbilityId.PRISAO_CRISTAL,
        CardAbilityId.PONTE_FLAMEJANTE, CardAbilityId.LAMINA_ASCENDENTE, CardAbilityId.LANCA_DE_CRISTAL, CardAbilityId.NEVASCA_FINA,
        CardAbilityId.RUNA_DA_FISSURA, CardAbilityId.PONTE_DE_GEADA, CardAbilityId.CANHAO_DE_FORJA, CardAbilityId.NUCLEO_GIRATORIO,
        CardAbilityId.QUEDA_DA_BIGORNA, CardAbilityId.MARTELO_DO_COLOSSO, CardAbilityId.GAIOLA_DE_PRISMAS,
        CardAbilityId.SENTENCA_EM_CONTAGEM, CardAbilityId.ALVORADA_DUPLA,
        CardAbilityId.GOLPE_DE_FORJA, CardAbilityId.AGULHA_DE_CRISTAL, CardAbilityId.GATILHO_CONTINUO,
        CardAbilityId.ONDA_DO_SOL_NASCENTE, CardAbilityId.CRUZ_DO_AMANHECER, CardAbilityId.CORTE_DO_OGRO,
        CardAbilityId.VONTADE_DO_REI, CardAbilityId.NEVASCA_DE_DIAMANTES, CardAbilityId.SENTENCA_DA_AURORA,
        CardAbilityId.DRAGAO_DO_CREPUSCULO, CardAbilityId.TRANSMUTACAO_DE_BATALHA -> PingType.ATTACK
        CardAbilityId.ELO_INSPIRACAO, CardAbilityId.FIO_CONDUTOR, CardAbilityId.IGNICAO_COMPARTILHADA,
        CardAbilityId.CLAMOR_DA_FORJA, CardAbilityId.ELO_DE_RESSONANCIA,
        CardAbilityId.DESPERTAR_RUBRO, CardAbilityId.PACTO_ANTIGO, CardAbilityId.TROCA_EQUIVALENTE -> null
    }

    /**
     * Every card × rank of the J.2 catalogue: the role by ops against the bridge-7's `when`, and the Congelar by ops (Freeze/Stun) against
     * the bridge-7 (only its Prisão branch publishes Congelar: Prisão Prata/Ouro and Gaiola Prata/Ouro). The differences are the expected
     * list below, each one justified in the stage report; a new one fails the test.
     */
    @Test
    fun signalRolesByOpsMatchTheBridge7ListExceptTheListedOnes() {
        val config = RulesetCatalogue.localJourneyRuleset
        val diffs = mutableListOf<String>()
        val j2Cards = RulesetCatalogue.cardsFor(config)
        for (a in CardAbilityId.entries) {
            if (a !in j2Cards) continue
            val def = RulesetCatalogue.cardDefinitionOrNull(a) ?: continue
            for (rank in CardRank.entries) {
                val ops = LegacyCardCompiler.compile(a, rank, config)
                val byOps = when (UtilityCoordination.roleOf(def.cardType, ops)) {
                    UtilityCoordination.PlayRole.ATTACK -> PingType.ATTACK
                    UtilityCoordination.PlayRole.DEFEND -> PingType.DEFEND
                    UtilityCoordination.PlayRole.NONE -> null
                }
                if (byOps != bridge7Role(a)) diffs += "${a.code} $rank: ${bridge7Role(a)} -> $byOps"
                val freezeByOps = UtilityCoordination.controls(ops)
                val freeze7 = (a == CardAbilityId.PRISAO_CRISTAL || a == CardAbilityId.GAIOLA_DE_PRISMAS) && ops.any { it is EffectOp.Freeze || it is EffectOp.Stun }
                if (freezeByOps != freeze7) diffs += "${a.code} $rank: congelar ${freeze7} -> $freezeByOps"
            }
        }
        diffs.forEach { println("PARITY sinais: $it") }
        val expected = listOf(
            // Brado Rubro and Geada Protetora (type Guarda, with damage) publish Defender like the bridge-7: B8.7 (Implementação 04/11),
            // a GUARD/POSTURE card with a defensive op is Defender even with damage.
            // Freeze/Stun outside the Prisão branch: by ops (B8.7 (1)) the play freezes an enemy, so it publishes Congelar.
            "impacto_alvorecer GOLD: congelar false -> true", "nevasca_fina GOLD: congelar false -> true", "ponte_de_geada GOLD: congelar false -> true"
        )
        assertEquals("diferenças de sinal por ops", expected.sorted(), diffs.sorted())
    }
}
