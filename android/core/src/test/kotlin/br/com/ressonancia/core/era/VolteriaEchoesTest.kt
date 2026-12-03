package br.com.ressonancia.core.era

import br.com.ressonancia.core.JourneyScript
import br.com.ressonancia.core.adventure.AdventureEngine
import br.com.ressonancia.core.adventure.JourneyDirector
import br.com.ressonancia.core.chronicle.Chronicle
import br.com.ressonancia.core.chronicle.ChronicleCatalogue
import br.com.ressonancia.core.chronicle.ChronicleRules
import br.com.ressonancia.core.chronicle.CodexRules
import br.com.ressonancia.core.chronicle.EchoCatalogue
import br.com.ressonancia.core.chronicle.EchoCondition
import br.com.ressonancia.core.chronicle.EchoEffect
import br.com.ressonancia.core.chronicle.EchoRule
import br.com.ressonancia.core.chronicle.EchoRules
import br.com.ressonancia.core.chronicle.EchoTarget
import br.com.ressonancia.core.content.AchievementCatalogue
import br.com.ressonancia.core.content.AchievementKind
import br.com.ressonancia.core.content.EraCatalogue
import br.com.ressonancia.core.content.JourneyBalance
import br.com.ressonancia.core.content.JourneyCatalogue
import br.com.ressonancia.core.content.JourneyConsequence
import br.com.ressonancia.core.content.JourneyOption
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.SiteCatalogue
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.playtest.JourneyPlaytestHarness
import br.com.ressonancia.core.playtest.JourneyPlaytestHarness.Scenario
import br.com.ressonancia.core.playtest.Profile
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Ecos causais (Etapa 4, Passo 3; eras-e-economia §3.3, B4.8): regras de dado que leem só a Crônica congelada da jornada
 * (`JourneyState.chronicleSnapshot`) e mudam Voltéria. Um lugar só avalia ([EchoRules.effectiveAct]); a opção criada por eco aparece, é
 * aceita e resolve; pivô não decidido dá a variante padrão; eco nunca cria fato; a jornada em curso ignora a Crônica de fora; o Presente
 * e a sala remota nunca veem eco.
 */
class VolteriaEchoesTest {
    private val volteria = JourneyCatalogue.volteria
    private val world = JourneyCatalogue.world1
    private val json = Json { encodeDefaults = true; ignoreUnknownKeys = true }

    private fun chronicleOf(vararg facts: Pair<String, String>): Chronicle =
        facts.fold(Chronicle()) { c, (pivot, outcome) -> c.record("perfil_teste", pivot, outcome) }

    /** Every Crônica the Presente can leave: each pivot undecided or with one of its outcomes (3 × 3 × 4 = 36). */
    private val everyChronicle: List<Chronicle> = ChronicleCatalogue.presentePivots.fold(listOf(Chronicle())) { acc, pivot ->
        acc.flatMap { c -> listOf(c) + pivot.outcomes.map { o -> c.record("todas_${pivot.id}_$o", pivot.id, o) } }
    }

    private val actOf = mapOf(SiteCatalogue.VILA to 0, SiteCatalogue.PONTE_BRASAS to 1, SiteCatalogue.RUINAS_SENTINELA to 3)

    @Test fun theCatalogueHasTheFiveEchoesOfTheStageAllFromThePresenteToVolteria() {
        assertEquals(listOf("E1", "E2", "E3", "E4", "E5"), EchoCatalogue.echoes.map { it.id })
        val e = EchoCatalogue.echoes.associateBy { it.id }
        fun cond(id: String) = e.getValue(id).condition
        assertEquals(EchoCondition.PivotIs(ChronicleCatalogue.CARAVANA, ChronicleCatalogue.CARAVANA_SALVA), cond("E1"))
        assertEquals(EchoCondition.PivotIs(ChronicleCatalogue.CARAVANA, ChronicleCatalogue.CARAVANA_PERDIDA), cond("E2"))
        assertEquals(EchoCondition.PivotIs(ChronicleCatalogue.VILA_DESTINO, ChronicleCatalogue.VILA_PROTEGIDA), cond("E3"))
        assertEquals(EchoCondition.PivotIs(ChronicleCatalogue.VILA_DESTINO, ChronicleCatalogue.VILA_RASTROS), cond("E4"))
        assertEquals(EchoCondition.PivotIs(ChronicleCatalogue.SENTINELA, ChronicleCatalogue.SENTINELA_VENCIDA), cond("E5"))
        assertEquals(listOf(SiteCatalogue.PONTE_BRASAS, SiteCatalogue.PONTE_BRASAS, SiteCatalogue.VILA, SiteCatalogue.VILA, SiteCatalogue.RUINAS_SENTINELA),
            EchoCatalogue.echoes.map { it.target.siteId })
        assertTrue(EchoCatalogue.echoes.all { it.target.eraId == EraCatalogue.FUTURO_VOLTERIA })
        assertTrue(e.getValue("E1").effect is EchoEffect.AddOption)
        assertTrue(e.getValue("E2").effect is EchoEffect.SceneVariant)
        assertTrue(e.getValue("E3").effect is EchoEffect.SceneVariant)
        assertTrue(e.getValue("E4").effect is EchoEffect.AddOption)
        assertTrue(e.getValue("E5").effect is EchoEffect.SceneVariant)
        // Nenhum eco muda número de luta (regra 5): nenhuma opção de eco tem luta.
        assertTrue(EchoCatalogue.echoes.mapNotNull { it.option }.all { it.combat == null && it.prova == null })
        // E1: abre a loja e cura parcial, sem luta. E4 (D7): sem luta e com empréstimo de 1 técnica de suporte entre 2.
        assertEquals(listOf(JourneyConsequence.Heal(full = false), JourneyConsequence.OpenMerchant), e.getValue("E1").option!!.consequences)
        assertEquals(
            listOf(JourneyConsequence.LoanChoice(listOf(CardAbilityId.FORNALHA_AZUL, CardAbilityId.FIO_CONDUTOR))),
            e.getValue("E4").option!!.consequences
        )
        // E5: o pivô é gravado ao confirmar, antes da luta: o texto não diz que a dupla venceu.
        val marks = (e.getValue("E5").effect as EchoEffect.SceneVariant).narrativePt.lowercase()
        for (word in listOf("venc", "vitória", "derrot", "caiu")) assertFalse("E5 diz \"$word\": $marks", marks.contains(word))
        assertFalse(e.getValue("E5").changesPt.lowercase().contains("venc"))
    }

    @Test fun eachEchoFiresOnlyWithItsConditionAndAnUndecidedPivotGivesTheDefaultVariant() {
        for (act in volteria.acts.indices) assertSame("Crônica vazia: o ato da definição", volteria.act(act), EchoRules.effectiveAct(volteria, act, Chronicle()))
        for (echo in EchoCatalogue.echoes) {
            val act = actOf.getValue(echo.target.siteId)
            val only = chronicleOf(echo.condition.pivotId to echo.condition.outcomeId)
            assertEquals(echo.id, listOf(echo), EchoRules.activeEchoes(volteria, act, only))
            for (other in volteria.acts.indices.filter { it != act }) assertTrue(EchoRules.activeEchoes(volteria, other, only).isEmpty())
            val pivot = ChronicleCatalogue.pivot(echo.condition.pivotId)!!
            for (o in pivot.outcomes.filter { it != echo.condition.outcomeId }) {
                assertFalse("${echo.id} com $o", echo in EchoRules.activeEchoes(volteria, act, chronicleOf(pivot.id to o)))
            }
            // Outros pivôs decididos não ligam este eco.
            val others = ChronicleCatalogue.presentePivots.filter { it.id != pivot.id }.map { it.id to it.outcomes.first() }
            assertFalse(echo.id, echo in EchoRules.activeEchoes(volteria, act, chronicleOf(*others.toTypedArray())))
        }
        // Só a Crônica congelada conta: uma jornada criada com a Crônica vazia joga o ato padrão.
        val adv = JourneyScript().create(5L, provas = true, definition = volteria)
        assertEquals(volteria.act(0), JourneyDirector.currentAct(adv))
    }

    @Test fun everyActWithAnyCombinationOfEchoesHasOneToThreeOptionsAndUniqueIds() {
        for (def in listOf(world, volteria)) for (index in def.acts.indices) {
            val at = EchoRules.echoesAt(def, index)
            val subsets = (0 until (1 shl at.size)).map { mask -> at.filterIndexed { i, _ -> mask and (1 shl i) != 0 } }
            for (subset in subsets) {
                val act = EchoRules.applyEchoes(def.act(index), subset)
                val where = "${def.id} ato ${index + 1} ecos ${subset.map { it.id }}"
                assertTrue("$where: ${act.options.size} opções", act.options.size in 1..3)
                assertEquals(where, act.options.size, act.options.map { it.optionId }.distinct().size)
                for (provas in listOf(false, true)) assertTrue(where, act.options.any { it.visibleWith(provas) })
            }
        }
        // Com as Crônicas possíveis: no máximo uma variante de cena por ato e ids únicos na jornada inteira.
        for (c in everyChronicle) {
            val acts = volteria.acts.indices.map { EchoRules.effectiveAct(volteria, it, c) }
            val ids = acts.flatMap { a -> a.options.map { it.optionId } }
            assertEquals(ids.distinct().size, ids.size)
            for (i in volteria.acts.indices) assertTrue(EchoRules.activeEchoes(volteria, i, c).count { it.effect is EchoEffect.SceneVariant } <= 1)
            assertTrue(acts.all { it.options.size in 1..3 })
        }
    }

    @Test fun thePresenteAndTheRemoteRoomNeverSeeAnEcho() {
        // Nenhum eco aponta para o Presente: com qualquer Crônica, o primeiro mundo é o da definição (a sala remota joga só ele, J.1).
        for (c in everyChronicle) for (i in world.acts.indices) assertSame(world.act(i), EchoRules.effectiveAct(world, i, c))
        // A sala remota cria a jornada como o servidor (sem Crônica): o snapshot é vazio, mesmo numa definição com ecos.
        val remoteLike = AdventureEngine.createNewJourney("remote_x", "s", 9L, GameMode.LOCAL_DUO, HeroId.RHEN, volteria, RulesetCatalogue.remoteJourneyRuleset)
        assertTrue(remoteLike.journey!!.chronicleSnapshot.isEmpty)
        assertEquals(volteria.act(0), JourneyDirector.currentAct(remoteLike))
        val serverLike = AdventureEngine.createNewJourney("remote_y", "s", 9L, GameMode.LOCAL_DUO, HeroId.RHEN, world, RulesetCatalogue.remoteJourneyRuleset)
        assertTrue(serverLike.journey!!.chronicleSnapshot.isEmpty)
        assertTrue(EchoRules.seenSceneKeys(serverLike).isEmpty())
    }

    @Test fun theOptionMercadoSuspensoCanBeConfirmedAndOpensTheShopWithAPartialHealAndNoFight() {
        val s = JourneyScript("e1")
        val start = s.create(11L, provas = true, definition = volteria, chronicle = chronicleOf(ChronicleCatalogue.CARAVANA to ChronicleCatalogue.CARAVANA_SALVA))
        var adv = s.playAct(start, "opt_v1_mercado")
        assertEquals(1, adv.journey!!.actIndex)
        // Vida abaixo do máximo para ver a cura parcial.
        adv = adv.copy(rhenHp = 20, ilsaHp = 15)
        val scene = AdventureEngine.currentValidatedScene(adv)
        assertEquals(listOf("opt_v2_bonde", "opt_v2_circuito", "opt_v2_mercado_suspenso"), scene.options.map { it.optionId })
        val option = scene.options.single { it.optionId == "opt_v2_mercado_suspenso" }
        assertEquals("Visitar a Feira da Caravana", option.labelPt)
        val heal = { max: Int -> max * JourneyBalance.PARTIAL_HEAL_PCT / 100 }
        assertEquals(
            "Eco da Crônica: a caravana que vocês escoltaram virou a Feira da Caravana, sob o viaduto · Cura ${JourneyBalance.PARTIAL_HEAL_PCT}% da Vida máx. de cada herói " +
                "(Rhen +${heal(adv.rhenMaxHp)}, Ilsa +${heal(adv.ilsaMaxHp)}) · Abre a loja do mercador.",
            option.mechanicalConsequencePt
        )
        // As opções da definição não ganham a linha do eco.
        assertTrue(scene.options.filter { it.optionId != option.optionId }.none { it.mechanicalConsequencePt.contains(JourneyDirector.ECHO_NOTE_PREFIX_PT) })
        val committed = s.commit(adv, option.optionId)
        assertEquals(option.optionId, committed.journey!!.choices.last().optionId)
        assertEquals(JourneyPhase.MERCHANT, committed.journey!!.phase)
        assertEquals(20 + heal(adv.rhenMaxHp), committed.rhenHp)
        assertEquals(15 + heal(adv.ilsaMaxHp), committed.ilsaHp)
        assertNull("sem luta", JourneyDirector.currentCombat(committed))
        val after = s.step(committed)
        assertEquals(JourneyPhase.PERK_PICK, after.journey!!.phase)
        assertEquals("sem prêmio de luta nem bônus", start.journey!!.rewardEvents.size + 1, after.journey!!.rewardEvents.size)
        assertTrue(after.journey!!.rewardEvents.last().victoryId.endsWith(":act1:mercado"))
        // Repetir a confirmação não reaplica a cura nem abre outra loja (efeito uma vez).
        assertEquals(committed.journey, AdventureEngine.commitChoice(committed, option.optionId, "e1_repetido").journey)
    }

    /**
     * Texto coerente com qualquer Crônica: o Mercado Suspenso do ato 1 (a cena e "Defender o Mercado Suspenso") existe sempre, inclusive
     * com a caravana perdida; a caravana salva vira outra coisa, a Feira da Caravana do ato 2, e nenhum texto do eco dela fala do mercado.
     */
    @Test fun theMercadoSuspensoOfActOneExistsWithEveryChronicleAndTheSavedCaravanIsTheFeira() {
        for (c in everyChronicle) {
            val act1 = EchoRules.effectiveAct(volteria, 0, c)
            assertTrue(act1.narrativePt.contains("Mercado Suspenso"))
            assertEquals("Defender o Mercado Suspenso", act1.options.single { it.optionId == "opt_v1_mercado" }.labelPt)
        }
        val e1 = EchoCatalogue.echo(EchoCatalogue.E1_MERCADO_SUSPENSO)!!
        assertEquals("mercado_suspenso", e1.variantId)
        assertEquals("opt_v2_mercado_suspenso", e1.option!!.optionId)
        val e1Texts = listOf(e1.option!!.labelPt, e1.option!!.narrativePt, e1.notePt, e1.changesPt)
        for (t in e1Texts) {
            assertFalse(t, t.contains("Mercado Suspenso"))
            assertTrue(t, t.contains("Feira da Caravana") || t.contains("feirantes"))
        }
        assertEquals("a caravana vira a Feira da Caravana, com loja aberta sob o viaduto da Avenida de Neon", e1.changesPt)
        // A caravana perdida não mexe no mercado do ato 1 nem cita a Feira.
        val lost = chronicleOf(ChronicleCatalogue.CARAVANA to ChronicleCatalogue.CARAVANA_PERDIDA)
        val e2 = EchoCatalogue.echo(EchoCatalogue.E2_BONDE_VAZIO)!!
        assertTrue(EchoRules.effectiveAct(volteria, 0, lost).narrativePt.contains("Mercado Suspenso"))
        for (t in listOf((e2.effect as EchoEffect.SceneVariant).narrativePt, e2.notePt, e2.changesPt)) assertFalse(t, t.contains("Feira"))
    }

    @Test fun theMaintenanceRouteCanBeConfirmedAndCrossesWithoutFightOrPrize() {
        val s = JourneyScript("e4")
        val start = s.create(12L, provas = false, definition = volteria, chronicle = chronicleOf(ChronicleCatalogue.VILA_DESTINO to ChronicleCatalogue.VILA_RASTROS))
        val scene = AdventureEngine.currentValidatedScene(start)
        assertEquals(listOf("opt_v1_mercado", "opt_v1_sinal", "opt_v1_manutencao"), scene.options.map { it.optionId })
        val option = scene.options.single { it.optionId == "opt_v1_manutencao" }
        assertEquals(
            "Eco da Crônica: os rastros que vocês seguiram abriram uma rota de manutenção · Empresta 1 carta à escolha entre 2 (Fornalha Azul ou Fio Condutor) até o fim da jornada.",
            option.mechanicalConsequencePt
        )
        val committed = s.commit(start, option.optionId)
        assertEquals(JourneyPhase.LOAN_PICK, committed.journey!!.phase)
        assertEquals(listOf(CardAbilityId.FORNALHA_AZUL, CardAbilityId.FIO_CONDUTOR), committed.journey!!.pendingLoanCandidates)
        val afterLoan = s.step(committed)
        assertEquals(JourneyPhase.PERK_PICK, afterLoan.journey!!.phase)
        assertTrue("técnica emprestada entra só em loaned", CardAbilityId.FORNALHA_AZUL in afterLoan.journey!!.loanedFor(HeroId.RHEN))
        assertFalse("técnica emprestada nunca entra em owned", afterLoan.journey!!.owned.values.flatten().any { it == CardAbilityId.FORNALHA_AZUL })
        assertEquals("ninguém perde Vida (só o ganho do nível)", afterLoan.rhenMaxHp, afterLoan.rhenHp)
        assertEquals(afterLoan.ilsaMaxHp, afterLoan.ilsaHp)
        assertTrue("sem prêmio de luta ou Diamantes", afterLoan.journey!!.rewardEvents.isEmpty())
        assertEquals("a Carga do chefe não muda", start.journey!!.kaelChargeDelta, afterLoan.journey!!.kaelChargeDelta)
        // A jornada termina normalmente pela rota.
        val end = s.play(s.step(afterLoan), listOf("opt_v2_bonde", "opt_v3_descansar", "opt_v4_executor", "opt_v5_aurora"))
        assertEquals(JourneyPhase.FINISHED, end.journey!!.phase)
        assertTrue(end.journey!!.rewardEvents.none { it.victoryId.contains(":act1:") })
        assertEquals("o fim da jornada lista a opção do eco", "opt_v1_manutencao", end.journey!!.choices.first().optionId)
        assertEquals("Pegar a rota de manutenção", JourneyDirector.effectiveAct(end, 0).options.single { it.optionId == "opt_v1_manutencao" }.labelPt)
    }

    @Test fun sceneVariantsChangeOnlyTheNarration() {
        for (echo in EchoCatalogue.echoes.filter { it.effect is EchoEffect.SceneVariant }) {
            val act = actOf.getValue(echo.target.siteId)
            val c = chronicleOf(echo.condition.pivotId to echo.condition.outcomeId)
            val effective = EchoRules.effectiveAct(volteria, act, c)
            assertEquals(echo.id, volteria.act(act).options, effective.options)
            assertEquals(volteria.act(act).sceneId, effective.sceneId)
            assertEquals((echo.effect as EchoEffect.SceneVariant).narrativePt, effective.narrativePt)
            val adv = JourneyScript().create(3L, provas = true, definition = volteria, chronicle = c).let { a ->
                a.copy(journey = a.journey!!.copy(actIndex = act, level = act + 1))
            }
            val scene = AdventureEngine.currentValidatedScene(adv)
            assertTrue(echo.id, scene.narrativeTextPt.startsWith(effective.narrativePt))
            assertTrue(echo.id, scene.options.none { it.mechanicalConsequencePt.contains(JourneyDirector.ECHO_NOTE_PREFIX_PT) })
        }
    }

    @Test fun anEchoOnlyReadsAndNeverCreatesAFact() {
        for (echo in EchoCatalogue.echoes) echo.option?.let { o ->
            assertTrue(echo.id, o.consequences.none { it is JourneyConsequence.SetPivot })
        }
        val c = chronicleOf(ChronicleCatalogue.CARAVANA to ChronicleCatalogue.CARAVANA_SALVA, ChronicleCatalogue.VILA_DESTINO to ChronicleCatalogue.VILA_RASTROS)
        val s = JourneyScript("fato")
        val end = s.play(s.create(13L, provas = true, definition = volteria, chronicle = c),
            listOf("opt_v1_manutencao", "opt_v2_mercado_suspenso", "opt_v3_descansar", "opt_v4_executor", "opt_v5_aurora"))
        assertEquals(JourneyPhase.FINISHED, end.journey!!.phase)
        assertTrue("Voltéria não escreve pivô, nem pelo eco", ChronicleRules.confirmedPivots(end).isEmpty())
        assertEquals("o snapshot nunca muda", c.snapshot(), end.journey!!.chronicleSnapshot)
    }

    @Test fun aJourneyInProgressIgnoresTheChronicleChangedOutsideAndARewriteChangesOnlyTheNextJourney() {
        var profile = chronicleOf(ChronicleCatalogue.CARAVANA to ChronicleCatalogue.CARAVANA_SALVA)
        val s = JourneyScript("cr")
        val first = s.playAct(s.create(14L, provas = true, definition = volteria, chronicle = profile, adventureId = "j1"), "opt_v1_mercado")
        fun optionsOf(a: AdventureState) = AdventureEngine.currentValidatedScene(a).options.map { it.optionId }
        assertTrue("opt_v2_mercado_suspenso" in optionsOf(first))
        // "Reescrever a Crônica" e outra jornada que perde a caravana: o perfil muda, a jornada em curso não.
        profile = profile.rewritten()
        assertTrue("opt_v2_mercado_suspenso" in optionsOf(first))
        val second = s.playAct(s.create(15L, provas = true, definition = volteria, chronicle = profile, adventureId = "j2"), "opt_v1_mercado")
        assertFalse("a próxima jornada já lê a Crônica reescrita", "opt_v2_mercado_suspenso" in optionsOf(second))
        assertEquals(volteria.act(1).narrativePt, JourneyDirector.currentAct(second).narrativePt)
        profile = profile.record("presente_x", ChronicleCatalogue.CARAVANA, ChronicleCatalogue.CARAVANA_PERDIDA)
        assertTrue("opt_v2_mercado_suspenso" in optionsOf(first))
        val third = s.playAct(s.create(16L, provas = true, definition = volteria, chronicle = profile, adventureId = "j3"), "opt_v1_mercado")
        assertEquals((EchoCatalogue.echo("E2")!!.effect as EchoEffect.SceneVariant).narrativePt, JourneyDirector.currentAct(third).narrativePt)
        // A jornada em curso continua aceitando a opção do eco que congelou.
        val confirmed = s.commit(first, "opt_v2_mercado_suspenso")
        assertEquals("opt_v2_mercado_suspenso", confirmed.journey!!.currentOptionId)
        // E recusa a que não está no ato dela.
        assertEquals(second.journey, AdventureEngine.commitChoice(second, "opt_v2_mercado_suspenso", "cr_recusa").journey)
    }

    @Test fun theReplayWithTheSavedSnapshotIsIdenticalAndSurvivesSaveAndLoad() {
        val c = chronicleOf(
            ChronicleCatalogue.CARAVANA to ChronicleCatalogue.CARAVANA_PERDIDA, ChronicleCatalogue.VILA_DESTINO to ChronicleCatalogue.VILA_RASTROS,
            ChronicleCatalogue.SENTINELA to ChronicleCatalogue.SENTINELA_VENCIDA
        )
        for (mode in listOf(GameMode.SOLO_BOT, GameMode.LOCAL_DUO)) for (provas in listOf(false, true)) {
            val sc = Scenario(Profile.BOT to Profile.BOT, mode)
            val a = JourneyPlaytestHarness.runJourney(21L, sc, definition = volteria, provas = provas, config = RulesetCatalogue.localJourneyRuleset, chronicle = c)
            val b = JourneyPlaytestHarness.runJourney(21L, sc, definition = volteria, provas = provas, config = RulesetCatalogue.localJourneyRuleset, chronicle = c)
            val saved = JourneyPlaytestHarness.runJourney(21L, sc, definition = volteria, provas = provas, config = RulesetCatalogue.localJourneyRuleset, chronicle = c, roundTrip = true)
            val label = "$mode provas=$provas"
            assertTrue("$label: ${a.violations.take(3)}", a.violations.isEmpty())
            assertEquals(label, a.digest, b.digest)
            assertEquals("$label: salvar e carregar a cada passo não muda nada", a.digest, saved.digest)
            assertEquals(c.snapshot(), a.finalAdventure.journey!!.chronicleSnapshot)
            val text = json.encodeToString(AdventureState.serializer(), a.finalAdventure)
            assertTrue(text.contains("\"chronicleSnapshot\""))
            assertEquals(a.finalAdventure, json.decodeFromString(AdventureState.serializer(), text))
        }
        // Outra Crônica, outra jornada (os ecos mudam a cena): o digest grava a cópia congelada.
        val sc = Scenario(Profile.BOT to Profile.BOT, GameMode.SOLO_BOT)
        val empty = JourneyPlaytestHarness.runJourney(21L, sc, definition = volteria, provas = true, config = RulesetCatalogue.localJourneyRuleset)
        val withEchoes = JourneyPlaytestHarness.runJourney(21L, sc, definition = volteria, provas = true, config = RulesetCatalogue.localJourneyRuleset, chronicle = c)
        assertFalse(empty.digest == withEchoes.digest)
    }

    @Test fun theOptionsThatDecideAPivotSayWhatTheyChangeInVolteria() {
        fun decided(optionId: String, provas: Boolean) = EchoRules.echoesDecidedBy(
            world.acts.flatMap { it.options }.single { it.optionId == optionId }, provas, EraCatalogue.FUTURO_VOLTERIA
        ).map { it.echo.id to it.always }
        for (provas in listOf(false, true)) {
            assertEquals(listOf("E3" to true), decided("opt_j1_vila", provas))
            assertEquals(listOf("E4" to true), decided("opt_j1_rastros", provas))
            assertEquals(listOf("E1" to true), decided("opt_j2_caravana", provas))
            assertEquals("o pântano perde a caravana em todo desfecho", listOf("E2" to true), decided("opt_j2_pantano", provas))
            assertEquals(listOf("E5" to true), decided("opt_j4_sentinela", provas))
            assertTrue(decided("opt_j4_ravinas", provas).isEmpty())
            assertTrue(decided("opt_j3_descansar", provas).isEmpty())
            assertTrue(decided("opt_j5_kael", provas).isEmpty())
        }
        assertEquals("sem Provas os selos são a luta da Sentinela", listOf("E5" to true), decided("opt_j4_selos", false))
        assertEquals("com Provas, só se a Sentinela despertar", listOf("E5" to false), decided("opt_j4_selos", true))
        // Nenhuma opção de Voltéria muda Voltéria (os pivôs do Presente não são escritos lá).
        for (o in volteria.acts.flatMap { it.options } + EchoCatalogue.echoes.mapNotNull { it.option })
            assertTrue(o.optionId, EchoRules.echoesDecidedBy(o, true, EraCatalogue.FUTURO_VOLTERIA).isEmpty())
    }

    /** B5.12 (Etapa 5): cada variante de eco tem chave SCENE com valor próprio (5 em Voltéria), separado da marca de visita (0). */
    @Test fun everyEchoVariantHasASceneKeyWithItsOwnValueInP() {
        // As marcas de visita (SCENE, variante "visita") são do códex, não variantes de eco: ficam de fora desta conta.
        val scene = AchievementCatalogue.volteria.filter { it.kind == AchievementKind.SCENE && it.variantId != AchievementCatalogue.VISIT_VARIANT }
        assertEquals(
            listOf(
                "ach:futuro_volteria:ponte_brasas:mercado_suspenso:SCENE",
                "ach:futuro_volteria:ponte_brasas:bonde_vazio:SCENE",
                "ach:futuro_volteria:vila:praca_estatua:SCENE",
                "ach:futuro_volteria:vila:rota_manutencao:SCENE",
                "ach:futuro_volteria:ruinas_sentinela:marcas_sentinela:SCENE"
            ),
            scene.map { it.key }
        )
        assertEquals(EchoCatalogue.echoes.map { EchoRules.sceneKeyOf(it) }, scene.map { it.key })
        assertTrue(scene.all { it.amount == AchievementCatalogue.echoSceneAmountOf(EraCatalogue.FUTURO_VOLTERIA) && it.amount == 5 })
        assertTrue(scene.all { it.actNumber == null && it.engineKey == null && !AchievementCatalogue.isPayable(it) })
        assertTrue(scene.all { AchievementCatalogue.byKey(it.key) == it })
        assertEquals("P(volteria) = soma das chaves, cenas inclusas", AchievementCatalogue.volteria.sumOf { it.amount }, AchievementCatalogue.budget(EraCatalogue.FUTURO_VOLTERIA))
        assertEquals(AchievementCatalogue.volteria.filter { it.kind != AchievementKind.SCENE }.sumOf { it.amount } + scene.sumOf { it.amount },
            AchievementCatalogue.budget(EraCatalogue.FUTURO_VOLTERIA))
        // B5.14: o Presente só tem as marcas de visita (valor 0), nenhuma variante de eco.
        assertTrue("o Presente não tem variante de eco", AchievementCatalogue.presente.filter { it.kind == AchievementKind.SCENE }.all { AchievementCatalogue.isVisit(it) && it.amount == 0 })
        // Uma chave de cena nunca sai de um evento de recompensa.
        for (k in scene) assertNull(AchievementCatalogue.keyForVictoryId("journey:x:1:act1:${k.variantId}", volteria))
        // Nenhum id de Voltéria aponta para outra era; a variante de eco fica no local do ato onde acontece.
        for (echo in EchoCatalogue.echoes) {
            val act = actOf.getValue(echo.target.siteId)
            assertEquals(echo.target.siteId, SiteCatalogue.siteOfScene(EraCatalogue.FUTURO_VOLTERIA, volteria.act(act).sceneId)!!.id)
        }
    }

    @Test fun everyRouteOfVolteriaWithEachEchoEmitsOnlyIdsWithAKey() {
        val probes = listOf(
            Chronicle(),
            chronicleOf(ChronicleCatalogue.CARAVANA to ChronicleCatalogue.CARAVANA_SALVA, ChronicleCatalogue.VILA_DESTINO to ChronicleCatalogue.VILA_RASTROS),
            chronicleOf(ChronicleCatalogue.CARAVANA to ChronicleCatalogue.CARAVANA_PERDIDA, ChronicleCatalogue.VILA_DESTINO to ChronicleCatalogue.VILA_PROTEGIDA,
                ChronicleCatalogue.SENTINELA to ChronicleCatalogue.SENTINELA_VENCIDA)
        )
        for (c in probes) for (provas in listOf(false, true)) {
            val acts = volteria.acts.indices.map { EchoRules.effectiveAct(volteria, it, c) }
            for ((i, act) in acts.withIndex()) for (o in act.options.filter { it.visibleWith(provas) }) {
                val branches = o.prova?.takeIf { provas }?.let { listOf(it.onSuccess, it.onSuccess + it.onRelic, it.onFailure) } ?: listOf(o.consequences)
                for (b in branches) for (cons in b) {
                    val key = when (cons) {
                        is JourneyConsequence.Combat -> cons.combatKey
                        is JourneyConsequence.BonusReward -> AchievementCatalogue.BONUS_PREFIX + cons.rewardKey
                        else -> null
                    } ?: continue
                    assertNotNull("${o.optionId} $key", AchievementCatalogue.keyForVictoryId("journey:x:9:act${i + 1}:$key", volteria))
                }
                assertTrue(o.optionId, AchievementCatalogue.engineKeysOf(volteria, i).containsAll(AchievementCatalogue.engineKeysOf(act)))
            }
        }
    }

    @Test fun theCodexKeysOfAJourneyAreItsShownVariantsAndInAnUnpaidEraItsRewards() {
        val c = chronicleOf(ChronicleCatalogue.VILA_DESTINO to ChronicleCatalogue.VILA_PROTEGIDA, ChronicleCatalogue.CARAVANA to ChronicleCatalogue.CARAVANA_SALVA)
        val s = JourneyScript("codex")
        val start = s.create(17L, provas = false, definition = volteria, chronicle = c)
        assertTrue("antes de confirmar, nada visto", CodexRules.seenKeys(start).isEmpty())
        val act1 = s.playAct(start, "opt_v1_mercado")
        assertEquals(
            listOf("ach:futuro_volteria:vila:praca_estatua:SCENE", "ach:futuro_volteria:vila:visita:SCENE", "ach:futuro_volteria:vila:mercado:FIGHT"),
            CodexRules.seenKeys(act1)
        )
        // A cena do ato 2 está na tela (o Mercado Suspenso aparece), mas ainda não houve escolha: não conta.
        assertFalse(CodexRules.seenKeys(act1).any { it.contains("mercado_suspenso") })
        val act2 = s.playAct(act1, "opt_v2_bonde")
        assertTrue("o eco do ato 2 foi visto mesmo sem escolher a opção dele", "ach:futuro_volteria:ponte_brasas:mercado_suspenso:SCENE" in CodexRules.seenKeys(act2))
        assertTrue("ach:futuro_volteria:ponte_brasas:bonde:BONUS" in CodexRules.seenKeys(act2))
        assertEquals(CodexRules.seenKeys(act2), CodexRules.seenKeys(act2).distinct())
        // O Presente paga: numa jornada do Presente só as marcas de visita (B5.14) são "vistas" (nem eco, nem chave de luta).
        val presente = JourneyScript("codex_p").let { p -> p.play(p.create(18L, provas = false, chronicle = c), listOf("opt_j1_vila", "opt_j2_caravana")) }
        assertEquals(listOf("ach:presente:vila:visita:SCENE", "ach:presente:ponte_brasas:visita:SCENE"), CodexRules.seenKeys(presente))
    }

    /**
     * Códex "visto": cada local de Voltéria tem uma marca de visita (SCENE, valor 0, em P, nunca paga), gravada pela escolha confirmada
     * do ato, com ou sem luta. A rota sem luta nenhuma fora do ato 1 e do ato 5 (circuito, oficina, antenas) marca a Avenida, a Oficina
     * e a Torre; a cena na tela, antes de confirmar, não marca. Desde a Etapa 5 (B5.14) o Presente também grava as suas.
     */
    @Test fun everySiteOfVolteriaHasAVisitMarkRecordedByTheConfirmedChoiceOfItsAct() {
        val visits = AchievementCatalogue.volteria.filter { AchievementCatalogue.isVisit(it) }
        assertEquals(SiteCatalogue.sites.map { "ach:futuro_volteria:${it.id}:visita:SCENE" }, visits.map { it.key })
        assertTrue(visits.all { it.amount == 0 && it.actNumber == null && it.engineKey == null && !AchievementCatalogue.isPayable(it) })
        assertTrue(visits.all { AchievementCatalogue.byKey(it.key) == it })
        assertEquals("as marcas entram em P sem mudá-lo", AchievementCatalogue.volteria.filter { !AchievementCatalogue.isVisit(it) }.sumOf { it.amount },
            AchievementCatalogue.budget(EraCatalogue.FUTURO_VOLTERIA))
        for (site in SiteCatalogue.sites) {
            assertEquals("ach:futuro_volteria:${site.id}:visita:SCENE", AchievementCatalogue.visitKeyOf(EraCatalogue.FUTURO_VOLTERIA, site.id))
            // B5.14: o Presente também tem marca de visita, nos locais que existem nele (a Oficina de Maia não).
            assertEquals(site.inEra(EraCatalogue.PRESENTE)?.let { "ach:presente:${site.id}:visita:SCENE" }, AchievementCatalogue.visitKeyOf(EraCatalogue.PRESENTE, site.id))
        }
        for (k in visits) assertNull(AchievementCatalogue.keyForVictoryId("journey:x:1:act1:${k.variantId}", volteria))

        val s = JourneyScript("visita")
        val start = s.create(23L, provas = true, definition = volteria)
        val act1 = s.playAct(start, "opt_v1_mercado")
        assertTrue("a cena do ato 2 na tela não é visita", "ach:futuro_volteria:ponte_brasas:visita:SCENE" !in CodexRules.seenKeys(act1))
        val act4 = s.play(act1, listOf("opt_v2_circuito", "opt_v3_descansar"))
        assertEquals(3, act4.journey!!.actIndex)
        val atTower = s.playAct(act4, "opt_v4_antenas", puzzleSuccess = true)
        val seen = CodexRules.seenKeys(atTower)
        for (site in listOf(SiteCatalogue.VILA, SiteCatalogue.PONTE_BRASAS, SiteCatalogue.OFICINA_MAIA, SiteCatalogue.RUINAS_SENTINELA))
            assertTrue("$site visto: $seen", "ach:futuro_volteria:$site:visita:SCENE" in seen)
        assertTrue("nenhuma luta nos atos 2 a 4", seen.none { it.contains(":ponte_brasas:") && it.endsWith(":FIGHT") || it.contains(":ruinas_sentinela:") && it.endsWith(":FIGHT") })
        assertFalse("o ato 5 ainda não teve escolha", "ach:futuro_volteria:sino:visita:SCENE" in seen)
        assertEquals(CodexRules.visitedSiteKeys(atTower), CodexRules.visitedSiteKeys(atTower).distinct())
        // B5.14 (P8): o Presente grava a visita dos locais que existem nele (o acampamento do ato 3 está fora do códex).
        val presente = JourneyScript("visita_p").let { p -> p.play(p.create(24L, provas = true), listOf("opt_j1_vila", "opt_j2_caravana", "opt_j3_descansar")) }
        assertEquals(listOf("ach:presente:vila:visita:SCENE", "ach:presente:ponte_brasas:visita:SCENE"), CodexRules.visitedSiteKeys(presente))
    }

    @Test fun aReplaceOptionEchoSwapsTheOptionInPlaceAndIsAcceptedByTheEngine() {
        // O catálogo desta etapa não troca opção; o modelo sim (dado sintético, só aqui).
        val swap = EchoRule(
            id = "T1", variantId = "teste_troca",
            condition = EchoCondition.PivotIs(ChronicleCatalogue.SENTINELA, ChronicleCatalogue.SENTINELA_SELADA),
            target = EchoTarget(EraCatalogue.FUTURO_VOLTERIA, SiteCatalogue.OFICINA_MAIA, optionId = "opt_v3_ponte"),
            effect = EchoEffect.ReplaceOption(JourneyOption("opt_v3_troca", "Trocar", "Troca de teste.", listOf(JourneyConsequence.Heal(full = true)))),
            notePt = "teste", changesPt = "teste"
        )
        val c = chronicleOf(ChronicleCatalogue.SENTINELA to ChronicleCatalogue.SENTINELA_SELADA)
        val act = EchoRules.effectiveAct(volteria, 2, c, listOf(swap))
        assertEquals(listOf("opt_v3_descansar", "opt_v3_troca", "opt_v3_mercado"), act.options.map { it.optionId })
        assertEquals(volteria.act(2), EchoRules.effectiveAct(volteria, 2, Chronicle(), listOf(swap)))
        assertEquals(listOf("opt_v3_descansar", "opt_v3_ponte", "opt_v3_mercado", "opt_v3_troca"),
            EchoRules.possibleOptions(volteria, 2, listOf(swap)).map { it.optionId })
    }

    @Test fun theEchoTextsQuoteNoNumber() {
        for (e in EchoCatalogue.echoes) {
            val texts = listOfNotNull(e.notePt, e.changesPt, e.option?.labelPt, e.option?.narrativePt, (e.effect as? EchoEffect.SceneVariant)?.narrativePt)
            for (t in texts) assertFalse("${e.id}: \"$t\"", Regex("[0-9]").containsMatchIn(t))
            for (t in texts) assertFalse("${e.id}: jargão em \"$t\"", listOf("snapshot", "ach:", "pivô", "chave", "crônica").any { t.lowercase().contains(it) })
        }
    }
}
