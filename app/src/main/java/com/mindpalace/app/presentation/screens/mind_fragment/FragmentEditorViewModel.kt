package com.mindpalace.app.presentation.screens.mind_fragment

import com.mindpalace.app.core.SupabaseClient
import com.mindpalace.app.domain.editor.DocumentSnapshot
import com.mindpalace.app.domain.editor.DraftStore
import com.mindpalace.app.domain.model.MindFragment
import com.mindpalace.app.domain.usecase.mind_fragment.MindFragmentUseCases
import com.mindpalace.app.presentation.editor.DocumentEditorViewModel
import com.mindpalace.app.presentation.editor.EditorSessions
import com.mindpalace.app.presentation.editor.LoadedDocument
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class FragmentEditorViewModel @Inject constructor(
    private val useCases: MindFragmentUseCases,
    sessions: EditorSessions,
    drafts: DraftStore,
    supabase: SupabaseClient
) : DocumentEditorViewModel<MindFragment>(sessions, drafts, supabase) {

    override suspend fun fetch(id: String, accountId: String) =
        useCases.getFragment(id).map {
            LoadedDocument(
                meta = it,
                snapshot = DocumentSnapshot(it.title, "", it.content),
                version = it.lastUpdatedAt,
                canEdit = true
            )
        }

    override suspend fun write(meta: MindFragment, snapshot: DocumentSnapshot) =
        useCases.updateFragment(meta.copy(title = snapshot.title, content = snapshot.content))

    override suspend fun remove(meta: MindFragment, accountId: String) =
        useCases.deleteFragment(accountId, meta.id)
}
