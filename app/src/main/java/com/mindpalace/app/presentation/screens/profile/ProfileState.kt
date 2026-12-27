package com.mindpalace.app.presentation.screens.profile

import com.mindpalace.app.domain.model.MindBlog
import com.mindpalace.app.domain.model.PublicProfile

sealed class ProfileState {
    object Idle : ProfileState()
    object Loading : ProfileState()
    data class Success(
        val profile: PublicProfile,
        /** Newest first. Drafts, which only their author gets, come before them. */
        val blogs: List<MindBlog> = emptyList(),
        val isMe: Boolean = false,
        // Only known for the signed-in user's own profile.
        val joinedAt: String? = null,
        val email: String? = null,
        /** Null when it could not be counted. */
        val fragments: Long? = null
    ) : ProfileState()
    object Failed : ProfileState()
}

/** Outcome of signing out or saving the profile, kept apart from what the screen is showing. */
sealed interface ProfileAction {
    data object Idle : ProfileAction
    data object Working : ProfileAction
    data object SignedOut : ProfileAction
    data object Updated : ProfileAction
    data class Failed(val message: String) : ProfileAction
}

fun Result<Unit>.toProfileAction(done: ProfileAction, failure: String): ProfileAction =
    if (isSuccess) done else ProfileAction.Failed(failure)