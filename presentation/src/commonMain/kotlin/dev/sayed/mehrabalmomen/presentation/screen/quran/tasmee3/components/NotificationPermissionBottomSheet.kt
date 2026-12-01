package dev.sayed.mehrabalmomen.presentation.screen.quran.tasmee3.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.sayed.mehrabalmomen.design_system.component.BottomSheetDs
import dev.sayed.mehrabalmomen.design_system.component.PrimaryButton
import dev.sayed.mehrabalmomen.design_system.theme.Theme
import dev.sayed.mehrabalmomen.presentation.base.localizedString
import dev.sayed.mehrabalmomen.presentation.screen.onBoarding.permissions.components.PermissionItem
import zadelmomen.presentation.generated.resources.Res
import zadelmomen.presentation.generated.resources.grant_permissions
import zadelmomen.presentation.generated.resources.ic_notifications
import zadelmomen.presentation.generated.resources.notification_permission
import zadelmomen.presentation.generated.resources.notification_permission_desc
import zadelmomen.presentation.generated.resources.recitation_notification_permission_desc
import zadelmomen.presentation.generated.resources.recitation_notification_permission_title
import zadelmomen.presentation.generated.resources.skip_for_now

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationPermissionBottomSheet(
    onGrantPermission: () -> Unit,
    onSkip: () -> Unit,
    onDismiss: () -> Unit = onSkip
) {
    BottomSheetDs(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = localizedString(Res.string.recitation_notification_permission_title),
                    style = Theme.textStyle.label.medium,
                    color = Theme.color.primary.shadePrimary
                )
                Text(
                    text = localizedString(Res.string.recitation_notification_permission_desc),
                    style = Theme.textStyle.label.medium,
                    color = Theme.color.semantic.shadeTertiary
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            PermissionItem(
                icon = Res.drawable.ic_notifications,
                title = Res.string.notification_permission,
                description = Res.string.notification_permission_desc,
                isGranted = false,
                showActionButton = true,
                onClick = onGrantPermission
            )

            Spacer(modifier = Modifier.height(8.dp))

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PrimaryButton(
                    text = localizedString(Res.string.grant_permissions),
                    onClick = onGrantPermission,
                    modifier = Modifier.fillMaxWidth()
                )

                PrimaryButton(
                    text = localizedString(Res.string.skip_for_now),
                    onClick = onSkip,
                    enabledContainerColor = Theme.color.surfaces.surfaceLow,
                    enabledTextColor = Theme.color.primary.shadePrimary,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
