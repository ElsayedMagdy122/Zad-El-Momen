package dev.sayed.mehrabalmomen.presentation.screen.quran.tasmee3

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

@Composable
actual fun rememberNotificationPermissionHandler(
    onPermissionGranted: () -> Unit
): NotificationPermissionState {
    return remember {
        object : NotificationPermissionState {
            override val hasPermission: Boolean get() = true
            override fun requestPermission() {
                onPermissionGranted()
            }
        }
    }
}
