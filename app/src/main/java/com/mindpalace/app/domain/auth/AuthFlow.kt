package com.mindpalace.app.domain.auth

import com.mindpalace.app.domain.model.User

sealed interface SignUpOutcome {
    data class SignedIn(val user: User) : SignUpOutcome
    data class ConfirmationPending(val email: String) : SignUpOutcome
}

enum class Destination { HOME, ONBOARDING }

/** The one rule for where a signed-in user goes, whichever way they signed in. */
fun User.destination(): Destination =
    if (onboardingCompleted) Destination.HOME else Destination.ONBOARDING

class EmailNotConfirmedException : Exception("Confirm your email address before signing in.")

class SignInCancelledException : Exception("Sign-in cancelled.")

/** Signing in worked, so this must not be reported as bad credentials. */
class ProfileUnavailableException(cause: Throwable) : Exception(
    "Signed in, but your profile could not be loaded. Check your connection and try again.",
    cause
)

/**
 * Turns a server error into a message for the screen. Raw messages are never shown, because
 * they include request details.
 */
fun authErrorMessage(raw: String?): String {
    val text = raw.orEmpty().lowercase()
    return when {
        "invalid_credentials" in text || "invalid login" in text -> "Wrong email or password."
        "user_already_exists" in text || "already registered" in text ->
            "An account with this email already exists."
        "same_password" in text || "different from the old" in text ->
            "That is already your password. Choose another one."
        "weak_password" in text || "password should be" in text ->
            "Choose a stronger password."
        "rate_limit" in text || "rate limit" in text ->
            "Too many attempts. Wait a minute and try again."
        "email_address_invalid" in text || "validate email" in text -> "Enter a valid email address."
        else -> "Something went wrong. Check your connection and try again."
    }
}
