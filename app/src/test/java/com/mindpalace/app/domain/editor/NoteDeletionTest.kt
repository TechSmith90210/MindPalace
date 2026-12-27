package com.mindpalace.app.domain.editor

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NoteDeletionTest {
    private val scope = CoroutineScope(Job() + Dispatchers.Unconfined)
    private val deleted = mutableListOf<String>()
    private var online = true
    private val notes = NoteDeletion(scope) {
        if (online) Result.success(Unit).also { _ -> deleted += it.documentId }
        else Result.failure(Exception("offline"))
    }

    private fun key(id: String) = DocumentKey("account", id)

    @After
    fun tearDown() = scope.cancel()

    @Test
    fun `a swiped note is hidden but not deleted yet`() {
        notes.request(key("a"))
        assertEquals(setOf("a"), notes.hidden.value)
        assertEquals(emptyList<String>(), deleted)
    }

    @Test
    fun `undo brings the note back and nothing is deleted`() = runBlocking {
        notes.request(key("a"))
        notes.undo()
        notes.commit()
        assertEquals(emptySet<String>(), notes.hidden.value)
        assertEquals(emptyList<String>(), deleted)
    }

    @Test
    fun `commit deletes once`() = runBlocking {
        notes.request(key("a"))
        notes.commit()
        notes.commit()
        notes.undo()
        assertEquals(listOf("a"), deleted)
        assertEquals(setOf("a"), notes.hidden.value)
    }

    @Test
    fun `a second swipe deletes the first note and can itself be undone`() = runBlocking {
        notes.request(key("a"))
        notes.request(key("b"))
        assertEquals(listOf("a"), deleted)
        notes.undo()
        notes.commit()
        assertEquals(listOf("a"), deleted)
        assertEquals(setOf("a"), notes.hidden.value)
    }

    @Test
    fun `a failed deletion lists the note again and is reported`() = runBlocking {
        online = false
        notes.request(key("a"))
        notes.commit()
        assertEquals(emptySet<String>(), notes.hidden.value)
        assertNull(notes.undoable.value)
        notes.failures.first()
    }
}
