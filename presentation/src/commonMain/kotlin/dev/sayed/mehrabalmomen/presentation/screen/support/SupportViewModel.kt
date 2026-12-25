package dev.sayed.mehrabalmomen.presentation.screen.support

import androidx.lifecycle.viewModelScope
import dev.sayed.mehrabalmomen.design_system.base.UiText as DesignUiText
import dev.sayed.mehrabalmomen.design_system.component.ToastDetails
import dev.sayed.mehrabalmomen.domain.billing.BillingEvent
import dev.sayed.mehrabalmomen.domain.billing.BillingService
import dev.sayed.mehrabalmomen.presentation.base.BaseViewModel
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import zadelmomen.presentation.generated.resources.Res
import zadelmomen.presentation.generated.resources.ic_check_circle
import zadelmomen.presentation.generated.resources.support_number_copied
import zadelmomen.presentation.generated.resources.thank_you_for_support

class SupportViewModel(
    private val billingService: BillingService
) : BaseViewModel<SupportUiState, SupportEffect>(SupportUiState()), SupportInteractionListener {

    init {
        observeBillingState()
        observeBillingEvents()
        billingService.refresh()
    }

    private fun observeBillingState() {
        billingService.products.onEach { productsList ->
            updateState { it.copy(products = productsList) }
        }.launchIn(viewModelScope)

        billingService.isBillingConnected.onEach { isConnected ->
            updateState { it.copy(isBillingConnected = isConnected) }
        }.launchIn(viewModelScope)
    }

    private fun observeBillingEvents() {
        billingService.events.onEach { event ->
            when (event) {
                BillingEvent.Success -> {
                    sendEffect(
                        SupportEffect.ShowToast(
                            ToastDetails(
                                title = DesignUiText.ResString(Res.string.thank_you_for_support),
                                message = DesignUiText.ResString(Res.string.thank_you_for_support),
                                icon = Res.drawable.ic_check_circle
                            )
                        )
                    )
                }
                else -> {}
            }
        }.launchIn(viewModelScope)
    }

    override fun onBackClick() {
        sendEffect(SupportEffect.NavigateBack)
    }

    override fun onCopyNumberClick(number: String) {
        sendEffect(
            SupportEffect.ShowToast(
                ToastDetails(
                    title = DesignUiText.ResString(Res.string.support_number_copied),
                    message = DesignUiText.DynamicString(number),
                    icon = Res.drawable.ic_check_circle
                )
            )
        )
    }

    override fun onPaypalClick() {
        sendEffect(SupportEffect.OpenUrl(screenState.value.paypalUrl))
    }

    override fun onOpenPlayBillingSheet() {
        updateState { it.copy(showPlayBillingSheet = true) }
    }

    override fun onDismissPlayBillingSheet() {
        updateState { it.copy(showPlayBillingSheet = false) }
    }

    override fun onDonateClick(productId: String) {
        updateState { it.copy(showPlayBillingSheet = false) }
        sendEffect(SupportEffect.LaunchBilling(productId))
    }

    fun donateViaBilling(activity: Any, productId: String) {
        billingService.donate(activity, productId)
    }
}
