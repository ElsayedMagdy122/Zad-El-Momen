package dev.sayed.mehrabalmomen.presentation.screen.quran.tasmee3

import androidx.compose.runtime.Composable

interface NotificationPermissionState {
    val hasPermission: Boolean
    fun requestPermission()
}

@Composable
expect fun rememberNotificationPermissionHandler(
    onPermissionGranted: () -> Unit
): NotificationPermissionState
