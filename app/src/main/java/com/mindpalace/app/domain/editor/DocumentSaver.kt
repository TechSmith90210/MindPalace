package com.mindpalace.app.domain.editor

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

sealed interface SaveStatus {
    /** A new document with nothing in it. It is not saved until something is written. */
    data object Empty : SaveStatus
    data object Saved : SaveStatus
    data object Pending : SaveStatus
    data object Saving : SaveStatus
    data class Failed(val message: String) : SaveStatus
}

/**
 * The only writer for one document. Writes run one at a time, and a snapshot counts as saved
 * only once the server accepts it. Until then it is kept as a draft.
 *
 * [create] is set for a document the server does not have yet. It replaces the first write, and
 * nothing is written while the document is blank.
 *
 * [write] and [create] return the new server version. [scope] must be single threaded and outlive the screen.
 */
class DocumentSaver(
    private val key: DocumentKey,
    private val scope: CoroutineScope,
    private val drafts: DraftStore,
    saved: DocumentSnapshot,
    version: String,
    unsaved: DocumentSnapshot? = null,
    private val debounceMillis: Long = 1_000,
    private val write: suspend (DocumentSnapshot) -> Result<String>,
    private val create: (suspend (DocumentSnapshot) -> Result<String>)? = null
) {
    var latest: DocumentSnapshot = unsaved ?: saved
        private set
    private var acknowledged = saved
    private var baseVersion = version

    /** True until the server has the document. */
    var isNew = create != null
        private set

    private val writeLock = Mutex()
    private val draftLock = Mutex()
    private var timer: Job? = null
    private var writing = false
    private var paused = false
    private var discarded = false

    private val _status = MutableStateFlow<SaveStatus>(
        when {
            nothingToWrite -> SaveStatus.Empty
            latest == acknowledged -> SaveStatus.Saved
            else -> SaveStatus.Pending
        }
    )
    val status: StateFlow<SaveStatus> = _status.asStateFlow()

    private val nothingToWrite: Boolean get() = isNew && latest.isBlank()
    private val needsWrite: Boolean get() = latest != acknowledged && !nothingToWrite
    val hasUnsavedChanges: Boolean get() = writing || needsWrite

    fun edit(snapshot: DocumentSnapshot) {
        if (discarded || snapshot == latest) return
        latest = snapshot
        _status.value = if (nothingToWrite) SaveStatus.Empty else SaveStatus.Pending
        scope.launch { persistDraft() }
        timer?.cancel()
        timer = scope.launch {
            delay(debounceMillis)
            requestFlush()
        }
    }

    /** Saves without waiting for the debounce. Also used to retry after a failure. */
    fun requestFlush() {
        scope.launch { flush() }
    }

    suspend fun flush() = writeLock.withLock {
        while (!paused && !discarded && needsWrite) {
            val sending = latest
            writing = true
            _status.value = SaveStatus.Saving
            persistDraft()
            val result = if (isNew && create != null) create.invoke(sending) else write(sending)
            writing = false
            val version = result.getOrElse {
                _status.value = SaveStatus.Failed(it.message ?: "Could not save")
                persistDraft()
                return@withLock
            }
            isNew = false
            acknowledged = sending
            baseVersion = version
        }
        if (!needsWrite) {
            persistDraft()
            _status.value = if (nothingToWrite) SaveStatus.Empty else SaveStatus.Saved
        }
    }

    /** Takes a newer server copy, unless there is unsaved work to protect. */
    suspend fun refresh(saved: DocumentSnapshot, version: String) = writeLock.withLock {
        if (latest == acknowledged) {
            latest = saved
            acknowledged = saved
            baseVersion = version
            _status.value = SaveStatus.Saved
        }
    }

    /** Waits for a write in progress and blocks further ones, for deletion. */
    suspend fun pause() = writeLock.withLock { paused = true }

    fun resume() {
        paused = false
        requestFlush()
    }

    /** Call after the document is deleted. */
    suspend fun discard() {
        discarded = true
        timer?.cancel()
        draftLock.withLock { runCatching { drafts.delete(key) } }
    }

    private suspend fun persistDraft() = draftLock.withLock {
        if (discarded) return@withLock
        runCatching {
            if (hasUnsavedChanges) drafts.save(Draft(key, latest, baseVersion))
            else drafts.delete(key)
        }
    }
}
