package com.mindpalace.app.presentation.screens.auth.password

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalFocusManager
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mindpalace.app.domain.auth.Destination
import com.mindpalace.app.domain.auth.SHORTEST_PASSWORD
import com.mindpalace.app.domain.auth.destination
import com.mindpalace.app.domain.usecase.auth.ChangePasswordUseCase
import com.mindpalace.app.presentation.components.LocalMessages
import com.mindpalace.app.presentation.screens.auth.newPasswordProblem
import com.mindpalace.app.presentation.screens.onboarding.EntranceButton
import com.mindpalace.app.presentation.screens.onboarding.EntranceField
import com.mindpalace.app.presentation.screens.onboarding.EntrancePage
import com.mindpalace.app.presentation.screens.onboarding.FieldKind
import com.mindpalace.app.presentation.screens.onboarding.PageTitle
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class NewPasswordViewModel @Inject constructor(
    private val changePassword: ChangePasswordUseCase
) : ViewModel() {
    private val _saving = MutableStateFlow(false)
    val saving: StateFlow<Boolean> = _saving.asStateFlow()

    private val _results = Channel<Result<Destination>>(Channel.CONFLATED)
    val results: Flow<Result<Destination>> = _results.receiveAsFlow()

    fun save(password: String) {
        if (_saving.value) return
        _saving.value = true
        viewModelScope.launch {
            val result = changePassword(password).map { it.destination() }
            // It stays busy on the way out.
            if (result.isFailure) _saving.value = false
            _results.send(result)
        }
    }
}

/** Opened by the link from [ForgotPasswordScreen], which has signed the person in. */
@Composable
fun NewPasswordScreen(
    onDone: (Destination) -> Unit,
    viewModel: NewPasswordViewModel = hiltViewModel()
) {
    var password by remember { mutableStateOf("") }
    var checked by rememberSaveable { mutableStateOf(false) }
    val saving by viewModel.saving.collectAsState()
    val messages = LocalMessages.current
    val focus = LocalFocusManager.current

    LaunchedEffect(viewModel) {
        viewModel.results.collect { result ->
            result.fold(
                {
                    messages.show("Password changed")
                    onDone(it)
                },
                { messages.show(it.message.orEmpty(), problem = true) }
            )
        }
    }
    fun save() {
        checked = true
        if (newPasswordProblem(password) != null) return
        focus.clearFocus()
        viewModel.save(password)
    }

    EntrancePage {
        PageTitle("Choose a new password", "Use this one from now on.")
        EntranceField(
            password, { password = it },
            "New password, $SHORTEST_PASSWORD characters or more", FieldKind.NewPassword,
            problem = if (checked) newPasswordProblem(password) else null, onDone = ::save
        )
        EntranceButton("Save and go in", ::save, busy = saving)
    }
}
