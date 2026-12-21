package com.mindpalace.app.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** What the server returns for a row it actually changed. */
@Serializable
data class WriteReceipt(
    @SerialName("id") val id: String,
    @SerialName("last_updated") val lastUpdated: String? = null
)
