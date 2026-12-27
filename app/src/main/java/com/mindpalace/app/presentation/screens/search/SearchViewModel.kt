package com.mindpalace.app.presentation.screens.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mindpalace.app.domain.editor.NoteDeletion
import com.mindpalace.app.domain.model.MindBlogWithUser
import com.mindpalace.app.domain.model.MindFragmentSummary
import com.mindpalace.app.domain.usecase.auth.GetCurrentUserUseCase
import com.mindpalace.app.domain.usecase.mind_blog.MindBlogUseCases
import com.mindpalace.app.domain.usecase.mind_fragment.MindFragmentUseCases
import com.mindpalace.app.presentation.editor.UnsentDocuments
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface SearchState {
    data object Loading : SearchState
    data class Ready(
        val notes: List<MindFragmentSummary>,
        val blogs: List<MindBlogWithUser>
    ) : SearchState

    data object Failed : SearchState
}

@HiltViewModel
class SearchViewModel @Inject constructor(
    private val getCurrentUser: GetCurrentUserUseCase,
    private val fragments: MindFragmentUseCases,
    private val blogs: MindBlogUseCases,
    private val unsent: UnsentDocuments,
    private val deletion: NoteDeletion
) : ViewModel() {
    private val _state = MutableStateFlow<SearchState>(SearchState.Loading)
    val state: StateFlow<SearchState> = _state.asStateFlow()

    /** Row-level security decides what these requests can return. */
    fun load() {
        viewModelScope.launch {
            if (_state.value !is SearchState.Ready) _state.value = SearchState.Loading
            unsent.send()
            deletion.commit()
            _state.value = try {
                val userId = getCurrentUser.invoke()?.id ?: error("No signed-in user")
                SearchState.Ready(
                    fragments.getAllFragments(userId).getOrThrow(),
                    blogs.getAllBlogsUseCase().getOrThrow()
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                SearchState.Failed
            }
        }
    }
}
