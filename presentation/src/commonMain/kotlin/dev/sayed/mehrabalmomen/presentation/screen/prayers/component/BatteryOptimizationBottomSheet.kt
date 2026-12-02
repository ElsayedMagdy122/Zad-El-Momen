package dev.sayed.mehrabalmomen.presentation.screen.prayers.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import dev.sayed.mehrabalmomen.design_system.component.BottomSheetDs
import dev.sayed.mehrabalmomen.design_system.theme.Theme
import dev.sayed.mehrabalmomen.presentation.base.localizedString
import dev.sayed.mehrabalmomen.presentation.screen.onBoarding.permissions.components.PermissionItem
import kotlinx.coroutines.launch
import zadelmomen.presentation.generated.resources.Res
import zadelmomen.presentation.generated.resources.background_permission_desc
import zadelmomen.presentation.generated.resources.battery_optimization
import zadelmomen.presentation.generated.resources.battery_optimization_description
import zadelmomen.presentation.generated.resources.battery_settings_title
import zadelmomen.presentation.generated.resources.ic_protected_privacy
import zadelmomen.presentation.generated.resources.ic_warning
import zadelmomen.presentation.generated.resources.overlay_permission_description
import zadelmomen.presentation.generated.resources.overlay_permission_title

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BatteryOptimizationBottomSheet(
    isBatteryOptimizationEnabled: Boolean,
    isOverlayPermissionGranted: Boolean,
    batteryInstructions: List<String>,
    onOpenBatterySettings: () -> Unit,
    onOpenOverlaySettings: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val coroutineScope = rememberCoroutineScope()

    var isVisible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        isVisible = true
    }

    // Auto dismiss if all permissions are granted
    LaunchedEffect(isBatteryOptimizationEnabled, isOverlayPermissionGranted) {
        if (!isBatteryOptimizationEnabled && isOverlayPermissionGranted) {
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
                    text = localizedString(Res.string.battery_settings_title),
                    style = Theme.textStyle.label.medium,
                    color = Theme.color.primary.shadePrimary
                )
                Text(
                    text = localizedString(Res.string.battery_optimization_description),
                    style = Theme.textStyle.label.medium,
                    color = Theme.color.semantic.shadeTertiary
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Battery Optimization Item
            AnimatedVisibility(
                visible = isBatteryOptimizationEnabled,
                enter = fadeIn(tween(300)) + expandVertically(tween(300)),
                exit = fadeOut(tween(300)) + shrinkVertically(tween(300))
            ) {
                PermissionItem(
                    icon = Res.drawable.ic_warning,
                    title = Res.string.battery_optimization,
                    description = Res.string.background_permission_desc,
                    isGranted = false,
                    onClick = {
                        coroutineScope.launch {
                            sheetState.hide()
                            onOpenBatterySettings()
                            onDismiss()
                        }
                    }
                )
            }

            // Overlay Permission Item
            AnimatedVisibility(
                visible = !isOverlayPermissionGranted,
                enter = fadeIn(tween(300)) + expandVertically(tween(300)),
                exit = fadeOut(tween(300)) + shrinkVertically(tween(300))
            ) {
                PermissionItem(
                    icon = Res.drawable.ic_protected_privacy,
                    title = Res.string.overlay_permission_title,
                    description = Res.string.overlay_permission_description,
                    isGranted = false,
                    onClick = {
                        coroutineScope.launch {
                            sheetState.hide()
                            onOpenOverlaySettings()
                            onDismiss()
                        }
                    }
                )
            }

            if (batteryInstructions.isNotEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Theme.color.surfaces.surfaceLow)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    batteryInstructions.forEach { instruction ->
                        Text(
                            text = "• $instruction",
                            style = Theme.textStyle.body.small,
                            color = Theme.color.primary.shadePrimary
                        )
                    }
                }
            }
        }
    }
}
