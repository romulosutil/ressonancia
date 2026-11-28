package br.com.ressonancia.core.rules

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * 0.6.0 Etapa 1: the rules read what a card DOES (EffectOp / CardType), never WHICH card it is. Scans every .kt under
 * src/main/.../core/rules (recursive) and fails on a citation of a card identifier or a comparison of an abilityId with a string or
 * through `.code`/`.name`. Allowed by scope: effects/LegacyCardCompiler.kt (the one place that maps cards to ops) and
 * TurnPlaybackBuilder.kt (presentation, out of the Etapa 1 scope).
 */
class RulesSourceHasNoAbilityIdBranchTest {
    private val allowed = setOf("effects/LegacyCardCompiler.kt", "TurnPlaybackBuilder.kt")

    private val forbidden = listOf(
        Regex("""CardAbilityId\s*\.""") to "cita CardAbilityId.",
        Regex("""abilityId\??\s*\.\s*(code|name)\b""") to "lê abilityId.code/.name",
        Regex("""abilityId\s*[!=]==?\s*"""") to "compara abilityId com string",
        Regex(""""\s*[!=]==?\s*[\w.?]*abilityId\b""") to "compara string com abilityId",
        Regex("""\.(code|name)\s*[!=]==?\s*"""") to "compara .code/.name com string",
        Regex(""""\s*[!=]==?\s*[\w.?]+\.(code|name)\b""") to "compara string com .code/.name"
    )

    private fun rulesDir(): File = listOf(
        File("src/main/kotlin/br/com/ressonancia/core/rules"),
        File("core/src/main/kotlin/br/com/ressonancia/core/rules"),
        File("android/core/src/main/kotlin/br/com/ressonancia/core/rules")
    ).firstOrNull { it.isDirectory } ?: error("pasta core/rules não encontrada (cwd=${File(".").absolutePath})")

    @Test
    fun rulesNeverBranchOnCardIdentity() {
        val root = rulesDir()
        val files = root.walkTopDown().filter { it.isFile && it.extension == "kt" }.toList()
        assertTrue("nenhum .kt em $root", files.size >= 10)
        val scanned = files.filter { it.relativeTo(root).invariantSeparatorsPath !in allowed }
        assertTrue("arquivos permitidos não encontrados: ${allowed - files.map { it.relativeTo(root).invariantSeparatorsPath }.toSet()}",
            files.size - scanned.size == allowed.size)
        val hits = mutableListOf<String>()
        for (f in scanned) {
            f.readLines().forEachIndexed { i, line ->
                for ((re, why) in forbidden) if (re.containsMatchIn(line)) hits += "${f.relativeTo(root).invariantSeparatorsPath}:${i + 1} ($why): ${line.trim()}"
            }
        }
        println("Sem ID: ${scanned.size} arquivos varridos em core/rules (exceto $allowed)")
        assertTrue("regras citam a identidade da carta:\n" + hits.joinToString("\n"), hits.isEmpty())
    }
}
