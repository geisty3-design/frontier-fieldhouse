package com.chadgeist.frontierfieldhouse.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.chadgeist.frontierfieldhouse.R
import com.chadgeist.frontierfieldhouse.model.DistrictActivityCard
import com.chadgeist.frontierfieldhouse.ui.components.ExpressivePrimaryButton
import com.chadgeist.frontierfieldhouse.ui.components.SmallActionPill
import com.chadgeist.frontierfieldhouse.ui.components.rememberHapticTap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

data class CuratedPaOutdoorPhotoKt(
    val id: String,
    val label: String,
    val seasonTag: String,
    @DrawableRes val resId: Int
)

data class CoverPhotoPickerTargetKt(
    val coverKey: String,
    val title: String,
    val fallbackPresetId: String
)

object FieldhouseOutdoorPhotoStudio {

    val CURATED_PA_SCENES: List<CuratedPaOutdoorPhotoKt> = listOf(
        CuratedPaOutdoorPhotoKt(
            id = "oley-covered-bridge",
            label = "Oley Covered Bridge",
            seasonTag = "Berks Trail",
            resId = R.drawable.photo_oley_covered_bridge
        ),
        CuratedPaOutdoorPhotoKt(
            id = "blue-mountain-vista",
            label = "Hawk Mountain Vista",
            seasonTag = "Appalachian Ridge",
            resId = R.drawable.photo_blue_mountain_vista
        ),
        CuratedPaOutdoorPhotoKt(
            id = "pinewood-track",
            label = "Pinewood Track Hall",
            seasonTag = "Pack Fellowship",
            resId = R.drawable.photo_pinewood_track
        ),
        CuratedPaOutdoorPhotoKt(
            id = "campfire-embers",
            label = "Twilight Campfire Ring",
            seasonTag = "Campout & Dutch Oven",
            resId = R.drawable.photo_campfire_embers
        ),
        CuratedPaOutdoorPhotoKt(
            id = "hmsr-camp",
            label = "HMSR Summer Camp",
            seasonTag = "Summer Reservation",
            resId = R.drawable.photo_hmsr_camp
        ),
        CuratedPaOutdoorPhotoKt(
            id = "frontier-ridge",
            label = "Frontier Dawn Ridge",
            seasonTag = "Morning Trail",
            resId = R.drawable.photo_frontier_ridge
        ),
        CuratedPaOutdoorPhotoKt(
            id = "klondike-sled",
            label = "Klondike Snow Trail",
            seasonTag = "Winter Derby",
            resId = R.drawable.photo_klondike_sled
        ),
        CuratedPaOutdoorPhotoKt(
            id = "trail-bridge",
            label = "Crossover Footbridge",
            seasonTag = "Woodland Creek",
            resId = R.drawable.photo_trail_bridge
        ),
        CuratedPaOutdoorPhotoKt(
            id = "camp-coffee",
            label = "Morning Camp Coffee",
            seasonTag = "Adult Patrol",
            resId = R.drawable.photo_camp_coffee
        ),
        CuratedPaOutdoorPhotoKt(
            id = "compass-topo",
            label = "Compass & Topo Map",
            seasonTag = "Navigation & Rules",
            resId = R.drawable.photo_compass_topo
        )
    )

    private val PRESET_BY_ID: Map<String, CuratedPaOutdoorPhotoKt> =
        CURATED_PA_SCENES.associateBy { it.id }

    @DrawableRes
    fun presetIdToDrawable(presetId: String): Int {
        val clean = presetId.removePrefix("preset:").trim()
        return PRESET_BY_ID[clean]?.resId ?: R.drawable.photo_frontier_ridge
    }

    fun defaultUnitPresetId(unitId: String, unitType: String): String = when (unitId) {
        "pack-307" -> "trail-bridge"
        "pack-333" -> "pinewood-track"
        "pack-358" -> "frontier-ridge"
        "troop-358" -> "blue-mountain-vista"
        "pack-585" -> "oley-covered-bridge"
        "troop-585" -> "klondike-sled"
        else -> if (unitType == "Pack") "pinewood-track" else "hmsr-camp"
    }

    fun defaultActivityPresetId(act: DistrictActivityCard): String {
        val lower = act.title.lowercase()
        return when {
            lower.contains("klondike") || lower.contains("winter") || lower.contains("sled") -> "klondike-sled"
            lower.contains("pinewood") || lower.contains("cub") || lower.contains("derby") -> "pinewood-track"
            lower.contains("first aid") || lower.contains("triage") || lower.contains("orienteering") -> "compass-topo"
            lower.contains("camporee") || lower.contains("campfire") -> "campfire-embers"
            else -> "blue-mountain-vista"
        }
    }

    fun defaultPolicyPresetId(category: String): String = when (category) {
        "Early 2027 GTSS" -> "campfire-embers"
        "Jan 1, 2027 Advancement" -> "blue-mountain-vista"
        "Membership & Renewal" -> "oley-covered-bridge"
        "SAFEguarding & Tenting" -> "hmsr-camp"
        else -> "compass-topo"
    }

    fun decodeCustomDataUriBitmap(storedValue: String?): ImageBitmap? {
        if (storedValue.isNullOrBlank() || !storedValue.startsWith("data:image/")) return null
        val commaIdx = storedValue.indexOf(',')
        if (commaIdx < 0 || commaIdx + 1 >= storedValue.length) return null
        return runCatching {
            val rawBytes = Base64.decode(storedValue.substring(commaIdx + 1), Base64.DEFAULT)
            BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size)?.asImageBitmap()
        }.getOrNull()
    }

    /**
     * Center-crops and re-encodes a gallery/camera image URI to 960x540 JPEG (quality 78),
     * automatically stripping 100% of raw camera EXIF/GPS metadata offline.
     */
    fun compressUriToCleanDataUri(
        context: Context,
        uri: Uri,
        maxWidth: Int = 960,
        maxHeight: Int = 540,
        quality: Int = 78
    ): String? {
        return runCatching {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            }
            if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) return null

            var sampleSize = 1
            while (boundsOpts.outWidth / (sampleSize * 2) >= maxWidth &&
                boundsOpts.outHeight / (sampleSize * 2) >= maxHeight
            ) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return null

            val targetRatio = maxWidth.toFloat() / maxHeight.toFloat()
            val srcW = decoded.width
            val srcH = decoded.height
            val srcRatio = srcW.toFloat() / srcH.toFloat()

            var cropW = srcW
            var cropH = srcH
            var cropX = 0
            var cropY = 0
            if (srcRatio > targetRatio) {
                cropW = (srcH * targetRatio).toInt().coerceIn(1, srcW)
                cropX = ((srcW - cropW) / 2).coerceAtLeast(0)
            } else if (srcRatio < targetRatio) {
                cropH = (srcW / targetRatio).toInt().coerceIn(1, srcH)
                cropY = ((srcH - cropH) / 2).coerceAtLeast(0)
            }

            val cropped = Bitmap.createBitmap(decoded, cropX, cropY, cropW, cropH)
            val outW = minOf(maxWidth, cropW)
            val outH = minOf(maxHeight, (outW / targetRatio).toInt().coerceAtLeast(1))
            val scaled = Bitmap.createScaledBitmap(cropped, outW, outH, true)

            val baos = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, quality, baos)
            val b64 = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
            "data:image/jpeg;base64,$b64"
        }.getOrNull()
    }
}

@Composable
fun CoverPhotoBackgroundImage(
    storedValue: String?,
    @DrawableRes fallbackResId: Int,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    val customBitmap = remember(storedValue) {
        FieldhouseOutdoorPhotoStudio.decodeCustomDataUriBitmap(storedValue)
    }
    val resolvedResId = remember(storedValue, fallbackResId) {
        if (!storedValue.isNullOrBlank() && !storedValue.startsWith("data:image/")) {
            FieldhouseOutdoorPhotoStudio.presetIdToDrawable(storedValue)
        } else {
            fallbackResId
        }
    }

    if (customBitmap != null) {
        Image(
            bitmap = customBitmap,
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    } else {
        Image(
            painter = painterResource(id = resolvedResId),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    }
}

@Composable
fun ChangeCoverGlassButton(
    onClick: () -> Unit,
    label: String = "Cover",
    modifier: Modifier = Modifier
) {
    val tap = rememberHapticTap()
    Surface(
        shape = CircleShape,
        color = Color(0xAD09140E),
        modifier = modifier
            .clip(CircleShape)
            .clickable {
                tap()
                onClick()
            }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.CameraAlt,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun CoverPhotoPickerDialog(
    target: CoverPhotoPickerTargetKt?,
    currentValue: String?,
    onSelectValue: (String, String?) -> Unit,
    onDismiss: () -> Unit,
    onToast: (String) -> Unit
) {
    if (target == null) return
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            busy = true
            scope.launch {
                val dataUri = withContext(Dispatchers.IO) {
                    FieldhouseOutdoorPhotoStudio.compressUriToCleanDataUri(context, uri)
                }
                busy = false
                if (dataUri != null) {
                    onSelectValue(target.coverKey, dataUri)
                    onToast("Updated cover photo for ${target.title}")
                    onDismiss()
                } else {
                    onToast("Could not read that image — try a standard JPEG or PNG.")
                }
            }
        }
    }

    val activePresetId = when {
        currentValue == null -> target.fallbackPresetId
        currentValue.startsWith("preset:") -> currentValue.removePrefix("preset:")
        !currentValue.startsWith("data:image/") -> currentValue
        else -> null
    }
    val fallbackRes = FieldhouseOutdoorPhotoStudio.presetIdToDrawable(target.fallbackPresetId)

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Cover photo", fontWeight = FontWeight.Bold)
                Text(
                    target.title,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Live Preview Banner
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(132.dp)
                        .clip(RoundedCornerShape(20.dp))
                ) {
                    CoverPhotoBackgroundImage(
                        storedValue = currentValue,
                        fallbackResId = fallbackRes,
                        contentDescription = target.title,
                        modifier = Modifier.matchParentSize()
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color(0x14050D09), Color(0xCC050D09))
                                )
                            )
                    )
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            target.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (currentValue != null) {
                            SmallActionPill(
                                text = "Reset Default",
                                icon = Icons.Rounded.RestartAlt,
                                containerColor = Color(0xAD09140E),
                                contentColor = Color.White,
                                onClick = {
                                    onSelectValue(target.coverKey, null)
                                    onToast("Reset default cover for ${target.title}")
                                    onDismiss()
                                }
                            )
                        }
                    }
                }

                // Choose from Device Camera / Photo Library
                ExpressivePrimaryButton(
                    text = if (busy) "Optimizing offline photo..." else "Choose from Photos or Camera",
                    icon = Icons.Rounded.PhotoLibrary,
                    enabled = !busy,
                    onClick = { galleryLauncher.launch("image/*") },
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    "Use landscapes, trailheads, campsites, meeting halls, tracks, or gear only (zero youth faces). Camera EXIF/GPS metadata is stripped automatically offline.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text(
                    "Curated Pennsylvania Outdoor & Field Scenes",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )

                FieldhouseOutdoorPhotoStudio.CURATED_PA_SCENES.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { preset ->
                            val isSelected = activePresetId == preset.id
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(92.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .border(
                                        width = if (isSelected) 2.5.dp else 1.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                        shape = RoundedCornerShape(18.dp)
                                    )
                                    .clickable {
                                        onSelectValue(target.coverKey, "preset:${preset.id}")
                                        onToast("Set ${preset.label} cover")
                                        onDismiss()
                                    }
                            ) {
                                Image(
                                    painter = painterResource(id = preset.resId),
                                    contentDescription = preset.label,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.matchParentSize()
                                )
                                Box(
                                    modifier = Modifier
                                        .matchParentSize()
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(Color.Transparent, Color(0xD406110C))
                                            )
                                        )
                                )
                                if (isSelected) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(6.dp)
                                            .size(22.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                Icons.Rounded.Check,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onPrimary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                }
                                Column(
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(8.dp)
                                ) {
                                    Text(
                                        preset.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        preset.seasonTag,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.8f),
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                        if (pair.size == 1) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", fontWeight = FontWeight.Bold)
            }
        }
    )
}
