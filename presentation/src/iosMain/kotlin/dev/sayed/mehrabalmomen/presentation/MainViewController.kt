package dev.sayed.mehrabalmomen.presentation

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.window.ComposeUIViewController
import dev.sayed.mehrabalmomen.data.di.dataModule
import dev.sayed.mehrabalmomen.domain.di.domainModule
import dev.sayed.mehrabalmomen.domain.repository.reminders.ReminderSchedulerRepository
import dev.sayed.mehrabalmomen.domain.repository.settings.SettingsRepository
import dev.sayed.mehrabalmomen.domain.usecase.PrayerSchedulingUseCase
import dev.sayed.mehrabalmomen.presentation.di.presentationModule
import dev.sayed.mehrabalmomen.presentation.di.presentationPlatformModule
import dev.sayed.mehrabalmomen.presentation.navigation.AppNavigation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import org.koin.core.context.startKoin
import platform.UIKit.UIViewController

private object IosAppDependencies : KoinComponent {
    val settingsRepository: SettingsRepository by inject()
    val prayerSchedulingUseCase: PrayerSchedulingUseCase by inject()
    val reminderSchedulerRepository: ReminderSchedulerRepository by inject()
}

private var isKoinStarted = false

private fun ensureKoinStarted() {
    if (isKoinStarted) return
    try {
        startKoin {
            modules(presentationModule, presentationPlatformModule, domainModule, *dataModule.toTypedArray())
        }
        isKoinStarted = true
    } catch (_: Exception) {
        isKoinStarted = true
    }
}

fun createMainViewController(): UIViewController = ComposeUIViewController {
    ensureKoinStarted()

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            try {
                IosAppDependencies.prayerSchedulingUseCase.rescheduleTodayPrayerAlarms()
                IosAppDependencies.reminderSchedulerRepository.rescheduleAll()
            } catch (e: Exception) {
                println("MainViewController: Failed to reschedule alarms on launch: ${e.message}")
            }
        }
    }

    AppNavigation(settingsRepository = IosAppDependencies.settingsRepository)
}
