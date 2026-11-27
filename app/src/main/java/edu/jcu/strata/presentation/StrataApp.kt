package edu.jcu.strata.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import edu.jcu.strata.domain.Round
import edu.jcu.strata.ui.ActivityScreen
import edu.jcu.strata.ui.HomeScreen
import edu.jcu.strata.ui.ResultScreen
import edu.jcu.strata.ui.SettingsScreen
import edu.jcu.strata.ui.StatsScreen
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

private const val EXERCISE = "exercise/{roundId}"
private const val RESULT = "result/{roundId}"

@Composable
fun StrataApp(model: StrataViewModel) {
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val tab = LabTab.entries.find { it.route == entry?.destination?.route }
    val state by model.state.collectAsStateWithLifecycle()
    val refreshing by model.refreshing.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val rail = tab != null && maxWidth >= 760.dp && maxHeight >= 440.dp
        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbar) },
            bottomBar = {
                if (tab != null && !rail) LabBottomBar(tab) { nav.openTab(it) }
            }
        ) { padding ->
            Row(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding)) {
                if (tab != null && rail) LabRail(tab) { nav.openTab(it) }
                val ready = state
                if (ready == null) {
                    Loading()
                } else {
                    LabGraph(nav, ready, refreshing, model)
                    LaunchedEffect(model, nav) {
                        model.events.collect { event ->
                            when (event) {
                                is LabEvent.OpenRound -> nav.navigate("exercise/${event.id}") {
                                    launchSingleTop = true
                                }
                                is LabEvent.Notice -> launch { snackbar.showSnackbar(event.text) }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun NavHostController.openTab(tab: LabTab) {
    if (currentDestination?.route == tab.route) return
    if (tab == LabTab.HOME) {
        popBackStack(LabTab.HOME.route, inclusive = false)
    } else {
        navigate(tab.route) {
            popUpTo(LabTab.HOME.route) { saveState = true }
            restoreState = true
            launchSingleTop = true
        }
    }
}

@Composable
private fun LabGraph(nav: NavHostController, state: LabState, refreshing: Boolean, model: StrataViewModel) {
    val current by rememberUpdatedState(state)
    val isRefreshing by rememberUpdatedState(refreshing)
    val idArgument = remember { navArgument("roundId") { type = NavType.LongType } }
    NavHost(nav, startDestination = LabTab.HOME.route, modifier = Modifier.fillMaxSize()) {
        composable(LabTab.HOME.route) {
            HomeScreen(
                current.preferences, current.catalog, current.latest, model::start,
                { nav.openTab(LabTab.SETTINGS) }, { nav.openTab(LabTab.STATS) },
                { id -> nav.navigate("result/$id") { launchSingleTop = true } }
            )
        }
        composable(LabTab.STATS.route) {
            StatsScreen(current.stats, model::start)
        }
        composable(LabTab.SETTINGS.route) {
            SettingsScreen(
                current.preferences, current.catalog, model::setUseLive, model::setRoundLength,
                model::refresh, model::clearHistory, isRefreshing
            )
        }
        composable(EXERCISE, arguments = listOf(idArgument)) { entry ->
            val id = requireNotNull(entry.arguments).getLong("roundId")
            WithRound(model, id, { nav.openTab(LabTab.HOME) }) { round ->
                ExerciseRoute(
                    round = round,
                    onCheck = { index, choice -> model.check(id, index, choice) },
                    onExit = { nav.popBackStack() },
                    onResult = {
                        if (nav.currentDestination?.route == EXERCISE) {
                            nav.navigate("result/$id") {
                                popUpTo(EXERCISE) { inclusive = true }
                                launchSingleTop = true
                            }
                        }
                    }
                )
            }
        }
        composable(RESULT, arguments = listOf(idArgument)) { entry ->
            val id = requireNotNull(entry.arguments).getLong("roundId")
            WithRound(model, id, { nav.openTab(LabTab.HOME) }) { round ->
                ResultScreen(
                    round, { nav.openTab(LabTab.HOME) },
                    {
                        nav.popBackStack(LabTab.HOME.route, inclusive = false)
                        nav.openTab(LabTab.STATS)
                    },
                    {
                        nav.openTab(LabTab.HOME)
                        model.start()
                    }
                )
            }
        }
    }
}

@Composable
private fun ExerciseRoute(
    round: Round,
    onCheck: (Int, Int) -> Unit,
    onExit: () -> Unit,
    onResult: () -> Unit
) {
    var index by rememberSaveable(round.id) {
        mutableIntStateOf(round.answers.size.coerceAtMost(round.questions.lastIndex))
    }
    var selected by rememberSaveable(round.id, index) { mutableStateOf<Int?>(null) }
    val checked = round.answers.getOrNull(index)
    ActivityScreen(
        round, index, checked ?: selected,
        { choice -> if (checked == null) selected = choice },
        { selected?.let { if (checked == null) onCheck(index, it) } },
        {
            if (round.answers.getOrNull(index) != null) {
                if (index == round.questions.lastIndex) onResult() else index++
            }
        },
        onExit
    )
}

// Distinguish a pending Room query from a missing round after learning history was erased.
private data class RoundRead(val round: Round?)

@Composable
private fun WithRound(model: StrataViewModel, id: Long, onHome: () -> Unit, content: @Composable (Round) -> Unit) {
    val source = remember(model, id) { model.round(id).map { RoundRead(it) } }
    val result by source.collectAsStateWithLifecycle(initialValue = null)
    val round = result?.round
    when {
        result == null -> Loading()
        round != null -> content(round)
        else -> Column(
            Modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("This round is no longer in your history.")
            Button(onClick = onHome) { Text("Return home") }
        }
    }
}

@Composable
private fun Loading() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
}
