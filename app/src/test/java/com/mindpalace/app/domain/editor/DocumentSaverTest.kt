package com.mindpalace.app.domain.editor

import BlockJson
import com.mindpalace.app.domain.model.MindBlogWithUser
import com.mindpalace.app.domain.model.UserInfo
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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

    override suspend fun newDrafts() = saved.values.filter { it.isNew }
}

/** Each write waits until the test answers it. */
private class FakeServer {
    val sent = mutableListOf<DocumentSnapshot>()
    val bases = mutableListOf<String>()
    private val replies = mutableListOf<CompletableDeferred<Result<String>>>()

    suspend fun create(snapshot: DocumentSnapshot) = write(snapshot, "")

    suspend fun write(snapshot: DocumentSnapshot, baseVersion: String): Result<String> {
        sent += snapshot
        bases += baseVersion
        val reply = CompletableDeferred<Result<String>>()
        replies += reply
        return reply.await()
    }

    fun accept(version: String) = replies.last().complete(Result.success(version))
    fun changed(current: DocumentSnapshot, version: String) =
        replies.last().complete(Result.failure(DocumentChangedException(current, version)))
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
    fun retryAfterAChangeElsewhereAsksInsteadOfOverwriting() {
        val saver = saver()
        saver.edit(titled("mine"))
        saver.requestFlush()
        server.reject()
        saver.requestFlush()
        server.changed(titled("theirs"), "v2")

        assertEquals(SaveStatus.Conflict("v2"), saver.status.value)
        assertEquals(listOf("v1", "v1"), server.bases)
        assertEquals(titled("mine"), drafts.saved[key]?.snapshot)
        assertEquals("v1", drafts.saved[key]?.baseVersion)

        saver.keepMine()
        assertEquals("v2", server.bases.last())
        server.accept("v3")
        assertEquals(SaveStatus.Saved, saver.status.value)
        assertNull(drafts.saved[key])
    }

    @Test
    fun usingTheSavedVersionDropsTheDraftAndWritesNothing() = runBlocking {
        val saver = saver()
        saver.edit(titled("mine"))
        saver.requestFlush()
        server.changed(titled("theirs"), "v2")

        saver.dropEdits()
        saver.refresh(titled("theirs"), "v2")
        saver.flush()
        assertEquals(titled("theirs"), saver.latest)
        assertNull(drafts.saved[key])
        assertEquals(1, server.sent.size)
    }

    @Test
    fun ownWriteWhoseReplyWasLostIsNotAConflict() {
        val saver = saver()
        saver.edit(titled("one"))
        saver.requestFlush()
        server.reject()
        saver.edit(titled("two"))
        saver.requestFlush()
        server.changed(titled("one"), "v2")

        assertEquals(titled("two"), server.sent.last())
        assertEquals("v2", server.bases.last())
        server.accept("v3")
        assertEquals(SaveStatus.Saved, saver.status.value)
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

    @Test
    fun `editing a blog does not change whether it is published`() {
        val draft = MindBlogWithUser(
            id = "id", authorId = "author", title = "", description = "",
            content = "", publishDate = "p", lastUpdated = "u",
            user = UserInfo("name", "avatar"), published = false
        )
        assertFalse(draft.withEdits(original).published)
        assertTrue(draft.copy(published = true).withEdits(original).published)
        // An omitted value would be stored as published.
        assertTrue(Json.encodeToString(draft.withEdits(original)).contains("\"published\":false"))
    }

    private val creations = FakeServer()
    private val blank = blankSnapshot()

    private fun newSaver(unsaved: DocumentSnapshot? = null) = DocumentSaver(
        key, scope, drafts, blank, NEW_FRAGMENT, unsaved, debounceMillis = 60_000,
        write = server::write, create = creations::create
    )

    @Test
    fun newDocumentLeftBlankIsNeverSaved() {
        val saver = newSaver()
        saver.requestFlush()
        saver.edit(blank.copy(title = "  "))
        saver.edit(blank.copy(content = encodeContent("", listOf(BlockJson("b", "<p>&nbsp;</p>")))))
        saver.requestFlush()

        assertTrue(creations.sent.isEmpty() && server.sent.isEmpty())
        assertTrue(drafts.saved.isEmpty())
        assertEquals(SaveStatus.Empty, saver.status.value)
    }

    @Test
    fun firstTextCreatesTheDocumentAndLaterEditsUpdateIt() {
        val saver = newSaver()
        saver.edit(blank.copy(title = "one"))
        saver.requestFlush()
        // Typed while the document is still being created: it must not be created twice.
        saver.edit(blank.copy(title = "two"))
        saver.requestFlush()
        assertEquals(1, creations.sent.size)
        assertTrue(server.sent.isEmpty())

        creations.accept("v1")
        assertFalse(saver.isNew)
        assertEquals(listOf(blank.copy(title = "two")), server.sent)
        assertEquals("v1", drafts.saved[key]?.baseVersion)
        server.accept("v2")
        assertEquals(1, creations.sent.size)
        assertEquals(SaveStatus.Saved, saver.status.value)
    }

    @Test
    fun failedCreateKeepsANewDraftAndIsRetriedAsACreate() {
        val saver = newSaver()
        saver.edit(blank.copy(title = "one"))
        saver.requestFlush()
        creations.reject()
        assertTrue(saver.status.value is SaveStatus.Failed)
        assertTrue(drafts.saved.getValue(key).isNew)

        saver.requestFlush()
        assertEquals(2, creations.sent.size)
        assertTrue(server.sent.isEmpty())
        creations.accept("v1")
        assertNull(drafts.saved[key])
    }

    @Test
    fun textErasedBeforeCreationLeavesNothingBehind() {
        val saver = newSaver()
        saver.edit(blank.copy(title = "one"))
        assertTrue(drafts.saved.containsKey(key))
        saver.edit(blank.copy(title = ""))
        saver.requestFlush()
        assertTrue(drafts.saved.isEmpty() && creations.sent.isEmpty())
    }

    @Test
    fun clearingAnExistingDocumentIsStillSaved() {
        val saver = saver()
        saver.edit(blank)
        saver.requestFlush()
        assertEquals(listOf(blank), server.sent)
    }

    @Test
    fun textInAnyFieldIsNotBlank() {
        assertTrue(blank.isBlank())
        assertFalse(blank.copy(title = "a").isBlank())
        assertFalse(blank.copy(description = "a").isBlank())
        assertFalse(
            blank.copy(content = encodeContent("", listOf(BlockJson("b", "<p>a</p>")))).isBlank()
        )
        assertFalse(blank.copy(content = "unreadable").isBlank())
    }

    @Test
    fun strandedNewDraftsAreSentAndKeptWhenThatFails() = runBlocking {
        fun draft(id: String, version: String) =
            Draft(DocumentKey("account", id), titled(id), version).also { drafts.saved[it.key] = it }

        val sent = draft("sent", NEW_FRAGMENT)
        val offline = draft("offline", NEW_BLOG)
        val open = draft("open", NEW_FRAGMENT)
        val existing = draft("existing", "v1")
        val tried = mutableListOf<Draft>()

        drafts.sendNewDrafts({ it == open.key }) {
            tried += it
            if (it == sent) Result.success("v1") else Result.failure(Exception("offline"))
        }

        assertEquals(listOf(sent, offline), tried)
        assertEquals(setOf(offline.key, open.key, existing.key), drafts.saved.keys)
    }
}
