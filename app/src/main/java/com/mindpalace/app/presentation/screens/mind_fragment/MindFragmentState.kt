package com.mindpalace.app.presentation.screens.mind_fragment

import com.mindpalace.app.domain.model.MindFragmentSummary

sealed class MindFragmentState {
    object Idle : MindFragmentState()
    object Loading : MindFragmentState()
    data class SuccessList(
        val createdList: List<MindFragmentSummary> = emptyList(),
        val lastOpenedList: List<MindFragmentSummary> = emptyList()
    ) : MindFragmentState()

    object Failed : MindFragmentState()
}

sealed interface FragmentEvent {
    data class Failed(val message: String) : FragmentEvent
}

/** A failed request is an error, never an empty list. */
fun fragmentListState(
    created: Result<List<MindFragmentSummary>>,
    lastOpened: Result<List<MindFragmentSummary>> = Result.success(emptyList())
): MindFragmentState =
    if (created.isFailure || lastOpened.isFailure) MindFragmentState.Failed
    else MindFragmentState.SuccessList(created.getOrThrow(), lastOpened.getOrThrow())
