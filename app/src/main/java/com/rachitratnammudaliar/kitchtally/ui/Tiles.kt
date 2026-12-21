package com.rachitratnammudaliar.kitchtally.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.rachitratnammudaliar.kitchtally.data.Item
import com.rachitratnammudaliar.kitchtally.data.unitValue
import com.rachitratnammudaliar.kitchtally.domain.StockStatus

/**
 * One item as a square: its picture big, the name, and what's left. Tap opens everything about it;
 * a long press changes the amount. A coloured dot means running low or out.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ItemTile(item: Item, left: Double, status: StockStatus, expiringSoon: Boolean, onClick: () -> Unit, onLongClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    Card(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).combinedClickable(onClick = onClick, onLongClick = onLongClick, onLongClickLabel = "Change amount"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = c.surfaceContainerHigh),
    ) {
        Column(Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Box {
                ItemImage(item.name, item.photoFile, size = 76.dp, category = item.category)
                val dot = when {
                    left <= 0 -> statusColor(StockStatus.LAST)
                    status != StockStatus.OK -> statusColor(status)
                    expiringSoon -> statusColor(StockStatus.LOW)
                    else -> null
                }
                if (dot != null) Box(Modifier.align(Alignment.TopEnd).size(14.dp).clip(CircleShape).background(dot))
            }
            Text(item.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
            Text(
                if (left <= 0) "Out" else item.unitValue().leftLabel(left),
                style = MaterialTheme.typography.bodySmall,
                color = if (left <= 0 || status != StockStatus.OK) statusColor(if (left <= 0) StockStatus.LAST else status) else c.onSurfaceVariant,
                maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
            )
        }
    }
}

/** The ⋮ next to search: the three views of the pantry. */
@Composable
fun PantryViewMenu(labels: List<String>, counts: List<Int>, current: Int, onAddMany: () -> Unit = {}, onAiFix: () -> Unit = {}, onPick: (Int) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }) { Text("⋮", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.semantics { contentDescription = "Show" }) }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            labels.forEachIndexed { i, label ->
                DropdownMenuItem(
                    text = { Text("$label · ${counts[i]}", fontWeight = if (i == current) FontWeight.Bold else FontWeight.Normal) },
                    leadingIcon = { Text(if (i == current) "●" else "○") },
                    onClick = { open = false; onPick(i) },
                )
            }
            androidx.compose.material3.HorizontalDivider()
            DropdownMenuItem(text = { Text("💊 Add many (a kit)") }, onClick = { open = false; onAddMany() })
            DropdownMenuItem(text = { Text("🤖 Fix with AI") }, onClick = { open = false; onAiFix() })
        }
    }
}

/** Which view you're on, and dots for swiping between them. */
@Composable
fun PantryViewTitle(label: String, count: Int, current: Int, pages: Int) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("$label · $count", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f))
        repeat(pages) { i ->
            Box(Modifier.padding(start = 6.dp).size(if (i == current) 9.dp else 7.dp).clip(CircleShape).background(if (i == current) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant))
        }
    }
}
