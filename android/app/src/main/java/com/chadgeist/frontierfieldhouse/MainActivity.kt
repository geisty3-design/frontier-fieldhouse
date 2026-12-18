package com.chadgeist.frontierfieldhouse

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.chadgeist.frontierfieldhouse.data.FieldhouseRepository
import com.chadgeist.frontierfieldhouse.data.FieldhouseSeedAndCodec
import com.chadgeist.frontierfieldhouse.network.AppUpdater
import com.chadgeist.frontierfieldhouse.ui.FrontierFieldhouseScreen
import com.chadgeist.frontierfieldhouse.ui.theme.FrontierFieldhouseTheme
import com.chadgeist.frontierfieldhouse.util.AutopilotUpdateScheduler
import java.time.LocalDate

class MainActivity : ComponentActivity() {

    companion object {
        const val ACTION_LOG_CONTACT = "com.chadgeist.frontierfieldhouse.ACTION_LOG_CONTACT"
        const val ACTION_RULE_CHECKER = "com.chadgeist.frontierfieldhouse.ACTION_RULE_CHECKER"
    }

    private var launchShortcutAction by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val repository = FieldhouseRepository(applicationContext)
        launchShortcutAction = extractShortcutAction(intent)

        // Schedule 12-hour Wi-Fi background OTA update checks automatically
        AutopilotUpdateScheduler.syncSchedule(
            applicationContext,
            AppUpdater.isAutoCheckEnabled(applicationContext)
        )

        setContent {
            var appState by mutableStateOf(repository.loadState())
            var statusBanner by mutableStateOf<String?>(null)

            val exportLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.CreateDocument("application/json")
            ) { uri ->
                if (uri != null) {
                    try {
                        contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(FieldhouseSeedAndCodec.encodeToJson(appState).toByteArray())
                        }
                        statusBanner = "Exported Frontier Fieldhouse JSON backup"
                    } catch (_: Exception) {
                        statusBanner = "Could not write JSON backup file"
                    }
                }
            }

            val importLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.OpenDocument()
            ) { uri ->
                if (uri != null) {
                    try {
                        val raw = contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                        if (!raw.isNullOrBlank()) {
                            val restored = FieldhouseSeedAndCodec.decodeFromJson(raw)
                            appState = repository.saveState(restored)
                            statusBanner = "Restored Frontier Fieldhouse JSON backup"
                        }
                    } catch (_: Exception) {
                        statusBanner = "Invalid JSON backup file"
                    }
                }
            }

            FrontierFieldhouseTheme {
                FrontierFieldhouseScreen(
                    state = appState,
                    shortcutAction = launchShortcutAction,
                    onConsumeShortcutAction = { launchShortcutAction = null },
                    onUpdateState = { updated ->
                        appState = repository.saveState(updated)
                    },
                    onExportBackup = {
                        exportLauncher.launch("frontier-fieldhouse-backup-${LocalDate.now()}.json")
                    },
                    onImportBackup = {
                        importLauncher.launch(arrayOf("application/json", "*/*"))
                    },
                    onResetDemoData = {
                        appState = repository.resetToDemoSeed()
                        statusBanner = "Restored pre-seeded Frontier District & Troop 377 demo data"
                    },
                    externalToast = statusBanner,
                    onClearExternalToast = { statusBanner = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        launchShortcutAction = extractShortcutAction(intent)
    }

    private fun extractShortcutAction(intent: Intent?): String? {
        return when (intent?.action) {
            ACTION_LOG_CONTACT -> ACTION_LOG_CONTACT
            ACTION_RULE_CHECKER -> ACTION_RULE_CHECKER
            else -> null
        }
    }
}
