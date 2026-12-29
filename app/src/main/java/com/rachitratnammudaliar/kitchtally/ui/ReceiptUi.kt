package com.rachitratnammudaliar.kitchtally.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.rachitratnammudaliar.kitchtally.data.unitValue
import com.rachitratnammudaliar.kitchtally.domain.*

@Composable
internal fun ReceiptDialog(state: PantryState, currency: String, close: () -> Unit, apply: (List<TripLine>,Long) -> Unit) {
    var raw by remember { mutableStateOf("") }
    var index by remember { mutableStateOf(-1) }
    val scan = remember(raw) { Receipt.read(raw) }
    var lines by remember { mutableStateOf(emptyList<TripLine>()) }
    val row = scan.rows.getOrNull(index)
    var query by remember(index) { mutableStateOf("") }
    var chosen by remember(index) { mutableStateOf(0L) }
    var amount by remember(index,chosen) { mutableStateOf("") }
    var paid by remember(index) { mutableStateOf(row?.paid?.let { Money.minorToInput(it) }.orEmpty()) }
    val selected = state.item(chosen)
    val cents = Money.parseToMinor(paid)
    val q = Qty.parse(amount)?.let { if (selected?.unitValue()?.isLevel == true) Qty.round(it/100) else it }
    AlertDialog(onDismissRequest = close,
        title = { Text(if (index < 0) "Paste receipt" else if (row == null) "Review trip" else "Line ${index+1} of ${scan.rows.size}") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (index < 0) {
                    OutlinedTextField(raw,{ raw = it.take(16000) }, label = { Text("Receipt text") }, minLines = 4,maxLines = 9)
                    Hint("One product and total per line, e.g. Chicken 1,80 A. Confirm the full quantity for each line.")
                    if (raw.isNotBlank()) Text("${scan.rows.size} products · ${scan.skipped.size} lines to check")
                } else if (row != null) {
                    Text(row.name,style = MaterialTheme.typography.titleMedium)
                    if (row.discount > 0) Hint("Discount applied · ${Money.format(row.discount,currency)}")
                    OutlinedTextField(query,{ query = it; chosen = 0L },label = { Text("Find pantry item") },singleLine = true)
                    val matches = state.items.filter { query.isBlank() || Insights.matches(it.name,query) }
                        .sortedByDescending { row.name.contains(it.name,true) || Insights.matches(it.name,row.name) }.take(8)
                    ChipRow(matches,selected,{ it.name },{ chosen = it.id })
                    if (matches.isEmpty()) Hint("No match. Change the search or skip this line.")
                    if (selected != null) {
                        val u = selected.unitValue()
                        NumberField(amount,{ amount = it }, if (u.isLevel) "Total %" else "Total ${u.plural}")
                        NumberField(paid,{ paid = it },"Total paid ($currency)")
                    }
                    TextButton(onClick = { index++ }) { Text("Skip line") }
                } else {
                    lines.forEach { Text("${state.item(it.itemId)?.name} · ${state.item(it.itemId)?.unitValue()?.label(it.amount)} · ${Money.format(it.priceMinor ?: 0L,currency)}") }
                    Text("Products · ${Money.format(Trip.totalMinor(lines),currency)}")
                    if (scan.deposit > 0) Hint("Deposit · ${Money.format(scan.deposit,currency)} included in receipt check only.")
                    if (scan.skipped.isNotEmpty()) Text("Check manually\n" + scan.skipped.joinToString("\n"))
                    Hint("Nothing is saved until you save the shop trip.")
                    TextButton(onClick = { index = -1; lines = emptyList() }) { Text("Start over") }
                }
            }
        },confirmButton = {
            when {
                index < 0 -> TextButton(enabled = scan.rows.isNotEmpty(),onClick = { index = 0 }) { Text("Review") }
                row != null -> TextButton(enabled = selected != null && q != null && q > 0 && cents != null,
                    onClick = { lines = lines + TripLine(chosen,q ?: 0.0,cents); index++ }) { Text("Include") }
                else -> TextButton(enabled = lines.isNotEmpty(),onClick = { apply(lines,scan.deposit) }) { Text("Add to trip") }
            }
        }, dismissButton = { TextButton(onClick = close) { Text("Cancel") } })
}
