package io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.tan

/**
 * Minimal, dependency-free ASCII DXF parser for viewing and measuring.
 * Ported from assets/dxf.js with bulge-arc tessellation added.
 *
 * Supported: LINE, LWPOLYLINE/POLYLINE (incl. bulge arcs), CIRCLE, ARC,
 * ELLIPSE, POINT, TEXT, MTEXT, SOLID, 3DFACE, SPLINE (control-point
 * approximation), INSERT (nested block expansion with guards).
 * HATCH boundaries, dimension internals and 3D solids are skipped and
 * counted in [DxfStats.unsupported] so the UI can declare them.
 */

data class Entity(
    val type: String,
    val layer: String,
    val points: List<Pt>,
    val closed: Boolean = false,
    val center: Pt? = null,
    val radius: Double = 0.0,
    val text: String? = null,
    val height: Double = 0.0,
    val rotation: Double = 0.0,
    /** Entity colour override (group 62/420); 0 = use layer colour. */
    val colorArgb: Long = 0L,
)

data class LayerInfo(val name: String, val colorArgb: Long, val visible: Boolean)

data class Bounds(val minX: Double, val minY: Double, val maxX: Double, val maxY: Double) {
    val width: Double get() = maxX - minX
    val height: Double get() = maxY - minY
}

data class DxfStats(
    val unsupported: Map<String, Int>,
    val insertsExpanded: Int,
    val truncated: Boolean,
)

data class DxfDrawing(
    val entities: List<Entity>,
    val layers: List<LayerInfo>,
    val bounds: Bounds?,
    val insUnits: Int?,
    val acadVer: String?,
    val stats: DxfStats,
    /** Percentile bounds ignoring far outlier entities (fit/bind). */
    val robustBounds: Bounds? = null,
)

object Formats {
    enum class Kind { DWG, DXF, PDF, IMAGE }

    fun sniff(bytes: ByteArray, name: String = ""): Kind? {
        val head = String(bytes.copyOf(min(bytes.size, 128)), Charsets.ISO_8859_1)
        if (Regex("^AC10\\d\\d").containsMatchIn(head)) return Kind.DWG
        if (head.startsWith("%PDF")) return Kind.PDF
        if (bytes.size >= 2 && bytes[0] == 0x89.toByte() && bytes[1] == 0x50.toByte()) {
            return Kind.IMAGE
        }
        if (bytes.size >= 2 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xD8.toByte()) {
            return Kind.IMAGE
        }
        if (head.startsWith("RIFF") && head.contains("WEBP")) return Kind.IMAGE
        if (name.endsWith(".dxf", ignoreCase = true) || head.contains("SECTION")) {
            return Kind.DXF
        }
        return null
    }

    private val DWG_VERSIONS = mapOf(
        "AC1009" to "R11/R12", "AC1012" to "R13", "AC1014" to "R14",
        "AC1015" to "R2000", "AC1018" to "R2004", "AC1021" to "R2007",
        "AC1024" to "R2010", "AC1027" to "R2013", "AC1032" to "R2018",
    )

    fun dwgVersion(bytes: ByteArray): String? {
        if (bytes.size < 6) return null
        return DWG_VERSIONS[String(bytes.copyOf(6), Charsets.ISO_8859_1)]
    }
}

object DxfParser {
    private const val MAX_ENTITIES = 400_000
    private const val MAX_POINTS = 2_000_000
    private const val MAX_INSERT_DEPTH = 8

    private class Rec(val type: String) {
        val codes = mutableListOf<Pair<Int, String>>()
        fun get(code: Int): String? = codes.firstOrNull { it.first == code }?.second
        fun getAll(code: Int): List<String> =
            codes.filter { it.first == code }.map { it.second }
        fun num(code: Int, fallback: Double = 0.0): Double =
            get(code)?.trim()?.toDoubleOrNull()?.takeIf { it.isFinite() } ?: fallback
        fun point(xCode: Int = 10, yCode: Int = 20): Pt =
            Pt(num(xCode), num(yCode))
    }

    private class Item(val rec: Rec) {
        val vertices = mutableListOf<Rec>()
    }

    private class Block(val base: Pt) {
        val items = mutableListOf<Item>()
    }

    private fun aciColor(n: Int): Long = when (n) {
        1 -> 0xFFFF3B30
        2 -> 0xFFFFCC00
        3 -> 0xFF34C759
        4 -> 0xFF32ADE6
        5 -> 0xFF0A84FF
        6 -> 0xFFBF5AF2
        7 -> 0xFFF2F2F7
        8 -> 0xFF8E8E93
        9 -> 0xFFC7C7CC
        else -> {
            val hue = (abs(n) * 47) % 360
            // HSL(hue, 70%, 65%) -> ARGB
            val c = 0.7 * (1 - abs(2 * 0.65 - 1))
            val x = c * (1 - abs((hue / 60.0) % 2 - 1))
            val m = 0.65 - c / 2
            val (r, g, b) = when (hue / 60) {
                0 -> Triple(c, x, 0.0)
                1 -> Triple(x, c, 0.0)
                2 -> Triple(0.0, c, x)
                3 -> Triple(0.0, x, c)
                4 -> Triple(x, 0.0, c)
                else -> Triple(c, 0.0, x)
            }
            val ri = ((r + m) * 255).toInt()
            val gi = ((g + m) * 255).toInt()
            val bi = ((b + m) * 255).toInt()
            (0xFFL shl 24) or (ri.toLong() shl 16) or (gi.toLong() shl 8) or bi.toLong()
        }
    }

    private fun arcPoints(center: Pt, radius: Double, startDeg: Double, endDeg: Double): List<Pt> {
        var sweep = endDeg - startDeg
        while (sweep <= 0) sweep += 360
        val steps = max(8, min(72, ceil(sweep / 5).toInt()))
        return (0..steps).map { i ->
            val a = (startDeg + sweep * i / steps) * Math.PI / 180
            Pt(center.x + radius * cos(a), center.y + radius * sin(a))
        }
    }

    private fun ellipsePoints(
        center: Pt, major: Pt, ratio: Double, start: Double, end: Double,
    ): List<Pt> {
        var sweep = end - start
        while (sweep <= 0) sweep += Math.PI * 2
        val steps = 48
        val minor = Pt(-major.y * ratio, major.x * ratio)
        return (0..steps).map { i ->
            val t = start + sweep * i / steps
            Pt(
                center.x + major.x * cos(t) + minor.x * sin(t),
                center.y + major.y * cos(t) + minor.y * sin(t),
            )
        }
    }

    /**
     * Tessellate a polyline whose vertices may carry bulge values
     * (group 42: tan(sweep/4)). Positive bulge arcs counter-clockwise.
     */
    private fun bulgePolyline(pts: List<Pt>, bulges: List<Double>, closed: Boolean): List<Pt> {
        if (pts.size < 2 || bulges.none { it != 0.0 }) return pts
        val out = mutableListOf<Pt>()
        val segments = if (closed) pts.size else pts.size - 1
        for (i in 0 until segments) {
            val p1 = pts[i]
            val p2 = pts[(i + 1) % pts.size]
            out.add(p1)
            val bulge = bulges.getOrElse(i) { 0.0 }
            if (bulge == 0.0) continue
            val chord = hypot(p2.x - p1.x, p2.y - p1.y)
            if (chord == 0.0) continue
            val sweep = 4 * atan2(bulge, 1.0)
            val radius = chord * (1 + bulge * bulge) / (4 * abs(bulge))
            // Centre lies perpendicular to the chord at distance
            // chord*(1-bulge^2)/(4*bulge) to the left for positive bulge.
            val mx = (p1.x + p2.x) / 2
            val my = (p1.y + p2.y) / 2
            val d = chord * (1 - bulge * bulge) / (4 * bulge)
            val ux = (p2.x - p1.x) / chord
            val uy = (p2.y - p1.y) / chord
            val cx = mx - uy * d
            val cy = my + ux * d
            val startAngle = atan2(p1.y - cy, p1.x - cx)
            val steps = max(4, min(64, ceil(abs(sweep) / (Math.PI / 36)).toInt()))
            for (s in 1 until steps) {
                val a = startAngle + sweep * s / steps
                out.add(Pt(cx + radius * cos(a), cy + radius * sin(a)))
            }
        }
        if (!closed) out.add(pts.last())
        return out
    }

    private fun cleanMText(s: String): String = s
        .replace("\\P", "\n")
        .replace(Regex("\\{\\\\[^;]*;"), "")
        .replace("{", "").replace("}", "")
        .replace(Regex("\\\\[A-Za-z][^;\\\\]*;?"), "")
        .trim()

    /** Text styles (name -> font file) from the TABLES section. */
    private val styleFonts = mutableMapOf<String, String>()

    /**
     * Legacy Arabic SHX fonts (XARB/XARAB/SOSA family) store Arabic
     * as Latin keyboard keys: the font glyphs are Arabic, the stored
     * bytes are the English keys that were typed. Rendering the raw
     * string with a normal font shows gibberish (phone report
     * 2026-12-28). Map keys back through the standard Arabic
     * keyboard layout; uppercase keys are contextual forms of the
     * same letter in these fonts. Digits and decimal points between
     * digits stay as they are.
     */
    fun decodeArabicShx(s: String): String {
        val kb = mapOf(
            'q' to 'ض', 'w' to 'ص', 'e' to 'ث', 'r' to 'ق', 't' to 'ف',
            'y' to 'غ', 'u' to 'ع', 'i' to 'ه', 'o' to 'خ', 'p' to 'ح',
            '[' to 'ج', ']' to 'د', 'a' to 'ش', 's' to 'س', 'd' to 'ي',
            'f' to 'ب', 'g' to 'ل', 'h' to 'ا', 'j' to 'ت', 'k' to 'ن',
            'l' to 'م', ';' to 'ك', '\'' to 'ط', 'z' to 'ئ', 'x' to 'ء',
            'c' to 'ؤ', 'v' to 'ر', 'b' to 'ل', 'n' to 'ى', 'm' to 'ة',
            ',' to 'و', '.' to 'ز', '/' to 'ظ', '`' to 'ذ',
        )
        val out = StringBuilder(s.length)
        for (i in s.indices) {
            val ch = s[i]
            val prevDigit = i > 0 && s[i - 1].isDigit()
            val nextDigit = i + 1 < s.length && s[i + 1].isDigit()
            when {
                ch == 'M' -> out.append('ى')
                ch == '.' && prevDigit && nextDigit -> out.append('.')
                ch == ',' && prevDigit && nextDigit -> out.append(',')
                else -> out.append(kb[ch.lowercaseChar()] ?: ch)
            }
        }
        return out.toString()
    }

    private fun isArabicShxFont(font: String?): Boolean {
        val f = font?.lowercase()?.substringAfterLast('/')?.substringAfterLast('\\')
            ?: return false
        return f.startsWith("xarb") || f.startsWith("xarab") ||
            f.startsWith("sosa") || f.startsWith("x-arab")
    }

    /** Decode DXF text escapes and legacy Arabic SHX key text. */
    fun decodeText(raw: String, styleName: String?, isMText: Boolean): String {
        var s = if (isMText) cleanMText(raw) else raw.trim()
        s = Regex("""\\U\+([0-9A-Fa-f]{4})""").replace(s) {
            it.groupValues[1].toInt(16).toChar().toString()
        }
        s = s.replace("%%d", "°").replace("%%c", "⌀")
            .replace("%%p", "±").replace("%%%", "%")
        if (isArabicShxFont(styleFonts[styleName?.trim()])) {
            s = decodeArabicShx(s)
        }
        return s
    }

    /** Entity colour: true colour (420) wins, then ACI (62). */
    private fun entityColor(rec: Rec): Long {
        val trueColor = rec.num(420, -1.0).toLong()
        if (trueColor >= 0) {
            return 0xFF000000L or (trueColor and 0xFFFFFFL)
        }
        val aci = rec.num(62, 256.0).toInt()
        // 0 = BYBLOCK, 256 = BYLAYER: no override.
        return if (aci in 1..255) aciColor(aci) else 0L
    }

    private fun convertEntity(
        rec: Rec,
        vertices: List<Rec>,
        transform: Affine,
        layerOverride: String?,
    ): List<Entity> {
        val layer = layerOverride ?: (rec.get(8)?.trim()?.ifEmpty { "0" } ?: "0")
        fun t(p: Pt) = transform.apply(p)
        val scale = hypot(transform.a, transform.c).takeIf { it > 0 } ?: 1.0
        val out = mutableListOf<Entity>()
        fun push(e: Entity) {
            if (e.points.isNotEmpty()) out.add(e)
        }
        when (rec.type) {
            "LINE" -> push(
                Entity("line", layer, listOf(t(rec.point(10, 20)), t(rec.point(11, 21)))),
            )
            "POINT" -> push(Entity("point", layer, listOf(t(rec.point()))))
            "LWPOLYLINE" -> {
                // Vertex groups repeat as 10/20 pairs; bulge is group 42
                // following its vertex. Walk codes in order.
                val pts = mutableListOf<Pt>()
                val bulges = mutableListOf<Double>()
                var pendingX: Double? = null
                for ((code, value) in rec.codes) {
                    when (code) {
                        10 -> pendingX = value.trim().toDoubleOrNull()
                        20 -> {
                            val x = pendingX
                            val y = value.trim().toDoubleOrNull()
                            if (x != null && y != null) {
                                pts.add(Pt(x, y))
                                bulges.add(0.0)
                            }
                            pendingX = null
                        }
                        42 -> if (bulges.isNotEmpty()) {
                            bulges[bulges.lastIndex] =
                                value.trim().toDoubleOrNull() ?: 0.0
                        }
                    }
                }
                val closed = (rec.num(70).toInt() and 1) == 1
                val tessellated = bulgePolyline(pts, bulges, closed).map(::t)
                push(Entity("polyline", layer, tessellated, closed = closed))
            }
            "POLYLINE" -> {
                val pts = vertices.map { it.point() }
                val bulges = vertices.map { it.num(42) }
                val closed = (rec.num(70).toInt() and 1) == 1
                val tessellated = bulgePolyline(pts, bulges, closed).map(::t)
                push(Entity("polyline", layer, tessellated, closed = closed))
            }
            "CIRCLE" -> {
                val center = t(rec.point())
                val radius = abs(rec.num(40)) * scale
                push(
                    Entity(
                        "circle", layer, arcPoints(center, radius, 0.0, 360.0),
                        closed = true, center = center, radius = radius,
                    ),
                )
            }
            "ARC" -> {
                val center = t(rec.point())
                val radius = abs(rec.num(40)) * scale
                val rot = atan2(transform.c, transform.a) * 180 / Math.PI
                push(
                    Entity(
                        "arc", layer,
                        arcPoints(center, radius, rec.num(50) + rot, rec.num(51) + rot),
                        center = center, radius = radius,
                    ),
                )
            }
            "ELLIPSE" -> {
                val pts = ellipsePoints(
                    rec.point(), rec.point(11, 21),
                    rec.num(40, 1.0), rec.num(41), rec.num(42, Math.PI * 2),
                ).map(::t)
                push(Entity("ellipse", layer, pts))
            }
            "SPLINE" -> {
                val xs = rec.getAll(10).mapNotNull { it.trim().toDoubleOrNull() }
                val ys = rec.getAll(20).mapNotNull { it.trim().toDoubleOrNull() }
                val pts = xs.zip(ys) { x, y -> t(Pt(x, y)) }
                push(
                    Entity(
                        "spline", layer, pts,
                        closed = (rec.num(70).toInt() and 1) == 1,
                    ),
                )
            }
            "SOLID", "3DFACE" -> {
                val pts = listOf(
                    rec.point(10, 20), rec.point(11, 21),
                    rec.point(13, 23), rec.point(12, 22),
                ).map(::t)
                push(Entity("solid", layer, pts, closed = true))
            }
            "TEXT", "MTEXT", "ATTRIB", "ATTDEF" -> {
                val raw = rec.getAll(3).joinToString("") + (rec.get(1) ?: "")
                val text = decodeText(raw, rec.get(7), rec.type == "MTEXT")
                if (text.isNotEmpty()) {
                    push(
                        Entity(
                            "text", layer, listOf(t(rec.point())),
                            text = text,
                            height = abs(rec.num(40, 1.0)) * scale,
                            rotation = rec.num(50) +
                                atan2(transform.c, transform.a) * 180 / Math.PI,
                        ),
                    )
                }
            }
            "HATCH" -> {
                // Boundary paths only (pattern fill is not drawn):
                // hatch boundaries are real drawing lines and were
                // missing entirely (phone report 2026-12-28).
                for (path in hatchBoundaries(rec)) {
                    push(
                        Entity(
                            "polyline", layer, path.map(::t),
                            closed = true,
                        ),
                    )
                }
            }
            else -> Unit
        }
        val color = entityColor(rec)
        return if (color == 0L) out else out.map { it.copy(colorArgb = color) }
    }

    /** HATCH boundary paths: polyline and edge-list forms. */
    private fun hatchBoundaries(rec: Rec): List<List<Pt>> {
        val codes = rec.codes
        val paths = mutableListOf<List<Pt>>()
        var i = 0
        fun numAt(idx: Int): Double =
            codes.getOrNull(idx)?.second?.trim()?.toDoubleOrNull() ?: 0.0
        while (i < codes.size) {
            if (codes[i].first != 91) { i++; continue }
            val pathCount = numAt(i).toInt(); i++
            repeat(pathCount) {
                // Path header: 92 flags.
                var flags = 0
                while (i < codes.size && codes[i].first != 92) i++
                if (i < codes.size) { flags = numAt(i).toInt(); i++ }
                if (flags and 2 != 0) {
                    // Polyline boundary: 72 has-bulge, 73 closed,
                    // 93 vertex count, then 10/20 (+42 bulge) groups.
                    var hasBulge = false
                    while (i < codes.size && codes[i].first != 93) {
                        if (codes[i].first == 72) hasBulge = numAt(i) != 0.0
                        i++
                    }
                    val count = if (i < codes.size) numAt(i).toInt() else 0
                    i++
                    val pts = mutableListOf<Pt>()
                    val bulges = mutableListOf<Double>()
                    var read = 0
                    while (read < count && i < codes.size) {
                        if (codes[i].first == 10) {
                            val x = numAt(i)
                            var y = 0.0
                            var bulge = 0.0
                            i++
                            while (i < codes.size && codes[i].first != 10 &&
                                codes[i].first != 97 && codes[i].first != 92
                            ) {
                                if (codes[i].first == 20) y = numAt(i)
                                if (codes[i].first == 42) bulge = numAt(i)
                                i++
                            }
                            pts.add(Pt(x, y))
                            bulges.add(if (hasBulge) bulge else 0.0)
                            read++
                        } else {
                            i++
                        }
                    }
                    if (pts.size >= 2) {
                        paths.add(bulgePolyline(pts, bulges, closed = true))
                    }
                } else {
                    // Edge list: 93 edge count; per edge 72 type:
                    // 1 line, 2 arc, 3 ellipse, 4 spline.
                    while (i < codes.size && codes[i].first != 93) i++
                    val edgeCount = if (i < codes.size) numAt(i).toInt() else 0
                    i++
                    val pts = mutableListOf<Pt>()
                    repeat(edgeCount) {
                        while (i < codes.size && codes[i].first != 72) i++
                        if (i >= codes.size) return@repeat
                        val edgeType = numAt(i).toInt(); i++
                        val vals = mutableMapOf<Int, MutableList<Double>>()
                        while (i < codes.size && codes[i].first != 72 &&
                            codes[i].first != 97 && codes[i].first != 92
                        ) {
                            vals.getOrPut(codes[i].first) { mutableListOf() }
                                .add(numAt(i))
                            i++
                        }
                        fun v(code: Int, idx: Int = 0): Double =
                            vals[code]?.getOrNull(idx) ?: 0.0
                        when (edgeType) {
                            1 -> {
                                pts.add(Pt(v(10), v(20)))
                                pts.add(Pt(v(11), v(21)))
                            }
                            2 -> pts.addAll(
                                arcPoints(
                                    Pt(v(10), v(20)), abs(v(40)),
                                    v(50), v(51),
                                ),
                            )
                            3 -> pts.addAll(
                                ellipsePoints(
                                    Pt(v(10), v(20)), Pt(v(11), v(21)),
                                    v(40, 0).takeIf { it != 0.0 } ?: 1.0,
                                    v(41), v(42),
                                ),
                            )
                            4 -> {
                                val xs = vals[10] ?: emptyList()
                                val ys = vals[20] ?: emptyList()
                                pts.addAll(xs.zip(ys) { x, y -> Pt(x, y) })
                            }
                        }
                    }
                    if (pts.size >= 2) paths.add(pts)
                }
                // Skip source-boundary object references (97 + 330s).
                while (i < codes.size && codes[i].first != 92 &&
                    codes[i].first != 75 && codes[i].first != 76
                ) i++
            }
            break
        }
        return paths
    }

    private fun compose(outer: Affine, inner: Affine): Affine = Affine(
        a = outer.a * inner.a + outer.b * inner.c,
        b = outer.a * inner.b + outer.b * inner.d,
        c = outer.c * inner.a + outer.d * inner.c,
        d = outer.c * inner.b + outer.d * inner.d,
        e = outer.a * inner.e + outer.b * inner.f + outer.e,
        f = outer.c * inner.e + outer.d * inner.f + outer.f,
    )

    fun parse(text: String): DxfDrawing =
        parse(java.io.BufferedReader(java.io.StringReader(text)))

    /**
     * Streaming parse: pairs are consumed one at a time and only the
     * HEADER variables, TABLES, BLOCKS and ENTITIES sections are kept.
     * The previous implementation split the whole text into lines, then
     * pairs, then records, retaining every copy at once; on a large
     * converted drawing that multiplied memory several times over and
     * killed the app with an uncaught OutOfMemoryError on open.
     */
    fun parse(reader: java.io.BufferedReader): DxfDrawing {
        styleFonts.clear()
        var insUnits: Int? = null
        var acadVer: String? = null
        val layers = linkedMapOf<String, LayerInfo>()
        val blocks = mutableMapOf<String, Block>()
        val modelItems = mutableListOf<Item>()
        var section: String? = null
        var currentBlock: Block? = null
        var pendingPolyline: Item? = null
        var sawSection = false

        fun collect(list: MutableList<Item>, rec: Rec) {
            if (rec.type == "VERTEX" && pendingPolyline != null) {
                pendingPolyline!!.vertices.add(rec)
                return
            }
            if (rec.type == "SEQEND") {
                pendingPolyline = null
                return
            }
            val item = Item(rec)
            list.add(item)
            pendingPolyline = if (rec.type == "POLYLINE") item else null
        }

        fun handle(rec: Rec) {
            when (rec.type) {
                "SECTION" -> {
                    sawSection = true
                    section = rec.get(2)?.trim()
                    return
                }
                "ENDSEC" -> {
                    section = null
                    currentBlock = null
                    pendingPolyline = null
                    return
                }
            }
            when (section) {
                "TABLES" -> if (rec.type == "STYLE") {
                    val name = rec.get(2)?.trim().orEmpty()
                    val font = rec.get(3)?.trim().orEmpty()
                    if (name.isNotEmpty() && font.isNotEmpty()) {
                        styleFonts[name] = font
                    }
                } else if (rec.type == "LAYER") {
                    val name = rec.get(2)?.trim()?.ifEmpty { "0" } ?: "0"
                    val colorRaw = rec.num(62, 7.0)
                    val flags = rec.num(70).toInt()
                    layers[name] = LayerInfo(
                        name = name,
                        colorArgb = aciColor(abs(colorRaw).toInt()),
                        visible = colorRaw >= 0 && (flags and 1) == 0,
                    )
                }
                "BLOCKS" -> when (rec.type) {
                    "BLOCK" -> {
                        val name = rec.get(2)?.trim().orEmpty()
                        currentBlock = Block(rec.point())
                        if (name.isNotEmpty()) blocks[name] = currentBlock!!
                        pendingPolyline = null
                    }
                    "ENDBLK" -> {
                        currentBlock = null
                        pendingPolyline = null
                    }
                    else -> currentBlock?.let { collect(it.items, rec) }
                }
                "ENTITIES" -> collect(modelItems, rec)
            }
        }

        var current: Rec? = null
        var headerVar: String? = null
        while (true) {
            val codeLine = reader.readLine() ?: break
            val value = reader.readLine() ?: break
            val code = codeLine.trim().toIntOrNull() ?: continue
            if (code == 9 && section == "HEADER") {
                headerVar = value.trim()
                continue
            }
            if (headerVar != null) {
                when (headerVar) {
                    "\$INSUNITS" -> insUnits = value.trim().toIntOrNull()
                    "\$ACADVER" -> acadVer = value.trim()
                }
                headerVar = null
                continue
            }
            if (code == 0) {
                current?.let { handle(it) }
                current = Rec(value.trim())
            } else if (code == 2 && current?.type == "SECTION") {
                // Know the section immediately, before its records stream
                // past (HEADER variables arrive before the next code 0).
                sawSection = true
                section = value.trim()
                current?.codes?.add(code to value)
            } else if (current?.type == "SECTION" || section == null ||
                section == "HEADER" || section == "TABLES" ||
                section == "BLOCKS" || section == "ENTITIES"
            ) {
                // Codes of other sections (OBJECTS, CLASSES, ...) are
                // dropped as they stream past instead of being retained.
                current?.codes?.add(code to value)
            }
        }
        current?.let { handle(it) }
        require(sawSection) { "Not an ASCII DXF file" }

        val entities = mutableListOf<Entity>()
        val unsupported = mutableMapOf<String, Int>()
        var insertsExpanded = 0
        var truncated = false
        var totalPoints = 0

        fun expand(
            items: List<Item>,
            transform: Affine,
            depth: Int,
            layerOverride: String?,
        ) {
            for (item in items) {
                if (entities.size >= MAX_ENTITIES || totalPoints >= MAX_POINTS) {
                    truncated = true
                    return
                }
                val rec = item.rec
                if (rec.type == "DIMENSION" || rec.type == "ARC_DIMENSION") {
                    // Dimension graphics live in an anonymous block
                    // (group 2) already in drawing coordinates;
                    // expand it or dimension lines/text never show.
                    val block = blocks[rec.get(2)?.trim().orEmpty()]
                    if (block != null && depth < MAX_INSERT_DEPTH) {
                        val layer = rec.get(8)?.trim()?.ifEmpty { "0" } ?: "0"
                        expand(
                            block.items, transform, depth + 1,
                            layerOverride ?: layer.takeIf { it != "0" },
                        )
                    } else {
                        unsupported[rec.type] =
                            (unsupported[rec.type] ?: 0) + 1
                    }
                    continue
                }
                if (rec.type == "ATTDEF" && depth > 0) {
                    // Attribute definitions inside blocks are
                    // placeholders; the INSERT's ATTRIB carries the
                    // real value. Drawing both doubles the text.
                    continue
                }
                if (rec.type == "INSERT") {
                    val name = rec.get(2)?.trim().orEmpty()
                    val block = blocks[name]
                    if (block == null || depth >= MAX_INSERT_DEPTH) continue
                    val ins = rec.point()
                    val sx = rec.num(41, 1.0).takeIf { it != 0.0 } ?: 1.0
                    val sy = rec.num(42, 1.0).takeIf { it != 0.0 } ?: 1.0
                    val rot = rec.num(50) * Math.PI / 180
                    val cosR = cos(rot)
                    val sinR = sin(rot)
                    val local = Affine(
                        a = cosR * sx, b = -sinR * sy,
                        c = sinR * sx, d = cosR * sy,
                        e = ins.x - (cosR * sx * block.base.x - sinR * sy * block.base.y),
                        f = ins.y - (sinR * sx * block.base.x + cosR * sy * block.base.y),
                    )
                    val layer = rec.get(8)?.trim()?.ifEmpty { "0" } ?: "0"
                    insertsExpanded++
                    expand(
                        block.items, compose(transform, local), depth + 1,
                        layerOverride ?: layer.takeIf { it != "0" },
                    )
                    continue
                }
                val converted = convertEntity(rec, item.vertices, transform, layerOverride)
                if (converted.isEmpty() && rec.type != "VERTEX" && rec.type != "SEQEND") {
                    unsupported[rec.type] = (unsupported[rec.type] ?: 0) + 1
                }
                // Drop non-finite geometry and enforce a total point
                // budget: entity count alone does not bound memory when
                // arcs/polylines tessellate into many points each.
                for (e in converted) {
                    if (e.points.any { !it.x.isFinite() || !it.y.isFinite() }) continue
                    if (totalPoints + e.points.size > MAX_POINTS) {
                        truncated = true
                        return
                    }
                    totalPoints += e.points.size
                    entities.add(e)
                }
            }
        }
        expand(modelItems, Affine.IDENTITY, 0, null)

        for (e in entities) {
            if (e.layer !in layers) {
                layers[e.layer] = LayerInfo(e.layer, 0xFFE8E8ED, visible = true)
            }
        }

        var bounds: Bounds? = null
        for (e in entities) {
            for (p in e.points) {
                if (!p.x.isFinite() || !p.y.isFinite()) continue
                val b = bounds
                bounds = if (b == null) {
                    Bounds(p.x, p.y, p.x, p.y)
                } else {
                    Bounds(
                        min(b.minX, p.x), min(b.minY, p.y),
                        max(b.maxX, p.x), max(b.maxY, p.y),
                    )
                }
            }
        }

        return DxfDrawing(
            entities = entities,
            layers = layers.values.toList(),
            bounds = bounds,
            robustBounds = bounds?.let { robustBounds(entities, it) },
            insUnits = insUnits,
            acadVer = acadVer,
            stats = DxfStats(unsupported, insertsExpanded, truncated),
        )
    }

    /**
     * Fit/bind bounds ignoring far outliers: a few stray entities
     * (leftover blocks/text far from the site) otherwise inflate
     * bounds so the drawing opens tiny and auto Red-Belt binding
     * rejects the span. 1st-99th percentile of points per axis,
     * adopted only when it shrinks a dimension below half; all
     * entities stay renderable regardless.
     */
    fun robustBounds(entities: List<Entity>, full: Bounds): Bounds {
        val xs = ArrayList<Double>(); val ys = ArrayList<Double>()
        for (e in entities) for (p in e.points) {
            if (p.x.isFinite() && p.y.isFinite()) { xs.add(p.x); ys.add(p.y) }
        }
        if (xs.size < 100) return full
        xs.sort(); ys.sort()
        fun pct(a: List<Double>, q: Double) =
            a[((a.size - 1) * q).toInt().coerceIn(0, a.size - 1)]
        var r = Bounds(pct(xs, 0.01), pct(ys, 0.01), pct(xs, 0.99), pct(ys, 0.99))
        val padX = r.width * 0.02 + 1.0; val padY = r.height * 0.02 + 1.0
        r = Bounds(r.minX - padX, r.minY - padY, r.maxX + padX, r.maxY + padY)
        return if (r.width < full.width * 0.5 || r.height < full.height * 0.5) r else full
    }

    /** Metres per drawing unit for $INSUNITS, null when unitless/unknown. */
    fun metresPerUnit(insUnits: Int?): Double? = when (insUnits) {
        1 -> 0.0254
        2 -> 0.3048
        4 -> 0.001
        5 -> 0.01
        6 -> 1.0
        else -> null
    }
}

object Measure {
    fun distance(a: Pt, b: Pt): Double = hypot(b.x - a.x, b.y - a.y)

    fun polylineLength(pts: List<Pt>, closed: Boolean = false): Double {
        if (pts.size < 2) return 0.0
        var total = 0.0
        for (i in 0 until pts.size - 1) total += distance(pts[i], pts[i + 1])
        if (closed) total += distance(pts.last(), pts.first())
        return total
    }

    /** Shoelace area (absolute). */
    fun polygonArea(pts: List<Pt>): Double {
        if (pts.size < 3) return 0.0
        var sum = 0.0
        for (i in pts.indices) {
            val a = pts[i]
            val b = pts[(i + 1) % pts.size]
            sum += a.x * b.y - b.x * a.y
        }
        return abs(sum) / 2
    }

    /** Snap to the nearest entity vertex/centre within [threshold] drawing units. */
    fun snap(entities: List<Entity>, target: Pt, threshold: Double): Pt? {
        var best: Pt? = null
        var bestDist = threshold
        for (e in entities) {
            val candidates = if (e.center != null) e.points + e.center else e.points
            for (p in candidates) {
                val d = distance(p, target)
                if (d < bestDist) {
                    bestDist = d
                    best = p
                }
            }
        }
        return best
    }

    /** CSV cell escaping incl. spreadsheet formula-injection guard. */
    fun csvCell(value: String): String {
        var v = value
        if (v.isNotEmpty() && v[0] in "=+-@\t\r") v = "'$v"
        return if (v.any { it == ',' || it == '"' || it == '\n' }) {
            "\"" + v.replace("\"", "\"\"") + "\""
        } else {
            v
        }
    }
}
