package com.mindpalace.app.presentation.screens.onboarding.splash

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mindpalace.app.core.SupabaseClient
import com.mindpalace.app.domain.auth.Destination
import com.mindpalace.app.domain.auth.destination
import com.mindpalace.app.domain.usecase.auth.GetCurrentUserUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.jan.supabase.auth.auth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject

enum class StartScreen { WELCOME, ONBOARDING, HOME }

@HiltViewModel
class SplashViewModel @Inject constructor(
    private val getCurrentUser: GetCurrentUserUseCase
) : ViewModel() {
    private val _start = MutableStateFlow<StartScreen?>(null)
    val start: StateFlow<StartScreen?> = _start

    init {
        viewModelScope.launch {
            SupabaseClient.client.auth.loadFromStorage()
            _start.value = if (SupabaseClient.client.auth.currentSessionOrNull() == null) {
                StartScreen.WELCOME
            } else {
                val user = withTimeoutOrNull(5_000) {
                    runCatching { getCurrentUser.invoke() }.getOrNull()
                }
                // If the profile cannot be read, such as offline, do not block the app.
                if (user?.destination() == Destination.ONBOARDING) StartScreen.ONBOARDING
                else StartScreen.HOME
            }
        }
    }
}
