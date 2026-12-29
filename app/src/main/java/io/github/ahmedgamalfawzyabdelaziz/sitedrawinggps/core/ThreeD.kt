package io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Manual two-finger twist + perspective tilt ("3D") math (v0.4.0).
 *
 * Honest scope: the drawing is a 2D sheet. Tilt mode is a
 * perspective projection of that sheet (like car navigation),
 * and closed footprints can be extruded into simple blocks with
 * an ASSUMED height — the sheet carries no real heights, and the
 * UI says so. Nothing here invents survey data.
 */

/** Signed twist angle (degrees) between two finger pairs. */
fun twistDeltaDeg(
    prevAx: Double, prevAy: Double, prevBx: Double, prevBy: Double,
    curAx: Double, curAy: Double, curBx: Double, curBy: Double,
): Double {
    val prev = atan2(prevBy - prevAy, prevBx - prevAx)
    val cur = atan2(curBy - curAy, curBx - curAx)
    var diff = Math.toDegrees(cur - prev)
    while (diff > 180.0) diff -= 360.0
    while (diff < -180.0) diff += 360.0
    // Fingers almost touching: angle is noise, not a twist.
    if (hypot(prevBx - prevAx, prevBy - prevAy) < 24.0 ||
        hypot(curBx - curAx, curBy - curAy) < 24.0
    ) {
        return 0.0
    }
    return diff
}

/** Normalise a view rotation to (-180, 180]. */
fun normalizeRotDeg(deg: Double): Double {
    var d = deg % 360.0
    if (d > 180.0) d -= 360.0
    if (d <= -180.0) d += 360.0
    return d
}

/**
 * Trapezoid corners (TL, TR, BR, BL) the plane rect maps to at
 * [pitchDeg] tilt. Top edge is compressed toward a horizon,
 * bottom edge widens — the car-navigation look. Pitch 0 = rect.
 */
fun tiltCorners(
    canvasW: Double,
    canvasH: Double,
    pitchDeg: Double,
): Array<Pt> {
    val t = (pitchDeg / 60.0).coerceIn(0.0, 1.0)
    val horizonY = canvasH * 0.30 * t
    val insetX = canvasW * 0.24 * t
    val widenX = canvasW * 0.10 * t
    return arrayOf(
        Pt(insetX, horizonY),
        Pt(canvasW - insetX, horizonY),
        Pt(canvasW + widenX, canvasH),
        Pt(-widenX, canvasH),
    )
}

/**
 * Homography coefficients mapping plane rect (0,0)-(W,H) onto
 * [tiltCorners]. Returned as 9 values in Android Matrix order
 * (a b c / d e f / g h 1) so the caller can concat it directly,
 * and [tiltProject]/[tiltInverse] use the same coefficients for
 * taps and overlays — one transform, no drift between what is
 * seen and what is tapped.
 */
fun tiltHomography(
    canvasW: Double,
    canvasH: Double,
    pitchDeg: Double,
): DoubleArray {
    val src = arrayOf(
        Pt(0.0, 0.0), Pt(canvasW, 0.0),
        Pt(canvasW, canvasH), Pt(0.0, canvasH),
    )
    val dst = tiltCorners(canvasW, canvasH, pitchDeg)
    return homography(src, dst)
}

fun tiltInverseHomography(
    canvasW: Double,
    canvasH: Double,
    pitchDeg: Double,
): DoubleArray {
    val src = arrayOf(
        Pt(0.0, 0.0), Pt(canvasW, 0.0),
        Pt(canvasW, canvasH), Pt(0.0, canvasH),
    )
    val dst = tiltCorners(canvasW, canvasH, pitchDeg)
    return homography(dst, src)
}

/** Apply homography [m] (Android Matrix order) to a point. */
fun applyHomography(m: DoubleArray, x: Double, y: Double): Pt {
    val w = m[6] * x + m[7] * y + 1.0
    return Pt(
        (m[0] * x + m[1] * y + m[2]) / w,
        (m[3] * x + m[4] * y + m[5]) / w,
    )
}

private fun homography(src: Array<Pt>, dst: Array<Pt>): DoubleArray {
    // Solve the 8x8 system for a..h with i=1 (Gaussian elimination
    // with partial pivoting; inputs are viewport-sized, well
    // conditioned).
    val n = 8
    val a = Array(n) { DoubleArray(n + 1) }
    for (i in 0 until 4) {
        val (x, y) = src[i]
        val (u, v) = dst[i]
        a[2 * i] = doubleArrayOf(x, y, 1.0, 0.0, 0.0, 0.0, -u * x, -u * y, u)
        a[2 * i + 1] = doubleArrayOf(0.0, 0.0, 0.0, x, y, 1.0, -v * x, -v * y, v)
    }
    for (col in 0 until n) {
        var pivot = col
        for (r in col + 1 until n) {
            if (abs(a[r][col]) > abs(a[pivot][col])) pivot = r
        }
        val tmp = a[col]; a[col] = a[pivot]; a[pivot] = tmp
        val d = a[col][col]
        for (r in 0 until n) {
            if (r == col) continue
            val f = a[r][col] / d
            if (f == 0.0) continue
            for (c in col..n) a[r][c] -= f * a[col][c]
        }
    }
    return DoubleArray(9) { i -> if (i < 8) a[i][8] / a[i][i] else 1.0 }
}

/** One extrudable closed footprint with its assumed height. */
data class Extrusion(val entityIndex: Int, val heightUnits: Double)

/**
 * Closed polygons worth extruding in 3D mode, largest first,
 * capped so a huge sheet cannot melt the frame: only simple
 * closed shapes (plots/buildings), never text/points, height
 * assumed from footprint size and capped. The caller further
 * culls to the viewport and a per-frame cap.
 */
fun extrusionCandidates(
    entities: List<Entity>,
    sheet: Bounds? = null,
    maxCount: Int = 400,
): List<Extrusion> {
    val out = ArrayList<Extrusion>()
    entities.forEachIndexed { i, e ->
        if (!e.closed || e.points.size < 3 || e.points.size > 80) {
            return@forEachIndexed
        }
        if (e.type == "text" || e.type == "point") return@forEachIndexed
        var area2 = 0.0
        var minX = Double.MAX_VALUE; var maxX = -Double.MAX_VALUE
        var minY = Double.MAX_VALUE; var maxY = -Double.MAX_VALUE
        for (j in e.points.indices) {
            val p = e.points[j]
            val q = e.points[(j + 1) % e.points.size]
            area2 += p.x * q.y - q.x * p.y
            minX = min(minX, p.x); maxX = max(maxX, p.x)
            minY = min(minY, p.y); maxY = max(maxY, p.y)
        }
        val area = abs(area2) / 2.0
        val w = maxX - minX
        val h = maxY - minY
        // Skip slivers and sheet-sized frames (borders/title
        // blocks extruded would bury the whole drawing).
        if (area <= 0.0 || min(w, h) <= 0.0) return@forEachIndexed
        if (max(w, h) / min(w, h) > 12.0) return@forEachIndexed
        if (sheet != null && w > sheet.width * 0.6 &&
            h > sheet.height * 0.6
        ) {
            return@forEachIndexed
        }
        // Tiny closed details (fixtures, symbols) extruded at
        // zoom become noise stacked inside real footprints.
        if (area < 25.0) return@forEachIndexed
        val height = (sqrt(area) * 0.16).coerceIn(1.0, 30.0)
        out.add(Extrusion(i, height))
    }
    out.sortByDescending { it.heightUnits }
    return if (out.size > maxCount) out.subList(0, maxCount) else out
}

/** A footprint already projected to screen (tilt applied). */
data class ExtrusionScreen(
    val entityIndex: Int,
    val base: List<Pt>,
    val heightUnits: Double,
)

/** One block cleared to paint, far-to-near order. */
data class ExtrusionBlock(
    val entityIndex: Int,
    val base: List<Pt>,
    val heightPx: Double,
    val centreY: Double,
)

/**
 * Decide which footprints actually extrude at this zoom
 * (v0.4.1 phone report: zooming in a little made blocks break
 * into each other). Causes fixed here, all in screen space:
 * - every nested closed shape (plot + building + rooms) was
 *   extruded translucently on top of the others;
 * - height had a 5px floor / 150px cap, so it stopped being
 *   proportional to the footprint as zoom changed;
 * - shapes bigger than the screen still extruded, their walls
 *   burying the view when zoomed inside them;
 * - the per-frame cap kept the FARTHEST blocks after sorting.
 * Height stays in world units (proportional to zoom) with a
 * cap relative to the footprint and the screen, nested and
 * near-duplicate footprints are suppressed keeping the
 * largest, and painting order is far-to-near.
 */
fun planExtrusions(
    items: List<ExtrusionScreen>,
    viewScale: Double,
    canvasW: Double,
    canvasH: Double,
    maxBlocks: Int = 60,
): List<ExtrusionBlock> {
    data class Cand(
        val item: ExtrusionScreen,
        val minX: Double, val maxX: Double,
        val minY: Double, val maxY: Double,
        val heightPx: Double,
    ) {
        val w get() = maxX - minX
        val h get() = maxY - minY
        val area get() = w * h
        val cx get() = (minX + maxX) / 2.0
        val cy get() = (minY + maxY) / 2.0
    }
    val cands = ArrayList<Cand>()
    for (item in items) {
        if (item.base.size < 3) continue
        val minX = item.base.minOf { it.x }
        val maxX = item.base.maxOf { it.x }
        val minY = item.base.minOf { it.y }
        val maxY = item.base.maxOf { it.y }
        if (maxX < 0.0 || minX > canvasW ||
            maxY < 0.0 || minY > canvasH
        ) {
            continue
        }
        val w = maxX - minX
        val h = maxY - minY
        // Too small to read as a block at this zoom, or so big
        // the user is zoomed inside it: flat drawing only.
        if (w < 36.0 || w > canvasW * 1.15 || h > canvasH * 1.15) {
            continue
        }
        val rawHeight = item.heightUnits * viewScale * 0.5
        val heightPx = min(
            rawHeight,
            min(canvasH * 0.22, w * 0.45 + 24.0),
        )
        if (heightPx < 3.0) continue
        cands.add(Cand(item, minX, maxX, minY, maxY, heightPx))
    }
    // Largest first; suppress anything nested inside, or
    // near-duplicating, an already accepted footprint.
    cands.sortByDescending { it.area }
    val accepted = ArrayList<Cand>()
    for (c in cands) {
        if (accepted.size >= maxBlocks) break
        val suppressed = accepted.any { a ->
            val nested = c.cx >= a.minX && c.cx <= a.maxX &&
                c.cy >= a.minY && c.cy <= a.maxY &&
                c.area < a.area * 0.85
            val ix = max(0.0, min(c.maxX, a.maxX) - max(c.minX, a.minX))
            val iy = max(0.0, min(c.maxY, a.maxY) - max(c.minY, a.minY))
            val overlap = ix * iy
            val dup = overlap > 0.6 * min(c.area, a.area)
            nested || dup
        }
        if (!suppressed) accepted.add(c)
    }
    // Painter order: far (small screen Y) first, near last.
    accepted.sortBy { it.cy }
    return accepted.map {
        ExtrusionBlock(it.item.entityIndex, it.item.base, it.heightPx, it.cy)
    }
}
