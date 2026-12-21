package com.mindpalace.app.presentation.screens.blog

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mindpalace.app.domain.usecase.mind_blog.MindBlogUseCases
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class BlogViewModel @Inject constructor(
    private val mindBlogUseCases: MindBlogUseCases
) : ViewModel() {
    private val _state = MutableStateFlow<BlogState>(BlogState.Idle)
    val state: StateFlow<BlogState> = _state

    private val _events = Channel<BlogEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    fun createMindBlog() {
        val title = ""
        val description = ""
        val defaultContent = """
        {
          "title": "",
          "blocks": [
            {
              "id": "${UUID.randomUUID()}",
              "text": ""
            }
          ]
        }
    """.trimIndent()

        viewModelScope.launch {
            val result = mindBlogUseCases.createBlogUseCase(
                title = title,
                description = description,
                content = defaultContent
            )
            _events.send(
                result.fold(
                    onSuccess = { BlogEvent.Created(it) },
                    onFailure = { BlogEvent.Failed("Could not create a blog. Try again.") }
                )
            )
        }
    }

    fun loadBlogs() {
        viewModelScope.launch {
            _state.value = BlogState.Loading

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
