package edu.jcu.strata.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import edu.jcu.strata.domain.*
import kotlin.math.roundToInt

@Composable
fun ResultScreen(round: Round, onHome: () -> Unit, onProgress: () -> Unit, onStart: () -> Unit) {
    Page {
        TopicTag("Session results")
        PageTitle("Round complete")
        Surface(Modifier.fillMaxWidth(), shape = SheetShape, color = TraceInk, contentColor = TracePaper) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("Correct answers", style = MaterialTheme.typography.labelLarge, color = TraceMint)
                Text("${round.score} of ${round.questions.size}", style = MaterialTheme.typography.displaySmall)
                Text(round.source.label(), style = MaterialTheme.typography.bodyMedium)
            }
        }
        SectionTitle("Review your answers")
        round.questions.forEachIndexed { index, question ->
            val answer = round.answers.getOrNull(index)
            ReviewRow(index, question, answer)
        }
        Button(onStart, Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Start another round") }
        OutlinedButton(onProgress, Modifier.fillMaxWidth().testTag("result.progress").heightIn(min = 48.dp)) { Text("View learning progress") }
        TextButton(onHome, Modifier.align(Alignment.CenterHorizontally)) { Text("Back to lab") }
    }
}

@Composable
private fun ReviewRow(index: Int, question: Question, answer: Int?) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val correct = answer == question.correctIndex
    OutlinedCard(shape = SheetShape, border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        TextButton(onClick = { expanded = !expanded }, modifier = Modifier.fillMaxWidth(),
            shape = SheetShape, contentPadding = PaddingValues(horizontal = 15.dp, vertical = 12.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("Question ${index + 1}  ·  ${question.topic.label()}",
                    style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                Text(if (correct) "Correct" else "Review answer", style = MaterialTheme.typography.bodyMedium,
                    color = if (correct) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary)
            }
            Glyph(if (expanded) Mark.COLLAPSE else Mark.EXPAND, MaterialTheme.colorScheme.primary, Modifier.size(18.dp))
        }
        if (expanded) {
            Column(Modifier.padding(start = 15.dp, end = 15.dp, bottom = 15.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(question.prompt, style = MaterialTheme.typography.bodyLarge)
                val chosen = if (answer == 0) question.first else question.second
                if (answer != null) Body("Your choice: ${chosen.place}.")
                val right = if (question.correctIndex == 0) question.first else question.second
                Body("Correct record: ${right.place}. ${question.explanation}")
            }
        }
    }
}

@Composable
fun StatsScreen(stats: Stats, onStart: () -> Unit) {
    Page {
        PageTitle("Learning progress", Modifier.testTag("stats.title"))
        Body("Your answers are stored on this device. Each round covers all three topics.")
        Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(21.dp), color = TraceInk, contentColor = TracePaper) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Overall accuracy", style = MaterialTheme.typography.labelLarge, color = TraceMint)
                Text(if (stats.answered == 0) "No answers yet" else "${(100.0 * stats.correct / stats.answered).roundToInt()}%",
                    style = MaterialTheme.typography.headlineLarge)
                Text("${stats.correct} correct from ${stats.answered} checked answers",
                    style = MaterialTheme.typography.bodyMedium)
            }
        }
        NoteCard {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stats.completed.toString(), style = MaterialTheme.typography.headlineMedium)
                    Body("Completed rounds")
                }
                Column(Modifier.weight(1f)) {
                    Text(stats.answered.toString(), style = MaterialTheme.typography.headlineMedium)
                    Body("Answers checked")
                }
            }
        }
        SectionTitle("By topic")
        NoteCard {
            Topic.values().forEachIndexed { index, topic ->
                val topicStat = stats.topics.firstOrNull { it.topic == topic }
                val answers = topicStat?.answered ?: 0
                val correct = topicStat?.correct ?: 0
                if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Column(Modifier.padding(vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(topic.label(), style = MaterialTheme.typography.labelLarge)
                    Body(if (answers == 0) "No answers yet" else "$correct correct from $answers")
                    ReadingBar(if (answers == 0) 0f else correct.toFloat() / answers, topic.label() + " accuracy")
                }
            }
        }
        Button(onStart, Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Open practice") }
    }
}
