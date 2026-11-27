package edu.jcu.strata.data

import androidx.room.withTransaction
import edu.jcu.strata.domain.Catalog
import edu.jcu.strata.domain.LabRepository
import edu.jcu.strata.domain.LessonPlanner
import edu.jcu.strata.domain.PracticeCatalog
import edu.jcu.strata.domain.Preferences
import edu.jcu.strata.domain.Round
import edu.jcu.strata.domain.Source
import edu.jcu.strata.domain.Stats
import edu.jcu.strata.domain.Topic
import edu.jcu.strata.domain.TopicStat
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class RoomLabRepository(
    private val db: StrataDatabase,
    private val feed: EventFeed = UsgsFeed(),
    private val now: () -> Long = System::currentTimeMillis
) : LabRepository {
    private val dao = db.labDao()
    private val refreshLock = Mutex()

    override val preferences: Flow<Preferences> = dao.watchPreferences()
        .map { (it ?: PreferenceRow()).asDomain() }.distinctUntilChanged()
    override val catalog: Flow<Catalog> = dao.watchCatalog().distinctUntilChanged()
    override val latest: Flow<Round?> = dao.watchLatest().map { it?.asDomain() }.distinctUntilChanged()
    override fun round(id: Long): Flow<Round?> = dao.watchRound(id).map { it?.asDomain() }.distinctUntilChanged()

    override val stats: Flow<Stats> = dao.watchTotals().map { rows ->
        val topics = Topic.values().map { topic ->
            val totals = rows.find { it.topic == topic.name }
            TopicStat(topic, totals?.answered ?: 0, totals?.correct ?: 0)
        }
        Stats(rows.firstOrNull()?.completed ?: 0, topics.sumOf { it.answered }, topics.sumOf { it.correct }, topics)
    }.distinctUntilChanged()

    override suspend fun start(): Long = db.withTransaction {
        dao.unfinishedId()?.let { return@withTransaction it }
        val preferences = dao.readPreferences() ?: PreferenceRow()
        val live = if (preferences.useLive) dao.readCatalog().map { it.event } else emptyList()
        val source = if (LessonPlanner.supportsAllTopics(live)) Source.LIVE else Source.PRACTICE
        val events = if (source == Source.LIVE) live else PracticeCatalog.events
        val id = dao.insertRound(RoundRow(source = source.name, size = preferences.roundLength))
        val questions = LessonPlanner.plan(events, preferences.roundLength, id)
        dao.insertQuestions(questions.mapIndexed { position, q ->
            QuestionRow(id, position, q.topic.name, q.first, q.second, q.correctIndex, q.prompt, q.explanation)
        })
        id
    }

    override suspend fun answer(roundId: Long, questionIndex: Int, choice: Int) {
        require(choice in 0..1)
        db.withTransaction {
            if (dao.recordChoice(roundId, questionIndex, choice) == 1) dao.markCompleteIfAnswered(roundId)
        }
    }

    override suspend fun setUseLive(value: Boolean) = db.withTransaction {
        dao.ensurePreferences(PreferenceRow())
        dao.setUseLive(value)
    }

    override suspend fun setRoundLength(value: Int) {
        require(value == 3 || value == 6)
        db.withTransaction {
            dao.ensurePreferences(PreferenceRow())
            dao.setRoundLength(value)
        }
    }

    override suspend fun refresh(): Int = refreshLock.withLock {
        val events = LessonPlanner.prepare(feed.load())
        if (!LessonPlanner.supportsAllTopics(events)) {
            throw IOException("The feed has too few distinct observations for a balanced set.")
        }
        val fetchedAt = now()
        db.withTransaction {
            dao.clearCatalog()
            dao.insertCatalog(events.map { CatalogRow(it, fetchedAt) })
        }
        events.size
    }

    override suspend fun clearHistory() = dao.clearRounds()
}
