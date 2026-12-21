package com.mindpalace.app.presentation.screens.blog

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mindpalace.app.domain.usecase.mind_blog.MindBlogUseCases
import com.mindpalace.app.presentation.editor.EditorSessions
import com.mindpalace.app.presentation.editor.UnsentDocuments
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class BlogViewModel @Inject constructor(
    private val mindBlogUseCases: MindBlogUseCases,
    private val sessions: EditorSessions,
    private val unsent: UnsentDocuments
) : ViewModel() {
    private val _state = MutableStateFlow<BlogState>(BlogState.Idle)
    val state: StateFlow<BlogState> = _state

    /** Nothing is saved until the user writes something in the new blog. */
    fun newBlogId(): String = sessions.newDocumentId()

    fun loadBlogs() {
        viewModelScope.launch {
            _state.value = BlogState.Loading
            unsent.send()

            val allBlogs = async { mindBlogUseCases.getAllBlogsUseCase() }
            val latestBlogs = async { mindBlogUseCases.getLatestBlogsUseCase() }
            val all = allBlogs.await()
            val latest = latestBlogs.await()

            _state.value = if (all.isSuccess && latest.isSuccess) {
                BlogState.SuccessList(
                    allBlogs = all.getOrThrow(),
                    latestBlogs = latest.getOrThrow()
                )
            } else {
                BlogState.Error("Could not load blogs. Check your connection.")
            }
        }
    }
}
