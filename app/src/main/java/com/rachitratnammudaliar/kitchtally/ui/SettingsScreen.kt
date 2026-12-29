@file:OptIn(ExperimentalMaterial3Api::class)

package com.rachitratnammudaliar.kitchtally.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.rachitratnammudaliar.kitchtally.domain.Money
import com.rachitratnammudaliar.kitchtally.domain.WeeklyBudget
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun SettingsScreen(vm: PantryViewModel, currency: String, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val exporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) scope.launch {
            snackbar.showSnackbar(
                try {
                    "Backup saved: ${vm.exportTo(uri)} items"
                } catch (e: Exception) {
                    "Couldn't save the backup: ${e.message ?: "unknown error"}"
                },
            )
        }
    }
    var preview by remember { mutableStateOf<PantryViewModel.Preview?>(null) }
    var busy by remember { mutableStateOf(false) }
    var safety by remember { mutableStateOf(vm.hasSafety()) }
    var daily by remember { mutableStateOf<java.io.File?>(null) }
    val recovery = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) scope.launch {
            snackbar.showSnackbar(runCatching { vm.exportSafety(uri,daily); "Previous inventory exported" }.getOrElse { "Could not export previous inventory" })
        }
    }
    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            busy = true
            try { preview = vm.previewImport(uri) }
            catch (e: Exception) { snackbar.showSnackbar(e.message ?: "Cannot read backup") }
            finally { busy = false }
        }
    }
    preview?.let { plan ->
        val data = plan.contents
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { preview = null },
            title = { Text("Review backup") },
            text = { Text("${data.items.size} items · ${data.events.size} changes · ${data.quickLogs.size} quick logs. " +
                (if (plan.matches > 0) "${plan.matches} names already exist. Importing creates duplicate items. " else "") +
                "This adds records and may relink barcodes. A local copy of your current data replaces the previous safety copy. Photos are excluded.") },
            confirmButton = { androidx.compose.material3.TextButton(onClick = {
                preview = null
                busy = true
                scope.launch {
                    val result = runCatching { "Added ${vm.importPreview(plan)} items" }.getOrElse { it.message ?: "Import failed" }
                    busy = false
                    safety = vm.hasSafety()
                    snackbar.showSnackbar(result)
                }
            }) { Text(if (plan.matches > 0) "Add copies" else "Import") } },
            dismissButton = { androidx.compose.material3.TextButton(onClick = { preview = null }) { Text("Cancel") } })
    }
    val version = remember {
        runCatching {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull() ?: ""
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") } },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SectionLabel("Look")
            ChipRow(themeNames.filter { it != "dynamic" || android.os.Build.VERSION.SDK_INT >= 31 }, ThemeChoice.name, { themeLabel(it) }, { vm.setTheme(it) })
            ChipRow(listOf("auto", "light", "dark"), ThemeChoice.mode, { when (it) { "light" -> "☀️ Light"; "dark" -> "🌙 Dark"; else -> "Auto" } }, { vm.setThemeMode(it) })
            Hint("Wallpaper matches your phone's colours (Android 12 and later). Auto follows your phone's light or dark setting.")

            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            SectionLabel("Currency")
            ChipRow(Money.currencies, currency, { it }, vm::setCurrency)
            Hint("Prices are shown in this currency. Changing it doesn't convert amounts you've already entered.")

            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            SectionLabel("Week starts on")
            val weekFirst by vm.weekStartDay.collectAsStateWithLifecycle()
            ChipRow((1..7).toList(), weekFirst, { DayOfWeek.of(it).getDisplayName(TextStyle.FULL, Locale.getDefault()) }, vm::setWeekStartDay)
            Hint("The Weekly tab counts seven days from this day. To count a shop in next week, use the button on Weekly.")

            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            SectionLabel("Spending")
            val budget by vm.budgetMinor.collectAsStateWithLifecycle()
            val weeklyBudget by vm.weeklyBudgetMinor.collectAsStateWithLifecycle()
            var weeklyText by rememberSaveable { mutableStateOf(if (weeklyBudget > 0) Money.minorToInput(weeklyBudget) else "") }
            val weeklyValue = if (weeklyText.isBlank()) 0L else Money.parseToMinor(weeklyText)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                NumberField(
                    value = weeklyText,
                    onChange = { weeklyText = it },
                    label = "Weekly budget in $currency (optional)",
                    isError = weeklyValue == null,
                    error = "A number, or leave it empty",
                    modifier = Modifier.weight(1f),
                )
                FilledTonalButton(onClick = {
                    vm.setWeeklyBudget(weeklyValue ?: 0L)
                    scope.launch { snackbar.showSnackbar(if ((weeklyValue ?: 0L) > 0) "Weekly budget saved" else "Weekly budget off") }
                }, enabled = weeklyValue != null) { Text("Save") }
            }
            Hint(
                if ((weeklyValue ?: 0L) > 0) "About ${Money.format(WeeklyBudget.monthlyOf(weeklyValue ?: 0L), currency)} a month. Long-lasting things (toothpaste, vitamins) are not counted."
                else "Shown on the home page and the Week agenda. Long-lasting things are not counted. Leave it empty to turn it off.",
            )
            var budgetText by rememberSaveable { mutableStateOf(if (budget > 0) Money.minorToInput(budget) else "") }
            val budgetValue = if (budgetText.isBlank()) 0L else Money.parseToMinor(budgetText)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                NumberField(
                    value = budgetText,
                    onChange = { budgetText = it },
                    label = "Monthly budget in $currency (optional)",
                    isError = budgetValue == null,
                    error = "A number, or leave it empty",
                    modifier = Modifier.weight(1f),
                )
                FilledTonalButton(onClick = {
                    vm.setBudget(budgetValue ?: 0L)
                    scope.launch { snackbar.showSnackbar(if ((budgetValue ?: 0L) > 0) "Budget saved" else "Budget off") }
                }, enabled = budgetValue != null) { Text("Save") }
            }
            Hint("Only shown on Weekly, under Show spending. Leave it empty to turn it off.")

            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            SectionLabel("Features")
            val cookingOn by vm.cookingOn.collectAsStateWithLifecycle()
            val showMealCount by vm.showMealCount.collectAsStateWithLifecycle()
            val weekPlanningOn by vm.weekPlanningOn.collectAsStateWithLifecycle()
            val budgetsOn by vm.budgetsOn.collectAsStateWithLifecycle()
            SwitchRow("Budgets", "Weekly and monthly budgets on the home page and in the Week agenda. Off hides them; the amounts are kept", budgetsOn) { vm.setBudgetsOn(it) }
            SwitchRow("Cooking and planning", "The Recipes tab, plus Cook a meal and Week agenda on Pantry. Off hides them; your recipes and plans are kept", cookingOn) { vm.setCookingOn(it); vm.setWeekPlanningOn(it); vm.setShowMealCount(it) }
            val expiryOn by vm.expiryOn.collectAsStateWithLifecycle()
            val expiryDays by vm.expiryDays.collectAsStateWithLifecycle()
            val notifPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
                vm.setExpiryOn(granted)
                if (!granted) scope.launch { snackbar.showSnackbar("Reminders need permission to show notifications") }
            }
            SwitchRow("Best-before reminders", "A notification at 9:00 before something expires. Dates are added when you log a purchase", expiryOn) { on ->
                if (on && com.rachitratnammudaliar.kitchtally.reminders.ExpiryReminders.needsPermission(context)) {
                    notifPermission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    vm.setExpiryOn(on)
                }
            }
            if (expiryOn) {
                ChipRow(listOf(0, 1, 2, 3, 5, 7), expiryDays, { if (it == 0) "Same day" else if (it == 1) "1 day before" else "$it days before" }, { vm.setExpiryDays(it) })
            }
            val settingsState by vm.state.collectAsStateWithLifecycle()
            FilledTonalButton(onClick = {
                val st = vm.state.value ?: return@FilledTonalButton
                vm.tidyCategories(st) { n -> scope.launch { snackbar.showSnackbar(if (n == 0) "Nothing to tidy" else "Moved $n item${if (n == 1) "" else "s"} out of Other") } }
            }) { Text("Tidy categories") }
            Hint("Moves items sitting in Other (like vitamins or fries) to the category their name suggests.")

            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            SectionLabel("Shops")
            val hiddenShops by vm.hiddenShops.collectAsStateWithLifecycle()
            val allShops = com.rachitratnammudaliar.kitchtally.domain.Shops.options(settingsState?.usedShops.orEmpty())
            allShops.forEach { shop ->
                SwitchRow(shop, "Show in the shop buttons", shop !in hiddenShops) { on -> vm.setShopHidden(shop, !on) }
            }
            Hint("Shops you type when buying are saved here automatically. Hide the ones you don't use.")

            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            SectionLabel("Something wrong?")
            Text(
                "Sends nothing by itself. It opens your share menu with the app version, your phone model and the last error, so you can send it to the developer.",
                style = MaterialTheme.typography.bodyMedium,
            )
            FilledTonalButton(onClick = {
                val error = runCatching { java.io.File(context.filesDir, com.rachitratnammudaliar.kitchtally.KitchtallyApp.ERROR_FILE).takeIf { it.exists() }?.readText() }.getOrNull()
                val report = buildString {
                    appendLine("Kitchtally $version")
                    appendLine("Android ${android.os.Build.VERSION.RELEASE}, ${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}")
                    appendLine(if (error.isNullOrBlank()) "No crash recorded." else "Last crash:\n${error.take(3000)}")
                    appendLine("\nWhat happened:")
                }
                val send = android.content.Intent(android.content.Intent.ACTION_SEND).setType("text/plain")
                    .putExtra(android.content.Intent.EXTRA_SUBJECT, "Kitchtally problem").putExtra(android.content.Intent.EXTRA_TEXT, report)
                runCatching { context.startActivity(android.content.Intent.createChooser(send, "Report a problem")) }
            }) { Text("Report a problem") }

            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            SectionLabel("Shopping")
            var preferred by rememberSaveable { mutableStateOf(vm.preferredShop) }
            androidx.compose.material3.OutlinedTextField(preferred, { preferred = it.take(30); vm.preferredShop = preferred },
                label = { Text("Default shop (optional)") }, singleLine = true)
            SectionLabel("Backup")
            Text(
                "Save your items and history to a file you keep, and restore them on a new phone, Android or iPhone. Photos aren't included.",
                style = MaterialTheme.typography.bodyMedium,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilledTonalButton(onClick = { exporter.launch("kitchtally-backup-${LocalDate.now()}.json") }) { Text("Export") }
                OutlinedButton(enabled = !busy, onClick = { importer.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) }) { Text("Import") }
            }

            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            Text("Local copies · first nonempty inventory each active day, rotating through seven weekday slots. Photos are excluded. Export a copy before uninstalling.")
            vm.dailyCopies().forEach { file ->
                val date = java.time.Instant.ofEpochMilli(file.lastModified()).atZone(java.time.ZoneId.systemDefault()).toLocalDate()
                OutlinedButton(enabled = !busy,onClick = { daily = file; recovery.launch("Kitchtally-$date.json") }) { Text("Export $date") }
            }
            if (safety) OutlinedButton(enabled = !busy, onClick = { daily = null; recovery.launch("before-import.json") }) { Text("Export pre-import copy") }
            SectionLabel("Privacy")
            Text(
                "Kitchtally works completely offline. It has no internet permission, no account, no ads and no tracking. " +
                    "Your items, prices and photos stay on this phone and are excluded from cloud backups.",
                style = MaterialTheme.typography.bodyMedium,
            )

            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            Text(
                "Kitchtally $version · github.com/rachitratnammudaliar/kitchtally",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
