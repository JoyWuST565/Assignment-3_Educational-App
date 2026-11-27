package edu.jcu.strata.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import edu.jcu.strata.domain.*
import kotlin.math.*

@Composable
fun HomeScreen(
    preferences: Preferences,
    catalog: Catalog,
    latest: Round?,
    onStart: () -> Unit,
    onSettings: () -> Unit,
    onProgress: () -> Unit,
    onReview: (Long) -> Unit
) {
    val active = latest?.takeUnless { it.complete }
    val usableCatalogue = preferences.useLive && catalog.count >= 2
    val nextSource = if (usableCatalogue) Source.LIVE else Source.PRACTICE
    Page {
        BrandHeader()
        Surface(shape = RoundedCornerShape(21.dp), color = TraceInk, contentColor = TracePaper) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 21.dp, vertical = 20.dp)) {
                Text("INTRODUCTORY SEISMOLOGY", style = MaterialTheme.typography.labelMedium, color = TraceMint)
                Spacer(Modifier.height(7.dp))
                Text("Earthquake lab", Modifier.semantics { heading() },
                    style = MaterialTheme.typography.displaySmall)
                Spacer(Modifier.height(5.dp))
                Text("Read two earthquake records and compare their magnitude, depth and origin time.",
                    style = MaterialTheme.typography.bodyLarge, color = Color(0xFFE1EEE6))
                Spacer(Modifier.height(16.dp))
                TracePlot(Modifier.fillMaxWidth().height(62.dp))
                Text("Illustrative seismogram", style = MaterialTheme.typography.labelSmall, color = Color(0xFFAFCBC1))
                Spacer(Modifier.height(12.dp))
                Button(onStart, Modifier.testTag("home.start").defaultMinSize(minHeight = 48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = TraceMint, contentColor = TraceInk),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)) {
                    Text(if (active == null) "Start practice" else "Resume practice")
                    Spacer(Modifier.width(12.dp))
                    Glyph(Mark.FORWARD, TraceInk, Modifier.size(18.dp))
                }
            }
        }
        NoteCard {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween) {
                SectionTitle(if (active == null) "Next round" else "Current round")
                TextButton(onSettings) { Text("Edit settings") }
            }
            val source = active?.source ?: nextSource
            val length = active?.questions?.size ?: preferences.roundLength
            Text("${source.label()}  ·  $length questions", style = MaterialTheme.typography.bodyLarge)
            if (active != null) Body("${active.answers.size} of $length answered. Your place is saved on this device.")
            else if (preferences.useLive && !usableCatalogue) Body("Practice examples are ready while the USGS catalogue is unavailable.")
            else Body(if (source == Source.LIVE) "Use a saved snapshot of USGS earthquake records." else "Use sample records designed for learning offline.")
        }
        if (latest != null && latest.complete) {
            OutlinedButton(onClick = { onReview(latest.id) },
                modifier = Modifier.fillMaxWidth().testTag("home.review").heightIn(min = 48.dp)) {
                Text("Review last round")
            }
        }
        SectionTitle("Reading guide")
        ReadingGuide()
        TextButton(onProgress, modifier = Modifier.align(Alignment.Start)) {
            Glyph(Mark.CHART, MaterialTheme.colorScheme.primary, Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("View learning progress")
        }
    }
}

/** A synthetic trace illustrates the seismogram form without implying a measured event. */
@Composable
private fun TracePlot(modifier: Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val mid = h * .53f
        for (i in 0..16) {
            val x = w * i / 16f
            drawLine(Color(0xFF335554), Offset(x, 0f), Offset(x, h), .65.dp.toPx())
        }
        for (i in 0..4) {
            val y = h * i / 4f
            drawLine(Color(0xFF335554), Offset(0f, y), Offset(w, y), .65.dp.toPx())
        }
        val trace = Path()
        val steps = 420
        for (i in 0..steps) {
            val t = i / steps.toDouble()
            val envelope = .025 + .15 * exp(-((t - .2) / .095).pow(2)) +
                .9 * exp(-((t - .42) / .055).pow(2)) + .45 * exp(-((t - .54) / .09).pow(2)) +
                .18 * exp(-((t - .70) / .14).pow(2))
            val oscillation = .54 * sin(158 * t) + .33 * sin(289 * t + .6) + .14 * sin(499 * t)
            val y = mid - (h * .54 * envelope * oscillation).toFloat()
            val x = w * i / steps
            if (i == 0) trace.moveTo(x, y) else trace.lineTo(x, y)
        }
        drawPath(trace, TraceMint, style = Stroke(1.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
private fun ReadingGuide() {
    var expanded by rememberSaveable { mutableStateOf<Topic?>(null) }
    val descriptions = mapOf(
        Topic.MAGNITUDE to "Magnitude describes earthquake size. A higher magnitude means a larger event. It does not tell you how strongly any one location shook.",
        Topic.DEPTH to "Depth locates the earthquake’s origin vertically relative to the catalogue’s reference level. Compare kilometres: a smaller depth is shallower.",
        Topic.TIME to "Origin time is when the earthquake began. Compare the UTC date before the clock time, particularly when records fall on different days."
    )
    Surface(shape = SheetShape, color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
        Column {
            descriptions.entries.forEachIndexed { index, (topic, detail) ->
                val open = expanded == topic
                if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Column(Modifier.fillMaxWidth().clickable(role = Role.Button) { expanded = if (open) null else topic }
                    .semantics { stateDescription = if (open) "Expanded" else "Collapsed" }
                    .padding(horizontal = 15.dp, vertical = 12.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(topic.label(), style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.weight(1f).padding(vertical = 4.dp))
                        Glyph(if (open) Mark.COLLAPSE else Mark.EXPAND, MaterialTheme.colorScheme.primary, Modifier.size(18.dp))
                    }
                    if (open) Body(detail, Modifier.padding(top = 4.dp, bottom = 3.dp))
                }
            }
        }
    }
}
