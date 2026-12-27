package com.mindpalace.app.presentation.screens.auth

import android.util.Patterns
import com.mindpalace.app.domain.auth.SHORTEST_PASSWORD

/** What is wrong with an email address as typed, or null. */
fun emailProblem(email: String): String? = when {
    email.isBlank() -> "Enter your email"
    !Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches() -> "This isn’t a full email address"
    else -> null
}

fun newPasswordProblem(password: String): String? =
    "Use at least $SHORTEST_PASSWORD characters".takeIf { password.length < SHORTEST_PASSWORD }
