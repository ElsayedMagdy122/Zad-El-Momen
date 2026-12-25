package dev.sayed.mehrabalmomen.presentation.screen.support

interface SupportInteractionListener {
    fun onBackClick()
    fun onCopyNumberClick(number: String)
    fun onPaypalClick()
    fun onOpenPlayBillingSheet()
    fun onDismissPlayBillingSheet()
    fun onDonateClick(productId: String)
}
