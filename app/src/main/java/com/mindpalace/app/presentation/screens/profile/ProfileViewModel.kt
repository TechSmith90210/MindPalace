package com.mindpalace.app.presentation.screens.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mindpalace.app.domain.model.toPublicProfile
import com.mindpalace.app.domain.usecase.auth.GetCurrentUserUseCase
import com.mindpalace.app.domain.usecase.auth.SignOutUserUseCase
import com.mindpalace.app.domain.usecase.mind_blog.GetUserBlogUseCase
import com.mindpalace.app.domain.usecase.user.GetUserProfileUseCase
import com.mindpalace.app.domain.usecase.user.UpdateUserProfileUseCase
import com.mindpalace.app.presentation.editor.UnsentDocuments
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val getCurrentUserUseCase: GetCurrentUserUseCase,
    private val getUserBlogUseCase: GetUserBlogUseCase,
    private val signOutUserUseCase: SignOutUserUseCase,
    private val updateUserProfileUseCase: UpdateUserProfileUseCase,
    private val getUserProfileUseCase: GetUserProfileUseCase,
    private val unsent: UnsentDocuments
) : ViewModel() {
    private val _state = MutableStateFlow<ProfileState>(ProfileState.Idle)
    val state: StateFlow<ProfileState> = _state

    private val _action = MutableStateFlow<ProfileAction>(ProfileAction.Idle)
    val action: StateFlow<ProfileAction> = _action

    fun fetchCurrentUser() = load {
        val user = getCurrentUserUseCase.invoke() ?: error("No signed-in user")
        ProfileState.Success(
            profile = user.toPublicProfile(),
            blogs = getUserBlogUseCase.invoke(user.id).getOrThrow(),
            joinedAt = user.createdAt,
            email = user.email
        )
    }

    fun getUserProfile(userId: String) = load {
        val profile = getUserProfileUseCase.invoke(userId).getOrThrow()
        val blogs = getUserBlogUseCase.invoke(userId).getOrThrow()
        // Only used for the join date, so its failure does not block the profile.
        val own = runCatching { getCurrentUserUseCase.invoke() }.getOrNull()
            ?.takeIf { it.id == userId }
        ProfileState.Success(profile = profile, blogs = blogs, joinedAt = own?.createdAt)
    }

    private fun load(block: suspend () -> ProfileState) {
        viewModelScope.launch {
            _state.value = ProfileState.Loading
            unsent.send()
            _state.value = try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                ProfileState.Error("Could not load the profile. Check your connection.")
            }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            _action.value = ProfileAction.Working
            _action.value = signOutUserUseCase.execute().toProfileAction(
                ProfileAction.SignedOut, "Could not sign out. Check your connection."
            )
        }
    }

    fun updateProfile(avatarId: String, displayName: String, bio: String?) {
        viewModelScope.launch {
            _action.value = ProfileAction.Working
            _action.value = updateUserProfileUseCase.execute(avatarId, displayName, bio)
                .toProfileAction(ProfileAction.Updated, "Could not update your profile. Try again.")
        }
    }

    fun actionHandled() {
        _action.value = ProfileAction.Idle
    }
}
