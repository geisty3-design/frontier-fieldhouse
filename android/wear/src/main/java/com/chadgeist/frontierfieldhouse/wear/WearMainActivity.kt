package com.chadgeist.frontierfieldhouse.wear

import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.chadgeist.frontierfieldhouse.wear.data.WearFieldhouseStore
import com.chadgeist.frontierfieldhouse.wear.data.WearOutboxAction
import com.chadgeist.frontierfieldhouse.wear.sync.WearSyncClient
import com.chadgeist.frontierfieldhouse.wear.ui.WearFieldhouseApp
import org.json.JSONObject

class WearMainActivity : ComponentActivity() {

    companion object {
        const val EXTRA_TILE_ROUTE = "ffh_tile_route"
    }

    private var pendingTileRoute by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleIncomingIntent(intent)
        WearSyncClient.requestFullSyncFromPhone(applicationContext)

        setContent {
            WearFieldhouseApp(
                initialRoute = pendingTileRoute,
                onConsumeInitialRoute = { pendingTileRoute = null },
                onSetKeepScreenOn = { keepOn ->
                    if (keepOn) {
                        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    } else {
                        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    }
                }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        val route = intent?.getStringExtra(EXTRA_TILE_ROUTE)?.trim().orEmpty()
        if (route == "thunder") {
            val now = System.currentTimeMillis()
            val cur = WearFieldhouseStore.loadSnapshot(applicationContext)
            WearFieldhouseStore.saveSnapshot(
                applicationContext,
                cur.copy(lastThunderEpochMs = now)
            )
            WearSyncClient.dispatchActionToPhone(
                applicationContext,
                WearOutboxAction(
                    id = "wact-th-$now",
                    type = "THUNDER_HOLD_RESET",
                    createdEpochMs = now,
                    payload = JSONObject().put("epochMs", now)
                )
            )
            pendingTileRoute = "timers"
        } else if (route == "voice") {
            pendingTileRoute = "units"
        } else if (route in setOf("units", "timers", "scorer", "rollcall", "bells")) {
            pendingTileRoute = route
        }
    }
}
