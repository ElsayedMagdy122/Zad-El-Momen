package dev.sayed.mehrabalmomen.data.platform.system

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import android.provider.Settings
import dev.sayed.mehrabalmomen.domain.repository.platform.DeviceInfoProvider
import java.security.MessageDigest

/**
 * Android implementation of [DeviceInfoProvider].
 */
class AndroidDeviceInfoProvider(
    private val context: Context
) : DeviceInfoProvider {
    override fun getManufacturer(): String {
        return Build.MANUFACTURER ?: "default"
    }

    override fun getDeviceModel(): String {
        return "${Build.MANUFACTURER} ${Build.MODEL}"
    }

    override fun getOsVersion(): String {
        return "${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})"
    }

    @SuppressLint("HardwareIds")
    override fun getDeviceId(): String {
        val androidId = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ANDROID_ID
        ) ?: "android_${Build.ID}"
        return androidId.toSHA256()
    }

    override fun getAppVersion(): String {
        return try {
            val pInfo = context.packageManager.getPackageInfo(context.packageName, 0)
            pInfo.versionName ?: "1.2.0"
        } catch (_: Exception) {
            "1.2.0"
        }
    }

    private fun String.toSHA256(): String {
        val bytes = MessageDigest
            .getInstance("SHA-256")
            .digest(this.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
