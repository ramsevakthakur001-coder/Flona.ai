package com.flona.ai

import android.Manifest
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.flona.ai.data.AppSettings
import com.flona.ai.data.SettingsStore
import com.flona.ai.ui.ChatScreen
import com.flona.ai.ui.ChatViewModel
import com.flona.ai.ui.ConfirmationDialog
import com.flona.ai.ui.HomeScreen
import com.flona.ai.ui.SettingsScreen
import com.flona.ai.ui.theme.FlonaTheme
import com.flona.ai.voice.VoiceManager
import com.flona.ai.voice.WakeWordService

class MainActivity : ComponentActivity() {
    private val settingsStore by lazy { SettingsStore(this) }
    private var wakeTrigger by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        VoiceManager.init(this)
        handleIntent(intent)

        setContent {
            val ctx = LocalContext.current
            val settings by settingsStore.settings.collectAsStateWithLifecycle(initialValue = AppSettings())
            val chat: ChatViewModel = viewModel()

            val permissions = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { }
            LaunchedEffect(Unit) {
                permissions.launch(arrayOf(
                    Manifest.permission.RECORD_AUDIO,
                    Manifest.permission.CALL_PHONE,
                    Manifest.permission.POST_NOTIFICATIONS
                ))
            }
            LaunchedEffect(settings.wakeWord) {
                if (settings.wakeWord) WakeWordService.start(ctx) else WakeWordService.stop(ctx)
            }

            FlonaTheme(light = settings.theme == "light") {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    val nav = rememberNavController()
                    NavHost(navController = nav, startDestination = "home") {
                        composable("home") {
                            HomeScreen(
                                chat = chat,
                                wakeTrigger = wakeTrigger,
                                onChat = { nav.navigate("chat") },
                                onSettings = { nav.navigate("settings") }
                            )
                        }
                        composable("chat") { ChatScreen(chat = chat, onBack = { nav.popBackStack() }) }
                        composable("settings") { SettingsScreen(chat = chat, onBack = { nav.popBackStack() }) }
                    }
                    ConfirmationDialog()
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent?.getBooleanExtra("voice", false) == true) wakeTrigger++
    }
}
