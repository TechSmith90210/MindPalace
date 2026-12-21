package com.mindpalace.app.presentation.screens.auth.confirm

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel

@Composable
fun ConfirmEmailScreen(
    email: String,
    onGoToLogin: () -> Unit,
    viewModel: ConfirmEmailViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier.systemBarsPadding().padding(28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Check your email", style = MaterialTheme.typography.headlineMedium)
            Text(
                "Open the confirmation link sent to $email, then come back and sign in. " +
                        "If you already have an account, just sign in.",
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center
            )
            Button(onClick = onGoToLogin, modifier = Modifier.fillMaxWidth()) {
                Text("Go to login")
            }
            TextButton(
                onClick = { viewModel.resend(email) },
                enabled = !state.sending && state.secondsUntilResend == 0
            ) {
                Text(
                    if (state.secondsUntilResend > 0) "Resend in ${state.secondsUntilResend}s"
                    else "Resend email"
                )
            }
            state.message?.let { Text(it, style = MaterialTheme.typography.labelSmall) }
        }
    }
}
