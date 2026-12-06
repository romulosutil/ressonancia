package br.com.ressonancia.prototype.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import br.com.ressonancia.prototype.ExcludeDialogFromScrollCapture

/** A nonmodal cue. Acknowledging it changes tutorial progress only. */
@Composable
internal fun FirstMatchTipPrompt(tip: FirstMatchTip?, onAcknowledge: (String) -> Unit, onDismissAll: () -> Unit, compact: Boolean = false) {
    if (tip == null) return
    val world = LocalWorldVisualTheme.current
    var menu by remember(tip.key) { mutableStateOf(false) }
    var expanded by remember(tip.key) { mutableStateOf(false) }
    if (expanded) AlertDialog(
        onDismissRequest = { expanded = false },
        modifier = Modifier.testTag("first-match-tip-dialog"),
        title = {
            ExcludeDialogFromScrollCapture()
            Text(tip.title)
        },
        text = { Text(tip.body) },
        confirmButton = { TextButton(onClick = { expanded = false; onAcknowledge(tip.key) }) { Text("Entendi") } },
        dismissButton = { TextButton(onClick = { expanded = false }) { Text("Voltar ao jogo") } }
    )
    if (compact) {
        Box(Modifier.testTag("first-match-tip")) {
            IconButton(onClick = { expanded = true }, modifier = Modifier.size(48.dp)
                .testTag("read-contextual-tip").semantics { contentDescription = tip.title }) {
                Text("?", color = world.accent, fontSize = 18.sp)
            }
        }
        return
    }
    Row(Modifier.fillMaxWidth().testTag("first-match-tip").semantics { contentDescription = tip.title }
        .border(1.dp, world.outline.copy(alpha = .65f), GameShapes.Panel)
        .background(world.background.copy(alpha = .80f), GameShapes.Panel)
        .padding(start = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        WordSafeText("? ${tip.title}", color = world.text, fontSize = 14.sp, lineHeight = 17.sp,
            fontWeight = FontWeight.Medium, maxLines = 2,
            modifier = Modifier.weight(1f).clickable { expanded = true }
                .heightIn(min = 48.dp).wrapContentHeight(Alignment.CenterVertically)
                .testTag("read-contextual-tip"))
        IconButton(onClick = { onAcknowledge(tip.key) }, modifier = Modifier.testTag("acknowledge-tip")
            .semantics { contentDescription = "Entendi a dica" }) { CombatGlyphIcon(CombatGlyph.DOWN, world.accent, Modifier.size(18.dp)) }
        Box {
            IconButton(onClick = { menu = true }, modifier = Modifier.size(width = 48.dp, height = 48.dp)
                .semantics { contentDescription = "Opções das dicas" }) { Text("⋮", color = world.text.copy(alpha = 0.85f), fontSize = 20.sp) }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                DropdownMenuItem(text = { Text("Dispensar dicas") }, onClick = { menu = false; onDismissAll() },
                    modifier = Modifier.testTag("dismiss-all-tips"))
            }
        }
    }
}
