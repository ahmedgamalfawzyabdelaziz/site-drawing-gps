package io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core

import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.cos
import kotlin.math.sin

/**
 * View transform between drawing coordinates and screen pixels:
 * screen = offset + R(rotationDeg) * (x*scale, -y*scale).
 * Pure math, unit-tested,
 * because gesture defects here are invisible in code review: a wrong
 * sign makes pinch zoom throw the drawing across the screen and a
 * missing pan term makes one-finger drag do nothing.
 */
data class ViewTransform(
    val scale: Double,
    val ox: Double,
    val oy: Double,
    /** Screen rotation in degrees (heading-up compass mode).
     *  0 = north-up. Heading-up sets this to -heading so the
     *  direction the user faces points to the top of the screen. */
    val rotationDeg: Double = 0.0,
) {
    private fun rotate(ux: Double, uy: Double, deg: Double): Pt {
        val rad = Math.toRadians(deg)
        val c = cos(rad)
        val sn = sin(rad)
        return Pt(ux * c - uy * sn, ux * sn + uy * c)
    }

    fun drawingToScreen(p: Pt): Pt {
        val r = rotate(p.x * scale, -p.y * scale, rotationDeg)
        return Pt(ox + r.x, oy + r.y)
    }

    fun screenToDrawing(sx: Double, sy: Double): Pt {
        val u = rotate(sx - ox, sy - oy, -rotationDeg)
        return Pt(u.x / scale, -u.y / scale)
    }

    /** One-finger drag: the drawing follows the finger exactly,
     *  at any rotation (offset is in screen space). */
    fun pannedBy(dxPx: Double, dyPx: Double): ViewTransform =
        copy(ox = ox + dxPx, oy = oy + dyPx)

    /**
     * Pinch: zoom by [zoom] while the centroid also moves by
     * ([panDxPx], [panDyPx]). The drawing point under the centroid
     * before the move stays under the (moved) centroid after it, so
     * the drawing never jumps away from the fingers — also under
     * compass rotation.
     */
    fun zoomedAt(
        centroidX: Double,
        centroidY: Double,
        panDxPx: Double,
        panDyPx: Double,
        zoom: Double,
    ): ViewTransform {
        val anchor = screenToDrawing(centroidX, centroidY)
        val newScale = (scale * zoom).coerceIn(1e-6, 1e6)
        val r = rotate(anchor.x * newScale, -anchor.y * newScale, rotationDeg)
        return copy(
            scale = newScale,
            ox = centroidX + panDxPx - r.x,
            oy = centroidY + panDyPx - r.y,
        )
    }

    /**
     * Pinch + two-finger twist together: zoom by [zoom], rotate
     * by [twistDeg] (manual rotation, v0.4.0) and move the
     * centroid by ([panDxPx], [panDyPx]), keeping the drawing
     * point under the centroid pinned under the moved centroid.
     */
    fun transformedAt(
        centroidX: Double,
        centroidY: Double,
        panDxPx: Double,
        panDyPx: Double,
        zoom: Double,
        twistDeg: Double,
    ): ViewTransform {
        val anchor = screenToDrawing(centroidX, centroidY)
        val newScale = (scale * zoom).coerceIn(1e-6, 1e6)
        val newRot = normalizeRotDeg(rotationDeg + twistDeg)
        val r = rotate(anchor.x * newScale, -anchor.y * newScale, newRot)
        return copy(
            scale = newScale,
            rotationDeg = newRot,
            ox = centroidX + panDxPx - r.x,
            oy = centroidY + panDyPx - r.y,
        )
    }

    fun centeredOn(p: Pt, canvasW: Double, canvasH: Double): ViewTransform {
        val r = rotate(p.x * scale, -p.y * scale, rotationDeg)
        return copy(ox = canvasW / 2 - r.x, oy = canvasH / 2 - r.y)
    }

    /** Change rotation keeping the drawing point currently under
     *  ([centerX], [centerY]) pinned there, so turning the phone
     *  rotates the drawing around the screen centre instead of
     *  swinging it away. */
    fun withRotation(newRotationDeg: Double, centerX: Double, centerY: Double): ViewTransform {
        val anchor = screenToDrawing(centerX, centerY)
        val r = rotate(anchor.x * scale, -anchor.y * scale, newRotationDeg)
        return copy(
            rotationDeg = newRotationDeg,
            ox = centerX - r.x,
            oy = centerY - r.y,
        )
    }

    companion object {
        fun fit(
            bounds: Bounds,
            canvasW: Double,
            canvasH: Double,
            rotationDeg: Double = 0.0,
        ): ViewTransform {
            val w = max(bounds.width, 1e-9)
            val h = max(bounds.height, 1e-9)
            // Fit the ROTATED extent: in compass mode the drawing
            // is turned, so fitting the north-up width/height
            // left corners off-screen at most headings and the
            // fit button looked like it did nothing useful
            // (phone report 2026-12-28, compass on far from site).
            val rad = Math.toRadians(rotationDeg)
            val c = kotlin.math.abs(cos(rad))
            val sn = kotlin.math.abs(sin(rad))
            val rw = w * c + h * sn
            val rh = w * sn + h * c
            val s = min(canvasW / rw, canvasH / rh) * 0.95
            val centre = Pt(bounds.minX + w / 2, bounds.minY + h / 2)
            return ViewTransform(s, 0.0, 0.0, rotationDeg)
                .centeredOn(centre, canvasW, canvasH)
        }
    }
}

/**
 * Raster extent (wantW, wantH, bx, by in screen px) for the
 * offscreen drawing bitmap. In compass mode the bitmap must cover
 * the viewport at EVERY heading: a tall phone's viewport diagonal
 * is wider than width+55% margin, so the old margin left the
 * rotated corners outside the bitmap, the coverage check never
 * passed, and the render loop re-rasterised forever with the
 * "drawing…" pill flickering and the drawing disappearing
 * (v0.2.5 phone report). Covering the diagonal fixes coverage by
 * construction; pixel cap is applied by the caller via res.
 */
fun rasterExtent(
    canvasW: Double,
    canvasH: Double,
    marginFrac: Double,
    coverRotation: Boolean,
): DoubleArray {
    var wantW = canvasW * (1 + 2 * marginFrac)
    var wantH = canvasH * (1 + 2 * marginFrac)
    if (coverRotation) {
        val diag = hypot(canvasW, canvasH) * 1.12
        wantW = max(wantW, diag)
        wantH = max(wantH, diag)
    }
    return doubleArrayOf(
        wantW, wantH,
        (canvasW - wantW) / 2, (canvasH - wantH) / 2,
    )
}

/**
 * North-up raster offsets for a (possibly compass-rotated) view.
 * The bitmap is always rasterised north-up and rotated only by
 * the display matrix, so the raster offsets must place the
 * drawing point under the screen centre at the bitmap centre in
 * NORTH-UP layout. Passing the rotated view offsets straight to
 * the rasteriser placed every entity outside the bitmap at most
 * headings: the render log counted drawn entities, coverage
 * passed, yet the lines vanished until compass was turned off
 * and a north-up re-raster happened (v0.2.8 screen recording).
 */
fun northUpRasterOffset(
    view: ViewTransform,
    canvasW: Double,
    canvasH: Double,
): DoubleArray {
    val anchor = view.screenToDrawing(canvasW / 2, canvasH / 2)
    return doubleArrayOf(
        canvasW / 2 - anchor.x * view.scale,
        canvasH / 2 + anchor.y * view.scale,
    )
}

/**
 * True while a bitmap rasterised north-up at ([rasterScale],
 * [rasterOx], [rasterOy]) with top-left ([bx], [by]) and size
 * ([bmpW], [bmpH]) screen px still covers the whole viewport at
 * the current view, rotation included. Pure double math: the
 * previous form compared against a rect anchored at the (possibly
 * huge) view offset.
 */
fun bitmapCoversViewport(
    rasterScale: Double,
    rasterOx: Double,
    rasterOy: Double,
    bx: Double,
    by: Double,
    bmpW: Double,
    bmpH: Double,
    viewScale: Double,
    viewOx: Double,
    viewOy: Double,
    canvasW: Double,
    canvasH: Double,
    rotationDeg: Double,
): Boolean {
    val k = viewScale / rasterScale
    if (k < 0.75 || k > 1.3) return false
    val rad = Math.toRadians(-rotationDeg)
    val c = cos(rad)
    val sn = sin(rad)
    val corners = listOf(
        0.0 to 0.0, canvasW to 0.0, 0.0 to canvasH, canvasW to canvasH,
    )
    return corners.all { (cx, cy) ->
        val dx = cx - viewOx
        val dy = cy - viewOy
        // North-up screen position of this corner at raster time.
        val px = rasterOx + (dx * c - dy * sn) / k
        val py = rasterOy + (dx * sn + dy * c) / k
        px >= bx && px <= bx + bmpW && py >= by && py <= by + bmpH
    }
}

/**
 * Affine values (Android Matrix order) mapping bitmap pixels to
 * current screen coords. Computed directly in double precision:
 * building it as scale+translate+rotate about the view offset put
 * the rotation pivot millions of pixels away at deep zoom, and
 * float matrix math flung the bitmap off screen in compass mode.
 */
fun bitmapMatrixValues(
    rasterScale: Double,
    rasterOx: Double,
    rasterOy: Double,
    bx: Double,
    by: Double,
    res: Double,
    viewScale: Double,
    viewOx: Double,
    viewOy: Double,
    rotationDeg: Double,
): DoubleArray {
    val k = viewScale / rasterScale
    val rad = Math.toRadians(rotationDeg)
    val c = cos(rad)
    val sn = sin(rad)
    val a = k / res
    val dx = bx - rasterOx
    val dy = by - rasterOy
    return doubleArrayOf(
        a * c, -a * sn, viewOx + k * (dx * c - dy * sn),
        a * sn, a * c, viewOy + k * (dx * sn + dy * c),
        0.0, 0.0, 1.0,
    )
}

/** Normalise an angle to [0, 360). */
fun normalizeDeg(deg: Double): Double {
    var d = deg % 360.0
    if (d < 0) d += 360.0
    return d
}

/**
 * Circular low-pass smoothing for compass headings: raw phone
 * compass values jitter several degrees, and smoothing across the
 * 0/360 wrap must take the short way round.
 */
fun smoothHeadingDeg(prev: Double, next: Double, alpha: Double): Double {
    var diff = normalizeDeg(next - prev)
    if (diff > 180.0) diff -= 360.0
    return normalizeDeg(prev + diff * alpha.coerceIn(0.0, 1.0))
}

/** Where the GPS point sits relative to the drawing and the screen. */
sealed interface GpsVisibility {
    /** Dot is on screen: draw it at its screen position. */
    data object OnScreen : GpsVisibility

    /**
     * Dot is inside the drawing but outside the current viewport.
     * [edgeX]/[edgeY] is where to draw the direction indicator.
     */
    data class OffScreen(val edgeX: Double, val edgeY: Double) : GpsVisibility

    /**
     * Dot is outside the drawing bounds entirely (wrong calibration,
     * or the user is not on the drawn area yet). [distanceUnits] is
     * the drawing-unit distance to the nearest drawing edge.
     */
    data class OutsideDrawing(
        val edgeX: Double,
        val edgeY: Double,
        val distanceUnits: Double,
    ) : GpsVisibility
}

fun gpsVisibility(
    gpsDrawingPt: Pt,
    bounds: Bounds,
    view: ViewTransform,
    canvasW: Double,
    canvasH: Double,
    edgeMarginPx: Double = 44.0,
): GpsVisibility {
    val s = view.drawingToScreen(gpsDrawingPt)
    val insideDrawing = gpsDrawingPt.x in bounds.minX..bounds.maxX &&
        gpsDrawingPt.y in bounds.minY..bounds.maxY
    val onScreen = s.x in 0.0..canvasW && s.y in 0.0..canvasH
    if (insideDrawing && onScreen) return GpsVisibility.OnScreen
    val edgeX = s.x.coerceIn(edgeMarginPx, max(edgeMarginPx, canvasW - edgeMarginPx))
    val edgeY = s.y.coerceIn(edgeMarginPx, max(edgeMarginPx, canvasH - edgeMarginPx))
    if (insideDrawing) return GpsVisibility.OffScreen(edgeX, edgeY)
    val dx = when {
        gpsDrawingPt.x < bounds.minX -> bounds.minX - gpsDrawingPt.x
        gpsDrawingPt.x > bounds.maxX -> gpsDrawingPt.x - bounds.maxX
        else -> 0.0
    }
    val dy = when {
        gpsDrawingPt.y < bounds.minY -> bounds.minY - gpsDrawingPt.y
        gpsDrawingPt.y > bounds.maxY -> gpsDrawingPt.y - bounds.maxY
        else -> 0.0
    }
    return GpsVisibility.OutsideDrawing(edgeX, edgeY, hypot(dx, dy))
}

/** Whether a GPS fix may move the view, and why not when it may not. */
sealed interface FollowDecision {
    /** Centre the view on the GPS point. */
    data object Drag : FollowDecision

    /** Point already on screen: leave the view exactly as it is. */
    data object Stay : FollowDecision

    /**
     * Point is far from the drawing (or a huge jump from the
     * current view): the view must stay on the drawing; only the
     * distance banner and edge arrow may speak. [distanceUnits]
     * is the distance to the nearest robust-bounds edge (0 when
     * inside the bounds rectangle but far from the view).
     */
    data class BlockedFar(val distanceUnits: Double) : FollowDecision
}

/**
 * The single gate for every GPS-driven view move (auto follow and
 * the locate button alike). A fix NEVER moves the view unless the
 * point is within or near the robust drawing bounds; an automatic
 * follow additionally never makes a huge jump from the current
 * view, so a point inside the (mostly empty) bounds rectangle but
 * far from what is on screen cannot fling the drawing away.
 * Explicit locate may jump within/near the bounds because the
 * user asked to go to their point.
 *
 * Phone report 2026-12-28 (v0.2.7): far from the site, turning
 * GPS on made the drawing vanish and fit only worked with GPS
 * off — the locate tap centred unconditionally on the far point
 * and auto follow centred on any in-bounds-rectangle point.
 */
fun followDecision(
    gpsDrawingPt: Pt,
    robustBounds: Bounds,
    view: ViewTransform,
    canvasW: Double,
    canvasH: Double,
    explicit: Boolean,
): FollowDecision {
    val dx = when {
        gpsDrawingPt.x < robustBounds.minX -> robustBounds.minX - gpsDrawingPt.x
        gpsDrawingPt.x > robustBounds.maxX -> gpsDrawingPt.x - robustBounds.maxX
        else -> 0.0
    }
    val dy = when {
        gpsDrawingPt.y < robustBounds.minY -> robustBounds.minY - gpsDrawingPt.y
        gpsDrawingPt.y > robustBounds.maxY -> gpsDrawingPt.y - robustBounds.maxY
        else -> 0.0
    }
    val distToBounds = hypot(dx, dy)
    // "Near" the drawing: just outside its edge (standing at the
    // fence), scaled to the drawing but capped so a huge sheet
    // does not make kilometres away count as near.
    val nearMargin = min(
        250.0,
        max(50.0, 0.1 * max(robustBounds.width, robustBounds.height)),
    )
    if (distToBounds > nearMargin) return FollowDecision.BlockedFar(distToBounds)
    if (explicit) return FollowDecision.Drag
    val s = view.drawingToScreen(gpsDrawingPt)
    if (s.x in 0.0..canvasW && s.y in 0.0..canvasH) return FollowDecision.Stay
    // Auto follow follows a walking user: fixes arrive every
    // second, so the point is never legitimately many viewports
    // away. A jump beyond ~2 viewport diagonals is a far point
    // inside the bounds rectangle, not walking.
    val jumpPx = hypot(s.x - canvasW / 2, s.y - canvasH / 2)
    if (jumpPx > 2.0 * hypot(canvasW, canvasH)) {
        return FollowDecision.BlockedFar(distToBounds)
    }
    return FollowDecision.Drag
}

/**
 * True when drawing bounds already look like Egypt Red Belt grid
 * coordinates (EPSG:22992: false easting 615000, false northing
 * 810000; real site drawings in Egypt sit within a few hundred km of
 * that), so the GPS point can be placed with no manual offset. A
 * local 0-based drawing returns false: its offset cannot be guessed
 * and must never be faked.
 */
/** Stable log code for a binding decision (no coordinates). */
fun bindDecisionCode(full: Bounds, robust: Bounds): String = when {
    boundsLookLikeRedBelt(robust) && robust != full -> "auto-redbelt-robust"
    boundsLookLikeRedBelt(robust) -> "auto-redbelt"
    robust.width >= 100_000 || robust.height >= 100_000 -> "none-large-span"
    (robust.minX + robust.maxX) / 2 in 250_000.0..950_000.0 -> "none-off-grid"
    else -> "none-local"
}

fun boundsLookLikeRedBelt(bounds: Bounds): Boolean {
    val cx = (bounds.minX + bounds.maxX) / 2
    val cy = (bounds.minY + bounds.maxY) / 2
    return cx in 250_000.0..950_000.0 && cy in 500_000.0..1_150_000.0 &&
        bounds.width < 100_000 && bounds.height < 100_000
}
