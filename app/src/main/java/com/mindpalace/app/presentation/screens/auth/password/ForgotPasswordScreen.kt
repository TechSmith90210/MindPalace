package com.mindpalace.app.presentation.screens.auth.password

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalFocusManager
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mindpalace.app.domain.usecase.auth.SendPasswordResetUseCase
import com.mindpalace.app.presentation.components.LocalMessages
import com.mindpalace.app.presentation.screens.auth.confirm.CheckEmailPage
import com.mindpalace.app.presentation.screens.auth.confirm.EmailSending
import com.mindpalace.app.presentation.screens.auth.emailProblem
import com.mindpalace.app.presentation.screens.onboarding.EntranceButton
import com.mindpalace.app.presentation.screens.onboarding.EntranceField
import com.mindpalace.app.presentation.screens.onboarding.EntrancePage
import com.mindpalace.app.presentation.screens.onboarding.FieldKind
import com.mindpalace.app.presentation.screens.onboarding.PageTitle
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class ForgotPasswordViewModel @Inject constructor(
    sendPasswordReset: SendPasswordResetUseCase
) : ViewModel() {
    val sending = EmailSending(viewModelScope) { sendPasswordReset(it) }
}

/** The link in the email opens [NewPasswordScreen]. */
@Composable
fun ForgotPasswordScreen(
    typedEmail: String,
    onBack: () -> Unit,
    viewModel: ForgotPasswordViewModel = hiltViewModel()
) {
    var email by rememberSaveable { mutableStateOf(typedEmail) }
    var checked by rememberSaveable { mutableStateOf(false) }
    var sent by rememberSaveable { mutableStateOf(false) }
    val state by viewModel.sending.state.collectAsState()
    val messages = LocalMessages.current
    val focus = LocalFocusManager.current

    LaunchedEffect(viewModel) {
        viewModel.sending.results.collect { result ->
            result.fold(
                { if (sent) messages.show("Email sent") else sent = true },
                { messages.show(it.message.orEmpty(), problem = true) }
            )
        }
    }
    fun send() {
        checked = true
        if (emailProblem(email) != null) return
        focus.clearFocus()
        viewModel.sending.send(email.trim())
    }

    val back = { if (sent) sent = false else onBack() }
    BackHandler(onBack = back)
    Crossfade(sent, label = "forgot password") { isSent ->
        if (isSent) {
            CheckEmailPage(
                "If ${email.trim()} has an account, a link is on its way. " +
                        "Tap it on this phone to choose a new password.",
                email.trim(), viewModel.sending, back
            )
            return@Crossfade
        }
        EntrancePage(back) {
            PageTitle("Forgot your password?", "We’ll email you a link to choose a new one.")
            EntranceField(
                email, { email = it }, "Email", FieldKind.Email,
                problem = if (checked) emailProblem(email) else null, onDone = ::send
            )
            EntranceButton(
                if (state.secondsUntilNext > 0) "Send again in ${state.secondsUntilNext}s"
                else "Send the link",
                ::send, enabled = state.secondsUntilNext == 0, busy = state.sending
            )
        }
    }
}
