package com.mindpalace.app.presentation.screens.mind_fragment

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mindpalace.app.domain.editor.DocumentKey
import com.mindpalace.app.domain.editor.NoteDeletion
import com.mindpalace.app.domain.usecase.mind_fragment.MindFragmentUseCases
import com.mindpalace.app.presentation.editor.EditorSessions
import com.mindpalace.app.presentation.editor.UnsentDocuments
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MindFragmentViewModel @Inject constructor(
    private val useCases: MindFragmentUseCases,
    private val sessions: EditorSessions,
    private val unsent: UnsentDocuments,
    private val deletion: NoteDeletion
) : ViewModel() {

    private val _state = MutableStateFlow<MindFragmentState>(MindFragmentState.Idle)
    val state: StateFlow<MindFragmentState> = _state

    val undoableDelete = deletion.undoable
    val hiddenIds = deletion.hidden
    val events: Flow<FragmentEvent> = deletion.failures.map {
        FragmentEvent.Failed("Could not delete the fragment. It is back in your list.")
    }

    /** Nothing is saved until the user writes something in the new fragment. */
    fun newFragmentId(text: String = ""): String = sessions.newDocumentId(text)

    fun getAllFragments(userId: String) {
        viewModelScope.launch {
            _state.value = MindFragmentState.Loading
            unsent.send()
            deletion.commit()
            _state.value = fragmentListState(useCases.getAllFragments(userId))
        }
    }

    /** Hides the note. It is deleted when the time to undo is over. */
    fun deleteFragment(userId: String, fragmentId: String) =
        deletion.request(DocumentKey(userId, fragmentId))

    fun undoDelete() = deletion.undo()

    fun finishDelete() {
        viewModelScope.launch { deletion.commit() }
    }
}
