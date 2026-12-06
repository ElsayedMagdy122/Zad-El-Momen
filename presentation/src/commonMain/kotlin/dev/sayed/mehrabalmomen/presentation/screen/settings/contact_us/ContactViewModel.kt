package dev.sayed.mehrabalmomen.presentation.screen.settings.contact_us

import dev.sayed.mehrabalmomen.domain.repository.platform.DeviceInfoProvider
import dev.sayed.mehrabalmomen.presentation.base.BaseViewModel
import zadelmomen.presentation.generated.resources.Res
import zadelmomen.presentation.generated.resources.email_address
import zadelmomen.presentation.generated.resources.email_value
import zadelmomen.presentation.generated.resources.facebook_account
import zadelmomen.presentation.generated.resources.facebook_value
import zadelmomen.presentation.generated.resources.ic_email_send
import zadelmomen.presentation.generated.resources.ic_facebook
import zadelmomen.presentation.generated.resources.ic_youtube
import zadelmomen.presentation.generated.resources.youtube
import zadelmomen.presentation.generated.resources.youtube_value

class ContactViewModel(
    private val deviceInfoProvider: DeviceInfoProvider
) :
    BaseViewModel<ContactUsUiState, ContactEffect>(
        ContactUsUiState(
            items = listOf(
                ContactUsUiState.ContactItemUiState(
                    type = ContactType.EMAIL,
                    title = Res.string.email_address,
                    description = Res.string.email_value,
                    icon = Res.drawable.ic_email_send
                ),
                ContactUsUiState.ContactItemUiState(
                    type = ContactType.FACEBOOK,
                    title = Res.string.facebook_account,
                    description = Res.string.facebook_value,
                    icon = Res.drawable.ic_facebook
                ),
                ContactUsUiState.ContactItemUiState(
                    type = ContactType.YOUTUBE,
                    title = Res.string.youtube,
                    description = Res.string.youtube_value,
                    icon = Res.drawable.ic_youtube
                )
            )
        )
    ),
    ContactInteractionListener {

    override fun onContactClick(type: ContactType) {
        when (type) {
            ContactType.EMAIL -> {
                val subject = "Zad Al-Momen Support Inquiry"
                val body = "\n\n---\nApp Version: ${deviceInfoProvider.getAppVersion()}\nOS: ${deviceInfoProvider.getOsVersion()}\nDevice: ${deviceInfoProvider.getDeviceModel()}"
                val mailto = "mailto:help.zadelmomen@gmail.com?subject=${subject.replace(" ", "%20")}&body=${body.replace(" ", "%20").replace("\n", "%0A")}"
                sendEffect(
                    ContactEffect.OpenEmail(mailto)
                )
            }

            ContactType.FACEBOOK -> {
                sendEffect(
                    ContactEffect.OpenFacebook(
                        "https://www.facebook.com/profile.php?id=61573336992983"
                    )
                )
            }

            ContactType.YOUTUBE -> {
                sendEffect(
                    ContactEffect.OpenYoutube(
                        "https://www.youtube.com/@ZadElmomen-x9d"
                    )
                )
            }
        }
    }
}
