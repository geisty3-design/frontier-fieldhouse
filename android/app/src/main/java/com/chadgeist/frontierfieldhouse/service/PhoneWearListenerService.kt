package com.chadgeist.frontierfieldhouse.service

import com.chadgeist.frontierfieldhouse.util.PhoneWearSyncBridge
import com.google.android.gms.wearable.DataEvent
import com.google.android.gms.wearable.DataEventBuffer
import com.google.android.gms.wearable.DataMapItem
import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.WearableListenerService
import org.json.JSONArray
import org.json.JSONObject

class PhoneWearListenerService : WearableListenerService() {

    override fun onDataChanged(dataEvents: DataEventBuffer) {
        val batch = mutableListOf<JSONObject>()
        for (event in dataEvents) {
            if (event.type == DataEvent.TYPE_CHANGED &&
                event.dataItem.uri.path == PhoneWearSyncBridge.PATH_WATCH_OUTBOX
            ) {
                val dataMap = DataMapItem.fromDataItem(event.dataItem).dataMap
                val watchVer = dataMap.getString("watch_version")
                if (!watchVer.isNullOrBlank()) {
                    PhoneWearSyncBridge.recordWatchVersion(applicationContext, watchVer)
                }
                val outboxRaw = dataMap.getString("outbox_json")
                if (!outboxRaw.isNullOrBlank()) {
                    runCatching {
                        val arr = JSONArray(outboxRaw)
                        for (i in 0 until arr.length()) {
                            batch.add(arr.getJSONObject(i))
                        }
                    }
                }
            }
        }
        if (batch.isNotEmpty()) {
            PhoneWearSyncBridge.handleIncomingWatchActionsBatch(applicationContext, batch)
        }
    }

    override fun onMessageReceived(messageEvent: MessageEvent) {
        if (messageEvent.path == PhoneWearSyncBridge.PATH_WATCH_ACTION) {
            runCatching {
                val raw = messageEvent.data.toString(Charsets.UTF_8)
                if (raw.isNotBlank()) {
                    val obj = JSONObject(raw)
                    PhoneWearSyncBridge.handleIncomingWatchActionsBatch(
                        context = applicationContext,
                        actions = listOf(obj),
                        sourceNodeId = messageEvent.sourceNodeId
                    )
                }
            }
        }
    }
}
