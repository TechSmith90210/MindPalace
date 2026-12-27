package com.mindpalace.app.presentation.editor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mindpalace.app.core.SupabaseClient
import com.mindpalace.app.domain.editor.DocumentKey
import com.mindpalace.app.domain.editor.DocumentSaver
import com.mindpalace.app.domain.editor.DocumentSnapshot
import com.mindpalace.app.domain.editor.Draft
import com.mindpalace.app.domain.editor.DraftDecision
import com.mindpalace.app.domain.editor.DraftStore
import com.mindpalace.app.domain.editor.blankSnapshot
import com.mindpalace.app.domain.editor.decodeContent
import com.mindpalace.app.domain.editor.reconcileDraft
import com.mindpalace.app.domain.editor.textSnapshot
import io.github.jan.supabase.auth.auth
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** A document as loaded from the server. [meta] is whatever the screen and writes need. */
data class LoadedDocument<M>(
    val meta: M,
    val snapshot: DocumentSnapshot,
    val version: String,
    val canEdit: Boolean
)

sealed interface EditorState<out M> {
    data object Loading : EditorState<Nothing>
    data class LoadFailed(val message: String) : EditorState<Nothing>
    data class Conflict<M>(val document: LoadedDocument<M>, val draft: Draft) : EditorState<M>

    /** [saver] is null when the document is read only, so nothing can be written. */
    data class Ready<M>(
        val meta: M,
        val initial: DocumentSnapshot,
        val saver: DocumentSaver?
    ) : EditorState<M> {
        val current: DocumentSnapshot get() = saver?.latest ?: initial
    }
}

abstract class DocumentEditorViewModel<M>(
    private val sessions: EditorSessions,
    private val drafts: DraftStore,
    private val supabase: SupabaseClient
) : ViewModel() {

    private val _state = MutableStateFlow<EditorState<M>>(EditorState.Loading)
    val state: StateFlow<EditorState<M>> = _state.asStateFlow()

    private val _deleteError = MutableStateFlow<String?>(null)
    val deleteError: StateFlow<String?> = _deleteError.asStateFlow()

    private var loadedId: String? = null
    private var deleting: Job? = null

    protected abstract suspend fun fetch(id: String, accountId: String): Result<LoadedDocument<M>>
    /** Marks drafts of documents that are not on the server yet. */
    protected abstract val newVersion: String
    protected abstract suspend fun newMeta(id: String, accountId: String): M
    protected abstract suspend fun create(meta: M, snapshot: DocumentSnapshot): Result<String>
    /** Must fail with DocumentChangedException when the server no longer has [baseVersion]. */
    protected abstract suspend fun write(
        meta: M, snapshot: DocumentSnapshot, baseVersion: String
    ): Result<String>
    protected abstract suspend fun remove(meta: M, accountId: String): Result<Unit>

    private fun accountId() = supabase.client.auth.currentUserOrNull()?.id

    fun load(id: String) {
        if (loadedId == id) return
        loadedId = id
        reload(id)
    }

    fun retryLoad() {
        loadedId?.let(::reload)
    }

    private fun reload(id: String) {
        _state.value = EditorState.Loading
        viewModelScope.launch {
            val accountId = accountId() ?: return@launch fail("You are signed out.")
            val key = DocumentKey(accountId, id)
            val existing = sessions.find(key)
            existing?.flush()
            if (existing?.isNew == true) {
                _state.value =
                    EditorState.Ready(newMeta(id, accountId), existing.latest, existing)
                return@launch
            }
            if (existing == null) {
                val newText = sessions.takeNew(id)
                val unsent = if (newText != null) null else runCatching { drafts.load(key) }.getOrElse {
                    return@launch fail("Could not read unsaved changes on this device.")
                }?.takeIf { it.isNew }
                if (newText != null || unsent != null) {
                    val unsaved = unsent?.snapshot
                        ?: newText?.takeIf { it.isNotBlank() }?.let(::textSnapshot)
                    openNew(key, newMeta(id, accountId), unsaved)
                    return@launch
                }
            }

            val document = fetch(id, accountId).getOrElse {
                return@launch fail(
                    "Could not load this document. Any unsaved changes are kept on this device."
                )
            }
            if (decodeContent(document.snapshot.content).isFailure) {
                return@launch fail("This document's content is unreadable. It has not been changed.")
            }

            when {
                !document.canEdit ->
                    _state.value = EditorState.Ready(document.meta, document.snapshot, null)

                existing != null -> {
                    existing.refresh(document.snapshot, document.version)
                    _state.value = EditorState.Ready(document.meta, document.snapshot, existing)
                }

                else -> {
                    val draft = runCatching { drafts.load(key) }.getOrElse {
                        return@launch fail("Could not read unsaved changes on this device.")
                    }
                    when (val decision =
                        reconcileDraft(document.snapshot, document.version, draft)) {
                        DraftDecision.UseServer -> {
                            if (draft != null) drafts.delete(key)
                            open(key, document, unsaved = null)
                        }

                        is DraftDecision.Restore -> open(key, document, decision.draft.snapshot)
                        is DraftDecision.Conflict ->
                            _state.value = EditorState.Conflict(document, decision.draft)
                    }
                }
            }
        }
    }

    private fun openNew(key: DocumentKey, meta: M, unsaved: DocumentSnapshot?) {
        val blank = blankSnapshot()
        val saver = DocumentSaver(
            key = key,
            scope = sessions.scope,
            drafts = drafts,
            saved = blank,
            version = newVersion,
            unsaved = unsaved,
            write = { snapshot, base -> write(meta, snapshot, base) },
            create = { create(meta, it) }
        )
        sessions.add(key, saver)
        if (unsaved != null) saver.requestFlush()
        _state.value = EditorState.Ready(meta, blank, saver)
    }

    private fun open(key: DocumentKey, document: LoadedDocument<M>, unsaved: DocumentSnapshot?) {
        val meta = document.meta
        val saver = DocumentSaver(
            key = key,
            scope = sessions.scope,
            drafts = drafts,
            saved = document.snapshot,
            version = document.version,
            unsaved = unsaved,
            write = { snapshot, base -> write(meta, snapshot, base) }
        )
        sessions.add(key, saver)
        if (unsaved != null) saver.requestFlush()
        _state.value = EditorState.Ready(meta, document.snapshot, saver)
    }

    fun resolveConflict(keepDraft: Boolean) {
        val conflict = _state.value as? EditorState.Conflict<M> ?: return
        val key = conflict.draft.key
        _state.value = EditorState.Loading
        viewModelScope.launch {
            if (!keepDraft) drafts.delete(key)
            open(key, conflict.document, conflict.draft.snapshot.takeIf { keepDraft })
        }
    }

    /** Replaces edits that conflict with the server copy by loading that copy. */
    fun useSavedVersion() {
        val saver = (_state.value as? EditorState.Ready<M>)?.saver ?: return
        val id = loadedId ?: return
        _state.value = EditorState.Loading
        viewModelScope.launch {
            saver.dropEdits()
            reload(id)
        }
    }

    private fun fail(message: String) {
        _state.value = EditorState.LoadFailed(message)
    }

    /** Leaves the editor only after the server confirms the deletion. */
    fun delete(onDeleted: () -> Unit) {
        val ready = _state.value as? EditorState.Ready<M> ?: return
        val saver = ready.saver ?: return
        val accountId = accountId() ?: return
        val id = loadedId ?: return
        if (deleting?.isActive == true) return
        _deleteError.value = null
        deleting = viewModelScope.launch {
            saver.pause()
            // Nothing to remove when the document never reached the server.
            val removed =
                if (saver.isNew) Result.success(Unit) else remove(ready.meta, accountId)
            removed.fold(
                onSuccess = {
                    saver.discard()
                    sessions.remove(DocumentKey(accountId, id))
                    onDeleted()
                },
                onFailure = {
                    saver.resume()
                    _deleteError.value = "Could not delete. The document is still here."
                }
            )
        }
    }
}
