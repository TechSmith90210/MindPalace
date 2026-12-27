package com.mindpalace.app.domain.editor

import BlockJson
import MindFragmentJson
import com.mindpalace.app.domain.model.MindBlog
import com.mindpalace.app.domain.model.MindBlogWithUser
import com.mohamedrejeb.ksoup.entities.KsoupEntities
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

private val lineEnd = Regex("<br\\s*/?>|</(p|div|li|h[1-6]|blockquote|pre)>", RegexOption.IGNORE_CASE)
private val whitespace = Regex("\\s+")

/** The first words of a document as plain text, for lists. Empty when there are none to show. */
fun contentPreview(content: String, maxLength: Int = 200): String {
    val blocks = decodeContent(content).getOrNull()?.blocks ?: return ""
    val text = blocks.joinToString(" ") { it.text.replace(lineEnd, " ").replace(htmlTag, "") }
    return KsoupEntities.decodeHtml(text)
        .replace('\u00A0', ' ')
        .replace(whitespace, " ")
        .trim()
        .take(maxLength)
}

fun blankSnapshot() = textSnapshot("")

/** A document without a title that holds [text], which is plain text. */
fun textSnapshot(text: String): DocumentSnapshot {
    val html = text.trim()
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\n", "<br>")
    return DocumentSnapshot(
        title = "",
        description = "",
        content = encodeContent("", listOf(BlockJson(UUID.randomUUID().toString(), html)))
    )
}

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
