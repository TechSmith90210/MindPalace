package com.mindpalace.app.domain.repository

import android.content.Context
import com.mindpalace.app.domain.auth.AuthLink
import com.mindpalace.app.domain.auth.SignUpOutcome
import com.mindpalace.app.domain.model.User

interface AuthRepository {
    suspend fun login(email: String, password: String): Result<User>
    suspend fun register(email: String, password: String): Result<SignUpOutcome>
    suspend fun resendConfirmation(email: String): Result<Unit>
    /** Succeeds for an unknown address too, so that nobody learns who has an account. */
    suspend fun sendPasswordReset(email: String): Result<Unit>

    /** Signs in with a link from an email. */
    suspend fun openLink(link: AuthLink): Result<User>
    suspend fun changePassword(password: String): Result<User>

    fun signedInId(): String?

    /** The name that came with the account, such as from Google. Empty when there is none. */
    fun nameFromProvider(): String
    suspend fun signInWithGoogle(context: Context): Result<User>
    suspend fun getCurrentUser():User?
    suspend fun signOutUser(): Result<Unit>
}
