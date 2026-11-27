package edu.jcu.strata.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import edu.jcu.strata.domain.Catalog
import edu.jcu.strata.domain.Preferences

@Composable
fun SettingsScreen(
    preferences: Preferences,
    catalog: Catalog,
    onUseLive: (Boolean) -> Unit,
    onRoundLength: (Int) -> Unit,
    onRefresh: () -> Unit,
    onClearHistory: () -> Unit,
    refreshing: Boolean = false
) {
    var confirmClear by rememberSaveable { mutableStateOf(false) }
    Page {
        PageTitle("Settings")
        Body("Choose the length and records for your next round. An open round keeps its original questions.")
        SectionTitle("Practice length")
        NoteCard {
            Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf(3, 6).forEach { length ->
                    val selected = length == preferences.roundLength
                    Row(Modifier.fillMaxWidth().testTag("settings.length.$length")
                        .clip(RoundedCornerShape(8.dp))
                        .selectable(selected, role = Role.RadioButton) { onRoundLength(length) }
                        .padding(horizontal = 3.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(13.dp)) {
                        RadioButton(selected, null)
                        Text("$length questions", style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        }
        SectionTitle("Earthquake records")
        NoteCard {
            Row(Modifier.fillMaxWidth().toggleable(preferences.useLive, role = Role.Switch, onValueChange = onUseLive)
                .padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(Modifier.weight(1f)) {
                    Text("Use USGS catalogue", style = MaterialTheme.typography.titleMedium)
                    Body("Include downloaded events in new rounds.")
                }
                Switch(preferences.useLive, onCheckedChange = null)
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Text("M2.5+ earthquakes, past day", style = MaterialTheme.typography.labelLarge)
            val retrieved = catalog.updatedAt
            Body(if (retrieved == null) "No catalogue downloaded yet."
                else "${catalog.count} cached records. Last refreshed ${utcTime(retrieved)}.")
            Body("Refresh contacts the US Geological Survey. Answers stay on this device. Practice examples are available offline.")
            OutlinedButton(onRefresh, modifier = Modifier.align(Alignment.Start).heightIn(min = 48.dp),
                enabled = preferences.useLive && !refreshing) {
                if (refreshing) {
                    CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                }
                Text(if (refreshing) "Refreshing…" else "Refresh catalogue")
            }
        }
        SectionTitle("Learning history")
        NoteCard {
            Body("Remove your rounds and answer statistics from this device.")
            OutlinedButton(onClick = { confirmClear = true }, modifier = Modifier.align(Alignment.Start).heightIn(min = 48.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)) {
                Text("Clear learning history")
            }
        }
    }
    if (confirmClear) {
        AlertDialog(onDismissRequest = { confirmClear = false }, title = { Text("Clear learning history?") },
            text = { Text("This removes all round and answer records, including any unfinished round. This action cannot be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmClear = false
                    onClearHistory()
                }) { Text("Clear history", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirmClear = false }) { Text("Keep history") } })
    }
}
