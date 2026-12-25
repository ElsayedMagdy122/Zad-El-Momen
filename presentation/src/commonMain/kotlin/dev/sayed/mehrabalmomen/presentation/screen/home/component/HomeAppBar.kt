package dev.sayed.mehrabalmomen.presentation.screen.home.component

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.sayed.mehrabalmomen.design_system.theme.Theme
import dev.sayed.mehrabalmomen.presentation.base.localizedString
import dev.sayed.mehrabalmomen.presentation.screen.home.HomeUiState
import org.jetbrains.compose.resources.painterResource
import zadelmomen.presentation.generated.resources.Res
import zadelmomen.presentation.generated.resources.ic_notifications
import zadelmomen.presentation.generated.resources.support_screen_title

@Composable
fun HomeAppBar(
    state: HomeUiState,
    modifier: Modifier = Modifier,
    onNotificationClick: () -> Unit = {},
    onSupportClick: () -> Unit = {},
    onLocationClick: () -> Unit = {}
) {
    val infiniteTransition = rememberInfiniteTransition(label = "SupportHeartPulse")
    val heartScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 2600
                1f at 0 using LinearEasing
                1.18f at 220 using FastOutSlowInEasing
                1f at 420 using FastOutSlowInEasing
                1.12f at 600 using FastOutSlowInEasing
                1f at 860 using FastOutSlowInEasing
                1f at 2600
            },
            repeatMode = RepeatMode.Restart
        ),
        label = "HeartScale"
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 16.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        LocationCarousel(locationUiState = state.location, onClick = onLocationClick)

        Spacer(modifier = Modifier.weight(1f))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            IconButton(onClick = onSupportClick) {
                Icon(
                    imageVector = Icons.Rounded.Favorite,
                    contentDescription = localizedString(Res.string.support_screen_title),
                    tint = Theme.color.semantic.error,
                    modifier = Modifier
                        .size(24.dp)
                        .graphicsLayer {
                            scaleX = heartScale
                            scaleY = heartScale
                        }
                )
            }

            Box(contentAlignment = Alignment.TopEnd) {
                IconButton(onClick = onNotificationClick) {
                    Icon(
                        painter = painterResource(Res.drawable.ic_notifications),
                        contentDescription = "الإشعارات",
                        tint = Theme.color.primary.primary,
                        modifier = Modifier.size(26.dp)
                    )
                }

                if (state.unreadNotificationsCount > 0) {
                    Box(
                        modifier = Modifier
                            .padding(top = 4.dp, end = 4.dp)
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(Theme.color.semantic.error),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (state.unreadNotificationsCount > 99) "99+" else state.unreadNotificationsCount.toString(),
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
