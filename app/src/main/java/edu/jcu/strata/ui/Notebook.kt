package edu.jcu.strata.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import edu.jcu.strata.domain.Source
import edu.jcu.strata.domain.Topic
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

internal val SheetShape = RoundedCornerShape(18.dp)

@Composable
internal fun Page(content: @Composable ColumnScope.() -> Unit) {
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier.widthIn(max = 780.dp).fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp).padding(top = 16.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            content = content
        )
    }
}

@Composable
internal fun PageTitle(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier.semantics { heading() }, color = MaterialTheme.colorScheme.onBackground,
        style = MaterialTheme.typography.headlineLarge)
}

@Composable
internal fun SectionTitle(text: String) {
    Text(text, Modifier.semantics { heading() }, color = MaterialTheme.colorScheme.onBackground,
        style = MaterialTheme.typography.titleMedium)
}

@Composable
internal fun Body(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier, color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.bodyMedium)
}

@Composable
internal fun NoteCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Surface(modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.surface,
        shape = SheetShape, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
    }
}

@Composable
internal fun TwoColumns(first: @Composable () -> Unit, second: @Composable () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        if (maxWidth >= 580.dp * LocalDensity.current.fontScale.coerceAtLeast(1f)) {
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Box(Modifier.weight(1f)) { first() }
                Box(Modifier.weight(1f)) { second() }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                first()
                second()
            }
        }
    }
}

@Composable
internal fun TopicTag(text: String) {
    Text(text, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
}

internal fun Topic.label() = when (this) {
    Topic.MAGNITUDE -> "Magnitude"
    Topic.DEPTH -> "Depth"
    Topic.TIME -> "Origin time"
}

internal fun Source.label() = when (this) {
    Source.PRACTICE -> "Practice collection"
    Source.LIVE -> "USGS catalogue"
}

internal fun utcTime(millis: Long): String =
    SimpleDateFormat("d MMM yyyy, HH:mm 'UTC'", Locale.ENGLISH).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }.format(Date(millis))

internal enum class Mark { FORWARD, CLOSE, EXPAND, COLLAPSE, CHART }

@Composable
internal fun Glyph(mark: Mark, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.size(22.dp)) {
        val scale = size.minDimension / 24f
        fun line(vararg points: Pair<Int, Int>) {
            val path = Path().apply {
                moveTo(points[0].first * scale, points[0].second * scale)
                for (point in points.drop(1)) lineTo(point.first * scale, point.second * scale)
            }
            drawPath(path, color, style = Stroke(1.8f * scale, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        when (mark) {
            Mark.FORWARD -> {
                line(4 to 12, 19 to 12)
                line(14 to 7, 19 to 12, 14 to 17)
            }
            Mark.CLOSE -> {
                line(6 to 6, 18 to 18)
                line(18 to 6, 6 to 18)
            }
            Mark.EXPAND -> line(6 to 9, 12 to 15, 18 to 9)
            Mark.COLLAPSE -> line(6 to 15, 12 to 9, 18 to 15)
            Mark.CHART -> {
                line(5 to 19, 5 to 13)
                line(12 to 19, 12 to 5)
                line(19 to 19, 19 to 9)
            }
        }
    }
}

@Composable
internal fun BrandHeader() {
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(Modifier.size(35.dp).clip(RoundedCornerShape(9.dp)).background(TraceInk),
            contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(26.dp)) {
                val scale = size.minDimension / 24f
                val path = Path().apply {
                    moveTo(2f * scale, 14f * scale)
                    lineTo(6f * scale, 14f * scale)
                    lineTo(9f * scale, 6f * scale)
                    lineTo(13f * scale, 19f * scale)
                    lineTo(16f * scale, 10f * scale)
                    lineTo(18f * scale, 14f * scale)
                    lineTo(22f * scale, 14f * scale)
                }
                drawPath(path, TraceMint, style = Stroke(1.8f * scale, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
        Text("Strata", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
    }
}
