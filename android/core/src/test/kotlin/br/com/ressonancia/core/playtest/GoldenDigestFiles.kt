package br.com.ressonancia.core.playtest

import java.io.File

/**
 * Goldens created from 0.6.0 on (journey, card ops). Policy:
 * - A missing golden FAILS (never write-and-pass).
 * - PT2_DIGEST_WRITE=1 only writes build/reports/pt2/<name> (like [RulesetDigestRegressionTest]) and skips the comparison; never src/.
 * - Only the golden's own variable ([writeEnv], e.g. JOURNEY_DIGEST_WRITE=1, CARD_OPS_WRITE=1) rewrites src/test/resources/digests/<name>.
 * - A mismatch reports the first diverging line (number, expected, actual) and the sizes.
 * The golden is read from the source tree (not the classpath), so a deleted golden can't be served by a stale build/resources copy.
 */
object GoldenDigestFiles {
    fun srcDigestDir(): File = listOf(
        File("src/test/resources/digests"),
        File("core/src/test/resources/digests"),
        File("android/core/src/test/resources/digests")
    ).firstOrNull { it.isDirectory }
        ?: error("pasta src/test/resources/digests não encontrada (cwd=${File(".").absolutePath})")

    fun checkOrWrite(name: String, actual: List<String>, writeEnv: String) {
        val text = actual.joinToString("\n") + "\n"
        File("build/reports/pt2").apply { mkdirs() }.resolve(name).writeText(text)
        val golden = File(srcDigestDir(), name)
        if (System.getenv(writeEnv) == "1") {
            golden.writeText(text)
            return
        }
        if (!golden.isFile) error("golden ausente: digests/$name (grave de propósito com $writeEnv=1)")
        if (System.getenv("PT2_DIGEST_WRITE") == "1") return
        val expected = golden.readLines().map { it.trimEnd('\r') }.filter { it.isNotBlank() }
        val firstDiff = (0 until maxOf(expected.size, actual.size)).firstOrNull { expected.getOrNull(it) != actual.getOrNull(it) }
            ?: return
        val diverging = (0 until maxOf(expected.size, actual.size)).count { expected.getOrNull(it) != actual.getOrNull(it) }
        error(
            "golden digests/$name diverge: $diverging linha(s) diferentes (esperadas ${expected.size}, obtidas ${actual.size}); " +
                "1ª na linha ${firstDiff + 1}:\n  esperado: ${expected.getOrNull(firstDiff) ?: "<fim do arquivo>"}\n  obtido:   ${actual.getOrNull(firstDiff) ?: "<fim da saída>"}"
        )
    }
}
