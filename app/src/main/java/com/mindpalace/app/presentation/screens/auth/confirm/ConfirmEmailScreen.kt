package com.mindpalace.app.presentation.screens.auth.confirm

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.mindpalace.app.presentation.components.LocalMessages
import com.mindpalace.app.presentation.screens.onboarding.ButtonLook
import com.mindpalace.app.presentation.screens.onboarding.EntranceButton
import com.mindpalace.app.presentation.screens.onboarding.EntrancePage
import com.mindpalace.app.presentation.screens.onboarding.PageTitle

/** After signing up. An address that has an account already gets no email, so it says that too. */
@Composable
fun ConfirmEmailScreen(
    email: String,
    onBack: () -> Unit,
    onGoToLogin: () -> Unit,
    viewModel: ConfirmEmailViewModel = hiltViewModel()
) {
    val messages = LocalMessages.current
    LaunchedEffect(viewModel) {
        viewModel.sending.results.collect { result ->
            result.fold(
                { messages.show("Email sent") },
                { messages.show(it.message.orEmpty(), problem = true) }
            )
        }
    }
    CheckEmailPage(
        "We sent a link to $email. Tap it on this phone, and you’re in.",
        email, viewModel.sending, onBack
    ) {
        EntranceButton("I already have an account", onGoToLogin, ButtonLook.Plain)
    }
}

@Composable
fun CheckEmailPage(
    text: String,
    email: String,
    sending: EmailSending,
    onBack: () -> Unit,
    more: @Composable () -> Unit = {}
) {
    val state by sending.state.collectAsState()
    val context = LocalContext.current
    val messages = LocalMessages.current
    EntrancePage(onBack) {
        PageTitle("Check your email", text)
        EntranceButton("Open my email", {
            if (!context.openEmailApp()) {
                messages.show("This phone has no email app. Look in your browser.", problem = true)
            }
        })
        Spacer(Modifier.height(12.dp))
        EntranceButton(
            if (state.secondsUntilNext > 0) "Send it again in ${state.secondsUntilNext}s"
            else "Send it again",
            { sending.send(email) },
            ButtonLook.Card,
            enabled = state.secondsUntilNext == 0,
            busy = state.sending
        )
        more()
    }
}

private fun Context.openEmailApp(): Boolean = try {
    startActivity(
        Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_EMAIL)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    )
    true
} catch (_: ActivityNotFoundException) {
    false
}
