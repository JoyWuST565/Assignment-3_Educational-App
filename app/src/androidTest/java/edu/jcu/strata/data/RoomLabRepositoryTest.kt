package edu.jcu.strata.data

import android.content.Context
import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import edu.jcu.strata.domain.PracticeCatalog
import edu.jcu.strata.domain.Source
import java.io.IOException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test

class RoomLabRepositoryTest {
    private val context: Context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val databaseName = "strata-test-${System.nanoTime()}.db"
    private lateinit var db: StrataDatabase
    private lateinit var repo: RoomLabRepository
    private var records = PracticeCatalog.events.map { it.copy(id = "us-${it.id}") }
    private var clock = 123L

    @Before fun open() {
        db = Room.databaseBuilder(context, StrataDatabase::class.java, databaseName).build()
        repo = RoomLabRepository(db, EventFeed { records }, { clock })
    }

    @After fun close() {
        db.close()
        context.deleteDatabase(databaseName)
    }

    @Test fun repeatedStartsAndDuplicateAnswersHaveOneEffect() = runBlocking {
        val ids = listOf(async { repo.start() }, async { repo.start() }).awaitAll()
        assertEquals(ids.first(), ids.last())
        val id = ids.first()
        val questions = repo.round(id).first()!!.questions
        repo.answer(id, 1, 0)
        assertTrue(repo.round(id).first()!!.answers.isEmpty())
        listOf(
            async { repo.answer(id, 0, questions[0].correctIndex) },
            async { repo.answer(id, 0, questions[0].correctIndex) }
        ).awaitAll()
        repo.answer(id, 0, 1 - questions[0].correctIndex)
        assertEquals(1, repo.stats.first().answered)
        assertEquals(1, repo.stats.first().correct)
        questions.indices.drop(1).forEach { repo.answer(id, it, 1 - questions[it].correctIndex) }
        val result = repo.stats.first()
        assertEquals(1, result.completed)
        assertEquals(3, result.answered)
        assertEquals(1, result.correct)
        assertEquals(listOf(1, 1, 1), result.topics.map { it.answered })
        assertTrue(repo.round(id).first()!!.complete)
        assertTrue(repo.start() != id)
    }

    @Test fun cachedReplacementNeverChangesAnExistingSession() = runBlocking {
        repo.setUseLive(true)
        assertEquals(Source.PRACTICE, repo.round(repo.start()).first()!!.source)
        repo.clearHistory()
        assertEquals(records.size, repo.refresh())
        val id = repo.start()
        val original = repo.round(id).first()!!
        assertEquals(Source.LIVE, original.source)
        records = records.map { it.copy(place = "Revised ${it.id}", magnitude = it.magnitude + 0.3) }
        clock = 456
        repo.refresh()
        assertEquals(456L, repo.catalog.first().updatedAt)
        assertEquals(original, repo.round(id).first())
        records = emptyList()
        try {
            repo.refresh()
            fail("Empty replacement was accepted")
        } catch (_: IOException) {
            assertEquals(456L, repo.catalog.first().updatedAt)
            assertEquals(PracticeCatalog.events.size, repo.catalog.first().count)
        }
    }

    @Test fun reopeningDatabaseResumesAndErasurePreservesOnlySettingsAndCache() = runBlocking {
        assertNull(repo.latest.first())
        repo.setUseLive(true)
        repo.setRoundLength(6)
        repo.refresh()
        val id = repo.start()
        repo.answer(id, 0, 1)
        val saved = repo.round(id).first()
        db.close()
        open()
        assertEquals(saved, repo.latest.first())
        assertEquals(id, repo.start())
        assertEquals(listOf(1), repo.round(id).first()!!.answers)
        repo.clearHistory()
        assertNull(repo.round(id).first())
        assertEquals(0, repo.stats.first().answered)
        assertEquals(6, repo.preferences.first().roundLength)
        assertTrue(repo.preferences.first().useLive)
        assertEquals(123L, repo.catalog.first().updatedAt)
        assertTrue(db.labDao().readCatalog().isNotEmpty())
    }
}
