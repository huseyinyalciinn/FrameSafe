package com.huseyindev.framesafe

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.huseyindev.framesafe.data.model.ComfortMode
import com.huseyindev.framesafe.data.session.GameSessionNotificationController
import com.huseyindev.framesafe.ui.ExternalLaunchCommand
import com.huseyindev.framesafe.ui.FrameSafeRoot
import com.huseyindev.framesafe.ui.MainViewModel
import com.huseyindev.framesafe.ui.theme.FrameSafeTheme
import kotlinx.coroutines.flow.MutableStateFlow
import java.util.concurrent.atomic.AtomicLong

class MainActivity : ComponentActivity() {

    private val commandIdCounter = AtomicLong(1L)
    private val pendingCommandFlow = MutableStateFlow<ExternalLaunchCommand?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        if (savedInstanceState == null) {
            parseExternalCommand(intent)?.let { pendingCommandFlow.value = it }
        }
        val container = (application as FrameSafeApp).container

        setContent {
            val mainViewModel: MainViewModel = viewModel(
                factory = MainViewModel.factory(container)
            )
            val uiState by mainViewModel.uiState.collectAsState()
            FrameSafeTheme(eliteTheme = uiState.preferences.eliteTheme) {
                val externalCommand by pendingCommandFlow.collectAsState()
                FrameSafeRoot(
                    viewModel = mainViewModel,
                    container = container,
                    externalCommand = externalCommand,
                    onConsumeExternalCommand = { consumedId ->
                        if (pendingCommandFlow.value?.id == consumedId) {
                            pendingCommandFlow.value = null
                        }
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        parseExternalCommand(intent)?.let { pendingCommandFlow.value = it }
    }

    private fun parseExternalCommand(intent: Intent?): ExternalLaunchCommand? {
        if (intent == null) return null

        val directLaunchGameId = intent
            .getStringExtra(GameSessionNotificationController.EXTRA_DIRECT_LAUNCH_GAME_ID)
            ?.takeIf { it.isNotBlank() }
        if (directLaunchGameId != null) {
            return ExternalLaunchCommand.DirectLaunchGame(
                id = commandIdCounter.getAndIncrement(),
                gameId = directLaunchGameId
            )
        }

        val openGameId = intent
            .getStringExtra(GameSessionNotificationController.EXTRA_OPEN_GAME_ID)
            ?.takeIf { it.isNotBlank() }
        if (openGameId != null) {
            val modeName = intent.getStringExtra(GameSessionNotificationController.EXTRA_OPEN_MODE)
            val mode = modeName?.let { raw ->
                runCatching { ComfortMode.valueOf(raw) }.getOrNull()
            }
            return ExternalLaunchCommand.OpenGameRecipe(
                id = commandIdCounter.getAndIncrement(),
                gameId = openGameId,
                modeOverride = mode
            )
        }

        if (intent.getBooleanExtra(GameSessionNotificationController.EXTRA_OPEN_QUICK_PICKER, false)) {
            return ExternalLaunchCommand.OpenQuickPicker(
                id = commandIdCounter.getAndIncrement()
            )
        }

        if (intent.getBooleanExtra(GameSessionNotificationController.EXTRA_OPEN_SESSION_REPORT, false)) {
            return ExternalLaunchCommand.OpenSessionReport(
                id = commandIdCounter.getAndIncrement()
            )
        }

        return null
    }
}
