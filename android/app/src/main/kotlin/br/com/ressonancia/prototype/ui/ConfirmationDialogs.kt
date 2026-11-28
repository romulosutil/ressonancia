package br.com.ressonancia.prototype.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import br.com.ressonancia.prototype.ExcludeDialogFromScrollCapture

/**
 * Asks before an action overwrites the single saved adventure. The UI only asks; the persistence
 * policy stays in the ViewModel, which is not called unless [onConfirm] runs.
 */
@Composable
internal fun ReplaceSaveDialog(
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
    titlePt: String = "Substituir a aventura salva?",
    messagePt: String = "Você já tem uma aventura em andamento. Se continuar, ela será substituída e o progresso atual será perdido.",
    confirmLabelPt: String = "Substituir"
) {
    val world = LocalWorldVisualTheme.current
    Dialog(onDismissRequest = onCancel) {
        ExcludeDialogFromScrollCapture()
        GameSurface(
            color = world.surfaceRaised,
            shape = GameShapes.Panel,
            border = BorderStroke(1.dp, world.muted),
            modifier = Modifier.fillMaxWidth().testTag("replace-save-dialog")
        ) {
            Column(
                modifier = Modifier.padding(18.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(text = titlePt, color = world.accent, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Text(text = messagePt, color = world.text, fontSize = 14.sp)
                GameOutlinedButton(
                    onClick = onCancel,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("replace-save-cancel")
                ) { Text("Cancelar") }
                GameButton(
                    onClick = onConfirm,
                    colors = ButtonDefaults.buttonColors(containerColor = world.secondary, contentColor = contentOn(world.secondary)),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("replace-save-confirm")
                ) { Text(confirmLabelPt, fontWeight = FontWeight.Bold) }
            }
        }
    }
}
