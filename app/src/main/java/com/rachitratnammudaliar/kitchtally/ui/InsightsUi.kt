package com.rachitratnammudaliar.kitchtally.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.rachitratnammudaliar.kitchtally.domain.*
import com.rachitratnammudaliar.kitchtally.data.toExtra
import java.time.LocalDate
import kotlinx.coroutines.*

@Composable
private fun Figure(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        Text(value, style = MaterialTheme.typography.titleSmall)
    }
}

@Composable
internal fun ReportButton(state: PantryState, start: LocalDate, today: LocalDate, currency: String, limit: Long) {
    var open by remember { mutableStateOf(false) }
    TextButton(onClick = { open = true }) { Text("Daily breakdown & export") }
    if (!open) return
    var range by remember { mutableStateOf("Week") }
    var a by remember { mutableStateOf(start.toString()) }
    var b by remember { mutableStateOf(start.plusDays(6).toString()) }
    val month = if (today in start..start.plusDays(6)) today else start
    val from = when (range) {
        "Week" -> reportStart(state,start)
        "Month" -> month.withDayOfMonth(1)
        else -> runCatching { LocalDate.parse(a) }.getOrNull()
    }
    val to = when (range) {
        "Week" -> start.plusDays(6)
        "Month" -> month.withDayOfMonth(month.lengthOfMonth())
        else -> runCatching { LocalDate.parse(b) }.getOrNull()
    }
    val rows = remember(state,from,to,range) {
        if (from == null || to == null || to < from || to > from.plusDays(365)) emptyList()
        else Insights.days(from,to,state.entriesByItem.values, if (range == "Week") reportLogs(state,start).map { it.toExtra() }
            else state.quickLogs.filterNot { it.createdAt < state.weekCutoffMs && it.epochDay == state.weekFresh?.toEpochDay() }.map { it.toExtra() })
    }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var result by remember { mutableStateOf("") }
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) scope.launch {
            result = withContext(Dispatchers.IO) {
                runCatching {
                    requireNotNull(context.contentResolver.openOutputStream(uri,"wt")).bufferedWriter().use { it.write(Insights.csv(rows,currency)) }
                    "Report saved"
                }.getOrElse { "Could not save report" }
            }
        }
    }
    fun money(v: Long) = Money.format(v,currency)
    AlertDialog(onDismissRequest = { open = false }, title = { Text("Spending & use") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                ChipRow(listOf("Week","Month","Custom"),range,{ it },{ range = it; result = "" })
                if (range == "Custom") {
                    OutlinedTextField(a,{ a = it.take(10) },label = { Text("From · YYYY-MM-DD") },singleLine = true)
                    OutlinedTextField(b,{ b = it.take(10) },label = { Text("To · YYYY-MM-DD") },singleLine = true)
                }
                if (rows.isEmpty()) Hint("Choose up to 366 days in chronological order.", error = true)
                else {
                    val total = rows.sumOf { it.spent }
                    val elapsed = rows.count { it.date <= today }.coerceAtLeast(1)
                    Text("$from – $to",style = MaterialTheme.typography.labelLarge)
                    Figure("Groceries", money(rows.sumOf { it.paid }))
                    Figure("Quick logs",money(rows.sumOf { it.outside }))
                    Figure("Total spent",money(total))
                    if (range == "Week" && limit > 0) {
                        Figure(if (total <= limit) "Budget left" else "Over budget",money(kotlin.math.abs(limit-total)))
                        if (rows.any { it.date == today } && limit > total)
                            Figure("Available per day",money((limit-total)/rows.count { it.date >= today }))
                    }
                    if (range == "Month" && rows.any { it.date == today })
                        Figure("Projected at current pace",money(Math.round(total.toDouble()*rows.size/elapsed)))
                    HorizontalDivider()
                    Figure("Personal use",money(rows.sumOf { it.eaten }))
                    Figure("Shared",money(rows.sumOf { it.shared }))
                    Figure("Thrown away",money(rows.sumOf { it.wasted }))
                    Figure("Gift values entered",money(rows.sumOf { it.gifts }))
                    val unknown = rows.sumOf { it.unknown }
                    if (unknown > 0) Hint("$unknown entries lack complete prices. Totals exclude missing values.")
                    HorizontalDivider()
                    Text("Daily spending",style = MaterialTheme.typography.titleSmall)
                    val peak = rows.maxOf { it.spent }.coerceAtLeast(1L)
                    rows.filter { rows.size <= 7 || it.spent > 0 }.forEach { day ->
                        Figure(day.date.toString(),money(day.spent))
                        LinearProgressIndicator(progress = { day.spent.toFloat()/peak },modifier = Modifier.fillMaxWidth())
                    }
                    if (result.isNotBlank()) Hint(result)
                }
            }
        }, confirmButton = { TextButton(enabled = rows.isNotEmpty(),onClick = { export.launch("Kitchtally-$from-$to.csv") }) { Text("Export CSV") } },
        dismissButton = { TextButton(onClick = { open = false }) { Text("Close") } })
}

@Composable
internal fun BatchPanel(entries: List<com.rachitratnammudaliar.kitchtally.domain.Entry>, unit: QtyUnit, currency: String, today: LocalDate) {
    var open by remember { mutableStateOf(false) }
    if (entries.isEmpty()) return
    val ledger = remember(entries) { BatchCosts(entries) }
    fun money(n: Long?) = n?.let { Money.format(it,currency) } ?: "Unknown"
    TextButton(onClick = { open = !open }) { Text(if (open) "Hide breakdown" else "Stock value · ${money(ledger.remaining())}  ›") }
    if (!open) return
    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Remaining purchases",style = MaterialTheme.typography.titleMedium)
            if (ledger.lots.isEmpty()) Text("No stock left")
            ledger.lots.forEach { lot ->
                val e = lot.source
                Figure(listOf(e.date.toString(),e.brand,e.shop).filter { it.isNotBlank() }.joinToString(" · "), money(lot.remaining))
                Text("${unit.label(lot.left)} left of ${unit.label(e.quantity)} · ${money(lot.value)} originally",style = MaterialTheme.typography.bodySmall)
                e.expiry?.let { Hint(if (it < today) "Date passed · $it" else "Best before $it") }
            }
            val priced = entries.filter { it.type == EventType.BOUGHT && !it.free }.mapNotNull { e -> Pantry.unitPriceMinor(e,unit)?.let { e to it } }
            priced.minByOrNull { it.second }?.let { Figure("Lowest recorded ${unit.priceLabel} · ${it.first.shop.ifBlank { it.first.date.toString() }}",money(it.second)) }
            val used = ledger.uses.filter { !it.entry.thrown && it.entry.date in today.minusDays(27)..today }.sumOf { it.entry.quantity }
            if (used > 0) {
                Figure("Used in 28 days",unit.label(Qty.round(used)))
                val days = kotlin.math.ceil(ledger.lots.sumOf { it.left } * 28 / used).toInt()
                if (days > 0) Hint("About $days days left at the last 28 days’ pace.")
            }
            HorizontalDivider()
            Text("Recent uses",style = MaterialTheme.typography.titleSmall)
            Hint("Selected brand first, then oldest stock. Partial uses share the purchase total down to the last cent.")
            ledger.uses.asReversed().filter { it.entry.type != EventType.ADJUST }.take(12).forEach {
                val label = when { it.entry.thrown -> "Waste"; it.entry.type == EventType.SHARED -> "Shared"; else -> "Used" }
                Figure("${it.entry.date} · $label ${unit.label(it.entry.quantity)}",money(it.worth))
            }
        }
    }
}
