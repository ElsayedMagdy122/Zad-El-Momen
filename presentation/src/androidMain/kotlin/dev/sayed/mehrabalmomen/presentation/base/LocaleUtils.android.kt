package dev.sayed.mehrabalmomen.presentation.base

import android.content.ContextWrapper
import android.content.res.Configuration
import android.content.res.Resources
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import dev.sayed.mehrabalmomen.domain.model.AppSettings
import java.util.Locale

actual fun setAppLocale(language: AppSettings.Language) {
    val locale = Locale.forLanguageTag(language.code)
    Locale.setDefault(locale)
    val appLocale = LocaleListCompat.forLanguageTags(language.code)
    if (AppCompatDelegate.getApplicationLocales() != appLocale) {
        AppCompatDelegate.setApplicationLocales(appLocale)
    }
}

@Composable
actual fun ProvideAppLocale(
    language: AppSettings.Language,
    content: @Composable () -> Unit
) {
    val baseContext = LocalContext.current
    val baseConfiguration = LocalConfiguration.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val targetLocale = remember(language) { Locale.forLanguageTag(language.code) }

    val localizedConfiguration = remember(baseConfiguration, targetLocale) {
        Configuration(baseConfiguration).apply {
            setLocale(targetLocale)
            setLayoutDirection(targetLocale)
        }
    }

    val localizedContext = remember(baseContext, localizedConfiguration) {
        val configContext = baseContext.createConfigurationContext(localizedConfiguration)
        object : ContextWrapper(baseContext) {
            override fun getResources(): Resources = configContext.resources
        }
    }

    // Restore JVM default locale if an external Activity (e.g., Play Billing ProxyBillingActivity / WebView) resets it
    SideEffect {
        if (Locale.getDefault() != targetLocale) {
            Locale.setDefault(targetLocale)
        }
    }

    DisposableEffect(lifecycleOwner, targetLocale) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && Locale.getDefault() != targetLocale) {
                Locale.setDefault(targetLocale)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    CompositionLocalProvider(
        LocalConfiguration provides localizedConfiguration,
        LocalContext provides localizedContext
    ) {
        content()
    }
}
