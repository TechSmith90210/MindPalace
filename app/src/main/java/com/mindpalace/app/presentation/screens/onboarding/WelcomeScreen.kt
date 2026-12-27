package com.mindpalace.app.presentation.screens.onboarding

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mindpalace.app.presentation.components.MessageSpace
import com.mindpalace.app.presentation.theme.OnGround

/** The far end of the hall, which [EntranceHall] draws behind it. */
@Composable
fun WelcomeScreen(onGetStartedClick: () -> Unit, onLoginClick: () -> Unit) {
    // Above the two buttons.
    MessageSpace(170.dp)
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(start = 24.dp, end = 24.dp, top = 44.dp, bottom = 12.dp)
    ) {
        Text(
            "A calm place for your thoughts",
            style = MaterialTheme.typography.displayLarge.copy(
                fontSize = 38.sp, lineHeight = 44.sp
            ),
            color = OnGround,
            modifier = Modifier
                .padding(end = 24.dp)
                .semantics { heading() }
        )
        Text(
            "Write them down, and find them again.",
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 18.sp, lineHeight = 26.sp),
            color = OnGround,
            modifier = Modifier.padding(top = 10.dp)
        )
        Spacer(Modifier.weight(1f))
        EntranceButton("Get started", onGetStartedClick, onHall = true)
        EntranceButton("I have an account", onLoginClick, ButtonLook.Plain, onHall = true)
    }
}
