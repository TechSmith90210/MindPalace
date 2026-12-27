package com.mindpalace.app.presentation.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mindpalace.app.domain.model.PublicProfile
import com.mindpalace.app.domain.model.toPublicProfile
import com.mindpalace.app.domain.usecase.auth.GetCurrentUserUseCase
import com.mindpalace.app.domain.usecase.auth.SignOutUserUseCase
import com.mindpalace.app.presentation.screens.profile.ProfileAction
import com.mindpalace.app.presentation.screens.profile.toProfileAction
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface Account {
    data object Loading : Account
    data object Failed : Account
    data class Known(val profile: PublicProfile, val email: String?) : Account
}

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val getCurrentUserUseCase: GetCurrentUserUseCase,
    private val signOutUserUseCase: SignOutUserUseCase
) : ViewModel() {
    private val _action = MutableStateFlow<ProfileAction>(ProfileAction.Idle)
    val action: StateFlow<ProfileAction> = _action

    private val _account = MutableStateFlow<Account>(Account.Loading)
    val account: StateFlow<Account> = _account

    /** The page rises into place only the first time. */
    var hasOpened = false

    fun load() {
        viewModelScope.launch {
            try {
                val user = getCurrentUserUseCase.invoke() ?: error("No signed-in user")
                _account.value = Account.Known(user.toPublicProfile(), user.email)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // What was known before is still right to show.
                if (_account.value !is Account.Known) _account.value = Account.Failed
            }
        }
    }

    fun signOut() {
        if (_action.value == ProfileAction.Working) return
        viewModelScope.launch {
            _action.value = ProfileAction.Working
            _action.value = signOutUserUseCase.execute().toProfileAction(
                ProfileAction.SignedOut, "Could not sign out. Check your connection."
            )
        }
    }

    fun actionHandled() {
        _action.value = ProfileAction.Idle
    }
}
