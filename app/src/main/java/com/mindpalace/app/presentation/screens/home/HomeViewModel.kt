package com.mindpalace.app.presentation.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mindpalace.app.domain.editor.NoteDeletion
import com.mindpalace.app.domain.home.HomeContent
import com.mindpalace.app.domain.home.homeContent
import com.mindpalace.app.domain.usecase.mind_fragment.MindFragmentUseCases
import com.mindpalace.app.presentation.editor.UnsentDocuments
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

sealed interface HomeState {
    data object Loading : HomeState
    data object Failed : HomeState
    data class Ready(val content: HomeContent) : HomeState
}

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val fragments: MindFragmentUseCases,
    private val unsent: UnsentDocuments,
    private val deletion: NoteDeletion
) : ViewModel() {

    private val _state = MutableStateFlow<HomeState>(HomeState.Loading)
    val state: StateFlow<HomeState> = _state.asStateFlow()

    /** One value for each refresh that failed while older entries are still shown. */
    private val _refreshFailures = Channel<Unit>(Channel.CONFLATED)
    val refreshFailures: Flow<Unit> = _refreshFailures.receiveAsFlow()

    /** The view fades in from the theme colours once, when the app opens. */
    var hasOpened = false

    private var loading: Job? = null

    fun load(userId: String) {
        loading?.cancel()
        loading = viewModelScope.launch {
            if (_state.value is HomeState.Failed) _state.value = HomeState.Loading
            unsent.send()
            deletion.commit()
            fragments.getFragmentsByCreatedAt(userId, limit = LOADED).fold(
                onSuccess = {
                    _state.value = HomeState.Ready(homeContent(it, LocalDate.now()))
                },
                onFailure = {
                    if (_state.value is HomeState.Ready) _refreshFailures.send(Unit)
                    else _state.value = HomeState.Failed
                }
            )
        }
    }

    companion object {
        /** More than a month of writing for most people, so that the month can be counted. */
        const val LOADED = 100L
    }
}
