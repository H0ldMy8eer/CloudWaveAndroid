package com.cloudwave.android.ui.screens.login

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.cloudwave.android.R
import com.cloudwave.android.ui.modifier.pressScale
import com.cloudwave.android.ui.theme.CwDimens
import com.cloudwave.android.ui.theme.CwColors
import com.cloudwave.android.ui.theme.Motion
import kotlinx.coroutines.delay

/**
 * iOS-idiom login: static accent glow, app mark, filled fields (no floating
 * labels), capsule buttons, and a one-shot staggered entrance.
 */
@Composable
fun LoginScreen(
    state: LoginUiState,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onUsernameChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onToggleMode: () -> Unit,
    onContinueAsGuest: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val registering = state.mode == LoginUiState.Mode.Register
    val accent = MaterialTheme.colorScheme.primary
    val haptics = LocalHapticFeedback.current

    // Staggered entrance, guarded against replaying on rotation.
    var stage by rememberSaveable { mutableStateOf(0) }
    LaunchedEffect(Unit) {
        while (stage < 5) {
            delay(60)
            stage += 1
        }
    }

    LaunchedEffect(state.error) {
        if (state.error != null) haptics.performHapticFeedback(HapticFeedbackType.Reject)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .drawBehind {
                drawRect(
                    Brush.radialGradient(
                        listOf(accent.copy(alpha = 0.16f), Color.Transparent),
                        center = Offset(size.width * 0.5f, size.height * 0.16f),
                        radius = size.width * 0.9f,
                    ),
                )
            }
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(horizontal = 28.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Image(
            painterResource(R.drawable.ic_launcher_foreground),
            contentDescription = null,
            modifier = Modifier
                .size(132.dp)
                .entrance(visible = stage >= 1),
        )
        Text(
            "CloudWave",
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.entrance(visible = stage >= 2),
        )
        Spacer(Modifier.height(4.dp))
        Text(
            "Ваша музыка. Везде.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.entrance(visible = stage >= 2),
        )

        Spacer(Modifier.height(28.dp))

        Column(
            Modifier.entrance(visible = stage >= 3),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (registering) {
                CwTextField(
                    value = state.username,
                    onValueChange = onUsernameChange,
                    placeholder = "Имя пользователя",
                    enabled = !state.busy,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                )
            }
            CwTextField(
                value = state.email,
                onValueChange = onEmailChange,
                placeholder = "Email",
                enabled = !state.busy,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Email,
                    imeAction = ImeAction.Next,
                ),
            )
            CwTextField(
                value = state.password,
                onValueChange = onPasswordChange,
                placeholder = "Пароль",
                enabled = !state.busy,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Done,
                ),
            )
        }

        AnimatedVisibility(
            visible = state.error != null,
            enter = expandVertically(Motion.settle()) + fadeIn(),
            exit = shrinkVertically(Motion.settle()) + fadeOut(),
        ) {
            Box(
                Modifier
                    .padding(top = 12.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.error.copy(alpha = 0.14f))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    state.error.orEmpty(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }

        Spacer(Modifier.height(20.dp))

        Column(
            Modifier.entrance(visible = stage >= 4),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            CapsuleButton(
                label = if (registering) "Зарегистрироваться" else "Войти",
                onClick = onSubmit,
                enabled = state.canSubmit,
                busy = state.busy,
            )
            if (state.guestAvailable && !registering) {
                CapsuleButton(
                    label = "Войти как гость",
                    onClick = onContinueAsGuest,
                    enabled = !state.busy,
                    tinted = true,
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        Text(
            if (registering) "Уже есть аккаунт? Войти" else "Нет аккаунта? Создать",
            style = MaterialTheme.typography.bodyMedium,
            color = accent,
            modifier = Modifier
                .entrance(visible = stage >= 5)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    enabled = !state.busy,
                    onClick = onToggleMode,
                ),
        )
    }
}

@Composable
private fun Modifier.entrance(visible: Boolean): Modifier {
    val progress by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = Motion.settleFloat(),
        label = "entrance",
    )
    return graphicsLayer {
        alpha = progress
        translationY = (1f - progress) * 18.dp.toPx()
    }
}

@Composable
private fun CwTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    enabled: Boolean,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
) {
    val accent = MaterialTheme.colorScheme.primary
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        enabled = enabled,
        textStyle = MaterialTheme.typography.bodyLarge.copy(
            color = MaterialTheme.colorScheme.onBackground,
        ),
        cursorBrush = SolidColor(accent),
        keyboardOptions = keyboardOptions,
        visualTransformation = visualTransformation,
        modifier = Modifier.fillMaxWidth(),
    ) { inner ->
        Row(
            Modifier
                .clip(RoundedCornerShape(CwDimens.radiusField))
                .background(CwColors.fieldFill)
                .padding(horizontal = 14.dp, vertical = 15.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.weight(1f)) {
                if (value.isEmpty()) {
                    Text(
                        placeholder,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                inner()
            }
        }
    }
}

@Composable
private fun CapsuleButton(
    label: String,
    onClick: () -> Unit,
    enabled: Boolean,
    busy: Boolean = false,
    tinted: Boolean = false,
) {
    val accent = MaterialTheme.colorScheme.primary
    val source = remember { MutableInteractionSource() }
    Box(
        Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(CircleShape)
            .background(
                when {
                    tinted -> accent.copy(alpha = 0.16f)
                    !enabled -> accent.copy(alpha = 0.30f)
                    else -> accent
                },
            )
            .clickable(
                interactionSource = source,
                indication = null,
                enabled = enabled && !busy,
                onClick = onClick,
            )
            .pressScale(source, pressed = 0.97f),
        contentAlignment = Alignment.Center,
    ) {
        if (busy) {
            CircularProgressIndicator(
                Modifier.size(20.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.onPrimary,
            )
        } else {
            Text(
                label,
                style = MaterialTheme.typography.titleMedium,
                // The disabled fill is a 30% accent wash, so onPrimary — picked for
                // the solid colour — is the wrong contrast there.
                color = when {
                    tinted -> accent
                    enabled -> MaterialTheme.colorScheme.onPrimary
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        }
    }
}

