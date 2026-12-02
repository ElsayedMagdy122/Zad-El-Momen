package dev.sayed.mehrabalmomen.presentation.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import dev.sayed.mehrabalmomen.design_system.component.BottomSheetDs
import dev.sayed.mehrabalmomen.design_system.component.PrimaryButton
import dev.sayed.mehrabalmomen.design_system.theme.Theme
import dev.sayed.mehrabalmomen.presentation.base.localizedString
import dev.sayed.mehrabalmomen.presentation.screen.onBoarding.permissions.components.PermissionItem
import kotlinx.coroutines.launch
import zadelmomen.presentation.generated.resources.Res
import zadelmomen.presentation.generated.resources.alarm_permission
import zadelmomen.presentation.generated.resources.alarm_permission_desc
import zadelmomen.presentation.generated.resources.alarm_permissions_desc
import zadelmomen.presentation.generated.resources.alarm_permissions_title
import zadelmomen.presentation.generated.resources.background_permission
import zadelmomen.presentation.generated.resources.background_permission_desc
import zadelmomen.presentation.generated.resources.grant_permissions
import zadelmomen.presentation.generated.resources.ic_alarm_clock
import zadelmomen.presentation.generated.resources.ic_protected_privacy
import zadelmomen.presentation.generated.resources.ic_reminder
import zadelmomen.presentation.generated.resources.notification_permission
import zadelmomen.presentation.generated.resources.notification_permission_desc
import zadelmomen.presentation.generated.resources.skip_for_now

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlarmPermissionsBottomSheet(
    isNotificationPermissionMissing: Boolean,
    isExactAlarmPermissionMissing: Boolean,
    isBatteryOptimizationMissing: Boolean,
    onGrantNotification: () -> Unit,
    onGrantExactAlarm: () -> Unit,
    onGrantBattery: () -> Unit,
    onGrantAll: () -> Unit,
    onIgnore: () -> Unit,
    onDismiss: () -> Unit = onIgnore
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val coroutineScope = rememberCoroutineScope()

    var isVisible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        isVisible = true
    }

    // Auto dismiss if all permissions are granted
    LaunchedEffect(isNotificationPermissionMissing, isExactAlarmPermissionMissing, isBatteryOptimizationMissing) {
        if (!isNotificationPermissionMissing && !isExactAlarmPermissionMissing && !isBatteryOptimizationMissing) {
            coroutineScope.launch {
                sheetState.hide()
                onDismiss()
            }
        }
    }

    val alphaAnim by animateFloatAsState(
        targetValue = if (isVisible) 1f else 0f,
        animationSpec = tween(350, easing = FastOutSlowInEasing)
    )
    val offsetYAnim by animateDpAsState(
        targetValue = if (isVisible) 0.dp else 20.dp,
        animationSpec = tween(350, easing = FastOutSlowInEasing)
    )

    BottomSheetDs(
        sheetState = sheetState,
        onDismiss = onDismiss
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    alpha = alphaAnim
                    translationY = offsetYAnim.toPx()
                }
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = localizedString(Res.string.alarm_permissions_title),
                    style = Theme.textStyle.label.medium,
                    color = Theme.color.primary.shadePrimary
                )
                Text(
                    text = localizedString(Res.string.alarm_permissions_desc),
                    style = Theme.textStyle.label.medium,
                    color = Theme.color.semantic.shadeTertiary
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Notification Permission Item
            AnimatedVisibility(
                visible = isNotificationPermissionMissing,
                enter = fadeIn(tween(300)) + expandVertically(tween(300)),
                exit = fadeOut(tween(300)) + shrinkVertically(tween(300))
            ) {
                PermissionItem(
                    icon = Res.drawable.ic_alarm_clock,
                    title = Res.string.notification_permission,
                    description = Res.string.notification_permission_desc,
                    isGranted = false,
                    showActionButton = true,
                    onClick = {
                        coroutineScope.launch {
                            sheetState.hide()
                            onGrantNotification()
                            onDismiss()
                        }
                    }
                )
            }

            // Exact Alarm Permission Item
            AnimatedVisibility(
                visible = isExactAlarmPermissionMissing,
                enter = fadeIn(tween(300)) + expandVertically(tween(300)),
                exit = fadeOut(tween(300)) + shrinkVertically(tween(300))
            ) {
                PermissionItem(
                    icon = Res.drawable.ic_reminder,
                    title = Res.string.alarm_permission,
                    description = Res.string.alarm_permission_desc,
                    isGranted = false,
                    showActionButton = true,
                    onClick = {
                        coroutineScope.launch {
                            sheetState.hide()
                            onGrantExactAlarm()
                            onDismiss()
                        }
                    }
                )
            }

            // Battery Optimization / Background Permission Item
            AnimatedVisibility(
                visible = isBatteryOptimizationMissing,
                enter = fadeIn(tween(300)) + expandVertically(tween(300)),
                exit = fadeOut(tween(300)) + shrinkVertically(tween(300))
            ) {
                PermissionItem(
                    icon = Res.drawable.ic_protected_privacy,
                    title = Res.string.background_permission,
                    description = Res.string.background_permission_desc,
                    isGranted = false,
                    showActionButton = true,
                    onClick = {
                        coroutineScope.launch {
                            sheetState.hide()
                            onGrantBattery()
                            onDismiss()
                        }
                    }
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PrimaryButton(
                    text = localizedString(Res.string.grant_permissions),
                    onClick = {
                        coroutineScope.launch {
                            sheetState.hide()
                            onGrantAll()
                            onDismiss()
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                PrimaryButton(
                    text = localizedString(Res.string.skip_for_now),
                    onClick = {
                        coroutineScope.launch {
                            sheetState.hide()
                            onIgnore()
                        }
                    },
                    enabledContainerColor = Theme.color.surfaces.surfaceLow,
                    enabledTextColor = Theme.color.primary.shadePrimary,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
