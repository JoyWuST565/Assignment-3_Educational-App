package edu.jcu.strata.data

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey
import androidx.room.Relation
import edu.jcu.strata.domain.Event
import edu.jcu.strata.domain.Preferences
import edu.jcu.strata.domain.Question
import edu.jcu.strata.domain.Round
import edu.jcu.strata.domain.Source
import edu.jcu.strata.domain.Topic

@Entity(tableName = "preferences")
data class PreferenceRow(
    @PrimaryKey val id: Int = 1,
    val useLive: Boolean = false,
    val roundLength: Int = 3
) {
    fun asDomain() = Preferences(useLive, roundLength)
}

@Entity(tableName = "catalog_events", primaryKeys = ["id"])
data class CatalogRow(@Embedded val event: Event, val fetchedAt: Long)

@Entity(tableName = "rounds")
data class RoundRow(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val source: String,
    val size: Int,
    val completed: Boolean = false
)

// Card snapshots belong to the round; replacing the catalogue cannot change a marking decision.
@Entity(
    tableName = "questions",
    primaryKeys = ["roundId", "position"],
    foreignKeys = [ForeignKey(
        entity = RoundRow::class,
        parentColumns = ["id"],
        childColumns = ["roundId"],
        onDelete = ForeignKey.CASCADE
    )]
)
data class QuestionRow(
    val roundId: Long,
    val position: Int,
    val topic: String,
    @Embedded(prefix = "first_") val first: Event,
    @Embedded(prefix = "second_") val second: Event,
    val correctIndex: Int,
    val prompt: String,
    val explanation: String,
    val choice: Int? = null
) {
    fun asDomain() = Question(Topic.valueOf(topic), first, second, correctIndex, prompt, explanation)
}

data class RoundWithQuestions(
    @Embedded val round: RoundRow,
    @Relation(parentColumn = "id", entityColumn = "roundId")
    val questions: List<QuestionRow>
) {
    fun asDomain(): Round {
        val ordered = questions.sortedBy(QuestionRow::position)
        return Round(round.id, Source.valueOf(round.source), ordered.map { it.asDomain() }, ordered.mapNotNull { it.choice })
    }
}

data class TopicTotals(val topic: String, val answered: Int, val correct: Int, val completed: Int)
