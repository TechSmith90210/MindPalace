package com.mindpalace.app.domain.auth

import java.net.URI

/** Links in emails come back to the app at these addresses. Supabase must allow both. */
const val CONFIRM_LINK = "com.mindpalace.app://auth/confirm"
const val RESET_LINK = "com.mindpalace.app://auth/reset"

/**
 * [code] signs in on the phone that asked for the email. A link that has [failed] has none, such as
 * an expired one, and neither has the link of a confirmation that was sent again.
 */
data class AuthLink(val resetsPassword: Boolean, val code: String?, val failed: Boolean = false) {
    /** The address is confirmed, but the person still has to sign in. */
    val onlyConfirms: Boolean get() = !resetsPassword && code == null && !failed
}

/** Null when [address] is not a link from one of the emails. */
fun authLink(address: String?): AuthLink? {
    if (address == null) return null
    val resetsPassword = when (address.substringBefore('?').substringBefore('#')) {
        CONFIRM_LINK -> false
        RESET_LINK -> true
        else -> return null
    }
    val query = runCatching { URI(address).rawQuery }.getOrNull().orEmpty()
    val code = query.split('&').firstOrNull { it.startsWith("code=") }?.substringAfter('=')
    val failed = "error=" in address || "error_code=" in address
    return AuthLink(resetsPassword, code?.takeIf { it.isNotBlank() }, failed)
}
