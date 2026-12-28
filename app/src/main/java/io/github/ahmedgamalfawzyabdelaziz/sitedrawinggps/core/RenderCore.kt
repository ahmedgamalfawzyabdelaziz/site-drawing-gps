package io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core

import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

/**
 * Precomputed spatial index over a parsed drawing.
 *
 * The first real large drawing (a very large drawing) froze the
 * app with an ANR: every frame recomputed every entity bbox and
 * issued one drawPath per entity on the main thread. This index is
 * built once (on a background thread) so a render only touches the
 * entities intersecting the viewport, with bboxes, layer index and
 * colour already resolved.
 */
class EntityIndex(val drawing: DxfDrawing) {
    val entities: List<Entity> = drawing.entities
    val size: Int get() = entities.size

    /** Entity bbox as minX, minY, maxX, maxY per entity. */
    val bbox = FloatArray(entities.size * 4)
    val layerIndex = IntArray(entities.size)
    /** Layer colour as a packed ARGB int per entity. */
    val colorArgb = IntArray(entities.size)

    private val bounds: Bounds = drawing.bounds ?: Bounds(0.0, 0.0, 1.0, 1.0)
    private val cols = 96
    private val rows = 96
    private val cells: Array<MutableList<Int>> =
        Array(cols * rows) { mutableListOf() }
    /** Entities spanning too many cells; checked on every query. */
    private val large = mutableListOf<Int>()

    init {
        val layerPos = HashMap<String, Int>(drawing.layers.size * 2)
        drawing.layers.forEachIndexed { i, layer -> layerPos[layer.name] = i }
        val cellW = max(bounds.width, 1e-9) / cols
        val cellH = max(bounds.height, 1e-9) / rows
        entities.forEachIndexed { i, e ->
            var minX = Double.MAX_VALUE
            var minY = Double.MAX_VALUE
            var maxX = -Double.MAX_VALUE
            var maxY = -Double.MAX_VALUE
            for (p in e.points) {
                if (p.x < minX) minX = p.x
                if (p.x > maxX) maxX = p.x
                if (p.y < minY) minY = p.y
                if (p.y > maxY) maxY = p.y
            }
            if (e.points.isEmpty()) {
                minX = 0.0; minY = 0.0; maxX = 0.0; maxY = 0.0
            }
            bbox[i * 4] = minX.toFloat()
            bbox[i * 4 + 1] = minY.toFloat()
            bbox[i * 4 + 2] = maxX.toFloat()
            bbox[i * 4 + 3] = maxY.toFloat()
            val li = layerPos[e.layer] ?: -1
            layerIndex[i] = li
            colorArgb[i] = (when {
                e.colorArgb != 0L -> e.colorArgb
                li >= 0 -> drawing.layers[li].colorArgb
                else -> 0xFFE8E8ED
            }).toInt()

            val cx0 = ((minX - bounds.minX) / cellW).toInt().coerceIn(0, cols - 1)
            val cx1 = ((maxX - bounds.minX) / cellW).toInt().coerceIn(0, cols - 1)
            val cy0 = ((minY - bounds.minY) / cellH).toInt().coerceIn(0, rows - 1)
            val cy1 = ((maxY - bounds.minY) / cellH).toInt().coerceIn(0, rows - 1)
            if ((cx1 - cx0 + 1) * (cy1 - cy0 + 1) > 64) {
                large.add(i)
            } else {
                for (cy in cy0..cy1) {
                    for (cx in cx0..cx1) cells[cy * cols + cx].add(i)
                }
            }
        }
    }

    fun intersects(i: Int, view: Bounds): Boolean =
        bbox[i * 4 + 2] >= view.minX && bbox[i * 4] <= view.maxX &&
            bbox[i * 4 + 3] >= view.minY && bbox[i * 4 + 1] <= view.maxY

    /**
     * Indices of entities whose bbox intersects [view], each once.
     * Safe to call from a background thread; allocates its own
     * visited set so overlapping renders cannot corrupt each other.
     */
    fun query(view: Bounds): List<Int> {
        val cellW = max(bounds.width, 1e-9) / cols
        val cellH = max(bounds.height, 1e-9) / rows
        val cx0 = ((view.minX - bounds.minX) / cellW).toInt().coerceIn(0, cols - 1)
        val cx1 = ((view.maxX - bounds.minX) / cellW).toInt().coerceIn(0, cols - 1)
        val cy0 = ((view.minY - bounds.minY) / cellH).toInt().coerceIn(0, rows - 1)
        val cy1 = ((view.maxY - bounds.minY) / cellH).toInt().coerceIn(0, rows - 1)
        val seen = BooleanArray(entities.size)
        val out = ArrayList<Int>()
        fun consider(i: Int) {
            if (!seen[i] && intersects(i, view)) {
                seen[i] = true
                out.add(i)
            }
        }
        for (cy in cy0..cy1) {
            for (cx in cx0..cx1) {
                for (i in cells[cy * cols + cx]) consider(i)
            }
        }
        for (i in large) consider(i)
        return out
    }
}

/** Level-of-detail decisions at a given zoom, in screen pixels. */
object Lod {
    /**
     * Whether an entity is worth drawing at this zoom. Text smaller
     * than ~7px is illegible mush and the most expensive thing to
     * rasterise; geometry under a pixel cannot be seen either. Both
     * reappear as soon as the user zooms in.
     */
    fun visible(type: String, screenW: Double, screenH: Double, textHeightPx: Double): Boolean =
        when (type) {
            "text" -> textHeightPx >= 7.0
            "point" -> true
            else -> max(screenW, screenH) >= 0.8
        }

    /**
     * Drop polyline points closer than [minDist] (drawing units) to
     * the last kept point; always keeps first and last. At fit-zoom
     * this collapses dense tessellated arcs to what the screen can
     * actually show.
     */
    fun simplify(points: List<Pt>, minDist: Double): List<Pt> {
        if (points.size <= 2 || minDist <= 0.0) return points
        val out = ArrayList<Pt>(points.size)
        out.add(points.first())
        for (i in 1 until points.size - 1) {
            val p = points[i]
            val last = out.last()
            if (hypot(p.x - last.x, p.y - last.y) >= minDist) out.add(p)
        }
        out.add(points.last())
        return out
    }
}
