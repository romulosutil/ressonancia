package br.com.ressonancia.prototype.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.*
import androidx.compose.ui.unit.*
import br.com.ressonancia.core.model.HeroId
import br.com.ressonancia.core.content.RulesetConfig

@Composable
internal fun HeroSelectionCard(hero: HeroId, rules: RulesetConfig, selected: Boolean, description: String?, modifier: Modifier,
    portraitHeight: Dp = 184.dp, compact: Boolean = false, onSelect: () -> Unit) {
    val world = LocalWorldVisualTheme.current
    val textDensity = LocalDensity.current
    val measurer = androidx.compose.ui.text.rememberTextMeasurer()
    val nameStyle = LocalTextStyle.current.copy(color = world.accent, fontFamily = GameDisplayFont,
        fontWeight = FontWeight.Bold, fontSize = if (compact) 16.sp else 18.sp, lineHeight = if (compact) 19.sp else 24.sp)
    val roleStyle = LocalTextStyle.current.copy(color = world.text, fontSize = 12.sp, lineHeight = 16.sp)
    // Include font metrics and Android's nonlinear scaling, then expose these minima to intrinsics.
    val nameHeight = with(textDensity) { measurer.measure("Ag\nAg", nameStyle).size.height.toDp() }
    val roleHeight = with(textDensity) { measurer.measure("Ag\nAg", roleStyle).size.height.toDp() }
    val name = if (hero == HeroId.RHEN) "Rhen Solbrand" else "Ilsa Marévia"
    GamePanel(modifier = modifier.selectable(selected, role = Role.RadioButton, onClick = onSelect)
        .testTag("hero-choice:${hero.name}"),
        border = BorderStroke(if (selected) 2.dp else .6.dp, if (selected) world.accent else world.outline)) {
        Column(Modifier.padding(if (compact) 5.dp else 8.dp), verticalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 9.dp)) {
            Box(Modifier.fillMaxWidth().height(portraitHeight).clip(GameShapes.Card)) {
                Image(world.assets.heroPainter(hero), name, contentScale = ContentScale.Crop,
                    alignment = Alignment.TopCenter, modifier = Modifier.fillMaxSize().testTag("hero-portrait:${hero.name}"))
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(
                    androidx.compose.ui.graphics.Color.Transparent, world.background.copy(alpha = .08f), world.background))))
                if (selected) {
                    Row(
                        modifier = Modifier.align(Alignment.BottomCenter)
                            .background(world.accent, GameShapes.Button)
                            .padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        UiGlyphIcon(UiGlyph.CHECK, world.onAccent, Modifier.size(11.dp), strokeWidthDp = 1.6.dp)
                        Text("Seu herói", color = world.onAccent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                } else {
                    Text(
                        "Escolher",
                        color = world.text,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.align(Alignment.BottomCenter)
                            .background(world.background, GameShapes.Button)
                            .padding(horizontal = 8.dp, vertical = 5.dp)
                    )
                }
            }
            Text(name, style = nameStyle,
                modifier = Modifier.heightIn(min = nameHeight).testTag("hero-name:${hero.name}"))
            Text(if (hero == HeroId.RHEN) "Lâmina e proteção" else "Elo e controle", style = roleStyle,
                modifier = Modifier.heightIn(min = roleHeight).testTag("hero-role:${hero.name}"))
            Text("${if (hero == HeroId.RHEN) rules.rhenMaxHp else rules.ilsaMaxHp} de Vida",
                color = world.muted, fontSize = 11.sp, modifier = Modifier.testTag("hero-life:${hero.name}"))
            if (description != null) Text(description, color = world.text, fontSize = 12.sp, lineHeight = 17.sp)
        }
    }
}
