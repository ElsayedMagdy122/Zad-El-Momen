package dev.sayed.mehrabalmomen.presentation.screen.support

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import dev.sayed.mehrabalmomen.design_system.component.AppBar
import dev.sayed.mehrabalmomen.design_system.component.BottomSheetDs
import dev.sayed.mehrabalmomen.design_system.component.PrimaryButton
import dev.sayed.mehrabalmomen.design_system.component.PrimaryToast
import dev.sayed.mehrabalmomen.design_system.component.ToastDetails
import dev.sayed.mehrabalmomen.design_system.theme.Theme
import dev.sayed.mehrabalmomen.domain.billing.DonationProduct
import dev.sayed.mehrabalmomen.presentation.base.localizedString
import dev.sayed.mehrabalmomen.presentation.components.CheckboxItem
import dev.sayed.mehrabalmomen.presentation.utils.CollectEffect
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.koin.compose.viewmodel.koinViewModel
import zadelmomen.presentation.generated.resources.Res
import zadelmomen.presentation.generated.resources.confirm
import zadelmomen.presentation.generated.resources.ic_copy_01
import zadelmomen.presentation.generated.resources.support_1
import zadelmomen.presentation.generated.resources.support_2
import zadelmomen.presentation.generated.resources.support_3
import zadelmomen.presentation.generated.resources.support_4
import zadelmomen.presentation.generated.resources.support_5
import zadelmomen.presentation.generated.resources.support_benefit_1
import zadelmomen.presentation.generated.resources.support_benefit_2
import zadelmomen.presentation.generated.resources.support_benefit_3
import zadelmomen.presentation.generated.resources.support_copy
import zadelmomen.presentation.generated.resources.support_description
import zadelmomen.presentation.generated.resources.support_developer
import zadelmomen.presentation.generated.resources.support_instapay_vodafone_title
import zadelmomen.presentation.generated.resources.support_intro_message
import zadelmomen.presentation.generated.resources.support_methods_title
import zadelmomen.presentation.generated.resources.support_screen_subtitle
import zadelmomen.presentation.generated.resources.support_screen_title
import zadelmomen.presentation.generated.resources.support_via_google_play
import zadelmomen.presentation.generated.resources.support_via_paypal

private val supportTierIds = listOf(
    "support_1",
    "support_5",
    "support_10",
    "support_25",
    "support_100"
)

@Composable
fun SupportScreen(
    navController: NavController,
    viewModel: SupportViewModel = koinViewModel()
) {
    val state by viewModel.screenState.collectAsStateWithLifecycle()
    val uriHandler = LocalUriHandler.current
    val clipboardManager = LocalClipboardManager.current
    val billingActivity = rememberBillingActivity()
    var toast by remember { mutableStateOf<ToastDetails?>(null) }
    var isVisible by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        isVisible = true
    }

    CollectEffect(viewModel.effect) { effect ->
        when (effect) {
            is SupportEffect.ShowToast -> {
                toast = effect.toastDetails
            }
            is SupportEffect.OpenUrl -> {
                runCatching { uriHandler.openUri(effect.url) }
            }
            is SupportEffect.LaunchBilling -> {
                billingActivity?.let { activity ->
                    viewModel.donateViaBilling(activity, effect.productId)
                }
            }
            SupportEffect.NavigateBack -> {
                navController.popBackStack()
            }
        }
    }

    LaunchedEffect(toast) {
        toast?.let {
            val current = it
            delay(3000)
            if (toast == current) toast = null
        }
    }

    if (state.showPlayBillingSheet) {
        SupportProductsBottomSheet(
            products = state.products,
            onConfirm = { productId ->
                viewModel.onDonateClick(productId)
            },
            onDismiss = viewModel::onDismissPlayBillingSheet
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Theme.color.surfaces.surface)
            .windowInsetsPadding(WindowInsets.systemBars)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                AppBar(
                    title = localizedString(Res.string.support_screen_title),
                    onBackClick = viewModel::onBackClick
                )
            }

            item {
                StaggeredSupportItem(index = 0, isVisible = isVisible) {
                    SupportHeroCard()
                }
            }

            item {
                StaggeredSupportItem(index = 1, isVisible = isVisible) {
                    SupportBenefitsCard()
                }
            }

            item {
                StaggeredSupportItem(index = 2, isVisible = isVisible) {
                    Text(
                        text = localizedString(Res.string.support_methods_title),
                        style = Theme.textStyle.label.medium,
                        color = Theme.color.primary.primary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 4.dp)
                    )
                }
            }

            item {
                StaggeredSupportItem(index = 3, isVisible = isVisible) {
                    DirectTransferCard(
                        number = state.vodafoneNumber,
                        onCopyClick = {
                            clipboardManager.setText(AnnotatedString(state.vodafoneNumber))
                            viewModel.onCopyNumberClick(state.vodafoneNumber)
                        }
                    )
                }
            }

            item {
                StaggeredSupportItem(index = 4, isVisible = isVisible) {
                    PaypalSupportCard(
                        onPaypalClick = viewModel::onPaypalClick
                    )
                }
            }

            if (billingActivity != null) {
                item {
                    StaggeredSupportItem(index = 5, isVisible = isVisible) {
                        GooglePlaySupportCard(
                            onOpenSheetClick = viewModel::onOpenPlayBillingSheet
                        )
                    }
                }
            }
        }

        toast?.let {
            PrimaryToast(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 16.dp),
                data = it,
                isSuccess = true
            )
        }
    }
}

@Composable
private fun SupportHeroCard() {
    val infiniteTransition = rememberInfiniteTransition(label = "SupportHeroHeart")
    val heartScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 2200
                1f at 0 using LinearEasing
                1.14f at 220 using FastOutSlowInEasing
                1f at 420 using FastOutSlowInEasing
                1.09f at 600 using FastOutSlowInEasing
                1f at 840 using FastOutSlowInEasing
                1f at 2200
            },
            repeatMode = RepeatMode.Restart
        ),
        label = "HeroHeartScale"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Theme.color.surfaces.surfaceLow)
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(Theme.color.surfaces.surfaceHigh),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Favorite,
                contentDescription = null,
                tint = Theme.color.semantic.error,
                modifier = Modifier
                    .size(28.dp)
                    .graphicsLayer {
                        scaleX = heartScale
                        scaleY = heartScale
                    }
            )
        }

        Text(
            text = localizedString(Res.string.support_screen_subtitle),
            style = Theme.textStyle.title.medium,
            color = Theme.color.primary.primary,
            textAlign = TextAlign.Center
        )

        Text(
            text = localizedString(Res.string.support_intro_message),
            style = Theme.textStyle.body.small,
            color = Theme.color.secondary.shadeSecondary,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun SupportBenefitsCard() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Theme.color.surfaces.surfaceLow)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        BenefitItem(
            text = localizedString(Res.string.support_benefit_1),
            icon = Icons.Rounded.CardGiftcard
        )

        HorizontalDivider(
            color = Theme.color.surfaces.surfaceHigh,
            thickness = 1.dp
        )

        BenefitItem(
            text = localizedString(Res.string.support_benefit_2),
            icon = Icons.Rounded.Storefront
        )

        HorizontalDivider(
            color = Theme.color.surfaces.surfaceHigh,
            thickness = 1.dp
        )

        BenefitItem(
            text = localizedString(Res.string.support_benefit_3),
            icon = Icons.Rounded.AutoAwesome
        )
    }
}

@Composable
private fun BenefitItem(
    text: String,
    icon: ImageVector
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Theme.color.surfaces.surfaceHigh),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Theme.color.primary.primary,
                modifier = Modifier.size(20.dp)
            )
        }

        Text(
            text = text,
            style = Theme.textStyle.body.medium,
            color = Theme.color.primary.shadePrimary,
            modifier = Modifier.weight(1f),
            textAlign = TextAlign.Start
        )
    }
}

@Composable
private fun DirectTransferCard(
    number: String,
    onCopyClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Theme.color.surfaces.surfaceLow)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Theme.color.surfaces.surfaceHigh),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.AccountBalanceWallet,
                    contentDescription = null,
                    tint = Theme.color.primary.primary,
                    modifier = Modifier.size(20.dp)
                )
            }

            Text(
                text = localizedString(Res.string.support_instapay_vodafone_title),
                style = Theme.textStyle.label.medium,
                color = Theme.color.primary.shadePrimary,
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Theme.color.surfaces.surface)
                .clickable(onClick = onCopyClick)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = number,
                style = Theme.textStyle.title.medium.copy(letterSpacing = 1.sp),
                color = Theme.color.primary.primary
            )

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(Theme.color.primary.primary)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    painter = painterResource(Res.drawable.ic_copy_01),
                    contentDescription = null,
                    tint = Theme.color.primary.onPrimary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = localizedString(Res.string.support_copy),
                    style = Theme.textStyle.label.small,
                    color = Theme.color.primary.onPrimary
                )
            }
        }
    }
}

@Composable
private fun PaypalSupportCard(
    onPaypalClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Theme.color.surfaces.surfaceLow)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Theme.color.surfaces.surfaceHigh),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Payments,
                    contentDescription = null,
                    tint = Theme.color.primary.primary,
                    modifier = Modifier.size(20.dp)
                )
            }

            Text(
                text = localizedString(Res.string.support_description),
                style = Theme.textStyle.body.small,
                color = Theme.color.secondary.shadeSecondary,
                modifier = Modifier.weight(1f)
            )
        }

        PrimaryButton(
            modifier = Modifier.fillMaxWidth(),
            text = localizedString(Res.string.support_via_paypal),
            onClick = onPaypalClick
        )
    }
}

@Composable
private fun GooglePlaySupportCard(
    onOpenSheetClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Theme.color.surfaces.surfaceLow)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Theme.color.surfaces.surfaceHigh),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Storefront,
                    contentDescription = null,
                    tint = Theme.color.primary.primary,
                    modifier = Modifier.size(20.dp)
                )
            }

            Text(
                text = localizedString(Res.string.support_via_google_play),
                style = Theme.textStyle.label.medium,
                color = Theme.color.primary.shadePrimary,
                modifier = Modifier.weight(1f)
            )
        }

        PrimaryButton(
            modifier = Modifier.fillMaxWidth(),
            text = localizedString(Res.string.support_developer),
            onClick = onOpenSheetClick
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SupportProductsBottomSheet(
    products: List<DonationProduct>,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedIndex by remember { mutableIntStateOf(-1) }

    val options = remember(products) {
        if (products.isNotEmpty()) {
            products.map { product ->
                Triple(
                    product.id,
                    getSupportTierName(product.id),
                    product.price
                )
            }
        } else {
            supportTierIds.map { id ->
                Triple(id, getSupportTierName(id), "N/A")
            }
        }
    }

    BottomSheetDs(onDismiss = onDismiss) {
        Text(
            text = localizedString(Res.string.support_developer),
            style = Theme.textStyle.label.medium,
            color = Theme.color.primary.shadePrimary
        )
        Text(
            text = localizedString(Res.string.support_description),
            style = Theme.textStyle.label.medium,
            color = Theme.color.semantic.shadeTertiary
        )
        Spacer(modifier = Modifier.height(16.dp))
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            options.forEachIndexed { index, (_, nameRes, price) ->
                CheckboxItem(
                    text = localizedString(nameRes),
                    description = price,
                    isChecked = selectedIndex == index,
                    onCheckedChange = { checked ->
                        if (checked) selectedIndex = index
                    },
                    backgroundColor = Theme.color.surfaces.surfaceLow
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            PrimaryButton(
                modifier = Modifier.fillMaxWidth(),
                isEnabled = selectedIndex in options.indices,
                text = localizedString(Res.string.confirm),
                onClick = {
                    options.getOrNull(selectedIndex)?.let { (productId, _, _) ->
                        onConfirm(productId)
                    }
                }
            )
        }
    }
}

private fun getSupportTierName(id: String): StringResource = when (id) {
    "support_1" -> Res.string.support_1
    "support_5" -> Res.string.support_2
    "support_10" -> Res.string.support_3
    "support_25" -> Res.string.support_4
    "support_100" -> Res.string.support_5
    else -> Res.string.support_developer
}

@Composable
private fun StaggeredSupportItem(
    index: Int,
    isVisible: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val animatedProgress = remember { Animatable(0f) }

    LaunchedEffect(isVisible) {
        if (isVisible) {
            delay(index * 60L)
            animatedProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = 380,
                    easing = FastOutSlowInEasing
                )
            )
        }
    }

    Box(
        modifier = modifier.graphicsLayer {
            alpha = animatedProgress.value
            translationY = (1f - animatedProgress.value) * 28.dp.toPx()
        }
    ) {
        content()
    }
}
