package dev.sayed.mehrabalmomen.presentation.screen.onBoarding.permissions

import androidx.lifecycle.viewModelScope
import zadelmomen.presentation.generated.resources.Res
import zadelmomen.presentation.generated.resources.error
import zadelmomen.presentation.generated.resources.location_services_disabled
import zadelmomen.presentation.generated.resources.no_internet_connection
import zadelmomen.presentation.generated.resources.ic_close_circle
import dev.sayed.mehrabalmomen.design_system.component.ToastDetails
import dev.sayed.mehrabalmomen.design_system.base.UiText as DesignUiText
import dev.sayed.mehrabalmomen.domain.repository.location.LocationRepository
import dev.sayed.mehrabalmomen.domain.repository.network.NetworkConnectionRepository
import dev.sayed.mehrabalmomen.domain.repository.platform.PermissionProvider
import dev.sayed.mehrabalmomen.domain.repository.settings.SettingsRepository
import dev.sayed.mehrabalmomen.domain.usecase.PrayerSchedulingUseCase
import dev.sayed.mehrabalmomen.presentation.base.BaseViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class PermissionsViewModel(
    private val locationRepository: LocationRepository,
    private val settingsRepository: SettingsRepository,
    private val networkConnectionRepository: NetworkConnectionRepository,
    private val permissionProvider: PermissionProvider,
    private val prayerSchedulingUseCase: PrayerSchedulingUseCase
) : BaseViewModel<PermissionsUiState, PermissionsEffect>(PermissionsUiState()), PermissionsInteractionListener {

    private var hasScheduledAlarms = false
    private var schedulingJob: Job? = null

    override fun onClickAllowLocationAccess() {
        if (permissionProvider.hasLocationPermission()) {
            sendEffect(PermissionsEffect.RequestEnableGps)
        } else {
            sendEffect(PermissionsEffect.RequestLocationPermission)
        }
    }

    override fun onClickAllowNotificationAccess() {
        sendEffect(PermissionsEffect.RequestNotificationPermission)
    }

    override fun onClickAllowAlarmAccess() {
        sendEffect(PermissionsEffect.RequestAlarmPermission)
    }

    override fun onClickAllowBackgroundAccess() {
        sendEffect(PermissionsEffect.RequestBackgroundPermission)
    }

    override fun onClickNext() {
        viewModelScope.launch {
            schedulingJob?.join()
            if (!hasScheduledAlarms) {
                schedulePrayerAlarmsNow()
            }
            settingsRepository.setOnboardingComplete()
            sendEffect(PermissionsEffect.NavigateToHome)
        }
    }

    fun onNotificationPermissionGranted() {
        updateState { it.copy(isNotificationPermissionGranted = true) }
        checkIfAllPermissionsGranted()
    }

    fun updateInitialPermissions() {
        viewModelScope.launch {
            val savedLocation = settingsRepository.observeLocation().first()
            val hasSavedLocation = savedLocation.latitude != 0.0 && savedLocation.longitude != 0.0
            val isLocationGranted = permissionProvider.hasLocationPermission() && hasSavedLocation

            updateState {
                it.copy(
                    isLocationPermissionGranted = isLocationGranted,
                    isNotificationPermissionGranted = permissionProvider.hasNotificationPermission(),
                    isAlarmPermissionGranted = permissionProvider.canScheduleExactAlarms(),
                    isBackgroundPermissionGranted = permissionProvider.isIgnoringBatteryOptimizations(),
                    isNotificationPermissionRequired = permissionProvider.isNotificationPermissionRequired(),
                    isAlarmPermissionRequired = permissionProvider.isExactAlarmPermissionRequired()
                )
            }
            checkIfAllPermissionsGranted()
        }
    }

    private fun checkIfAllPermissionsGranted() {
        val state = screenState.value
        val isLocationOk = state.isLocationPermissionGranted && !state.isLocationLoading
        val isNotificationOk = !state.isNotificationPermissionRequired || state.isNotificationPermissionGranted
        val isAlarmOk = !state.isAlarmPermissionRequired || state.isAlarmPermissionGranted
        val isBackgroundOk = state.isBackgroundPermissionGranted

        val allGranted = isLocationOk && isNotificationOk && isAlarmOk && isBackgroundOk

        updateState { it.copy(isButtonEnabled = allGranted) }

        if (allGranted && !hasScheduledAlarms && schedulingJob?.isActive != true) {
            schedulingJob = viewModelScope.launch {
                schedulePrayerAlarmsNow()
            }
        } else if (!allGranted) {
            hasScheduledAlarms = false
        }
    }

    private suspend fun schedulePrayerAlarmsNow() {
        try {
            prayerSchedulingUseCase.rescheduleTodayPrayerAlarms()
            hasScheduledAlarms = true
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            hasScheduledAlarms = false
        }
    }

    fun onLocationGranted() {
        sendEffect(PermissionsEffect.RequestEnableGps)
    }

    fun onGpsEnabled() {
        viewModelScope.launch {
            handleLocationPermissionGranted()
        }
    }

    fun onGpsDenied() {
        updateState {
            it.copy(
                isLocationPermissionGranted = false,
                isLocationLoading = false
            )
        }
        sendEffect(
            PermissionsEffect.ShowToast(
                ToastDetails(
                    title = DesignUiText.ResString(Res.string.error),
                    message = DesignUiText.ResString(Res.string.location_services_disabled),
                    icon = Res.drawable.ic_close_circle
                )
            )
        )
        checkIfAllPermissionsGranted()
    }

    private suspend fun handleLocationPermissionGranted() {
        updateState { it.copy(isLocationLoading = true) }
        checkIfAllPermissionsGranted()
        try {
            val isNetworkAvailable = networkConnectionRepository.isCurrentlyConnected()
            if (!isNetworkAvailable) {
                sendEffect(PermissionsEffect.ShowToast(ToastDetails(
                    title = DesignUiText.ResString(Res.string.error),
                    message = DesignUiText.ResString(Res.string.no_internet_connection),
                    icon = Res.drawable.ic_close_circle
                )))
                updateState { it.copy(isLocationLoading = false, isLocationPermissionGranted = false) }
                checkIfAllPermissionsGranted()
                return
            }

            val location = locationRepository.getLocation()
            settingsRepository.saveLocation(location)
            updateState {
                it.copy(
                    isLocationLoading = false,
                    isLocationPermissionGranted = true
                )
            }
            checkIfAllPermissionsGranted()
        } catch (e: Exception) {
            updateState { it.copy(isLocationLoading = false, isLocationPermissionGranted = false) }
            sendEffect(PermissionsEffect.ShowToast(ToastDetails(
                title = DesignUiText.ResString(Res.string.error),
                message = DesignUiText.ResString(Res.string.error),
                icon = Res.drawable.ic_close_circle
            )))
            checkIfAllPermissionsGranted()
        }
    }

    fun onLocationDenied() {
        updateState {
            it.copy(
                isLocationPermissionGranted = false,
                isLocationLoading = false
            )
        }
        checkIfAllPermissionsGranted()
    }
}
