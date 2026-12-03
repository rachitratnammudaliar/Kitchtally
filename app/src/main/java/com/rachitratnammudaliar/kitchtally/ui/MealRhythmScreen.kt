package com.rachitratnammudaliar.kitchtally.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rachitratnammudaliar.kitchtally.domain.MealRhythm

/**
 * The meal rhythm: 14 meals a week. Pick a dish for each. You are on the first one with food left; slide how much
 * is left, and only when it reaches 0 does the next meal open.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MealRhythmScreen(vm: PantryViewModel, onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val slots by vm.rhythm.collectAsState()
    val dishes by vm.dishes.collectAsState()
    val known = dishes.map { it.id }.toSet()
    val current = MealRhythm.current(slots, known)
    var choosing by rememberSaveable { mutableStateOf<Int?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Meal rhythm", fontWeight = FontWeight.SemiBold) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
                actions = { if (slots.any { it.dishId != 0L }) TextButton(onClick = { vm.rhythmClear() }) { Text("Clear") } },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "intro") {
                Text(
                    "14 meals a week. Choose a dish for each one. Slide how much of the cooked dish is left; when it reaches 0% the next meal opens.",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (MealRhythm.weekDone(slots, known)) {
                item(key = "done") {
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("✅  Every planned meal is finished", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Button(onClick = { vm.rhythmRestart() }) { Text("Start a new week with the same dishes") }
                        }
                    }
                }
            }
            itemsIndexed(slots, key = { i, _ -> "slot$i" }) { i, slot ->
                val dish = dishes.firstOrNull { it.id == slot.dishId }
                val finished = MealRhythm.isFinished(slot, known)
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(MealRhythm.name(i).replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text(
                                    when {
                                        dish == null -> "Nothing chosen"
                                        finished -> "${dish.name} · finished ✅"
                                        i == current -> "${dish.name} · now"
                                        else -> "${dish.name} · up next"
                                    },
                                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            TextButton(onClick = { choosing = i }) { Text(if (dish == null) "Choose" else "Change") }
                        }
                        if (dish != null && i == current) {
                            var value by remember(i, slot.dishId, slot.leftPercent) { mutableFloatStateOf(slot.leftPercent.toFloat()) }
                            Text("${value.toInt()}% left", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Slider(
                                value = value,
                                onValueChange = { value = it },
                                onValueChangeFinished = { vm.rhythmSetLeft(i, value.toInt()) },
                                valueRange = 0f..100f,
                                steps = 19,
                            )
                            OutlinedButton(onClick = { vm.rhythmSetLeft(i, 0) }) { Text("Finished, open the next meal") }
                        }
                    }
                }
            }
        }
    }

    val slot = choosing
    if (slot != null) {
        AlertDialog(
            onDismissRequest = { choosing = null },
            title = { Text(MealRhythm.name(slot).replaceFirstChar { it.uppercase() }) },
            text = {
                if (dishes.isEmpty()) Text("You have no dishes yet. Add one in the Week agenda first.")
                else Column(Modifier.fillMaxWidth()) {
                    dishes.sortedBy { it.name.lowercase() }.forEach { d ->
                        TextButton(onClick = { vm.rhythmSetDish(slot, d.id); choosing = null }) { Text(d.name) }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                Row {
                    if (slots.getOrNull(slot)?.dishId != 0L) TextButton(onClick = { vm.rhythmSetDish(slot, 0L); choosing = null }) { Text("Empty this meal") }
                    TextButton(onClick = { choosing = null }) { Text("Cancel") }
                }
            },
        )
    }
}
