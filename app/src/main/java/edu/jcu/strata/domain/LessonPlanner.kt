package edu.jcu.strata.domain

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToLong
import kotlin.random.Random

object LessonPlanner {
    private const val MINUTE = 60_000L

    /** Grade the same precision that a learner can actually read on a card. */
    fun prepare(events: List<Event>): List<Event> = events.asSequence()
        .filter {
            it.id.isNotBlank() && it.place.isNotBlank() && it.magnitude.isFinite() &&
                it.depthKm.isFinite() && it.timeMillis > 0
        }
        .distinctBy(Event::id)
        .map {
            it.copy(
                magnitude = (it.magnitude * 10).roundToLong() / 10.0,
                depthKm = (it.depthKm * 10).roundToLong() / 10.0,
                timeMillis = it.timeMillis / MINUTE * MINUTE
            )
        }
        .toList()

    fun supportsAllTopics(events: List<Event>): Boolean {
        val first = events.firstOrNull() ?: return false
        return Topic.values().all { topic -> events.any { compare(topic, first, it) != 0 } }
    }

    fun plan(rawEvents: List<Event>, length: Int, seed: Long): List<Question> {
        require(length == 3 || length == 6)
        val events = prepare(rawEvents)
        require(supportsAllTopics(events))
        val random = Random(seed)
        val used = mutableSetOf<Pair<String, String>>()
        val topics = Topic.values().toList()
        // Each group of three covers all outcomes, even during a short session.
        return List(length / 3) { topics.shuffled(random) }.flatten().map { topic ->
            val shuffled = events.shuffled(random)
            val pairs = sequence {
                for (a in shuffled.indices) {
                    for (b in a + 1 until shuffled.size) {
                        if (compare(topic, shuffled[a], shuffled[b]) != 0) {
                            yield(shuffled[a] to shuffled[b])
                        }
                    }
                }
            }
            val pair = pairs.firstOrNull { key(it.first, it.second) !in used } ?: pairs.first()
            used += key(pair.first, pair.second)
            question(topic, pair.first, pair.second)
        }
    }

    private fun key(a: Event, b: Event) = if (a.id < b.id) a.id to b.id else b.id to a.id

    private fun compare(topic: Topic, first: Event, second: Event) = when (topic) {
        Topic.MAGNITUDE -> first.magnitude.compareTo(second.magnitude)
        Topic.DEPTH -> first.depthKm.compareTo(second.depthKm)
        Topic.TIME -> second.timeMillis.compareTo(first.timeMillis)
    }

    private fun question(topic: Topic, first: Event, second: Event): Question {
        val correctIndex = if (compare(topic, first, second) > 0) 0 else 1
        val winner = if (correctIndex == 0) first else second
        val other = if (correctIndex == 0) second else first
        val prompt = when (topic) {
            Topic.MAGNITUDE -> "Which event has the larger reported magnitude?"
            Topic.DEPTH -> "Which event has the deeper reported origin?"
            Topic.TIME -> "Which event occurred first in UTC?"
        }
        val explanation = when (topic) {
            Topic.MAGNITUDE ->
                "${winner.place} has the larger magnitude (${decimal(winner.magnitude)} versus " +
                    "${decimal(other.magnitude)}). Magnitude describes event size. Local shaking can vary from place to place."
            Topic.DEPTH ->
                "${winner.place} has the deeper origin (${decimal(winner.depthKm)} km versus " +
                    "${decimal(other.depthKm)} km). Compare the depth values independently of magnitude."
            Topic.TIME ->
                "${winner.place} occurred at ${utc(winner.timeMillis)} UTC, before " +
                    "${utc(other.timeMillis)} UTC. Compare the calendar date before the time of day."
        }
        return Question(topic, first, second, correctIndex, prompt, explanation)
    }

    private fun decimal(value: Double): String = String.format(Locale.US, "%.1f", value)

    private fun utc(millis: Long): String = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.US)
        .apply { timeZone = TimeZone.getTimeZone("UTC") }
        .format(Date(millis))
}
