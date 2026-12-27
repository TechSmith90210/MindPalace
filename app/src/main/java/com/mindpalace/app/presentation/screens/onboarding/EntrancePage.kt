package com.mindpalace.app.presentation.screens.onboarding

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mindpalace.app.R
import com.mindpalace.app.presentation.components.BarButton
import com.mindpalace.app.presentation.components.TrailingLoader
import com.mindpalace.app.presentation.theme.HallColors
import com.mindpalace.app.presentation.theme.OnGround
import kotlin.math.roundToInt

/** A page below the hall of [EntranceHall]. It fades away when the walk through the door begins. */
@Composable
fun EntrancePage(
    onBack: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val entrance = LocalEntrance.current
    val shown by animateFloatAsState(if (entrance.walking) 0f else 1f, tween(250), label = "page")
    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = shown }
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .imePadding()
        ) {
            Spacer(Modifier.layout { measurable, constraints ->
                val hall = entrance.height.value.roundToInt().coerceAtMost(constraints.maxHeight)
                measurable.measure(constraints.copy(minHeight = hall, maxHeight = hall))
                    .run { layout(width, height) { place(0, 0) } }
            })
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 16.dp),
                content = content
            )
        }
        if (onBack != null) {
            Box(Modifier.statusBarsPadding().padding(top = 4.dp)) {
                BarButton(R.drawable.arrow_left_line, "Back", OnGround, onBack)
            }
        }
    }
}

@Composable
fun PageTitle(title: String, text: String, centered: Boolean = false) {
    val align = if (centered) TextAlign.Center else TextAlign.Start
    Text(
        title,
        style = MaterialTheme.typography.displayLarge,
        color = MaterialTheme.colorScheme.onBackground,
        textAlign = align,
        modifier = Modifier
            .fillMaxWidth()
            .semantics { heading() }
    )
    Text(
        text,
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = align,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 20.dp)
    )
}

enum class ButtonLook { Main, Card, Plain }

/** While [busy] it shows a loader instead of its text and cannot be pressed. */
@Composable
fun EntranceButton(
    text: String,
    onClick: () -> Unit,
    look: ButtonLook = ButtonLook.Main,
    enabled: Boolean = true,
    busy: Boolean = false,
    icon: Int? = null,
    onHall: Boolean = false
) {
    val colors = MaterialTheme.colorScheme
    val back = when {
        look == ButtonLook.Plain -> Color.Transparent
        onHall -> OnGround
        look == ButtonLook.Main -> colors.secondary
        else -> colors.surfaceContainerHigh
    }
    val front = when {
        look == ButtonLook.Plain -> if (onHall) OnGround else colors.onBackground
        onHall -> HallColors.arches[3]
        look == ButtonLook.Main -> colors.onSecondary
        else -> colors.onSurface
    }
    Button(
        onClick,
        Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .then(if (busy) Modifier.semantics { contentDescription = "$text, working" } else Modifier),
        enabled = enabled && !busy,
        shape = RoundedCornerShape(18.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = back,
            contentColor = front,
            disabledContainerColor = if (busy) back else colors.surfaceContainerHigh,
            disabledContentColor = if (busy) front else colors.onSurfaceVariant
        )
    ) {
        if (busy) {
            TrailingLoader(front, size = 22.dp)
            return@Button
        }
        if (icon != null) {
            Icon(
                painterResource(icon), null,
                Modifier
                    .padding(end = 10.dp)
                    .size(20.dp),
                tint = Color.Unspecified
            )
        }
        Text(text, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
    }
}

enum class FieldKind { Email, Password, NewPassword, Name }

/** [hint] says what to write and is the name of the field for a screen reader. */
@Composable
fun EntranceField(
    value: String,
    onChange: (String) -> Unit,
    hint: String,
    kind: FieldKind,
    problem: String? = null,
    onDone: (() -> Unit)? = null
) {
    val colors = MaterialTheme.colorScheme
    val secret = kind == FieldKind.Password || kind == FieldKind.NewPassword
    var visible by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.padding(bottom = 12.dp)) {
        BasicTextField(
            value = value,
            onValueChange = onChange,
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyLarge.copy(
                color = colors.onSurface, fontWeight = FontWeight.SemiBold
            ),
            cursorBrush = SolidColor(colors.secondary),
            keyboardOptions = KeyboardOptions(
                capitalization = if (kind == FieldKind.Name) KeyboardCapitalization.Words
                else KeyboardCapitalization.None,
                autoCorrectEnabled = false,
                keyboardType = when (kind) {
                    FieldKind.Email -> KeyboardType.Email
                    FieldKind.Name -> KeyboardType.Text
                    else -> KeyboardType.Password
                },
                imeAction = if (onDone == null) ImeAction.Next else ImeAction.Done
            ),
            keyboardActions = KeyboardActions(onDone = { onDone?.invoke() }),
            visualTransformation = if (secret && !visible) PasswordVisualTransformation()
            else VisualTransformation.None,
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.surfaceContainerHigh, RoundedCornerShape(18.dp))
                .semantics {
                    contentDescription = hint
                    contentType = when (kind) {
                        FieldKind.Email -> ContentType.EmailAddress
                        FieldKind.Password -> ContentType.Password
                        FieldKind.NewPassword -> ContentType.NewPassword
                        FieldKind.Name -> ContentType.PersonFirstName
                    }
                    if (problem != null) error(problem)
                },
            decorationBox = { field ->
                Row(
                    Modifier
                        .heightIn(min = 56.dp)
                        .padding(start = 18.dp, end = if (secret) 4.dp else 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (value.isEmpty()) {
                            Text(
                                hint,
                                style = MaterialTheme.typography.bodyLarge,
                                color = colors.onSurfaceVariant
                            )
                        }
                        field()
                    }
                    if (secret) {
                        IconButton({ visible = !visible }) {
                            Icon(
                                painterResource(
                                    if (visible) R.drawable.eye_line else R.drawable.eye_close_line
                                ),
                                if (visible) "Hide password" else "Show password",
                                Modifier.size(21.dp),
                                tint = colors.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        )
        if (problem != null) {
            Text(
                problem,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = colors.error,
                modifier = Modifier.padding(start = 4.dp, top = 6.dp)
            )
        }
    }
}
