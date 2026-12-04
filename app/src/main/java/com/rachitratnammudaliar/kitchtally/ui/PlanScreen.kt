package com.rachitratnammudaliar.kitchtally.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.rachitratnammudaliar.kitchtally.domain.Categories
import com.rachitratnammudaliar.kitchtally.domain.Money
import com.rachitratnammudaliar.kitchtally.domain.PlanList
import com.rachitratnammudaliar.kitchtally.domain.PlannedBuy
import com.rachitratnammudaliar.kitchtally.domain.Stock
import java.time.LocalDate

/** Plan the shop: what you will buy this week and what you stock for winter, with estimates, and how the stock is lasting. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlanScreen(
    vm: PantryViewModel,
    state: PantryState?,
    today: LocalDate,
    currency: String,
    onBack: () -> Unit,
    onOpen: (Long) -> Unit,
    onAdd: () -> Unit,
    onAgenda: () -> Unit,
    onShopping: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val plan by vm.plan.collectAsState()
    val budgetsOn by vm.budgetsOn.collectAsState()
    val weeklyBudget by vm.weeklyBudgetMinor.collectAsState()
    var name by rememberSaveable { mutableStateOf("") }
    var qty by rememberSaveable { mutableStateOf("") }
    var cost by rememberSaveable { mutableStateOf("") }
    var stock by rememberSaveable { mutableStateOf(false) }
    val estimate = Money.parseToMinor(cost)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Plan") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") } },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item { SectionLabel("What I plan to buy") }
            item {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Item, for example Pasta") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = qty, onValueChange = { qty = it }, label = { Text("How many") }, singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                value = cost, onValueChange = { cost = it }, label = { Text("Estimated cost ($currency)") }, singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f),
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            FilterChip(selected = !stock, onClick = { stock = false }, label = { Text("This week") })
                            FilterChip(selected = stock, onClick = { stock = true }, label = { Text("Winter stock") })
                        }
                        Button(
                            onClick = {
                                vm.planAdd(PlannedBuy(name.trim(), qty.replace(',', '.').toDoubleOrNull()?.takeIf { it > 0 } ?: 1.0, estimate ?: 0L, stock))
                                name = ""; qty = ""; cost = ""
                            },
                            enabled = name.isNotBlank(),
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("Add to plan") }
                    }
                }
            }
            if (plan.isEmpty()) {
                item { Text("Nothing planned yet. Add what you want to buy and what you expect to pay.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            } else {
                itemsIndexed(plan) { index, buy ->
                    Card(Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(start = 16.dp, top = 8.dp, bottom = 8.dp, end = 4.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                val q = if (buy.quantity == Math.rint(buy.quantity)) buy.quantity.toLong().toString() else buy.quantity.toString()
                                Text("$q × ${buy.name}", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                                Text(
                                    (if (buy.stock) "Winter stock" else "This week") + if (buy.estimateMinor > 0) " · about ${Money.format(buy.estimateMinor, currency)}" else " · no estimate",
                                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            TextButton(onClick = { vm.planRemove(index) }) { Text("Remove") }
                        }
                    }
                }
                item {
                    val week = PlanList.totalMinor(plan, false)
                    val winter = PlanList.totalMinor(plan, true)
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp)) {
                            InfoRow("This week", Money.format(week, currency), if (budgetsOn && weeklyBudget > 0) (if (week <= weeklyBudget) "Fits your weekly budget" else "${Money.format(week - weeklyBudget, currency)} over your weekly budget") else "")
                            HorizontalDivider()
                            InfoRow("Winter stock", Money.format(winter, currency), "Counted in the week by what you finish, not when you buy")
                            HorizontalDivider()
                            InfoRow("Everything planned", Money.format(week + winter, currency))
                        }
                    }
                }
                item { OutlinedButton(onClick = { vm.planClear() }, modifier = Modifier.fillMaxWidth()) { Text("Clear the plan") } }
            }

            item { SectionLabel("Winter stock, how it is lasting") }
            val stockItems = state?.items.orEmpty().filter { Categories.isStock(it.category) }
            if (stockItems.isEmpty()) {
                item { Text("No stock yet. Add an item in the Stock category and log the purchase.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            } else {
                items(stockItems) { item ->
                    val entries = state?.entries(item.id).orEmpty()
                    val s = Stock.summary(entries, today, com.rachitratnammudaliar.kitchtally.domain.Pantry.stock(entries), item.step)
                    Card(Modifier.fillMaxWidth().clickable { onOpen(item.id) }) {
                        Column(Modifier.padding(16.dp)) {
                            Text(item.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                            Text(
                                if (s == null) "Not bought yet" else
                                    "Day ${s.dayNumber} · ${fmt(s.left)} of ${fmt(s.packets)} left" +
                                        (s.costPerDayMinor?.let { " · ${Money.format(it, currency)} a day" } ?: ""),
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
            item { OutlinedButton(onClick = onAdd, modifier = Modifier.fillMaxWidth()) { Text("Add a new item") } }
            item { OutlinedButton(onClick = onShopping, modifier = Modifier.fillMaxWidth()) { Text("Open the shopping list") } }
            item { OutlinedButton(onClick = onAgenda, modifier = Modifier.fillMaxWidth()) { Text("Open the Week agenda") } }
        }
    }
}

private fun fmt(v: Double) = if (v == Math.rint(v)) v.toLong().toString() else "%.1f".format(v)
