package com.mindpalace.app.domain.editor

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Deletes notes with time to undo. A note is only hidden until [commit], so closing the app
 * before then keeps it. One note at a time can be undone.
 *
 * [scope] must be single threaded and outlive the screen.
 */
class NoteDeletion(
    private val scope: CoroutineScope,
    private val delete: suspend (DocumentKey) -> Result<Unit>
) {
    private val lock = Mutex()

    private val _undoable = MutableStateFlow<DocumentKey?>(null)
    val undoable: StateFlow<DocumentKey?> = _undoable.asStateFlow()

    /** Ids that lists leave out: deleted, or about to be. */
    private val _hidden = MutableStateFlow<Set<String>>(emptySet())
    val hidden: StateFlow<Set<String>> = _hidden.asStateFlow()

    /** One value for each note that could not be deleted, and is listed again. */
    private val _failures = Channel<Unit>(Channel.BUFFERED)
    val failures: Flow<Unit> = _failures.receiveAsFlow()

    fun request(key: DocumentKey) {
        if (key.documentId in _hidden.value) return
        val previous = _undoable.value
        _hidden.value += key.documentId
        _undoable.value = key
        if (previous != null) scope.launch { lock.withLock { remove(previous) } }
    }

    fun undo() {
        val key = _undoable.value ?: return
        _undoable.value = null
        _hidden.value -= key.documentId
    }

    /** Deletes the note that could still be undone. Call before loading a list of notes. */
    suspend fun commit() {
        // In the outer scope, so that leaving the screen does not stop the request.
        scope.async {
            lock.withLock {
                val key = _undoable.value ?: return@withLock
                _undoable.value = null
                remove(key)
            }
        }.await()
    }

    private suspend fun remove(key: DocumentKey) {
        if (delete(key).isFailure) {
            _hidden.value -= key.documentId
            _failures.send(Unit)
        }
    }
}
