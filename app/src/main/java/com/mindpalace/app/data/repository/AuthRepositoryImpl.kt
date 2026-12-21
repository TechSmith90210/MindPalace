package com.mindpalace.app.data.repository

import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.mindpalace.app.BuildConfig
import com.mindpalace.app.core.SupabaseClient
import com.mindpalace.app.domain.auth.EmailNotConfirmedException
import com.mindpalace.app.domain.auth.ProfileUnavailableException
import com.mindpalace.app.domain.auth.SignInCancelledException
import com.mindpalace.app.domain.auth.SignUpOutcome
import com.mindpalace.app.domain.auth.authErrorMessage
import com.mindpalace.app.domain.model.User
import com.mindpalace.app.domain.repository.AuthRepository
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.OtpType
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.Google
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.providers.builtin.IDToken
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.CancellationException
import java.security.MessageDigest
import java.util.UUID

class AuthRepositoryImpl(supabaseCli: SupabaseClient) : AuthRepository {

    private val auth: Auth = supabaseCli.client.auth
    private val supcli = supabaseCli.client

    override suspend fun login(email: String, password: String): Result<User> {
        try {
            auth.signInWith(provider = Email) {
                this.email = email
                this.password = password
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val unconfirmed = e.message.orEmpty().contains("email_not_confirmed", true) ||
                    e.message.orEmpty().contains("email not confirmed", true)
            return Result.failure(
                if (unconfirmed) EmailNotConfirmedException()
                else Exception(authErrorMessage(e.message), e)
            )
        }
        return signedInProfile()
    }

    override suspend fun register(email: String, password: String): Result<SignUpOutcome> {
        try {
            auth.signUpWith(provider = Email) {
                this.email = email
                this.password = password
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return Result.failure(Exception(authErrorMessage(e.message), e))
        }
        // No session means the address has to be confirmed first.
        if (auth.currentSessionOrNull() == null) {
            return Result.success(SignUpOutcome.ConfirmationPending(email))
        }
        return signedInProfile().map { SignUpOutcome.SignedIn(it) }
    }

    override suspend fun resendConfirmation(email: String): Result<Unit> {
        return try {
            auth.resendEmail(OtpType.Email.SIGNUP, email)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(Exception(authErrorMessage(e.message), e))
        }
    }

    override suspend fun signInWithGoogle(context: Context): Result<User> {
        try {
            val rawNonce = UUID.randomUUID().toString()
            val hashedNonce = MessageDigest.getInstance("SHA-256")
                .digest(rawNonce.toByteArray())
                .joinToString("") { "%02x".format(it) }

            val googleIdOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(false)
                .setServerClientId(BuildConfig.GOOGLE_CLIENT_ID)
                .setNonce(hashedNonce)
                .build()

            val request = GetCredentialRequest.Builder()
                .addCredentialOption(credentialOption = googleIdOption)
                .build()

            val result = CredentialManager.create(context)
                .getCredential(request = request, context = context)

            val idToken = GoogleIdTokenCredential.createFrom(result.credential.data).idToken

            auth.signInWith(IDToken) {
                this.idToken = idToken
                provider = Google
                nonce = rawNonce
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: GetCredentialCancellationException) {
            return Result.failure(SignInCancelledException())
        } catch (e: NoCredentialException) {
            return Result.failure(Exception("No Google account is available on this device."))
        } catch (e: Exception) {
            return Result.failure(Exception("Google sign-in failed. Please try again.", e))
        }
        return signedInProfile()
    }

    private suspend fun signedInProfile(): Result<User> {
        return try {
            Result.success(ensureProfile() ?: error("No signed-in user"))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(ProfileUnavailableException(e))
        }
    }

    private suspend fun findProfile(id: String): User? =
        supcli.from("users").select {
            filter { User::id eq id }
        }.decodeSingleOrNull<User>()

    /**
     * The database creates profiles for new accounts. This covers an account without one, and
     * never overwrites an existing profile.
     */
    private suspend fun ensureProfile(): User? {
        val account = auth.currentUserOrNull() ?: return null
        findProfile(account.id)?.let { return it }

        val profile = User(
            id = account.id,
            email = account.email.orEmpty(),
            createdAt = account.createdAt.toString(),
            lastSignedIn = account.lastSignInAt.toString(),
            avatarId = "",
            displayName = "",
            bio = ""
        )
        return try {
            supcli.from("users").insert(profile) { select() }.decodeSingle<User>()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            findProfile(account.id) ?: throw e
        }
    }

    override suspend fun getCurrentUser(): User? = ensureProfile()

    override suspend fun signOutUser(): Result<Unit> {
        return try {
            auth.signOut()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
