package com.mindpalace.app.domain.repository

import android.content.Context
import com.mindpalace.app.domain.auth.SignUpOutcome
import com.mindpalace.app.domain.model.User

interface AuthRepository {
    suspend fun login(email: String, password: String): Result<User>
    suspend fun register(email: String, password: String): Result<SignUpOutcome>
    suspend fun resendConfirmation(email: String): Result<Unit>
    suspend fun signInWithGoogle(context: Context): Result<User>
    suspend fun getCurrentUser():User?
    suspend fun signOutUser(): Result<Unit>
}
