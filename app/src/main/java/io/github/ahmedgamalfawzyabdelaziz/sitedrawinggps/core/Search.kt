package io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core

import kotlin.math.atan2
import kotlin.math.hypot

/**
 * Drawing text search + stakeout guidance (v0.4.0).
 *
 * Search matches decoded drawing text (plot numbers, Arabic
 * labels after legacy-SHX decoding) and layer names, with
 * Arabic normalisation so «قطعة ١٢» finds "12" and ة/ه, ي/ى
 * spelling differences do not hide a result. Stakeout is plain
 * straight-line guidance from the live GPS point to a chosen
 * target — distance/bearing/deviation — never a survey claim:
 * phone GPS accuracy bounds everything it says.
 */

/** Normalise text for search: digits, Arabic letter variants. */
fun normalizeSearchText(raw: String): String {
    val sb = StringBuilder()
    for (ch in raw) {
        when {
            ch in '٠'..'٩' -> sb.append('0' + (ch - '٠'))
            ch in '۰'..'۹' -> sb.append('0' + (ch - '۰'))
            ch == 'ة' -> sb.append('ه')
            ch == 'ى' -> sb.append('ي')
            ch == 'إ' || ch == 'أ' || ch == 'آ' -> sb.append('ا')
            ch == 'ؤ' -> sb.append('و')
            ch == 'ئ' -> sb.append('ي')
            ch == 'ـ' -> Unit // tatweel
            ch in 'ً'..'ٟ' -> Unit // harakat/diacritics
            ch.isWhitespace() -> sb.append(' ')
            else -> sb.append(ch.lowercaseChar())
        }
    }
    return sb.toString().replace(Regex(" +"), " ").trim()
}

/** True when the query is only digits (any digit script). */
fun isPureNumberQuery(query: String): Boolean {
    val q = normalizeSearchText(query)
    return q.isNotEmpty() && q.all { it.isDigit() }
}

/**
 * Indices of entities matching [query], best first: exact text,
 * then prefix, then substring; layer-name matches last. Text
 * entities only for text match (a plot number lives in TEXT),
 * any entity for layer match. Capped at [limit].
 *
 * v0.5.0 (phone report: searching a plot number matched every
 * similar written number): [layers] restricts the search to
 * the chosen layer(s) — e.g. only the plot/building-number
 * layer — and [exact] requires the whole text to equal the
 * query, so "30" no longer returns 300/130. [displayNames]
 * lets a renamed layer be found by its new name too.
 */
fun searchEntities(
    entities: List<Entity>,
    query: String,
    limit: Int = 50,
    layers: Set<String>? = null,
    exact: Boolean = false,
    displayNames: Map<String, String> = emptyMap(),
): List<Int> {
    val q = normalizeSearchText(query)
    if (q.isEmpty()) return emptyList()
    val scored = ArrayList<Pair<Int, Int>>()
    entities.forEachIndexed { i, e ->
        if (layers != null && e.layer !in layers) return@forEachIndexed
        var score = -1
        val text = e.text
        if (text != null) {
            val t = normalizeSearchText(text)
            // Exact numeric match ignores leading zeros: plot
            // "030" written in the drawing is plot 30 (v0.5.1
            // audit), but 130/300 still never match "30".
            val numericExact = q.all { it.isDigit() } &&
                t.isNotEmpty() && t.all { it.isDigit() } &&
                t.trimStart('0').ifEmpty { "0" } ==
                q.trimStart('0').ifEmpty { "0" }
            score = when {
                t == q || numericExact -> 0
                exact -> -1
                t.startsWith(q) -> 1
                t.contains(q) -> 2
                else -> -1
            }
        }
        if (score < 0 && !exact) {
            val layerHit = normalizeSearchText(e.layer).contains(q) ||
                displayNames[e.layer]?.let {
                    normalizeSearchText(it).contains(q)
                } == true
            if (layerHit) score = 3
        }
        if (score >= 0) scored.add(score to i)
    }
    scored.sortWith(compareBy({ it.first }, { it.second }))
    return scored.take(limit).map { it.second }
}

/** Live stakeout readout from GPS point to target. */
data class StakeoutGuidance(
    /** Straight-line distance in drawing units. */
    val distanceUnits: Double,
    /** Bearing GPS -> target, degrees clockwise from north. */
    val bearingDeg: Double,
    /** Target relative to current heading: -180..180,
     *  negative = target is to the left, positive = right.
     *  Null when no heading is known. */
    val relativeDeg: Double?,
    /** Signed sideways offset in drawing units relative to the
     *  heading direction (positive = target right of heading). */
    val deviationUnits: Double?,
    val arrived: Boolean,
    val near: Boolean,
)

fun stakeoutGuidance(
    gps: Pt,
    target: Pt,
    headingDeg: Double?,
    metresPerUnit: Double,
): StakeoutGuidance {
    val dx = target.x - gps.x
    val dy = target.y - gps.y
    val dist = hypot(dx, dy)
    val bearing = normalizeDeg(Math.toDegrees(atan2(dx, dy)))
    var relative: Double? = null
    var deviation: Double? = null
    if (headingDeg != null) {
        relative = normalizeRotDeg(bearing - headingDeg)
        // Sideways component of GPS->target across heading axis.
        val rad = Math.toRadians(headingDeg)
        deviation = dx * kotlin.math.cos(rad) - dy * kotlin.math.sin(rad)
    }
    val distM = dist * metresPerUnit
    return StakeoutGuidance(
        distanceUnits = dist,
        bearingDeg = bearing,
        relativeDeg = relative,
        deviationUnits = deviation,
        arrived = distM <= 2.0,
        near = distM <= 15.0,
    )
}
