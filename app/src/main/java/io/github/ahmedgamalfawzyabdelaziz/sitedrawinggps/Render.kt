package io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.Bounds
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.EntityIndex
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.Lod
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Offscreen rendering of the vector drawing.
 *
 * A real drawing with a very large number of entities froze the app (ANR) because the
 * Compose Canvas re-drew every entity on the main thread on every
 * frame, so even after pressing "Wait" panning was unusable. Now the
 * drawing is rasterised once per settled view on a background thread
 * into a bitmap with a margin around the viewport; pan/zoom gestures
 * only transform that bitmap (one drawBitmap per frame), and a fresh
 * raster is produced in the background when the view settles beyond
 * the bitmap's coverage or zoom range. The UI thread never touches
 * entity geometry.
 */
class RenderedVector(
    val bitmap: Bitmap,
    /** View scale the bitmap was rasterised at. */
    val scale: Double,
    /** View offsets at raster time. */
    val ox: Double,
    val oy: Double,
    /** Bitmap top-left in screen coords at raster time. */
    val bx: Double,
    val by: Double,
    /** Bitmap pixels per screen pixel (<= 1, caps memory). */
    val res: Double,
    val fingerprint: String,
    val layerKey: Int,
    val alphaBucket: Int,
    val drawn: Int,
    val lodSkipped: Int,
    val culled: Int,
    val renderMs: Long,
    /** View rotation the bitmap was rasterised for (compass mode
     *  rasterises with a wider margin so rotation stays covered). */
    val rotationDeg: Double = 0.0,
) {
    /** Matrix mapping bitmap pixels to current screen coords. */
    fun matrix(
        viewScale: Double, viewOx: Double, viewOy: Double,
        rotationDeg: Double = 0.0,
    ): Matrix {
        val k = viewScale / scale
        val m = Matrix()
        m.setScale((k / res).toFloat(), (k / res).toFloat())
        m.postTranslate(
            (viewOx + (bx - ox) * k).toFloat(),
            (viewOy - (oy - by) * k).toFloat(),
        )
        // Compass rotation pivots on the view offset, matching
        // ViewTransform: screen = offset + R * (northUp - offset).
        if (rotationDeg != 0.0) {
            m.postRotate(rotationDeg.toFloat(), viewOx.toFloat(), viewOy.toFloat())
        }
        return m
    }

    /**
     * True while this bitmap still covers the whole viewport at a
     * zoom close enough to stay sharp; otherwise a background
     * re-raster is needed (the old bitmap keeps showing meanwhile).
     */
    fun covers(
        viewScale: Double,
        viewOx: Double,
        viewOy: Double,
        canvasW: Float,
        canvasH: Float,
        rotationDeg: Double = 0.0,
    ): Boolean {
        val k = viewScale / scale
        if (k < 0.75 || k > 1.3) return false
        val left = viewOx + (bx - ox) * k
        val top = viewOy - (oy - by) * k
        val right = left + bitmap.width / res * k
        val bottom = top + bitmap.height / res * k
        if (rotationDeg == 0.0) {
            return left <= 0 && top <= 0 && right >= canvasW && bottom >= canvasH
        }
        // Rotated: every viewport corner, inverse-rotated into
        // north-up screen space, must land inside the bitmap rect.
        val rad = Math.toRadians(-rotationDeg)
        val c = kotlin.math.cos(rad)
        val sn = kotlin.math.sin(rad)
        val corners = listOf(
            0.0 to 0.0, canvasW.toDouble() to 0.0,
            0.0 to canvasH.toDouble(), canvasW.toDouble() to canvasH.toDouble(),
        )
        return corners.all { (cx, cy) ->
            val dx = cx - viewOx
            val dy = cy - viewOy
            val nx = viewOx + dx * c - dy * sn
            val ny = viewOy + dx * sn + dy * c
            nx >= left && nx <= right && ny >= top && ny <= bottom
        }
    }
}

/**
 * Rasterise the visible part of [index] for the given view.
 * Must be called off the main thread. Entities are culled by the
 * spatial index, tiny geometry/text is dropped by LOD at this zoom,
 * polylines are simplified to screen resolution, and paths are
 * batched by colour so a very large number of entities become a few dozen draw calls.
 */
fun renderVector(
    index: EntityIndex,
    visibleLayer: BooleanArray,
    fingerprint: String,
    layerKey: Int,
    alpha: Float,
    viewScale: Double,
    viewOx: Double,
    viewOy: Double,
    canvasW: Float,
    canvasH: Float,
    isCurrent: () -> Boolean = { true },
    rotationDeg: Double = 0.0,
    marginFrac: Double = 0.3,
): RenderedVector? {
    // Cooperative cancellation: coroutine cancellation alone cannot
    // stop this CPU loop, so a superseded render (e.g. rapid layer
    // toggles) must notice and abort instead of running to completion
    // in parallel with its replacement.
    if (!isCurrent()) return null
    val started = System.nanoTime()
    // 30% margin on every side so ordinary pans stay inside the
    // bitmap; cap total pixels so a tall phone cannot allocate an
    // unbounded bitmap.
    val marginX = canvasW * marginFrac
    val marginY = canvasH * marginFrac
    val wantW = canvasW + 2 * marginX
    val wantH = canvasH + 2 * marginY
    val res = min(1.0, sqrt(6_000_000.0 / max(1.0, wantW * wantH)))
    val bmpW = max(1, (wantW * res).toInt())
    val bmpH = max(1, (wantH * res).toInt())
    val bx = -marginX
    val by = -marginY

    val bitmap = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val s = viewScale * res
    // Rasterise in LOCAL coordinates around the view centre.
    // Real drawings sit on a national grid with coordinates in
    // the hundreds of thousands; feeding those raw values to
    // float Path/Matrix math at deep zoom makes the translate
    // (tens of millions of pixels) cancel catastrophically in
    // float, and stroked geometry vanished while text survived
    // (v0.2.0 phone report: past a certain scale only the plot
    // number remained). Subtracting a double-precision origin
    // keeps every float small at any zoom.
    val originX = (canvasW / 2.0 - viewOx) / viewScale
    val originY = -(canvasH / 2.0 - viewOy) / viewScale
    canvas.translate(
        (res * (viewOx - bx + originX * viewScale)).toFloat(),
        (res * (viewOy - by - originY * viewScale)).toFloat(),
    )
    canvas.scale(s.toFloat(), (-s).toFloat())

    // Visible drawing region: inverse-transform the bitmap rect
    // corners (rotated in compass mode) and take their bounds.
    val vt = io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core
        .ViewTransform(viewScale, viewOx, viewOy, rotationDeg)
    val rectCorners = listOf(
        bx to by, bx + wantW to by, bx to by + wantH, bx + wantW to by + wantH,
    ).map { (cx, cy) -> vt.screenToDrawing(cx, cy) }
    val view = Bounds(
        minX = rectCorners.minOf { it.x },
        minY = rectCorners.minOf { it.y },
        maxX = rectCorners.maxOf { it.x },
        maxY = rectCorners.maxOf { it.y },
    )
    val candidates = index.query(view)
    val alphaInt = (alpha.coerceIn(0f, 1f) * 255).toInt()
    val simplifyDist = 0.7 / s

    val strokePaths = HashMap<Int, Path>()
    val fillPaths = HashMap<Int, Path>()
    val pointCoords = HashMap<Int, MutableList<Float>>()
    val textPaints = HashMap<Int, Paint>()
    var drawn = 0
    var lodSkipped = 0

    var seen = 0
    for (i in candidates) {
        if (++seen % 1024 == 0 && !isCurrent()) {
            bitmap.recycle()
            return null
        }
        val li = index.layerIndex[i]
        if (li >= 0 && li < visibleLayer.size && !visibleLayer[li]) continue
        val e = index.entities[i]
        if (e.points.isEmpty()) continue
        val screenW = (index.bbox[i * 4 + 2] - index.bbox[i * 4]) * viewScale
        val screenH = (index.bbox[i * 4 + 3] - index.bbox[i * 4 + 1]) * viewScale
        if (!Lod.visible(e.type, screenW, screenH, e.height * viewScale)) {
            lodSkipped++
            continue
        }
        val base = index.colorArgb[i]
        val color = (alphaInt shl 24) or (base and 0x00FFFFFF)
        drawn++
        when {
            e.type == "text" && e.text != null -> {
                val paint = textPaints.getOrPut(color) {
                    Paint().apply {
                        this.color = color
                        isAntiAlias = true
                    }
                }
                paint.textSize = max(e.height, 1.0).toFloat()
                canvas.save()
                canvas.translate(
                    (e.points[0].x - originX).toFloat(),
                    (e.points[0].y - originY).toFloat(),
                )
                canvas.scale(1f, -1f)
                canvas.rotate(-e.rotation.toFloat())
                canvas.drawText(e.text, 0f, 0f, paint)
                canvas.restore()
            }
            e.type == "point" -> {
                val list = pointCoords.getOrPut(color) { mutableListOf() }
                list.add((e.points[0].x - originX).toFloat())
                list.add((e.points[0].y - originY).toFloat())
            }
            else -> {
                val pts = Lod.simplify(e.points, simplifyDist)
                val path = (if (e.type == "solid") fillPaths else strokePaths)
                    .getOrPut(color) { Path() }
                pts.forEachIndexed { idx, p ->
                    if (idx == 0) {
                        path.moveTo(
                            (p.x - originX).toFloat(),
                            (p.y - originY).toFloat(),
                        )
                    } else {
                        path.lineTo(
                            (p.x - originX).toFloat(),
                            (p.y - originY).toFloat(),
                        )
                    }
                }
                if (e.closed) path.close()
            }
        }
    }

    if (!isCurrent()) {
        bitmap.recycle()
        return null
    }
    val stroke = Paint().apply {
        style = Paint.Style.STROKE
        strokeWidth = (1.4 / s).toFloat()
        isAntiAlias = true
    }
    for ((color, path) in strokePaths) {
        stroke.color = color
        canvas.drawPath(path, stroke)
    }
    val fill = Paint().apply {
        style = Paint.Style.FILL
        isAntiAlias = true
    }
    for ((color, path) in fillPaths) {
        fill.color = color
        canvas.drawPath(path, fill)
    }
    val pointPaint = Paint().apply {
        style = Paint.Style.STROKE
        strokeWidth = (4.0 / s).toFloat()
        strokeCap = Paint.Cap.ROUND
        isAntiAlias = true
    }
    for ((color, coords) in pointCoords) {
        pointPaint.color = color
        canvas.drawPoints(coords.toFloatArray(), pointPaint)
    }

    return RenderedVector(
        bitmap = bitmap,
        scale = viewScale,
        ox = viewOx,
        oy = viewOy,
        bx = bx,
        by = by,
        res = res,
        fingerprint = fingerprint,
        layerKey = layerKey,
        alphaBucket = (alpha * 20).toInt(),
        drawn = drawn,
        lodSkipped = lodSkipped,
        culled = index.size - candidates.size,
        renderMs = (System.nanoTime() - started) / 1_000_000,
        rotationDeg = rotationDeg,
    )
}
