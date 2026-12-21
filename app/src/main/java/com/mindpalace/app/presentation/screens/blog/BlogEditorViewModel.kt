package com.mindpalace.app.presentation.screens.blog

import com.mindpalace.app.core.SupabaseClient
import com.mindpalace.app.domain.editor.DocumentSnapshot
import com.mindpalace.app.domain.editor.DraftStore
import com.mindpalace.app.domain.editor.toSnapshot
import com.mindpalace.app.domain.editor.withEdits
import com.mindpalace.app.domain.model.MindBlogWithUser
import com.mindpalace.app.domain.usecase.mind_blog.MindBlogUseCases
import com.mindpalace.app.presentation.editor.DocumentEditorViewModel
import com.mindpalace.app.presentation.editor.EditorSessions
import com.mindpalace.app.presentation.editor.LoadedDocument
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class BlogEditorViewModel @Inject constructor(
    private val useCases: MindBlogUseCases,
    sessions: EditorSessions,
    drafts: DraftStore,
    supabase: SupabaseClient
) : DocumentEditorViewModel<MindBlogWithUser>(sessions, drafts, supabase) {

    override suspend fun fetch(id: String, accountId: String) =
        useCases.getBlogByIdUseCase(id).map {
            LoadedDocument(it, it.toSnapshot(), it.lastUpdated, canEdit = it.authorId == accountId)
        }

    override suspend fun write(meta: MindBlogWithUser, snapshot: DocumentSnapshot) =
        useCases.updateBlogUseCase(meta.withEdits(snapshot))

    override suspend fun remove(meta: MindBlogWithUser, accountId: String) =
        useCases.deleteBlogUseCase(meta.id)
}
