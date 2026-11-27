package edu.jcu.strata.domain

import kotlinx.coroutines.flow.Flow

enum class Topic { MAGNITUDE, DEPTH, TIME }

enum class Source { PRACTICE, LIVE }

data class Event(
    val id: String,
    val place: String,
    val magnitude: Double,
    val depthKm: Double,
    val timeMillis: Long
)

data class Question(
    val topic: Topic,
    val first: Event,
    val second: Event,
    val correctIndex: Int,
    val prompt: String,
    val explanation: String
)

data class Round(
    val id: Long,
    val source: Source,
    val questions: List<Question>,
    val answers: List<Int>
) {
    val complete: Boolean get() = questions.isNotEmpty() && answers.size == questions.size
    val score: Int get() = answers.indices.count { answers[it] == questions[it].correctIndex }
}

data class Preferences(val useLive: Boolean = false, val roundLength: Int = 3)
data class Catalog(val count: Int = 0, val updatedAt: Long? = null)
data class TopicStat(val topic: Topic, val answered: Int, val correct: Int)
data class Stats(
    val completed: Int = 0,
    val answered: Int = 0,
    val correct: Int = 0,
    val topics: List<TopicStat> = emptyList()
)

interface LabRepository {
    val preferences: Flow<Preferences>
    val catalog: Flow<Catalog>
    val latest: Flow<Round?>
    val stats: Flow<Stats>
    fun round(id: Long): Flow<Round?>
    suspend fun start(): Long
    suspend fun answer(roundId: Long, questionIndex: Int, choice: Int)
    suspend fun setUseLive(value: Boolean)
    suspend fun setRoundLength(value: Int)
    suspend fun refresh(): Int
    suspend fun clearHistory()
}
