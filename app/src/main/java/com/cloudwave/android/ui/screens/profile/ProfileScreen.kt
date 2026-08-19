package com.cloudwave.android.ui.screens.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.cloudwave.android.BuildConfig
import com.cloudwave.android.domain.model.UserProfile
import com.cloudwave.android.ui.components.AvatarImage
import com.cloudwave.android.ui.components.HairlineDivider
import com.cloudwave.android.ui.modifier.pressScale
import com.cloudwave.android.ui.shell.LargeTitleItem
import com.cloudwave.android.ui.theme.Accent
import com.cloudwave.android.ui.theme.AppearanceMode
import com.cloudwave.android.ui.theme.CwDimens
import com.cloudwave.android.util.formatBytes

/**
 * Account, appearance and storage — everything about the app rather than the music.
 * Reached from the avatar in the home header, the way iOS does it.
 */
@Composable
fun ProfileScreen(
    state: ProfileUiState,
    onEditProfile: () -> Unit,
    onChangePassword: () -> Unit,
    onPickAvatar: () -> Unit,
    onSignOut: () -> Unit,
    onSetAppearance: (AppearanceMode) -> Unit,
    onSetAccent: (Accent) -> Unit,
    onClearCache: () -> Unit,
    contentPadding: PaddingValues,
    listState: LazyListState = rememberLazyListState(),
) {
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding,
    ) {
        item(key = "title") { LargeTitleItem("Профиль") }

        item(key = "header") {
            ProfileHeader(state.profile, state.isGuest, onPickAvatar)
        }

        if (!state.isGuest) {
            item(key = "account") {
                Section("АККАУНТ") {
                    SettingsRow("Имя и email", state.profile?.email, onEditProfile)
                    HairlineDivider(startInset = CwDimens.screenMargin)
                    SettingsRow("Сменить пароль", null, onChangePassword)
                }
            }
        }

        item(key = "appearance") {
            Section("ОФОРМЛЕНИЕ") {
                AppearancePicker(state.appearance, onSetAppearance)
                HairlineDivider(startInset = CwDimens.screenMargin)
                AccentPicker(state.accent, onSetAccent)
            }
        }

        item(key = "storage") {
            Section("ХРАНИЛИЩЕ") {
                SettingsRow(
                    title = "Очистить кэш",
                    subtitle = formatBytes(state.cacheBytes),
                    onClick = onClearCache,
                    showChevron = false,
                )
            }
        }

        item(key = "about") {
            Section("О ПРИЛОЖЕНИИ") {
                InfoRow("Версия", BuildConfig.VERSION_NAME)
                HairlineDivider(startInset = CwDimens.screenMargin)
                InfoRow("Сервер", BuildConfig.BASE_URL.toHost())
            }
        }

        item(key = "signout") {
            Spacer(Modifier.height(26.dp))
            Text(
                "Выйти",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onSignOut,
                    )
                    .padding(vertical = 14.dp),
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun ProfileHeader(
    profile: UserProfile?,
    isGuest: Boolean,
    onPickAvatar: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val avatarPress = remember { MutableInteractionSource() }
        Box(contentAlignment = Alignment.BottomEnd) {
            AvatarImage(
                url = profile?.avatarUrl,
                username = profile?.username.orEmpty(),
                size = 96.dp,
                modifier = if (isGuest) {
                    Modifier
                } else {
                    Modifier
                        .pressScale(avatarPress)
                        .clickable(
                            interactionSource = avatarPress,
                            indication = null,
                            onClick = onPickAvatar,
                        )
                },
            )
            if (!isGuest) {
                Box(
                    Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Filled.PhotoCamera,
                        contentDescription = "Сменить аватар",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(17.dp),
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        Text(
            profile?.username ?: "…",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (isGuest) {
            Spacer(Modifier.height(6.dp))
            Text(
                "Гостевой вход — аккаунт общий, изменить его нельзя",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = CwDimens.screenMargin),
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(Modifier.padding(top = 18.dp)) {
        Text(
            title,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(
                start = CwDimens.screenMargin,
                end = CwDimens.screenMargin,
                bottom = 7.dp,
            ),
        )
        Column(
            Modifier
                .padding(horizontal = CwDimens.screenMargin)
                .clip(RoundedCornerShape(CwDimens.radiusField))
                .background(MaterialTheme.colorScheme.surface),
        ) {
            content()
        }
    }
}

@Composable
private fun SettingsRow(
    title: String,
    subtitle: String?,
    onClick: () -> Unit,
    showChevron: Boolean = true,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (showChevron) {
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun InfoRow(title: String, value: String) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            title,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f),
        )
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun AppearancePicker(current: AppearanceMode, onSelect: (AppearanceMode) -> Unit) {
    Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
        Text(
            "Тема",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AppearanceMode.entries.forEach { mode ->
                val selected = mode == current
                Text(
                    text = mode.label(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (selected) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier
                        .clip(RoundedCornerShape(9.dp))
                        .background(
                            if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) { onSelect(mode) }
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun AccentPicker(current: Accent, onSelect: (Accent) -> Unit) {
    Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
        Text(
            "Акцент",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Accent.entries.forEach { accent ->
                val selected = accent == current
                val press = remember { MutableInteractionSource() }
                Box(
                    Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(accent.color)
                        .then(
                            if (selected) {
                                Modifier.border(
                                    3.dp,
                                    MaterialTheme.colorScheme.onBackground,
                                    CircleShape,
                                )
                            } else {
                                Modifier
                            },
                        )
                        .pressScale(press)
                        .clickable(
                            interactionSource = press,
                            indication = null,
                        ) { onSelect(accent) },
                )
            }
        }
    }
}

private fun AppearanceMode.label(): String = when (this) {
    AppearanceMode.System -> "Системная"
    AppearanceMode.Light -> "Светлая"
    AppearanceMode.Dark -> "Тёмная"
}

/** The About row wants "example.com", not the full base URL with scheme and slash. */
private fun String.toHost(): String =
    substringAfter("://").trimEnd('/')
