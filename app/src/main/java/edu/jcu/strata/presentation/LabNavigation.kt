package edu.jcu.strata.presentation

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

internal enum class LabTab(val route: String, val label: String) {
    HOME("home", "Field lab"),
    STATS("stats", "Progress"),
    SETTINGS("settings", "Settings")
}

@Composable
internal fun LabBottomBar(current: LabTab, onSelect: (LabTab) -> Unit) {
    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
        LabTab.entries.forEach { tab ->
            NavigationBarItem(
                selected = tab == current,
                onClick = { onSelect(tab) },
                icon = { TabIcon(tab) },
                label = { Text(tab.label) },
                modifier = Modifier.testTag("nav.${tab.route}")
            )
        }
    }
}

@Composable
internal fun LabRail(current: LabTab, onSelect: (LabTab) -> Unit) {
    NavigationRail(Modifier.fillMaxHeight(), containerColor = MaterialTheme.colorScheme.surface) {
        Spacer(Modifier.height(16.dp))
        LabTab.entries.forEach { tab ->
            NavigationRailItem(
                selected = tab == current,
                onClick = { onSelect(tab) },
                icon = { TabIcon(tab) },
                label = { Text(tab.label) },
                modifier = Modifier.testTag("nav.${tab.route}")
            )
        }
    }
}

@Composable
private fun TabIcon(tab: LabTab) {
    val ink = LocalContentColor.current
    Canvas(Modifier.size(24.dp)) {
        scale(size.minDimension / 24f, pivot = Offset.Zero) {
            when (tab) {
                LabTab.HOME -> {
                    drawRoundRect(ink, Offset(4f, 3f), Size(16f, 18f), CornerRadius(2f), style = Stroke(1.8f))
                    drawLine(ink, Offset(8f, 4f), Offset(8f, 20f), 1.8f)
                    drawLine(ink, Offset(11f, 9f), Offset(16.5f, 9f), 1.8f, StrokeCap.Round)
                    drawLine(ink, Offset(11f, 13f), Offset(14.5f, 13f), 1.8f, StrokeCap.Round)
                }
                LabTab.STATS -> {
                    drawLine(ink, Offset(3f, 20f), Offset(21f, 20f), 1.8f, StrokeCap.Round)
                    drawLine(ink, Offset(6f, 16f), Offset(6f, 12.5f), 3f, StrokeCap.Round)
                    drawLine(ink, Offset(12f, 16f), Offset(12f, 8f), 3f, StrokeCap.Round)
                    drawLine(ink, Offset(18f, 16f), Offset(18f, 4f), 3f, StrokeCap.Round)
                }
                LabTab.SETTINGS -> {
                    drawLine(ink, Offset(4f, 8f), Offset(20f, 8f), 1.8f, StrokeCap.Round)
                    drawLine(ink, Offset(4f, 16f), Offset(20f, 16f), 1.8f, StrokeCap.Round)
                    drawCircle(ink, 3f, Offset(9f, 8f))
                    drawCircle(ink, 3f, Offset(15f, 16f))
                }
            }
        }
    }
}
