package com.mindpalace.app.presentation.screens.auth.signUp

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mindpalace.app.R
import com.mindpalace.app.domain.auth.SHORTEST_PASSWORD
import com.mindpalace.app.presentation.components.LocalMessages
import com.mindpalace.app.presentation.screens.auth.confirm.ConfirmEmailScreen
import com.mindpalace.app.presentation.screens.auth.emailProblem
import com.mindpalace.app.presentation.screens.auth.newPasswordProblem
import com.mindpalace.app.presentation.screens.onboarding.ButtonLook
import com.mindpalace.app.presentation.screens.onboarding.EntranceButton
import com.mindpalace.app.presentation.screens.onboarding.EntranceField
import com.mindpalace.app.presentation.screens.onboarding.EntrancePage
import com.mindpalace.app.presentation.screens.onboarding.FieldKind
import com.mindpalace.app.presentation.screens.onboarding.PageTitle

@Composable
fun SignUpScreen(
    onBack: () -> Unit,
    onNavigateToHome: () -> Unit,
    onNavigateToOnboarding: () -> Unit,
    onNavigateToLogin: () -> Unit,
    viewModel: SignupViewModel
) {
    val state by viewModel.signupState.collectAsState()
    val messages = LocalMessages.current
    val context = LocalContext.current
    val focus = LocalFocusManager.current

    var withEmail by rememberSaveable { mutableStateOf(false) }
    var email by rememberSaveable { mutableStateOf("") }
    // Not kept when Android closes the app, because that would write it down.
    var password by remember { mutableStateOf("") }
    var checked by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(state) {
        when (val current = state) {
            SignupState.Success -> onNavigateToHome()
            SignupState.OnBoard -> onNavigateToOnboarding()
            is SignupState.Error -> {
                messages.show(current.message, problem = true)
                viewModel.handled()
            }

            else -> Unit
        }
    }

    fun create() {
        checked = true
        if (emailProblem(email) != null || newPasswordProblem(password) != null) return
        focus.clearFocus()
        viewModel.signUp(email, password)
    }

    val busy = state is SignupState.Loading || state is SignupState.Success ||
            state is SignupState.OnBoard
    val sentTo = (state as? SignupState.ConfirmEmail)?.email
    BackHandler(sentTo != null) { viewModel.handled() }
    BackHandler(sentTo == null && withEmail && !busy) { withEmail = false }

    Crossfade(sentTo, label = "sign up") { address ->
        if (address != null) {
            ConfirmEmailScreen(address, onBack = viewModel::handled, onGoToLogin = onNavigateToLogin)
            return@Crossfade
        }
        EntrancePage(onBack = { if (withEmail) withEmail = false else onBack() }) {
            PageTitle("Make it yours", "So your thoughts are safe if you lose your phone.")
            if (withEmail) {
                EntranceField(
                    email, { email = it }, "Email", FieldKind.Email,
                    problem = if (checked) emailProblem(email) else null
                )
                EntranceField(
                    password, { password = it },
                    "Password, $SHORTEST_PASSWORD characters or more", FieldKind.NewPassword,
                    problem = if (checked) newPasswordProblem(password) else null,
                    onDone = ::create
                )
                EntranceButton("Create account", ::create, busy = busy)
                EntranceButton(
                    "Use Google instead", { withEmail = false }, ButtonLook.Plain, enabled = !busy
                )
            } else {
                EntranceButton(
                    "Continue with Google", { viewModel.signInWithGoogle(context) },
                    busy = busy, icon = R.drawable.google_icon_logo
                )
                Spacer(Modifier.height(12.dp))
                EntranceButton(
                    "Use my email", { withEmail = true }, ButtonLook.Card, enabled = !busy
                )
                Text(
                    "Your fragments are private. Only you can read them.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 18.dp)
                )
            }
        }
    }
}
