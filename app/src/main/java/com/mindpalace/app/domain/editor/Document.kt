package com.mindpalace.app.domain.editor

/** The editable fields of a fragment or blog. Fragments leave [description] empty. */
data class DocumentSnapshot(
    val title: String,
    val description: String,
    val content: String
)

data class DocumentKey(val accountId: String, val documentId: String)

/** Unsaved work kept on the device. [baseVersion] is the server version it was edited from. */
data class Draft(
    val key: DocumentKey,
    val snapshot: DocumentSnapshot,
    val baseVersion: String
)

interface DraftStore {
    suspend fun load(key: DocumentKey): Draft?
    suspend fun save(draft: Draft)
    suspend fun delete(key: DocumentKey)
}

sealed interface DraftDecision {
    /** No unsaved work. A draft that matches the server can be deleted. */
    data object UseServer : DraftDecision

    /** The server has not changed since the draft was made, so it is safe to save it. */
    data class Restore(val draft: Draft) : DraftDecision

    /** Both changed. Only the user can choose which to keep. */
    data class Conflict(val draft: Draft) : DraftDecision
}

fun reconcileDraft(server: DocumentSnapshot, serverVersion: String, draft: Draft?): DraftDecision =
    when {
        draft == null || draft.snapshot == server -> DraftDecision.UseServer
        draft.baseVersion == serverVersion -> DraftDecision.Restore(draft)
        else -> DraftDecision.Conflict(draft)
    }
