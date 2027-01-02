package com.chadgeist.frontierfieldhouse.network

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.chadgeist.frontierfieldhouse.data.FieldhouseSeedAndCodec
import com.chadgeist.frontierfieldhouse.model.FieldhouseState
import com.chadgeist.frontierfieldhouse.model.UnitContactEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class CloudSyncAccount(
    val uid: String,
    val email: String,
    val displayName: String,
    val lastSyncedIso: String?
)

data class CloudSyncOutcome(
    val success: Boolean,
    val updatedState: FieldhouseState?,
    val pulledFromCloud: Boolean,
    val message: String
)

object CloudSyncManager {
    private const val PREFS_NAME = "frontier_fieldhouse_cloud_sync"
    private const val FIREBASE_API_KEY = "AIzaSyAdBuaovQNnrp9FbjeGQ_apDg4UqzDSLy0"
    private const val GCP_PROJECT_ID = "single-complex-h3x0l"
    private const val FIRESTORE_DB_ID = "frontier-fieldhouse-db"
    private const val AUTH_BRIDGE_URL =
        "https://frontier-fieldhouse.cloud.run/?nativeAuth=1"

    fun getConnectedAccount(context: Context): CloudSyncAccount? {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val uid = prefs.getString("uid", null) ?: return null
        val refresh = prefs.getString("refresh_token", null) ?: return null
        if (uid.isBlank() || refresh.isBlank()) return null
        return CloudSyncAccount(
            uid = uid,
            email = prefs.getString("email", "") ?: "",
            displayName = prefs.getString("display_name", "") ?: "",
            lastSyncedIso = prefs.getString("last_synced_iso", null)
        )
    }

    fun startSignInInBrowser(context: Context) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(AUTH_BRIDGE_URL)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun handleAuthDeepLink(context: Context, uri: Uri?): CloudSyncAccount? {
        if (uri == null) return null
        if (uri.scheme != "frontierfieldhouse" || uri.host != "auth") return null
        val uid = uri.getQueryParameter("uid")?.trim().orEmpty()
        val refreshToken = uri.getQueryParameter("refreshToken")?.trim().orEmpty()
        if (uid.isBlank() || refreshToken.isBlank()) return null
        val email = uri.getQueryParameter("email")?.trim().orEmpty()
        val name = uri.getQueryParameter("name")?.trim().orEmpty()

        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString("uid", uid)
            .putString("email", email)
            .putString("display_name", name)
            .putString("refresh_token", refreshToken)
            .remove("cached_id_token")
            .remove("cached_expiry_ms")
            .apply()

        return getConnectedAccount(context)
    }

    fun signOut(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().clear().apply()
    }

    private fun fetchFreshIdTokenBlocking(context: Context): Pair<String, String>? {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val storedUid = prefs.getString("uid", null) ?: return null
        val refreshToken = prefs.getString("refresh_token", null) ?: return null

        val now = System.currentTimeMillis()
        val cachedToken = prefs.getString("cached_id_token", null)
        val cachedExpiry = prefs.getLong("cached_expiry_ms", 0L)
        if (!cachedToken.isNullOrBlank() && now + 300_000L < cachedExpiry) {
            return storedUid to cachedToken
        }

        val url = URL("https://securetoken.googleapis.com/v1/token?key=$FIREBASE_API_KEY")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 10_000
            readTimeout = 10_000
            doOutput = true
            setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
        }

        return try {
            val body = "grant_type=refresh_token&refresh_token=" +
                URLEncoder.encode(refreshToken, "UTF-8")
            conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            if (conn.responseCode !in 200..299) return null
            val raw = conn.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(raw)
            val idToken = json.optString("id_token", "")
            val newRefresh = json.optString("refresh_token", refreshToken)
            val userId = json.optString("user_id", storedUid)
            val expiresInSec = json.optLong("expires_in", 3600L)
            if (idToken.isBlank()) return null

            prefs.edit()
                .putString("uid", userId)
                .putString("refresh_token", newRefresh)
                .putString("cached_id_token", idToken)
                .putLong("cached_expiry_ms", now + expiresInSec * 1000L)
                .apply()

            userId to idToken
        } catch (_: Exception) {
            null
        } finally {
            conn.disconnect()
        }
    }

    suspend fun syncWorkspace(
        context: Context,
        localState: FieldhouseState,
        forcePushLocal: Boolean = false,
        pullCloudOnly: Boolean = false
    ): CloudSyncOutcome = withContext(Dispatchers.IO) {
        val authPair = fetchFreshIdTokenBlocking(context)
            ?: return@withContext CloudSyncOutcome(
                success = false,
                updatedState = null,
                pulledFromCloud = false,
                message = "Cloud Sync token expired — tap Reconnect in Settings."
            )

        val (uid, idToken) = authPair
        val wsUrl =
            "https://firestore.googleapis.com/v1/projects/$GCP_PROJECT_ID/databases/$FIRESTORE_DB_ID/documents/fieldhouseWorkspaces/$uid"

        try {
            if (!forcePushLocal) {
                val getConn = (URL(wsUrl).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 10_000
                    readTimeout = 10_000
                    setRequestProperty("Authorization", "Bearer $idToken")
                }
                val code = getConn.responseCode
                if (code in 200..299) {
                    val docJson = JSONObject(getConn.inputStream.bufferedReader().use { it.readText() })
                    getConn.disconnect()
                    val fields = docJson.optJSONObject("fields")
                    val remotePayload = fields?.optJSONObject("payloadJson")?.optString("stringValue", "").orEmpty()
                    val remoteUpdatedAt = fields?.optJSONObject("updatedAt")?.optString("stringValue", "").orEmpty()

                    if (remotePayload.isNotBlank()) {
                        val decodedRemote = FieldhouseSeedAndCodec.decodeFromJson(remotePayload)
                        if (pullCloudOnly) {
                            stampSyncTime(context)
                            return@withContext CloudSyncOutcome(
                                success = true,
                                updatedState = decodedRemote,
                                pulledFromCloud = true,
                                message = "Pulled latest full workspace from Google Cloud"
                            )
                        }
                        if (remoteUpdatedAt != localState.updatedAt) {
                            val remoteWasPreV3 = JSONObject(remotePayload).optInt("schemaVersion", 1) < 3
                            val mergedState = FieldhouseSeedAndCodec.mergeWorkspaces(localState, decodedRemote)
                            stampSyncTime(context)
                            if (remoteWasPreV3 ||
                                mergedState.contacts.size > decodedRemote.contacts.size ||
                                remoteUpdatedAt < localState.updatedAt
                            ) {
                                pushWorkspaceBlocking(wsUrl, uid, idToken, mergedState)
                                mergedState.contacts.take(25).forEach { pushContactBlocking(uid, idToken, it) }
                                mergedState.wave1Onboarding.deletedContactIds.takeLast(20).forEach {
                                    deleteContactBlocking(uid, idToken, it)
                                }
                            }
                            return@withContext CloudSyncOutcome(
                                success = true,
                                updatedState = mergedState,
                                pulledFromCloud = !remoteWasPreV3 && remoteUpdatedAt > localState.updatedAt,
                                message = if (remoteWasPreV3) "Upgraded Google Cloud workspace to Clean Slate" else "Merged full workspace across devices"
                            )
                        } else {
                            stampSyncTime(context)
                            return@withContext CloudSyncOutcome(
                                success = true,
                                updatedState = null,
                                pulledFromCloud = false,
                                message = "Cloud workspace is already up to date"
                            )
                        }
                    }
                } else if (code != 404) {
                    getConn.disconnect()
                } else {
                    getConn.disconnect()
                }
            }

            val pushedOk = pushWorkspaceBlocking(wsUrl, uid, idToken, localState)
            if (pushedOk) {
                localState.contacts.take(25).forEach { pushContactBlocking(uid, idToken, it) }
                localState.wave1Onboarding.deletedContactIds.takeLast(20).forEach {
                    deleteContactBlocking(uid, idToken, it)
                }
                stampSyncTime(context)
                CloudSyncOutcome(
                    success = true,
                    updatedState = null,
                    pulledFromCloud = false,
                    message = "Pushed full Frontier workspace to Google Cloud"
                )
            } else {
                CloudSyncOutcome(
                    success = false,
                    updatedState = null,
                    pulledFromCloud = false,
                    message = "Offline — local changes saved and queued for next sync"
                )
            }
        } catch (_: Exception) {
            CloudSyncOutcome(
                success = false,
                updatedState = null,
                pulledFromCloud = false,
                message = "Offline — local changes saved on device"
            )
        }
    }

    private fun mergeContacts(
        local: List<UnitContactEntry>,
        remote: List<UnitContactEntry>
    ): List<UnitContactEntry> {
        val byId = LinkedHashMap<String, UnitContactEntry>()
        remote.forEach { byId[it.id] = it }
        local.forEach { lc ->
            val existing = byId[lc.id]
            if (existing == null || lc.updatedAt > existing.updatedAt) {
                byId[lc.id] = lc
            }
        }
        return byId.values.sortedByDescending { it.contactDate }
    }

    private fun pushWorkspaceBlocking(
        wsUrl: String,
        uid: String,
        idToken: String,
        state: FieldhouseState
    ): Boolean {
        var candidateState = state
        var payloadJson = FieldhouseSeedAndCodec.encodeToJson(candidateState)
        if (payloadJson.length > 240_000 && candidateState.platformV400.checkpoints.isNotEmpty()) {
            candidateState = candidateState.copy(
                platformV400 = candidateState.platformV400.copy(checkpoints = emptyList())
            )
            payloadJson = FieldhouseSeedAndCodec.encodeToJson(candidateState)
        }
        if (payloadJson.length > 240_000 && candidateState.customCoverPhotos.isNotEmpty()) {
            val presetOnly = candidateState.customCoverPhotos.filterValues { !it.startsWith("data:image/") }
            candidateState = candidateState.copy(customCoverPhotos = presetOnly)
            payloadJson = FieldhouseSeedAndCodec.encodeToJson(candidateState)
        }
        val body = JSONObject().apply {
            put("fields", JSONObject().apply {
                put("ownerId", strVal(uid))
                put("payloadJson", strVal(payloadJson))
                put("schemaVersion", intVal(state.schemaVersion.coerceIn(1, 100)))
                put("updatedAt", strVal(state.updatedAt))
            })
        }
        return firestorePatchBlocking(wsUrl, idToken, body.toString())
    }

    private fun deleteContactBlocking(uid: String, idToken: String, rawContactId: String): Boolean {
        val prefix = "${uid}_"
        val docId = if (rawContactId.startsWith(prefix)) rawContactId else "$prefix$rawContactId"
        val contactUrl =
            "https://firestore.googleapis.com/v1/projects/$GCP_PROJECT_ID/databases/$FIRESTORE_DB_ID/documents/unitContacts/$docId"
        val conn = (URL(contactUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "DELETE"
            setRequestProperty("Authorization", "Bearer $idToken")
            connectTimeout = 8_000
            readTimeout = 8_000
        }
        return try {
            conn.responseCode in 200..299 || conn.responseCode == 404
        } catch (_: Exception) {
            false
        } finally {
            conn.disconnect()
        }
    }

    private fun pushContactBlocking(uid: String, idToken: String, entry: UnitContactEntry): Boolean {
        val prefix = "${uid}_"
        val docId = if (entry.id.startsWith(prefix)) entry.id else "$prefix${entry.id}"
        val contactUrl =
            "https://firestore.googleapis.com/v1/projects/$GCP_PROJECT_ID/databases/$FIRESTORE_DB_ID/documents/unitContacts/$docId"
        val created = entry.createdAt.ifBlank { entry.updatedAt.ifBlank { "2026-12-18T19:00:00.000Z" } }
        val updated = entry.updatedAt.ifBlank { created }
        val body = JSONObject().apply {
            put("fields", JSONObject().apply {
                put("ownerId", strVal(uid))
                put("unitId", strVal(entry.unitId))
                put("unitName", strVal(entry.unitName.take(80)))
                put("contactDate", strVal(entry.contactDate.take(20)))
                put("contactFormat", strVal(entry.contactFormat))
                put("leadersSpokenWith", strVal(entry.leadersSpokenWith.take(400)))
                put("strengthsObserved", strVal(entry.strengthsObserved.take(2000)))
                put("collaborativeGoals", strVal(entry.collaborativeGoals.take(2000)))
                put("followUpAction", strVal(entry.followUpAction.take(1000)))
                put("followUpDueDate", strVal(entry.followUpDueDate.take(20)))
                put("syncedToMyScouting", JSONObject().put("booleanValue", entry.syncedToMyScouting))
                put("createdAt", strVal(created))
                put("updatedAt", strVal(updated))
            })
        }
        return firestorePatchBlocking(contactUrl, idToken, body.toString())
    }

    private fun firestorePatchBlocking(url: String, idToken: String, jsonBody: String): Boolean {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            setRequestProperty("X-HTTP-Method-Override", "PATCH")
            setRequestProperty("Authorization", "Bearer $idToken")
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            connectTimeout = 10_000
            readTimeout = 10_000
            doOutput = true
        }
        return try {
            conn.outputStream.use { it.write(jsonBody.toByteArray(Charsets.UTF_8)) }
            conn.responseCode in 200..299
        } catch (_: Exception) {
            false
        } finally {
            conn.disconnect()
        }
    }

    private fun strVal(v: String): JSONObject = JSONObject().put("stringValue", v)
    private fun intVal(v: Int): JSONObject = JSONObject().put("integerValue", v.toString())

    private fun stampSyncTime(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString("last_synced_iso", java.time.Instant.now().toString())
            .apply()
    }
}
