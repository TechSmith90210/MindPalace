package com.mindpalace.app.domain.editor

import BlockJson
import MindFragmentJson
import com.mindpalace.app.domain.model.MindBlog
import com.mindpalace.app.domain.model.MindBlogWithUser
import kotlinx.serialization.json.Json
import java.util.UUID

private val json = Json { ignoreUnknownKeys = true }

fun decodeContent(content: String): Result<MindFragmentJson> =
    runCatching { json.decodeFromString<MindFragmentJson>(content) }

fun encodeContent(title: String, blocks: List<BlockJson>): String =
    json.encodeToString(MindFragmentJson.serializer(), MindFragmentJson(title, blocks))

private val htmlTag = Regex("<[^>]*>")

/** True when there is no text at all. Unreadable content is not blank. */
fun DocumentSnapshot.isBlank(): Boolean =
    title.isBlank() && description.isBlank() && decodeContent(content).fold(
        onSuccess = { document ->
            document.blocks.all {
                it.text.replace(htmlTag, "").replace("&nbsp;", " ").isBlank()
            }
        },
        onFailure = { false }
    )

fun blankSnapshot() = DocumentSnapshot(
    title = "",
    description = "",
    content = encodeContent("", listOf(BlockJson(UUID.randomUUID().toString(), "")))
)

fun MindBlogWithUser.toSnapshot() =
    DocumentSnapshot(title = title, description = description, content = content)

fun MindBlogWithUser.withEdits(snapshot: DocumentSnapshot) = MindBlog(
    id = id,
    authorId = authorId,
    title = snapshot.title,
    description = snapshot.description,
    content = snapshot.content,
    publishDate = publishDate,
    lastUpdated = lastUpdated,
    published = published
)
