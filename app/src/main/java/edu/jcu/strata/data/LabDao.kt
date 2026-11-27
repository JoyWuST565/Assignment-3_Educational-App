package edu.jcu.strata.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import edu.jcu.strata.domain.Catalog
import kotlinx.coroutines.flow.Flow

@Dao
interface LabDao {
    @Query("SELECT * FROM preferences WHERE id = 1")
    fun watchPreferences(): Flow<PreferenceRow?>

    @Query("SELECT * FROM preferences WHERE id = 1")
    suspend fun readPreferences(): PreferenceRow?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun ensurePreferences(row: PreferenceRow)

    @Query("UPDATE preferences SET useLive = :value WHERE id = 1")
    suspend fun setUseLive(value: Boolean)

    @Query("UPDATE preferences SET roundLength = :value WHERE id = 1")
    suspend fun setRoundLength(value: Int)

    @Query("SELECT COUNT(*) AS count, MAX(fetchedAt) AS updatedAt FROM catalog_events")
    fun watchCatalog(): Flow<Catalog>

    @Query("SELECT * FROM catalog_events ORDER BY id")
    suspend fun readCatalog(): List<CatalogRow>

    @Query("DELETE FROM catalog_events")
    suspend fun clearCatalog()

    @Insert
    suspend fun insertCatalog(rows: List<CatalogRow>)

    @Query("SELECT id FROM rounds WHERE completed = 0 ORDER BY id DESC LIMIT 1")
    suspend fun unfinishedId(): Long?

    @Transaction
    @Query("SELECT * FROM rounds ORDER BY id DESC LIMIT 1")
    fun watchLatest(): Flow<RoundWithQuestions?>

    @Transaction
    @Query("SELECT * FROM rounds WHERE id = :id")
    fun watchRound(id: Long): Flow<RoundWithQuestions?>

    @Insert
    suspend fun insertRound(row: RoundRow): Long

    @Insert
    suspend fun insertQuestions(rows: List<QuestionRow>)

    // A retry cannot overwrite a checked choice, and a later card cannot skip an unanswered card.
    @Query("""
        UPDATE questions SET choice = :choice
        WHERE roundId = :roundId AND position = :position AND choice IS NULL
        AND NOT EXISTS (
            SELECT 1 FROM questions AS earlier
            WHERE earlier.roundId = :roundId AND earlier.position < :position AND earlier.choice IS NULL
        )
    """)
    suspend fun recordChoice(roundId: Long, position: Int, choice: Int): Int

    @Query("""
        UPDATE rounds SET completed = 1 WHERE id = :roundId
        AND size = (SELECT COUNT(*) FROM questions WHERE roundId = :roundId AND choice IS NOT NULL)
    """)
    suspend fun markCompleteIfAnswered(roundId: Long)

    @Query("""
        SELECT topic, COUNT(*) AS answered,
            SUM(CASE WHEN choice = correctIndex THEN 1 ELSE 0 END) AS correct,
            (SELECT COUNT(*) FROM rounds WHERE completed = 1) AS completed
        FROM questions WHERE choice IS NOT NULL GROUP BY topic
    """)
    fun watchTotals(): Flow<List<TopicTotals>>

    @Query("DELETE FROM rounds")
    suspend fun clearRounds()
}
