package com.chadgeist.frontierfieldhouse.wear.sync

import android.content.Context
import com.chadgeist.frontierfieldhouse.wear.data.WearFieldhouseStore
import com.chadgeist.frontierfieldhouse.wear.data.WearOutboxAction
import com.google.android.gms.wearable.DataEvent
import com.google.android.gms.wearable.DataEventBuffer
import com.google.android.gms.wearable.DataMapItem
import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.PutDataMapRequest
import com.google.android.gms.wearable.Wearable
import com.google.android.gms.wearable.WearableListenerService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject

object WearSyncClient {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun dispatchActionToPhone(context: Context, action: WearOutboxAction) {
        val appCtx = context.applicationContext
        val outbox = WearFieldhouseStore.enqueueOutboxAction(appCtx, action)
        scope.launch {
            pushOutboxAndDirectMessage(appCtx, action, outbox)
        }
    }

    fun requestFullSyncFromPhone(context: Context, onResult: ((Boolean, String) -> Unit)? = null) {
        val appCtx = context.applicationContext
        scope.launch {
            try {
                // 1. Pull latest DataItem snapshot if already cached in Wearable Data Layer
                val dataItems = Wearable.getDataClient(appCtx).dataItems.await()
                var pulledCached = false
                try {
                    for (item in dataItems) {
                        if (item.uri.path == WearFieldhouseStore.PATH_WATCH_SNAPSHOT) {
                            val dataMap = DataMapItem.fromDataItem(item).dataMap
                            val json = dataMap.getString("payload_json")
                            val phoneLabel = dataMap.getString("phone_name") ?: "Pixel 10 Pro XL"
                            if (!json.isNullOrBlank()) {
                                WearFieldhouseStore.applyIncomingPhoneSnapshot(appCtx, json, phoneLabel)
                                pulledCached = true
                            }
                        }
                    }
                } finally {
                    dataItems.release()
                }

                // 2. Ping connected phone node(s) for fresh live snapshot + flush any queued outbox
                val nodes = Wearable.getNodeClient(appCtx).connectedNodes.await()
                val outbox = WearFieldhouseStore.loadOutbox(appCtx)
                if (outbox.isNotEmpty()) {
                    publishOutboxDataItem(appCtx, outbox)
                }

                if (nodes.isNotEmpty()) {
                    val reqJson = JSONObject().apply {
                        put("id", "wact-req-${System.currentTimeMillis()}")
                        put("type", "REQUEST_SYNC")
                        put("createdEpochMs", System.currentTimeMillis())
                        put("payload", JSONObject())
                    }.toString().toByteArray(Charsets.UTF_8)

                    nodes.forEach { node ->
                        Wearable.getMessageClient(appCtx)
                            .sendMessage(node.id, WearFieldhouseStore.PATH_WATCH_ACTION, reqJson)
                            .await()
                    }
                    val nodeName = nodes.first().displayName.ifBlank { "Pixel 10 Pro XL" }
                    val cur = WearFieldhouseStore.loadSnapshot(appCtx)
                    if (cur.connectedPhoneName != nodeName) {
                        WearFieldhouseStore.saveSnapshot(appCtx, cur.copy(connectedPhoneName = nodeName))
                    }
                    onResult?.invoke(true, "Synced with $nodeName")
                } else if (pulledCached) {
                    onResult?.invoke(true, "Loaded cached Data Layer snapshot")
                } else {
                    onResult?.invoke(false, "Offline — outbox queued (${outbox.size})")
                }
            } catch (_: Exception) {
                onResult?.invoke(false, "Standalone offline mode active")
            }
        }
    }

    private suspend fun publishOutboxDataItem(context: Context, outbox: List<WearOutboxAction>) {
        runCatching {
            val putReq = PutDataMapRequest.create(WearFieldhouseStore.PATH_WATCH_OUTBOX).apply {
                dataMap.putString("outbox_json", WearFieldhouseStore.encodeOutboxJson(outbox))
                dataMap.putLong("timestamp_ms", System.currentTimeMillis())
            }.asPutDataRequest().setUrgent()
            Wearable.getDataClient(context).putDataItem(putReq).await()
        }
    }

    private suspend fun pushOutboxAndDirectMessage(
        context: Context,
        singleAction: WearOutboxAction,
        fullOutbox: List<WearOutboxAction>
    ) {
        // Persist in DataClient so out-of-range actions sync automatically when back in range
        publishOutboxDataItem(context, fullOutbox)

        // Also send immediate low-latency MessageClient packet if phone is nearby right now
        runCatching {
            val nodes = Wearable.getNodeClient(context).connectedNodes.await()
            if (nodes.isNotEmpty()) {
                val msgBytes = JSONObject().apply {
                    put("id", singleAction.id)
                    put("type", singleAction.type)
                    put("createdEpochMs", singleAction.createdEpochMs)
                    put("payload", singleAction.payload)
                }.toString().toByteArray(Charsets.UTF_8)

                nodes.forEach { node ->
                    Wearable.getMessageClient(context)
                        .sendMessage(node.id, WearFieldhouseStore.PATH_WATCH_ACTION, msgBytes)
                        .await()
                }
            }
        }
    }
}

class WearDataListenerService : WearableListenerService() {

    override fun onDataChanged(dataEvents: DataEventBuffer) {
        for (event in dataEvents) {
            if (event.type == DataEvent.TYPE_CHANGED &&
                event.dataItem.uri.path == WearFieldhouseStore.PATH_WATCH_SNAPSHOT
            ) {
                val dataMap = DataMapItem.fromDataItem(event.dataItem).dataMap
                val payloadJson = dataMap.getString("payload_json")
                val phoneName = dataMap.getString("phone_name") ?: "Pixel 10 Pro XL"
                if (!payloadJson.isNullOrBlank()) {
                    WearFieldhouseStore.applyIncomingPhoneSnapshot(
                        applicationContext,
                        payloadJson,
                        phoneName
                    )
                }
            }
        }
    }

    override fun onMessageReceived(messageEvent: MessageEvent) {
        when (messageEvent.path) {
            WearFieldhouseStore.PATH_WATCH_SNAPSHOT -> {
                val raw = messageEvent.data.toString(Charsets.UTF_8)
                if (raw.isNotBlank()) {
                    WearFieldhouseStore.applyIncomingPhoneSnapshot(
                        applicationContext,
                        raw,
                        "Pixel 10 Pro XL"
                    )
                }
            }
            WearFieldhouseStore.PATH_PHONE_ACK -> {
                runCatching {
                    val obj = JSONObject(messageEvent.data.toString(Charsets.UTF_8))
                    val arr: JSONArray? = obj.optJSONArray("ackedIds")
                    if (arr != null) {
                        val ids = (0 until arr.length()).map { arr.optString(it) }.toSet()
                        WearFieldhouseStore.pruneAckedActions(applicationContext, ids)
                    }
                }
            }
        }
    }
}
