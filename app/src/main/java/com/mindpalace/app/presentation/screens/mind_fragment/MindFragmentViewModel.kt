package com.mindpalace.app.presentation.screens.mind_fragment

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mindpalace.app.domain.usecase.mind_fragment.MindFragmentUseCases
import com.mindpalace.app.presentation.editor.EditorSessions
import com.mindpalace.app.presentation.editor.UnsentDocuments
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MindFragmentViewModel @Inject constructor(
    private val useCases: MindFragmentUseCases,
    private val sessions: EditorSessions,
    private val unsent: UnsentDocuments
) : ViewModel() {

    private val _state = MutableStateFlow<MindFragmentState>(MindFragmentState.Idle)
    val state: StateFlow<MindFragmentState> = _state

    private val _events = Channel<FragmentEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    /** Nothing is saved until the user writes something in the new fragment. */
    fun newFragmentId(): String = sessions.newDocumentId()

    fun getAllFragments(userId: String) {
        viewModelScope.launch {
            _state.value = MindFragmentState.Loading
            unsent.send()
            _state.value = fragmentListState(useCases.getAllFragments(userId))
        }
    }

    fun loadFragments(userId: String) {
        viewModelScope.launch {
            _state.value = MindFragmentState.Loading
            unsent.send()
            _state.value = fragmentListState(
                useCases.getFragmentsByCreatedAt(userId, limit = 10),
                useCases.getFragmentsByLastOpened(userId, limit = 10)
            )
        }
    }

    fun deleteFragment(userId: String, fragmentId: String) {
        viewModelScope.launch {
            useCases.deleteFragment(userId, fragmentId).fold(
                onSuccess = {
                    val list = _state.value as? MindFragmentState.SuccessList ?: return@fold
                    _state.value = list.copy(
                        createdList = list.createdList.filterNot { it.id == fragmentId }
                    )
                },
                onFailure = {
                    _events.send(FragmentEvent.Failed("Could not delete the note. Try again."))
                }
            )
        }
    }
}
