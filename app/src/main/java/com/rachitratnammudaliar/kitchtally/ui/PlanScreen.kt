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
import com.rachitratnammudaliar.kitchtally.domain.ShopLogo
import com.rachitratnammudaliar.kitchtally.domain.Stock
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import java.io.File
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
    val plan by vm.buyPlan.collectAsState()
    val budgetsOn by vm.budgetsOn.collectAsState()
    val weeklyBudget by vm.weeklyBudgetMinor.collectAsState()
    var name by rememberSaveable { mutableStateOf("") }
    var qty by rememberSaveable { mutableStateOf("") }
    var cost by rememberSaveable { mutableStateOf("") }
    var stock by rememberSaveable { mutableStateOf(false) }
    var shop by rememberSaveable { mutableStateOf("") }
    var newShop by rememberSaveable { mutableStateOf(false) }
    val shops by vm.shops.collectAsState()
    val context = LocalContext.current
    val estimate = Money.parseToMinor(cost)

    if (newShop) NewShopDialog(onDismiss = { newShop = false }, onSave = { saved -> vm.shopSave(saved); shop = saved.name; newShop = false })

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
                        Text("Where to buy", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            shops.forEach { s ->
                                FilterChip(
                                    selected = shop == s.name,
                                    onClick = { shop = if (shop == s.name) "" else s.name },
                                    label = { Text(s.name) },
                                    leadingIcon = { ShopPicture(s, 20) },
                                )
                            }
                            OutlinedButton(onClick = { newShop = true }) { Text("+ New shop") }
                        }
                        Button(
                            onClick = {
                                vm.buyAdd(PlannedBuy(name.trim(), qty.replace(',', '.').toDoubleOrNull()?.takeIf { it > 0 } ?: 1.0, estimate ?: 0L, stock, shop))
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
                            shops.firstOrNull { it.name == buy.shop }?.let { ShopPicture(it, 40); Spacer(Modifier.width(12.dp)) }
                            Column(Modifier.weight(1f)) {
                                val q = if (buy.quantity == Math.rint(buy.quantity)) buy.quantity.toLong().toString() else buy.quantity.toString()
                                Text("$q × ${buy.name}", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                                Text(
                                    (if (buy.stock) "Winter stock" else "This week") + (if (buy.shop.isNotBlank()) " · at ${buy.shop}" else "") + if (buy.estimateMinor > 0) " · about ${Money.format(buy.estimateMinor, currency)}" else " · no estimate",
                                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            TextButton(onClick = { vm.buyRemove(index) }) { Text("Remove") }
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
                item { OutlinedButton(onClick = { vm.buyClear() }, modifier = Modifier.fillMaxWidth()) { Text("Clear the plan") } }
            }

            if (shops.isNotEmpty()) {
                item { Text("Shops: ${shops.joinToString(", ") { it.name }}. Tap a shop below to remove it.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                item {
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        shops.forEach { s -> OutlinedButton(onClick = { vm.shopRemove(s.name); if (shop == s.name) shop = "" }) { Text("Remove ${s.name}") } }
                    }
                }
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

/** The shop's picture, small and square; nothing if it has none. */
@Composable
private fun ShopPicture(shop: ShopLogo, size: Int) {
    val context = LocalContext.current
    val bitmap = remember(shop.file) {
        if (shop.file.isBlank()) null else runCatching { android.graphics.BitmapFactory.decodeFile(File(context.filesDir, "shops/${shop.file}").path)?.asImageBitmap() }.getOrNull()
    }
    if (bitmap != null) {
        Image(bitmap, contentDescription = shop.name, contentScale = ContentScale.Crop, modifier = Modifier.size(size.dp).clip(RoundedCornerShape(8.dp)))
    }
}

/** Name a shop and pick a picture (its logo) from your photos. The picture is copied into the app, so it needs no permission. */
@Composable
private fun NewShopDialog(onDismiss: () -> Unit, onSave: (ShopLogo) -> Unit) {
    val context = LocalContext.current
    var shopName by rememberSaveable { mutableStateOf("") }
    var file by rememberSaveable { mutableStateOf("") }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            runCatching {
                val dir = File(context.filesDir, "shops").also { it.mkdirs() }
                val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use { android.graphics.BitmapFactory.decodeStream(it, null, bounds) }
                var sample = 1
                while (bounds.outWidth / sample > 512 || bounds.outHeight / sample > 512) sample *= 2
                val bmp = context.contentResolver.openInputStream(uri)?.use {
                    android.graphics.BitmapFactory.decodeStream(it, null, android.graphics.BitmapFactory.Options().apply { inSampleSize = sample })
                }
                if (bmp != null) {
                    val name = "shop-${System.currentTimeMillis()}.png"
                    File(dir, name).outputStream().use { bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
                    file = name
                }
            }
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New shop") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = shopName, onValueChange = { shopName = it }, label = { Text("Shop name, for example Maxima") }, singleLine = true)
                OutlinedButton(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                    Text(if (file.isBlank()) "Choose a picture" else "Picture chosen. Choose another")
                }
                if (file.isNotBlank()) ShopPicture(ShopLogo(shopName, file), 64)
            }
        },
        confirmButton = { TextButton(onClick = { onSave(ShopLogo(shopName.trim(), file)) }, enabled = shopName.isNotBlank()) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

private fun fmt(v: Double) = if (v == Math.rint(v)) v.toLong().toString() else "%.1f".format(v)
