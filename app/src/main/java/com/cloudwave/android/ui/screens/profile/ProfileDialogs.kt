package com.cloudwave.android.ui.screens.profile

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.cloudwave.android.ui.components.CwTextField

@Composable
fun EditProfileDialog(
    initialUsername: String,
    initialEmail: String,
    busy: Boolean,
    onDismiss: () -> Unit,
    onSave: (username: String, email: String) -> Unit,
) {
    var username by remember { mutableStateOf(initialUsername) }
    var email by remember { mutableStateOf(initialEmail) }
    val valid = username.isNotBlank() && email.contains('@') && !busy

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text("Профиль", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column {
                CwTextField(username, { username = it }, "Имя", enabled = !busy)
                Spacer(Modifier.height(10.dp))
                CwTextField(
                    email,
                    { email = it },
                    "Email",
                    keyboardType = KeyboardType.Email,
                    enabled = !busy,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "Смена email перевыпускает токен — переавторизация не потребуется.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            DialogAction("Сохранить", enabled = valid) { onSave(username, email) }
        },
        dismissButton = { CancelAction(onDismiss) },
    )
}

@Composable
fun ChangePasswordDialog(
    busy: Boolean,
    onDismiss: () -> Unit,
    onSave: (current: String, new: String) -> Unit,
) {
    var current by remember { mutableStateOf("") }
    var new by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }

    val tooShort = new.isNotEmpty() && new.length < MIN_PASSWORD_LENGTH
    val mismatch = confirm.isNotEmpty() && confirm != new
    val valid = current.isNotEmpty() && new.length >= MIN_PASSWORD_LENGTH &&
        confirm == new && !busy

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text("Смена пароля", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column {
                CwTextField(
                    current,
                    { current = it },
                    "Текущий пароль",
                    isPassword = true,
                    enabled = !busy,
                )
                Spacer(Modifier.height(10.dp))
                CwTextField(
                    new,
                    { new = it },
                    "Новый пароль",
                    isPassword = true,
                    enabled = !busy,
                )
                Spacer(Modifier.height(10.dp))
                CwTextField(
                    confirm,
                    { confirm = it },
                    "Повторите пароль",
                    isPassword = true,
                    enabled = !busy,
                )

                val problem = when {
                    tooShort -> "Минимум $MIN_PASSWORD_LENGTH символов"
                    mismatch -> "Пароли не совпадают"
                    else -> null
                }
                if (problem != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        problem,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            DialogAction("Сменить", enabled = valid) { onSave(current, new) }
        },
        dismissButton = { CancelAction(onDismiss) },
    )
}

@Composable
fun SignOutDialog(onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text("Выйти из аккаунта?", style = MaterialTheme.typography.titleLarge) },
        text = {
            Text(
                "Плейлисты и любимые треки останутся на сервере.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("Выйти", color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = { CancelAction(onDismiss) },
    )
}

@Composable
private fun DialogAction(label: String, enabled: Boolean, onClick: () -> Unit) {
    val accent = MaterialTheme.colorScheme.primary
    TextButton(onClick = onClick, enabled = enabled) {
        Text(label, color = if (enabled) accent else accent.copy(alpha = 0.4f))
    }
}

@Composable
private fun CancelAction(onDismiss: () -> Unit) {
    TextButton(onClick = onDismiss) {
        Text("Отмена", color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
