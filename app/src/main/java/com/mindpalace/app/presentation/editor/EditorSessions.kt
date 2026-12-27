package com.mindpalace.app.presentation.editor

import com.mindpalace.app.domain.editor.DocumentKey
import com.mindpalace.app.domain.editor.DocumentSaver
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Keeps one [DocumentSaver] per document for the life of the process, so that a save started on
 * leaving an editor finishes, and reopening the document does not create a second writer.
 */
@Singleton
class EditorSessions @Inject constructor() {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val savers = mutableMapOf<DocumentKey, DocumentSaver>()

    fun find(key: DocumentKey): DocumentSaver? = savers[key]

    fun add(key: DocumentKey, saver: DocumentSaver) {
        savers[key] = saver
    }

    private val unopened = mutableMapOf<String, String>()

    /**
     * An id for a document that exists only on this device until something is written in it.
     * [text] is plain text for it to start with.
     */
    fun newDocumentId(text: String = ""): String =
        UUID.randomUUID().toString().also { unopened[it] = text }

    /** The text to start with, once for each id from [newDocumentId]. Null for other documents. */
    fun takeNew(id: String): String? = unopened.remove(id)

    /** Savers of documents that the server does not have yet. */
    fun uncreated(): List<DocumentSaver> = savers.values.filter { it.isNew }

    fun remove(key: DocumentKey) {
        savers.remove(key)
    }
}
