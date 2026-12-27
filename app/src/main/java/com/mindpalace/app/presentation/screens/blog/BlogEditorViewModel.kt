package com.mindpalace.app.presentation.screens.blog

import androidx.lifecycle.viewModelScope
import com.mindpalace.app.core.SupabaseClient
import com.mindpalace.app.domain.editor.DocumentSnapshot
import com.mindpalace.app.domain.editor.DraftStore
import com.mindpalace.app.domain.editor.NEW_BLOG
import com.mindpalace.app.domain.editor.toSnapshot
import com.mindpalace.app.domain.editor.withEdits
import com.mindpalace.app.domain.model.MindBlogWithUser
import com.mindpalace.app.domain.model.UserInfo
import com.mindpalace.app.domain.usecase.mind_blog.MindBlogUseCases
import com.mindpalace.app.domain.usecase.user.GetUserProfileUseCase
import com.mindpalace.app.presentation.editor.DocumentEditorViewModel
import com.mindpalace.app.presentation.editor.EditorSessions
import com.mindpalace.app.presentation.editor.EditorState
import com.mindpalace.app.presentation.editor.LoadedDocument
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.time.Instant
import javax.inject.Inject

sealed interface PublishState {
    data object Idle : PublishState
    data object Working : PublishState
    data object Done : PublishState
    data class Failed(val message: String) : PublishState
}

@HiltViewModel
class BlogEditorViewModel @Inject constructor(
    private val useCases: MindBlogUseCases,
    private val getUserProfile: GetUserProfileUseCase,
    sessions: EditorSessions,
    drafts: DraftStore,
    supabase: SupabaseClient
) : DocumentEditorViewModel<MindBlogWithUser>(sessions, drafts, supabase) {

    private val _publishing = MutableStateFlow<PublishState>(PublishState.Idle)
    val publishing: StateFlow<PublishState> = _publishing.asStateFlow()

    /** The page rises into place only the first time. */
    var hasOpened = false

    /** The user was told that publishing failed. */
    fun publishFailureShown() {
        if (_publishing.value is PublishState.Failed) _publishing.value = PublishState.Idle
    }

    /** Publishes only what the server has confirmed, so readers never get an older text. */
    fun publish() {
        val ready = state.value as? EditorState.Ready<MindBlogWithUser> ?: return
        val saver = ready.saver ?: return
        if (_publishing.value == PublishState.Working) return
        _publishing.value = PublishState.Working
        viewModelScope.launch {
            saver.flush()
            _publishing.value = when {
                saver.isNew || saver.hasUnsavedChanges ->
                    PublishState.Failed("Not published. Your changes need to be saved first.")

                useCases.publishBlogUseCase(ready.meta.id, ready.meta.authorId).isSuccess ->
                    PublishState.Done

                else -> PublishState.Failed("Could not publish. This is still a private draft.")
            }
        }
    }

    override suspend fun fetch(id: String, accountId: String) =
        useCases.getBlogByIdUseCase(id).map {
            LoadedDocument(it, it.toSnapshot(), it.lastUpdated, canEdit = it.authorId == accountId)
        }

    override val newVersion = NEW_BLOG

    override suspend fun newMeta(id: String, accountId: String): MindBlogWithUser {
        // Only the avatar in the top bar needs the profile, so do not hold up writing for it.
        val profile = withTimeoutOrNull(1_000) { getUserProfile(accountId).getOrNull() }
        // The same form as the server's timestamps, which have no zone.
        val now = Instant.now().toString().removeSuffix("Z")
        return MindBlogWithUser(
            id = id,
            authorId = accountId,
            title = "",
            description = "",
            content = "",
            publishDate = now,
            lastUpdated = now,
            user = UserInfo(profile?.displayName.orEmpty(), profile?.avatarId.orEmpty()),
            published = false
        )
    }

    override suspend fun create(meta: MindBlogWithUser, snapshot: DocumentSnapshot) =
        useCases.createBlogUseCase(meta.withEdits(snapshot))

    override suspend fun write(
        meta: MindBlogWithUser, snapshot: DocumentSnapshot, baseVersion: String
    ) = useCases.updateBlogUseCase(meta.withEdits(snapshot).copy(lastUpdated = baseVersion))

    override suspend fun remove(meta: MindBlogWithUser, accountId: String) =
        useCases.deleteBlogUseCase(meta.id)
}
