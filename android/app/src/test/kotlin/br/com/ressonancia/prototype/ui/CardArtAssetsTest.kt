package br.com.ressonancia.prototype.ui

import br.com.ressonancia.core.model.CardAbilityId
import br.com.ressonancia.core.model.CardRank
import br.com.ressonancia.prototype.R
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 0.7.0 D3 (P28): as 15 cartas que usavam a arte de outra carta ganharam ilustração própria do Flow.
 * Só apresentação: nenhuma regra, número ou catálogo muda aqui.
 *
 * 0.7.0 E1: cada nível pode ter arte própria (`art_<id>_{bronze,prata,ouro}.jpg`), ligada na tabela [SolvarraCardTierArt]. A pasta de
 * recursos é varrida do disco: arquivo sem linha na tabela, ou linha sem arquivo, falha.
 */
class CardArtAssetsTest {

    private val finalArtFromD3 = listOf(
        CardAbilityId.GOLPE_DE_FORJA,
        CardAbilityId.MURALHA_RUBRA,
        CardAbilityId.CLAMOR_DA_FORJA,
        CardAbilityId.AGULHA_DE_CRISTAL,
        CardAbilityId.ELO_DE_RESSONANCIA,
        CardAbilityId.CORTE_DO_OGRO,
        CardAbilityId.GUARDA_LARGA,
        CardAbilityId.LAMINA_DE_FERRO_NEGRO,
        CardAbilityId.CRUZ_DO_AMANHECER,
        CardAbilityId.DRAGAO_DO_CREPUSCULO,
        CardAbilityId.TRANSMUTACAO_DE_BATALHA,
        CardAbilityId.GUARDIAO_RUBI,
        CardAbilityId.MURALHA_ALQUIMICA,
        CardAbilityId.PACTO_ANTIGO,
        CardAbilityId.TROCA_EQUIVALENTE
    )

    private fun drawableName(res: Int): String? =
        R.drawable::class.java.fields.firstOrNull { it.getInt(null) == res }?.name

    private fun drawableFile(name: String): File {
        val candidates = listOf(File("src/main/res/drawable-nodpi/$name.jpg"), File("app/src/main/res/drawable-nodpi/$name.jpg"))
        return candidates.firstOrNull { it.isFile } ?: candidates.first()
    }

    /** Largura e altura lidas do marcador SOF do JPEG (sem depender de javax.imageio, ausente no Android). */
    private fun jpegSize(file: File): Pair<Int, Int> {
        val b = file.readBytes()
        check(b[0] == 0xFF.toByte() && b[1] == 0xD8.toByte()) { "${file.name} não é JPEG" }
        var i = 2
        while (i + 9 < b.size) {
            if (b[i] != 0xFF.toByte()) { i++; continue }
            val marker = b[i + 1].toInt() and 0xFF
            val len = ((b[i + 2].toInt() and 0xFF) shl 8) or (b[i + 3].toInt() and 0xFF)
            if (marker in 0xC0..0xCF && marker != 0xC4 && marker != 0xC8 && marker != 0xCC) {
                val h = ((b[i + 5].toInt() and 0xFF) shl 8) or (b[i + 6].toInt() and 0xFF)
                val w = ((b[i + 7].toInt() and 0xFF) shl 8) or (b[i + 8].toInt() and 0xFF)
                return w to h
            }
            i += 2 + len
        }
        error("${file.name}: marcador SOF não encontrado")
    }

    @Test
    fun `as 15 artes finais da D3 não são provisórias`() {
        assertEquals(15, finalArtFromD3.toSet().size)
        for (card in finalArtFromD3) {
            assertFalse("$card ainda marcada como provisória", SolvarraVisualAssets.isProvisionalArt(card))
        }
    }

    @Test
    fun `cada carta resolvida tem drawable próprio com o nome do id`() {
        for (card in finalArtFromD3) {
            val name = drawableName(SolvarraVisualAssets.cardArtRes(card))
            assertNotNull("recurso de $card não existe em R.drawable", name)
            assertEquals("art_${card.name.lowercase()}", name)
        }
    }

    @Test
    fun `nenhuma outra carta usa o drawable de uma carta resolvida`() {
        for (card in finalArtFromD3) {
            val res = SolvarraVisualAssets.cardArtRes(card)
            val sharing = CardAbilityId.entries.filter { it != card && SolvarraVisualAssets.cardArtRes(it) == res }
            assertTrue("$card divide a arte com $sharing", sharing.isEmpty())
        }
    }

    @Test
    fun `toda carta com arte final tem arquivo 840x1080 único`() {
        val finals = CardAbilityId.entries.filterNot { SolvarraVisualAssets.isProvisionalArt(it) }
        val byRes = finals.groupBy { SolvarraVisualAssets.cardArtRes(it) }
        for ((res, cards) in byRes) {
            assertEquals("arte final compartilhada por $cards", 1, cards.size)
            val name = drawableName(res)!!
            val file = drawableFile(name)
            assertTrue("arquivo ausente: ${file.path}", file.isFile)
            val (w, h) = jpegSize(file)
            assertEquals("largura de $name", 840, w)
            assertEquals("altura de $name", 1080, h)
        }
    }

    // ---- 0.7.0 E1: uma arte por nível (Bronze, Prata e Ouro). Estes testes passam com a tabela vazia e com ela cheia. ----

    private val ranks = listOf(CardRank.BRONZE, CardRank.SILVER, CardRank.GOLD)
    private val tierFileName = Regex("""art_.+_(bronze|prata|ouro)\.jpg""")
    private val table get() = SolvarraCardTierArt

    private fun drawableDir(): File =
        listOf(File("src/main/res/drawable-nodpi"), File("app/src/main/res/drawable-nodpi")).firstOrNull { it.isDirectory }
            ?: error("pasta drawable-nodpi não encontrada (cwd=${File(".").absolutePath})")

    @Test
    fun `Golpe de Forja, Bigorna Firme e Runa da Fissura têm arte final e só Ponte de Geada segue provisória em Solvarra`() {
        val newlyFinal = listOf(
            CardAbilityId.GOLPE_DE_FORJA,
            CardAbilityId.BIGORNA_FIRME,
            CardAbilityId.RUNA_DA_FISSURA
        )
        for (card in newlyFinal) {
            assertFalse("$card não é mais provisória", SolvarraVisualAssets.isProvisionalArt(card))
            val baseName = drawableName(SolvarraVisualAssets.cardArtRes(card))
            assertEquals("art_${card.name.lowercase()}", baseName)
            val file = drawableFile(baseName!!)
            assertTrue("arquivo ausente: ${file.path}", file.isFile)
            assertEquals(840 to 1080, jpegSize(file))
        }

        // Sem variantes Prata/Ouro prontas ainda, Golpe de Forja mantém apenas a arte base (sem prévia duplicada na Coleção).
        val golpe = CardAbilityId.GOLPE_DE_FORJA
        assertFalse(SolvarraVisualAssets.hasTierArt(golpe))
        for (rank in ranks + listOf(null)) {
            assertEquals(R.drawable.art_golpe_de_forja, SolvarraVisualAssets.cardArtRes(golpe, rank))
        }
        assertTrue(drawableDir().listFiles().orEmpty().none { it.nameWithoutExtension == "art_golpe_de_forja_bronze" })

        assertTrue(SolvarraVisualAssets.isProvisionalArt(CardAbilityId.PONTE_DE_GEADA))
    }

    /** Arquivos de arte de nível presentes na pasta de recursos, lidos do disco. */
    private fun tierFilesInFolder(): List<File> =
        drawableDir().listFiles().orEmpty().filter { tierFileName.matches(it.name) }.sortedBy { it.name }

    /** Nome que o arquivo de uma linha da tabela tem de ter: `<arte base da carta>_<nível>`. */
    private fun expectedTierName(entry: CardTierArtEntry): String =
        "${drawableName(SolvarraVisualAssets.cardArtRes(entry.abilityId))}_${tierArtFileSuffix(entry.rank)}"

    private fun sha256(file: File): String =
        java.security.MessageDigest.getInstance("SHA-256").digest(file.readBytes()).joinToString("") { "%02x".format(it) }

    @Test
    fun `todo arquivo de arte de nível da pasta está ligado na tabela`() {
        val linked = table.entries.mapNotNull { drawableName(it.res) }.toSet()
        val loose = tierFilesInFolder().map { it.nameWithoutExtension }.filterNot { it in linked }
        assertTrue("arquivos de arte de nível sem linha em SolvarraCardTierArt (CardTierArt.kt): $loose", loose.isEmpty())
    }

    @Test
    fun `toda linha da tabela tem arquivo 840x1080 com o nome da carta e do nível`() {
        for (entry in table.entries) {
            val label = "${entry.abilityId} ${entry.rank.displayName}"
            val name = drawableName(entry.res)
            assertNotNull("$label: recurso não existe em R.drawable", name)
            assertEquals("$label: arquivo ligado à carta ou ao nível errado", expectedTierName(entry), name)
            assertFalse("$label: carta com arte provisória não tem arte de nível", SolvarraVisualAssets.isProvisionalArt(entry.abilityId))
            val file = drawableFile(name!!)
            assertTrue("arquivo ausente: ${file.path}", file.isFile)
            val (w, h) = jpegSize(file)
            assertEquals("largura de $name", 840, w)
            assertEquals("altura de $name", 1080, h)
        }
        assertEquals("linhas da tabela e arquivos da pasta", tierFilesInFolder().map { it.nameWithoutExtension }.toSet(),
            table.entries.mapNotNull { drawableName(it.res) }.toSet())
    }

    @Test
    fun `cada arte de nível é um recurso único`() {
        val repeated = table.entries.groupBy { it.res }.filterValues { it.size > 1 }
        assertTrue("o mesmo recurso em mais de uma carta ou nível: ${repeated.values}", repeated.isEmpty())
        val bases = CardAbilityId.entries.associateBy({ it }, { SolvarraVisualAssets.cardArtRes(it) })
        for (entry in table.entries) {
            val sameAsBase = bases.filterValues { it == entry.res }.keys
            assertTrue("${entry.abilityId} ${entry.rank.displayName} usa a arte base de $sameAsBase", sameAsBase.isEmpty())
        }
    }

    @Test
    fun `nenhuma arte de nível é cópia de outro arquivo de arte`() {
        val tierFiles = tierFilesInFolder()
        val baseFiles = CardAbilityId.entries.mapNotNull { drawableName(SolvarraVisualAssets.cardArtRes(it)) }.distinct().map(::drawableFile)
        val tierNames = tierFiles.map { it.name }.toSet()
        val copies = (tierFiles + baseFiles).distinctBy { it.name }.groupBy(::sha256).values
            .filter { group -> group.size > 1 && group.any { it.name in tierNames } }
        assertTrue("arquivos com o mesmo conteúdo: ${copies.map { group -> group.map { it.name } }}", copies.isEmpty())
    }

    @Test
    fun `nível sem arte própria cai para a base`() {
        for (card in CardAbilityId.entries) {
            val base = SolvarraVisualAssets.cardArtRes(card)
            assertEquals("$card sem nível", base, SolvarraVisualAssets.cardArtRes(card, null))
            for (rank in ranks) {
                val own = table.tierRes(card, rank)
                assertEquals("$card ${rank.displayName}", own ?: base, SolvarraVisualAssets.cardArtRes(card, rank))
                if (own != null) assertTrue("$card ${rank.displayName}: arte de nível igual à base", own != base)
            }
        }
        // A regra de recuo, sem depender de quais arquivos existem: só a Prata tem arte própria.
        val onlySilver = CardTierArtTable(listOf(CardTierArtEntry(CardAbilityId.CORTE_SOLAR, CardRank.SILVER, 9001)))
        assertEquals(7, onlySilver.resolve(CardAbilityId.CORTE_SOLAR, CardRank.BRONZE, 7))
        assertEquals(9001, onlySilver.resolve(CardAbilityId.CORTE_SOLAR, CardRank.SILVER, 7))
        assertEquals(7, onlySilver.resolve(CardAbilityId.CORTE_SOLAR, CardRank.GOLD, 7))
        assertEquals("Coleção e baralho (sem nível) ficam na base", 7, onlySilver.resolve(CardAbilityId.CORTE_SOLAR, null, 7))
        assertEquals("outra carta não herda a arte", 8, onlySilver.resolve(CardAbilityId.POSTURA_LEAO, CardRank.SILVER, 8))
        assertTrue(onlySilver.hasTierArt(CardAbilityId.CORTE_SOLAR))
        assertFalse(onlySilver.hasTierArt(CardAbilityId.POSTURA_LEAO))
    }

    @Test
    fun `cartas sem variantes mostram a base em todos os níveis`() {
        val without = CardAbilityId.entries.filterNot { SolvarraVisualAssets.hasTierArt(it) }
        val provisional = CardAbilityId.entries.filter { SolvarraVisualAssets.isProvisionalArt(it) }
        assertTrue("as cartas de arte provisória existem e não têm arte de nível", provisional.isNotEmpty() && without.containsAll(provisional))
        for (card in without) {
            val base = SolvarraVisualAssets.cardArtRes(card)
            for (rank in ranks) assertEquals("$card ${rank.displayName}", base, SolvarraVisualAssets.cardArtRes(card, rank))
        }
        assertEquals("cartas com arte de nível são exatamente as da tabela",
            table.entries.map { it.abilityId }.toSet(), CardAbilityId.entries.filter { SolvarraVisualAssets.hasTierArt(it) }.toSet())
    }

    @Test
    fun `a tabela recusa a mesma carta e nível duas vezes`() {
        val twice = listOf(CardTierArtEntry(CardAbilityId.CORTE_SOLAR, CardRank.GOLD, 1), CardTierArtEntry(CardAbilityId.CORTE_SOLAR, CardRank.GOLD, 2))
        assertTrue(runCatching { CardTierArtTable(twice) }.exceptionOrNull() is IllegalArgumentException)
    }
}
