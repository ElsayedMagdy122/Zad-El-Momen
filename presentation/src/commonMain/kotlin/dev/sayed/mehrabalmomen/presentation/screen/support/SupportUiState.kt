package dev.sayed.mehrabalmomen.presentation.screen.support

import dev.sayed.mehrabalmomen.domain.billing.DonationProduct

data class SupportUiState(
    val vodafoneNumber: String = "01090035204",
    val paypalUrl: String = "https://paypal.me/sayedmagdy122",
    val products: List<DonationProduct> = emptyList(),
    val isBillingConnected: Boolean = false,
    val isLoading: Boolean = false,
    val showPlayBillingSheet: Boolean = false
)
