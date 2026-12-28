package io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Element pick/identify, AutoCAD-style: tap near a drawn entity
 * and learn its layer/type, hide its layer, or hide just it.
 * Pure geometry in drawing units, unit-tested; the caller converts
 * the tap through the current view transform (zoom/rotation
 * included) and passes a screen-sized tolerance in drawing units.
 */

/** Arabic display name for a parsed entity type. */
fun entityTypeArabic(e: Entity): String = when (e.type) {
    "line" -> "خط"
    "polyline" -> if (e.closed) "مضلع مغلق" else "خط متعدد"
    "circle" -> "دائرة"
    "arc" -> "قوس"
    "ellipse" -> "قطع ناقص"
    "text" -> "نص"
    "point" -> "نقطة"
    "solid" -> "مساحة مصمتة"
    "spline" -> "منحنى"
    else -> e.type
}

private fun segmentDistance(p: Pt, a: Pt, b: Pt): Double {
    val dx = b.x - a.x
    val dy = b.y - a.y
    val len2 = dx * dx + dy * dy
    if (len2 == 0.0) return hypot(p.x - a.x, p.y - a.y)
    val t = (((p.x - a.x) * dx + (p.y - a.y) * dy) / len2).coerceIn(0.0, 1.0)
    return hypot(p.x - (a.x + t * dx), p.y - (a.y + t * dy))
}

/** True when [p] is inside the (closed) polygon [pts]. */
fun pointInPolygon(p: Pt, pts: List<Pt>): Boolean {
    if (pts.size < 3) return false
    var inside = false
    var j = pts.size - 1
    for (i in pts.indices) {
        val a = pts[i]
        val b = pts[j]
        if ((a.y > p.y) != (b.y > p.y)) {
            val xAtY = a.x + (p.y - a.y) / (b.y - a.y) * (b.x - a.x)
            if (p.x < xAtY) inside = !inside
        }
        j = i
    }
    return inside
}

/**
 * Distance from [p] to the entity's drawn geometry: edges for
 * lines/polylines/circles/arcs (already tessellated), the text
 * box for text, the anchor for points. Inside a solid counts 0.
 */
fun entityDistance(e: Entity, p: Pt): Double {
    if (e.points.isEmpty()) return Double.MAX_VALUE
    return when (e.type) {
        "point" -> hypot(p.x - e.points[0].x, p.y - e.points[0].y)
        "text" -> textDistance(e, p)
        else -> {
            var best = Double.MAX_VALUE
            val n = e.points.size
            val segments = if (e.closed && n > 2) n else n - 1
            for (i in 0 until segments) {
                val d = segmentDistance(p, e.points[i], e.points[(i + 1) % n])
                if (d < best) best = d
            }
            if (n == 1) {
                best = hypot(p.x - e.points[0].x, p.y - e.points[0].y)
            }
            if (e.type == "solid" && pointInPolygon(p, e.points)) 0.0 else best
        }
    }
}

/** Distance to the rotated text box (anchor = baseline start). */
private fun textDistance(e: Entity, p: Pt): Double {
    val anchor = e.points[0]
    val h = max(e.height, 1e-9)
    val w = max(1, e.text?.length ?: 1) * h * 0.62
    val rad = Math.toRadians(-e.rotation)
    val dx = p.x - anchor.x
    val dy = p.y - anchor.y
    val lx = dx * cos(rad) - dy * sin(rad)
    val ly = dx * sin(rad) + dy * cos(rad)
    val ox = max(0.0, max(-lx, lx - w))
    val oy = max(0.0, max(-ly, ly - h))
    return hypot(ox, oy)
}

/**
 * Index of the entity a tap at [p] picks, or null on a miss.
 * Nearest drawn geometry within [tolerance] wins; failing that,
 * the smallest closed shape containing the tap (tapping inside a
 * plot square picks the square, like the user asked), so a huge
 * boundary polygon never swallows a tap meant for a line on it.
 * [candidates] limits the scan (spatial index); [eligible]
 * excludes hidden layers / hidden elements.
 */
fun pickEntity(
    entities: List<Entity>,
    candidates: Collection<Int>?,
    p: Pt,
    tolerance: Double,
    eligible: (Int) -> Boolean = { true },
): Int? {
    var best: Int? = null
    var bestDist = tolerance
    var container: Int? = null
    var containerArea = Double.MAX_VALUE
    fun consider(i: Int) {
        if (i !in entities.indices || !eligible(i)) return
        val e = entities[i]
        if (e.points.isEmpty()) return
        val d = entityDistance(e, p)
        if (d <= bestDist) {
            bestDist = d
            best = i
            return
        }
        if (e.closed && e.points.size >= 3 && pointInPolygon(p, e.points)) {
            val area = abs(Measure.polygonArea(e.points))
            if (area > 0 && area < containerArea) {
                containerArea = area
                container = i
            }
        }
    }
    if (candidates != null) {
        for (i in candidates) consider(i)
    } else {
        for (i in entities.indices) consider(i)
    }
    return best ?: container
}

/** Bbox of an entity, for highlight drawing. */
fun entityBounds(e: Entity): Bounds? {
    if (e.points.isEmpty()) return null
    var minX = Double.MAX_VALUE
    var minY = Double.MAX_VALUE
    var maxX = -Double.MAX_VALUE
    var maxY = -Double.MAX_VALUE
    for (p in e.points) {
        minX = min(minX, p.x); minY = min(minY, p.y)
        maxX = max(maxX, p.x); maxY = max(maxY, p.y)
    }
    if (e.type == "text") {
        val h = max(e.height, 0.0)
        maxX += max(1, e.text?.length ?: 1) * h * 0.62
        maxY += h
    }
    return Bounds(minX, minY, maxX, maxY)
}
