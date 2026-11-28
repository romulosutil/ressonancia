package br.com.ressonancia.prototype

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test

/** A política de privacidade mostrada no app tem de ser a mesma declarada na Play Console. */
class AppLinksTest {

    @Test fun privacyPolicyUrlIsPublicHttps() {
        val url = AppLinks.PRIVACY_POLICY_URL
        assertTrue("A Play exige https: $url", url.startsWith("https://"))
        assertTrue("Sem espaços nem parâmetros: $url", url.none { it.isWhitespace() } && '?' !in url)
    }

    @Test fun privacyPolicyUrlMatchesStoreListingKit() {
        // Os testes rodam em android/app; a ficha da loja fica em entregas/ na raiz do repositório.
        val ficha = File("../../entregas/play-store-0.7.0/FICHA-PLAY-STORE.md")
        assumeTrue("Ficha da loja fora desta árvore", ficha.isFile)
        assertTrue(
            "A URL do app (${AppLinks.PRIVACY_POLICY_URL}) não aparece em ${ficha.path}",
            ficha.readText().contains(AppLinks.PRIVACY_POLICY_URL)
        )
    }
}
