package com.mindpalace.app.presentation.screens.auth.login

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.fillMaxWidth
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
import com.mindpalace.app.presentation.components.LocalMessages
import com.mindpalace.app.presentation.screens.auth.confirm.ConfirmEmailScreen
import com.mindpalace.app.presentation.screens.auth.emailProblem
import com.mindpalace.app.presentation.screens.auth.password.ForgotPasswordScreen
import com.mindpalace.app.presentation.screens.onboarding.ButtonLook
import com.mindpalace.app.presentation.screens.onboarding.EntranceButton
import com.mindpalace.app.presentation.screens.onboarding.EntranceField
import com.mindpalace.app.presentation.screens.onboarding.EntrancePage
import com.mindpalace.app.presentation.screens.onboarding.FieldKind
import com.mindpalace.app.presentation.screens.onboarding.PageTitle

private enum class LoginPage { SignIn, Forgot, Confirm }

@Composable
fun LoginScreen(
    onBack: () -> Unit,
    onNavigateToHome: () -> Unit,
    onNavigateToOnboarding: () -> Unit,
    viewModel: LoginViewModel
) {
    val state by viewModel.loginState.collectAsState()
    val messages = LocalMessages.current
    val context = LocalContext.current
    val focus = LocalFocusManager.current

    var email by rememberSaveable { mutableStateOf("") }
    // Not kept when Android closes the app, because that would write it down.
    var password by remember { mutableStateOf("") }
    var checked by rememberSaveable { mutableStateOf(false) }
    var forgot by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(state) {
        when (val current = state) {
            LoginState.Success -> onNavigateToHome()
            LoginState.OnBoard -> onNavigateToOnboarding()
            is LoginState.Error -> {
                messages.show(current.message, problem = true)
                viewModel.handled()
            }

            else -> Unit
        }
    }

    // Which of the two buttons is at work.
    var withGoogle by rememberSaveable { mutableStateOf(false) }

    fun signIn() {
        withGoogle = false
        checked = true
        if (emailProblem(email) != null || password.isEmpty()) return
        focus.clearFocus()
        viewModel.login(email, password)
    }

    val busy = state is LoginState.Loading || state is LoginState.Success ||
            state is LoginState.OnBoard
    val page = when {
        state is LoginState.ConfirmEmail -> LoginPage.Confirm
        forgot -> LoginPage.Forgot
        else -> LoginPage.SignIn
    }
    BackHandler(page == LoginPage.Confirm) { viewModel.handled() }

    Crossfade(page, label = "sign in") { shown ->
        when (shown) {
            LoginPage.Confirm -> ConfirmEmailScreen(
                email.trim(), onBack = viewModel::handled, onGoToLogin = viewModel::handled
            )

            LoginPage.Forgot -> ForgotPasswordScreen(email.trim(), onBack = { forgot = false })

            LoginPage.SignIn -> EntrancePage(onBack) {
                PageTitle("Welcome back", "Everything is where you left it.")
                EntranceButton(
                    "Continue with Google",
                    {
                        withGoogle = true
                        viewModel.loginWithGoogle(context)
                    },
                    busy = busy && withGoogle, enabled = !busy, icon = R.drawable.google_icon_logo
                )
                Text(
                    "or with your email",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 14.dp)
                )
                EntranceField(
                    email, { email = it }, "Email", FieldKind.Email,
                    problem = if (checked) emailProblem(email) else null
                )
                EntranceField(
                    password, { password = it }, "Password", FieldKind.Password,
                    problem = "Enter your password".takeIf { checked && password.isEmpty() },
                    onDone = ::signIn
                )
                EntranceButton(
                    "Sign in", ::signIn, ButtonLook.Card,
                    busy = busy && !withGoogle, enabled = !busy
                )
                EntranceButton(
                    "Forgot your password?", { forgot = true }, ButtonLook.Plain, enabled = !busy
                )
            }
        }
    }
}
