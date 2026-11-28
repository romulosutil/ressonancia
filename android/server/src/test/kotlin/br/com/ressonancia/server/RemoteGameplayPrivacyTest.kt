package br.com.ressonancia.server

import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.remote.*
import br.com.ressonancia.core.rules.GameEngine
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.*
import org.junit.Assert.*
import org.junit.Test
import java.nio.file.Files
import java.util.UUID

class RemoteGameplayPrivacyTest {
    private val tokens = mapOf(HeroId.RHEN to "a".repeat(64), HeroId.ILSA to "b".repeat(64))
    private fun id() = UUID.randomUUID().toString()
    private fun setup(store: RoomStore): Pair<RoomService, String> {
        val service = RoomService(store)
        val code = service.create(tokens.getValue(HeroId.RHEN), RoomRegistration(id())).code
        service.join(code, tokens.getValue(HeroId.ILSA), RoomRegistration(id()))
        command(service, code, HeroId.RHEN, RemoteCommandKind.VOTE, option = "opt_rota_vila")
        command(service, code, HeroId.ILSA, RemoteCommandKind.VOTE, option = "opt_rota_vila")
        return service to code
    }
    private fun command(service: RoomService, code: String, hero: HeroId, kind: RemoteCommandKind, plan: HeroTurnPlan? = null, option: String? = null): RemoteRoomView {
        val view = service.view(code, tokens.getValue(hero))
        return service.command(code, tokens.getValue(hero), RemoteCommand(id(), view.context, view.revision, kind, plan, option, resultId = view.result?.resultId))
    }

    @Test fun movedAndDrawnPartnerAbilitiesNeverEnterPlaybackEventsSnapshotsOrSteps() {
        val store = RoomStore(Files.createTempDirectory("remote-playback-privacy"))
        var (service, code) = setup(store)
        val room = store.loadAll().single()
        val original = room.adventure.activeCombat!!
        val all = original.rhen.hand.flatMap { it.members } + original.rhen.drawPile
        val secret = all.first { it.abilityId == CardAbilityId.IMPACTO_ALVORECER }
        val rest = all.filter { it.id != secret.id }
        val hand = listOf(secret) + rest.take(5)
        val rhen = original.rhen.copy(hand = hand.map { HandStack(it.abilityId, it.cardType, CardRank.BRONZE, listOf(it)) }, drawPile = rest.drop(5))
        store.save(room.copy(adventure = room.adventure.copy(activeCombat = original.copy(rhen = rhen))))
        service = RoomService(store)
        val moved = HeroTurnPlan(HeroId.RHEN, freeMove = PlannedAction(ActionVerb.FREE_MOVE, secret.id,
            ActionTarget.MoveDestination(MoveTarget.AfterAnchor(hand.last().id))))
        command(service, code, HeroId.RHEN, RemoteCommandKind.CONFIRM, moved)
        val view = command(service, code, HeroId.ILSA, RemoteCommandKind.CONFIRM)
        val playback = view.playback!!
        assertFalse(playback.events.filterIsInstance<CombatDomainEvent.CardDrawn>().any { it.heroId == HeroId.RHEN })
        assertFalse(playback.events.filterIsInstance<CombatDomainEvent.HandMerged>().any { it.heroId == HeroId.RHEN })
        val movement = playback.events.filterIsInstance<CombatDomainEvent.ActionExecuted>().single { it.heroId == HeroId.RHEN }
        assertNull(movement.abilityId); assertNull(movement.resolvedRank)
        val wire = RemoteProtocol.json.encodeToString(view)
        listOf("IMPACTO_ALVORECER", "INVESTIDA_RUBRA", "POSTURA_LEAO", "initialSeed", "currentState", "planRhen", "presentationStartState").forEach {
            assertFalse("leaked $it", wire.contains(it))
        }
        assertTrue(playback.start.ownHero.drawPile.isEmpty()); assertTrue(playback.end.ownHero.drawPile.isEmpty())
        assertTrue(playback.steps.all { it.confirmedEvent == null || it.confirmedEvent in playback.events })
    }

    @Test fun promotionOptionsUseOnlyPublicPositionNamesAndServerDamageEqualsCore() {
        val store = RoomStore(Files.createTempDirectory("remote-options-privacy"))
        var (service, code) = setup(store)
        val room = store.loadAll().single(); val combat = room.adventure.activeCombat!!
        val cards = combat.ilsa.hand.flatMap { it.members } + combat.ilsa.drawPile
        val elo = cards.filter { it.abilityId == CardAbilityId.ELO_INSPIRACAO }.take(2)
        val others = cards.filter { it.id !in elo.map { c -> c.id } }
        val hand = listOf(HandStack(CardAbilityId.ELO_INSPIRACAO, CardType.INSPIRATION, CardRank.SILVER, elo)) +
            others.take(4).map { HandStack(it.abilityId, it.cardType, CardRank.BRONZE, listOf(it)) }
        store.save(room.copy(adventure = room.adventure.copy(activeCombat = combat.copy(ilsa = combat.ilsa.copy(hand = hand, drawPile = others.drop(4))))))
        service = RoomService(store)
        val ilsa = service.view(code, tokens.getValue(HeroId.ILSA))
        val eloOptions = ilsa.combat!!.cardEvaluations.first { it.physicalCardId == elo.first().id }
        assertTrue(eloOptions.promotionTargetPreviews.isNotEmpty())
        assertTrue(eloOptions.promotionTargetPreviews.all { it.cardNamePt.startsWith("Carta de Rhen · posição") })
        val rhen = service.view(code, tokens.getValue(HeroId.RHEN)).combat!!
        val authoritative = store.loadAll().single().adventure.activeCombat!!
        rhen.cardEvaluations.forEach { evaluation ->
            val stack = authoritative.rhen.findStackByPhysicalId(evaluation.physicalCardId)!!
            evaluation.enemyTargetPreviews.forEach { target ->
                val enemy = authoritative.enemies.single { it.instanceId == target.enemyId }
                val hit = GameEngine.previewCardHitAgainstEnemy(authoritative, HeroId.RHEN, stack, enemy)
                assertEquals(hit?.receivedDamage ?: 0, target.predictedReceivedDamage)
                assertEquals(hit?.hpLost ?: 0, target.predictedHpLost)
            }
        }
    }

    @Test fun oldRoomWithoutPlaybackFieldLoadsWithoutRewritingOrReplanning() {
        val store = RoomStore(Files.createTempDirectory("remote-old-room"))
        val (service, code) = setup(store)
        command(service, code, HeroId.RHEN, RemoteCommandKind.CONFIRM)
        val old = store.loadAll().single()
        val objectFields = RemoteProtocol.json.parseToJsonElement(RemoteProtocol.json.encodeToString(old)).jsonObject.toMutableMap()
        objectFields.remove("lastResolution")
        val file = store.directory.resolve("$code.json")
        Files.writeString(file, JsonObject(objectFields).toString())
        val before = Files.readAllBytes(file)
        val restored = RoomService(store).view(code, tokens.getValue(HeroId.RHEN))
        assertTrue(restored.combat!!.ownPlan.isConfirmed)
        assertEquals(old.adventure.activeCombat!!.planRhen, restored.combat!!.ownPlan)
        assertNull(restored.playback)
        assertArrayEquals(before, Files.readAllBytes(file))
    }
}
