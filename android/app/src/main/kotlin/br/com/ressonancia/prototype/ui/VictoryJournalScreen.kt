package br.com.ressonancia.prototype.ui

import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import br.com.ressonancia.prototype.R
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.model.AdventureState
import br.com.ressonancia.prototype.persistence.VictoryAchievement
import br.com.ressonancia.prototype.persistence.VictoryProgress

@Composable
internal fun VictoryRewardSummary(progress: VictoryProgress, modifier: Modifier = Modifier, adventure: AdventureState? = null) {
    val world = LocalWorldVisualTheme.current
    GameSurface(color = world.accentSurface, shape = GameShapes.Panel,
        border = BorderStroke(1.dp, world.accent), modifier = modifier.testTag("victory-reward")) {
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Recompensa salva no diário", color = world.accent, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            if (progress.lastAchievements.isEmpty()) {
                Text("Mais uma vitória registrada para a dupla.", color = world.text, fontSize = 13.sp)
            } else progress.lastAchievements.forEach {
                Text("✦ ${it.titlePt}", color = world.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }
            Text(progress.nextGoalPt(adventure), color = world.text, fontSize = 12.sp)
            Text("Os selos permanecem ao começar outra aventura.", color = world.muted, fontSize = 11.sp)
        }
    }
}

@Composable
fun VictoryJournalScreen(progress: VictoryProgress, rules: RulesetConfig, onBack: () -> Unit) {
    val world = LocalWorldVisualTheme.current
    GameSurface(color = world.background, modifier = Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()
            .verticalScroll(rememberScrollState()).padding(18.dp).testTag("victory-journal"),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Diário da dupla", fontFamily = GameDisplayFont, color = world.accent, fontSize = 23.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f))
                TextButton(onClick = onBack) { Text("Voltar") }
            }
            Text("${progress.victories} vitória(s) registrada(s) · ${progress.achievements.size}/${VictoryAchievement.entries.size} conquistas",
                color = world.text, fontSize = 14.sp)
            Text("Conquistado jogando, salvo neste aparelho. Treinar combos não concede selos.",
                color = world.muted, fontSize = 12.sp)
            Text(progress.nextGoalPt(), color = world.accent, fontSize = 14.sp)
            EloDivider(Modifier.fillMaxWidth())
            VictoryAchievement.entries.forEach { achievement ->
                val unlocked = achievement.name in progress.unlockedAchievementIds
                GameSurface(color = world.surface, shape = GameShapes.Panel,
                    border = BorderStroke(1.dp, if (unlocked) world.accent else world.outline),
                    modifier = Modifier.fillMaxWidth().testTag("achievement:${achievement.name}")) {
                    Column(Modifier.fillMaxWidth().journeyInlay(world.gold, achievement in progress.lastAchievements).padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("${if (unlocked) "✓" else "○"} ${achievement.titlePt}",
                            color = if (unlocked) world.accent else world.text, fontWeight = FontWeight.Bold)
                        Text(if (unlocked) "Conquistado · ${achievement.descriptionPt}" else achievement.descriptionPt,
                            color = world.text, fontSize = 13.sp)
                    }
                }
            }
            EloDivider(Modifier.fillMaxWidth())
            Text("Bestiário · Kael", fontFamily = GameDisplayFont, color = world.accent, fontSize = 19.sp, fontWeight = FontWeight.Bold)
            if (progress.kaelBestiaryUnlocked) {
                Image(backdropPainter(R.drawable.bg_kael_entrada), null, contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().height(88.dp))
                Text("Registro desbloqueado", color = world.accent, fontSize = 13.sp)
                Text("General das Cinzas, Kael guarda o portão onde as lembranças do Sino rachado se repetem. A dupla abriu uma passagem que ele julgava impossível.",
                    color = world.text, fontSize = 15.sp)
                Text("${rules.kaelMaxHp} de Vida · segunda fase em ${rules.kaelPhase2ThresholdHp}. Observe a Carga e prepare defesa para o Juízo. Reduzir Carga depois do anúncio enfraquece o Especial; Ressonância pode cancelar sua intenção mesmo com Resistência.",
                    color = world.text, fontSize = 13.sp)
            } else Text("Derrotem Kael na aventura para revelar sua história e anotações táticas.", color = world.muted, fontSize = 14.sp)
        }
    }
}
