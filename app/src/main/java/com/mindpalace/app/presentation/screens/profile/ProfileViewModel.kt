package com.mindpalace.app.presentation.screens.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mindpalace.app.domain.editor.NoteDeletion
import com.mindpalace.app.domain.model.MindBlog
import com.mindpalace.app.domain.model.toPublicProfile
import com.mindpalace.app.domain.usecase.auth.GetCurrentUserUseCase
import com.mindpalace.app.domain.usecase.mind_blog.GetUserBlogUseCase
import com.mindpalace.app.domain.usecase.mind_fragment.MindFragmentUseCases
import com.mindpalace.app.domain.usecase.user.GetUserProfileUseCase
import com.mindpalace.app.domain.usecase.user.UpdateUserProfileUseCase
import com.mindpalace.app.presentation.editor.UnsentDocuments
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val getCurrentUserUseCase: GetCurrentUserUseCase,
    private val getUserBlogUseCase: GetUserBlogUseCase,
    private val updateUserProfileUseCase: UpdateUserProfileUseCase,
    private val getUserProfileUseCase: GetUserProfileUseCase,
    private val fragments: MindFragmentUseCases,
    private val unsent: UnsentDocuments,
    private val deletion: NoteDeletion
) : ViewModel() {
    private val _state = MutableStateFlow<ProfileState>(ProfileState.Idle)
    val state: StateFlow<ProfileState> = _state

    private val _action = MutableStateFlow<ProfileAction>(ProfileAction.Idle)
    val action: StateFlow<ProfileAction> = _action

    /** One value for each refresh that failed while the older profile is still shown. */
    private val _refreshFailures = Channel<Unit>(Channel.CONFLATED)
    val refreshFailures: Flow<Unit> = _refreshFailures.receiveAsFlow()

    /** The page rises into place only the first time. */
    var hasOpened = false

    /** For editing the profile, which starts again from what is stored. */
    fun fetchCurrentUser() {
        viewModelScope.launch {
            _state.value = ProfileState.Loading
            _state.value = try {
                val user = getCurrentUserUseCase.invoke() ?: error("No signed-in user")
                ProfileState.Success(user.toPublicProfile(), isMe = true, email = user.email)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                ProfileState.Failed
            }
        }
    }

    fun getUserProfile(userId: String) {
        viewModelScope.launch {
            if (_state.value !is ProfileState.Success) _state.value = ProfileState.Loading
            unsent.send()
            deletion.commit()
            try {
                val profile = async { getUserProfileUseCase.invoke(userId) }
                val blogs = async { getUserBlogUseCase.invoke(userId) }
                val own = (getCurrentUserUseCase.invoke() ?: error("No signed-in user"))
                    .takeIf { it.id == userId }
                _state.value = ProfileState.Success(
                    profile = profile.await().getOrThrow(),
                    blogs = blogs.await().getOrThrow().sortedWith(
                        compareBy<MindBlog> { it.published }.thenByDescending { it.publishDate }
                    ),
                    isMe = own != null,
                    joinedAt = own?.createdAt,
                    // Only one line of the page, so its failure does not block the profile.
                    fragments = own?.let { fragments.countFragments(userId).getOrNull() }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (_state.value is ProfileState.Success) _refreshFailures.send(Unit)
                else _state.value = ProfileState.Failed
            }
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
