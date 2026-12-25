package dev.sayed.mehrabalmomen.presentation.screen.support

import dev.sayed.mehrabalmomen.design_system.component.ToastDetails

sealed interface SupportEffect {
    data class ShowToast(val toastDetails: ToastDetails) : SupportEffect
    data class OpenUrl(val url: String) : SupportEffect
    data class LaunchBilling(val productId: String) : SupportEffect
    data object NavigateBack : SupportEffect
}
