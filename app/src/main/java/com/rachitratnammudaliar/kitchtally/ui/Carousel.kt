package com.rachitratnammudaliar.kitchtally.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import com.rachitratnammudaliar.kitchtally.data.Event
import com.rachitratnammudaliar.kitchtally.data.Item
import com.rachitratnammudaliar.kitchtally.data.unitValue
import com.rachitratnammudaliar.kitchtally.domain.Money
import kotlinx.coroutines.launch

/**
 * The labels of a carousel with their counts, plus little dots under them, like a photo carousel.
 * Tap a label or swipe the page below; both stay in step.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PagerTabs(labels: List<String>, counts: List<Int>, pager: PagerState, modifier: Modifier = Modifier) {
    val scope = rememberCoroutineScope()
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)).padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            labels.forEachIndexed { i, label ->
                val on = pager.currentPage == i
                Row(
                    Modifier.weight(1f).clip(RoundedCornerShape(16.dp))
                        .background(if (on) MaterialTheme.colorScheme.surface else androidx.compose.ui.graphics.Color.Transparent)
                        .clickable { scope.launch { pager.animateScrollToPage(i) } }
                        .padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val color = if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Medium, color = color, maxLines = 1)
                    Text("  ${counts[i]}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = color)
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            labels.indices.forEach { i ->
                val on = pager.currentPage == i
                Box(
                    Modifier.padding(horizontal = 3.dp).height(6.dp).width(if (on) 18.dp else 6.dp).clip(CircleShape)
                        .background(if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                )
            }
        }
    }
}

/**
 * Fix one logged entry on the spot: its amount and, for a purchase, its price. Save, delete, or leave it.
 * [item] says which unit the amount is in.
 */
@Composable
fun EditEventDialog(event: Event, item: Item, currency: String, onDismiss: () -> Unit, onSave: (quantity: Double, priceMinor: Long?) -> Unit, onDelete: () -> Unit) {
    val bought = event.type == "BOUGHT"
    val unit = item.unitValue()
    // % items are typed as a percentage (25 for a quarter), everything else in its own unit.
    val shown = if (unit.isLevel) event.quantity * 100.0 else event.quantity
    var qty by remember { mutableStateOf(com.rachitratnammudaliar.kitchtally.domain.Qty.round(shown).toString().removeSuffix(".0")) }
    val original = if (event.free) event.valueMinor else event.priceMinor
    var price by remember { mutableStateOf(original?.let { Money.minorToInput(it) } ?: "") }
    val qtyValue = qty.trim().replace(',', '.').toDoubleOrNull()
    val priceValue = if (price.isBlank()) null else Money.parseToMinor(price)
    val priceOk = !bought || price.isBlank() || priceValue != null
    val ok = qtyValue != null && qtyValue > 0.0 && qtyValue < 100_000.0 && priceOk
    val amountLabel = if (unit.isLevel) "Amount (% of a full one)" else "Amount (${unit.plural})"
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text((if (bought) "Bought " else "Used ") + item.name) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Now: ${item.unitValue().label(event.quantity)}" + (if (bought && original != null) " · ${Money.format(original, currency)}" else ""), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(
                    value = qty, onValueChange = { qty = it.take(8) }, label = { Text(amountLabel) }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth(),
                )
                if (bought) {
                    OutlinedTextField(
                        value = price, onValueChange = { price = it.take(9) }, label = { Text(if (event.free) "Estimated worth ($currency)" else "Price paid ($currency)") }, singleLine = true, isError = !priceOk,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = { onSave(qtyValue?.let { if (unit.isLevel) it / 100.0 else it } ?: event.quantity, priceValue) }, enabled = ok) { Text("Save") } },
        dismissButton = {
            Row {
                TextButton(onClick = onDelete) { Text("Delete", color = MaterialTheme.colorScheme.error) }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        },
    )
}
