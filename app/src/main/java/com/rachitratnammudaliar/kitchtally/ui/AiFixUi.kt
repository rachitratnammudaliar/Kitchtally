package com.rachitratnammudaliar.kitchtally.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.rachitratnammudaliar.kitchtally.data.Item
import com.rachitratnammudaliar.kitchtally.data.unitValue
import com.rachitratnammudaliar.kitchtally.domain.AiFix
import androidx.compose.runtime.remember
import com.rachitratnammudaliar.kitchtally.data.unitValue
import com.rachitratnammudaliar.kitchtally.domain.BulkAdd
import com.rachitratnammudaliar.kitchtally.domain.Money
import com.rachitratnammudaliar.kitchtally.domain.StockStatus
import java.time.LocalDate
import kotlinx.coroutines.launch

/**
 * Fix with AI: copy your pantry for Claude or ChatGPT, paste back the change lines it writes,
 * check each change, then apply. Nothing leaves your phone unless you paste it somewhere yourself.
 */
@Composable
fun AiFixDialog(vm: PantryViewModel, state: PantryState, kits: List<String>, snackbar: SnackbarHostState, outerScope: kotlinx.coroutines.CoroutineScope, onDismiss: () -> Unit) {
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    var text by rememberSaveable { mutableStateOf("") }
    val steps = remember(text, state.items, kits) { AiFix.plan(text, state.items.map { it.name }, kits) }
    // Every working change starts ticked, except deletes: you tick those yourself.
    var off by rememberSaveable(text) { mutableStateOf(steps.mapIndexedNotNull { i, s -> if (s.risky) i else null }.toSet()) }
    val chosen = steps.filterIndexed { i, s -> s.ok && i !in off }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(Modifier.fillMaxSize().systemBarsPadding()) {
                Row(Modifier.fillMaxWidth().padding(start = 8.dp, end = 16.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = onDismiss) { Text("Close") }
                    Text("Fix with AI", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Button(enabled = chosen.isNotEmpty(), onClick = {
                        vm.applyFix(state, chosen) { n ->
                            outerScope.launch { snackbar.showSnackbar("$n change${if (n == 1) "" else "s"} made") }
                        }
                        onDismiss()
                    }) { Text("Apply ${chosen.size}") }
                }
                LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("1. Copy your pantry, paste it into Claude or ChatGPT and say what to fix.", style = MaterialTheme.typography.bodyMedium)
                            OutlinedButton(onClick = {
                                val lines = state.items.sortedBy { it.name.lowercase() }.map { i ->
                                    "${i.name} | ${i.category} | ${i.unitValue().name.lowercase()} | ${com.rachitratnammudaliar.kitchtally.domain.Qty.format(state.stock(i.id))}" + (if (i.groupName.isNotBlank()) " | ${i.groupName}" else "")
                                }
                                clipboard.setText(AnnotatedString(AiFix.prompt(lines)))
                                scope.launch { snackbar.currentSnackbarData?.dismiss(); snackbar.showSnackbar("Copied. Paste it into Claude or ChatGPT") }
                            }, modifier = Modifier.fillMaxWidth()) { Text("📋 Copy my pantry for AI") }
                            Text("2. Paste what it answers here. You'll see every change before anything happens.", style = MaterialTheme.typography.bodyMedium)
                            OutlinedTextField(
                                value = text, onValueChange = { text = it.take(20000) },
                                label = { Text("Paste the change lines") },
                                placeholder = { Text("SET Toothpaste = 1\nUSED Vitamin D3 Pills = 15") },
                                minLines = 4, maxLines = 10, modifier = Modifier.fillMaxWidth(),
                            )
                            if (text.isNotBlank() && steps.isEmpty()) Hint("No change lines found. Each line starts with SET, USED, RENAME, CATEGORY, NOTE, KIT, ADD TO KIT, HIDE, SHOW or DELETE.")
                            if (steps.isNotEmpty()) Text(
                                "${steps.count { it.ok }} of ${steps.size} changes ready" + if (steps.any { it.risky && it.ok }) ". Deletes are off until you tick them" else "",
                                style = MaterialTheme.typography.titleSmall,
                            )
                        }
                    }
                    itemsIndexed(steps) { i, s ->
                        Row(
                            Modifier.fillMaxWidth().clickable(enabled = s.ok) { off = if (i in off) off - i else off + i }.padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(checked = s.ok && i !in off, enabled = s.ok, onCheckedChange = { off = if (it) off - i else off + i })
                            Column(Modifier.weight(1f)) {
                                Text(
                                    s.label, style = MaterialTheme.typography.bodyLarge,
                                    color = when { !s.ok -> MaterialTheme.colorScheme.onSurfaceVariant; s.risky -> MaterialTheme.colorScheme.error; else -> MaterialTheme.colorScheme.onSurface },
                                )
                                s.problem?.let { Text("Skipped: $it", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }
                            }
                        }
                    }
                }
            }
        }
    }
}
