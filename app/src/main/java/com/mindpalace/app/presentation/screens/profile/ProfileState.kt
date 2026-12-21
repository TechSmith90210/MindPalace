package com.mindpalace.app.presentation.screens.profile

import com.mindpalace.app.domain.model.MindBlog
import com.mindpalace.app.domain.model.PublicProfile

sealed class ProfileState {
    object Idle : ProfileState()
    object Loading : ProfileState()
    data class Success(
        val profile: PublicProfile,
        val blogs: List<MindBlog>? = null,
        // Only known for the signed-in user's own profile.
        val joinedAt: String? = null,
        val email: String? = null
    ) : ProfileState()
    object SignedOut: ProfileState()
    object ProfileUpdated: ProfileState()

    data class Error(val message: String) : ProfileState()
}