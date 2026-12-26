package com.mindpalace.app.domain.editor

/** The editable fields of a fragment or blog. Fragments leave [description] empty. */
data class DocumentSnapshot(
    val title: String,
    val description: String,
    val content: String
)

/**
 * A write was refused because the server copy is no longer the version it was based on.
 * [current] and [version] are what the server has now.
 */
class DocumentChangedException(
    val current: DocumentSnapshot,
    val version: String
) : Exception("The document was changed elsewhere")

data class DocumentKey(val accountId: String, val documentId: String)

/** [Draft.baseVersion] of a document the server does not have yet. */
const val NEW_FRAGMENT = "new:fragment"
const val NEW_BLOG = "new:blog"

/** Unsaved work kept on the device. [baseVersion] is the server version it was edited from. */
data class Draft(
    val key: DocumentKey,
    val snapshot: DocumentSnapshot,
    val baseVersion: String
) {
    val isNew: Boolean get() = baseVersion == NEW_FRAGMENT || baseVersion == NEW_BLOG
}

interface DraftStore {
    suspend fun load(key: DocumentKey): Draft?
    suspend fun save(draft: Draft)
    suspend fun delete(key: DocumentKey)

    /** Drafts of documents that were never created on the server, for every account. */
    suspend fun newDrafts(): List<Draft>
}

/**
 * Creates documents whose first save never reached the server. No list shows them, so without
 * this they could not be reached again. Documents that are [open] are left to their own saver.
 */
suspend fun DraftStore.sendNewDrafts(
    open: (DocumentKey) -> Boolean,
    create: suspend (Draft) -> Result<String>
) {
    newDrafts().filterNot { open(it.key) }.forEach { draft ->
        if (create(draft).isSuccess && !open(draft.key)) delete(draft.key)
    }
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
