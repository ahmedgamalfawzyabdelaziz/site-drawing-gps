package io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.pdf.PdfRenderer
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.net.Uri
import android.os.Bundle
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.Bounds
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.DownloadProgress
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.Calibration
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.DxfDrawing
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.DxfParser
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.EntityIndex
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.Formats
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.Geo
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.LatLon
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.Measure
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.GpsVisibility
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.Pt
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.ViewTransform
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.bindDecisionCode
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.boundsLookLikeRedBelt
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.gpsVisibility
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.FollowDecision
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.followDecision
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.tileZoomFor
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.TileCachePolicy
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.normalizeDeg
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.smoothHeadingDeg
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.ReleaseInfo
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.UpdateCheckOutcome
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.evaluateUpdateCheck
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.shouldAutoCheckUpdates
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.updateCheckFailureReason
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.InstallGate
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.PendingInstallAction
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.installGate
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.pendingInstallAction
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.INSTALL_PERMISSION_EXPLANATION
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.INSTALL_PERMISSION_STILL_DENIED
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.parseSha256File
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.verifySha256
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.signerSetsMatch
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.sha256Hex
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.pickEntity
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.entityTypeArabic
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.applyHomography
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.ExtrusionScreen
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.extrusionCandidates
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.planExtrusions
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.normalizeRotDeg
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.tiltHomography
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.tiltInverseHomography
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.twistDeltaDeg
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.searchEntities
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.isPureNumberQuery
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.RoadGraph
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.RouteResult
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.buildRoadGraph
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.findRoute
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.roadLayersByName
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.suggestRoadLayers
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.stakeoutGuidance
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.shouldRecomputeRoute
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.writeStateAtomically
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.loadStateWithFallback
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.autosavedMessage
import java.io.File
import java.util.Locale
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import kotlin.concurrent.thread
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.tan
import org.json.JSONArray
import org.json.JSONObject
import kotlinx.coroutines.launch

private const val MAX_FILE_BYTES = 64L * 1024 * 1024

/** Perspective tilt pitch for 3D mode (car-navigation look). */
private const val TILT_PITCH_DEG = 50.0

// Fixed blueprint identity (reference-inspired, not copied): deep navy
// canvas, pale CAD lines, cyan crosshair and blue GPS point. Explicit
// colours everywhere so Material You / wallpaper themes never change it.
private val Navy = Color(0xFF07131F)
private val NavyPanel = Color(0xE60B1D2D)
private val NavyPanelSolid = Color(0xFF0B1D2D)
private val Cyan = Color(0xFF22D3EE)
private val GpsBlue = Color(0xFF1D9BF0)
private val Pale = Color(0xFFE6F4FF)
private val Muted = Color(0xFF9FB6C9)
private val Amber = Color(0xFFFFCC00)
private val Teal = Color(0xFF0E7C8C)

private enum class Mode(val label: String) {
    INSPECT("إحداثيات"),
    PICK("تحديد عنصر"),
    DISTANCE("قياس مسافة"),
    AREA("قياس مساحة"),
    EXTRACT("استخراج نقطة"),
    CALIBRATE("معايرة"),
}

private data class LoadedDrawing(
    val name: String,
    val fingerprint: String,
    val vector: DxfDrawing?,
    val bitmap: Bitmap?,
    val bounds: Bounds,
    val note: String,
    /** Robust fit/bind bounds (outliers ignored); = bounds if none. */
    val fitBounds: Bounds = bounds,
)

private data class ExtractedPoint(val label: String, val drawing: Pt)
private data class Checkpoint(val label: String, val lat: Double, val lon: Double, val accuracy: Float)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Coordinates and CSV must always use Latin digits and '.' decimals,
        // whatever the device language is.
        Locale.setDefault(Locale.US)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Cyan, onPrimary = Navy,
                    secondary = GpsBlue, onSecondary = Color.White,
                    background = Navy, onBackground = Pale,
                    surface = NavyPanelSolid, onSurface = Pale,
                    surfaceVariant = Color(0xFF102A40),
                    onSurfaceVariant = Muted,
                    outline = Color(0xFF2B5878),
                ),
            ) {
                Surface(modifier = Modifier.fillMaxSize(), color = Navy) {
                    App()
                }
            }
        }
    }
}

private fun fingerprint(bytes: ByteArray): String =
    MessageDigest.getInstance("SHA-256").digest(bytes)
        .joinToString("") { "%02x".format(it) }.take(16)

private fun displayName(context: Context, uri: Uri): String {
    context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
        if (idx >= 0 && cursor.moveToFirst()) return cursor.getString(idx) ?: "drawing"
    }
    return uri.lastPathSegment ?: "drawing"
}

private fun parseNum(text: String): Double? {
    val latin = text.map { ch ->
        when (ch) {
            in '\u0660'..'\u0669' -> '0' + (ch - '\u0660')
            in '\u06F0'..'\u06F9' -> '0' + (ch - '\u06F0')
            '\u066B' -> '.'
            else -> ch
        }
    }.joinToString("")
    return latin.trim().toDoubleOrNull()
}

@Composable
private fun Chip(
    label: String, selected: Boolean = false, enabled: Boolean = true,
    desc: String? = null, onClick: () -> Unit,
) {
    val chipModifier = Modifier.height(48.dp).then(
        if (desc != null) {
            Modifier.semantics { contentDescription = desc }
        } else {
            Modifier
        },
    )
    val content: @Composable () -> Unit = {
        Text(label, maxLines = 1, softWrap = false, fontSize = 14.sp)
    }
    if (selected) {
        Button(
            onClick = onClick, enabled = enabled,
            modifier = chipModifier,
            shape = RoundedCornerShape(24.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Teal, contentColor = Color.White,
            ),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
        ) { content() }
    } else {
        OutlinedButton(
            onClick = onClick, enabled = enabled,
            modifier = chipModifier
                .background(NavyPanel, RoundedCornerShape(24.dp)),
            shape = RoundedCornerShape(24.dp),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = Pale),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
        ) { content() }
    }
}

private fun centroidOf(points: Collection<Offset>): Offset {
    var x = 0f
    var y = 0f
    points.forEach { x += it.x; y += it.y }
    val n = max(1, points.size)
    return Offset(x / n, y / n)
}

private fun spanOf(points: Collection<Offset>, centroid: Offset): Float {
    var sum = 0f
    points.forEach { sum += (it - centroid).getDistance() }
    return if (points.isEmpty()) 0f else sum / points.size
}

/**
 * Build the diagnostics share intent. The Uri must ride in ClipData
 * as well as EXTRA_STREAM: FLAG_GRANT_READ_URI_PERMISSION on the
 * send intent alone does not propagate through the system chooser to
 * the chosen app, so the target (e.g. a chat app) received an
 * unreadable stream and the .txt silently never arrived (v0.1.6
 * user report: share sheet appeared, file did not).
 */
internal fun diagnosticsShareIntent(context: Context, fileOnly: Boolean = false): Intent {
    val file = diagnosticsShareFile(context)
    val uri = androidx.core.content.FileProvider.getUriForFile(
        context,
        context.packageName + ".fileprovider",
        file,
    )
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_STREAM, uri)
        // The log text itself also rides in EXTRA_TEXT: some
        // receivers (reported: "Ask Muse") drop the EXTRA_STREAM
        // attachment despite a correct grant, and then nothing
        // arrives at all. Text + file, whichever the target keeps.
        if (!fileOnly) {
            putExtra(Intent.EXTRA_TEXT, diagnosticsShareText(DiagLog.read(context)))
        }
        putExtra(Intent.EXTRA_SUBJECT, file.name)
        clipData = android.content.ClipData.newUri(
            context.contentResolver, file.name, uri,
        )
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    return Intent.createChooser(send, "سجل التشخيص").apply {
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
}

/** Share the diagnostics log as a .txt file attachment. */
private fun shareDiagnosticsFile(context: Context, fileOnly: Boolean = false) {
    DiagLog.log(context, "diagnostics: share tapped fileOnly=$fileOnly")
    context.startActivity(diagnosticsShareIntent(context, fileOnly))
}

/** Stroke icon for the side rail (no icon-font dependency). */
@Composable
private fun RailIcon(kind: String, color: Color, modifier: Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val sw = w * 0.09f
        fun line(x1: Float, y1: Float, x2: Float, y2: Float) =
            drawLine(color, Offset(w * x1, h * y1), Offset(w * x2, h * y2), sw)
        when (kind) {
            "target" -> {
                drawCircle(color, w * 0.30f, center, style = Stroke(sw))
                drawCircle(color, w * 0.10f, center)
                line(0.5f, 0.02f, 0.5f, 0.22f); line(0.5f, 0.78f, 0.5f, 0.98f)
                line(0.02f, 0.5f, 0.22f, 0.5f); line(0.78f, 0.5f, 0.98f, 0.5f)
            }
            "satellite" -> {
                drawArc(color, 200f, 140f, false,
                    Offset(w * 0.08f, h * 0.08f),
                    androidx.compose.ui.geometry.Size(w * 0.84f, h * 0.84f),
                    style = Stroke(sw))
                drawCircle(color, w * 0.09f, Offset(w * 0.68f, h * 0.30f))
                line(0.50f, 0.50f, 0.68f, 0.30f)
                line(0.50f, 0.62f, 0.50f, 0.88f); line(0.28f, 0.95f, 0.72f, 0.95f)
            }
            "layers" -> {
                for (i in 0..2) {
                    val y = 0.22f + i * 0.28f
                    line(0.5f, y - 0.16f, 0.95f, y); line(0.95f, y, 0.5f, y + 0.16f)
                    line(0.5f, y + 0.16f, 0.05f, y); line(0.05f, y, 0.5f, y - 0.16f)
                }
            }
            "pick" -> {
                line(0.10f, 0.10f, 0.62f, 0.10f); line(0.62f, 0.10f, 0.62f, 0.62f)
                line(0.62f, 0.62f, 0.10f, 0.62f); line(0.10f, 0.62f, 0.10f, 0.10f)
                line(0.48f, 0.48f, 0.92f, 0.92f); line(0.48f, 0.48f, 0.50f, 0.82f)
                line(0.48f, 0.48f, 0.82f, 0.50f)
            }
            "ruler" -> {
                line(0.12f, 0.88f, 0.88f, 0.12f)
                line(0.30f, 0.62f, 0.42f, 0.74f); line(0.48f, 0.44f, 0.60f, 0.56f)
                line(0.66f, 0.26f, 0.78f, 0.38f)
            }
            "compass" -> {
                drawCircle(color, w * 0.42f, center, style = Stroke(sw))
                line(0.5f, 0.16f, 0.62f, 0.5f); line(0.62f, 0.5f, 0.5f, 0.84f)
                line(0.5f, 0.84f, 0.38f, 0.5f); line(0.38f, 0.5f, 0.5f, 0.16f)
                drawCircle(color, w * 0.07f, center)
            }
            "3d" -> {
                // Cube: front square + offset back square + joins.
                line(0.18f, 0.38f, 0.68f, 0.38f); line(0.68f, 0.38f, 0.68f, 0.88f)
                line(0.68f, 0.88f, 0.18f, 0.88f); line(0.18f, 0.88f, 0.18f, 0.38f)
                line(0.36f, 0.14f, 0.86f, 0.14f); line(0.86f, 0.14f, 0.86f, 0.64f)
                line(0.18f, 0.38f, 0.36f, 0.14f); line(0.68f, 0.38f, 0.86f, 0.14f)
                line(0.68f, 0.88f, 0.86f, 0.64f)
            }
            "search" -> {
                drawCircle(color, w * 0.30f, Offset(w * 0.42f, h * 0.42f),
                    style = Stroke(sw))
                line(0.64f, 0.64f, 0.92f, 0.92f)
            }
            "sun" -> {
                drawCircle(color, w * 0.24f, center, style = Stroke(sw))
                for (a in 0 until 8) {
                    val rad = Math.toRadians(a * 45.0)
                    val c = kotlin.math.cos(rad).toFloat()
                    val sn = kotlin.math.sin(rad).toFloat()
                    line(
                        0.5f + 0.34f * c, 0.5f + 0.34f * sn,
                        0.5f + 0.46f * c, 0.5f + 0.46f * sn,
                    )
                }
            }
            "fit" -> {
                line(0.08f, 0.32f, 0.08f, 0.08f); line(0.08f, 0.08f, 0.32f, 0.08f)
                line(0.68f, 0.08f, 0.92f, 0.08f); line(0.92f, 0.08f, 0.92f, 0.32f)
                line(0.92f, 0.68f, 0.92f, 0.92f); line(0.92f, 0.92f, 0.68f, 0.92f)
                line(0.32f, 0.92f, 0.08f, 0.92f); line(0.08f, 0.92f, 0.08f, 0.68f)
            }
            "folder" -> {
                line(0.06f, 0.28f, 0.40f, 0.28f); line(0.40f, 0.28f, 0.52f, 0.42f)
                line(0.52f, 0.42f, 0.94f, 0.42f); line(0.94f, 0.42f, 0.94f, 0.82f)
                line(0.94f, 0.82f, 0.06f, 0.82f); line(0.06f, 0.82f, 0.06f, 0.28f)
            }
            "list" -> {
                for (i in 0..2) {
                    val y = 0.24f + i * 0.26f
                    drawCircle(color, w * 0.06f, Offset(w * 0.14f, h * y))
                    line(0.30f, y, 0.90f, y)
                }
            }
            else -> { // tools: sliders
                for (i in 0..2) {
                    val y = 0.24f + i * 0.26f
                    line(0.08f, y, 0.92f, y)
                    drawCircle(color, w * 0.11f,
                        Offset(w * (0.32f + i * 0.18f), h * y), style = Stroke(sw))
                }
            }
        }
    }
}

/** One side-rail tool: >=48dp target, icon + short label, full name
 *  as content description (mockup B). */
@Composable
private fun RailItem(
    kind: String,
    label: String,
    description: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier.width(64.dp).heightIn(min = 44.dp)
            .background(
                if (selected) Color(0xFF0B4A5C) else Color.Transparent,
                RoundedCornerShape(12.dp),
            )
            .clickable { onClick() }
            .semantics { contentDescription = description }
            .padding(vertical = 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(1.dp),
    ) {
        RailIcon(
            kind,
            if (selected) Cyan else Pale,
            Modifier.height(20.dp).width(20.dp),
        )
        Text(
            label,
            fontSize = 12.sp,
            color = if (selected) Cyan else Pale,
            maxLines = 1,
            softWrap = false,
        )
    }
}

/**
 * Updater install path (v0.2.3, mirroring AG-Guard): Android
 * requires REQUEST_INSTALL_PACKAGES plus the user's one-time
 * unknown-sources allowance before this app may hand a
 * verified APK to the system installer.
 */
internal fun canInstallUpdates(context: Context): Boolean =
    context.packageManager.canRequestPackageInstalls()

internal fun unknownSourcesIntent(context: Context): Intent =
    Intent(
        Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
        Uri.parse("package:" + context.packageName),
    )

internal fun installerIntent(context: Context, apk: File): Intent {
    val uri = androidx.core.content.FileProvider.getUriForFile(
        context, context.packageName + ".fileprovider", apk,
    )
    return Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, "application/vnd.android.package-archive")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun App() {
    val context = LocalContext.current
    var drawing by remember { mutableStateOf<LoadedDrawing?>(null) }
    var status by remember {
        mutableStateOf("افتح لوحة DWG / DXF / PDF / صورة من ملفات الجهاز. اللوحة تُعالج محليًا ولا تُرفع لأي مكان.")
    }
    var busy by remember { mutableStateOf(false) }
    var pendingDwg by remember { mutableStateOf<Pair<String, String>?>(null) } // name, fingerprint

    var calibration by remember { mutableStateOf<Calibration?>(null) }
    var calibrationNote by remember { mutableStateOf("لا معايرة بعد") }
    val layerVisible = remember { mutableStateMapOf<String, Boolean>() }
    var layerSearch by remember { mutableStateOf("") }
    var layerLimit by remember { mutableStateOf(200) }
    var showLayers by remember { mutableStateOf(false) }
    var showTools by remember { mutableStateOf(false) }
    var showDiagShare by remember { mutableStateOf(false) }

    var mode by remember { mutableStateOf(Mode.INSPECT) }
    var snapOn by remember { mutableStateOf(true) }
    val measurePts = remember { mutableStateListOf<Pt>() }
    var inspectPt by remember { mutableStateOf<Pt?>(null) }
    // Element pick (v0.3.0): index into the parsed entity list,
    // and per-drawing hidden-element indices persisted in the
    // drawing state file. Hiding never touches the user's file.
    var pickedIndex by remember { mutableStateOf<Int?>(null) }
    // Search + stakeout (v0.4.0): find plot/text, guide to it.
    var showSearch by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var stakeTarget by remember { mutableStateOf<Pt?>(null) }
    var stakeLabel by remember { mutableStateOf("") }
    var stakeAlerted by remember { mutableStateOf(false) }
    // v0.5.0 layer identity: display-name renames, the chosen
    // plot/building-number layer, road layer(s) for routing,
    // and search scope — all per drawing, persisted in the
    // drawing state file. The user's file is never modified.
    val layerDisplayNames = remember { mutableStateMapOf<String, String>() }
    var plotLayer by remember { mutableStateOf<String?>(null) }
    val roadLayers = remember { mutableStateListOf<String>() }
    val searchLayers = remember { mutableStateListOf<String>() }
    var searchScopePlotOnly by remember { mutableStateOf(false) }
    var searchExactOverride by remember { mutableStateOf<Boolean?>(null) }
    var showSearchLayers by remember { mutableStateOf(false) }
    var renameLayerTarget by remember { mutableStateOf<String?>(null) }
    var renameLayerText by remember { mutableStateOf("") }
    // Unsaved-changes tracking (v0.5.1): every change autosaves
    // immediately to a draft state file, so a process kill /
    // recents swipe / flat battery cannot lose a calibration
    // made on site. The «حفظ التغييرات؟» prompt only decides
    // promote-draft-to-saved vs discard-and-revert.
    var stateDirty by remember { mutableStateOf(false) }
    var pendingCloseAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    // Assigned once saveState is defined below; markDirty is
    // only called from event handlers after composition.
    val autosaveDraft = remember { object { var fn: (() -> Boolean)? = null } }
    val discardChanges = remember { object { var fn: (() -> Unit)? = null } }
    // Road route for the current stakeout target, recomputed
    // as GPS moves; null = straight-line fallback (explained).
    var roadRoute by remember { mutableStateOf<RouteResult?>(null) }
    var roadRouteNote by remember { mutableStateOf<String?>(null) }
    val roadGraphCache = remember {
        object {
            var key: String? = null
            var graph: RoadGraph? = null
            var routeKey: String? = null
            var routeAtMs: Long = 0L
            var routeFrom: Pt? = null
            var routeFound: Boolean? = null
            var routeLogAtMs: Long = 0L
        }
    }
    fun layerLabel(name: String): String =
        layerDisplayNames[name]?.takeIf { it.isNotBlank() } ?: name
    /** Returns whether the immediate draft autosave worked. */
    fun markDirty(): Boolean {
        stateDirty = true
        // Persist NOW (draft), never only at close time.
        val ok = autosaveDraft.fn?.invoke() ?: false
        if (!ok) {
            DiagLog.log(context, "state: autosave-draft failed")
            Toast.makeText(
                context,
                "تعذر الحفظ التلقائي لتغييرات اللوحة؛ احفظ يدويًا من «طبقات»",
                Toast.LENGTH_LONG,
            ).show()
        }
        return ok
    }
    val hiddenEntities = remember { mutableStateListOf<Int>() }
    val extracted = remember { mutableStateListOf<ExtractedPoint>() }
    val checkpoints = remember { mutableStateListOf<Checkpoint>() }
    var checkpointLabel by remember { mutableStateOf("") }

    // Calibration form: 3 drawing points + 3 lat/lon pairs.
    val calDrawing = remember { mutableStateListOf<Pt?>(null, null, null) }
    val calLat = remember { mutableStateListOf("", "", "") }
    val calLon = remember { mutableStateListOf("", "", "") }
    var offsetE by remember { mutableStateOf("") }
    var offsetN by remember { mutableStateOf("") }

    // View transform: screen = offset + (x*scale, -y*scale)
    var viewScale by remember { mutableStateOf(1.0) }
    var viewOx by remember { mutableStateOf(0.0) }
    var viewOy by remember { mutableStateOf(0.0) }
    // Compass heading-up: viewRot = -heading; 0 = north-up.
    // Manual two-finger twist (v0.4.0) owns viewRot whenever the
    // compass is off — GPS on/off does not matter — and persists
    // across restarts; compass overrides it while active and
    // hands it back when switched off.
    val viewPrefs = remember {
        context.getSharedPreferences("state", Context.MODE_PRIVATE)
    }
    var manualRot by remember {
        mutableStateOf(
            normalizeRotDeg(
                viewPrefs.getFloat("manualRot", 0f).toDouble(),
            ),
        )
    }
    var viewRot by remember { mutableStateOf(manualRot) }
    var headingUp by remember { mutableStateOf(false) }
    // Perspective tilt ("3D", v0.4.0): plane projected like car
    // navigation; closed footprints extruded with assumed height.
    var tilt3d by remember { mutableStateOf(false) }
    var extrude3d by remember { mutableStateOf(true) }
    // Sun mode: high-contrast daylight view, persisted.
    var sunMode by remember {
        mutableStateOf(viewPrefs.getBoolean("sunMode", false))
    }
    var headingDeg by remember { mutableStateOf<Double?>(null) }
    var canvasW by remember { mutableStateOf(1f) }
    var canvasH by remember { mutableStateOf(1f) }

    var location by remember { mutableStateOf<Location?>(null) }
    var nowMs by remember { mutableStateOf(System.currentTimeMillis()) }
    fun locationAgeSec(): Long? =
        location?.let { max(0L, (nowMs - it.time) / 1000) }
    fun freshLocation(): Location? {
        val loc = location ?: return null
        val age = (System.currentTimeMillis() - loc.time) / 1000
        if (age > 15) {
            Toast.makeText(context, "موقع GPS قديم (عمره ${age} ثانية)؛ استنى موقعًا حديثًا قبل التسجيل", Toast.LENGTH_LONG).show()
            return null
        }
        if (loc.hasAccuracy() && loc.accuracy > 25f) {
            Toast.makeText(context, "دقة GPS ضعيفة (±${"%.0f".format(loc.accuracy)}م)؛ استنى دقة أفضل قبل التسجيل", Toast.LENGTH_LONG).show()
            return null
        }
        return loc
    }
    var tracking by remember { mutableStateOf(false) }
    var followGps by remember { mutableStateOf(true) }
    // False only when the user explicitly stopped GPS: returning
    // to the app must not silently restart tracking they turned
    // off (v0.2.0 report: "when I turn tracking off it keeps
    // tracking").
    var gpsWanted by remember { mutableStateOf(true) }
    // Last view-move decision logged, so 1-second fixes far from
    // the drawing log follow-blocked-far once, not every second.
    var lastViewDecisionLog by remember { mutableStateOf("") }

    var satelliteOn by remember { mutableStateOf(false) }
    val alphaPrefs = remember {
        context.getSharedPreferences("state", Context.MODE_PRIVATE)
    }
    var drawingAlpha by remember {
        mutableStateOf(alphaPrefs.getFloat("drawingAlpha", 1f).coerceIn(0.1f, 1f))
    }
    var satelliteAlpha by remember {
        mutableStateOf(alphaPrefs.getFloat("satelliteAlpha", 1f).coerceIn(0.1f, 1f))
    }
    val tileCache = remember { mutableStateMapOf<String, Bitmap>() }
    val lastSatZoom = remember { intArrayOf(-1) }
    var tileCacheBytes by remember { mutableStateOf(0L) }

    // Vector drawing rasterised offscreen on a background thread;
    // gestures only transform the bitmap (see Render.kt). Drawing
    // a very large number of entities per frame on the main thread caused an ANR.
    var rendered by remember { mutableStateOf<RenderedVector?>(null) }
    var rendering by remember { mutableStateOf(false) }
    var vectorIndex by remember { mutableStateOf<EntityIndex?>(null) }
    var vectorIndexFp by remember { mutableStateOf<String?>(null) }
    val renderGen = remember { intArrayOf(0) }
    // One render at a time: rapid layer toggles supersede the pending
    // render instead of piling up parallel full renders.
    val renderDispatcher = remember {
        kotlinx.coroutines.Dispatchers.Default.limitedParallelism(1)
    }

    fun toast(msg: String) {
        Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
    }

    // The log must contain recent stages even when nothing failed:
    // app start, drawing open, gestures, GPS/calibration state.
    LaunchedEffect(Unit) {
        val version = try {
            context.packageManager
                .getPackageInfo(context.packageName, 0).versionName
        } catch (_: Exception) {
            "?"
        }
        DiagLog.log(context, "app: start version=$version")
    }

    // In-app updater (AG-Guard model): check GitHub Releases on
    // open and on resume (automatic, throttled to 30 min), plus
    // a manual «تحقق من التحديثات» button in Tools. Banner only,
    // no token, no background notification. Automatic failures
    // are log-only; a manual check always shows its outcome —
    // v0.2.0/v0.2.1 failed silently (parser never matched the
    // real GitHub payload) and the user had no button to ask.
    var updateInfo by remember { mutableStateOf<ReleaseInfo?>(null) }
    var updateDismissed by remember { mutableStateOf(false) }
    var updateState by remember { mutableStateOf<String?>(null) }
    var updateBusy by remember { mutableStateOf(false) }
    // Live APK download progress (percent/MB/speed), shown in the
    // banner and Tools; null when not downloading.
    var downloadProgress by remember {
        mutableStateOf<DownloadProgress?>(null)
    }
    var updateChecking by remember { mutableStateOf(false) }
    var updateCheckMessage by remember { mutableStateOf<String?>(null) }
    // Install-permission gate (v0.2.3): a verified APK waiting
    // for the one-time unknown-sources allowance. Never a
    // silent dead-end at the system installer.
    var installPermissionNeeded by remember { mutableStateOf(false) }
    var pendingInstallApk by remember {
        mutableStateOf<java.io.File?>(null)
    }
    // Debug-only seam for the emulator gate: pre-stage a
    // pending verified APK so the permission states can be
    // driven without a real release download. Honoured only
    // in debuggable builds; release builds ignore the extra.
    val debugInstallGate = remember {
        val debuggable = context.applicationInfo.flags and
            android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE != 0
        val wanted = (context as? ComponentActivity)?.intent
            ?.getBooleanExtra("debug_install_gate", false) == true
        debuggable && wanted
    }
    // Changing REQUEST_INSTALL_PACKAGES via appops kills the
    // app process, so the emulator gate cannot grant it live;
    // this debug-only extra stands in for the granted state in
    // the gate decision. Release builds ignore it.
    val debugGateGranted = remember {
        debugInstallGate && (context as? ComponentActivity)?.intent
            ?.getBooleanExtra("debug_install_gate_granted", false) == true
    }
    fun installAllowed(): Boolean =
        canInstallUpdates(context) || debugGateGranted
    LaunchedEffect(Unit) {
        if (debugInstallGate) {
            val dir = java.io.File(context.cacheDir, "update")
                .apply { mkdirs() }
            val probe = java.io.File(dir, "debug-gate.apk")
            // Real APK (this app's own) so the system installer
            // shows its normal prompt; a dummy file only reaches
            // a parse-error dialog that killed the test process.
            if (!probe.exists() || probe.length() < 100_000) {
                java.io.File(context.applicationInfo.sourceDir)
                    .copyTo(probe, overwrite = true)
            }
            pendingInstallApk = probe
            updateInfo = ReleaseInfo(
                "9.9.9", "https://example.invalid/debug.apk", null,
            )
            installPermissionNeeded =
                installGate(installAllowed()) ==
                    InstallGate.NEEDS_PERMISSION
            updateState = if (installPermissionNeeded) {
                INSTALL_PERMISSION_EXPLANATION
            } else {
                "التحديث جاهز ومتحقق منه؛ أكّد التثبيت"
            }
            DiagLog.log(
                context,
                "update: install debug-gate needed=" +
                    installPermissionNeeded,
            )
        }
    }
    val currentVersion = remember {
        try {
            context.packageManager
                .getPackageInfo(context.packageName, 0).versionName
        } catch (_: Exception) {
            null
        }
    }
    val lastUpdateCheckMs = remember { longArrayOf(0L) }
    val updateCheckInFlight = remember { booleanArrayOf(false) }
    val updateScope = rememberCoroutineScope()

    fun checkForUpdates(manual: Boolean) {
        val current = currentVersion ?: run {
            if (manual) {
                updateCheckMessage =
                    "تعذر التحقق من التحديثات: رقم نسخة التطبيق مش معروف. جرّب تاني"
            }
            return
        }
        if (updateCheckInFlight[0]) return
        val now = System.currentTimeMillis()
        if (!manual &&
            !shouldAutoCheckUpdates(lastUpdateCheckMs[0], now)
        ) {
            return
        }
        lastUpdateCheckMs[0] = now
        updateCheckInFlight[0] = true
        updateChecking = true
        DiagLog.log(
            context,
            "update: check start manual=$manual current=v$current",
        )
        if (manual) updateCheckMessage = "جاري التحقق من التحديثات…"
        updateScope.launch {
            var httpCode: Int? = null
            var body: String? = null
            var errorName: String? = null
            kotlinx.coroutines.withContext(
                kotlinx.coroutines.Dispatchers.IO,
            ) {
                try {
                    val conn = URL(
                        "https://api.github.com/repos/" +
                            "ahmedgamalfawzyabdelaziz/site-drawing-gps" +
                            "/releases/latest",
                    ).openConnection() as HttpURLConnection
                    conn.connectTimeout = 8000
                    conn.readTimeout = 8000
                    conn.setRequestProperty(
                        "Accept", "application/vnd.github+json",
                    )
                    conn.setRequestProperty("User-Agent", "site-drawing-gps")
                    httpCode = conn.responseCode
                    if (httpCode == 200) {
                        body = conn.inputStream.use {
                            it.readBytes().toString(Charsets.UTF_8)
                        }
                    }
                } catch (e: Exception) {
                    errorName = e.javaClass.simpleName
                }
            }
            val result = evaluateUpdateCheck(
                httpCode, body, current, errorName,
            )
            DiagLog.log(
                context,
                "update: check manual=$manual result=${result.code} " +
                    "http=${httpCode ?: "none"} current=v$current " +
                    "latest=${result.info?.let { "v" + it.version } ?: "none"}",
            )
            when (result.outcome) {
                UpdateCheckOutcome.AVAILABLE -> {
                    val info = result.info!!
                    if (updateInfo?.version != info.version) {
                        updateDismissed = false
                    }
                    updateInfo = info
                    if (manual) {
                        updateCheckMessage =
                            "في تحديث جديد: v${info.version} — " +
                                "دوس «نزّل وثبّت»"
                    }
                }
                UpdateCheckOutcome.UP_TO_DATE -> {
                    if (manual) {
                        updateCheckMessage =
                            "أنت على أحدث نسخة: v$current"
                    }
                }
                UpdateCheckOutcome.FAILED -> {
                    if (manual) {
                        updateCheckMessage =
                            "تعذر التحقق من التحديثات: " +
                                updateCheckFailureReason(result.code) +
                                ". جرّب تاني"
                    }
                }
            }
            updateCheckInFlight[0] = false
            updateChecking = false
        }
    }
    LaunchedEffect(Unit) { checkForUpdates(manual = false) }

    fun signerDigests(
        packageInfo: android.content.pm.PackageInfo,
    ): Set<String> {
        val signing = packageInfo.signingInfo ?: return emptySet()
        val certs = if (signing.hasMultipleSigners()) {
            signing.apkContentsSigners
        } else {
            signing.signingCertificateHistory
        }
        return certs.map { sha256Hex(it.toByteArray()) }.toSet()
    }

    fun launchInstaller(apk: File) {
        try {
            DiagLog.log(context, "update: install installer-opened")
            context.startActivity(installerIntent(context, apk))
        } catch (e: Exception) {
            updateState = "تعذر فتح مثبّت النظام " +
                "(${e.javaClass.simpleName}). نزّل التحديث يدويًا " +
                "من صفحة الإصدارات"
            DiagLog.log(
                context,
                "update: install installer-open-failed " +
                    e.javaClass.simpleName,
            )
        }
    }

    fun openInstallPermissionSettings() {
        // Some devices/emulators have no activity for the
        // package-specific unknown-sources screen: fall back
        // to the generic list, then app details, and only
        // then explain the manual route. Never silent.
        val attempts = listOf(
            "package" to unknownSourcesIntent(context),
            "generic" to Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            ),
            "app-details" to Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:" + context.packageName),
            ),
        )
        for ((name, intent) in attempts) {
            try {
                context.startActivity(intent)
                DiagLog.log(
                    context,
                    "update: install permission-settings-opened " +
                        "via=$name",
                )
                return
            } catch (e: Exception) {
                DiagLog.log(
                    context,
                    "update: install permission-settings-failed " +
                        "via=$name ${e.javaClass.simpleName}: " +
                        "${e.message}",
                )
            }
        }
        updateState = "تعذر فتح شاشة السماح. افتح إعدادات الهاتف " +
            "← التطبيقات ← «أنا فين؟» ← السماح بالتثبيت من " +
            "هذا المصدر، وبعدين ارجع هنا"
    }

    // Returning from the unknown-sources settings (or any
    // foreground return) with a verified APK waiting: continue
    // automatically when granted, say so plainly when not.
    fun onResumeInstallGate() {
        if (!installPermissionNeeded) return
        when (
            pendingInstallAction(
                hasPendingApk = pendingInstallApk != null,
                canRequestInstalls = installAllowed(),
            )
        ) {
            PendingInstallAction.CONTINUE -> {
                val apk = pendingInstallApk!!
                installPermissionNeeded = false
                pendingInstallApk = null
                updateState = "اتفعّل السماح؛ جاري فتح المثبّت…"
                DiagLog.log(
                    context,
                    "update: install permission-granted-continue",
                )
                launchInstaller(apk)
            }
            PendingInstallAction.STILL_BLOCKED -> {
                updateState = INSTALL_PERMISSION_STILL_DENIED
                DiagLog.log(
                    context,
                    "update: install permission-still-denied",
                )
            }
            PendingInstallAction.NONE -> {
                installPermissionNeeded = false
            }
        }
    }

    fun downloadUpdate() {
        // A verified APK already waiting on the permission:
        // continue it instead of downloading again.
        val pending = pendingInstallApk
        if (pending != null) {
            if (installAllowed()) {
                installPermissionNeeded = false
                pendingInstallApk = null
                updateState = "التحديث جاهز ومتحقق منه؛ أكّد التثبيت"
                launchInstaller(pending)
            } else {
                installPermissionNeeded = true
                updateState = INSTALL_PERMISSION_EXPLANATION
                DiagLog.log(
                    context, "update: install permission-needed",
                )
            }
            return
        }
        val info = updateInfo ?: return
        if (updateBusy) return
        updateBusy = true
        updateState = "جاري تنزيل التحديث… 0٪"
        downloadProgress = DownloadProgress(0, 0, 0.0)
        thread {
            try {
                fun fetch(url: String): ByteArray {
                    val conn = URL(url).openConnection() as HttpURLConnection
                    conn.connectTimeout = 15000
                    conn.readTimeout = 60000
                    conn.setRequestProperty("User-Agent", "site-drawing-gps")
                    return conn.inputStream.use { it.readBytes() }
                }
                // Streamed APK download with live progress: the
                // percentage must visibly move (user request),
                // throttled to ~7 updates/s so recomposition
                // stays cheap. Speed is a simple elapsed average.
                fun fetchApk(url: String): ByteArray {
                    val conn = URL(url).openConnection() as HttpURLConnection
                    conn.connectTimeout = 15000
                    conn.readTimeout = 60000
                    conn.setRequestProperty("User-Agent", "site-drawing-gps")
                    val total = conn.contentLengthLong
                    val started = System.nanoTime()
                    var lastUi = 0L
                    var downloaded = 0L
                    val out = java.io.ByteArrayOutputStream()
                    conn.inputStream.use { input ->
                        val buf = ByteArray(64 * 1024)
                        while (true) {
                            val n = input.read(buf)
                            if (n < 0) break
                            out.write(buf, 0, n)
                            downloaded += n
                            val now = System.currentTimeMillis()
                            if (now - lastUi >= 140) {
                                lastUi = now
                                val secs =
                                    (System.nanoTime() - started) / 1e9
                                val progress = DownloadProgress(
                                    downloaded, total,
                                    if (secs > 0.2) {
                                        downloaded / secs
                                    } else {
                                        0.0
                                    },
                                )
                                downloadProgress = progress
                                updateState = progress.label()
                            }
                        }
                    }
                    val done = DownloadProgress(
                        downloaded,
                        if (total > 0) total else downloaded,
                        0.0,
                    )
                    downloadProgress = done
                    updateState = done.label()
                    return out.toByteArray()
                }
                val apkBytes = fetchApk(info.apkUrl)
                downloadProgress = null
                updateState = "اكتمل التنزيل 100٪؛ جاري التحقق من التحديث…"
                // Mandatory SHA-256 from the release asset.
                val expected = info.sha256Url?.let {
                    parseSha256File(fetch(it).toString(Charsets.UTF_8))
                }
                if (!verifySha256(apkBytes, expected)) {
                    updateState = "التحديث اترفض: بصمة الملف مش مطابقة. " +
                        "جرّب تاني أو نزّله يدويًا من صفحة الإصدارات"
                    DiagLog.log(context, "update: sha256 mismatch, refused")
                    return@thread
                }
                val dir = java.io.File(context.cacheDir, "update")
                    .apply { mkdirs() }
                val apkFile = java.io.File(
                    dir, "site-drawing-gps-${info.version}.apk",
                )
                apkFile.writeBytes(apkBytes)
                // Mandatory signing-certificate match with the
                // installed app before any install prompt.
                val pm = context.packageManager
                val candidate = pm.getPackageArchiveInfo(
                    apkFile.absolutePath,
                    PackageManager.GET_SIGNING_CERTIFICATES,
                )
                val installed = pm.getPackageInfo(
                    context.packageName,
                    PackageManager.GET_SIGNING_CERTIFICATES,
                )
                if (candidate == null ||
                    !signerSetsMatch(
                        signerDigests(installed), signerDigests(candidate),
                    )
                ) {
                    apkFile.delete()
                    updateState = "التحديث اترفض: توقيعه مش نفس توقيع " +
                        "التطبيق المثبت. متثبتوش من أي مصدر تاني"
                    DiagLog.log(context, "update: signer mismatch, refused")
                    return@thread
                }
                DiagLog.log(context, "update: verified v${info.version}")
                if (installGate(installAllowed()) ==
                    InstallGate.NEEDS_PERMISSION
                ) {
                    // Verified but Android will block the
                    // installer until the user allows installs
                    // from this app once: explain and route,
                    // never dead-end silently.
                    pendingInstallApk = apkFile
                    installPermissionNeeded = true
                    updateState = INSTALL_PERMISSION_EXPLANATION
                    DiagLog.log(
                        context, "update: install permission-needed",
                    )
                } else {
                    updateState =
                        "التحديث جاهز ومتحقق منه؛ أكّد التثبيت"
                    launchInstaller(apkFile)
                }
            } catch (e: Exception) {
                updateState = "تعذر تنزيل التحديث (${e.javaClass.simpleName}). " +
                    "اتأكد من الإنترنت وجرّب تاني"
                DiagLog.logThrowable(context, "update: download failed", e)
            } finally {
                updateBusy = false
                downloadProgress = null
            }
        }
    }

    fun shareDiag(fileOnly: Boolean = false) {
        try {
            shareDiagnosticsFile(context, fileOnly)
            toast("اختر التطبيق اللي هيستلم السجل: هيوصله نص السجل وملفه (.txt)")
        } catch (e: Throwable) {
            DiagLog.logThrowable(context, "diagnostics: stage=share failed", e)
            toast("تعذر مشاركة السجل: ${e.message} — جرّب «احفظ السجل كملف»")
        }
    }

    fun copyDiag() {
        val cm = context.getSystemService(
            android.content.ClipboardManager::class.java,
        )
        cm?.setPrimaryClip(
            android.content.ClipData.newPlainText(
                "سجل التشخيص",
                diagnosticsShareText(DiagLog.read(context)),
            ),
        )
        toast("اتنسخ نص السجل؛ الصقه في أي محادثة")
    }

    // Fallback when a share target drops the attachment: save the
    // .txt wherever the user picks, then attach it manually.
    val saveDiagLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/plain"),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        try {
            context.contentResolver.openOutputStream(uri)?.use {
                it.write(
                    ("site-drawing-gps diagnostics\n" + DiagLog.read(context))
                        .toByteArray(Charsets.UTF_8),
                )
            }
            DiagLog.log(context, "diagnostics: saved to picked file")
            toast("اتحفظ ملف السجل؛ ارفقه من المكان اللي اخترته")
        } catch (e: Throwable) {
            DiagLog.logThrowable(context, "diagnostics: stage=save failed", e)
            toast("تعذر حفظ السجل: ${e.message}")
        }
    }

    fun currentView() = ViewTransform(viewScale, viewOx, viewOy, viewRot)

    fun applyView(v: ViewTransform) {
        viewScale = v.scale
        viewOx = v.ox
        viewOy = v.oy
        viewRot = v.rotationDeg
    }

    fun fitView(d: LoadedDrawing, userAction: Boolean = false) {
        // Fit is an explicit view choice: GPS follow must not
        // undo it on the next 1-second fix. Far from the site
        // with follow on, fit centred the drawing and follow
        // immediately re-centred on the GPS point, so the fit
        // button looked broken and the drawing vanished
        // (phone report 2026-12-28).
        if (userAction) {
            followGps = false
            lastViewDecisionLog = "fit"
            DiagLog.log(context, "view: fit")
        }
        applyView(
            ViewTransform.fit(
                d.fitBounds, canvasW.toDouble(), canvasH.toDouble(),
                viewRot,
            ),
        )
    }

    fun storageFile(d: LoadedDrawing): File =
        File(context.filesDir, "drawing-${d.fingerprint}.json")

    fun draftFile(d: LoadedDrawing): File =
        File(context.filesDir, "drawing-${d.fingerprint}.draft.json")

    /**
     * Write current state. [draft]=true is the immediate
     * autosave (process-kill proof); false promotes to the
     * saved file and clears the draft. Returns success —
     * callers must not claim «اتحفظت» on false (v0.5.1).
     */
    fun saveState(draft: Boolean = false): Boolean {
        val d = drawing ?: return false
        return try {
            val root = JSONObject()
            root.put("name", d.name)
            calibration?.let { cal ->
                root.put(
                    "calibration",
                    JSONObject()
                        .put("originLat", cal.origin.lat)
                        .put("originLon", cal.origin.lon)
                        .put("a", cal.matrix.a).put("b", cal.matrix.b)
                        .put("c", cal.matrix.c).put("d", cal.matrix.d)
                        .put("e", cal.matrix.e).put("f", cal.matrix.f)
                        .put("maxResidual", cal.maxResidual)
                        .put("note", calibrationNote),
                )
            }
            root.put(
                "hiddenEntities",
                JSONArray().apply { hiddenEntities.forEach { put(it) } },
            )
            root.put(
                "layerDisplayNames",
                JSONObject().apply {
                    layerDisplayNames.forEach { (k, v) -> put(k, v) }
                },
            )
            plotLayer?.let { root.put("plotLayer", it) }
            root.put(
                "roadLayers",
                JSONArray().apply { roadLayers.forEach { put(it) } },
            )
            root.put(
                "searchLayers",
                JSONArray().apply { searchLayers.forEach { put(it) } },
            )
            root.put("searchScopePlotOnly", searchScopePlotOnly)
            root.put(
                "extracted",
                JSONArray().apply {
                    extracted.forEach {
                        put(
                            JSONObject().put("label", it.label)
                                .put("x", it.drawing.x).put("y", it.drawing.y),
                        )
                    }
                },
            )
            root.put(
                "checkpoints",
                JSONArray().apply {
                    checkpoints.forEach {
                        put(
                            JSONObject().put("label", it.label)
                                .put("lat", it.lat).put("lon", it.lon)
                                .put("accuracy", it.accuracy.toDouble()),
                        )
                    }
                },
            )
            val target = if (draft) draftFile(d) else storageFile(d)
            val ok = writeStateAtomically(target, root.toString())
            if (ok && !draft) {
                draftFile(d).delete()
                stateDirty = false
            }
            ok
        } catch (e: Exception) {
            DiagLog.logThrowable(context, "state: save failed draft=$draft", e)
            false
        }
    }
    autosaveDraft.fn = { saveState(draft = true) }

    /** Run [action] now, or ask to save first when dirty. */
    fun guardUnsaved(action: () -> Unit) {
        if (stateDirty && drawing != null) {
            pendingCloseAction = action
        } else {
            action()
        }
    }

    // Back with unsaved changes asks first; panels close first.
    BackHandler(enabled = stateDirty || showLayers || showTools || showSearch) {
        when {
            showSearch -> showSearch = false
            showLayers -> showLayers = false
            showTools -> showTools = false
            stateDirty -> pendingCloseAction = {
                (context as? ComponentActivity)?.finish()
            }
        }
    }
    if (pendingCloseAction != null) {
        AlertDialog(
            onDismissRequest = { pendingCloseAction = null },
            title = { Text("حفظ التغييرات؟") },
            text = {
                Text(
                    "عندك تغييرات على اللوحة دي (أسماء طبقات/عناصر " +
                        "مخفية/معايرة) محفوظة تلقائيًا كمسودة على " +
                        "الجهاز. «حفظ» يثبتها، و«تجاهل» يرجع لآخر " +
                        "حالة محفوظة. ملفك الأصلي ما بيتعدلش أبدًا.",
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (saveState()) {
                        val action = pendingCloseAction
                        pendingCloseAction = null
                        toast("اتحفظت تغييرات اللوحة")
                        DiagLog.log(context, "state: saved-on-close")
                        action?.invoke()
                    } else {
                        toast("تعذر حفظ تغييرات اللوحة؛ لسه موجودة كمسودة، حاول تاني")
                        DiagLog.log(context, "state: save-on-close failed")
                    }
                }) { Text("حفظ") }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = {
                        // Truly revert to last saved (v0.5.1):
                        // delete draft + reload saved state.
                        discardChanges.fn?.invoke()
                        val action = pendingCloseAction
                        pendingCloseAction = null
                        DiagLog.log(context, "state: discarded-on-close")
                        action?.invoke()
                    }) { Text("تجاهل") }
                    TextButton(onClick = { pendingCloseAction = null }) {
                        Text("إلغاء")
                    }
                }
            },
        )
    }
    // Rename-layer dialog: display name only, per drawing.
    val renameTarget = renameLayerTarget
    if (renameTarget != null) {
        AlertDialog(
            onDismissRequest = { renameLayerTarget = null },
            title = { Text("إعادة تسمية الطبقة") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "الاسم الأصلي في الملف: $renameTarget. الاسم " +
                            "الجديد للعرض والبحث بس وبيتحفظ للوحة " +
                            "دي؛ ملفك الأصلي ما بيتعدلش.",
                        fontSize = 13.sp,
                    )
                    OutlinedTextField(
                        value = renameLayerText,
                        onValueChange = { renameLayerText = it },
                        label = { Text("الاسم الجديد، زي: رقم مبنى") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                            .semantics {
                                contentDescription = "خانة اسم الطبقة الجديد"
                            },
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val newName = renameLayerText.trim()
                    if (newName.isEmpty() || newName == renameTarget) {
                        layerDisplayNames.remove(renameTarget)
                    } else {
                        layerDisplayNames[renameTarget] = newName
                    }
                    val savedOk = markDirty()
                    renameLayerTarget = null
                    autosavedMessage(
                        "اتسمت الطبقة «${layerLabel(renameTarget)}»", savedOk,
                    )?.let { toast(it) }
                    DiagLog.log(context, "layer: renamed")
                }) { Text("حفظ الاسم") }
            },
            dismissButton = {
                TextButton(onClick = { renameLayerTarget = null }) {
                    Text("إلغاء")
                }
            },
        )
    }

    fun loadState(d: LoadedDrawing, preferDraft: Boolean = true) {
        fun resetState() {
            calibration = null
            calibrationNote = "لا معايرة بعد"
            extracted.clear()
            checkpoints.clear()
            hiddenEntities.clear()
            pickedIndex = null
            layerDisplayNames.clear()
            plotLayer = null
            roadLayers.clear()
            searchLayers.clear()
            searchScopePlotOnly = false
            searchExactOverride = null
            roadRoute = null
            roadRouteNote = null
            roadGraphCache.key = null
            roadGraphCache.graph = null
            stateDirty = false
        }
        resetState()
        // A leftover draft = autosaved changes that survived a
        // process kill; restore them and stay dirty until
        // promoted or discarded (v0.5.1). A corrupt draft falls
        // back to the last saved state instead of blocking it
        // (v0.5.2 audit).
        val loaded = loadStateWithFallback(
            storageFile(d), draftFile(d), preferDraft,
        ) { text ->
            resetState()
            val root = JSONObject(text)
            root.optJSONObject("calibration")?.let { c ->
                val matrix = io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.Affine(
                    c.getDouble("a"), c.getDouble("b"), c.getDouble("c"),
                    c.getDouble("d"), c.getDouble("e"), c.getDouble("f"),
                )
                val inverse = matrix.invert()
                if (inverse != null) {
                    calibration = Calibration(
                        LatLon(c.getDouble("originLat"), c.getDouble("originLon")),
                        matrix, inverse, c.optDouble("maxResidual", 0.0),
                    )
                    calibrationNote = c.optString("note", "معايرة محفوظة")
                }
            }
            root.optJSONArray("hiddenEntities")?.let { arr ->
                for (i in 0 until arr.length()) {
                    hiddenEntities.add(arr.optInt(i, -1))
                }
                hiddenEntities.removeAll { it < 0 }
            }
            root.optJSONObject("layerDisplayNames")?.let { obj ->
                obj.keys().forEach { k ->
                    val v = obj.optString(k, "")
                    if (v.isNotBlank()) layerDisplayNames[k] = v
                }
            }
            plotLayer = root.optString("plotLayer", "")
                .takeIf { it.isNotBlank() }
            root.optJSONArray("roadLayers")?.let { arr ->
                for (i in 0 until arr.length()) {
                    arr.optString(i, "").takeIf { it.isNotBlank() }
                        ?.let { roadLayers.add(it) }
                }
            }
            root.optJSONArray("searchLayers")?.let { arr ->
                for (i in 0 until arr.length()) {
                    arr.optString(i, "").takeIf { it.isNotBlank() }
                        ?.let { searchLayers.add(it) }
                }
            }
            searchScopePlotOnly = root.optBoolean("searchScopePlotOnly", false)
            root.optJSONArray("extracted")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    extracted.add(
                        ExtractedPoint(
                            o.optString("label", "P${i + 1}"),
                            Pt(o.getDouble("x"), o.getDouble("y")),
                        ),
                    )
                }
            }
            root.optJSONArray("checkpoints")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    checkpoints.add(
                        Checkpoint(
                            o.optString("label", ""),
                            o.getDouble("lat"), o.getDouble("lon"),
                            o.optDouble("accuracy", 0.0).toFloat(),
                        ),
                    )
                }
            }
        }
        if (loaded != null && loaded.second) {
            stateDirty = true
            DiagLog.log(context, "state: draft-restored")
        } else if (loaded == null &&
            (storageFile(d).exists() || draftFile(d).exists())
        ) {
            resetState()
            DiagLog.log(context, "state: saved-state-unreadable")
        }
    }

    /**
     * Auto Red-Belt tie on robust bounds: far outlier entities must
     * not reject an otherwise on-grid drawing (v0.2.4 report:
     * drawings opened tiny, no GPS point, no satellite — bounds
     * inflated, binding refused, nothing explained). A local
     * 0-based drawing is still never guessed.
     */
    fun tryAutoBind(d: LoadedDrawing): Boolean {
        if (!boundsLookLikeRedBelt(d.fitBounds)) return false
        val cal = Calibration.fromRedBeltOffset(
            0.0, 0.0,
            (d.fitBounds.minX + d.fitBounds.maxX) / 2,
            (d.fitBounds.minY + d.fitBounds.maxY) / 2,
        ) ?: return false
        calibration = cal
        calibrationNote =
            "ربط تلقائي: إحداثيات اللوحة حزام أحمر (يحتاج نقطة تحقق)"
        // Persist immediately; keep an existing draft a draft
        // so unpromoted user changes are not silently promoted.
        if (draftFile(d).exists()) saveState(draft = true) else saveState()
        return true
    }

    discardChanges.fn = {
        val d = drawing
        if (d != null) {
            draftFile(d).delete()
            loadState(d, preferDraft = false)
            if (calibration == null) tryAutoBind(d)
            stateDirty = false
        }
    }

    fun onDrawingLoaded(d: LoadedDrawing) {
        drawing = d
        layerVisible.clear()
        d.vector?.layers?.forEach { layerVisible[it.name] = it.visible }
        measurePts.clear()
        inspectPt = null
        calDrawing[0] = null; calDrawing[1] = null; calDrawing[2] = null
        loadState(d)
        // A saved calibration silently wins over auto-georeference;
        // log which source is active so a large GPS offset (user
        // report: outside drawing by hundreds of metres) can be
        // diagnosed from the log without coordinates.
        val savedCalibration = calibration != null
        if (calibration == null) tryAutoBind(d)
        DiagLog.log(
            context,
            "drawing: loaded calibration=${calibration != null} " +
                "source=" + when {
                    savedCalibration -> "saved"
                    calibration != null -> "auto-redbelt"
                    else -> "none"
                } + " bind=" + bindDecisionCode(d.bounds, d.fitBounds) +
                " outlierFit=${d.fitBounds != d.bounds}",
        )
        fitView(d)
        status = d.note
        busy = false
    }

    fun loadVector(
        name: String,
        fp: String,
        sourceNote: String,
        openReader: () -> java.io.BufferedReader,
    ) {
        thread {
            try {
                DiagLog.log(context, "parse: start $sourceNote")
                val parsed = openReader().use { DxfParser.parse(it) }
                val bounds = parsed.bounds
                    ?: throw IllegalStateException("اللوحة بلا هندسة قابلة للعرض")
                val unsupported = parsed.stats.unsupported.entries
                    .sortedByDescending { it.value }.take(4)
                    .joinToString("، ") { "${it.key}×${it.value}" }
                val note = buildString {
                    append("$name: ${parsed.entities.size} عنصر، ${parsed.layers.size} طبقة. $sourceNote")
                    if (unsupported.isNotEmpty()) append(" كيانات متخطاة: $unsupported.")
                    if (parsed.stats.truncated) append(" تنبيه: اللوحة مقصوصة عند حد الأمان.")
                }
                DiagLog.log(
                    context,
                    "parse: ok entities=${parsed.entities.size} layers=${parsed.layers.size}",
                )
                (context as ComponentActivity).runOnUiThread {
                    onDrawingLoaded(LoadedDrawing(name, fp, parsed, null, bounds, note, parsed.robustBounds ?: bounds))
                }
            } catch (e: Throwable) {
                DiagLog.log(context, "parse: failed ${e.javaClass.simpleName}: ${e.message}")
                (context as ComponentActivity).runOnUiThread {
                    busy = false
                    status = if (e is OutOfMemoryError) {
                        "اللوحة أكبر من ذاكرة الجهاز المتاحة للعرض. " +
                            "جرّب نسخة DXF منظفة أو أخف."
                    } else {
                        "تعذر قراءة اللوحة: ${e.message ?: e.javaClass.simpleName}"
                    }
                }
            }
        }
    }

    fun loadBitmapDrawing(name: String, fp: String, bitmap: Bitmap, note: String) {
        val bounds = Bounds(0.0, 0.0, bitmap.width.toDouble(), bitmap.height.toDouble())
        onDrawingLoaded(LoadedDrawing(name, fp, null, bitmap, bounds, note))
    }

    fun openBytes(name: String, bytes: ByteArray) {
        showDiagShare = false
        if (bytes.size > MAX_FILE_BYTES) {
            busy = false
            status = "الملف أكبر من حد الأمان (64MB)."
            return
        }
        val fp = fingerprint(bytes)
        val kind = Formats.sniff(bytes, name)
        DiagLog.log(context, "open: kind=$kind bytes=${bytes.size}")
        when (kind) {
            Formats.Kind.DXF -> {
                busy = true
                status = "جاري قراءة DXF محليًا…"
                loadVector(name, fp, "DXF أصلي.") {
                    java.io.BufferedReader(
                        java.io.InputStreamReader(
                            java.io.ByteArrayInputStream(bytes), Charsets.ISO_8859_1,
                        ),
                    )
                }
            }
            Formats.Kind.DWG -> {
                busy = true
                val version = Formats.dwgVersion(bytes) ?: "غير معروف"
                status = "جاري تحويل DWG ($version) داخل الجهاز بمحرك LibreDWG…"
                thread {
                    try {
                        DwgIo.input(context).writeBytes(bytes)
                        DwgIo.output(context).delete()
                        (context as ComponentActivity).runOnUiThread {
                            pendingDwg = name to fp
                        }
                    } catch (e: Throwable) {
                        DiagLog.logThrowable(context, "open: stage=dwg-prepare failed", e)
                        (context as ComponentActivity).runOnUiThread {
                            busy = false
                            status = "تعذر تجهيز ملف DWG: ${e.message ?: e.javaClass.simpleName}"
                        }
                    }
                }
            }
            Formats.Kind.PDF -> {
                busy = true
                thread {
                    try {
                        val tmp = File(context.cacheDir, "input.pdf")
                        tmp.writeBytes(bytes)
                        val pfd = ParcelFileDescriptor.open(
                            tmp, ParcelFileDescriptor.MODE_READ_ONLY,
                        )
                        val renderer = PdfRenderer(pfd)
                        val page = renderer.openPage(0)
                        val scale = 2200.0 / max(page.width, page.height)
                        val bitmap = Bitmap.createBitmap(
                            max(1, (page.width * scale).toInt()),
                            max(1, (page.height * scale).toInt()),
                            Bitmap.Config.ARGB_8888,
                        )
                        bitmap.eraseColor(android.graphics.Color.WHITE)
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        page.close()
                        renderer.close()
                        pfd.close()
                        (context as ComponentActivity).runOnUiThread {
                            loadBitmapDrawing(
                                name, fp, bitmap,
                                "$name: أول صفحة PDF كصورة للمعايرة (بلا طبقات).",
                            )
                        }
                    } catch (e: Throwable) {
                        (context as ComponentActivity).runOnUiThread {
                            busy = false
                            status = "تعذر قراءة PDF: ${e.message}"
                        }
                    }
                }
            }
            Formats.Kind.IMAGE -> {
                busy = true
                thread {
                    try {
                        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
                        var sample = 1
                        while (max(opts.outWidth, opts.outHeight) / sample > 4096) sample *= 2
                        val bitmap = BitmapFactory.decodeByteArray(
                            bytes, 0, bytes.size,
                            BitmapFactory.Options().apply { inSampleSize = sample },
                        ) ?: throw IllegalStateException("صورة غير صالحة")
                        (context as ComponentActivity).runOnUiThread {
                            loadBitmapDrawing(name, fp, bitmap, "$name: صورة للمعايرة (بلا طبقات).")
                        }
                    } catch (e: Throwable) {
                        (context as ComponentActivity).runOnUiThread {
                            busy = false
                            status = "تعذر قراءة الصورة: ${e.message}"
                        }
                    }
                }
            }
            null -> {
                busy = false
                status = "صيغة غير مدعومة. المدعوم: DWG, DXF, PDF, PNG, JPG, WebP."
            }
        }
    }

    fun openSample() {
        busy = true
        thread {
            try {
                val bytes = context.assets.open("sample.dxf").use { it.readBytes() }
                (context as ComponentActivity).runOnUiThread {
                    openBytes("sample.dxf", bytes)
                }
            } catch (e: Throwable) {
                (context as ComponentActivity).runOnUiThread {
                    busy = false
                    status = "تعذر فتح العينة: ${e.message}"
                }
            }
        }
    }

    fun openUri(uri: Uri) {
        busy = true
        status = "جاري فتح الملف من الجهاز…"
        thread {
            try {
                // Size check before loading the whole file into memory.
                var declaredSize = -1L
                context.contentResolver.query(uri, null, null, null, null)?.use { c ->
                    val idx = c.getColumnIndex(OpenableColumns.SIZE)
                    if (idx >= 0 && c.moveToFirst() && !c.isNull(idx)) {
                        declaredSize = c.getLong(idx)
                    }
                }
                if (declaredSize > MAX_FILE_BYTES) {
                    throw IllegalStateException("الملف أكبر من حد الأمان (64MB)")
                }
                val bytes = context.contentResolver.openInputStream(uri)?.use { input ->
                    val out = java.io.ByteArrayOutputStream()
                    val buf = ByteArray(64 * 1024)
                    var total = 0L
                    while (true) {
                        val n = input.read(buf)
                        if (n < 0) break
                        total += n
                        if (total > MAX_FILE_BYTES) {
                            throw IllegalStateException("الملف أكبر من حد الأمان (64MB)")
                        }
                        out.write(buf, 0, n)
                    }
                    out.toByteArray()
                } ?: throw IllegalStateException("تعذر فتح الملف")
                val name = displayName(context, uri)
                (context as ComponentActivity).runOnUiThread { openBytes(name, bytes) }
            } catch (e: Throwable) {
                (context as ComponentActivity).runOnUiThread {
                    busy = false
                    status = "تعذر فتح الملف: ${e.message}"
                }
            }
        }
    }
    val openLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        try {
            context.contentResolver.takePersistableUriPermission(
                uri, Intent.FLAG_GRANT_READ_URI_PERMISSION,
            )
            context.getSharedPreferences("state", Context.MODE_PRIVATE)
                .edit().putString("lastDrawingUri", uri.toString()).apply()
        } catch (_: Exception) {
        }
        guardUnsaved { openUri(uri) }
    }
    // The drawing changes every visit: offer the last one, never force it.
    val lastDrawingUri = remember {
        context.getSharedPreferences("state", Context.MODE_PRIVATE)
            .getString("lastDrawingUri", null)
    }

    val csvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv"),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val cal = calibration
        val csv = buildString {
            append("label,drawing_x,drawing_y,lat,lon,red_belt_e,red_belt_n\n")
            extracted.forEach { p ->
                val ll = cal?.drawingToLatLon(p.drawing.x, p.drawing.y)
                val en = ll?.let { Geo.latLonToRedBelt(it.lat, it.lon) }
                append(
                    listOf(
                        Measure.csvCell(p.label),
                        "%.3f".format(p.drawing.x), "%.3f".format(p.drawing.y),
                        ll?.let { "%.7f".format(it.lat) } ?: "",
                        ll?.let { "%.7f".format(it.lon) } ?: "",
                        en?.let { "%.2f".format(it.easting) } ?: "",
                        en?.let { "%.2f".format(it.northing) } ?: "",
                    ).joinToString(","),
                )
                append("\n")
            }
        }
        try {
            context.contentResolver.openOutputStream(uri)?.use {
                it.write(csv.toByteArray(Charsets.UTF_8))
            }
            toast("اتصدّر CSV محليًا")
        } catch (e: Throwable) {
            toast("تعذر التصدير: ${e.message}")
        }
    }

    // --- GPS ---
    val locationManager = remember {
        context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    }
    val listener = remember {
        object : LocationListener {
            override fun onLocationChanged(loc: Location) {
                if (location == null) {
                    // Accuracy only, never coordinates.
                    DiagLog.log(
                        context,
                        "gps: first fix accuracyM=" +
                            if (loc.hasAccuracy()) "%.0f".format(loc.accuracy) else "?",
                    )
                }
                location = loc
            }
            @Deprecated("deprecated")
            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
            override fun onProviderEnabled(provider: String) {}
            override fun onProviderDisabled(provider: String) {}
        }
    }
    fun hasFine() = ContextCompat.checkSelfPermission(
        context, Manifest.permission.ACCESS_FINE_LOCATION,
    ) == PackageManager.PERMISSION_GRANTED
    fun hasCoarse() = ContextCompat.checkSelfPermission(
        context, Manifest.permission.ACCESS_COARSE_LOCATION,
    ) == PackageManager.PERMISSION_GRANTED
    fun stopTracking(userInitiated: Boolean) {
        try {
            locationManager.removeUpdates(listener)
        } catch (_: Exception) {
        }
        tracking = false
        followGps = false
        location = null
        if (userInitiated) gpsWanted = false
        DiagLog.log(context, "gps: tracking stopped user=$userInitiated")
    }

    fun startTracking() {
        if (!hasFine() && !hasCoarse()) return
        gpsWanted = true
        try {
            val provider = if (hasFine()) {
                LocationManager.GPS_PROVIDER
            } else {
                status = "⚠️ إذن موقع تقريبي فقط: الدقة ضعيفة جدًا. " +
                    "فعّل «الموقع الدقيق» للتطبيق من إعدادات الهاتف."
                LocationManager.NETWORK_PROVIDER
            }
            // Live data only: never seed from a last-known fix. The point
            // appears only when a fresh fix arrives after opening.
            location = null
            locationManager.requestLocationUpdates(provider, 1000L, 0.5f, listener)
            tracking = true
        } catch (e: Throwable) {
            status = "تعذر تشغيل GPS: ${e.message}"
        }
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { result ->
        when {
            result[Manifest.permission.ACCESS_FINE_LOCATION] == true -> startTracking()
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true -> {
                toast("اخترت الموقع التقريبي؛ الدقة ضعيفة. فعّل الموقع الدقيق من الإعدادات")
                startTracking()
            }
            else -> toast("إذن الموقع مرفوض؛ GPS لن يعمل")
        }
    }
    var permissionAskedThisSession by remember { mutableStateOf(false) }
    DisposableEffect(Unit) {
        val activity = context as ComponentActivity
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            when (event) {
                androidx.lifecycle.Lifecycle.Event.ON_RESUME -> {
                    onResumeInstallGate()
                    // Recheck updates on return to foreground too
                    // (throttled inside), not only cold start: the
                    // process may have been alive since before a
                    // release was published.
                    checkForUpdates(manual = false)
                    // Every open/return: drop any old point and request a
                    // fresh live fix when permission is already granted.
                    location = null
                    if ((hasFine() || hasCoarse()) && gpsWanted) {
                        startTracking()
                    } else if (!hasFine() && !hasCoarse() &&
                        !permissionAskedThisSession
                    ) {
                        permissionAskedThisSession = true
                        permissionLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION,
                            ),
                        )
                    }
                }
                androidx.lifecycle.Lifecycle.Event.ON_PAUSE -> {
                    // Pause only: gpsWanted survives, so resume
                    // restarts unless the user stopped GPS.
                    try {
                        locationManager.removeUpdates(listener)
                    } catch (_: Exception) {
                    }
                    tracking = false
                    location = null
                }
                else -> {}
            }
        }
        activity.lifecycle.addObserver(observer)
        onDispose {
            activity.lifecycle.removeObserver(observer)
            try {
                locationManager.removeUpdates(listener)
            } catch (_: Exception) {
            }
        }
    }

    LaunchedEffect(tracking) {
        while (tracking) {
            nowMs = System.currentTimeMillis()
            kotlinx.coroutines.delay(1000)
        }
    }

    val gpsDrawingPt: Pt? = run {
        val loc = location
        val cal = calibration
        if (loc != null && cal != null) cal.latLonToDrawing(loc.latitude, loc.longitude)
        else null
    }

    // Compass heading-up: rotation-vector sensor, circular
    // low-pass smoothing (raw values jitter), magnetic
    // declination corrected to true north when a fix is known.
    // The drawing rotates around the screen centre; gestures,
    // measurement and the GPS dot all go through the same
    // ViewTransform rotation, so they stay correct.
    var compassWarned by remember { mutableStateOf(false) }
    DisposableEffect(headingUp) {
        if (!headingUp) {
            onDispose { }
        } else {
            val sensorManager = context.getSystemService(
                Context.SENSOR_SERVICE,
            ) as SensorManager
            val sensor = sensorManager.getDefaultSensor(
                Sensor.TYPE_ROTATION_VECTOR,
            )
            if (sensor == null) {
                toast("الهاتف ده مفيهوش حساس بوصلة؛ اللوحة هتفضل ثابتة على الشمال")
                headingUp = false
                onDispose { }
            } else {
                val listener = object : SensorEventListener {
                    override fun onSensorChanged(event: SensorEvent) {
                        val matrix = FloatArray(9)
                        SensorManager.getRotationMatrixFromVector(
                            matrix, event.values,
                        )
                        val orientation = FloatArray(3)
                        SensorManager.getOrientation(matrix, orientation)
                        var heading = normalizeDeg(
                            Math.toDegrees(orientation[0].toDouble()),
                        )
                        location?.let { loc ->
                            val declination = GeomagneticField(
                                loc.latitude.toFloat(),
                                loc.longitude.toFloat(),
                                loc.altitude.toFloat(),
                                System.currentTimeMillis(),
                            ).declination
                            heading = normalizeDeg(heading + declination)
                        }
                        val prev = headingDeg
                        val smoothed = if (prev == null) {
                            heading
                        } else {
                            smoothHeadingDeg(prev, heading, 0.18)
                        }
                        // Ignore sub-degree jitter: every state
                        // write recomposes the whole viewer and
                        // recomputes satellite tiles, which lagged
                        // zoom with compass+satellite on.
                        if (prev != null) {
                            var diff = normalizeDeg(smoothed - prev)
                            if (diff > 180.0) diff -= 360.0
                            if (kotlin.math.abs(diff) < 0.4) return
                        }
                        headingDeg = smoothed
                        val v = currentView().withRotation(
                            -smoothed,
                            canvasW.toDouble() / 2,
                            canvasH.toDouble() / 2,
                        )
                        viewOx = v.ox
                        viewOy = v.oy
                        viewRot = v.rotationDeg
                    }

                    override fun onAccuracyChanged(
                        sensor: Sensor?, accuracy: Int,
                    ) {
                        if (accuracy <= SensorManager.SENSOR_STATUS_ACCURACY_LOW &&
                            !compassWarned
                        ) {
                            compassWarned = true
                            toast(
                                "دقة البوصلة ضعيفة دلوقتي؛ حرّك الهاتف على " +
                                    "شكل 8 بعيد عن الحديد عشان تعايرها",
                            )
                            DiagLog.log(context, "compass: low accuracy")
                        }
                    }
                }
                sensorManager.registerListener(
                    listener, sensor, SensorManager.SENSOR_DELAY_UI,
                )
                DiagLog.log(context, "compass: heading-up on")
                onDispose {
                    sensorManager.unregisterListener(listener)
                    DiagLog.log(context, "compass: heading-up off")
                }
            }
        }
    }

    // Re-rasterise in the background when the view leaves the
    // current bitmap's coverage/zoom, layers change, or a new
    // drawing loads. This is a polling loop, NOT an effect keyed
    // on the view: in compass mode heading updates change
    // viewOx/viewOy/viewRot many times a second, and an effect
    // keyed on them was cancelled and restarted before its settle
    // delay ever elapsed, so the bitmap was never re-rasterised
    // while compass was on — zooming out showed only the old
    // zoomed-in patch and zooming in stayed pixelated until
    // compass was turned off (phone report 2026-12-28).
    val layerKey = layerVisible.entries.fold(17) { acc, e ->
        acc * 31 + e.key.hashCode() + if (e.value) 1 else 0
    } * 31 + hiddenEntities.fold(7) { acc, i -> acc * 31 + i } +
        if (sunMode) 1000003 else 0
    val effectiveAlpha = if (satelliteOn) drawingAlpha else 1f
    LaunchedEffect(drawing, layerKey, effectiveAlpha) {
        val d = drawing
        val vector = d?.vector
        if (d == null || vector == null) {
            rendered = null
            return@LaunchedEffect
        }
        var lastScale = -1.0
        var stableChecks = 0
        var lastRenderDoneAt = 0L
        while (true) {
            val cur = rendered
            val need = canvasW > 1f && canvasH > 1f && (
                cur == null || cur.fingerprint != d.fingerprint ||
                    cur.layerKey != layerKey ||
                    cur.alphaBucket != (effectiveAlpha * 20).toInt() ||
                    !cur.covers(
                        viewScale, viewOx, viewOy,
                        canvasW, canvasH, viewRot,
                    )
                )
            if (!need) {
                stableChecks = 0
                kotlinx.coroutines.delay(120)
                continue
            }
            // Wait for the zoom to settle briefly so a pinch does
            // not rasterise every intermediate scale, but never
            // let continuous heading jitter starve the render:
            // scale stability is what matters, not offset/rotation.
            if (cur != null && cur.fingerprint == d.fingerprint &&
                kotlin.math.abs(viewScale - lastScale) >
                viewScale * 0.02
            ) {
                lastScale = viewScale
                stableChecks = 0
                kotlinx.coroutines.delay(90)
                continue
            }
            if (cur != null && cur.fingerprint == d.fingerprint &&
                ++stableChecks < 2
            ) {
                kotlinx.coroutines.delay(90)
                continue
            }
            // A bitmap is already on screen: never re-raster in a
            // tight loop (v0.2.5 compass coverage could never pass
            // and renders repeated ~10x/second, flickering the
            // progress pill). Background refresh at most ~1.5/s;
            // the visible bitmap keeps rotating meanwhile.
            if (cur != null && cur.fingerprint == d.fingerprint &&
                System.currentTimeMillis() - lastRenderDoneAt < 650
            ) {
                kotlinx.coroutines.delay(120)
                continue
            }
            stableChecks = 0
            val gen = ++renderGen[0]
            val snapScale = viewScale
            val snapOx = viewOx
            val snapOy = viewOy
            val snapRot = viewRot
            val snapW = canvasW
            val snapH = canvasH
            rendering = true
            try {
                val index = if (vectorIndexFp == d.fingerprint) {
                    vectorIndex!!
                } else {
                    kotlinx.coroutines.withContext(
                        kotlinx.coroutines.Dispatchers.Default,
                    ) {
                        EntityIndex(vector)
                    }.also {
                        vectorIndex = it
                        vectorIndexFp = d.fingerprint
                    }
                }
                val visibleLayer = BooleanArray(vector.layers.size) { i ->
                    layerVisible[vector.layers[i].name] != false
                }
                val result = kotlinx.coroutines.withContext(renderDispatcher) {
                    renderVector(
                        index, visibleLayer, d.fingerprint, layerKey,
                        effectiveAlpha, snapScale, snapOx, snapOy,
                        snapW, snapH,
                        isCurrent = { gen == renderGen[0] },
                        rotationDeg = snapRot,
                        // Wider margin in compass mode so rotating
                        // the phone does not expose unrendered corners.
                        marginFrac = if (headingUp || snapRot != 0.0) 0.55 else 0.3,
                        coverRotation = headingUp || snapRot != 0.0,
                        hiddenEntities = hiddenEntities.toSet(),
                        strokeScale = if (sunMode) 1.9 else 1.0,
                    )
                }
                if (result != null && gen == renderGen[0]) {
                    rendered = result
                    DiagLog.log(
                        context,
                        "render: entities=${index.size} " +
                            "drawn=${result.drawn} " +
                            "lodSkipped=${result.lodSkipped} " +
                            "culled=${result.culled} " +
                            "ms=${result.renderMs}",
                    )
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Throwable) {
                DiagLog.logThrowable(context, "render: stage=failed", e)
                status = "تعذر رسم اللوحة: " +
                    (e.message ?: e.javaClass.simpleName)
                kotlinx.coroutines.delay(1000)
            } finally {
                if (gen == renderGen[0]) rendering = false
                lastRenderDoneAt = System.currentTimeMillis()
            }
        }
    }

    /**
     * The ONLY GPS-driven view move, gated by [followDecision]:
     * a far point never drags the view off the drawing, not even
     * on an explicit locate tap — turning GPS on far from the
     * site used to centre on the far point and the drawing
     * vanished (v0.2.7 phone report). Returns true when centred.
     */
    fun centerOnGps(explicit: Boolean): Boolean {
        val p = gpsDrawingPt ?: return false
        val d = drawing ?: return false
        return when (val decision = followDecision(
            p, d.fitBounds, currentView(),
            canvasW.toDouble(), canvasH.toDouble(), explicit,
        )) {
            is FollowDecision.Drag -> {
                val v = currentView()
                    .centeredOn(p, canvasW.toDouble(), canvasH.toDouble())
                viewOx = v.ox
                viewOy = v.oy
                if (lastViewDecisionLog != "follow-drag") {
                    lastViewDecisionLog = "follow-drag"
                    DiagLog.log(context, "view: follow-drag explicit=$explicit")
                }
                true
            }
            is FollowDecision.BlockedFar -> {
                if (lastViewDecisionLog != "follow-blocked-far") {
                    lastViewDecisionLog = "follow-blocked-far"
                    DiagLog.log(
                        context,
                        "view: follow-blocked-far explicit=$explicit",
                    )
                }
                if (explicit) {
                    toast(
                        "موقعك بعيد عن اللوحة، فالعرض فضل عليها؛ " +
                            "السهم والمسافة فوق بيورّوك الاتجاه",
                    )
                }
                false
            }
            FollowDecision.Stay -> false
        }
    }

    // Follow must never fight the user's fingers: recentring on
    // every 1-second fix made pan/zoom jump back (v0.1.6 report).
    // Centre once when the dot is off-screen; while following, only
    // recentre when the dot is about to leave the viewport. Any
    // manual pan/zoom turns follow off (see gesture handler).
    // The followDecision gate additionally blocks every far
    // point: judged against the robust fit bounds, NOT the full
    // bounds (far outliers inflate those), and auto follow never
    // makes a huge jump to an in-rectangle but distant point.
    LaunchedEffect(gpsDrawingPt, followGps, tracking, drawing) {
        if (gpsDrawingPt != null && drawing != null && followGps && tracking) {
            centerOnGps(explicit = false)
        }
    }

    // Stakeout proximity alert: vibrate + beep once on arrival
    // (<=2m), re-arm after moving away (>5m). GPS accuracy
    // bounds this — the toast says so, never a survey claim.
    LaunchedEffect(gpsDrawingPt, stakeTarget) {
        val gp = gpsDrawingPt
        val target = stakeTarget
        if (gp == null || target == null || calibration == null) {
            return@LaunchedEffect
        }
        val g = stakeoutGuidance(
            gp, target, headingDeg, calibration!!.scale(),
        )
        val distM = g.distanceUnits * calibration!!.scale()
        if (g.arrived && !stakeAlerted) {
            stakeAlerted = true
            DiagLog.log(context, "stakeout: arrived")
            try {
                val vib = context.getSystemService(
                    android.os.Vibrator::class.java,
                )
                vib?.vibrate(
                    android.os.VibrationEffect.createWaveform(
                        longArrayOf(0, 250, 120, 250), -1,
                    ),
                )
                android.media.ToneGenerator(
                    android.media.AudioManager.STREAM_NOTIFICATION, 90,
                ).startTone(
                    android.media.ToneGenerator.TONE_PROP_BEEP, 400,
                )
            } catch (_: Throwable) {
            }
            toast("وصلت لهدف التوجيه تقريبًا (في حدود دقة GPS)؛ أكّد بنقطة معروفة قبل التوقيع")
        } else if (distM > 5.0 && stakeAlerted) {
            stakeAlerted = false
        }
    }

    // Road route (v0.5.0): guide along road lines, not through
    // buildings. Graph built once per drawing + road-layer
    // choice and cached; A* rerun as GPS moves. No connected
    // road path = straight line + plain message, never invented.
    LaunchedEffect(
        gpsDrawingPt, stakeTarget, roadLayers.toList(), drawing,
    ) {
        val gp = gpsDrawingPt
        val target = stakeTarget
        val vec = drawing?.vector
        if (gp == null || target == null || vec == null) {
            roadRoute = null
            roadRouteNote = null
            return@LaunchedEffect
        }
        val chosen = roadLayers.toSet()
        val effective = chosen.ifEmpty {
            roadLayersByName(vec.layers.map { it.name }).toSet()
        }
        if (effective.isEmpty()) {
            roadRoute = null
            roadRouteNote =
                "علّم طبقات الطرق من «طبقات» (زر «طريق») عشان " +
                    "التوجيه يمشي على الطريق؛ دلوقتي خط مستقيم"
            return@LaunchedEffect
        }
        val fp = drawing!!.fingerprint
        val key = fp + "|" + effective.sorted().joinToString(",")
        // Throttle (v0.5.1): GPS fixes ~1/sec must not rerun
        // A* + log every fix; recompute on key change, 5s, or
        // 10m moved. The kept route is at most that stale.
        val routeKey = key + "|" + target.x + "," + target.y
        val mpu = calibration?.scale() ?: 1.0
        val moved = roadGraphCache.routeFrom?.let {
            hypot(gp.x - it.x, gp.y - it.y)
        } ?: Double.MAX_VALUE
        if (!shouldRecomputeRoute(
                roadGraphCache.routeKey == routeKey,
                roadGraphCache.routeAtMs,
                System.currentTimeMillis(),
                moved, mpu,
            )
        ) {
            return@LaunchedEffect
        }
        val result = kotlinx.coroutines.withContext(
            kotlinx.coroutines.Dispatchers.Default,
        ) {
            val graph = if (roadGraphCache.key == key) {
                roadGraphCache.graph
            } else {
                val span = max(
                    drawing!!.fitBounds.width,
                    drawing!!.fitBounds.height,
                )
                val tol = (span * 0.001).coerceIn(0.1, 5.0)
                buildRoadGraph(vec.entities, effective, tol).also {
                    roadGraphCache.key = key
                    roadGraphCache.graph = it
                }
            }
            // Cap straight snap legs at 500m: beyond that the
            // "route" would mostly be a straight cut, so fall
            // back honestly instead (v0.5.1).
            graph?.let { findRoute(it, gp, target, maxSnapUnits = 500.0 / mpu) }
        }
        roadGraphCache.routeKey = routeKey
        roadGraphCache.routeAtMs = System.currentTimeMillis()
        roadGraphCache.routeFrom = gp
        roadRoute = result
        roadRouteNote = when {
            result != null && chosen.isEmpty() ->
                "التوجيه على طبقات طرق مقترحة بالاسم؛ عدّلها من «طبقات»"
            result != null -> null
            else ->
                "لا يوجد طريق متصل في اللوحة بين مكانك والهدف " +
                    "(أو الطريق أبعد من 500 م)؛ الخط المستقيم تقريبي"
        }
        val nowMsRoute = System.currentTimeMillis()
        if (roadGraphCache.routeFound != (result != null) ||
            nowMsRoute - roadGraphCache.routeLogAtMs >= 30_000L
        ) {
            roadGraphCache.routeFound = result != null
            roadGraphCache.routeLogAtMs = nowMsRoute
            DiagLog.log(
                context,
                "route: found=${result != null} layers=${effective.size}",
            )
        }
    }

    /** Screen tap -> plane coords (undo 3D tilt) -> drawing. */
    fun screenToPlane(offset: Offset): Offset {
        if (!tilt3d || canvasW <= 1f || canvasH <= 1f) return offset
        val q = applyHomography(
            tiltInverseHomography(
                canvasW.toDouble(), canvasH.toDouble(), TILT_PITCH_DEG,
            ),
            offset.x.toDouble(), offset.y.toDouble(),
        )
        return Offset(q.x.toFloat(), q.y.toFloat())
    }

    fun screenToDrawing(offset: Offset): Pt {
        val plane = screenToPlane(offset)
        return currentView().screenToDrawing(
            plane.x.toDouble(), plane.y.toDouble(),
        )
    }

    fun snapped(p: Pt): Pt {
        val d = drawing ?: return p
        if (!snapOn || d.vector == null) return p
        val threshold = 16.0 / viewScale
        // Spatial index keeps snapping fast on very-large-drawing drawings.
        val index = vectorIndex?.takeIf { vectorIndexFp == d.fingerprint }
        val candidates = if (index != null) {
            index.query(
                Bounds(
                    p.x - threshold, p.y - threshold,
                    p.x + threshold, p.y + threshold,
                ),
            ).map { index.entities[it] }
        } else {
            d.vector.entities
        }
        val visible = candidates.filter { layerVisible[it.layer] != false }
        return Measure.snap(visible, p, threshold) ?: p
    }

    /**
     * AutoCAD-style identify: nearest visible entity to the tap
     * (screen-sized tolerance, rotation/zoom already folded into
     * [raw] by the view transform). A miss always says so.
     */
    fun pickAt(raw: Pt) {
        val d = drawing
        val vector = d?.vector
        if (d == null || vector == null) {
            toast("التحديد بيشتغل على لوحات DWG/DXF؛ افتح لوحة الأول")
            return
        }
        val tolerance = 28.0 / viewScale
        val index = vectorIndex?.takeIf { vectorIndexFp == d.fingerprint }
        // Candidates: index query around the tap, widened so a
        // containing square whose bbox covers the tap is included.
        val candidates = index?.query(
            Bounds(
                raw.x - tolerance, raw.y - tolerance,
                raw.x + tolerance, raw.y + tolerance,
            ),
        )
        val hidden = hiddenEntities.toSet()
        val hit = pickEntity(vector.entities, candidates, raw, tolerance) { i ->
            i !in hidden &&
                layerVisible[vector.entities[i].layer] != false
        }
        pickedIndex = hit
        if (hit == null) {
            toast("مفيش عنصر قريب من دوسة دي؛ كبّر وقرّب من الخط أو المربع ودوس عليه")
            DiagLog.log(context, "pick: miss")
        } else {
            DiagLog.log(
                context,
                "pick: hit type=${vector.entities[hit].type}",
            )
        }
    }

    fun onTap(offset: Offset) {
        val raw = screenToDrawing(offset)
        if (mode == Mode.PICK) {
            pickAt(raw)
            return
        }
        val p = snapped(raw)
        when (mode) {
            Mode.INSPECT -> inspectPt = p
            Mode.PICK -> Unit // handled above, no snapping
            Mode.DISTANCE, Mode.AREA -> measurePts.add(p)
            Mode.EXTRACT -> {
                extracted.add(ExtractedPoint("P${extracted.size + 1}", p))
                markDirty()
            }
            Mode.CALIBRATE -> {
                val slot = calDrawing.indexOfFirst { it == null }
                if (slot >= 0) calDrawing[slot] = p
                else toast("النقط الثلاث ممتلئة؛ امسح واحدة أولًا")
            }
        }
    }

    fun metresPerDrawingUnit(): Double? {
        calibration?.let { return it.scale() }
        return drawing?.vector?.let { DxfParser.metresPerUnit(it.insUnits) }
    }

    // Plain-language GPS-dot state: accuracy alone showing while
    // no dot is visible (v0.1.6 report) must always be explained.
    val gpsBanner: String? = run {
        val d = drawing
        when {
            d == null -> null
            calibration == null ->
                "📍 موقعك مش هيظهر على اللوحة لسه: اللوحة مش مربوطة " +
                    "بالموقع. دوس «اربط اللوحة» وعاير بـ3 نقط أو اكتب " +
                    "إزاحة الحزام الأحمر. دقة GPS 3–10م، مش بديل توتال ستيشن."
            location == null && tracking ->
                "📍 جارٍ تحديد موقعك… النقطة الزرقا هتظهر أول ما ييجي موقع حي."
            location == null ->
                "📍 GPS متوقف: دوس «حدّد مكاني» تحت عشان النقطة الزرقا تظهر."
            else -> {
                val p = gpsDrawingPt
                val vis = if (p == null) {
                    null
                } else {
                    gpsVisibility(
                        p, d.fitBounds,
                        currentView(),
                        canvasW.toDouble(), canvasH.toDouble(),
                    )
                }
                when (vis) {
                    is GpsVisibility.OutsideDrawing -> {
                        val distM = vis.distanceUnits *
                            (calibration?.scale() ?: 1.0)
                        val distText = if (distM >= 1000) {
                            "${"%.1f".format(distM / 1000)} كم"
                        } else {
                            "${"%.0f".format(distM)}م"
                        }
                        "📍 موقعك بره حدود اللوحة بحوالي " +
                            "$distText — السهم على طرف " +
                            "الشاشة بيوريك الاتجاه، والعرض هيفضل " +
                            "على اللوحة لحد ما تقرب منها. لو انت " +
                            "واقف جوه الموقع فعلًا يبقى " +
                            "الربط/المعايرة محتاج مراجعة."
                    }
                    is GpsVisibility.OffScreen ->
                        "📍 موقعك على اللوحة بس بره الشاشة دلوقتي — " +
                            "السهم على الطرف بيوريك الاتجاه، أو دوس " +
                            "«حدّد مكاني» للتوسيط عليه."
                    else -> null
                }
            }
        }
    }

    var statusExpanded by remember { mutableStateOf(false) }
    var bannerExpanded by remember { mutableStateOf(false) }
    val layoutDir = androidx.compose.ui.platform.LocalLayoutDirection.current
    val panelSlide = if (layoutDir == androidx.compose.ui.unit.LayoutDirection.Rtl) 1 else -1

    Column(
        modifier = Modifier.fillMaxSize().background(Navy)
            .statusBarsPadding().navigationBarsPadding(),
    ) {
        // Compact top bar (Direction B): title + tie state, open action.
        Row(
            modifier = Modifier.fillMaxWidth()
                .background(NavyPanelSolid)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "أنا فين؟",
                    fontWeight = FontWeight.Bold,
                    fontSize = 19.sp,
                    maxLines = 1,
                    softWrap = false,
                )
                Text(
                    if (drawing != null) calibrationNote
                    else "موقعك بالـGPS على لوحة الأوتوكاد • معالجة محلية",
                    fontSize = 12.sp,
                    color = Muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Button(
                onClick = { openLauncher.launch(arrayOf("*/*")) },
                enabled = !busy,
                modifier = Modifier.height(48.dp)
                    .semantics { contentDescription = "افتح لوحة" },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Teal, contentColor = Color.White,
                ),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
            ) {
                RailIcon("folder", Color.White, Modifier.height(20.dp).width(20.dp))
                Text(
                    "  افتح لوحة",
                    maxLines = 1, softWrap = false, fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
        // Update banner (in-app only, dismissible).
        val upd = updateInfo
        if (upd != null && !updateDismissed) {
            Row(
                modifier = Modifier.fillMaxWidth()
                    .background(Color(0xFF0B3A4A))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "في تحديث جديد: v${upd.version}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = Pale,
                        maxLines = 1,
                    )
                    Text(
                        updateState
                            ?: "هيتثبت فوق نسختك ويحافظ على المعايرة والإعدادات",
                        fontSize = 12.sp,
                        color = Muted,
                        maxLines = 4,
                    )
                    downloadProgress?.let { prog ->
                        if (prog.percent != null) {
                            LinearProgressIndicator(
                                progress = { prog.percent!! / 100f },
                                modifier = Modifier.fillMaxWidth()
                                    .padding(top = 6.dp),
                                color = Cyan,
                            )
                        } else {
                            LinearProgressIndicator(
                                modifier = Modifier.fillMaxWidth()
                                    .padding(top = 6.dp),
                                color = Cyan,
                            )
                        }
                    }
                }
                Button(
                    onClick = {
                        if (installPermissionNeeded) {
                            openInstallPermissionSettings()
                        } else {
                            downloadUpdate()
                        }
                    },
                    enabled = !updateBusy,
                    modifier = Modifier.height(48.dp)
                        .semantics {
                            contentDescription =
                                if (installPermissionNeeded) {
                                    "اسمح بالتثبيت"
                                } else {
                                    "نزّل التحديث وثبّته"
                                }
                        },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Teal, contentColor = Color.White,
                    ),
                    contentPadding = PaddingValues(
                        horizontal = 14.dp, vertical = 0.dp,
                    ),
                ) {
                    Text(
                        when {
                            updateBusy -> "جاري…"
                            installPermissionNeeded -> "اسمح بالتثبيت"
                            else -> "نزّل وثبّت"
                        },
                        maxLines = 1, softWrap = false, fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Chip("بعدين") { updateDismissed = true }
            }
        }
        // One-line warning strip; tap expands the full explanation.
        if (gpsBanner != null) {
            Column(
                modifier = Modifier.fillMaxWidth()
                    .background(Color(0xFF3A2E05))
                    // Expose the full banner text to accessibility:
                    // the clickable merge otherwise hides it from
                    // screen readers (and UiAutomator).
                    .clickable { bannerExpanded = !bannerExpanded }
                    .semantics { contentDescription = gpsBanner }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("⚠", color = Amber, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Text(
                        gpsBanner,
                        modifier = Modifier.weight(1f),
                        fontSize = 14.sp,
                        color = Amber,
                        fontWeight = FontWeight.Bold,
                        maxLines = if (bannerExpanded) 6 else 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        if (bannerExpanded) "▴" else "▾",
                        color = Amber, fontSize = 14.sp,
                    )
                }
                if (calibration == null && drawing != null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Chip("جرّب الربط التلقائي") {
                            val d = drawing
                            if (d != null && tryAutoBind(d)) {
                                toast("اتربطت اللوحة تلقائيًا بالحزام الأحمر؛ موقعك والقمر هيظهروا")
                            } else {
                                toast("الربط التلقائي مش متاح للوحة دي: إحداثياتها مش حزام أحمر. عاير بـ3 نقط من الأدوات")
                            }
                            DiagLog.log(context, "calibration: auto-retry bound=${calibration != null}")
                        }
                        Chip("اربط اللوحة بموقعك") {
                            showLayers = false
                            showTools = true
                        }
                    }
                }
            }
        }
        // Extrudable footprints for 3D mode, computed once per
        // drawing (capped in core), never per frame.
        val extrusions = remember(drawing?.fingerprint) {
            val d0 = drawing
            val vec = d0?.vector
            if (d0 == null || vec == null) {
                emptyList()
            } else {
                extrusionCandidates(vec.entities, d0.fitBounds)
            }
        }
        // Viewer: drawing dominates; rail + panels float over it.
        Box(
            modifier = Modifier.fillMaxWidth().weight(1f)
                .background(if (sunMode) Color(0xFFF4F7FA) else Navy)
                // Drawing/satellite/grid must never paint over the
                // header or warning banner above this box: Compose
                // drawing is not clipped to layout bounds by
                // default, and the raster bitmap carries a margin
                // beyond the viewport (v0.2.0 phone report: lines
                // and satellite imagery spilled over the top bar,
                // worst when rotated/zoomed).
                .clipToBounds(),
        ) {
            val density = LocalDensity.current
            Canvas(
                modifier = Modifier.fillMaxSize().clipToBounds()
                    // One detector for tap + one-finger pan + pinch.
                    // Two competing detectors (transform + tap) and
                    // centroid jumps when a finger is added/lifted
                    // made pan unreliable and zoom throw the drawing
                    // elsewhere (v0.1.6 report). Here: pan follows
                    // the finger exactly, pinch is anchored at the
                    // centroid (core ViewTransform, unit-tested), and
                    // a pointer-count change only resets the baseline
                    // without moving the view.
                    .pointerInput(mode, drawing, snapOn, tilt3d, headingUp) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            var prev = mapOf(down.id to down.position)
                            val downPos = down.position
                            val downTime = down.uptimeMillis
                            var moved = false
                            var multi = false
                            var twistWarned = false
                            var totalTwist = 0.0
                            var totalPan = Offset.Zero
                            var totalZoom = 1f
                            while (true) {
                                val event = awaitPointerEvent()
                                val pressed = event.changes.filter { it.pressed }
                                if (pressed.isEmpty()) {
                                    val up = event.changes
                                        .firstOrNull { it.id == down.id }
                                    // Generous tap window: a slow tap
                                    // (gloves on site, slow device)
                                    // must still pick/measure; long
                                    // press has no other meaning here.
                                    if (!multi && !moved && up != null &&
                                        up.uptimeMillis - downTime < 1000
                                    ) {
                                        onTap(up.position)
                                    }
                                    break
                                }
                                val cur = pressed.associate { it.id to it.position }
                                if (cur.keys != prev.keys) {
                                    // Finger added/lifted: reset the
                                    // baseline, move nothing.
                                    if (cur.size > 1) multi = true
                                    prev = cur
                                    continue
                                }
                                if (cur.size == 1) {
                                    val id = cur.keys.first()
                                    val delta = cur.getValue(id) - prev.getValue(id)
                                    if (!moved &&
                                        (cur.getValue(id) - downPos)
                                            .getDistance() >
                                        viewConfiguration.touchSlop
                                    ) {
                                        moved = true
                                    }
                                    if (moved && delta != Offset.Zero) {
                                        // Pan in plane coords so a
                                        // finger drag tracks the
                                        // drawing under 3D tilt too.
                                        val planeDelta =
                                            screenToPlane(cur.getValue(id)) -
                                                screenToPlane(prev.getValue(id))
                                        val v = currentView().pannedBy(
                                            planeDelta.x.toDouble(),
                                            planeDelta.y.toDouble(),
                                        )
                                        viewOx = v.ox
                                        viewOy = v.oy
                                        totalPan += delta
                                        followGps = false
                                        pressed.forEach { it.consume() }
                                    }
                                } else {
                                    multi = true
                                    moved = true
                                    val prevCentroid = centroidOf(prev.values)
                                    val curCentroid = centroidOf(cur.values)
                                    val prevSpan = spanOf(prev.values, prevCentroid)
                                    val curSpan = spanOf(cur.values, curCentroid)
                                    val zoom = if (prevSpan > 0f) {
                                        curSpan / prevSpan
                                    } else {
                                        1f
                                    }
                                    val pan = curCentroid - prevCentroid
                                    // Two-finger twist rotates the
                                    // drawing by hand (v0.4.0);
                                    // compass heading-up wins
                                    // while it is on.
                                    val pa = prev.values.toList()
                                    val ca = cur.values.toList()
                                    var twist = if (pa.size >= 2 && ca.size >= 2) {
                                        twistDeltaDeg(
                                            pa[0].x.toDouble(), pa[0].y.toDouble(),
                                            pa[1].x.toDouble(), pa[1].y.toDouble(),
                                            ca[0].x.toDouble(), ca[0].y.toDouble(),
                                            ca[1].x.toDouble(), ca[1].y.toDouble(),
                                        )
                                    } else {
                                        0.0
                                    }
                                    if (headingUp && twist != 0.0) {
                                        twist = 0.0
                                        if (!twistWarned) {
                                            twistWarned = true
                                            toast(
                                                "البوصلة شغالة وهي اللي بتدوّر اللوحة؛ " +
                                                    "اقفلها عشان تدوّر بصباعين",
                                            )
                                        }
                                    }
                                    val planePrev = screenToPlane(prevCentroid)
                                    val planePan =
                                        screenToPlane(curCentroid) - planePrev
                                    val v = currentView().transformedAt(
                                        planePrev.x.toDouble(),
                                        planePrev.y.toDouble(),
                                        planePan.x.toDouble(),
                                        planePan.y.toDouble(),
                                        zoom.toDouble(),
                                        twist,
                                    )
                                    viewScale = v.scale
                                    viewOx = v.ox
                                    viewOy = v.oy
                                    viewRot = v.rotationDeg
                                    totalTwist += twist
                                    totalPan += pan
                                    totalZoom *= zoom
                                    followGps = false
                                    pressed.forEach { it.consume() }
                                }
                                prev = cur
                            }
                            if (moved) {
                                if (!headingUp && totalTwist != 0.0) {
                                    manualRot = viewRot
                                    viewPrefs.edit()
                                        .putFloat("manualRot", viewRot.toFloat())
                                        .apply()
                                    DiagLog.log(
                                        context,
                                        "view: manual-rotate deg=" +
                                            "%.0f".format(viewRot),
                                    )
                                }
                                DiagLog.log(
                                    context,
                                    "gesture: panPx=" +
                                        totalPan.getDistance().toInt() +
                                        " zoom=" + "%.2f".format(totalZoom) +
                                        " twist=" + "%.0f".format(totalTwist),
                                )
                            }
                        }
                    },
            ) {
                canvasW = size.width
                canvasH = size.height
                // Subtle blueprint grid behind the CAD lines.
                val grid = if (sunMode) Color(0xFFD5DEE8) else Color(0xFF12314A)
                var gx = 0f
                while (gx <= size.width) {
                    drawLine(grid, Offset(gx, 0f), Offset(gx, size.height), 1f)
                    gx += 56f
                }
                var gy = 0f
                while (gy <= size.height) {
                    drawLine(grid, Offset(0f, gy), Offset(size.width, gy), 1f)
                    gy += 56f
                }
                val d = drawing ?: return@Canvas
                val vt = currentView()
                fun sp(x: Double, y: Double): Offset {
                    val q = vt.drawingToScreen(Pt(x, y))
                    return Offset(q.x.toFloat(), q.y.toFloat())
                }
                // 3D tilt: the whole plane (grid already drawn flat
                // behind, satellite, drawing, overlays, GPS) is
                // projected by one homography, so everything stays
                // aligned; taps undo the same transform.
                val tiltM = if (tilt3d) {
                    tiltHomography(
                        size.width.toDouble(), size.height.toDouble(),
                        TILT_PITCH_DEG,
                    )
                } else {
                    null
                }
                if (tiltM != null) {
                    // Sky/horizon above the tilted plane.
                    drawRect(
                        brush = Brush.verticalGradient(
                            listOf(Color(0xFF0A2A44), Navy),
                            startY = 0f,
                            endY = size.height * 0.34f,
                        ),
                        size = androidx.compose.ui.geometry.Size(
                            size.width, size.height * 0.34f,
                        ),
                    )
                    drawIntoCanvas { canvas ->
                        canvas.nativeCanvas.save()
                        val m = Matrix()
                        m.setValues(FloatArray(9) { tiltM[it].toFloat() })
                        canvas.nativeCanvas.concat(m)
                    }
                }

                // Satellite tiles under the drawing (optional, online).
                val cal = calibration
                if (satelliteOn && cal != null) {
                    drawSatellite(
                        cal, viewScale, viewOx, viewOy, viewRot,
                        size.width, size.height,
                        tileCache, satelliteAlpha,
                        onTileZoom = { z ->
                            if (z != lastSatZoom[0]) {
                                lastSatZoom[0] = z
                                DiagLog.log(context, "satellite: z=$z")
                            }
                        },
                    ) { key, z, tx, ty ->
                        fetchTile(context, key, z, tx, ty, tileCache)
                    }
                }

                val alpha = if (satelliteOn) drawingAlpha else 1f
                d.bitmap?.let { bmp ->
                    drawIntoCanvas { canvas ->
                        val matrix = Matrix()
                        val src = floatArrayOf(
                            0f, 0f, bmp.width.toFloat(), 0f, 0f, bmp.height.toFloat(),
                        )
                        val d1 = sp(0.0, bmp.height.toDouble())
                        val d2 = sp(bmp.width.toDouble(), bmp.height.toDouble())
                        val d3 = sp(0.0, 0.0)
                        val dst = floatArrayOf(
                            d1.x, d1.y, d2.x, d2.y, d3.x, d3.y,
                        )
                        matrix.setPolyToPoly(src, 0, dst, 0, 3)
                        val paint = Paint().apply { this.alpha = (alpha * 255).toInt() }
                        canvas.nativeCanvas.drawBitmap(bmp, matrix, paint)
                    }
                }
                // Vector drawing: one pre-rasterised bitmap, transformed
                // by the gesture. Entity geometry is never drawn on the
                // main thread (a very large number of entities per frame caused an ANR).
                rendered?.takeIf { it.fingerprint == d.fingerprint }?.let { r ->
                    drawIntoCanvas { canvas ->
                        // Sun mode inverts the pale-on-navy raster
                        // to dark-on-white (satellite untouched)
                        // on top of the thicker re-raster.
                        val paint = if (sunMode) {
                            Paint().apply {
                                colorFilter = android.graphics.ColorMatrixColorFilter(
                                    floatArrayOf(
                                        -1.2f, 0f, 0f, 0f, 300f,
                                        0f, -1.2f, 0f, 0f, 300f,
                                        0f, 0f, -1.2f, 0f, 300f,
                                        0f, 0f, 0f, 1f, 0f,
                                    ),
                                )
                            }
                        } else {
                            null
                        }
                        canvas.nativeCanvas.drawBitmap(
                            r.bitmap,
                            r.matrix(viewScale, viewOx, viewOy, viewRot),
                            paint,
                        )
                    }
                }

                // Stakeout guidance line GPS -> target + target
                // marker, inside the plane so tilt/rotation keep
                // it glued to the drawing.
                val stake = stakeTarget
                if (stake != null) {
                    val tp = sp(stake.x, stake.y)
                    val gp = gpsDrawingPt
                    val route = roadRoute
                    if (route != null && route.points.size >= 2) {
                        // Walking route along road lines (v0.5.0).
                        // Straight snap legs (GPS->road, road->
                        // target) are drawn dashed red, distinct
                        // from the solid on-road part (v0.5.1).
                        val path = Path()
                        route.points.forEachIndexed { idx, pt ->
                            val q = sp(pt.x, pt.y)
                            if (idx == 0) path.moveTo(q.x, q.y)
                            else path.lineTo(q.x, q.y)
                        }
                        drawPath(path, Amber, style = Stroke(width = 6f))
                        drawPath(
                            path, Color.White,
                            style = Stroke(
                                width = 2f,
                                pathEffect = androidx.compose.ui.graphics
                                    .PathEffect.dashPathEffect(
                                        floatArrayOf(18f, 14f),
                                    ),
                            ),
                        )
                        val legDash = androidx.compose.ui.graphics
                            .PathEffect.dashPathEffect(
                                floatArrayOf(10f, 12f),
                            )
                        route.startSnapPoint?.let { s ->
                            if (gp != null && route.startLegUnits > 0.5) {
                                drawLine(
                                    Color(0xFFFF453A),
                                    sp(gp.x, gp.y), sp(s.x, s.y),
                                    strokeWidth = 5f, pathEffect = legDash,
                                )
                            }
                        }
                        route.endSnapPoint?.let { s ->
                            if (route.endLegUnits > 0.5) {
                                drawLine(
                                    Color(0xFFFF453A),
                                    sp(s.x, s.y), tp,
                                    strokeWidth = 5f, pathEffect = legDash,
                                )
                            }
                        }
                    } else if (gp != null && calibration != null) {
                        val gq = sp(gp.x, gp.y)
                        drawLine(
                            Amber, gq, tp, strokeWidth = 5f,
                            pathEffect = androidx.compose.ui.graphics.PathEffect
                                .dashPathEffect(floatArrayOf(26f, 18f)),
                        )
                    }
                    drawCircle(Color(0xFFFF453A), 26f, tp, style = Stroke(5f))
                    drawCircle(Color(0xFFFF453A), 7f, tp)
                    drawLine(Color(0xFFFF453A), Offset(tp.x - 38f, tp.y), Offset(tp.x - 30f, tp.y), 5f)
                    drawLine(Color(0xFFFF453A), Offset(tp.x + 30f, tp.y), Offset(tp.x + 38f, tp.y), 5f)
                    drawLine(Color(0xFFFF453A), Offset(tp.x, tp.y - 38f), Offset(tp.x, tp.y - 30f), 5f)
                    drawLine(Color(0xFFFF453A), Offset(tp.x, tp.y + 30f), Offset(tp.x, tp.y + 38f), 5f)
                }
                // Picked element highlight (above drawing/satellite).
                val picked = pickedIndex?.let { idx ->
                    d.vector?.entities?.getOrNull(idx)
                        ?.takeIf { idx !in hiddenEntities }
                }
                if (picked != null && picked.points.isNotEmpty()) {
                    if (picked.type == "text" || picked.type == "point") {
                        val c = sp(picked.points[0].x, picked.points[0].y)
                        drawCircle(Amber, 22f, c, style = Stroke(width = 4f))
                        drawCircle(Amber, 5f, c)
                    } else {
                        val path = Path()
                        picked.points.forEachIndexed { idx, pt ->
                            val q = sp(pt.x, pt.y)
                            if (idx == 0) path.moveTo(q.x, q.y)
                            else path.lineTo(q.x, q.y)
                        }
                        if (picked.closed) path.close()
                        drawPath(path, Amber, style = Stroke(width = 5f))
                    }
                }
                // Measure polyline
                if (measurePts.size >= 2) {
                    val path = Path()
                    measurePts.forEachIndexed { idx, p ->
                        val q = sp(p.x, p.y)
                        if (idx == 0) path.moveTo(q.x, q.y)
                        else path.lineTo(q.x, q.y)
                    }
                    if (mode == Mode.AREA && measurePts.size >= 3) path.close()
                    drawPath(path, Amber, style = Stroke(width = 2.5f))
                }
                measurePts.forEach {
                    drawCircle(Amber, 5f, sp(it.x, it.y))
                }
                extracted.forEach {
                    drawCircle(Color(0xFF34C759), 5f, sp(it.drawing.x, it.drawing.y))
                }
                calDrawing.filterNotNull().forEach {
                    drawCircle(Color(0xFFBF5AF2), 7f, sp(it.x, it.y))
                }
                inspectPt?.let {
                    drawCircle(Color(0xFF32ADE6), 6f, sp(it.x, it.y))
                }
                // GPS point + accuracy circle
                calDrawing.forEachIndexed { i, pt ->
                    if (pt != null) {
                        val q = sp(pt.x, pt.y)
                        drawCircle(Color(0xFFFF9500), 11f, q)
                        drawContext.canvas.nativeCanvas.drawText(
                            "${i + 1}", q.x - 4f, q.y + 5f,
                            android.graphics.Paint().apply {
                                color = android.graphics.Color.BLACK
                                textSize = 26f
                                isFakeBoldText = true
                            },
                        )
                    }
                }
                val gps = gpsDrawingPt
                val loc = location
                if (gps != null && loc != null && calibration != null) {
                    val radiusM = if (loc.hasAccuracy()) loc.accuracy.toDouble() else 10.0
                    val radiusPx = (radiusM / calibration!!.scale() * viewScale).toFloat()
                    val centre = sp(gps.x, gps.y)
                    val stale = (locationAgeSec() ?: 0) > 15
                    val marker = if (stale) Color.Gray else GpsBlue
                    val vis = gpsVisibility(
                        gps, d.fitBounds, currentView(),
                        size.width.toDouble(), size.height.toDouble(),
                    )
                    if (vis is GpsVisibility.OnScreen) {
                        val ring = radiusPx.coerceAtLeast(26f)
                        drawCircle(Color(0x3322D3EE), ring, centre)
                        drawCircle(Cyan, ring, centre, style = Stroke(2.5f))
                        // Crosshair ticks through the accuracy circle.
                        val tick = ring + 14f
                        drawLine(Cyan, Offset(centre.x - tick, centre.y), Offset(centre.x - 14f, centre.y), 2.5f)
                        drawLine(Cyan, Offset(centre.x + 14f, centre.y), Offset(centre.x + tick, centre.y), 2.5f)
                        drawLine(Cyan, Offset(centre.x, centre.y - tick), Offset(centre.x, centre.y - 14f), 2.5f)
                        drawLine(Cyan, Offset(centre.x, centre.y + 14f), Offset(centre.x, centre.y + tick), 2.5f)
                        // Heading cone (car-navigation style) when
                        // the compass has a live heading.
                        headingDeg?.let { hd ->
                            val coneR = ring + 52f
                            drawArc(
                                color = Color(0x4422D3EE),
                                startAngle = (hd + viewRot - 90.0 - 24.0).toFloat(),
                                sweepAngle = 48f,
                                useCenter = true,
                                topLeft = Offset(centre.x - coneR, centre.y - coneR),
                                size = androidx.compose.ui.geometry.Size(
                                    coneR * 2, coneR * 2,
                                ),
                            )
                        }
                        drawCircle(marker, 12f, centre)
                        drawCircle(Color.White, 12f, centre, style = Stroke(3f))
                        drawCircle(Color.White, 4f, centre)
                    } else {
                        // Dot is off-screen or outside the drawing:
                        // never leave the user hunting for it. Draw a
                        // marker pinned to the screen edge with an
                        // arrow toward the real position; the banner
                        // explains and «حدّد مكاني» centres on it.
                        val (edgeX, edgeY) = when (vis) {
                            is GpsVisibility.OffScreen -> vis.edgeX to vis.edgeY
                            is GpsVisibility.OutsideDrawing -> vis.edgeX to vis.edgeY
                            GpsVisibility.OnScreen -> 0.0 to 0.0
                        }
                        val edge = Offset(edgeX.toFloat(), edgeY.toFloat())
                        val dir = centre - edge
                        val len = dir.getDistance().coerceAtLeast(1f)
                        val unit = Offset(dir.x / len, dir.y / len)
                        val tip = edge + unit * 30f
                        val perp = Offset(-unit.y, unit.x)
                        drawCircle(marker, 16f, edge)
                        drawCircle(Color.White, 16f, edge, style = Stroke(3f))
                        drawCircle(Color.White, 5f, edge)
                        val arrow = Path().apply {
                            moveTo(tip.x, tip.y)
                            lineTo(
                                (edge + perp * 12f).x,
                                (edge + perp * 12f).y,
                            )
                            lineTo(
                                (edge - perp * 12f).x,
                                (edge - perp * 12f).y,
                            )
                            close()
                        }
                        drawPath(arrow, Cyan)
                    }
                }
                if (tiltM != null) {
                    drawIntoCanvas { canvas ->
                        canvas.nativeCanvas.restore()
                    }
                    // Extruded closed footprints (plots/buildings)
                    // as simple blocks. Height is ASSUMED from
                    // footprint size — the sheet has no real
                    // heights and the UI says so. Bounded: cached
                    // candidates, viewport-culled, per-frame cap,
                    // far-to-near so nearer blocks overlap right.
                    val vec = d.vector
                    if (extrude3d && vec != null) {
                        // planExtrusions (core, unit-tested) owns
                        // zoom behaviour: proportional height with
                        // a relative cap, nested/duplicate
                        // suppression, screen-sized shapes flat,
                        // far-to-near paint order (v0.4.1: blocks
                        // broke into each other on zoom-in).
                        val screens = ArrayList<ExtrusionScreen>()
                        for (ex in extrusions) {
                            if (ex.entityIndex in hiddenEntities) continue
                            val e = vec.entities[ex.entityIndex]
                            if (layerVisible[e.layer] == false) continue
                            val base = e.points.map { pt ->
                                val plane = sp(pt.x, pt.y)
                                applyHomography(
                                    tiltM,
                                    plane.x.toDouble(), plane.y.toDouble(),
                                )
                            }
                            screens.add(
                                ExtrusionScreen(
                                    ex.entityIndex, base, ex.heightUnits,
                                ),
                            )
                        }
                        val blocks = planExtrusions(
                            screens, viewScale,
                            size.width.toDouble(), size.height.toDouble(),
                        )
                        for (b in blocks) {
                            val base = b.base.map {
                                Offset(it.x.toFloat(), it.y.toFloat())
                            }
                            val top = base.map {
                                Offset(it.x, it.y - b.heightPx.toFloat())
                            }
                            val cy = base.map { it.y }.average().toFloat()
                            for (i in base.indices) {
                                val j = (i + 1) % base.size
                                // Front faces only: back walls
                                // painted over the roof were half
                                // the zoomed-in mess.
                                if ((base[i].y + base[j].y) / 2f < cy) {
                                    continue
                                }
                                val side = Path().apply {
                                    moveTo(base[i].x, base[i].y)
                                    lineTo(base[j].x, base[j].y)
                                    lineTo(top[j].x, top[j].y)
                                    lineTo(top[i].x, top[i].y)
                                    close()
                                }
                                drawPath(side, Color(0xD90B3049))
                            }
                            val roof = Path().apply {
                                top.forEachIndexed { i, o ->
                                    if (i == 0) moveTo(o.x, o.y)
                                    else lineTo(o.x, o.y)
                                }
                                close()
                            }
                            drawPath(roof, Color(0xE6145A72))
                            drawPath(
                                roof, Color(0xCC22D3EE),
                                style = Stroke(width = 1.5f),
                            )
                        }
                    }
                    // Horizon fade so the far plane melts into sky.
                    drawRect(
                        brush = Brush.verticalGradient(
                            listOf(Color(0xE607131F), Color.Transparent),
                            startY = 0f,
                            endY = size.height * 0.30f,
                        ),
                        size = androidx.compose.ui.geometry.Size(
                            size.width, size.height * 0.30f,
                        ),
                    )
                }
                if (satelliteOn) {
                    drawIntoCanvas { canvas ->
                        val paint = Paint().apply {
                            color = android.graphics.Color.WHITE
                            textSize = 28f
                            setShadowLayer(4f, 0f, 0f, android.graphics.Color.BLACK)
                        }
                        canvas.nativeCanvas.drawText(
                            "Powered by Esri", 12f, size.height - 12f, paint,
                        )
                    }
                }
                @Suppress("UNUSED_EXPRESSION")
                density
            }
            // Status: one slim expandable line, never eating the drawing.
            Column(
                modifier = Modifier.align(Alignment.TopStart)
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 86.dp, top = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth()
                        .background(NavyPanel, RoundedCornerShape(12.dp))
                        .border(1.dp, Color(0xFF1E4A66), RoundedCornerShape(12.dp))
                        .clickable { statusExpanded = !statusExpanded }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (busy) {
                        CircularProgressIndicator(
                            modifier = Modifier.height(18.dp).width(18.dp),
                            color = Cyan,
                        )
                    }
                    Text(
                        status,
                        modifier = Modifier.weight(1f),
                        fontSize = 13.sp,
                        color = Pale,
                        maxLines = if (statusExpanded || showDiagShare) 5 else 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (busy && pendingDwg != null) {
                        Chip("إلغاء التحويل") {
                            pendingDwg = null
                            busy = false
                            status = "اتلغى تحويل DWG."
                        }
                    }
                }
                if (showDiagShare) {
                    Row(
                        modifier = Modifier.fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Chip("شارك سجل التشخيص") { shareDiag() }
                        Chip("انسخ السجل") { copyDiag() }
                        Chip("احفظ السجل كملف") {
                            saveDiagLauncher.launch("site-drawing-gps-diagnostics.txt")
                        }
                    }
                }
            }
            // Side tool rail (end side: left in RTL, as in mockup B).
            Column(
                modifier = Modifier.align(Alignment.CenterEnd)
                    .padding(end = 8.dp)
                    .fillMaxHeight(0.96f)
                    .verticalScroll(rememberScrollState())
                    .background(NavyPanel, RoundedCornerShape(16.dp))
                    .border(1.dp, Color(0xFF1E4A66), RoundedCornerShape(16.dp))
                    .padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                RailItem("target", "مكاني", "حدّد مكاني", selected = tracking) {
                    when {
                        // Second tap while following: stop for real
                        // (updates removed, resume won't restart).
                        tracking && followGps -> {
                            stopTracking(userInitiated = true)
                            toast("اتقفل التتبع وGPS؛ دوس «مكاني» تاني للتشغيل")
                        }
                        tracking -> {
                            followGps = true
                            centerOnGps(explicit = true)
                        }
                        else -> {
                            followGps = true
                            when {
                                gpsDrawingPt != null -> centerOnGps(explicit = true)
                                calibration == null && drawing != null ->
                                    toast("اللوحة مش مربوطة بالموقع لسه؛ دوس «اربط اللوحة بموقعك» في التنبيه فوق")
                                location != null && drawing == null ->
                                    toast("افتح لوحة الأول عشان موقعك يظهر عليها")
                            }
                            if (hasFine() || hasCoarse()) {
                                startTracking()
                            } else {
                                permissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION,
                                    ),
                                )
                            }
                        }
                    }
                }
                RailItem(
                    "satellite", "قمر",
                    if (satelliteOn) "قمر صناعي ✓" else "قمر صناعي",
                    selected = satelliteOn,
                ) {
                    satelliteOn = !satelliteOn
                    DiagLog.log(context, "satellite: on=$satelliteOn")
                    if (satelliteOn) {
                        toast(
                            if (calibration == null) {
                                "القمر الصناعي شغال، بس هيظهر تحت اللوحة " +
                                    "بعد ربطها بالموقع. بيحتاج إنترنت وبيكشف " +
                                    "موقعًا تقريبيًا لمزوّد البلاطات"
                            } else {
                                "القمر الصناعي شغال تحت اللوحة (يحتاج إنترنت)"
                            },
                        )
                    }
                }
                RailItem("layers", "طبقات", "الطبقات", selected = showLayers) {
                    showLayers = !showLayers
                    if (showLayers) showTools = false
                }
                RailItem(
                    "pick", "تحديد", "تحديد عنصر",
                    selected = mode == Mode.PICK,
                ) {
                    if (mode == Mode.PICK) {
                        mode = Mode.INSPECT
                        pickedIndex = null
                        toast("اتقفل وضع تحديد عنصر")
                    } else {
                        mode = Mode.PICK
                        measurePts.clear()
                        toast("وضع تحديد عنصر: دوس على أي خط أو مربع أو نص في اللوحة")
                    }
                }
                RailItem(
                    "ruler", "قياس", "قياس",
                    selected = mode == Mode.DISTANCE || mode == Mode.AREA,
                ) {
                    // Tap again turns measure OFF (v0.2.0 report:
                    // it cycled distance/area forever). Distance
                    // vs area lives in Tools touch modes.
                    if (mode == Mode.DISTANCE || mode == Mode.AREA) {
                        mode = Mode.INSPECT
                        measurePts.clear()
                        toast("اتقفل وضع القياس")
                    } else {
                        mode = Mode.DISTANCE
                        toast("وضع قياس مسافة: دوس على اللوحة لإضافة نقط، ودوس «قياس» تاني للقفل")
                    }
                }
                RailItem(
                    "compass", "بوصلة",
                    if (headingUp) "بوصلة ✓" else "بوصلة",
                    selected = headingUp,
                ) {
                    if (headingUp) {
                        headingUp = false
                        val v = currentView().withRotation(
                            manualRot,
                            canvasW.toDouble() / 2, canvasH.toDouble() / 2,
                        )
                        viewOx = v.ox
                        viewOy = v.oy
                        viewRot = manualRot
                        toast(
                            if (manualRot == 0.0) {
                                "رجعت اللوحة ثابتة على الشمال"
                            } else {
                                "اتقفلت البوصلة؛ التدوير اليدوي بتاعك رجع، " +
                                    "ودوّر بصباعين أو دوس علامة الشمال للتصفير"
                            },
                        )
                    } else {
                        headingUp = true
                        toast(
                            "وضع البوصلة: اللوحة هتلف مع اتجاهك. " +
                                "قرب الحديد والتسليح البوصلة بتغلط، " +
                                "عايرها بحركة شكل 8",
                        )
                    }
                }
                RailItem(
                    "3d", "3D",
                    if (tilt3d) "وضع ثلاثي الأبعاد ✓" else "وضع ثلاثي الأبعاد",
                    selected = tilt3d,
                ) {
                    tilt3d = !tilt3d
                    DiagLog.log(context, "3d: on=$tilt3d")
                    toast(
                        if (tilt3d) {
                            "وضع 3D: اللوحة والقمر بميل منظوري زي شاشات " +
                                "العربيات، والأشكال المغلقة بقت مجسمات " +
                                "بارتفاع تقريبي (اللوحة مفيهاش ارتفاعات " +
                                "حقيقية). التحديد والقياس شغالين، " +
                                "والتدوير بصباعين أو البوصلة شغال"
                        } else {
                            "اتقفل وضع 3D ورجعت اللوحة مسطحة"
                        },
                    )
                }
                RailItem(
                    "search", "بحث", "بحث في اللوحة",
                    selected = showSearch,
                ) {
                    showSearch = !showSearch
                    if (showSearch) {
                        showLayers = false
                        showTools = false
                    }
                }
                RailItem(
                    "sun", "شمس",
                    if (sunMode) "وضع الشمس ✓" else "وضع الشمس",
                    selected = sunMode,
                ) {
                    sunMode = !sunMode
                    viewPrefs.edit().putBoolean("sunMode", sunMode).apply()
                    DiagLog.log(context, "sun: on=$sunMode")
                    toast(
                        if (sunMode) {
                            "وضع الشمس: خلفية فاتحة وخطوط أتقل وأوضح في الشمس"
                        } else {
                            "اتقفل وضع الشمس"
                        },
                    )
                }
                RailItem("fit", "ملاءمة", "ملاءمة الشاشة", selected = false) {
                    drawing?.let { fitView(it, userAction = true) }
                }
                RailItem("tools", "أدوات", "الأدوات", selected = showTools) {
                    showTools = !showTools
                    if (showTools) showLayers = false
                }
            }
            // North indicator: shows current rotation in compass
            // mode; tap returns to north-up.
            if (headingUp || viewRot != 0.0) {
                Column(
                    modifier = Modifier.align(Alignment.BottomEnd)
                        .padding(end = 88.dp, bottom = 10.dp)
                        .background(NavyPanel, RoundedCornerShape(28.dp))
                        .border(1.dp, Cyan, RoundedCornerShape(28.dp))
                        .clickable {
                            headingUp = false
                            manualRot = 0.0
                            viewPrefs.edit().putFloat("manualRot", 0f).apply()
                            val v = currentView().withRotation(
                                0.0,
                                canvasW.toDouble() / 2,
                                canvasH.toDouble() / 2,
                            )
                            viewOx = v.ox
                            viewOy = v.oy
                            viewRot = 0.0
                            toast("رجعت اللوحة ثابتة على الشمال")
                        }
                        .semantics {
                            contentDescription = "الشمال — دوس للرجوع لوضع الشمال"
                        }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        "⬆",
                        color = Color(0xFFFF453A),
                        fontSize = 20.sp,
                        modifier = Modifier.rotate(viewRot.toFloat()),
                    )
                    Text(
                        "ش " + "%.0f".format(kotlin.math.abs(viewRot)) + "°",
                        color = Pale, fontSize = 12.sp, maxLines = 1,
                    )
                }
            }
            if (tilt3d) {
                Row(
                    modifier = Modifier.align(Alignment.BottomStart)
                        .padding(start = 10.dp, bottom = 64.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Chip(
                        if (extrude3d) "المجسمات: شغالة" else "المجسمات: مقفولة",
                    ) {
                        extrude3d = !extrude3d
                        DiagLog.log(context, "3d: extrude=$extrude3d")
                    }
                }
            }
            // Search panel: plot number / text / layer.
            if (showSearch) {
                val vec = drawing?.vector
                // Scope: plot-number layer only, chosen layers,
                // or all. Exact defaults on for pure numbers so
                // "30" stops matching 300/130 (v0.5.0 report).
                val scopeLayers: Set<String>? = when {
                    searchScopePlotOnly && plotLayer != null ->
                        setOf(plotLayer!!)
                    searchLayers.isNotEmpty() -> searchLayers.toSet()
                    else -> null
                }
                val exactSearch = searchExactOverride
                    ?: isPureNumberQuery(searchQuery)
                val results = if (vec == null) {
                    emptyList()
                } else {
                    searchEntities(
                        vec.entities, searchQuery,
                        layers = scopeLayers,
                        exact = exactSearch,
                        displayNames = layerDisplayNames,
                    )
                }
                Column(
                    modifier = Modifier.align(Alignment.TopCenter)
                        .padding(start = 10.dp, end = 86.dp, top = 64.dp)
                        .fillMaxWidth()
                        .background(NavyPanelSolid, RoundedCornerShape(16.dp))
                        .border(1.dp, Cyan, RoundedCornerShape(16.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        "بحث في اللوحة برقم قطعة أو نص أو طبقة",
                        fontWeight = FontWeight.Bold, fontSize = 15.sp,
                    )
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        label = { Text("رقم القطعة أو النص") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                            .semantics {
                                contentDescription = "خانة البحث في اللوحة"
                            },
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Chip(
                            "كل الطبقات",
                            selected = scopeLayers == null,
                        ) {
                            searchScopePlotOnly = false
                            searchLayers.clear()
                            markDirty()
                        }
                        if (plotLayer != null) {
                            Chip(
                                "طبقة ${layerLabel(plotLayer!!)} بس",
                                selected = searchScopePlotOnly,
                            ) {
                                searchScopePlotOnly = !searchScopePlotOnly
                                markDirty()
                            }
                        }
                        Chip(
                            "اختر طبقات البحث" +
                                if (searchLayers.isNotEmpty()) {
                                    " (${searchLayers.size})"
                                } else {
                                    ""
                                },
                            selected = showSearchLayers,
                        ) { showSearchLayers = !showSearchLayers }
                        Chip(
                            "مطابقة تامة",
                            selected = exactSearch,
                        ) {
                            searchExactOverride = !exactSearch
                        }
                    }
                    if (plotLayer == null) {
                        Text(
                            "علّم طبقة أرقام القطع/المباني من «طبقات» " +
                                "(زر «رقم قطعة/مبنى») عشان البحث يقتصر عليها.",
                            fontSize = 12.sp, color = Muted,
                        )
                    }
                    if (showSearchLayers && vec != null) {
                        val textLayerNames = remember(vec) {
                            vec.entities
                                .filter { it.text != null }
                                .map { it.layer }.toSet()
                        }
                        val textLayers = vec.layers
                            .filter { it.name in textLayerNames }
                        Column(
                            modifier = Modifier.heightIn(max = 180.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            textLayers.forEach { layer ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Checkbox(
                                        checked = layer.name in searchLayers,
                                        onCheckedChange = { checked ->
                                            if (checked) {
                                                searchLayers.add(layer.name)
                                                searchScopePlotOnly = false
                                            } else {
                                                searchLayers.remove(layer.name)
                                            }
                                            markDirty()
                                        },
                                    )
                                    Text(
                                        layerLabel(layer.name),
                                        fontSize = 13.sp, maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                    when {
                        vec == null -> Text(
                            "افتح لوحة DWG/DXF الأول عشان تبحث فيها",
                            fontSize = 13.sp, color = Amber,
                        )
                        searchQuery.isBlank() -> Text(
                            "اكتب رقم القطعة زي ما هو مكتوب في اللوحة",
                            fontSize = 13.sp, color = Muted,
                        )
                        results.isEmpty() -> Text(
                            "مفيش نتيجة مطابقة في نطاق البحث الحالي؛ جرّب تقفل «مطابقة تامة» أو توسّع الطبقات",
                            fontSize = 13.sp, color = Amber,
                        )
                        else -> Column(
                            modifier = Modifier.heightIn(max = 300.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            results.forEach { idx ->
                                val e = vec.entities[idx]
                                Row(
                                    modifier = Modifier.fillMaxWidth()
                                        .background(
                                            NavyPanel,
                                            RoundedCornerShape(10.dp),
                                        )
                                        .clickable {
                                            pickedIndex = idx
                                            showSearch = false
                                            val cx = e.points
                                                .map { it.x }.average()
                                            val cy = e.points
                                                .map { it.y }.average()
                                            val v = currentView().centeredOn(
                                                Pt(cx, cy),
                                                canvasW.toDouble(),
                                                canvasH.toDouble(),
                                            )
                                            viewOx = v.ox
                                            viewOy = v.oy
                                            followGps = false
                                            DiagLog.log(
                                                context, "search: hit",
                                            )
                                        }
                                        .padding(
                                            horizontal = 12.dp,
                                            vertical = 10.dp,
                                        ),
                                ) {
                                    Text(
                                        (e.text?.takeIf { it.isNotBlank() }
                                            ?: entityTypeArabic(e)) +
                                            " — طبقة ${layerLabel(e.layer)}",
                                        fontSize = 14.sp, color = Pale,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Chip("إغلاق البحث") { showSearch = false }
                    }
                }
            }
            // Stakeout guidance pill: distance/bearing/deviation.
            val stakeNow = stakeTarget
            if (stakeNow != null) {
                val gp = gpsDrawingPt
                val guideText = when {
                    gp == null || calibration == null ->
                        "🎯 الهدف: $stakeLabel — شغّل «مكاني» عشان التوجيه يبدأ"
                    else -> {
                        val g = stakeoutGuidance(
                            gp, stakeNow, headingDeg,
                            calibration!!.scale(),
                        )
                        val distM = g.distanceUnits * calibration!!.scale()
                        val distText = if (distM >= 1000) {
                            "%.2f كم".format(distM / 1000)
                        } else {
                            "%.1f م".format(distM)
                        }
                        val rel = g.relativeDeg
                        val dev = g.deviationUnits
                        val devText = if (rel == null || dev == null) {
                            "شغّل البوصلة لمعرفة يمين/شمال"
                        } else {
                            val side = when {
                                kotlin.math.abs(rel) <= 10 -> "قدامك على طول"
                                rel > 0 -> "يمينك %.0f°".format(rel)
                                else -> "شمالك %.0f°".format(-rel)
                            }
                            val devM = kotlin.math.abs(dev) *
                                calibration!!.scale()
                            "$side • انحراف %.1f م".format(devM)
                        }
                        val route = roadRoute
                        if (route != null) {
                            val routeM = route.lengthUnits *
                                calibration!!.scale()
                            val routeText = if (routeM >= 1000) {
                                "%.2f كم".format(routeM / 1000)
                            } else {
                                "%.0f م".format(routeM)
                            }
                            val turnText = route.nextTurnDistanceUnits
                                ?.let { td ->
                                    val side = when (route.nextTurnDirection) {
                                        1 -> "يمين"
                                        -1 -> "شمال"
                                        else -> "على طول"
                                    }
                                    " • بعد %.0f م $side"
                                        .format(td * calibration!!.scale())
                                } ?: ""
                            // Honest legs (v0.5.1): never label
                            // the whole route on-road when part
                            // is a straight cut to/from the road.
                            val scaleNow = calibration!!.scale()
                            val startLegM = route.startLegUnits * scaleNow
                            val endLegM = route.endLegUnits * scaleNow
                            val legText = buildString {
                                if (startLegM > 2.0) {
                                    append(
                                        " • جزء مستقيم حتى الطريق %.0f م"
                                            .format(startLegM),
                                    )
                                }
                                if (endLegM > 2.0) {
                                    append(
                                        " • وجزء مستقيم بعد الطريق %.0f م"
                                            .format(endLegM),
                                    )
                                }
                            }
                            val roadM = route.roadLengthUnits * scaleNow
                            val headText = if (legText.isEmpty()) {
                                "🎯 $stakeLabel: على الطريق باقي $routeText"
                            } else {
                                "🎯 $stakeLabel: باقي $routeText " +
                                    "(منها على الطريق %.0f م)".format(roadM)
                            }
                            headText + legText + turnText +
                                (roadRouteNote?.let { " • $it" } ?: "")
                        } else {
                            "🎯 $stakeLabel: باقي $distText • اتجاه " +
                                "%.0f° • $devText".format(g.bearingDeg) +
                                (roadRouteNote?.let { " • $it" } ?: "")
                        }
                    }
                }
                Row(
                    modifier = Modifier.align(Alignment.BottomCenter)
                        .padding(start = 10.dp, end = 86.dp, bottom = 108.dp)
                        .background(NavyPanelSolid, RoundedCornerShape(14.dp))
                        .border(1.dp, Amber, RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        guideText, modifier = Modifier.weight(1f),
                        fontSize = 13.sp, color = Pale, maxLines = 3,
                    )
                    Chip("إلغاء الهدف") {
                        stakeTarget = null
                        stakeAlerted = false
                        DiagLog.log(context, "stakeout: cancelled")
                    }
                }
            }
            // Current mode / measure readout pill.
            if (drawing != null) {
                val mpuNow = metresPerDrawingUnit()
                val pillText = buildString {
                    append("الوضع: ${mode.label}")
                    if (measurePts.size >= 2) {
                        val lenUnits = Measure.polylineLength(
                            measurePts, mode == Mode.AREA,
                        )
                        append(
                            if (mpuNow != null) {
                                " • ${"%.2f".format(lenUnits * mpuNow)} م"
                            } else {
                                " • ${"%.2f".format(lenUnits)} وحدة"
                            },
                        )
                        if (mode == Mode.AREA && measurePts.size >= 3 && mpuNow != null) {
                            append(
                                " • ${"%.1f".format(Measure.polygonArea(measurePts) * mpuNow * mpuNow)} م²",
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.align(Alignment.BottomStart)
                        .padding(start = 10.dp, bottom = 10.dp)
                        .background(NavyPanel, RoundedCornerShape(20.dp))
                        .border(1.dp, Color(0xFF1E4A66), RoundedCornerShape(20.dp))
                        .clickable {
                            showLayers = false
                            showTools = true
                        }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(pillText, fontSize = 13.sp, maxLines = 1, softWrap = false)
                }
            }
            // Picked element card: layer/type + hide actions.
            val pickedEntity = pickedIndex?.let { idx ->
                drawing?.vector?.entities?.getOrNull(idx)
            }
            if (pickedEntity != null && pickedIndex != null) {
                val idx = pickedIndex!!
                val isHidden = idx in hiddenEntities
                val layerShown = layerVisible[pickedEntity.layer] != false
                Column(
                    modifier = Modifier.align(Alignment.BottomCenter)
                        .padding(start = 10.dp, end = 86.dp, bottom = 64.dp)
                        .fillMaxWidth()
                        .background(NavyPanelSolid, RoundedCornerShape(16.dp))
                        .border(1.dp, Amber, RoundedCornerShape(16.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        "العنصر المحدد: ${entityTypeArabic(pickedEntity)}",
                        fontWeight = FontWeight.Bold, fontSize = 16.sp,
                    )
                    Text(
                        "الطبقة (Layer): ${layerLabel(pickedEntity.layer)} — " +
                            if (layerShown) "ظاهرة" else "مخفية",
                        fontSize = 14.sp, color = Pale,
                    )
                    if (pickedEntity.type == "text" &&
                        !pickedEntity.text.isNullOrBlank()
                    ) {
                        Text(
                            "النص: ${pickedEntity.text}",
                            fontSize = 14.sp, color = Muted, maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (isHidden) {
                        Text(
                            "العنصر ده محذوف من العرض دلوقتي.",
                            fontSize = 13.sp, color = Amber,
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Chip(
                            if (layerShown) "إخفاء الطبقة" else "إظهار الطبقة",
                        ) {
                            layerVisible[pickedEntity.layer] = !layerShown
                            toast(
                                if (layerShown) {
                                    "اتخفت طبقة ${pickedEntity.layer}؛ ترجعها من «طبقات»"
                                } else {
                                    "ظهرت طبقة ${pickedEntity.layer}"
                                },
                            )
                            DiagLog.log(
                                context,
                                "pick: layer visible=${!layerShown}",
                            )
                        }
                        if (isHidden) {
                            Chip("استرجاع العنصر") {
                                hiddenEntities.remove(idx)
                                markDirty()
                                toast("رجع العنصر للعرض")
                                DiagLog.log(context, "pick: restore-one")
                            }
                        } else {
                            Chip("حذف العنصر من العرض") {
                                hiddenEntities.add(idx)
                                markDirty()
                                toast("اتحذف العنصر من العرض؛ ملفك الأصلي ما اتعدلش")
                                DiagLog.log(context, "pick: hide-element")
                            }
                        }
                        if (hiddenEntities.isNotEmpty()) {
                            Chip("إظهار الكل (${hiddenEntities.size})") {
                                hiddenEntities.clear()
                                markDirty()
                                toast("رجعت كل العناصر المحذوفة من العرض")
                                DiagLog.log(context, "pick: restore-all")
                            }
                        }
                        Chip("وديني ليها") {
                            val cx = pickedEntity.points.map { it.x }.average()
                            val cy = pickedEntity.points.map { it.y }.average()
                            stakeTarget = Pt(cx, cy)
                            stakeLabel = pickedEntity.text
                                ?.takeIf { it.isNotBlank() }
                                ?: entityTypeArabic(pickedEntity)
                            stakeAlerted = false
                            pickedIndex = null
                            DiagLog.log(context, "stakeout: target set")
                            toast(
                                "هدف التوجيه اتحدد: امشِ على مسار الطريق الأصفر، " +
                                    "والمسافة والاتجاه تحت. دقة GPS 3–10م، " +
                                    "مش توقيع مساحي",
                            )
                        }
                        Chip("إغلاق") { pickedIndex = null }
                    }
                    Text(
                        "الحذف من العرض بس ومحفوظ للوحة دي؛ " +
                            "ملفك الأصلي ما بيتعدلش أبدًا.",
                        fontSize = 12.sp, color = Muted,
                    )
                }
            }
            // Progress only for the first raster of a drawing:
            // background re-rasters keep the old bitmap visible and
            // must not flicker a message over it (compass report).
            if (rendering && drawing?.vector != null &&
                rendered?.fingerprint != drawing?.fingerprint
            ) {
                Row(
                    modifier = Modifier.align(Alignment.BottomCenter)
                        .padding(bottom = 56.dp)
                        .background(NavyPanel, RoundedCornerShape(20.dp))
                        .border(1.dp, Cyan, RoundedCornerShape(20.dp))
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.height(18.dp).width(18.dp), color = Cyan,
                    )
                    Text("جاري رسم اللوحة…", fontSize = 14.sp)
                }
            }
            if (drawing == null) {
                Column(
                    modifier = Modifier.align(Alignment.Center)
                        .padding(start = 24.dp, end = 96.dp)
                        .background(NavyPanel, RoundedCornerShape(20.dp))
                        .border(1.dp, Color(0xFF2B5878), RoundedCornerShape(20.dp))
                        .padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text("لا لوحة مفتوحة بعد", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Text(
                        "افتح لوحة DWG أو DXF أو PDF أو صورة من ملفات الجهاز. " +
                            "اللوحة تُعالج على جهازك ولا تُرفع لأي مكان.",
                        color = Muted,
                        fontSize = 14.sp,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    )
                    Button(
                        onClick = { openLauncher.launch(arrayOf("*/*")) },
                        enabled = !busy,
                        modifier = Modifier.height(52.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Teal, contentColor = Color.White,
                        ),
                        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 0.dp),
                    ) {
                        Text(
                            "افتح لوحة", maxLines = 1, softWrap = false,
                            fontSize = 16.sp, fontWeight = FontWeight.Bold,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Chip("عينة", enabled = !busy) { guardUnsaved { openSample() } }
                        if (lastDrawingUri != null) {
                            Chip("آخر لوحة", enabled = !busy) {
                                guardUnsaved { openUri(Uri.parse(lastDrawingUri)) }
                            }
                        }
                    }
                }
            }
            // Sliding layers panel.
            androidx.compose.animation.AnimatedVisibility(
                visible = showLayers,
                modifier = Modifier.align(Alignment.TopStart).fillMaxHeight(),
                enter = androidx.compose.animation.slideInHorizontally { panelSlide * it } +
                    androidx.compose.animation.fadeIn(),
                exit = androidx.compose.animation.slideOutHorizontally { panelSlide * it } +
                    androidx.compose.animation.fadeOut(),
            ) {
                Column(
                    modifier = Modifier.fillMaxHeight()
                        .fillMaxWidth(0.82f).widthIn(max = 340.dp)
                        .background(NavyPanelSolid)
                        .border(1.dp, Color(0xFF1E4A66))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "الطبقات", fontWeight = FontWeight.Bold,
                            fontSize = 20.sp, modifier = Modifier.weight(1f),
                        )
                        Chip("إغلاق") { showLayers = false }
                    }
                    val vector = drawing?.vector
                    if (vector == null) {
                        Text("لا طبقات (صورة/PDF أو لا لوحة).", color = Muted)
                    } else {
                        OutlinedTextField(
                            value = layerSearch,
                            onValueChange = { layerSearch = it; layerLimit = 200 },
                            label = { Text("ابحث عن طبقة") },
                            modifier = Modifier.fillMaxWidth()
                                .semantics {
                                    contentDescription = "خانة بحث الطبقات"
                                },
                            singleLine = true,
                        )
                        Text(
                            "سمِّ أي طبقة باسم مفهوم، وعلّم طبقة أرقام " +
                                "القطع/المباني وطبقات الطرق للتوجيه. " +
                                "الأسماء للعرض بس؛ ملفك الأصلي ما بيتعدلش.",
                            fontSize = 12.sp, color = Muted,
                        )
                        if (roadLayers.isEmpty()) {
                            val suggested = remember(vector) {
                                suggestRoadLayers(vector.entities)
                            }
                            if (suggested.isNotEmpty()) {
                                Text(
                                    "طبقات مرشحة للطرق (دوس عليها لتعليمها):",
                                    fontSize = 12.sp, color = Muted,
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    suggested.forEach { name ->
                                        Chip(layerLabel(name)) {
                                            roadLayers.add(name)
                                            roadGraphCache.key = null
                                            markDirty()
                                        }
                                    }
                                }
                            }
                        }
                        if (stateDirty) {
                            Chip("حفظ التغييرات", selected = true) {
                                if (saveState()) {
                                    toast("اتحفظت تغييرات اللوحة")
                                    DiagLog.log(context, "state: saved-manual")
                                } else {
                                    toast("تعذر حفظ تغييرات اللوحة؛ لسه موجودة كمسودة")
                                    DiagLog.log(context, "state: save-manual failed")
                                }
                            }
                        }
                        val matchingLayers = vector.layers
                            .filter {
                                it.name.contains(layerSearch, ignoreCase = true) ||
                                    layerLabel(it.name)
                                        .contains(layerSearch, ignoreCase = true)
                            }
                        Column(
                            modifier = Modifier.weight(1f)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            matchingLayers.take(layerLimit).forEach { layer ->
                                Column(
                                    modifier = Modifier.fillMaxWidth()
                                        .background(
                                            Color(0xFF102A40),
                                            RoundedCornerShape(12.dp),
                                        )
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                layerLabel(layer.name),
                                                fontSize = 15.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            if (layerLabel(layer.name) != layer.name) {
                                                Text(
                                                    "الأصلية: ${layer.name}",
                                                    fontSize = 11.sp, color = Muted,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        }
                                        androidx.compose.material3.Switch(
                                            checked = layerVisible[layer.name] != false,
                                            onCheckedChange = {
                                                layerVisible[layer.name] = it
                                            },
                                            colors = androidx.compose.material3.SwitchDefaults.colors(
                                                checkedTrackColor = Teal,
                                                checkedThumbColor = Color.White,
                                                uncheckedTrackColor = Color(0xFF33506B),
                                                uncheckedThumbColor = Pale,
                                            ),
                                        )
                                    }
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Chip("تسمية", desc = "تسمية طبقة ${layer.name}") {
                                            renameLayerTarget = layer.name
                                            renameLayerText =
                                                layerDisplayNames[layer.name] ?: ""
                                        }
                                        Chip(
                                            "رقم قطعة/مبنى",
                                            selected = plotLayer == layer.name,
                                            desc = "طبقة أرقام ${layer.name}",
                                        ) {
                                            plotLayer =
                                                if (plotLayer == layer.name) {
                                                    null
                                                } else {
                                                    layer.name
                                                }
                                            if (plotLayer != null) {
                                                searchScopePlotOnly = true
                                            }
                                            markDirty()
                                            DiagLog.log(
                                                context,
                                                "layer: plot-layer set=${plotLayer != null}",
                                            )
                                        }
                                        Chip(
                                            "طريق",
                                            selected = layer.name in roadLayers,
                                            desc = "طبقة طريق ${layer.name}",
                                        ) {
                                            if (layer.name in roadLayers) {
                                                roadLayers.remove(layer.name)
                                            } else {
                                                roadLayers.add(layer.name)
                                            }
                                            roadGraphCache.key = null
                                            markDirty()
                                            DiagLog.log(
                                                context,
                                                "layer: road-layers=${roadLayers.size}",
                                            )
                                        }
                                    }
                                }
                            }
                            if (matchingLayers.size > layerLimit) {
                                Button(
                                    onClick = { layerLimit += 200 },
                                    modifier = Modifier.height(48.dp),
                                ) { Text("اعرض المزيد من الطبقات") }
                            }
                        }
                        if (hiddenEntities.isNotEmpty()) {
                            Chip("إظهار العناصر المحذوفة (${hiddenEntities.size})") {
                                hiddenEntities.clear()
                                markDirty()
                                toast("رجعت كل العناصر المحذوفة من العرض")
                                DiagLog.log(context, "pick: restore-all")
                            }
                        }
                        Text(
                            "عرض ${minOf(layerLimit, matchingLayers.size)} من " +
                                "${matchingLayers.size} طبقة" +
                                if (matchingLayers.size > layerLimit) {
                                    " — ابحث أو اعرض المزيد للوصول للباقي"
                                } else {
                                    ""
                                },
                            fontSize = 13.sp,
                            color = Muted,
                        )
                    }
                }
            }
            // Sliding tools panel: every secondary control lives here.
            androidx.compose.animation.AnimatedVisibility(
                visible = showTools,
                modifier = Modifier.align(Alignment.TopStart).fillMaxHeight(),
                enter = androidx.compose.animation.slideInHorizontally { panelSlide * it } +
                    androidx.compose.animation.fadeIn(),
                exit = androidx.compose.animation.slideOutHorizontally { panelSlide * it } +
                    androidx.compose.animation.fadeOut(),
            ) {
                Column(
                    modifier = Modifier.fillMaxHeight()
                        .fillMaxWidth(0.88f).widthIn(max = 380.dp)
                        .background(NavyPanelSolid)
                        .border(1.dp, Color(0xFF1E4A66))
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "الأدوات", fontWeight = FontWeight.Bold,
                            fontSize = 20.sp, modifier = Modifier.weight(1f),
                        )
                        Chip("إغلاق") { showTools = false }
                    }
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Chip("عينة", enabled = !busy) { guardUnsaved { openSample() } }
                        if (lastDrawingUri != null && drawing == null) {
                            Chip("آخر لوحة", enabled = !busy) {
                                guardUnsaved { openUri(Uri.parse(lastDrawingUri)) }
                            }
                        }
                        Chip("ملاءمة الشاشة") { drawing?.let { fitView(it, userAction = true) } }
                        Chip("الطبقات", selected = showLayers) {
                            showTools = false
                            showLayers = true
                        }
                    }
                    // Updates live here (the app's settings home):
                    // manual check with a visible outcome, never
                    // silent, plus install when one is available.
                    Text("التحديثات", fontWeight = FontWeight.Bold)
                    Text(
                        "النسخة الحالية: v${currentVersion ?: "?"}",
                        fontSize = 13.sp, color = Muted,
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Chip(
                            if (updateChecking) {
                                "جاري التحقق…"
                            } else {
                                "تحقق من التحديثات"
                            },
                            enabled = !updateChecking && !updateBusy,
                        ) { checkForUpdates(manual = true) }
                        if (updateInfo != null) {
                            Chip(
                                when {
                                    updateBusy -> "جاري…"
                                    installPermissionNeeded ->
                                        "اسمح بالتثبيت"
                                    else -> "نزّل وثبّت"
                                },
                                selected = true,
                                enabled = !updateBusy,
                            ) {
                                if (installPermissionNeeded) {
                                    openInstallPermissionSettings()
                                } else {
                                    downloadUpdate()
                                }
                            }
                        }
                    }
                    updateCheckMessage?.let { msg ->
                        Text(msg, fontSize = 13.sp)
                    }
                    updateState?.let { st ->
                        Text(st, fontSize = 13.sp, color = Muted)
                    }
                    downloadProgress?.let { prog ->
                        if (prog.percent != null) {
                            LinearProgressIndicator(
                                progress = { prog.percent!! / 100f },
                                modifier = Modifier.fillMaxWidth(),
                                color = Cyan,
                            )
                        } else {
                            LinearProgressIndicator(
                                modifier = Modifier.fillMaxWidth(),
                                color = Cyan,
                            )
                        }
                    }
                    Text("وضع اللمس", fontWeight = FontWeight.Bold)
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Mode.entries.forEach { m ->
                            Chip(m.label, selected = m == mode) {
                                // Tapping the active mode turns it
                                // off, back to plain inspect/pan.
                                mode = if (m == mode && m != Mode.INSPECT) {
                                    if (m == Mode.DISTANCE || m == Mode.AREA) {
                                        measurePts.clear()
                                    }
                                    Mode.INSPECT
                                } else {
                                    m
                                }
                            }
                        }
                    }
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Chip(
                            if (snapOn) "التقاط أركان ✓" else "التقاط أركان",
                            selected = snapOn,
                        ) { snapOn = !snapOn }
                        Chip("مسح القياس") { measurePts.clear() }
                        Chip(if (followGps) "تتبع ✓" else "تتبع", selected = followGps) {
                            followGps = !followGps
                            toast(
                                if (followGps) {
                                    "التتبع شغال: اللوحة هتوسّط على موقعك"
                                } else {
                                    "اتقفل التتبع: اللوحة مش هتتحرك مع موقعك"
                                },
                            )
                        }
                        if (tracking) {
                            Chip("إيقاف GPS") {
                                stopTracking(userInitiated = true)
                                toast("اتقفل GPS والتتبع")
                            }
                        }
                        if (!hasFine()) {
                            Chip(
                                if (hasCoarse()) "فعّل الموقع الدقيق"
                                else "اطلب إذن الموقع",
                            ) {
                                permissionAskedThisSession = true
                                permissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION,
                                    ),
                                )
                            }
                        }
                    }
                // Readouts
                val mpu = metresPerDrawingUnit()
                if (measurePts.size >= 2) {
                    val lenUnits = Measure.polylineLength(measurePts, mode == Mode.AREA)
                    val areaUnits = if (mode == Mode.AREA) {
                        Measure.polygonArea(measurePts)
                    } else 0.0
                    Text(
                        buildString {
                            append("القياس: ${"%.3f".format(lenUnits)} وحدة لوحة")
                            if (mpu != null) append(" = ${"%.3f".format(lenUnits * mpu)} م")
                            if (mode == Mode.AREA && measurePts.size >= 3) {
                                append(" | المساحة: ${"%.3f".format(areaUnits)} وحدة²")
                                if (mpu != null) {
                                    val m2 = areaUnits * mpu * mpu
                                    append(" = ${"%.3f".format(m2)} م² (${"%.4f".format(m2 / 4200.83)} فدان)")
                                }
                            }
                            if (mpu == null) append(" (عاير اللوحة لعرض الأمتار)")
                        },
                        fontWeight = FontWeight.Bold,
                    )
                }
                inspectPt?.let { p ->
                    val cal = calibration
                    val ll = cal?.drawingToLatLon(p.x, p.y)
                    val en = ll?.let { Geo.latLonToRedBelt(it.lat, it.lon) }
                    Text(
                        buildString {
                            append("نقطة: لوحة (${"%.3f".format(p.x)}, ${"%.3f".format(p.y)})")
                            if (ll != null) {
                                append(" | ${"%.7f".format(ll.lat)}, ${"%.7f".format(ll.lon)}")
                            }
                            if (en != null) {
                                append(
                                    " | حزام أحمر E ${"%.2f".format(en.easting)}" +
                                        " N ${"%.2f".format(en.northing)}",
                                )
                            }
                            if (cal == null) append(" | عاير لعرض lat/lon والحزام الأحمر")
                        },
                    )
                }

                location?.let { loc ->
                    val age = locationAgeSec() ?: 0
                    Text(
                        "GPS: ${"%.7f".format(loc.latitude)}, ${"%.7f".format(loc.longitude)}" +
                            (if (loc.hasAccuracy()) " ±${"%.0f".format(loc.accuracy)}م" else "") +
                            " | عمر الموقع ${age} ثانية" +
                            if (age > 15) " ⚠️ موقع قديم، مش حي" else "",
                        color = if (age > 15) Amber else Color.Unspecified,
                    )
                }

                // Satellite (optional, online)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(satelliteOn, { satelliteOn = it })
                    Text("قمر صناعي (يحتاج إنترنت ويكشف موقعًا تقريبيًا لمزوّد البلاطات)")
                }
                Chip("افتح موقعي في خرائط خارجية") {
                    val loc = location
                    if (loc == null) {
                        toast("لا موقع GPS بعد")
                    } else {
                        val uri = Uri.parse(
                            "geo:${loc.latitude},${loc.longitude}" +
                                "?q=${loc.latitude},${loc.longitude}",
                        )
                        try {
                            context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                        } catch (_: Exception) {
                            toast("لا تطبيق خرائط متاح")
                        }
                    }
                }
                if (satelliteOn) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("شفافية اللوحة")
                        Slider(
                            value = drawingAlpha,
                            onValueChange = {
                                drawingAlpha = it
                                alphaPrefs.edit().putFloat("drawingAlpha", it).apply()
                            },
                            valueRange = 0.1f..1f,
                            modifier = Modifier.weight(1f)
                                .semantics { contentDescription = "شفافية اللوحة" },
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("شفافية القمر الصناعي")
                        Slider(
                            value = satelliteAlpha,
                            onValueChange = {
                                satelliteAlpha = it
                                alphaPrefs.edit().putFloat("satelliteAlpha", it).apply()
                            },
                            valueRange = 0.1f..1f,
                            modifier = Modifier.weight(1f)
                                .semantics {
                                    contentDescription = "شفافية القمر الصناعي"
                                },
                        )
                    }
                }
                // Satellite disk cache: viewed tiles only.
                LaunchedEffect(showTools, satelliteOn) {
                    tileCacheBytes = kotlinx.coroutines.withContext(
                        kotlinx.coroutines.Dispatchers.IO,
                    ) { tileCacheDir(context).walkTopDown()
                        .filter { it.isFile }.sumOf { it.length() } }
                }
                Text(
                    "صور القمر المحفوظة على الجهاز: " +
                        "${"%.1f".format(tileCacheBytes / 1048576.0)} ميجا. " +
                        "أول مرة تشوف حتة بيحتاج إنترنت، وبعدها الصور " +
                        "اللي شفتها بتتفتح من الجهاز حتى من غير نت " +
                        "(لحد 200 ميجا، والأقدم بيتمسح لوحده). تنزيل " +
                        "منطقة اللوحة كلها مقدمًا مش متاح: شروط مزوّد " +
                        "الصور بتمنع حصد البلاطات، فالحفظ للي شفته بس.",
                    fontSize = 13.sp,
                    color = Muted,
                )
                Chip("امسح صور القمر المحفوظة") {
                    val dir = tileCacheDir(context)
                    dir.walkTopDown().filter { it.isFile }
                        .forEach { it.delete() }
                    tileCache.clear()
                    tileCacheBytes = 0L
                    toast("اتمسحت صور القمر المحفوظة")
                }

                // Calibration
                Text("المعايرة", fontWeight = FontWeight.Bold)
                Text("الحالة: $calibrationNote")
                if (calibration != null) {
                    // Escape hatch: a stale/wrong saved calibration
                    // otherwise overrides auto-georeference forever.
                    Chip("امسح المعايرة وأعد الربط التلقائي") {
                        calibration = null
                        calibrationNote = "لا معايرة بعد"
                        drawing?.let { tryAutoBind(it) }
                        DiagLog.log(
                            context,
                            "calibration: reset source=" +
                                if (calibration != null) "auto-redbelt" else "none",
                        )
                        markDirty()
                        toast(
                            if (calibration != null) {
                                "اتمسحت المعايرة القديمة واتربطت اللوحة تلقائيًا"
                            } else {
                                "اتمسحت المعايرة؛ عاير اللوحة من جديد"
                            },
                        )
                    }
                }
                if (calibration == null && drawing != null) {
                    Chip("جرّب الربط التلقائي (حزام أحمر)") {
                        val d = drawing
                        if (d != null && tryAutoBind(d)) {
                            toast("اتربطت اللوحة تلقائيًا؛ موقعك والقمر هيظهروا")
                        } else {
                            toast("إحداثيات اللوحة مش حزام أحمر، فالربط التلقائي مش متاح. عاير بـ3 نقط تحت")
                        }
                    }
                }
                Text(
                    "طريقة 3 نقط: اختر وضع «معايرة» ودوس 3 نقط معروفة على اللوحة، " +
                        "ثم اكتب lat/lon كل نقطة أو سجّل GPS الحالي وانت واقف عندها.",
                    fontSize = 13.sp,
                )
                for (i in 0..2) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            "نقطة ${i + 1}: " + (calDrawing[i]?.let {
                                "(${"%.2f".format(it.x)}, ${"%.2f".format(it.y)})"
                            } ?: "لسه ما اخترتهاش على اللوحة"),
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            OutlinedTextField(
                                value = calLat[i],
                                onValueChange = { calLat[i] = it },
                                label = { Text("lat") },
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                            )
                            OutlinedTextField(
                                value = calLon[i],
                                onValueChange = { calLon[i] = it },
                                label = { Text("lon") },
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Chip("GPS الحالي") {
                                val loc = freshLocation()
                                if (loc == null) {
                                    if (location == null) toast("شغّل GPS الأول")
                                } else {
                                    calLat[i] = "%.7f".format(loc.latitude)
                                    calLon[i] = "%.7f".format(loc.longitude)
                                }
                            }
                            Chip("مسح النقطة") { calDrawing[i] = null }
                        }
                    }
                }
                Button(
                    onClick = {
                        val pts = calDrawing.filterNotNull()
                        val ground = (0..2).map {
                            val lat = parseNum(calLat[it])
                            val lon = parseNum(calLon[it])
                            if (lat == null || lon == null) null else LatLon(lat, lon)
                        }
                        if (pts.size < 3 || ground.any { it == null }) {
                            toast("كمّل 3 نقط لوحة و3 إحداثيات")
                        } else {
                            val cal = Calibration.fromLatLon(pts, ground.filterNotNull())
                            if (cal == null) {
                                toast("إحداثيات غير صالحة أو نقط شبه مستقيمة/متبدلة؛ راجع lat/lon واختر نقطًا متباعدة")
                            } else {
                                calibration = cal
                                calibrationNote =
                                    "معايرة 3 نقط محفوظة (مقياس ${"%.3f".format(cal.scale())} م/وحدة). " +
                                        "الخطأ الصفري رياضي ولا يقيس الجودة؛ تحقق بنقطة رابعة معلومة."
                                autosavedMessage("اتطبقت المعايرة", markDirty())
                                    ?.let { toast(it) }
                            }
                        }
                    },
                ) { Text("طبّق معايرة 3 نقط") }
                Text(
                    "أو ربط حزام أحمر: لو إحداثيات اللوحة شبكة محلية مزاحة عن " +
                        "الحزام الأحمر المصري، اكتب الإزاحة E/N التي تُضاف لإحداثيات اللوحة.",
                    fontSize = 13.sp,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = offsetE, onValueChange = { offsetE = it },
                        label = { Text("إزاحة E") }, modifier = Modifier.weight(1f),
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = offsetN, onValueChange = { offsetN = it },
                        label = { Text("إزاحة N") }, modifier = Modifier.weight(1f),
                        singleLine = true,
                    )
                    Button(
                        onClick = {
                            val e = parseNum(offsetE)
                            val n = parseNum(offsetN)
                            if (e == null || n == null) {
                                toast("اكتب إزاحة E وN رقمية")
                            } else {
                                val b = drawing?.bounds
                                val cal = Calibration.fromRedBeltOffset(
                                    e, n,
                                    b?.let { (it.minX + it.maxX) / 2 } ?: 0.0,
                                    b?.let { (it.minY + it.maxY) / 2 } ?: 0.0,
                                )
                                if (cal == null) toast("تعذر بناء الربط")
                                else {
                                    calibration = cal
                                    calibrationNote =
                                        "ربط حزام أحمر بإزاحة E=$e N=$n (يحتاج نقطة تحقق)"
                                    autosavedMessage("اتطبق الربط", markDirty())
                                        ?.let { toast(it) }
                                }
                            }
                        },
                    ) { Text("اربط") }
                }

                // Extracted points + CSV
                Text("النقط المستخرجة (${extracted.size})", fontWeight = FontWeight.Bold)
                extracted.take(50).forEach { p ->
                    val ll = calibration?.drawingToLatLon(p.drawing.x, p.drawing.y)
                    Text(
                        "${p.label}: (${"%.3f".format(p.drawing.x)}, ${"%.3f".format(p.drawing.y)})" +
                            (ll?.let { " | ${"%.7f".format(it.lat)}, ${"%.7f".format(it.lon)}" } ?: ""),
                        fontSize = 13.sp,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { csvLauncher.launch("points.csv") },
                        enabled = extracted.isNotEmpty(),
                    ) { Text("تصدير CSV") }
                    OutlinedButton(
                        onClick = {
                            extracted.clear()
                            markDirty()
                        },
                    ) { Text("مسح النقط") }
                }

                // Checkpoints
                Text("نقطة تحقق ميدانية", fontWeight = FontWeight.Bold)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = checkpointLabel,
                        onValueChange = { checkpointLabel = it },
                        label = { Text("وصف النقطة (ركن مبنى/دوار…)") },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                    )
                    Button(
                        onClick = {
                            val loc = freshLocation()
                            if (loc == null) {
                                if (location == null) {
                                    toast("شغّل GPS الأول واقف عند النقطة")
                                }
                            } else {
                                checkpoints.add(
                                    Checkpoint(
                                        checkpointLabel.ifBlank { "نقطة تحقق" },
                                        loc.latitude, loc.longitude,
                                        if (loc.hasAccuracy()) loc.accuracy else 0f,
                                    ),
                                )
                                checkpointLabel = ""
                                autosavedMessage("اتسجلت نقطة التحقق", markDirty())
                                    ?.let { toast(it) }
                            }
                        },
                    ) { Text("سجّل") }
                }
                checkpoints.forEach { c ->
                    Text(
                        "${c.label}: ${"%.7f".format(c.lat)}, ${"%.7f".format(c.lon)}" +
                            if (c.accuracy > 0) " ±${"%.0f".format(c.accuracy)}م" else "",
                        fontSize = 13.sp,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Chip("شارك سجل التشخيص") { shareDiag() }
                    Chip("شارك السجل كملف فقط") { shareDiag(fileOnly = true) }
                    Chip("انسخ السجل") { copyDiag() }
                    Chip("احفظ السجل كملف") {
                        saveDiagLauncher.launch(
                            "site-drawing-gps-diagnostics.txt",
                        )
                    }
                }
                Text(
                    "اللوحات والمعايرة ونقاط التحقق على جهازك فقط. القمر الصناعي اختياري " +
                        "ومغلق افتراضيًا. الإصدار مبدئي للتعرف على المكان، مش لتوقيع الحفر.",
                    fontSize = 12.sp,
                    color = Muted,
                )
                }
            }
        }
        // Slim bottom status strip: log, scale, GPS accuracy + age.
        Row(
            modifier = Modifier.fillMaxWidth()
                .background(NavyPanelSolid)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedButton(
                onClick = { shareDiag() },
                modifier = Modifier.height(48.dp)
                    .semantics { contentDescription = "السجل" },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Pale),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
            ) {
                RailIcon("list", Pale, Modifier.height(18.dp).width(18.dp))
                Text("  السجل", maxLines = 1, softWrap = false, fontSize = 15.sp)
            }
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("المقياس", fontSize = 11.sp, color = Muted, maxLines = 1)
                val mpuStrip = metresPerDrawingUnit()
                val densityStrip = LocalDensity.current.density
                Text(
                    if (drawing != null && mpuStrip != null && viewScale > 0) {
                        val denom = (mpuStrip / viewScale) *
                            (densityStrip * 160.0 / 0.0254)
                        "\u20661 : ${"%.0f".format(denom)}\u2069"
                    } else {
                        "\u20661 : —\u2069"
                    },
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false,
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val ageNow = locationAgeSec()
                val gpsOk = location != null && (ageNow ?: 99) <= 15 &&
                    !(location!!.hasAccuracy() && location!!.accuracy > 25f)
                Box(
                    modifier = Modifier.height(12.dp).width(12.dp)
                        .background(
                            if (gpsOk) Color(0xFF34C759) else Amber,
                            RoundedCornerShape(6.dp),
                        ),
                )
                Column {
                    Text(
                        when {
                            tracking && location == null -> "جارٍ التحديد…"
                            location != null -> {
                                val loc = location!!
                                "دقة \u2066±${if (loc.hasAccuracy()) "%.0f".format(loc.accuracy) else "?"}م\u2069"
                            }
                            else -> "GPS متوقف"
                        },
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        color = if (gpsOk) Pale else Amber,
                    )
                    Text(
                        when {
                            location != null -> {
                                val age = ageNow ?: 0
                                "منذ ${age} ث" + if (age > 15) " ⚠️ قديم" else ""
                            }
                            tracking -> "استنى موقعًا حيًا"
                            else -> "دوس «مكاني»"
                        },
                        fontSize = 12.sp,
                        color = Muted,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }

    // DWG conversion runs in its own process (DwgConverterActivity):
    // an engine/renderer death there returns a cancelled result here
    // instead of crashing the app the moment a DWG file is picked.
    val dwgLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val pending = pendingDwg
        pendingDwg = null
        if (pending == null) return@rememberLauncherForActivityResult
        val (name, fp) = pending
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            status = "تم تحويل DWG، جاري قراءة اللوحة…"
            loadVector(name, fp, "DWG حُوّل محليًا بـLibreDWG.") {
                java.io.BufferedReader(
                    java.io.InputStreamReader(
                        java.io.FileInputStream(DwgIo.output(context)),
                        Charsets.UTF_8,
                    ),
                )
            }
        } else {
            busy = false
            val message = result.data?.getStringExtra(DwgConverterActivity.EXTRA_ERROR)
                ?: "توقف محرك التحويل"
            DiagLog.log(context, "open: stage=dwg-convert failed: $message")
            showDiagShare = true
            status = "تعذر قراءة DWG داخل الجهاز ($message). " +
                "صدّره DXF من الأوتوكاد بـSAVEAS وافتحه هنا، " +
                "أو شارك سجل التشخيص بالزر اللي تحت الرسالة."
        }
    }
    LaunchedEffect(pendingDwg) {
        if (pendingDwg != null) {
            try {
                dwgLauncher.launch(Intent(context, DwgConverterActivity::class.java))
            } catch (e: Throwable) {
                pendingDwg = null
                busy = false
                status = "تعذر بدء محرك DWG: ${e.message ?: e.javaClass.simpleName}"
            }
        }
    }
}

// --- Satellite tiles (Esri World Imagery, optional/online) ---
// Disk cache holds only tiles the user actually viewed, bounded
// and expiring (TileCachePolicy). Bulk pre-downloading an area
// is not offered: Esri's terms forbid systematically harvesting
// basemap tiles / taking basemap data offline outside Esri
// Content Packages.

internal fun tileCacheDir(context: Context): java.io.File =
    java.io.File(context.cacheDir, "satellite-tiles").apply { mkdirs() }

private fun tileFile(context: Context, z: Int, tx: Int, ty: Int) =
    java.io.File(tileCacheDir(context), "${z}_${tx}_$ty.tile")

private fun evictTileCache(context: Context) {
    val dir = tileCacheDir(context)
    val files = dir.listFiles()?.filter { it.isFile } ?: return
    val entries = files.map {
        TileCachePolicy.Entry(it.name, it.length(), it.lastModified())
    }
    val doomed = TileCachePolicy.evictions(entries).toSet()
    files.filter { it.name in doomed }.forEach { it.delete() }
}

// Bounded tile downloads: an unbounded thread per tile during a
// zoom burst competed with rendering and starved the UI.
private val tileExecutor = java.util.concurrent.Executors
    .newFixedThreadPool(4) { r ->
        Thread(r, "satellite-tile").apply { isDaemon = true }
    }

private fun fetchTile(
    context: Context,
    key: String, z: Int, tx: Int, ty: Int,
    cache: MutableMap<String, Bitmap>,
) {
    if (cache.containsKey(key)) return
    cache[key] = Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888) // in-flight marker
    tileExecutor.execute {
        try {
            // Cache-first: a viewed tile reopens from the device
            // with no internet at all.
            val file = tileFile(context, z, tx, ty)
            if (file.isFile && TileCachePolicy.isFresh(
                    file.lastModified(), System.currentTimeMillis(),
                )
            ) {
                val bmp = BitmapFactory.decodeFile(file.absolutePath)
                if (bmp != null) {
                    file.setLastModified(System.currentTimeMillis())
                    cache[key] = bmp
                    return@execute
                }
                file.delete()
            }
            val url = URL(
                "https://server.arcgisonline.com/ArcGIS/rest/services/" +
                    "World_Imagery/MapServer/tile/$z/$ty/$tx",
            )
            val conn = url.openConnection() as HttpURLConnection
            conn.connectTimeout = 8000
            conn.readTimeout = 8000
            conn.setRequestProperty("User-Agent", "site-drawing-gps/0.2.0")
            val bytes = conn.inputStream.use { it.readBytes() }
            val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            if (bitmap != null) {
                try {
                    file.writeBytes(bytes)
                    evictTileCache(context)
                } catch (_: Exception) {
                }
                // Compose snapshot map: write from background is tolerated
                // for this cache; recomposition picks it up on next frame.
                cache[key] = bitmap
            } else {
                cache.remove(key)
            }
        } catch (_: Exception) {
            cache.remove(key)
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawSatellite(
    cal: Calibration,
    viewScale: Double,
    viewOx: Double,
    viewOy: Double,
    viewRot: Double,
    width: Float,
    height: Float,
    cache: Map<String, Bitmap>,
    alpha: Float = 1f,
    onTileZoom: (Int) -> Unit = {},
    requestTile: (String, Int, Int, Int) -> Unit,
) {
    // Visible drawing corners -> lat/lon -> tile range.
    val vt = ViewTransform(viewScale, viewOx, viewOy, viewRot)
    fun toDrawing(sx: Float, sy: Float): Pt =
        vt.screenToDrawing(sx.toDouble(), sy.toDouble())
    // One tile ring of margin around the viewport so panning or
    // zooming does not expose a hard-edged rectangle of imagery
    // with dark surroundings while edge tiles load (phone
    // report 2026-12-28).
    val mx = width * 0.3f
    val my = height * 0.3f
    val corners = listOf(
        toDrawing(-mx, -my), toDrawing(width + mx, -my),
        toDrawing(-mx, height + my), toDrawing(width + mx, height + my),
    ).map { cal.drawingToLatLon(it.x, it.y) }
    val centre = cal.drawingToLatLon(
        toDrawing(width / 2, height / 2).x,
        toDrawing(width / 2, height / 2).y,
    )
    // Metres per screen pixel -> tile zoom (256px tiles, equator scale).
    val metresPerPixel = cal.scale() / viewScale
    var z = tileZoomFor(metresPerPixel, centre.lat)
    var n = 2.0.pow(z)
    fun tileX(lon: Double): Double = (lon + 180.0) / 360.0 * n
    fun tileY(lat: Double): Double {
        val rad = lat * Math.PI / 180
        return (1 - ln(tan(rad) + 1 / cos(rad)) / Math.PI) / 2 * n
    }
    fun lonOf(tx: Double): Double = tx / n * 360.0 - 180.0
    fun latOf(ty: Double): Double {
        val v = Math.PI * (1 - 2 * ty / n)
        return Math.atan(sinh(v)) * 180 / Math.PI
    }
    var minTx = floor(corners.minOf { tileX(it.lon) }).toInt()
    var maxTx = floor(corners.maxOf { tileX(it.lon) }).toInt()
    var minTy = floor(corners.minOf { tileY(it.lat) }).toInt()
    var maxTy = floor(corners.maxOf { tileY(it.lat) }).toInt()
    // Too many tiles: step down a zoom level instead of drawing
    // nothing at all.
    while ((maxTx - minTx + 1) * (maxTy - minTy + 1) > 96 && z > 1) {
        z--
        n = 2.0.pow(z)
        minTx = floor(corners.minOf { tileX(it.lon) }).toInt()
        maxTx = floor(corners.maxOf { tileX(it.lon) }).toInt()
        minTy = floor(corners.minOf { tileY(it.lat) }).toInt()
        maxTy = floor(corners.maxOf { tileY(it.lat) }).toInt()
    }
    if ((maxTx - minTx + 1) * (maxTy - minTy + 1) > 160) return
    onTileZoom(z)
    fun sp(x: Double, y: Double): Offset {
        val q = vt.drawingToScreen(Pt(x, y))
        return Offset(q.x.toFloat(), q.y.toFloat())
    }
    for (tx in minTx..maxTx) {
        for (ty in minTy..maxTy) {
            if (ty < 0 || ty >= n.toInt()) continue
            val wrappedTx = ((tx % n.toInt()) + n.toInt()) % n.toInt()
            val key = "$z/$wrappedTx/$ty"
            var bitmap = cache[key]
            // Source rect within bitmap: full tile, or the quadrant
            // of the cached parent tile while the sharper tile loads,
            // so old imagery stays live instead of blank/blurry gaps.
            var srcX = 0f
            var srcY = 0f
            var srcW = 0f
            var srcH = 0f
            if (bitmap == null || bitmap.width <= 1) {
                if (bitmap == null) requestTile(key, z, wrappedTx, ty)
                // Ancestor fallback up to 4 levels: zooming in
                // keeps coarser imagery live instead of a dark
                // rectangle while sharper tiles download.
                var level = 1
                while (level <= 4 && z - level >= 1 &&
                    (bitmap == null || bitmap.width <= 1)
                ) {
                    val div = 1 shl level
                    val parent = cache[
                        "${z - level}/${wrappedTx / div}/${ty / div}"
                    ]
                    if (parent != null && parent.width > 1) {
                        bitmap = parent
                        srcW = parent.width / div.toFloat()
                        srcH = parent.height / div.toFloat()
                        srcX = (wrappedTx % div) * srcW
                        srcY = (ty % div) * srcH
                    }
                    level++
                }
                if (bitmap == null || bitmap.width <= 1) {
                    // Descendant fallback: zooming out, draw the
                    // four cached child tiles into the quadrants.
                    var drewChild = false
                    for (qx in 0..1) {
                        for (qy in 0..1) {
                            val child = cache[
                                "${z + 1}/${wrappedTx * 2 + qx}/" +
                                    "${ty * 2 + qy}"
                            ]
                            if (child == null || child.width <= 1) continue
                            val nwC = cal.latLonToDrawing(
                                latOf(ty + qy / 2.0),
                                lonOf(tx + qx / 2.0),
                            )
                            val neC = cal.latLonToDrawing(
                                latOf(ty + qy / 2.0),
                                lonOf(tx + (qx + 1) / 2.0),
                            )
                            val swC = cal.latLonToDrawing(
                                latOf(ty + (qy + 1) / 2.0),
                                lonOf(tx + qx / 2.0),
                            )
                            drawIntoCanvas { canvas ->
                                val matrix = Matrix()
                                val src = floatArrayOf(
                                    0f, 0f, child.width.toFloat(), 0f,
                                    0f, child.height.toFloat(),
                                )
                                val dst = floatArrayOf(
                                    sp(nwC.x, nwC.y).x, sp(nwC.x, nwC.y).y,
                                    sp(neC.x, neC.y).x, sp(neC.x, neC.y).y,
                                    sp(swC.x, swC.y).x, sp(swC.x, swC.y).y,
                                )
                                matrix.setPolyToPoly(src, 0, dst, 0, 3)
                                canvas.nativeCanvas.drawBitmap(
                                    child, matrix,
                                    Paint(Paint.FILTER_BITMAP_FLAG).apply {
                                        this.alpha = (alpha.coerceIn(0f, 1f) * 255).toInt()
                                    },
                                )
                            }
                            drewChild = true
                        }
                    }
                    if (drewChild) continue
                    continue
                }
            }
            if (srcW == 0f) {
                srcW = bitmap.width.toFloat()
                srcH = bitmap.height.toFloat()
            }
            // Tile corners in drawing coordinates (NW, NE, SW).
            val nw = cal.latLonToDrawing(latOf(ty.toDouble()), lonOf(tx.toDouble()))
            val ne = cal.latLonToDrawing(latOf(ty.toDouble()), lonOf(tx + 1.0))
            val sw = cal.latLonToDrawing(latOf(ty + 1.0), lonOf(tx.toDouble()))
            drawIntoCanvas { canvas ->
                val matrix = Matrix()
                val src = floatArrayOf(
                    srcX, srcY, srcX + srcW, srcY, srcX, srcY + srcH,
                )
                val dst = floatArrayOf(
                    sp(nw.x, nw.y).x, sp(nw.x, nw.y).y, sp(ne.x, ne.y).x, sp(ne.x, ne.y).y, sp(sw.x, sw.y).x, sp(sw.x, sw.y).y,
                )
                matrix.setPolyToPoly(src, 0, dst, 0, 3)
                // Filtered scaling: a null paint meant nearest-
                // neighbour, i.e. blocky pixels when zooming in.
                canvas.nativeCanvas.drawBitmap(
                    bitmap, matrix,
                    Paint(Paint.FILTER_BITMAP_FLAG).apply {
                        this.alpha = (alpha.coerceIn(0f, 1f) * 255).toInt()
                    },
                )
            }
        }
    }
}

private fun sinh(x: Double): Double = (Math.exp(x) - Math.exp(-x)) / 2
