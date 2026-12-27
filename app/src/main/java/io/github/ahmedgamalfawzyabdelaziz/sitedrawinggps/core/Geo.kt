package io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core

import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.roundToInt
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/**
 * Geographic math: Egypt 1907 / Red Belt (EPSG:22992) transverse Mercator,
 * local tangent-plane conversion, and affine calibration between drawing
 * coordinates and geographic coordinates. Ported from assets/geo.js,
 * which is tested against PROJ.
 *
 * WGS 84 lat/lon (phone GPS) is converted to the Egypt 1907 datum with
 * the EPSG "Egypt 1907 to WGS 84 (4)" 7-parameter Helmert transformation
 * (stated accuracy ~1.2 m) before projecting. Local survey grids can
 * still differ systematically, so a ground check point is required
 * before trusting absolute positions.
 */

data class Pt(val x: Double, val y: Double)
data class LatLon(val lat: Double, val lon: Double)
data class EastNorth(val easting: Double, val northing: Double)

/** Affine transform: x' = a*x + b*y + e ; y' = c*x + d*y + f. */
data class Affine(
    val a: Double, val b: Double,
    val c: Double, val d: Double,
    val e: Double, val f: Double,
) {
    fun apply(x: Double, y: Double): Pt = Pt(a * x + b * y + e, c * x + d * y + f)
    fun apply(p: Pt): Pt = apply(p.x, p.y)

    fun invert(): Affine? {
        val det = a * d - b * c
        if (!det.isFinite() || kotlin.math.abs(det) < 1e-12) return null
        return Affine(
            a = d / det, b = -b / det,
            c = -c / det, d = a / det,
            e = (b * f - d * e) / det,
            f = (c * e - a * f) / det,
        )
    }

    companion object {
        val IDENTITY = Affine(1.0, 0.0, 0.0, 1.0, 0.0, 0.0)
    }
}

object Geo {
    private const val DEG = Math.PI / 180.0

    // Helmert 1906 ellipsoid + Red Belt projection parameters (EPSG:22992).
    private const val A_ELL = 6378200.0
    private const val INV_F = 298.3
    private const val LAT0 = 30.0 * DEG
    private const val LON0 = 31.0 * DEG
    private const val K0 = 1.0
    private const val FALSE_EASTING = 615000.0
    private const val FALSE_NORTHING = 810000.0

    private fun meridionalArc(a: Double, e2: Double, lat: Double): Double {
        val e4 = e2 * e2
        val e6 = e4 * e2
        return a * (
            (1 - e2 / 4 - 3 * e4 / 64 - 5 * e6 / 256) * lat
                - (3 * e2 / 8 + 3 * e4 / 32 + 45 * e6 / 1024) * sin(2 * lat)
                + (15 * e4 / 256 + 45 * e6 / 1024) * sin(4 * lat)
                - (35 * e6 / 3072) * sin(6 * lat)
            )
    }

    // Egypt 1907 -> WGS 84 (EPSG operation "(4)"): translations (m),
    // rotations (arc-seconds), scale difference (ppm).
    private const val TX = -127.535
    private const val TY = 113.495
    private const val TZ = -12.7
    private const val RX = 1.603747
    private const val RY = -0.153612
    private const val RZ = -5.364408
    private const val SCALE_PPM = 5.33745
    private const val WGS_A = 6378137.0
    private const val WGS_INV_F = 298.257223563
    private val PIVOT = doubleArrayOf(4854969.728, 2945552.013, 2868447.61)

    private fun geodeticToEcef(latDeg: Double, lonDeg: Double, a: Double, invF: Double): DoubleArray {
        val f = 1.0 / invF
        val e2 = f * (2 - f)
        val lat = latDeg * DEG
        val lon = lonDeg * DEG
        val n = a / sqrt(1 - e2 * sin(lat).pow(2))
        return doubleArrayOf(
            n * cos(lat) * cos(lon),
            n * cos(lat) * sin(lon),
            n * (1 - e2) * sin(lat),
        )
    }

    private fun ecefToGeodetic(xyz: DoubleArray, a: Double, invF: Double): LatLon {
        val f = 1.0 / invF
        val e2 = f * (2 - f)
        val (x, y, z) = Triple(xyz[0], xyz[1], xyz[2])
        val lon = atan2(y, x)
        val p = hypot(x, y)
        var lat = atan2(z, p * (1 - e2))
        repeat(10) {
            val n = a / sqrt(1 - e2 * sin(lat).pow(2))
            val h = p / cos(lat) - n
            lat = atan2(z, p * (1 - e2 * n / (n + h)))
        }
        return LatLon(lat / DEG, lon / DEG)
    }

    // Molodensky-Badekas (EPSG method 1032, coordinate-frame rotations)
    // about the operation's evaluation point.
    private fun helmertForward(xyz: DoubleArray): DoubleArray {
        val arcsec = DEG / 3600.0
        val rx = RX * arcsec
        val ry = RY * arcsec
        val rz = RZ * arcsec
        val s = 1 + SCALE_PPM * 1e-6
        val dx = xyz[0] - PIVOT[0]
        val dy = xyz[1] - PIVOT[1]
        val dz = xyz[2] - PIVOT[2]
        return doubleArrayOf(
            PIVOT[0] + TX + s * (dx + rz * dy - ry * dz),
            PIVOT[1] + TY + s * (-rz * dx + dy + rx * dz),
            PIVOT[2] + TZ + s * (ry * dx - rx * dy + dz),
        )
    }

    private fun helmertInverse(target: DoubleArray): DoubleArray {
        var guess = target.copyOf()
        repeat(4) {
            val fwd = helmertForward(guess)
            guess = DoubleArray(3) { guess[it] + (target[it] - fwd[it]) }
        }
        return guess
    }

    private fun wgs84ToEgypt1907(lat: Double, lon: Double): LatLon =
        ecefToGeodetic(helmertInverse(geodeticToEcef(lat, lon, WGS_A, WGS_INV_F)), A_ELL, INV_F)

    private fun egypt1907ToWgs84(lat: Double, lon: Double): LatLon =
        ecefToGeodetic(helmertForward(geodeticToEcef(lat, lon, A_ELL, INV_F)), WGS_A, WGS_INV_F)

    /** WGS 84 lat/lon (degrees) -> Red Belt easting/northing (metres). */
    fun latLonToRedBelt(latDeg: Double, lonDeg: Double): EastNorth {
        val f = 1.0 / INV_F
        val e2 = f * (2 - f)
        val ep2 = e2 / (1 - e2)
        val egypt = wgs84ToEgypt1907(latDeg, lonDeg)
        val lat = egypt.lat * DEG
        val lon = egypt.lon * DEG
        val sinLat = sin(lat)
        val cosLat = cos(lat)
        val tanLat = tan(lat)
        val n = A_ELL / sqrt(1 - e2 * sinLat * sinLat)
        val t = tanLat * tanLat
        val c = ep2 * cosLat * cosLat
        val aTerm = (lon - LON0) * cosLat
        val m = meridionalArc(A_ELL, e2, lat)
        val m0 = meridionalArc(A_ELL, e2, LAT0)
        val x = FALSE_EASTING + K0 * n * (
            aTerm + (1 - t + c) * aTerm.pow(3) / 6
                + (5 - 18 * t + t * t + 72 * c - 58 * ep2) * aTerm.pow(5) / 120
            )
        val y = FALSE_NORTHING + K0 * (
            m - m0 + n * tanLat * (
                aTerm * aTerm / 2
                    + (5 - t + 9 * c + 4 * c * c) * aTerm.pow(4) / 24
                    + (61 - 58 * t + t * t + 600 * c - 330 * ep2) * aTerm.pow(6) / 720
                )
            )
        return EastNorth(x, y)
    }

    /** Red Belt easting/northing (metres) -> WGS 84 lat/lon (degrees). */
    fun redBeltToLatLon(easting: Double, northing: Double): LatLon {
        val f = 1.0 / INV_F
        val e2 = f * (2 - f)
        val ep2 = e2 / (1 - e2)
        val m = meridionalArc(A_ELL, e2, LAT0) + (northing - FALSE_NORTHING) / K0
        val mu = m / (A_ELL * (1 - e2 / 4 - 3 * e2.pow(2) / 64 - 5 * e2.pow(3) / 256))
        val e1 = (1 - sqrt(1 - e2)) / (1 + sqrt(1 - e2))
        val fp = mu +
            (3 * e1 / 2 - 27 * e1.pow(3) / 32) * sin(2 * mu) +
            (21 * e1.pow(2) / 16 - 55 * e1.pow(4) / 32) * sin(4 * mu) +
            (151 * e1.pow(3) / 96) * sin(6 * mu) +
            (1097 * e1.pow(4) / 512) * sin(8 * mu)
        val sinFp = sin(fp)
        val cosFp = cos(fp)
        val tanFp = tan(fp)
        val c1 = ep2 * cosFp * cosFp
        val t1 = tanFp * tanFp
        val n1 = A_ELL / sqrt(1 - e2 * sinFp * sinFp)
        val r1 = A_ELL * (1 - e2) / (1 - e2 * sinFp * sinFp).pow(1.5)
        val d = (easting - FALSE_EASTING) / (n1 * K0)
        val lat = fp - (n1 * tanFp / r1) * (
            d * d / 2 -
                (5 + 3 * t1 + 10 * c1 - 4 * c1 * c1 - 9 * ep2) * d.pow(4) / 24 +
                (61 + 90 * t1 + 298 * c1 + 45 * t1 * t1 - 252 * ep2 - 3 * c1 * c1) * d.pow(6) / 720
            )
        val lon = LON0 + (
            d - (1 + 2 * t1 + c1) * d.pow(3) / 6 +
                (5 - 2 * c1 + 28 * t1 - 8 * ep2 + 8 * c1 * c1 + 24 * t1 * t1 + 4 * ep2 + 6 * c1) *
                d.pow(5) / 120
            ) / cosFp
        return egypt1907ToWgs84(lat / DEG, lon / DEG)
    }

    // --- Local tangent plane (equirectangular around an origin) ---
    private const val EARTH_R = 6371008.8

    fun latLonToLocal(lat: Double, lon: Double, origin: LatLon): Pt {
        val x = (lon - origin.lon) * DEG * EARTH_R * cos(origin.lat * DEG)
        val y = (lat - origin.lat) * DEG * EARTH_R
        return Pt(x, y)
    }

    fun localToLatLon(x: Double, y: Double, origin: LatLon): LatLon {
        val lat = origin.lat + (y / EARTH_R) / DEG
        val lon = origin.lon + (x / (EARTH_R * cos(origin.lat * DEG))) / DEG
        return LatLon(lat, lon)
    }

    data class SolvedAffine(
        val matrix: Affine,
        val residuals: List<Double>,
        val maxResidual: Double,
    )

    /**
     * Solve the affine transform mapping src points to dst points.
     * Exactly 3 non-collinear pairs give an exact fit; more pairs use
     * least squares. Null when degenerate (collinear / duplicated).
     */
    fun solveAffine(src: List<Pt>, dst: List<Pt>): SolvedAffine? {
        if (src.size < 3 || src.size != dst.size) return null
        // Centre src before the normal equations: grid drawings sit
        // at coordinates ~1e5-1e6 with a ~1e3 spread, where the raw
        // sums lose the spread to cancellation and the determinant
        // test rejects a perfectly good triangle.
        val cx = src.sumOf { it.x } / src.size
        val cy = src.sumOf { it.y } / src.size
        var sxx = 0.0; var sxy = 0.0; var sx = 0.0
        var syy = 0.0; var sy = 0.0
        val n = src.size.toDouble()
        var sxu = 0.0; var syu = 0.0; var su = 0.0
        var sxv = 0.0; var syv = 0.0; var sv = 0.0
        for (i in src.indices) {
            val x = src[i].x - cx
            val y = src[i].y - cy
            val (u, v) = dst[i]
            sxx += x * x; sxy += x * y; sx += x
            syy += y * y; sy += y
            sxu += x * u; syu += y * u; su += u
            sxv += x * v; syv += y * v; sv += v
        }
        val det = sxx * (syy * n - sy * sy) - sxy * (sxy * n - sy * sx) +
            sx * (sxy * sy - syy * sx)
        val scale = max(max(sxx, syy), 1.0)
        if (!det.isFinite() || kotlin.math.abs(det) < 1e-9 * scale * scale) return null
        fun solve3(r1: Double, r2: Double, r3: Double): DoubleArray {
            val d1 = r1 * (syy * n - sy * sy) - sxy * (r2 * n - sy * r3) + sx * (r2 * sy - syy * r3)
            val d2 = sxx * (r2 * n - sy * r3) - r1 * (sxy * n - sy * sx) + sx * (sxy * r3 - r2 * sx)
            val d3 = sxx * (syy * r3 - r2 * sy) - sxy * (sxy * r3 - r2 * sx) + r1 * (sxy * sy - syy * sx)
            return doubleArrayOf(d1 / det, d2 / det, d3 / det)
        }
        val (a, b, e0) = solve3(sxu, syu, su).let { Triple(it[0], it[1], it[2]) }
        val (c, d, f0) = solve3(sxv, syv, sv).let { Triple(it[0], it[1], it[2]) }
        // Undo the centring: u = a*(x-cx) + b*(y-cy) + e0.
        val matrix = Affine(
            a, b, c, d,
            e0 - a * cx - b * cy,
            f0 - c * cx - d * cy,
        )
        val residuals = src.mapIndexed { i, p ->
            val q = matrix.apply(p)
            hypot(q.x - dst[i].x, q.y - dst[i].y)
        }
        return SolvedAffine(matrix, residuals, residuals.max())
    }
}

/** Drawing <-> geographic calibration (drawing -> local metres -> lat/lon). */
data class Calibration(
    val origin: LatLon,
    val matrix: Affine,
    val inverse: Affine,
    val maxResidual: Double,
) {
    fun drawingToLatLon(x: Double, y: Double): LatLon {
        val local = matrix.apply(x, y)
        return Geo.localToLatLon(local.x, local.y, origin)
    }

    fun latLonToDrawing(lat: Double, lon: Double): Pt {
        val local = Geo.latLonToLocal(lat, lon, origin)
        return inverse.apply(local)
    }

    /** Metres per drawing unit implied by the calibration (mean axis scale). */
    fun scale(): Double =
        (hypot(matrix.a, matrix.c) + hypot(matrix.b, matrix.d)) / 2

    companion object {
        fun fromLatLon(drawingPts: List<Pt>, latLonPts: List<LatLon>): Calibration? {
            if (drawingPts.size < 3 || drawingPts.size != latLonPts.size) return null
            // Reject out-of-range / swapped-looking coordinates.
            if (latLonPts.any {
                    !it.lat.isFinite() || !it.lon.isFinite() ||
                        it.lat < -90.0 || it.lat > 90.0 ||
                        it.lon < -180.0 || it.lon > 180.0
                }
            ) return null
            // Reject near-collinear triangles (drawing and ground) and
            // implausible spreads: three points must form a real triangle.
            fun triangleOk(pts: List<Pt>): Boolean {
                val (a, b, c) = Triple(pts[0], pts[1], pts[2])
                val area2 = kotlin.math.abs(
                    (b.x - a.x) * (c.y - a.y) - (c.x - a.x) * (b.y - a.y),
                )
                val maxEdge = maxOf(
                    hypot(b.x - a.x, b.y - a.y),
                    hypot(c.x - b.x, c.y - b.y),
                    hypot(a.x - c.x, a.y - c.y),
                )
                return maxEdge > 0 && area2 / (maxEdge * maxEdge) > 0.04
            }
            if (!triangleOk(drawingPts.take(3))) return null
            val origin = LatLon(
                latLonPts.sumOf { it.lat } / latLonPts.size,
                latLonPts.sumOf { it.lon } / latLonPts.size,
            )
            val local = latLonPts.map { Geo.latLonToLocal(it.lat, it.lon, origin) }
            if (!triangleOk(local.take(3))) return null
            // A site drawing's calibration points sit within a few km;
            // tens of km means a typo or swapped lat/lon.
            val spread = local.maxOf { hypot(it.x, it.y) }
            if (spread > 50_000) return null
            val solved = Geo.solveAffine(drawingPts, local) ?: return null
            // Reject wildly anisotropic scale (swapped axes / bad point).
            val sx = hypot(solved.matrix.a, solved.matrix.c)
            val sy = hypot(solved.matrix.b, solved.matrix.d)
            if (sx <= 0 || sy <= 0 || maxOf(sx, sy) / minOf(sx, sy) > 3.0) return null
            val inverse = solved.matrix.invert() ?: return null
            return Calibration(origin, solved.matrix, inverse, solved.maxResidual)
        }

        /**
         * Tie a drawing whose coordinates are a local grid offset from
         * Red Belt by (offsetE, offsetN): drawing (x, y) is Red Belt
         * (x + offsetE, y + offsetN). Built from three derived points
         * around the drawing centre: the affine is a tangent-plane
         * approximation, so a triangle at the grid origin extrapolates
         * badly to a drawing tens of km away.
         */
        fun fromRedBeltOffset(
            offsetE: Double,
            offsetN: Double,
            centreX: Double = 0.0,
            centreY: Double = 0.0,
        ): Calibration? {
            val drawing = listOf(
                Pt(centreX, centreY),
                Pt(centreX + 1000.0, centreY),
                Pt(centreX, centreY + 1000.0),
            )
            val ground = drawing.map {
                Geo.redBeltToLatLon(it.x + offsetE, it.y + offsetN)
            }
            return fromLatLon(drawing, ground)
        }
    }
}

/**
 * Web-mercator tile zoom whose native resolution best matches the
 * screen: round to nearest, never floor. Flooring (v0.1.7) always
 * upscaled tiles up to 2x, and with unfiltered bitmap scaling the
 * satellite layer looked very blurry/blocky when zooming in.
 * Capped at 19, the imagery service maximum; beyond its native
 * detail the provider itself has nothing sharper to give.
 */
fun tileZoomFor(metresPerPixel: Double, latDeg: Double): Int {
    if (!metresPerPixel.isFinite() || metresPerPixel <= 0) return 19
    val zoomFloat = ln(
        156543.03392 * cos(latDeg * Math.PI / 180) / metresPerPixel,
    ) / ln(2.0)
    return zoomFloat.roundToInt().coerceIn(1, 19)
}
