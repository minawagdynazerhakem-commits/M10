package com.example.di

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.data.ai.FirebaseAiM10Service
import com.example.data.hardware.AndroidTelemetryProvider
import com.example.data.hardware.FileTransferEngine
import com.example.data.hardware.MediaProjectionController
import com.example.data.local.db.M10Database
import com.example.data.local.prefs.M10PreferencesStore
import com.example.data.network.MultiDeviceSessionManager
import com.example.data.repository.ActivityRepositoryImpl
import com.example.data.repository.AiHistoryRepositoryImpl
import com.example.data.repository.DeviceRepositoryImpl
import com.example.data.repository.TransferRepositoryImpl
import com.example.domain.ai.M10AiService
import com.example.domain.repository.ActivityRepository
import com.example.domain.repository.AiHistoryRepository
import com.example.domain.repository.DeviceRepository
import com.example.domain.repository.SettingsRepository
import com.example.domain.repository.TransferRepository
import com.example.security.TokenVault
import com.example.ui.viewmodel.M10AiViewModel
import com.example.ui.viewmodel.M10MainViewModel

class M10AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: M10Database by lazy { M10Database.build(appContext) }
    val tokenVault: TokenVault by lazy { TokenVault(appContext) }

    val deviceRepository: DeviceRepository by lazy { DeviceRepositoryImpl(database.deviceDao()) }
    val activityRepository: ActivityRepository by lazy { ActivityRepositoryImpl(database.activityDao()) }
    val transferRepository: TransferRepository by lazy { TransferRepositoryImpl(database.transferDao()) }
    val aiHistoryRepository: AiHistoryRepository by lazy { AiHistoryRepositoryImpl(database.aiHistoryDao()) }
    val settingsRepository: SettingsRepository by lazy { M10PreferencesStore(appContext) }

    val telemetryProvider: AndroidTelemetryProvider by lazy { AndroidTelemetryProvider(appContext) }
    val sessionManager: MultiDeviceSessionManager by lazy {
        MultiDeviceSessionManager(
            deviceRepository = deviceRepository,
            activityRepository = activityRepository,
            settingsRepository = settingsRepository,
            tokenVault = tokenVault
        )
    }
    val fileTransferEngine: FileTransferEngine by lazy {
        FileTransferEngine(
            context = appContext,
            sessionManager = sessionManager,
            transferRepository = transferRepository,
            activityRepository = activityRepository
        )
    }
    val mediaProjectionController: MediaProjectionController by lazy {
        MediaProjectionController(appContext)
    }
    val aiService: M10AiService by lazy { FirebaseAiM10Service() }
}

class M10ViewModelFactory(private val container: M10AppContainer) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(M10MainViewModel::class.java) -> {
                M10MainViewModel(
                    deviceRepository = container.deviceRepository,
                    activityRepository = container.activityRepository,
                    transferRepository = container.transferRepository,
                    settingsRepository = container.settingsRepository,
                    telemetryProvider = container.telemetryProvider,
                    sessionManager = container.sessionManager,
                    fileTransferEngine = container.fileTransferEngine,
                    mediaProjectionController = container.mediaProjectionController
                ) as T
            }
            modelClass.isAssignableFrom(M10AiViewModel::class.java) -> {
                M10AiViewModel(
                    aiService = container.aiService,
                    aiHistoryRepository = container.aiHistoryRepository,
                    deviceRepository = container.deviceRepository,
                    settingsRepository = container.settingsRepository,
                    telemetryProvider = container.telemetryProvider,
                    sessionManager = container.sessionManager
                ) as T
            }
            else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
