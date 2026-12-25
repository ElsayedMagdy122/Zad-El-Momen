package dev.sayed.mehrabalmomen.presentation.base

import androidx.compose.runtime.Composable
import dev.sayed.mehrabalmomen.domain.model.AppSettings
import platform.Foundation.NSUserDefaults

actual fun setAppLocale(language: AppSettings.Language) {
    NSUserDefaults.standardUserDefaults.setObject(listOf(language.code), forKey = "AppleLanguages")
    NSUserDefaults.standardUserDefaults.synchronize()
}

@Composable
actual fun ProvideAppLocale(
    language: AppSettings.Language,
    content: @Composable () -> Unit
) {
    content()
}
