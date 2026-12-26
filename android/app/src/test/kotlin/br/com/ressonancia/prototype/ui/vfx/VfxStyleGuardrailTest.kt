package br.com.ressonancia.prototype.ui.vfx

import br.com.ressonancia.core.content.JourneyBalance
import br.com.ressonancia.prototype.R
import br.com.ressonancia.prototype.ui.perkEmblemDrawableRes
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Guardião estático de estilo VFX e arte pintada (alinhado a `docs/VFX_GUIDE.md` §1.1 e §3.2):
 * impede que telas de produção esqueçam de vincular sprites pintados ([rememberVfxRenderKit])
 * ou voltem a desenhar selos, medalhões de bênção, cristais e versos de carta vetoriais ("efeito CorelDraw").
 */
class VfxStyleGuardrailTest {

    private fun uiSourceDir(): File =
        listOf(
            File("src/main/kotlin/br/com/ressonancia/prototype/ui"),
            File("app/src/main/kotlin/br/com/ressonancia/prototype/ui")
        ).firstOrNull { it.isDirectory }
            ?: error("Diretório ui não encontrado a partir de ${File(".").absolutePath}")

    private fun drawableDir(): File =
        listOf(
            File("src/main/res/drawable-nodpi"),
            File("app/src/main/res/drawable-nodpi")
        ).firstOrNull { it.isDirectory }
            ?: error("Diretório drawable-nodpi não encontrado a partir de ${File(".").absolutePath}")

    @Test
    fun `nenhuma tela de producao instancia VfxRenderKit sem sprites pintados`() {
        val callPattern = Regex("""VfxRenderKit\(([^)]+)\)""")
        val uiDir = uiSourceDir()
        val offenses = mutableListOf<String>()
        uiDir.walkTopDown()
            .filter { it.isFile && it.extension == "kt" && it.name != "VfxShaders.kt" }
            .forEach { file ->
                val text = file.readText()
                callPattern.findAll(text).forEach { match ->
                    val args = match.groupValues[1].trim()
                    if (!args.contains(",")) {
                        val line = text.substring(0, match.range.first).count { it == '\n' } + 1
                        offenses += "${file.name}:$line usa VfxRenderKit($args) sem sprites"
                    }
                }
            }
        assertTrue(
            "Telas de produção devem usar rememberVfxRenderKit() ou passar VfxSprites explícito:\n${offenses.joinToString("\n")}",
            offenses.isEmpty()
        )
    }

    @Test
    fun `PerkRewardScreen usa assets pintados e zero geometria CorelDraw`() {
        val file = File(uiSourceDir(), "PerkRewardScreen.kt")
        assertTrue("PerkRewardScreen.kt não encontrado", file.isFile)
        val text = file.readText()

        assertTrue("PerkRewardScreen deve usar rememberVfxRenderKit()", text.contains("rememberVfxRenderKit()"))
        assertTrue("PerkRewardScreen deve usar sprite vfx_blessing_seal", text.contains("R.drawable.vfx_blessing_seal"))
        assertTrue("PerkRewardScreen deve usar sprite arcaneAura", text.contains("sprites.arcaneAura"))
        assertTrue("PerkRewardScreen deve usar sprite emberBurst", text.contains("sprites.emberBurst"))
        assertTrue("PerkRewardScreen deve usar sprite hitSparks", text.contains("sprites.hitSparks"))
        assertTrue("PerkRewardScreen deve usar moldura pintada no verso", text.contains("world.assets.cardFrameRes"))
        assertTrue("PerkRewardScreen deve usar ícone pintado ic_role_bridge_painted", text.contains("R.drawable.ic_role_bridge_painted"))

        assertFalse("PerkRewardScreen não deve desenhar raios/espinhos vetoriais com drawLine(", Regex("""\bdrawLine\s*\(""").containsMatchIn(text))
        assertFalse("PerkRewardScreen não deve desenhar selos/versos vetoriais com Stroke(", Regex("""\bStroke\s*\(""").containsMatchIn(text))
        assertFalse("PerkRewardScreen não deve usar Icons.Default/Filled", text.contains("Icons.Default") || text.contains("Icons.Filled"))

        val forbiddenEmojis = listOf("🔥", "✨", "🛡", "❤", "⚔", "⭐")
        val foundEmojis = forbiddenEmojis.filter { text.contains(it) }
        assertTrue("Emojis proibidos encontrados em PerkRewardScreen.kt: $foundEmojis", foundEmojis.isEmpty())
    }

    @Test
    fun `emblemas das 12 bencaos, titulo inicial e diamante usam assets pintados e zero CorelDraw`() {
        val emblemsFile = File(uiSourceDir(), "PerkEmblems.kt")
        assertTrue("PerkEmblems.kt não encontrado", emblemsFile.isFile)
        val emblemsText = emblemsFile.readText()
        assertFalse("PerkEmblems não deve usar CanvasDrawScope", emblemsText.contains("CanvasDrawScope"))
        assertFalse("PerkEmblems não deve desenhar círculos vetoriais", emblemsText.contains("drawCircle("))
        assertFalse("PerkEmblems não deve desenhar paths vetoriais", emblemsText.contains("drawPath("))
        assertFalse("PerkEmblems não deve desenhar linhas vetoriais", Regex("""\bdrawLine\s*\(""").containsMatchIn(emblemsText))
        assertFalse("PerkEmblems não deve usar Stroke(", Regex("""\bStroke\s*\(""").containsMatchIn(emblemsText))

        val mapped = JourneyBalance.perks.map { perk -> perk.id to perkEmblemDrawableRes(perk.emblemKey) }
        mapped.forEach { (id, res) ->
            assertNotEquals("Bênção $id precisa de medalhão próprio em vez de fallback", R.drawable.vfx_blessing_seal, res)
        }
        assertEquals("Cada uma das 12 bênçãos deve ter medalhão distinto", JourneyBalance.perks.size, mapped.map { it.second }.toSet().size)

        val homeIntroFile = File(uiSourceDir(), "HomeIntro.kt")
        assertTrue("HomeIntro.kt não encontrado", homeIntroFile.isFile)
        val homeIntroText = homeIntroFile.readText()
        assertTrue("HomeIntro deve usar selo pintado vfx_blessing_seal", homeIntroText.contains("vfx_blessing_seal"))
        assertFalse("HomeIntro não deve desenhar losango wireframe com Stroke(", Regex("""\bStroke\s*\(""").containsMatchIn(homeIntroText))

        val homeScreensFile = File(uiSourceDir(), "HomeAndAdventureScreens.kt")
        assertTrue("HomeAndAdventureScreens.kt não encontrado", homeScreensFile.isFile)
        val homeScreensText = homeScreensFile.readText()
        assertTrue("DiamondBalanceChip deve usar R.drawable.ic_currency_diamond", homeScreensText.contains("R.drawable.ic_currency_diamond"))
    }

    private val vectorGeometry = listOf(Regex("""\bStroke\s*\("""), Regex("""\bdrawLine\s*\("""), Regex("""\bdrawCircle\s*\("""))

    private fun assertNoVectorGeometry(where: String, text: String) {
        vectorGeometry.forEach { assertFalse("$where não pode usar ${it.pattern}", it.containsMatchIn(text)) }
    }

    /** R-7 (Lote 2): o selo do Supremo (DS-2 item 2), o mote da Centelha (DS-2 item 3) e os retratos da vitória (DS-6). */
    @Test
    fun `VFX novo do lote 2 usa o kit e sprites pintados, sem geometria vetorial`() {
        val glow = File(uiSourceDir(), "CombatReadyGlow.kt").readText()
        assertTrue("CombatReadyGlow deve usar rememberVfxRenderKit()", glow.contains("rememberVfxRenderKit()"))
        assertTrue("CombatReadyGlow deve usar o selo pintado vfx_blessing_seal", glow.contains("R.drawable.vfx_blessing_seal"))
        assertNoVectorGeometry("CombatReadyGlow", glow)

        val playback = File(uiSourceDir(), "BattlePlaybackScreen.kt").readText()
        val moteStart = playback.indexOf("private fun SparkMoteOverlay")
        val moteEnd = playback.indexOf("private const val SPARK_MOTE_START")
        assertTrue("SparkMoteOverlay não encontrado", moteStart >= 0 && moteEnd > moteStart)
        val mote = playback.substring(moteStart, moteEnd)
        assertTrue("O mote deve vir de rememberVfxRenderKit()", mote.contains("rememberVfxRenderKit()"))
        assertTrue("O mote deve desenhar sprites pintados (drawVfxSprite)", mote.contains("drawVfxSprite"))
        assertNoVectorGeometry("SparkMoteOverlay", mote)

        val duoStart = playback.indexOf("testTag(\"battle-victory-duo\")")
        val duoEnd = playback.indexOf("EloDivider(", duoStart)
        assertTrue("Retratos da vitória não encontrados", duoStart >= 0 && duoEnd > duoStart)
        val duo = playback.substring(duoStart, duoEnd)
        assertTrue("Os retratos da vitória usam aura pintada (drawVfxSprite)", duo.contains("drawVfxSprite"))
        assertFalse("Retratos da vitória sem aro vetorial border(", Regex("""\.border\s*\(""").containsMatchIn(duo))
        assertNoVectorGeometry("Retratos da vitória", duo)
    }

    @Test
    fun `telas novas da Onda 1 usam sprites pintados e zero geometria CorelDraw`() {
        val ritual = File(uiSourceDir(), "RewardRitualOverlay.kt").readText()
        assertTrue("RewardRitualOverlay deve usar rememberVfxRenderKit()", ritual.contains("rememberVfxRenderKit()"))
        assertTrue("RewardRitualOverlay deve usar vfx_blessing_seal", ritual.contains("vfx_blessing_seal"))
        assertNoVectorGeometry("RewardRitualOverlay", ritual)

        val hub = File(uiSourceDir(), "HomeHubScreen.kt").readText()
        assertNoVectorGeometry("HomeHubScreen", hub)
    }

    @Test
    fun `todos os sprites VFX pintados e medalhoes existem em drawable-nodpi`() {
        val dir = drawableDir()
        val requiredAssets = listOf(
            "vfx_flame_slash.webp",
            "vfx_ember_burst.webp",
            "vfx_ice_shatter.webp",
            "vfx_boss_cleave.webp",
            "vfx_beast_claw.webp",
            "vfx_seismic_impact.webp",
            "vfx_hit_sparks.webp",
            "vfx_arcane_aura.webp",
            "vfx_blessing_seal.webp",
            "ic_currency_diamond.webp",
            "ic_role_attack_painted.webp",
            "ic_role_defense_painted.webp",
            "ic_role_control_painted.webp",
            "ic_role_inspiration_painted.webp",
            "ic_role_bridge_painted.webp",
            "ic_perk_brasa_rancorosa.webp",
            "ic_perk_olhar_do_inverno.webp",
            "ic_perk_martelo_e_bigorna.webp",
            "ic_perk_vigor_do_elo.webp",
            "ic_perk_ponte_incandescente.webp",
            "ic_perk_cristal_quebradico.webp",
            "ic_perk_centelha_desperta.webp",
            "ic_perk_escudo_do_alvorecer.webp",
            "ic_perk_elo_reforcado.webp",
            "ic_perk_gelo_e_brasa.webp",
            "ic_perk_ponte_protetora.webp",
            "ic_perk_luz_fatua.webp"
        )
        val missing = requiredAssets.filter { name ->
            val f = File(dir, name)
            !f.isFile || f.length() < 1000L
        }
        assertTrue("Assets pintados ausentes ou corrompidos em drawable-nodpi: $missing", missing.isEmpty())
    }
}
