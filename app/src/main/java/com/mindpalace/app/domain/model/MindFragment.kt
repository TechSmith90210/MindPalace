package com.mindpalace.app.domain.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.time.Instant

@Serializable
data class MindFragment(
    @SerialName("id")
    val id: String,

    @SerialName("user_id")
    val userId: String,

    @SerialName("title")
    var title: String,

    @SerialName("content")
    var content: String,

    @SerialName("created_at")
    val createdAt: String,

    @SerialName("last_opened_at")
    val lastOpenedAt: String,

    @SerialName("last_updated")
    val lastUpdatedAt: String
)

/** A fragment that has not been created on the server yet. */
fun newMindFragment(id: String, userId: String, title: String = "", content: String = ""): MindFragment {
    val now = Instant.now().toString()
    return MindFragment(
        id = id,
        userId = userId,
        title = title,
        content = content,
        createdAt = now,
        lastOpenedAt = now,
        lastUpdatedAt = now
    )
}
