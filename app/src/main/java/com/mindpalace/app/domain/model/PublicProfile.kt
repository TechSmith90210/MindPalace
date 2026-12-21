package com.mindpalace.app.domain.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** The profile fields anyone may see, served by the `public_profiles` view. */
@Serializable
data class PublicProfile(
    @SerialName("id")
    val id: String,

    @SerialName("display_name")
    val displayName: String,

    @SerialName("avatar_id")
    val avatarId: String,

    @SerialName("bio")
    val bio: String?
)

fun User.toPublicProfile() = PublicProfile(id, displayName, avatarId, bio)
