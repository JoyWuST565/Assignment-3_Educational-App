package edu.jcu.strata.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import edu.jcu.strata.domain.*
import java.util.Locale

@Composable
fun ActivityScreen(
    round: Round,
    index: Int,
    selectedIndex: Int?,
    onSelect: (Int) -> Unit,
    onCheck: () -> Unit,
    onNext: () -> Unit,
    onExit: () -> Unit
) {
    val question = round.questions.getOrNull(index) ?: return
    val checked = round.answers.getOrNull(index)
    key(round.id, index) {
        Page {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween) {
                TopicTag("Question ${index + 1} of ${round.questions.size}")
                TextButton(onExit) {
                    Glyph(Mark.CLOSE, MaterialTheme.colorScheme.primary, Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Save and exit")
                }
            }
            ReadingBar((index + 1f) / round.questions.size, "Question progress")
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                TopicTag(question.topic.label() + "  /  " + round.source.label())
                PageTitle(question.prompt)
                Body(if (checked == null) "Select one record, then check your answer." else "Your answer has been saved.")
            }
            Column(Modifier.selectableGroup()) {
                TwoColumns(
                    first = {
                        RecordChoice(question.first, 0, (checked ?: selectedIndex) == 0, checked == null, onSelect)
                    },
                    second = {
                        RecordChoice(question.second, 1, (checked ?: selectedIndex) == 1, checked == null, onSelect)
                    }
                )
            }
            if (checked == null) {
                Button(onCheck, Modifier.fillMaxWidth().testTag("activity.check").heightIn(min = 48.dp),
                    enabled = selectedIndex != null) { Text("Check answer") }
            } else {
                FeedbackBlock(checked == question.correctIndex, question, index == round.questions.lastIndex, onNext)
            }
        }
    }
}

@Composable
internal fun ReadingBar(value: Float, label: String) {
    val fraction = value.coerceIn(0f, 1f)
    Box(Modifier.fillMaxWidth().height(6.dp).clip(CircleShape)
        .background(MaterialTheme.colorScheme.surfaceVariant).semantics {
            contentDescription = label
            progressBarRangeInfo = ProgressBarRangeInfo(fraction, 0f..1f)
        }) {
        Box(Modifier.fillMaxHeight().fillMaxWidth(fraction).background(MaterialTheme.colorScheme.primary))
    }
}

@Composable
private fun RecordChoice(event: Event, index: Int, selected: Boolean, enabled: Boolean, onSelect: (Int) -> Unit) {
    val accent = MaterialTheme.colorScheme.primary
    Surface(modifier = Modifier.fillMaxWidth().testTag("activity.choice.$index").clip(SheetShape)
        .selectable(selected = selected, enabled = enabled, role = Role.RadioButton) { onSelect(index) },
        shape = SheetShape,
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) accent else MaterialTheme.colorScheme.outlineVariant)) {
        Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                TopicTag("RECORD ${if (index == 0) "A" else "B"}")
                Spacer(Modifier.weight(1f))
                RadioButton(selected = selected, onClick = null, enabled = true, modifier = Modifier.size(22.dp))
            }
            Text(event.place, style = MaterialTheme.typography.titleMedium)
            HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp), color = MaterialTheme.colorScheme.outlineVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Measurement("Magnitude", String.format(Locale.ENGLISH, "%.1f", event.magnitude), Modifier.weight(1f))
                Measurement("Depth", String.format(Locale.ENGLISH, "%.1f km", event.depthKm), Modifier.weight(1f))
            }
            Measurement("Origin time", utcTime(event.timeMillis))
        }
    }
}

@Composable
private fun Measurement(name: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Text(name, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FeedbackBlock(correct: Boolean, question: Question, final: Boolean, onNext: () -> Unit) {
    val requester = remember { BringIntoViewRequester() }
    LaunchedEffect(Unit) { requester.bringIntoView() }
    Column(Modifier.bringIntoViewRequester(requester), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(color = if (correct) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer,
            contentColor = if (correct) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSecondaryContainer,
            shape = SheetShape) {
            Column(Modifier.fillMaxWidth().padding(16.dp).semantics(mergeDescendants = true) {
                liveRegion = LiveRegionMode.Polite
            }, verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(if (correct) "Correct" else "Take another look", style = MaterialTheme.typography.titleMedium)
                val record = if (question.correctIndex == 0) "A" else "B"
                Text("Record $record. ${question.explanation}", style = MaterialTheme.typography.bodyMedium)
            }
        }
        Button(onNext, Modifier.fillMaxWidth().testTag("activity.next").heightIn(min = 48.dp)) {
            Text(if (final) "View results" else "Next question")
            Spacer(Modifier.width(10.dp))
            Glyph(Mark.FORWARD, MaterialTheme.colorScheme.onPrimary, Modifier.size(18.dp))
        }
    }
}
