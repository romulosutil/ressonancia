package br.com.ressonancia.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * A5-06: production code must never pick the ruleset of existing state by omission. The creation default
 * (RulesetCatalogue.defaultRuleset) may only be read where something NEW is made, and every production call that creates a
 * combat/adventure/scenario names its config. APIs that operate on existing state have no default at all (the compiler enforces it).
 * When the default moves to T.3, only the places listed here can change behaviour, and all of them are "new game/room" paths.
 */
class RulesetExplicitnessArchitectureTest {
    private val androidRoot: File = generateSequence(File(System.getProperty("user.dir")).absoluteFile) { it.parentFile }
        .first { File(it, "settings.gradle.kts").exists() }

    private fun mainSources(): List<File> = listOf("core", "app", "server").flatMap { module ->
        File(androidRoot, "$module/src/main").walkTopDown().filter { it.isFile && it.extension == "kt" }.toList()
    }

    private fun text(f: File) = f.readText(Charsets.UTF_8)

    /** Files allowed to mention defaultRuleset, with the reason; anything else is a hidden implicit default. */
    private val allowedMentions = mapOf(
        "RulesetCatalogue.kt" to "definition",
        "AdventureEngine.kt" to "createNewAdventure: creation",
        "GameEngine.kt" to "setupCombat: creation (every production caller passes config)",
        "ReferenceScenarios.kt" to "reference scenarios are new isolated combats",
        "RessonanciaViewModel.kt" to "new adventure / reference scenario started by the player",
        "PlaytestRules.kt" to "picks the ruleset of a NEW local adventure (default T.2, or the explicit local test candidate)",
        "HomeAndAdventureScreens.kt" to "title and new-game screens describe the next adventure",
        "MainActivity.kt" to "profile screen with no adventure in progress",
        "SaveRepository.kt" to "serialized default of SaveSnapshot written explicitly by writers, and the refusal message",
        "PlaytestReport.kt" to "serialized default; every production writer passes the adventure's version",
        "RemoteProtocol.kt" to "RoomRegistration: version the app asks for when it creates a room"
    )

    @Test fun defaultRulesetIsReadOnlyByCreationPaths() {
        val offenders = mainSources().filter { text(it).contains("defaultRuleset") && it.name !in allowedMentions }
        assertTrue("defaultRuleset fora de caminhos de criação: ${offenders.map { it.name }}", offenders.isEmpty())
    }

    @Test fun onlyCreationApisKeepADefaultConfigParameter() {
        val allowed = mapOf("GameEngine.kt" to 1, "AdventureEngine.kt" to 1, "ReferenceScenarios.kt" to 5)
        val found = mainSources().associate { it.name to Regex("""RulesetConfig\s*=\s*RulesetCatalogue\.defaultRuleset""").findAll(text(it)).count() }
            .filterValues { it > 0 }
        assertEquals(allowed, found)
    }

    @Test fun everyProductionCreationCallNamesItsConfig() {
        val creators = listOf("setupCombat", "createNewAdventure", "createImpactoScenario", "createVisualCombatScenario",
            "createDoubleResonanceReadyScenario", "createBridgeAndPromotionScenario", "createKaelPhase2TransitionScenario")
        val missing = mutableListOf<String>()
        var calls = 0
        for (file in mainSources()) {
            val src = text(file)
            for (name in creators) for (m in Regex("""(?<![A-Za-z_])$name\(""").findAll(src)) {
                // Skip the declaration itself ("fun name(").
                if (src.substring(maxOf(0, m.range.first - 4), m.range.first) == "fun ") continue
                var depth = 0
                var i = m.range.last
                while (i < src.length) {
                    if (src[i] == '(') depth++ else if (src[i] == ')') { depth--; if (depth == 0) break }
                    i++
                }
                calls++
                if (!Regex("""\bconfig\s*=""").containsMatchIn(src.substring(m.range.last, i))) {
                    missing += "${file.name}: ${src.substring(m.range.first, minOf(i + 1, m.range.first + 80)).replace('\n', ' ')}"
                }
            }
        }
        assertTrue("chamadas de criação sem config nomeado: $missing", missing.isEmpty())
        assertTrue("o teste deve encontrar as chamadas de produção (achou $calls)", calls >= 12)
    }

    @Test fun noSilentFallbackToAnotherRulesetVersion() {
        val catalogue = text(mainSources().first { it.name == "RulesetCatalogue.kt" })
        assertTrue("fallback silencioso para T.1", !catalogue.contains("?: rulesetT1"))
        assertTrue(catalogue.contains("Versão de regras desconhecida"))
    }
}
