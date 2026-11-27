package edu.jcu.strata.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import edu.jcu.strata.domain.Catalog
import edu.jcu.strata.domain.LabRepository
import edu.jcu.strata.domain.Preferences
import edu.jcu.strata.domain.Round
import edu.jcu.strata.domain.Stats
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class LabState(
    val preferences: Preferences,
    val catalog: Catalog,
    val latest: Round?,
    val stats: Stats
)

sealed interface LabEvent {
    data class OpenRound(val id: Long) : LabEvent
    data class Notice(val text: String) : LabEvent
}

class StrataViewModel(private val repository: LabRepository) : ViewModel() {
    val state = combine(
        repository.preferences, repository.catalog, repository.latest, repository.stats, ::LabState
    ).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val eventQueue = Channel<LabEvent>(Channel.BUFFERED)
    val events = eventQueue.receiveAsFlow()
    private val refreshingState = MutableStateFlow(false)
    val refreshing = refreshingState.asStateFlow()
    private var starting: Job? = null
    private var checking: Job? = null

    fun round(id: Long) = repository.round(id)

    fun start() {
        if (starting?.isActive == true) return
        starting = runAction("Could not open the exercise. Please try again.") {
            eventQueue.send(LabEvent.OpenRound(repository.start()))
        }
    }

    fun check(id: Long, index: Int, choice: Int) {
        if (checking?.isActive == true) return
        checking = runAction("Your answer could not be saved. Please try again.") {
            repository.answer(id, index, choice)
        }
    }

    fun setUseLive(value: Boolean) {
        runAction("Could not save the data source.") { repository.setUseLive(value) }
    }

    fun setRoundLength(value: Int) {
        runAction("Could not save the round length.") { repository.setRoundLength(value) }
    }

    fun refresh() {
        if (state.value?.preferences?.useLive != true || refreshingState.value) return
        refreshingState.value = true
        runAction("Could not refresh the USGS catalogue. Your existing data is still available.") {
            try {
                val count = repository.refresh()
                eventQueue.send(LabEvent.Notice("Saved $count USGS earthquake records."))
            } finally {
                refreshingState.value = false
            }
        }
    }

    fun clearHistory() {
        runAction("Could not clear local learning history.") {
            repository.clearHistory()
            eventQueue.send(LabEvent.Notice("Learning history cleared on this device."))
        }
    }

    private fun runAction(failure: String, action: suspend () -> Unit): Job =
        viewModelScope.launch {
            try {
                action()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                eventQueue.send(LabEvent.Notice(failure))
            }
        }

    class Factory(private val repository: LabRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass == StrataViewModel::class.java)
            return StrataViewModel(repository) as T
        }
    }
}
