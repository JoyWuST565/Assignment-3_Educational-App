package edu.jcu.strata.presentation

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import edu.jcu.strata.data.RoomLabRepository
import edu.jcu.strata.data.StrataDatabase
import edu.jcu.strata.data.EventFeed
import edu.jcu.strata.domain.PracticeCatalog
import edu.jcu.strata.domain.Round
import edu.jcu.strata.domain.Source
import edu.jcu.strata.ui.StrataTheme
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.atomic.AtomicInteger

@RunWith(AndroidJUnit4::class)
class LabNavigationTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    private lateinit var database: StrataDatabase
    private lateinit var repository: RoomLabRepository
    private lateinit var restoration: StateRestorationTester
    private val downloads = AtomicInteger()

    @Before
    fun openLab() {
        database = Room.inMemoryDatabaseBuilder(compose.activity, StrataDatabase::class.java).build()
        repository = RoomLabRepository(database, EventFeed {
            downloads.incrementAndGet()
            PracticeCatalog.events
        })
        val factory = StrataViewModel.Factory(repository)
        restoration = StateRestorationTester(compose)
        restoration.setContent { StrataTheme { StrataApp(viewModel(factory = factory)) } }
        awaitTag("home.start")
    }

    @After
    fun closeLab() {
        compose.activityRule.scenario.close()
        database.close()
    }

    @Test
    fun answersAreCheckedOnceAndCompletedRoundAppearsInProgress() {
        clickContent("home.start")
        val round = latestRound()
        round.questions.forEachIndexed { index, question ->
            awaitTag("activity.check")
            compose.onNodeWithTag("activity.check").assertIsNotEnabled()
            val choice = if (index == 0) 1 - question.correctIndex else question.correctIndex
            clickContent("activity.choice.$choice")
            clickContent("activity.check")
            clickContent("activity.next")
        }
        clickContent("result.progress")
        awaitTag("stats.title")
        compose.onNodeWithTag("nav.stats").assertIsSelected()
        val stats = runBlocking { withTimeout(5_000) { repository.stats.first { it.completed == 1 } } }
        assertEquals(3, stats.answered)
        assertEquals(2, stats.correct)
        compose.onNodeWithTag("nav.home").performClick()
        clickContent("home.review")
        awaitTag("result.progress")
        assertEquals(round.id, latestRound().id)
    }

    @Test
    fun leavingAnExerciseRestoresTheSameRoundAndRecordedAnswer() {
        compose.onNodeWithTag("nav.settings").performClick()
        clickContent("settings.length.6")
        runBlocking { withTimeout(5_000) { repository.preferences.first { it.roundLength == 6 } } }
        compose.onNodeWithTag("nav.home").performClick()
        clickContent("home.start")
        val round = latestRound()
        assertEquals(6, round.questions.size)
        clickContent("activity.choice.0")
        restoration.emulateSavedInstanceStateRestore()
        awaitTag("activity.check")
        compose.onNodeWithTag("activity.check").assertIsEnabled()
        clickContent("activity.check")
        clickContent("activity.next")
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        clickContent("home.start")
        awaitTag("activity.check")
        compose.onNodeWithTag("activity.check").assertIsNotEnabled()
        val resumed = latestRound()
        assertEquals(round.id, resumed.id)
        assertEquals(listOf(0), resumed.answers)
    }

    @Test
    fun enablingTheCatalogueDoesNotDownloadUntilTheLearnerRequestsIt() {
        compose.onNodeWithTag("nav.settings").performClick()
        awaitTag("settings.length.6")
        compose.onNodeWithText("Refresh catalogue").assertIsNotEnabled()
        compose.onNodeWithText("Use USGS catalogue").performScrollTo().performClick()
        runBlocking { withTimeout(5_000) { repository.preferences.first { it.useLive } } }
        assertEquals(0, downloads.get())
        compose.onNodeWithText("Refresh catalogue").performScrollTo().performClick()
        runBlocking { withTimeout(5_000) { repository.catalog.first { it.count > 0 } } }
        assertEquals(1, downloads.get())
        compose.onNodeWithTag("nav.home").performClick()
        clickContent("home.start")
        assertEquals(Source.LIVE, latestRound().source)
    }

    private fun latestRound(): Round = runBlocking {
        withTimeout(5_000) { repository.latest.filterNotNull().first() }
    }

    private fun clickContent(tag: String) {
        awaitTag(tag)
        compose.onNodeWithTag(tag).performScrollTo().performClick()
    }

    private fun awaitTag(tag: String) {
        compose.waitUntil(timeoutMillis = 10_000) {
            compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
        }
    }
}
