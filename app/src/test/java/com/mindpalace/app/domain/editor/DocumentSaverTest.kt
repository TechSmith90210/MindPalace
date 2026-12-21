package com.mindpalace.app.domain.editor

import com.mindpalace.app.domain.model.MindBlogWithUser
import com.mindpalace.app.domain.model.UserInfo
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private class MemoryDrafts : DraftStore {
    val saved = mutableMapOf<DocumentKey, Draft>()
    override suspend fun load(key: DocumentKey) = saved[key]
    override suspend fun save(draft: Draft) {
        saved[draft.key] = draft
    }

    override suspend fun delete(key: DocumentKey) {
        saved.remove(key)
    }
}

/** Each write waits until the test answers it. */
private class FakeServer {
    val sent = mutableListOf<DocumentSnapshot>()
    private val replies = mutableListOf<CompletableDeferred<Result<String>>>()

    suspend fun write(snapshot: DocumentSnapshot): Result<String> {
        sent += snapshot
        val reply = CompletableDeferred<Result<String>>()
        replies += reply
        return reply.await()
    }

    fun accept(version: String) = replies.last().complete(Result.success(version))
    fun reject() = replies.last().complete(Result.failure(Exception("offline")))
}

class DocumentSaverTest {
    private val key = DocumentKey("account", "doc")
    private val original = DocumentSnapshot("title", "description", "content")
    private val scope = CoroutineScope(Job() + Dispatchers.Unconfined)
    private val drafts = MemoryDrafts()
    private val server = FakeServer()

    private fun saver(unsaved: DocumentSnapshot? = null) = DocumentSaver(
        key, scope, drafts, original, "v1", unsaved, debounceMillis = 60_000, server::write
    )

    private fun titled(title: String) = original.copy(title = title)

    @After
    fun tearDown() = scope.cancel()

    @Test
    fun editDuringSaveStaysPendingAndIsSentNext() {
        val saver = saver()
        saver.edit(titled("one"))
        saver.requestFlush()
        saver.edit(titled("two"))
        saver.requestFlush()
        assertEquals(listOf(titled("one")), server.sent)

        server.accept("v2")
        assertEquals(listOf(titled("one"), titled("two")), server.sent)
        assertTrue(saver.hasUnsavedChanges)
        assertEquals("v2", drafts.saved[key]?.baseVersion)

        server.accept("v3")
        assertEquals(SaveStatus.Saved, saver.status.value)
        assertNull(drafts.saved[key])
    }

    @Test
    fun failedSaveKeepsDraftUntilRetrySucceeds() {
        val saver = saver()
        saver.edit(titled("one"))
        saver.requestFlush()
        server.reject()
        assertTrue(saver.status.value is SaveStatus.Failed)
        assertEquals(titled("one"), drafts.saved[key]?.snapshot)

        saver.requestFlush()
        server.accept("v2")
        assertEquals(SaveStatus.Saved, saver.status.value)
        assertNull(drafts.saved[key])
    }

    @Test
    fun editIsDraftedBeforeAnyWrite() {
        saver().edit(titled("one"))
        assertEquals(titled("one"), drafts.saved[key]?.snapshot)
        assertTrue(server.sent.isEmpty())
    }

    @Test
    fun openingWithoutEditsWritesNothing() {
        saver().requestFlush()
        assertTrue(server.sent.isEmpty())
    }

    @Test
    fun draftIsRestoredOnlyWhenServerIsUnchanged() {
        val draft = Draft(key, titled("local"), "v1")
        assertEquals(DraftDecision.Restore(draft), reconcileDraft(original, "v1", draft))
        assertEquals(DraftDecision.Conflict(draft), reconcileDraft(titled("remote"), "v2", draft))
        assertEquals(DraftDecision.UseServer, reconcileDraft(titled("local"), "v2", draft))
        assertEquals(DraftDecision.UseServer, reconcileDraft(original, "v1", null))
    }

    @Test
    fun blogEditsKeepTitleAndDescriptionApart() {
        val blog = MindBlogWithUser(
            id = "id", authorId = "author", title = "old", description = "old",
            content = "old", publishDate = "p", lastUpdated = "u",
            user = UserInfo("name", "avatar")
        ).withEdits(DocumentSnapshot("The title", "The description", "body"))

        assertEquals("The title", blog.title)
        assertEquals("The description", blog.description)
        assertEquals("body", blog.content)
        assertEquals("author", blog.authorId)
    }
}
