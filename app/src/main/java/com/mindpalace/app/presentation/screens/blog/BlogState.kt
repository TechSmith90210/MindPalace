package com.mindpalace.app.presentation.screens.blog

import com.mindpalace.app.domain.blog.BlogShelf

sealed interface BlogState {
    data object Loading : BlogState
    data object Failed : BlogState
    data class Ready(val everyone: BlogShelf, val yours: BlogShelf) : BlogState
}
