package com.chadgeist.frontierfieldhouse.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.chadgeist.frontierfieldhouse.model.*
import com.chadgeist.frontierfieldhouse.ui.components.*
import com.chadgeist.frontierfieldhouse.ui.theme.Gold400
import com.chadgeist.frontierfieldhouse.util.FieldhouseV380DreambeansLogic
import java.time.LocalDate

private fun v380Copy(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
}

private fun v380ReadClipboard(context: Context): String {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    val clip = cm.primaryClip ?: return ""
    if (clip.itemCount <= 0) return ""
    return clip.getItemAt(0)?.coerceToText(context)?.toString()?.trim().orEmpty()
}

private fun v380LaunchGmailDraft(
    context: Context,
    recipient: String,
    subject: String,
    body: String
) {
    val target = recipient.trim().ifBlank { "geisty3@gmail.com" }
    runCatching {
        val uri = Uri.parse(
            "mailto:$target?subject=${Uri.encode(subject)}&body=${Uri.encode(body)}"
        )
        context.startActivity(Intent(Intent.ACTION_SENDTO, uri))
    }.onFailure {
        runCatching {
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "message/rfc822"
                putExtra(Intent.EXTRA_EMAIL, arrayOf(target))
                putExtra(Intent.EXTRA_SUBJECT, subject)
                putExtra(Intent.EXTRA_TEXT, body)
            }
            context.startActivity(Intent.createChooser(send, "Send Dreambeans Scouting Signal"))
        }
    }
}

@Composable
fun MorningDreambeansDeckBentoCard(
    state: FieldhouseState,
    cloudEmail: String?,
    forceShowSyncDrawer: Boolean = false,
    onUpdateBridge: (DreambeansBridgeStateKt) -> Unit,
    onNavigateBeanAction: (FieldhouseTab, String?) -> Unit,
    onRouteBeanToRoundtable: (CapturedBeanItemKt) -> Unit,
    onRouteBeanToUnitFollowUp: (CapturedBeanItemKt) -> Unit,
    onRouteBeanToTroop377Task: (CapturedBeanItemKt) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val todayIso = remember { LocalDate.now().toString() }
    val bridge = state.dreambeansBridge
    val effectiveEmail = bridge.digestRecipientEmail.ifBlank { cloudEmail ?: "geisty3@gmail.com" }
    val isBrewDoneToday = bridge.lastBrewReadDate == todayIso
    val dreambeansInstalled = remember {
        FieldhouseV380DreambeansLogic.isDreambeansInstalled(context)
    }

    var showSyncDrawer by remember(forceShowSyncDrawer) {
        mutableStateOf(forceShowSyncDrawer)
    }
    var titleDraft by remember { mutableStateOf("") }
    var bodyDraft by remember { mutableStateOf("") }

    val beans = remember(state, todayIso) {
        FieldhouseV380DreambeansLogic.brewMorningScoutingBeans(state, todayIso)
    }

    fun catchClipboardNow() {
        val raw = v380ReadClipboard(context)
        if (raw.isBlank()) {
            showSyncDrawer = true
            onToast("Clipboard empty — paste or share from Google Dreambeans below")
            return
        }
        val item = FieldhouseV380DreambeansLogic.createCapturedBeanFromShare(
            rawTitle = "",
            rawText = raw,
            sourceLabel = "Clipboard Catch (Dreambeans)"
        ) ?: return
        onUpdateBridge(bridge.copy(capturedBeans = listOf(item) + bridge.capturedBeans))
        showSyncDrawer = true
        onToast("Caught Dreambeans spark from clipboard")
    }

    BentoCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isBrewDoneToday) {
                        "MORNING BEANS · TODAY'S BREW COMPLETE ✓"
                    } else {
                        "MORNING BEANS · GOOGLE DREAMBEANS BRIDGE"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isBrewDoneToday) Color(0xFF86EFAC) else Gold400,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "Freshly Brewed Scouting Stories & Sync",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                SmallActionPill(
                    text = "Catch",
                    icon = Icons.Rounded.ContentPaste,
                    onClick = ::catchClipboardNow
                )
                SmallActionPill(
                    text = if (bridge.capturedBeans.isNotEmpty()) {
                        "Sync (${bridge.capturedBeans.size})"
                    } else {
                        "Sync"
                    },
                    containerColor = if (showSyncDrawer) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = if (showSyncDrawer) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                    onClick = { showSyncDrawer = !showSyncDrawer }
                )
                IconButton(
                    onClick = {
                        onUpdateBridge(bridge.copy(deckExpanded = !bridge.deckExpanded))
                    },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = if (bridge.deckExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = "Toggle Morning Beans"
                    )
                }
            }
        }

        if (bridge.deckExpanded) {
            beans.forEach { bean ->
                TonalListTile {
                    PhotographicCardBanner(
                        photoResId = bean.photoResId,
                        badge = bean.tag.uppercase(),
                        title = bean.title,
                        subtitle = "",
                        height = 104.dp,
                        trailing = {
                            SmallActionPill(
                                text = bean.ctaLabel,
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                onClick = {
                                    onNavigateBeanAction(bean.targetTab, bean.targetUnitId)
                                }
                            )
                        }
                    )
                    Text(
                        text = bean.story,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SmallActionPill(
                        text = "Re-Brew",
                        icon = Icons.Rounded.Refresh,
                        onClick = {
                            onUpdateBridge(
                                bridge.copy(
                                    brewShuffleSeed = bridge.brewShuffleSeed + 1,
                                    lastBrewReadDate = ""
                                )
                            )
                        }
                    )
                    SmallActionPill(
                        text = if (isBrewDoneToday) "Re-Open" else "Done ✓",
                        onClick = {
                            onUpdateBridge(
                                bridge.copy(
                                    lastBrewReadDate = if (isBrewDoneToday) "" else todayIso,
                                    deckExpanded = isBrewDoneToday
                                )
                            )
                            if (!isBrewDoneToday) {
                                onToast("Morning 3-Bean brew finished — collapsed until tomorrow")
                            }
                        }
                    )
                }

                SmallActionPill(
                    text = if (dreambeansInstalled) "Open Dreambeans" else "Dreambeans Web",
                    icon = Icons.Rounded.OpenInNew,
                    onClick = {
                        val openedApp = FieldhouseV380DreambeansLogic.openGoogleDreambeansAppOrWeb(context)
                        if (openedApp) {
                            onToast("Opened Google Dreambeans on Pixel")
                        }
                    }
                )
            }
        }

        if (showSyncDrawer) {
            // 1. OUTBOUND: FIELDHOUSE -> GOOGLE DREAMBEANS
            TonalListTile {
                Text(
                    "1 · Fieldhouse → Google Dreambeans (Zero Youth PII)",
                    style = MaterialTheme.typography.labelLarge,
                    color = Gold400,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    "Dreambeans synthesizes morning stories overnight from your connected personal Gmail & Calendar. Send yourself a 1-tap Scouting signal or copy a tuning prompt for Dreambeans feedback chat.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = effectiveEmail,
                    onValueChange = {
                        onUpdateBridge(bridge.copy(digestRecipientEmail = it))
                    },
                    label = { Text("Personal Gmail Connected to Dreambeans") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SmallActionPill(
                        text = "Send Gmail Signal",
                        icon = Icons.Rounded.Email,
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        onClick = {
                            val (subj, body) = FieldhouseV380DreambeansLogic.buildOutboundDreambeansSignalDigest(
                                state = state,
                                todayIso = todayIso
                            )
                            v380LaunchGmailDraft(context, effectiveEmail, subj, body)
                        }
                    )
                    SmallActionPill(
                        text = "Tuning Prompt",
                        icon = Icons.Rounded.AutoAwesome,
                        onClick = {
                            v380Copy(
                                context,
                                "Dreambeans Tuning Prompt",
                                FieldhouseV380DreambeansLogic.buildDreambeansTuningPrompt()
                            )
                            onToast("Copied Dreambeans Tuning Prompt")
                        }
                    )
                }
            }

            // 2. INBOUND: GOOGLE DREAMBEANS -> FIELDHOUSE BEAN CATCHER
            TonalListTile {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "2 · Google Dreambeans → Fieldhouse Inbox",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color(0xFF86EFAC),
                        fontWeight = FontWeight.ExtraBold
                    )
                    SmallActionPill(
                        text = "Paste Clipboard",
                        icon = Icons.Rounded.ContentPaste,
                        onClick = ::catchClipboardNow
                    )
                }
                Text(
                    "Share any text or Circle-to-Search snippet via the Pixel Share Sheet to Frontier Fieldhouse, or jot a Dreambeans spark below:",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = titleDraft,
                    onValueChange = { titleDraft = it },
                    label = { Text("Bean Title (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = bodyDraft,
                    onValueChange = { bodyDraft = it },
                    label = { Text("Dreambeans Story / Scouting Spark") },
                    modifier = Modifier.fillMaxWidth()
                )
                if (bodyDraft.isNotBlank()) {
                    SmallActionPill(
                        text = "+ Save Bean to Fieldhouse",
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        onClick = {
                            val item = FieldhouseV380DreambeansLogic.createCapturedBeanFromShare(
                                rawTitle = titleDraft,
                                rawText = bodyDraft,
                                sourceLabel = "Dreambeans Spark"
                            )
                            if (item != null) {
                                onUpdateBridge(bridge.copy(capturedBeans = listOf(item) + bridge.capturedBeans))
                                titleDraft = ""
                                bodyDraft = ""
                                onToast("Saved Dreambeans spark")
                            }
                        }
                    )
                }

                bridge.capturedBeans.forEach { bean ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${bean.sourceLabel} · ${bean.createdAt.take(10)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Gold400,
                                        fontFamily = FontFamily.Monospace
                                    )
                                    Text(
                                        text = bean.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        onUpdateBridge(
                                            bridge.copy(
                                                capturedBeans = bridge.capturedBeans.filterNot { it.id == bean.id }
                                            )
                                        )
                                    },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Delete,
                                        contentDescription = "Remove bean",
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Text(
                                text = bean.body,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 4,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                SmallActionPill(
                                    text = "→ RT Breakout",
                                    onClick = {
                                        onRouteBeanToRoundtable(bean)
                                        onUpdateBridge(
                                            bridge.copy(
                                                capturedBeans = bridge.capturedBeans.map {
                                                    if (it.id == bean.id) it.copy(routedTo = "roundtable") else it
                                                }
                                            )
                                        )
                                    }
                                )
                                SmallActionPill(
                                    text = "→ Unit Log",
                                    onClick = {
                                        onRouteBeanToUnitFollowUp(bean)
                                        onUpdateBridge(
                                            bridge.copy(
                                                capturedBeans = bridge.capturedBeans.map {
                                                    if (it.id == bean.id) it.copy(routedTo = "unit-followup") else it
                                                }
                                            )
                                        )
                                    }
                                )
                                SmallActionPill(
                                    text = "→ Troop 377",
                                    onClick = {
                                        onRouteBeanToTroop377Task(bean)
                                        onUpdateBridge(
                                            bridge.copy(
                                                capturedBeans = bridge.capturedBeans.map {
                                                    if (it.id == bean.id) it.copy(routedTo = "troop377") else it
                                                }
                                            )
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
