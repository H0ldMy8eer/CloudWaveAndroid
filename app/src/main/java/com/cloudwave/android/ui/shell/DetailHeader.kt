package com.cloudwave.android.ui.shell

import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * Back arrow above a large title, for pushed list screens that have no artwork to
 * show — genres and history. Collections use `CollectionScreen` instead.
 */
@Composable
fun DetailListHeader(title: String, onBack: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier) {
        IconButton(onClick = onBack) {
            Icon(
                Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Назад",
                tint = MaterialTheme.colorScheme.onBackground,
            )
        }
        LargeTitleItem(title)
    }
}
