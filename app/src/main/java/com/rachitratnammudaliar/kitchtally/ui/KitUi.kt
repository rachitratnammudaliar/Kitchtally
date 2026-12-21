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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.rachitratnammudaliar.kitchtally.data.Item
import com.rachitratnammudaliar.kitchtally.data.unitValue
import com.rachitratnammudaliar.kitchtally.domain.BulkAdd
import com.rachitratnammudaliar.kitchtally.domain.Money
import com.rachitratnammudaliar.kitchtally.domain.StockStatus
import kotlinx.coroutines.launch
import java.time.LocalDate

/** A kit (group) shown as one tile on Pantry. */
data class KitRef(val name: String)

/** Items in a list, with each kit's items folded into one tile where its first item would be. */
fun foldKits(list: List<Item>): List<Any> {
    val seen = mutableSetOf<String>()
    return list.mapNotNull { if (it.groupName.isBlank()) it else if (seen.add(it.groupName.lowercase())) KitRef(it.groupName) else null }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun KitTile(name: String, items: List<Item>, inStock: Int, onClick: () -> Unit, onLongClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).combinedClickable(onClick = onClick, onLongClick = onLongClick),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
    ) {
        Column(Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            // A little 2 x 2 of what's inside, like a folder.
            Column(Modifier.size(76.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                items.take(4).chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { pair.forEach { ItemImage(it.name, it.photoFile, size = 36.dp, category = it.category) } }
                }
            }
            Text(name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
            Text("$inStock of ${items.size} in stock", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSecondaryContainer, maxLines = 1)
        }
    }
}

/** Hold a tile: where it sits on Pantry, hide it, or put it in a kit. */
@Composable
fun TileMenu(title: String, items: List<Item>, kits: List<String>, isKit: Boolean, vm: PantryViewModel, onChangeAmount: (() -> Unit)?, onDismiss: () -> Unit) {
    var kitText by rememberSaveable { mutableStateOf("") }
    var choosingKit by rememberSaveable { mutableStateOf(false) }
    val hidden = items.all { it.hiddenHome }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                @Composable
                fun Option(label: String, action: () -> Unit) {
                    Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.fillMaxWidth().clickable { action() }.padding(vertical = 12.dp))
                }
                if (onChangeAmount != null) Option("± Change amount") { onDismiss(); onChangeAmount() }
                Option("⬆️ Move to the front") { vm.moveOnHome(items, true); onDismiss() }
                Option("⬇️ Move to the end") { vm.moveOnHome(items, false); onDismiss() }
                if (items.any { it.homeOrder != 0 }) Option("↩️ Back to its usual place") { vm.moveOnHome(items, null); onDismiss() }
                Option(if (hidden) "👁️ Show on Pantry again" else "🙈 Hide from Pantry (stays in All items and Inventory)") { vm.setHiddenHome(items, !hidden); onDismiss() }
                if (!isKit) {
                    val item = items.single()
                    if (item.groupName.isNotBlank()) Option("📤 Take out of ${item.groupName}") { vm.setGroup(item, ""); onDismiss() }
                    else Option("📁 Put in a kit…") { choosingKit = true }
                    if (choosingKit) {
                        HorizontalDivider()
                        if (kits.isNotEmpty()) ChipRow(kits, null, { it }, { vm.setGroup(item, it); onDismiss() })
                        OutlinedTextField(value = kitText, onValueChange = { kitText = it.take(30) }, label = { Text("New kit name") }, singleLine = true, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
                        TextButton(enabled = kitText.isNotBlank(), onClick = { vm.setGroup(item, kitText); onDismiss() }) { Text("Put it in $kitText") }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } },
    )
}

/** Paste a whole list (a medicine kit, toiletries): one line per thing. */
@Composable
fun AddManyDialog(vm: PantryViewModel, kits: List<String>, snackbar: SnackbarHostState, startKit: String = "Medicine kit", onDismiss: () -> Unit) {
    val scope = rememberCoroutineScope()
    var kit by rememberSaveable { mutableStateOf(startKit) }
    var category by rememberSaveable { mutableStateOf("Health") }
    var text by rememberSaveable { mutableStateOf("") }
    var value by rememberSaveable { mutableStateOf("") }
    val lines = BulkAdd.parse(text)
    val valueMinor = value.takeIf { it.isNotBlank() }?.let { Money.parseToMinor(it) }
    val valueBad = value.isNotBlank() && valueMinor == null
    AlertDialog(
        onDismissRequest = onDismiss,
        // Add all sits at the top, so the keyboard never hides it.
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Add many", modifier = Modifier.weight(1f))
                Button(enabled = lines.isNotEmpty() && !valueBad, onClick = {
                    val k = kit.trim()
                    vm.addKit(k, category, lines) { n ->
                        scope.launch { snackbar.currentSnackbarData?.dismiss(); snackbar.showSnackbar("Added $n thing${if (n == 1) "" else "s"}${if (k.isNotEmpty()) " to $k" else ""}") }
                    }
                    if (k.isNotEmpty() && valueMinor != null) vm.setKitValue(k, valueMinor)
                    onDismiss()
                }) { Text("Add all") }
            }
        },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = kit, onValueChange = { kit = it.take(30) }, label = { Text("Kit name (empty = no kit)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                if (kits.isNotEmpty()) ChipRow(kits, kits.firstOrNull { it.equals(kit, ignoreCase = true) }, { it }, { kit = it })
                Text("Type", style = MaterialTheme.typography.labelLarge)
                val cats = listOf("Health", "Personal care", "Household", "Spices", "Stock", "Other")
                ChipRow(cats, category, { it }, { category = it })
                OutlinedTextField(
                    value = text, onValueChange = { text = it.take(6000) },
                    label = { Text("Paste your list, one per line") },
                    placeholder = { Text("Paracetamol, 20 tablets\nIbuprofen, 10 tablets, 03/2027\nPlasters, 1 box") },
                    minLines = 5, maxLines = 12, modifier = Modifier.fillMaxWidth().heightIn(min = 140.dp),
                )
                Hint("Each line: name, then how many, a price and a best-before date if you like. Only the name is needed.")
                if (lines.isNotEmpty()) {
                    Text("${lines.size} thing${if (lines.size == 1) "" else "s"}: " + lines.take(6).joinToString(" · ") { "${it.name} ${it.unit.label(it.amount)}" } + if (lines.size > 6) " …" else "", style = MaterialTheme.typography.bodySmall)
                }
                NumberField(value, { value = it }, "Whole kit is worth (optional)", isError = valueBad, error = "Type a price like 24.60", placeholder = "one value for the whole kit")
                Hint("Not counted as spending: it's what you already have.")
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

/** Everything in one kit, with the kit's own value. */
@Composable
fun KitDialog(
    vm: PantryViewModel, state: PantryState, kit: String, currency: String, today: LocalDate, kitValue: Long?, snackbar: SnackbarHostState,
    onOpen: (Long) -> Unit, onAddMore: () -> Unit, onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var value by rememberSaveable { mutableStateOf(kitValue?.let { Money.minorToInput(it) }.orEmpty()) }
    var menuFor by rememberSaveable { mutableStateOf(0L) }
    val items = state.items.filter { it.groupName.equals(kit, ignoreCase = true) }.sortedBy { it.name.lowercase() }
    val minor = value.takeIf { it.isNotBlank() }?.let { Money.parseToMinor(it) }
    state.item(menuFor)?.let { m ->
        TileMenu(m.name, listOf(m), emptyList(), false, vm, null) { menuFor = 0L }
    }
    Dialog(onDismissRequest = { onDismiss() }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(Modifier.fillMaxSize().systemBarsPadding()) {
                Row(Modifier.fillMaxWidth().padding(start = 8.dp, end = 16.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = onDismiss) { Text("Close") }
                    Text("📁 $kit", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(104.dp), modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.weight(1f)) {
                                    NumberField(value, { value = it }, "Whole kit is worth ($currency)", isError = value.isNotBlank() && minor == null, error = "Type a price like 24.60", placeholder = "optional")
                                }
                                TextButton(enabled = value.isBlank() || minor != null, onClick = {
                                    vm.setKitValue(kit, minor)
                                    scope.launch { snackbar.currentSnackbarData?.dismiss(); snackbar.showSnackbar(if (minor == null) "Kit value cleared" else "$kit is worth ${Money.format(minor, currency)}") }
                                }) { Text("Save") }
                            }
                            Hint("Inventory counts the kit at this value instead of each thing's price.")
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = onAddMore, modifier = Modifier.weight(1f)) { Text("+ Add more") }
                                OutlinedButton(onClick = { vm.moveOnHome(items, false) }, modifier = Modifier.weight(1f)) { Text("Move kit to end") }
                            }
                            Text("${items.size} things · hold one to take it out or move it", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    items.forEach { i ->
                        item(key = i.id) {
                            ItemTile(i, state.stock(i.id), StockStatus.OK, false, onClick = { onOpen(i.id) }, onLongClick = { menuFor = i.id })
                        }
                    }
                }
            }
        }
    }
}
