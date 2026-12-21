package com.mindpalace.app.domain.editor

import BlockJson
import MindFragmentJson
import com.mindpalace.app.domain.model.MindBlog
import com.mindpalace.app.domain.model.MindBlogWithUser
import kotlinx.serialization.json.Json

private val json = Json { ignoreUnknownKeys = true }

fun decodeContent(content: String): Result<MindFragmentJson> =
    runCatching { json.decodeFromString<MindFragmentJson>(content) }

fun encodeContent(title: String, blocks: List<BlockJson>): String =
    json.encodeToString(MindFragmentJson.serializer(), MindFragmentJson(title, blocks))

fun MindBlogWithUser.toSnapshot() =
    DocumentSnapshot(title = title, description = description, content = content)

fun MindBlogWithUser.withEdits(snapshot: DocumentSnapshot) = MindBlog(
    id = id,
    authorId = authorId,
    title = snapshot.title,
    description = snapshot.description,
    content = snapshot.content,
    publishDate = publishDate,
    lastUpdated = lastUpdated
)
