package io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core

import java.util.PriorityQueue
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

/**
 * Walking route along the drawing's own road lines (v0.5.0).
 *
 * The straight stakeout line cut through buildings (phone
 * report); the user walks roads. A routable graph is built
 * from the linework of user-chosen road layer(s): segments are
 * split at intersections so crossing roads connect, endpoints
 * within a snap tolerance merge, and A* finds the path between
 * the GPS point and the target snapped onto the nearest road
 * segment. Honest limits: route quality is exactly the drawing
 * linework's connectivity — a gap in the road lines is a gap
 * in the graph, and the caller must say so and fall back to
 * the straight line, never invent a path.
 */

private val ROAD_NAME_HINTS = listOf(
    "road", "street", "centerline", "centreline", "center line",
    "centre line", "axis", "طريق", "شارع", "محور", "طرق", "شوارع",
)

/**
 * Layers that look like roads, best first: name hints win,
 * then total open-linework length. Used only to SUGGEST; the
 * user picks the road layer(s) and the choice is remembered
 * per drawing.
 */
fun suggestRoadLayers(entities: List<Entity>, limit: Int = 6): List<String> {
    val lengthByLayer = HashMap<String, Double>()
    for (e in entities) {
        if (e.type == "text" || e.type == "point" || e.points.size < 2) continue
        var len = 0.0
        for (i in 1 until e.points.size) {
            len += hypot(
                e.points[i].x - e.points[i - 1].x,
                e.points[i].y - e.points[i - 1].y,
            )
        }
        if (len > 0) lengthByLayer[e.layer] = (lengthByLayer[e.layer] ?: 0.0) + len
    }
    return lengthByLayer.entries
        .sortedWith(
            compareByDescending<Map.Entry<String, Double>> { entry ->
                val name = entry.key.lowercase()
                ROAD_NAME_HINTS.any { name.contains(it) }
            }.thenByDescending { it.value },
        )
        .take(limit)
        .map { it.key }
}

/** Layers whose name alone says "road" — safe auto-suggestion. */
fun roadLayersByName(layerNames: Collection<String>): List<String> =
    layerNames.filter { name ->
        val lower = name.lowercase()
        ROAD_NAME_HINTS.any { lower.contains(it) }
    }

class RoadGraph internal constructor(
    internal val nodes: List<Pt>,
    internal val adjacency: List<List<Pair<Int, Double>>>,
    /** Original (pre-split) segments, for snapping GPS/target. */
    internal val segments: List<Pair<Pt, Pt>>,
    /** Split sub-segments as node index pairs. */
    internal val edges: List<Pair<Int, Int>>,
    val truncated: Boolean,
) {
    val nodeCount: Int get() = nodes.size
    val segmentCount: Int get() = segments.size
}

private data class Seg(val a: Pt, val b: Pt)

/**
 * Build the road graph from [layers] linework. [snapTol] merges
 * endpoints/intersections closer than this (drawing units).
 * Bounded: at most [maxSegments] input segments (longest kept),
 * intersection search via a uniform grid.
 */
fun buildRoadGraph(
    entities: List<Entity>,
    layers: Set<String>,
    snapTol: Double,
    maxSegments: Int = 30_000,
): RoadGraph {
    val raw = ArrayList<Seg>()
    for (e in entities) {
        if (e.layer !in layers) continue
        if (e.type == "text" || e.type == "point" || e.points.size < 2) continue
        val pts = e.points
        val n = if (e.closed) pts.size else pts.size - 1
        for (i in 0 until n) {
            val a = pts[i]
            val b = pts[(i + 1) % pts.size]
            if (hypot(b.x - a.x, b.y - a.y) > 1e-9) raw.add(Seg(a, b))
        }
    }
    var truncated = false
    val segs = if (raw.size > maxSegments) {
        truncated = true
        raw.sortedByDescending { hypot(it.b.x - it.a.x, it.b.y - it.a.y) }
            .take(maxSegments)
    } else {
        raw
    }
    if (segs.isEmpty()) {
        return RoadGraph(emptyList(), emptyList(), emptyList(), emptyList(), truncated)
    }

    // Split points per segment: parameter t in (0,1).
    val splits = Array(segs.size) { sortedSetOf<Double>() }
    // Uniform grid over segment bounding boxes for pair tests.
    var minX = Double.MAX_VALUE; var minY = Double.MAX_VALUE
    var maxX = -Double.MAX_VALUE; var maxY = -Double.MAX_VALUE
    for (s in segs) {
        minX = min(minX, min(s.a.x, s.b.x)); maxX = max(maxX, max(s.a.x, s.b.x))
        minY = min(minY, min(s.a.y, s.b.y)); maxY = max(maxY, max(s.a.y, s.b.y))
    }
    val span = max(maxX - minX, maxY - minY).coerceAtLeast(1e-9)
    val cell = span / 128.0
    val grid = HashMap<Long, MutableList<Int>>()
    fun cellKey(cx: Int, cy: Int): Long =
        (cx.toLong() shl 32) or (cy.toLong() and 0xFFFFFFFFL)
    segs.forEachIndexed { idx, s ->
        // Bbox expanded by snapTol so near-touching (not quite
        // intersecting) segment pairs still get tested (v0.5.1).
        val x0 = floor((min(s.a.x, s.b.x) - snapTol - minX) / cell).toInt()
        val x1 = floor((max(s.a.x, s.b.x) + snapTol - minX) / cell).toInt()
        val y0 = floor((min(s.a.y, s.b.y) - snapTol - minY) / cell).toInt()
        val y1 = floor((max(s.a.y, s.b.y) + snapTol - minY) / cell).toInt()
        for (cx in x0..x1) for (cy in y0..y1) {
            grid.getOrPut(cellKey(cx, cy)) { ArrayList() }.add(idx)
        }
    }
    val tested = HashSet<Long>()
    for (bucket in grid.values) {
        for (i in bucket.indices) for (j in i + 1 until bucket.size) {
            val a = bucket[i]; val b = bucket[j]
            val key = (min(a, b).toLong() shl 32) or max(a, b).toLong()
            if (!tested.add(key)) continue
            val hit = segmentIntersection(segs[a], segs[b])
            if (hit != null) {
                if (hit.first > 1e-9 && hit.first < 1 - 1e-9) splits[a].add(hit.first)
                if (hit.second > 1e-9 && hit.second < 1 - 1e-9) splits[b].add(hit.second)
            } else {
                // No true intersection: still connect when an
                // endpoint nearly touches the other segment, or
                // collinear segments overlap on the same axis
                // (v0.5.1 audit: false «لا يوجد طريق متصل» with
                // the road drawn in front of the user). Splitting
                // at the projection lets node merging within
                // snapTol join the pieces.
                addNearTouchSplits(segs[a], segs[b], snapTol, splits[b])
                addNearTouchSplits(segs[b], segs[a], snapTol, splits[a])
            }
        }
    }

    // Nodes merged within snapTol via quantized buckets.
    val nodes = ArrayList<Pt>()
    val nodeBuckets = HashMap<Long, MutableList<Int>>()
    val tol = snapTol.coerceAtLeast(1e-9)
    fun nodeFor(p: Pt): Int {
        val cx = floor(p.x / tol).toInt()
        val cy = floor(p.y / tol).toInt()
        for (dx in -1..1) for (dy in -1..1) {
            val bucket = nodeBuckets[cellKey(cx + dx, cy + dy)] ?: continue
            for (idx in bucket) {
                val q = nodes[idx]
                if (hypot(q.x - p.x, q.y - p.y) <= tol) return idx
            }
        }
        val idx = nodes.size
        nodes.add(p)
        nodeBuckets.getOrPut(cellKey(cx, cy)) { ArrayList() }.add(idx)
        return idx
    }

    val adjacencySets = ArrayList<MutableMap<Int, Double>>()
    fun ensureAdj(idx: Int) {
        while (adjacencySets.size <= idx) adjacencySets.add(HashMap())
    }
    val edges = ArrayList<Pair<Int, Int>>()
    fun addEdge(u: Int, v: Int) {
        if (u == v) return
        ensureAdj(max(u, v))
        val w = hypot(nodes[u].x - nodes[v].x, nodes[u].y - nodes[v].y)
        val prev = adjacencySets[u][v]
        if (prev == null || w < prev) {
            adjacencySets[u][v] = w
            adjacencySets[v][u] = w
            edges.add(u to v)
        }
    }
    segs.forEachIndexed { idx, s ->
        val ts = ArrayList<Double>()
        ts.add(0.0); ts.addAll(splits[idx]); ts.add(1.0)
        var prevNode = -1
        for (t in ts) {
            val p = Pt(
                s.a.x + (s.b.x - s.a.x) * t,
                s.a.y + (s.b.y - s.a.y) * t,
            )
            val node = nodeFor(p)
            if (prevNode >= 0) addEdge(prevNode, node)
            prevNode = node
        }
    }
    ensureAdj(nodes.size - 1)
    val adjacency = adjacencySets.map { map ->
        map.entries.map { it.key to it.value }
    }
    return RoadGraph(
        nodes, adjacency,
        segs.map { it.a to it.b },
        edges, truncated,
    )
}

/** Intersection parameters (t on a, u on b), or null. */
private fun segmentIntersection(a: Seg, b: Seg): Pair<Double, Double>? {
    val d1x = a.b.x - a.a.x; val d1y = a.b.y - a.a.y
    val d2x = b.b.x - b.a.x; val d2y = b.b.y - b.a.y
    val denom = d1x * d2y - d1y * d2x
    if (abs(denom) < 1e-12) return null // parallel/collinear
    val ex = b.a.x - a.a.x; val ey = b.a.y - a.a.y
    val t = (ex * d2y - ey * d2x) / denom
    val u = (ex * d1y - ey * d1x) / denom
    if (t < -1e-9 || t > 1 + 1e-9 || u < -1e-9 || u > 1 + 1e-9) return null
    return t.coerceIn(0.0, 1.0) to u.coerceIn(0.0, 1.0)
}

/**
 * Split [onto] where an endpoint of [from] projects within
 * [tol] of it — near-touching T junctions and collinear
 * overlaps both reduce to this. Endpoints projecting outside
 * the segment interior are left to node merging.
 */
private fun addNearTouchSplits(
    from: Seg,
    onto: Seg,
    tol: Double,
    splits: MutableSet<Double>,
) {
    val dx = onto.b.x - onto.a.x
    val dy = onto.b.y - onto.a.y
    val len2 = dx * dx + dy * dy
    if (len2 < 1e-18) return
    for (p in listOf(from.a, from.b)) {
        val t = ((p.x - onto.a.x) * dx + (p.y - onto.a.y) * dy) / len2
        if (t <= 1e-9 || t >= 1 - 1e-9) continue
        val qx = onto.a.x + dx * t
        val qy = onto.a.y + dy * t
        if (hypot(p.x - qx, p.y - qy) <= tol) splits.add(t)
    }
}

data class RouteResult(
    /** Polyline GPS -> road -> ... -> target, drawing units. */
    val points: List<Pt>,
    /** Length along the route (road part + snap legs). */
    val lengthUnits: Double,
    /** Straight-line distance, for comparison/fallback text. */
    val straightUnits: Double,
    /** Distance from GPS to the first real turn, if any. */
    val nextTurnDistanceUnits: Double?,
    /** -1 left, 0 straight-ish, +1 right at that turn. */
    val nextTurnDirection: Int,
    /** Straight leg GPS -> road (not on a road), units. */
    val startLegUnits: Double = 0.0,
    /** Straight leg road -> target (not on a road), units. */
    val endLegUnits: Double = 0.0,
    /** Length actually along road lines, units. */
    val roadLengthUnits: Double = 0.0,
    /** Where the start straight leg meets the road. */
    val startSnapPoint: Pt? = null,
    /** Where the road part ends before the final leg. */
    val endSnapPoint: Pt? = null,
)

/**
 * Route recompute throttle (v0.5.1): GPS fixes arrive ~1/sec;
 * a full A* + log line every fix is waste. Recompute only
 * when the target/layers key changed, 5s passed, or the user
 * moved at least 10m since the last compute.
 */
fun shouldRecomputeRoute(
    sameKey: Boolean,
    lastComputeMs: Long,
    nowMs: Long,
    movedUnits: Double,
    metresPerUnit: Double,
): Boolean {
    if (!sameKey || lastComputeMs <= 0L) return true
    if (nowMs - lastComputeMs >= 5_000L) return true
    return movedUnits * metresPerUnit >= 10.0
}

/**
 * A* route from [from] to [to] along [graph]. Null when the
 * graph is empty or the snapped points sit on disconnected
 * road pieces — the caller falls back honestly.
 */
fun findRoute(
    graph: RoadGraph,
    from: Pt,
    to: Pt,
    maxSnapUnits: Double = Double.POSITIVE_INFINITY,
): RouteResult? {
    if (graph.nodes.isEmpty() || graph.segments.isEmpty()) return null
    val straight = hypot(to.x - from.x, to.y - from.y)
    val startSnap = snapToGraph(graph, from) ?: return null
    val endSnap = snapToGraph(graph, to) ?: return null
    // Snap legs are straight lines, possibly through buildings:
    // cap them and always report them (v0.5.1 audit) instead of
    // labelling the whole route "on road".
    if (startSnap.dist > maxSnapUnits || endSnap.dist > maxSnapUnits) {
        return null
    }

    // Virtual start/end connect to both endpoints of their
    // snapped sub-segment with along-road weights.
    val n = graph.nodes.size
    val start = n
    val goal = n + 1
    // Same sub-segment: both snap points split that segment,
    // so the route runs directly along it between them.
    // Linking only to the segment endpoints looped to the far
    // end and back (v0.5.2 audit: segment 100, user at 40,
    // target at 60, route claimed 100 instead of 20).
    val sameEdgeDirect: Double? =
        if ((startSnap.edgeU == endSnap.edgeU && startSnap.edgeV == endSnap.edgeV) ||
            (startSnap.edgeU == endSnap.edgeV && startSnap.edgeV == endSnap.edgeU)
        ) {
            val startPos = startSnap.t * startSnap.segLen
            val endPos = if (endSnap.edgeU == startSnap.edgeU) {
                endSnap.t * endSnap.segLen
            } else {
                (1.0 - endSnap.t) * endSnap.segLen
            }
            abs(endPos - startPos)
        } else {
            null
        }
    fun neighbours(u: Int): List<Pair<Int, Double>> = when (u) {
        start -> if (sameEdgeDirect != null) {
            startSnap.links + (goal to sameEdgeDirect)
        } else {
            startSnap.links
        }
        goal -> emptyList()
        else -> {
            val base = graph.adjacency.getOrElse(u) { emptyList() }
            val extra = ArrayList<Pair<Int, Double>>()
            for ((node, w) in endSnap.links) {
                if (node == u) extra.add(goal to w)
            }
            if (extra.isEmpty()) base else base + extra
        }
    }
    fun heuristic(u: Int): Double {
        val p = when (u) {
            start -> startSnap.point
            goal -> endSnap.point
            else -> graph.nodes[u]
        }
        return hypot(endSnap.point.x - p.x, endSnap.point.y - p.y)
    }
    val dist = DoubleArray(n + 2) { Double.POSITIVE_INFINITY }
    val prev = IntArray(n + 2) { -1 }
    val closed = BooleanArray(n + 2)
    val open = PriorityQueue<Pair<Double, Int>>(compareBy { it.first })
    dist[start] = 0.0
    open.add(heuristic(start) to start)
    while (open.isNotEmpty()) {
        val u = open.poll()?.second ?: break
        if (closed[u]) continue
        closed[u] = true
        if (u == goal) break
        for ((v, w) in neighbours(u)) {
            val nd = dist[u] + w
            if (nd < dist[v] - 1e-12) {
                dist[v] = nd
                prev[v] = u
                open.add(nd + heuristic(v) to v)
            }
        }
    }
    if (dist[goal].isInfinite()) return null
    val pathNodes = ArrayList<Int>()
    var cur = goal
    while (cur != -1) {
        pathNodes.add(cur)
        if (cur == start) break
        cur = prev[cur]
    }
    pathNodes.reverse()
    val points = ArrayList<Pt>()
    points.add(from)
    for (node in pathNodes) {
        val p = when (node) {
            start -> startSnap.point
            goal -> endSnap.point
            else -> graph.nodes[node]
        }
        if (points.last().let { hypot(it.x - p.x, it.y - p.y) } > 1e-9) {
            points.add(p)
        }
    }
    if (hypot(points.last().x - to.x, points.last().y - to.y) > 1e-9) {
        points.add(to)
    }
    val simplified = simplifyRoute(points)
    val roadLength = dist[goal]
    val length = roadLength + startSnap.dist + endSnap.dist
    // First turn: vertex where direction changes by > 25°.
    var turnDist: Double? = null
    var turnDir = 0
    var travelled = 0.0
    for (i in 1 until simplified.size - 1) {
        travelled += hypot(
            simplified[i].x - simplified[i - 1].x,
            simplified[i].y - simplified[i - 1].y,
        )
        val a1 = atan2(
            simplified[i].x - simplified[i - 1].x,
            simplified[i].y - simplified[i - 1].y,
        )
        val a2 = atan2(
            simplified[i + 1].x - simplified[i].x,
            simplified[i + 1].y - simplified[i].y,
        )
        var diff = Math.toDegrees(a2 - a1)
        while (diff > 180) diff -= 360
        while (diff < -180) diff += 360
        if (abs(diff) > 25.0) {
            turnDist = travelled
            turnDir = if (diff > 0) 1 else -1
            break
        }
    }
    return RouteResult(
        simplified, length, straight, turnDist, turnDir,
        startLegUnits = startSnap.dist,
        endLegUnits = endSnap.dist,
        roadLengthUnits = roadLength,
        startSnapPoint = startSnap.point,
        endSnapPoint = endSnap.point,
    )
}

private class Snap(
    val point: Pt,
    val links: List<Pair<Int, Double>>,
    val dist: Double,
    /** Split edge this snap lies on, with its parameter. */
    val edgeU: Int,
    val edgeV: Int,
    val t: Double,
    val segLen: Double,
)

/** Nearest point on any split edge, linked to its endpoints. */
private fun snapToGraph(graph: RoadGraph, p: Pt): Snap? {
    var bestDist = Double.MAX_VALUE
    var best: Snap? = null
    for ((u, v) in graph.edges) {
        val a = graph.nodes[u]
        val b = graph.nodes[v]
        val dx = b.x - a.x; val dy = b.y - a.y
        val len2 = dx * dx + dy * dy
        val t = if (len2 < 1e-18) {
            0.0
        } else {
            (((p.x - a.x) * dx + (p.y - a.y) * dy) / len2).coerceIn(0.0, 1.0)
        }
        val q = Pt(a.x + dx * t, a.y + dy * t)
        val d = hypot(p.x - q.x, p.y - q.y)
        if (d < bestDist) {
            bestDist = d
            val segLen = hypot(dx, dy)
            best = Snap(
                q,
                listOf(u to segLen * t, v to segLen * (1 - t)),
                d,
                u, v, t, segLen,
            )
        }
    }
    return best
}

/** Drop collinear middle points so the polyline reads clean. */
private fun simplifyRoute(points: List<Pt>): List<Pt> {
    if (points.size <= 2) return points
    val out = ArrayList<Pt>()
    out.add(points.first())
    for (i in 1 until points.size - 1) {
        val a = out.last(); val b = points[i]; val c = points[i + 1]
        val cross = (b.x - a.x) * (c.y - a.y) - (b.y - a.y) * (c.x - a.x)
        val scale = hypot(b.x - a.x, b.y - a.y) * hypot(c.x - a.x, c.y - a.y)
        if (scale < 1e-12 || abs(cross) / scale > 1e-6) out.add(b)
    }
    out.add(points.last())
    return out
}
