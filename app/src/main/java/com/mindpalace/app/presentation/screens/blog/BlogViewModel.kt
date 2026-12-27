package com.mindpalace.app.presentation.screens.blog

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mindpalace.app.domain.blog.everyonesShelf
import com.mindpalace.app.domain.blog.ownShelf
import com.mindpalace.app.domain.usecase.auth.GetCurrentUserUseCase
import com.mindpalace.app.domain.usecase.mind_blog.MindBlogUseCases
import com.mindpalace.app.presentation.editor.EditorSessions
import com.mindpalace.app.presentation.editor.UnsentDocuments
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class BlogViewModel @Inject constructor(
    private val getCurrentUser: GetCurrentUserUseCase,
    private val blogs: MindBlogUseCases,
    private val sessions: EditorSessions,
    private val unsent: UnsentDocuments
) : ViewModel() {
    private val _state = MutableStateFlow<BlogState>(BlogState.Loading)
    val state: StateFlow<BlogState> = _state

    /** One value for each refresh that failed while older blogs are still shown. */
    private val _refreshFailures = Channel<Unit>(Channel.CONFLATED)
    val refreshFailures: Flow<Unit> = _refreshFailures.receiveAsFlow()

    /** The page rises into place only the first time. */
    var hasOpened = false

    private var loading: Job? = null

    /** Nothing is saved until the user writes something in the new blog. */
    fun newBlogId(): String = sessions.newDocumentId()

    fun load() {
        loading?.cancel()
        loading = viewModelScope.launch {
            if (_state.value is BlogState.Failed) _state.value = BlogState.Loading
            unsent.send()
            try {
                val userId = getCurrentUser.invoke()?.id ?: error("No signed-in user")
                val everyone = async { blogs.getAllBlogsUseCase() }
                val yours = async { blogs.getUserBlogUseCase(userId) }
                _state.value = BlogState.Ready(
                    everyonesShelf(everyone.await().getOrThrow(), userId),
                    ownShelf(yours.await().getOrThrow())
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (_state.value is BlogState.Ready) _refreshFailures.send(Unit)
                else _state.value = BlogState.Failed
            }
        }
    }
}
