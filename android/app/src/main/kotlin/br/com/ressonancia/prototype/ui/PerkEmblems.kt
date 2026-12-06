package br.com.ressonancia.prototype.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import br.com.ressonancia.core.content.JourneyBalance
import br.com.ressonancia.core.content.JourneyPerk
import br.com.ressonancia.core.content.PerkAffinity
import br.com.ressonancia.core.model.JourneyPerkId
import br.com.ressonancia.prototype.R

/** Chaves canônicas de emblema das 12 bênçãos (mantidas para testes de mapeamento e narrativa). */
internal enum class PerkEmblemShape { FLAME, FROST_EYE, HAMMER_ANVIL, HEART, BRIDGE, CRYSTAL, SPARK, SHIELD, LINK, STEAM, BRIDGE_SHIELD, LANTERN, SEAL }

/** [JourneyPerk.emblemKey] -> chave de emblema. Chaves futuras sem arte própria caem em SEAL. */
internal fun perkEmblemShape(emblemKey: String): PerkEmblemShape = when (emblemKey) {
    "perk_brasa_rancorosa" -> PerkEmblemShape.FLAME
    "perk_olhar_do_inverno" -> PerkEmblemShape.FROST_EYE
    "perk_martelo_e_bigorna" -> PerkEmblemShape.HAMMER_ANVIL
    "perk_vigor_do_elo" -> PerkEmblemShape.HEART
    "perk_ponte_incandescente" -> PerkEmblemShape.BRIDGE
    "perk_cristal_quebradico" -> PerkEmblemShape.CRYSTAL
    "perk_centelha_desperta" -> PerkEmblemShape.SPARK
    "perk_escudo_do_alvorecer" -> PerkEmblemShape.SHIELD
    "perk_elo_reforcado" -> PerkEmblemShape.LINK
    "perk_gelo_e_brasa" -> PerkEmblemShape.STEAM
    "perk_ponte_protetora" -> PerkEmblemShape.BRIDGE_SHIELD
    "perk_luz_fatua" -> PerkEmblemShape.LANTERN
    else -> PerkEmblemShape.SEAL
}

/** Medalhão pintado WebP RGBA de cada bênção (estilo fantasia medieval sombria de Solvarra). */
internal fun perkEmblemDrawableRes(emblemKey: String): Int = when (emblemKey) {
    "perk_brasa_rancorosa" -> R.drawable.ic_perk_brasa_rancorosa
    "perk_olhar_do_inverno" -> R.drawable.ic_perk_olhar_do_inverno
    "perk_martelo_e_bigorna" -> R.drawable.ic_perk_martelo_e_bigorna
    "perk_vigor_do_elo" -> R.drawable.ic_perk_vigor_do_elo
    "perk_ponte_incandescente" -> R.drawable.ic_perk_ponte_incandescente
    "perk_cristal_quebradico" -> R.drawable.ic_perk_cristal_quebradico
    "perk_centelha_desperta" -> R.drawable.ic_perk_centelha_desperta
    "perk_escudo_do_alvorecer" -> R.drawable.ic_perk_escudo_do_alvorecer
    "perk_elo_reforcado" -> R.drawable.ic_perk_elo_reforcado
    "perk_gelo_e_brasa" -> R.drawable.ic_perk_gelo_e_brasa
    "perk_ponte_protetora" -> R.drawable.ic_perk_ponte_protetora
    "perk_luz_fatua" -> R.drawable.ic_perk_luz_fatua
    else -> R.drawable.vfx_blessing_seal
}

internal val RhenEmber = Color(0xFFE8663D)
internal val IlsaFrost = Color(0xFF8CCBEB)
internal val DuoGold = Color(0xFFE2B954)

/** Rhen ember-red, Ilsa frost-blue, the pair gold. */
internal fun perkAffinityColor(affinity: PerkAffinity): Color = when (affinity) {
    PerkAffinity.RHEN -> RhenEmber
    PerkAffinity.ILSA -> IlsaFrost
    PerkAffinity.DUPLA -> DuoGold
}

/** "Bênção de Rhen" / "de Ilsa" / "da dupla". */
internal fun perkAffinityLabelPt(affinity: PerkAffinity): String = when (affinity) {
    PerkAffinity.RHEN -> "Bênção de Rhen"
    PerkAffinity.ILSA -> "Bênção de Ilsa"
    PerkAffinity.DUPLA -> "Bênção da dupla"
}

@Composable
internal fun PerkEmblem(perk: JourneyPerk, size: Dp, modifier: Modifier = Modifier, describe: Boolean = true) {
    Image(
        painter = painterResource(perkEmblemDrawableRes(perk.emblemKey)),
        contentDescription = if (describe) "Emblema: ${perk.namePt}" else null,
        contentScale = ContentScale.Fit,
        modifier = modifier
            .size(size)
            .then(if (describe) Modifier.semantics { contentDescription = "Emblema: ${perk.namePt}" } else Modifier)
    )
}

@Composable
internal fun PerkEmblem(id: JourneyPerkId, size: Dp, modifier: Modifier = Modifier, describe: Boolean = true) =
    PerkEmblem(JourneyBalance.perk(id), size, modifier, describe)
