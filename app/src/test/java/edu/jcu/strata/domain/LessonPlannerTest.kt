package edu.jcu.strata.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LessonPlannerTest {
    private val events = PracticeCatalog.events

    @Test fun everyThreeQuestionsCoverAllThreeSkills() {
        val plan = LessonPlanner.plan(events, 6, 42)
        plan.chunked(3).forEach { group ->
            assertEquals(Topic.values().toSet(), group.map { it.topic }.toSet())
        }
        assertEquals(6, plan.map { setOf(it.first.id, it.second.id) }.toSet().size)
    }

    @Test fun sameSeedReproducesASetAndDifferentSessionsVary() {
        val first = LessonPlanner.plan(events, 6, 1)
        assertEquals(first, LessonPlanner.plan(events, 6, 1))
        assertNotEquals(first, LessonPlanner.plan(events, 6, 2))
    }

    @Test fun answerKeyMatchesTheDisplayedEvidenceIncludingDates() {
        val prevDay = Event("a", "Cedar", 4.1, 8.8, 1_767_225_540_000L)
        val nextDay = Event("b", "Slate", 2.8, 21.1, 1_767_225_660_000L)
        for (question in LessonPlanner.plan(listOf(prevDay, nextDay), 6, 3)) {
            val winner = listOf(question.first, question.second)[question.correctIndex]
            assertEquals(if (question.topic == Topic.DEPTH) nextDay.id else prevDay.id, winner.id)
            assertTrue(question.explanation.contains(winner.place))
            if (question.topic == Topic.TIME) {
                assertTrue(question.explanation.contains("31 Dec 2025, 23:59"))
                assertTrue(question.explanation.contains("01 Jan 2026, 00:01"))
            }
        }
    }

    @Test fun visiblePrecisionDeterminesTies() {
        val a = Event("a", "A", 3.101, 14.011, 120_001)
        val b = Event("b", "B", 3.102, 14.012, 179_999)
        val visible = LessonPlanner.prepare(listOf(a, b))
        assertEquals(3.1, visible.first().magnitude, 0.0)
        assertEquals(14.0, visible.first().depthKm, 0.0)
        assertEquals(120_000L, visible.last().timeMillis)
        assertFalse(LessonPlanner.supportsAllTopics(visible))
    }

    @Test fun incompleteAndDuplicateObservationsCannotEnterTheLesson() {
        val valid = events.first()
        val source = listOf(
            valid, valid.copy(place = "Duplicate"), valid.copy(id = "2", magnitude = Double.NaN),
            valid.copy(id = "3", depthKm = Double.POSITIVE_INFINITY), valid.copy(id = ""),
            valid.copy(id = "4", place = " "), valid.copy(id = "5", timeMillis = 0)
        )
        assertEquals(listOf(valid), LessonPlanner.prepare(source))
    }

    @Test fun scoresCountOnlyCheckedResponses() {
        val questions = LessonPlanner.plan(events, 3, 1)
        val partial = Round(1, Source.PRACTICE, questions, listOf(questions[0].correctIndex))
        assertEquals(1, partial.score)
        assertFalse(partial.complete)
        val full = partial.copy(answers = questions.map { 1 - it.correctIndex })
        assertTrue(full.complete)
        assertEquals(0, full.score)
    }

    @Test(expected = IllegalArgumentException::class)
    fun plannerRejectsIndistinguishableRecords() {
        LessonPlanner.plan(listOf(events[0], events[0].copy(id = "another")), 3, 1)
    }

    @Test(expected = IllegalArgumentException::class)
    fun plannerRejectsUnsupportedRoundLength() {
        LessonPlanner.plan(events, 4, 1)
    }
}
