package br.com.ressonancia.prototype.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.prototype.AppLinks
import br.com.ressonancia.prototype.BuildConfig
import br.com.ressonancia.prototype.ExcludeDialogFromScrollCapture

/** Modal "Sobre e privacidade" acessível a partir de Mais. */
@Composable
internal fun AboutAndPrivacyDialog(onDismiss: () -> Unit) {
    val world = LocalWorldVisualTheme.current
    val rules = RulesetCatalogue.closedTestJourneyRuleset
    val uriHandler = LocalUriHandler.current
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        ExcludeDialogFromScrollCapture()
        GameSurface(
            color = world.surface,
            border = BorderStroke(1.5.dp, world.accent),
            modifier = Modifier
                .fillMaxWidth(.94f)
                .heightIn(max = 600.dp)
                .testTag("about-privacy-dialog")
        ) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "SOBRE E PRIVACIDADE",
                        color = world.accent,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.heightIn(min = 48.dp).testTag("about-privacy-close")
                    ) {
                        Text("Fechar", color = world.text)
                    }
                }
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Ressonância · v${BuildConfig.VERSION_NAME}",
                        color = world.text,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = GameDisplayFont
                    )
                    Text(
                        text = "Código da versão: ${BuildConfig.VERSION_CODE} · Regras da jornada: ${rules.rulesetVersion}",
                        color = world.muted,
                        fontSize = 13.sp
                    )
                    EloDivider(Modifier.fillMaxWidth())
                    Text(
                        text = "Política de privacidade",
                        color = world.accent,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = GameDisplayFont
                    )
                    Text(
                        text = "Este é um jogo offline. Nenhum dado pessoal, anúncio, rastreador ou telemetria é coletado ou enviado automaticamente pela internet.",
                        color = world.text,
                        fontSize = 14.sp,
                        lineHeight = 20.sp
                    )
                    Text(
                        text = "Sua aventura, coleção de cartas, Diamantes, Crônica e preferências ficam gravados exclusivamente no armazenamento local do aparelho. O relatório da partida só sai do dispositivo quando você escolhe compartilhar ou copiar manualmente.",
                        color = world.text,
                        fontSize = 14.sp,
                        lineHeight = 20.sp
                    )
                    Text(
                        text = "Política completa: ${AppLinks.PRIVACY_POLICY_URL}",
                        color = world.muted,
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        modifier = Modifier.testTag("about-privacy-policy-url")
                    )
                    GameOutlinedButton(
                        onClick = {
                            // Sem navegador instalado, a URL continua visível no texto acima.
                            runCatching { uriHandler.openUri(AppLinks.PRIVACY_POLICY_URL) }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("about-privacy-policy-link")
                    ) {
                        Text("Ler a política completa no navegador", fontWeight = FontWeight.SemiBold)
                    }
                    EloDivider(Modifier.fillMaxWidth())
                    Text(
                        text = "Como enviar feedback no Teste Fechado",
                        color = world.accent,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = GameDisplayFont
                    )
                    Text(
                        text = "1. Jogue uma jornada ou combate e observe o ritmo, a clareza das cartas e os combos.\n" +
                            "2. Abra Mais › Opções · Exportar relatório de feedback.\n" +
                            "3. Toque em \"Exportar relatório de feedback\" (ou \"Copiar JSON / Salvar\") e envie o texto ou arquivo junto com suas observações pelo canal do Teste Fechado.",
                        color = world.text,
                        fontSize = 14.sp,
                        lineHeight = 20.sp
                    )
                }
                GameButton(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Entendi", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
