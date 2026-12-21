package br.com.ressonancia.prototype.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.model.*
import br.com.ressonancia.prototype.ExcludeDialogFromScrollCapture

/** Read-only introduction, shared by the title screen and the combat menu. */
@Composable
internal fun HowToPlayGuide(rules: RulesetConfig, onDismiss: () -> Unit, onOpenRules: (() -> Unit)? = null) {
    val world = LocalWorldVisualTheme.current
    var page by rememberSaveable { mutableIntStateOf(0) }
    val scroll = rememberScrollState()
    LaunchedEffect(page) { scroll.scrollTo(0) }
    val titles = listOf("Uma aventura em dupla", "Leia sua mão", "Prepare o turno", "Cresçam juntos")
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        ExcludeDialogFromScrollCapture()
        GameSurface(color = world.surface, modifier = Modifier.fillMaxWidth(.94f).fillMaxHeight(.84f)
            .testTag("how-to-play-guide")) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("COMO JOGAR · ${page + 1}/${titles.size}", color = world.accent,
                        fontSize = 12.sp, modifier = Modifier.weight(1f))
                    TextButton(onClick = onDismiss) { Text("Fechar") }
                }
                Column(Modifier.weight(1f).verticalScroll(scroll), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(titles[page], color = world.text, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    when (page) {
                        0 -> {
                            GuideParagraph("Ressonância é um RPG cooperativo de cartas. Você e sua dupla conduzem Rhen e Ilsa por uma jornada de escolhas e combates até enfrentar Kael.")
                            GuideParagraph("O objetivo é derrotar os inimigos e manter a dupla de pé. Rhen ataca e provoca; Ilsa protege, controla inimigos e fortalece as cartas de Rhen.")
                            GuideParagraph("No solo, você escolhe um herói e o bot cuida do outro. Em dupla local, cada pessoa prepara seu herói e passa o aparelho. As escolhas da aventura mudam o caminho e a preparação da luta final.")
                            GuideParagraph("Este APK funciona offline, com cenas preparadas. A aventura é salva automaticamente.")
                        }
                        1 -> {
                            GuideParagraph("O símbolo à esquerda mostra a função, mesmo com as cartas sobrepostas. Toque na carta e em Ler para consultar o efeito do rank atual.")
                            listOf(CardType.ATTACK to "Ataque · causa dano.", CardType.GUARD to "Defesa · Guarda absorve dano; Postura provoca e reduz golpes.",
                                CardType.INSPIRATION to "Suporte · Elo fortalece Rhen ou promove suas cartas.",
                                CardType.CONTROL to "Controle · Prisão causa dano; a partir de Prata, pode congelar.",
                                CardType.BRIDGE to "Ponte · ataque um inimigo ou envie à dupla.").forEach { (type, label) ->
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    CardRoleSeal(type, Modifier.size(30.dp))
                                    Text(label, color = world.text, fontSize = 14.sp, modifier = Modifier.weight(1f))
                                }
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                                CardRank.entries.forEach { rank -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    CardRankCrest(rank)
                                    Text(rank.displayName, color = world.rank(rank), fontSize = 13.sp)
                                } }
                            }
                            GuideParagraph("Três metais: Bronze, Prata e Ouro. A cor da moldura indica o rank e muda os efeitos da técnica. O símbolo no canto indica a função: ataque, defesa, suporte ou Ponte. O nome do rank continua na leitura da carta.")
                        }
                        2 -> {
                            GuideParagraph("1. Leia a intenção acima de cada inimigo: ela mostra o que ele fará e quem será atingido.")
                            GuideParagraph("2. Prepare até ${rules.paidActionsPerTurn} ações. Toque numa carta e depois no alvo iluminado, ou arraste até ele. A fila mostra a ordem; toque no × de uma jogada para desfazê-la.")
                            GuideParagraph("3. Use Mover grátis uma vez para reorganizar a mão antes das ações. Ele não joga o efeito da carta nem gasta uma ação. Em Ler também é possível marcar uma carta para descarte no fim do turno.")
                            GuideParagraph("4. Toque em Lutar. A dupla alterna as ações, começando por quem tem a Iniciativa; depois os inimigos agem. Ações vazias viram passar. A mão é reposta no próximo turno.")
                            GuideParagraph("Enquanto você escolhe, a mão mostra apenas a prévia do seu plano. A Vida só muda ao confirmar; a jogada secreta da dupla ainda pode alterar o resultado.")
                        }
                        3 -> {
                            GuideParagraph("Fusão: aproxime cartas da mesma técnica, abaixo de Ouro e sem Inspirada. Bronze + Bronze vira Prata; Prata + Bronze vira Ouro. A prévia mostra a fusão antes de Lutar.")
                            GuideParagraph("Centelhas: uma ação que gere fusões dá no máximo 1 Centelha; fusões da compra não dão. O teto é ${rules.sparkTurnCapPerHero} por herói a cada turno.")
                            GuideParagraph("Ponte: envie para a borda esquerda da mão da dupla. Se fundir com a Ponte de lá, os dois podem ganhar Centelha. A carta chega Em trânsito e só pode agir no próximo turno.")
                            GuideParagraph("Supremo: com ${rules.sparkMeterMax} Centelhas, U acende no próximo início de turno e fica disponível por ${rules.ultimateWindowTurns} turnos. Usá-lo custa 1 ação. Se os dois usarem seus Supremos no mesmo turno e a luta continuar, ativam a Ressonância.")
                            GuideParagraph("Use Combinar para comunicar sua intenção à dupla. O sinal ajuda a coordenar; você ainda precisa preparar a carta.")
                            onOpenRules?.let { TextButton(onClick = it) { Text("Consultar regras detalhadas") } }
                        }
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    TextButton(onClick = { page-- }, enabled = page > 0) { Text("Anterior") }
                    GameButton(onClick = { if (page < titles.lastIndex) page++ else onDismiss() }) {
                        Text(if (page < titles.lastIndex) "Próximo" else "Vamos jogar")
                    }
                }
            }
        }
    }
}

@Composable
private fun GuideParagraph(text: String) {
    Text(text, color = LocalWorldVisualTheme.current.text, fontSize = 15.sp, lineHeight = 22.sp)
}
