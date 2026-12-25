package dev.sayed.mehrabalmomen.data.platform.system

import dev.sayed.mehrabalmomen.domain.repository.platform.DeviceInfoProvider
import platform.UIKit.UIDevice

class IosDeviceInfoProvider : DeviceInfoProvider {
    override fun getManufacturer(): String {
        return "Apple"
    }

    override fun getDeviceModel(): String {
        return "Apple ${UIDevice.currentDevice.model}"
    }

    override fun getOsVersion(): String {
        return "iOS ${UIDevice.currentDevice.systemVersion}"
    }

    override fun getDeviceId(): String {
        return UIDevice.currentDevice.identifierForVendor?.UUIDString ?: "ios_device"
    }

    override fun getAppVersion(): String {
        return platform.Foundation.NSBundle.mainBundle.objectForInfoDictionaryKey("CFBundleShortVersionString") as? String ?: "1.2.0"
    }
}
