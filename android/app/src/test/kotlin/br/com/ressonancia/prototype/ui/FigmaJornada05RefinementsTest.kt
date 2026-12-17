package br.com.ressonancia.prototype.ui

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Contratos dos refinamentos da Jornada 05 do Figma (`0.7.0-beta.22`):
 * glifos mínimos de UI (`A1`), remoção do CTA duplicado em Sobre e Privacidade,
 * consistência do lobby remoto e responsividade sem `LocalConfiguration`.
 */
class FigmaJornada05RefinementsTest {

    private fun uiFile(name: String): File =
        listOf(
            File("src/main/kotlin/br/com/ressonancia/prototype/ui/$name"),
            File("app/src/main/kotlin/br/com/ressonancia/prototype/ui/$name")
        ).firstOrNull { it.isFile }
            ?: error("Arquivo $name não encontrado a partir de ${File(".").absolutePath}")

    @Test
    fun `UiGlyph contem os 7 icones minimos de UI da biblioteca A1`() {
        assertEquals(
            setOf(
                UiGlyph.CHECK,
                UiGlyph.RADIO_UNSELECTED,
                UiGlyph.HELP_QUESTION,
                UiGlyph.CHEVRON_RIGHT,
                UiGlyph.LEVEL_UP_ARROW,
                UiGlyph.PLAY,
                UiGlyph.PAUSE
            ),
            UiGlyph.entries.toSet()
        )
    }

    @Test
    fun `AboutAndPrivacyDialog remove o botao Entendi duplicado e preserva fechar e link`() {
        val text = uiFile("AboutAndPrivacyDialog.kt").readText()
        assertFalse("AboutAndPrivacyDialog não deve manter o botão Entendi duplicado", text.contains("\"Entendi\""))
        assertTrue(text.contains("about-privacy-close"))
        assertTrue(text.contains("about-privacy-policy-link"))
    }

    @Test
    fun `RemoteRoomScreen usa GameFilterChip e nao cita versao 0_3_0`() {
        val text = uiFile("RemoteRoomScreen.kt").readText()
        assertTrue(text.contains("GameFilterChip("))
        assertFalse("RemoteRoomScreen não deve usar FilterChip cru do Material 3", Regex("""\bFilterChip\s*\(""").containsMatchIn(text))
        assertFalse("RemoteRoomScreen não deve citar versão 0.3.0", text.contains("versão 0.3.0"))
        assertTrue(text.contains("RemoteProtocol.VERSION"))
    }

    @Test
    fun `JourneyScreens mostra descricao das opcoes de cena diretamente e preserva optionPainter para LOAN_PICK`() {
        val text = uiFile("JourneyScreens.kt").readText()
        assertTrue(text.contains("description = option.narrativeDescriptionPt"))
        assertTrue(text.contains("painter = if (isActScene) null else optionPainter(adventure, option, bridge)"))
    }

    @Test
    fun `nenhuma tela usa a serifa generica do sistema no lugar da Alegreya`() {
        val offenders = uiFile("GameTypography.kt").parentFile!!.walkTopDown()
            .filter { it.extension == "kt" && it.readText().contains("FontFamily.Serif") }
            .map { it.name }.toList()
        assertEquals("Use GameDisplayFont: no Galaxy a serifa genérica aparece sem serifa", emptyList<String>(), offenders)
    }

    @Test
    fun `mapa da jornada mostra o emblema pintado de cada bencao`() {
        assertTrue(uiFile("JourneyMap.kt").readText().contains("blessings.forEach { PerkEmblem(it"))
    }

    @Test
    fun `HomeAndAdventureScreens e ProvaScreens usam BoxWithConstraints em vez de LocalConfiguration`() {
        val homeText = uiFile("HomeAndAdventureScreens.kt").readText()
        val provaText = uiFile("ProvaScreens.kt").readText()
        assertTrue(homeText.contains("BoxWithConstraints"))
        assertTrue(provaText.contains("BoxWithConstraints"))
        assertFalse("HomeAndAdventureScreens não deve usar LocalConfiguration para corte responsivo", homeText.contains("LocalConfiguration"))
        assertFalse("ProvaScreens não deve usar LocalConfiguration para corte responsivo", provaText.contains("LocalConfiguration"))
    }
}
