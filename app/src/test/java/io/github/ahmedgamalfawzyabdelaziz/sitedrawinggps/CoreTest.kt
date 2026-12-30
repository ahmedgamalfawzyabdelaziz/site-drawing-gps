package io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps

import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.Bounds
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.Calibration
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.DxfDrawing
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.DxfStats
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.Entity
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.EntityIndex
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.LayerInfo
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.Lod
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.DxfParser
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.Formats
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.Geo
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.LatLon
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.GpsVisibility
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.Measure
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.Pt
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.ViewTransform
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.bindDecisionCode
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.boundsLookLikeRedBelt
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.gpsVisibility
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.FollowDecision
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.followDecision
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.tileZoomFor
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.TileCachePolicy
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.DownloadProgress
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.bitmapCoversViewport
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.bitmapMatrixValues
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.northUpRasterOffset
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.rasterExtent
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.pickEntity
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.entityTypeArabic
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.normalizeDeg
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.smoothHeadingDeg
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.applyHomography
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.ExtrusionScreen
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.extrusionCandidates
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.planExtrusions
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.normalizeRotDeg
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.tiltCorners
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.tiltHomography
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.tiltInverseHomography
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.twistDeltaDeg
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.normalizeSearchText
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.searchEntities
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.isPureNumberQuery
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.buildRoadGraph
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.findRoute
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.roadLayersByName
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.suggestRoadLayers
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.stakeoutGuidance
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.shouldRecomputeRoute
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.writeStateAtomically
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.chooseStateFile
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.loadStateWithFallback
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.autosavedMessage
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.compareVersions
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.isNewerVersion
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.parseReleaseJson
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.parseSha256File
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.verifySha256
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.signerSetsMatch
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.sha256Hex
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
import java.io.File
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CoreTest {

    // Reference vector computed with PROJ (EPSG:4326 -> EPSG:22992).
    @Test
    fun redBeltForwardMatchesProj() {
        val en = Geo.latLonToRedBelt(30.0444, 31.2357)
        assertEquals(637570.8616664194, en.easting, 0.01)
        assertEquals(814926.6705967562, en.northing, 0.01)
    }

    @Test
    fun redBeltRoundTrip() {
        for ((lat, lon) in listOf(
            30.0444 to 31.2357, 29.9 to 31.1, 30.2 to 32.3, 31.2 to 29.9,
        )) {
            val en = Geo.latLonToRedBelt(lat, lon)
            val back = Geo.redBeltToLatLon(en.easting, en.northing)
            assertEquals(lat, back.lat, 1e-7)
            assertEquals(lon, back.lon, 1e-7)
        }
    }

    @Test
    fun datumShiftApplied() {
        val en = Geo.latLonToRedBelt(30.0, 31.0)
        val shift = hypot(en.easting - 615000, en.northing - 810000)
        assertTrue("shift $shift", shift in 50.0..300.0)
    }

    @Test
    fun calibrationRecoversKnownTransform() {
        val origin = LatLon(30.05, 31.25)
        val rot = 30 * Math.PI / 180
        fun toLatLon(x: Double, y: Double): LatLon {
            val east = cos(rot) * x - sin(rot) * y
            val north = sin(rot) * x + cos(rot) * y
            return LatLon(
                origin.lat + north / 111195,
                origin.lon + east / (111195 * cos(origin.lat * Math.PI / 180)),
            )
        }
        val drawing = listOf(Pt(0.0, 0.0), Pt(100.0, 0.0), Pt(0.0, 50.0))
        val cal = Calibration.fromLatLon(drawing, drawing.map { toLatLon(it.x, it.y) })
        assertNotNull(cal)
        assertTrue(cal!!.maxResidual < 0.05)
        assertEquals(1.0, cal.scale(), 0.01)
        val centre = cal.drawingToLatLon(50.0, 25.0)
        val back = cal.latLonToDrawing(centre.lat, centre.lon)
        assertEquals(50.0, back.x, 0.01)
        assertEquals(25.0, back.y, 0.01)
    }

    @Test
    fun collinearCalibrationRejected() {
        val drawing = listOf(Pt(0.0, 0.0), Pt(50.0, 0.0), Pt(100.0, 0.0))
        val ground = listOf(
            LatLon(30.05, 31.25), LatLon(30.05, 31.2505), LatLon(30.05, 31.251),
        )
        assertNull(Calibration.fromLatLon(drawing, ground))
    }

    private fun sampleDxf(): String {
        // Unit tests run from the module dir; the sample lives in assets
        // and at the repo root.
        val candidates = listOf(
            File("src/main/assets/sample.dxf"),
            File("app/src/main/assets/sample.dxf"),
            File("../samples/sample.dxf"),
        )
        return candidates.first { it.exists() }.readText()
    }

    @Test
    fun parsesSampleLayersEntitiesUnits() {
        val d = DxfParser.parse(sampleDxf())
        assertEquals(6, d.insUnits)
        assertEquals(
            listOf("NOTES", "PLOTS", "ROADS"),
            d.layers.map { it.name }.sorted(),
        )
        val building = d.entities.first { it.layer == "PLOTS" }
        assertEquals("polyline", building.type)
        assertTrue(building.closed)
        assertEquals(
            listOf(Pt(2.0, 2.0), Pt(36.0, 2.0), Pt(36.0, 30.0), Pt(2.0, 30.0)),
            building.points,
        )
        assertEquals(952.0, Measure.polygonArea(building.points), 1e-9)
        assertEquals(34.0, Measure.distance(building.points[0], building.points[1]), 1e-9)
    }

    @Test
    fun circleArcInsertTextBounds() {
        val d = DxfParser.parse(sampleDxf())
        val circle = d.entities.first { it.type == "circle" }
        assertEquals(Pt(232.0, 150.0), circle.center)
        assertEquals(13.0, circle.radius, 1e-9)
        assertEquals(1, d.stats.insertsExpanded)
        assertTrue(d.entities.any { it.text == "Synthetic sample layout" })
        assertEquals(-14.0, d.bounds!!.minX, 1e-9)
        assertEquals(254.0, d.bounds!!.maxX, 1e-9)
        assertEquals(-14.0, d.bounds!!.minY, 1e-9)
        assertEquals(174.0, d.bounds!!.maxY, 1e-9)
    }

    @Test
    fun bulgeArcTessellated() {
        // Semicircle bulge=1 from (0,0) to (10,0): arc must bulge to y=-5
        // (positive bulge = counter-clockwise from start to end).
        val dxf = """
            0
            SECTION
            2
            ENTITIES
            0
            LWPOLYLINE
            8
            0
            90
            2
            70
            0
            10
            0
            20
            0
            42
            1
            10
            10
            20
            0
            0
            ENDSEC
            0
            EOF
        """.trimIndent()
        val d = DxfParser.parse(dxf)
        val pts = d.entities.first().points
        assertTrue(pts.size > 4)
        assertEquals(-5.0, pts.minOf { it.y }, 0.01)
        assertEquals(15.71, Measure.polylineLength(pts), 0.05)
    }

    @Test
    fun rejectsNonDxf() {
        try {
            DxfParser.parse("hello world")
            throw AssertionError("should have thrown")
        } catch (expected: IllegalArgumentException) {
            // ok
        }
    }

    @Test
    fun streamingParseSkipsHugeIrrelevantSections() {
        // Converted drawings carry large OBJECTS/CLASSES sections; the
        // streaming parser must drop them as they pass, not retain them.
        val sb = StringBuilder()
        sb.append("0\nSECTION\n2\nOBJECTS\n")
        repeat(200_000) { sb.append("0\nDICTIONARY\n5\nABC$it\n330\n0\n") }
        sb.append("0\nENDSEC\n")
        sb.append(sampleDxf())
        val d = DxfParser.parse(
            java.io.BufferedReader(java.io.StringReader(sb.toString())),
        )
        assertTrue(d.entities.isNotEmpty())
        assertEquals(6, d.insUnits)
    }

    @Test
    fun corruptAndTruncatedDxfRejectedCleanly() {
        for (bad in listOf("", "0\nSECTION\n2\nENTITIES\n0\nLINE\n10\n", "garbage")) {
            try {
                val d = DxfParser.parse(bad)
                // Truncated-but-sectioned input must not crash; it may
                // parse to partial/no geometry, which the UI reports.
                assertTrue(d.entities.size <= 1)
            } catch (expected: IllegalArgumentException) {
                // ok
            }
        }
    }

    @Test
    fun formatSniffing() {
        assertEquals(Formats.Kind.DWG, Formats.sniff("AC1032xxxx".toByteArray()))
        assertEquals("R2018", Formats.dwgVersion("AC1032xxxx".toByteArray()))
        assertEquals(Formats.Kind.PDF, Formats.sniff("%PDF-1.7".toByteArray()))
        assertEquals(
            Formats.Kind.IMAGE,
            Formats.sniff(byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47)),
        )
        assertEquals(Formats.Kind.DXF, Formats.sniff("0\nSECTION\n".toByteArray()))
        assertNull(Formats.sniff("random".toByteArray()))
    }

    @Test
    fun csvGuard() {
        assertEquals("'=SUM(A1)", Measure.csvCell("=SUM(A1)"))
        assertEquals("\"a,b\"", Measure.csvCell("a,b"))
        assertEquals("plain", Measure.csvCell("plain"))
    }

    @Test
    fun calibrationRejectsNearCollinearAndOutliers() {
        val drawing = listOf(Pt(0.0, 0.0), Pt(100.0, 0.0), Pt(0.0, 100.0))
        // Near-collinear ground points.
        val collinear = listOf(
            LatLon(30.0, 31.0), LatLon(30.0009, 31.0), LatLon(30.0018, 31.00001),
        )
        assertEquals(null, Calibration.fromLatLon(drawing, collinear))
        // Out-of-range latitude (swapped-looking).
        val swapped = listOf(
            LatLon(131.0, 30.0), LatLon(131.001, 30.0), LatLon(131.0, 30.001),
        )
        assertEquals(null, Calibration.fromLatLon(drawing, swapped))
        // Implausible spread (typo tens of km away).
        val far = listOf(
            LatLon(30.0, 31.0), LatLon(30.001, 31.0), LatLon(31.0, 32.0),
        )
        assertEquals(null, Calibration.fromLatLon(drawing, far))
        // Sane triangle still calibrates.
        val sane = listOf(
            LatLon(30.0, 31.0), LatLon(30.0009, 31.0), LatLon(30.0, 31.001),
        )
        assertTrue(Calibration.fromLatLon(drawing, sane) != null)
    }

    // Regression for the v0.1.3 ANR: a very-large-drawing drawing was drawn
    // entity-by-entity on the main thread every frame. Rendering now
    // goes through this spatial index + LOD on a background thread.
    @Test
    fun entityIndexQueriesOnlyViewport() {
        val entities = mutableListOf<Entity>()
        for (i in 0 until 10_000) {
            val x = (i % 100) * 10.0
            val y = (i / 100) * 10.0
            entities.add(
                Entity("line", "L${i % 600}", listOf(Pt(x, y), Pt(x + 2, y + 2))),
            )
        }
        // One drawing-spanning entity (goes to the always-checked list).
        entities.add(Entity("line", "L0", listOf(Pt(0.0, 0.0), Pt(1000.0, 1000.0))))
        val layers = (0 until 600).map { LayerInfo("L$it", 0xFFE8E8ED, true) }
        val drawing = DxfDrawing(
            entities, layers, Bounds(0.0, 0.0, 1000.0, 1000.0),
            null, null, DxfStats(emptyMap(), 0, false),
        )
        val index = EntityIndex(drawing)
        val hits = index.query(Bounds(100.0, 100.0, 200.0, 200.0))
        assertTrue("hits ${hits.size}", hits.size in 50..400)
        assertTrue(hits.contains(entities.lastIndex))
        assertEquals(hits.size, hits.toSet().size)
        val all = index.query(Bounds(-10.0, -10.0, 1010.0, 1010.0))
        assertEquals(entities.size, all.size)
    }

    @Test
    fun lodSkipsTinyGeometryAndIllegibleText() {
        assertTrue(!Lod.visible("line", 0.5, 0.5, 0.0))
        assertTrue(Lod.visible("line", 5.0, 0.1, 0.0))
        assertTrue(!Lod.visible("text", 50.0, 3.0, 3.0))
        assertTrue(Lod.visible("text", 50.0, 12.0, 12.0))
        assertTrue(Lod.visible("point", 0.0, 0.0, 0.0))
    }

    @Test
    fun lodSimplifyCollapsesDensePoints() {
        val pts = (0..100).map { Pt(it * 0.1, 0.0) }
        val simplified = Lod.simplify(pts, 1.0)
        assertTrue("simplified ${simplified.size}", simplified.size in 8..14)
        assertEquals(pts.first(), simplified.first())
        assertEquals(pts.last(), simplified.last())
    }

    // --- Gesture view transform (v0.1.7 user report: one-finger drag
    // did not move the drawing, pinch zoom threw it elsewhere) ---

    @Test
    fun oneFingerPanMovesDrawingByDragDelta() {
        val view = ViewTransform.fit(Bounds(0.0, 0.0, 200.0, 100.0), 1080.0, 1600.0)
        val p = Pt(50.0, 25.0)
        val before = view.drawingToScreen(p)
        val after = view.pannedBy(120.0, -80.0).drawingToScreen(p)
        assertEquals(before.x + 120.0, after.x, 1e-9)
        assertEquals(before.y - 80.0, after.y, 1e-9)
    }

    @Test
    fun pinchZoomKeepsPointUnderCentroidFixed() {
        var view = ViewTransform.fit(Bounds(0.0, 0.0, 200.0, 100.0), 1080.0, 1600.0)
        // Pan first: anchoring must hold from any starting view.
        view = view.pannedBy(-300.0, 150.0)
        for (zoom in listOf(2.0, 0.5, 1.37, 0.73)) {
            val cx = 400.0
            val cy = 900.0
            val anchor = view.screenToDrawing(cx, cy)
            val zoomed = view.zoomedAt(cx, cy, 0.0, 0.0, zoom)
            val back = zoomed.drawingToScreen(anchor)
            assertEquals("zoom $zoom x", cx, back.x, 1e-6)
            assertEquals("zoom $zoom y", cy, back.y, 1e-6)
            assertEquals(view.scale * zoom, zoomed.scale, 1e-9)
            view = zoomed
        }
    }

    @Test
    fun pinchZoomWithCentroidMoveFollowsFingers() {
        val view = ViewTransform.fit(Bounds(0.0, 0.0, 200.0, 100.0), 1080.0, 1600.0)
        val cx = 500.0
        val cy = 800.0
        val anchor = view.screenToDrawing(cx, cy)
        // Centroid also drifts by (30, -20) while zooming in.
        val zoomed = view.zoomedAt(cx, cy, 30.0, -20.0, 1.8)
        val back = zoomed.drawingToScreen(anchor)
        assertEquals(cx + 30.0, back.x, 1e-6)
        assertEquals(cy - 20.0, back.y, 1e-6)
    }

    @Test
    fun gpsDotInsideExtentsMapsInsideViewportAtFit() {
        val bounds = Bounds(0.0, 0.0, 200.0, 100.0)
        val view = ViewTransform.fit(bounds, 1080.0, 1600.0)
        val vis = gpsVisibility(Pt(100.0, 50.0), bounds, view, 1080.0, 1600.0)
        assertTrue("expected OnScreen, got $vis", vis is GpsVisibility.OnScreen)
    }

    @Test
    fun gpsDotOffScreenAndOutsideDrawingAreReported() {
        val bounds = Bounds(0.0, 0.0, 200.0, 100.0)
        var view = ViewTransform.fit(bounds, 1080.0, 1600.0)
        // Zoom deep into a corner: centre point leaves the viewport.
        view = view.zoomedAt(100.0, 100.0, 0.0, 0.0, 20.0)
        val off = gpsVisibility(Pt(100.0, 50.0), bounds, view, 1080.0, 1600.0)
        assertTrue("expected OffScreen, got $off", off is GpsVisibility.OffScreen)
        // A fix far outside the drawing must say so, with distance.
        val out = gpsVisibility(
            Pt(500.0, 50.0), bounds,
            ViewTransform.fit(bounds, 1080.0, 1600.0), 1080.0, 1600.0,
        )
        assertTrue("expected OutsideDrawing, got $out", out is GpsVisibility.OutsideDrawing)
        assertEquals(300.0, (out as GpsVisibility.OutsideDrawing).distanceUnits, 1e-9)
        // Edge indicator stays inside the canvas.
        assertTrue(out.edgeX in 0.0..1080.0 && out.edgeY in 0.0..1600.0)
    }

    @Test
    fun redBeltBoundsDetectedLocalBoundsNotGuessed() {
        assertTrue(
            boundsLookLikeRedBelt(Bounds(637_000.0, 814_000.0, 638_000.0, 815_000.0)),
        )
        assertTrue(!boundsLookLikeRedBelt(Bounds(0.0, 0.0, 1_000.0, 975.0)))
        assertTrue(!boundsLookLikeRedBelt(Bounds(-20.0, -10.0, 165.0, 60.0)))
    }

    @Test
    fun outlierEntitiesDoNotInflateFitOrBlockAutoBind() {
        // v0.2.4 phone report: drawings opened tiny, no GPS point,
        // no satellite. Far stray entities inflated bounds past the
        // auto-bind span limit. Robust bounds must recover the site.
        val entities = (0 until 200).map { i ->
            Entity("LINE", "0", listOf(
                Pt(637_000.0 + i * 5, 814_000.0 + i * 5),
                Pt(637_005.0 + i * 5, 814_005.0 + i * 5),
            ))
        } + Entity("LINE", "0", listOf(Pt(0.0, 0.0), Pt(10.0, 10.0)))
        val full = Bounds(0.0, 0.0, 638_000.0, 815_000.0)
        assertTrue(!boundsLookLikeRedBelt(full))
        val robust = DxfParser.robustBounds(entities, full)
        assertTrue("robust=$robust", boundsLookLikeRedBelt(robust))
        assertTrue(robust.width < 2_000)
        assertEquals("auto-redbelt-robust", bindDecisionCode(full, robust))
        // Local drawing: clear unbound code, never guessed.
        val local = Bounds(0.0, 0.0, 1_000.0, 975.0)
        assertEquals("none-local", bindDecisionCode(local, local))
        // Uniform drawing: robust bounds stay the full bounds.
        val uniform = (0 until 200).map { i ->
            Entity("LINE", "0", listOf(Pt(i * 5.0, i * 5.0), Pt(i * 5.0 + 5, i * 5.0 + 5)))
        }
        val ub = Bounds(0.0, 0.0, 1_000.0, 1_000.0)
        assertEquals(ub, DxfParser.robustBounds(uniform, ub))
    }

    @Test
    fun redBeltAutoTiePlacesKnownFixInsideGridDrawing() {
        // A drawing already on Red Belt coordinates: a fix at the
        // PROJ reference point must land on its grid coordinates.
        val cal = Calibration.fromRedBeltOffset(0.0, 0.0, 637570.0, 814926.0)
        assertNotNull(cal)
        val pt = cal!!.latLonToDrawing(30.0444, 31.2357)
        assertEquals(637570.86, pt.x, 2.0)
        assertEquals(814926.67, pt.y, 2.0)
    }

    @Test
    fun diagnosticsShareTextCarriesLogAndCapsTail() {
        // Receivers that drop the .txt attachment must still get the
        // log as EXTRA_TEXT, most recent lines included, capped.
        val small = diagnosticsShareText("line one\nlatest stage\n")
        assertTrue(small.contains("site-drawing-gps diagnostics"))
        assertTrue(small.contains("latest stage"))
        val big = (1..5000).joinToString("\n") { "stage $it" } + "\nFINAL LINE"
        val capped = diagnosticsShareText(big, maxChars = 4000)
        assertTrue("cap exceeded: ${capped.length}", capped.length <= 4000)
        assertTrue(capped.contains("truncated"))
        assertTrue("recent tail lost", capped.contains("FINAL LINE"))
    }

    @Test
    fun tileZoomMatchesScreenResolution() {
        // Native metres-per-pixel at lat 30 for z17/18/19.
        fun mpp(z: Int) = 156543.03392 * cos(30.0 * Math.PI / 180) / (1 shl z)
        assertEquals(17, tileZoomFor(mpp(17), 30.0))
        assertEquals(18, tileZoomFor(mpp(18), 30.0))
        assertEquals(19, tileZoomFor(mpp(19), 30.0))
        // Zooming in (smaller mpp) must request sharper tiles, and
        // never floor to a level upscaled ~2x (v0.1.7 blur).
        assertEquals(18, tileZoomFor(mpp(17) / 1.6, 30.0))
        assertTrue(tileZoomFor(0.3, 30.0) > tileZoomFor(1.2, 30.0))
        // Caps: provider maximum and sane minimum.
        assertEquals(19, tileZoomFor(0.01, 30.0))
        assertEquals(1, tileZoomFor(1e7, 30.0))
    }

    @Test
    fun rotationTransformRoundTripsAtCompassAngles() {
        // Heading-up: rotation = -heading. Point mapping must
        // invert exactly at 0/90/180 and arbitrary angles, or the
        // GPS dot / measurement taps land in the wrong place.
        for (rot in listOf(0.0, -90.0, -180.0, -37.0, 123.0)) {
            val v = ViewTransform(2.5, 400.0, 700.0, rot)
            val p = Pt(123.0, 45.0)
            val scr = v.drawingToScreen(p)
            val back = v.screenToDrawing(scr.x, scr.y)
            assertEquals("rot=$rot x", p.x, back.x, 1e-9)
            assertEquals("rot=$rot y", p.y, back.y, 1e-9)
        }
        // Facing east (heading 90, rotation -90): a point north of
        // the user (drawing +y) must appear to the LEFT of screen
        // centre, and a point east (+x) at the TOP.
        val east = ViewTransform(1.0, 500.0, 500.0, -90.0)
        val northPt = east.drawingToScreen(Pt(0.0, 100.0))
        assertTrue("north should be left: $northPt", northPt.x < 500.0)
        assertEquals(500.0, northPt.y, 1e-9)
        val eastPt = east.drawingToScreen(Pt(100.0, 0.0))
        assertEquals(500.0, eastPt.x, 1e-9)
        assertTrue("east should be up: $eastPt", eastPt.y < 500.0)
    }

    @Test
    fun gesturesStayAnchoredUnderRotation() {
        val v = ViewTransform(2.0, 300.0, 600.0, -64.0)
        // Pinch: anchor drawing point stays under moved centroid.
        val anchorBefore = v.screenToDrawing(450.0, 800.0)
        val zoomed = v.zoomedAt(450.0, 800.0, 30.0, -20.0, 1.8)
        val anchorAfter = zoomed.screenToDrawing(480.0, 780.0)
        assertEquals(anchorBefore.x, anchorAfter.x, 1e-9)
        assertEquals(anchorBefore.y, anchorAfter.y, 1e-9)
        assertEquals(-64.0, zoomed.rotationDeg, 1e-9)
        // Pan follows the finger exactly at any rotation.
        val panned = v.pannedBy(50.0, -30.0)
        val a = v.drawingToScreen(Pt(10.0, 10.0))
        val b = panned.drawingToScreen(Pt(10.0, 10.0))
        assertEquals(50.0, b.x - a.x, 1e-9)
        assertEquals(-30.0, b.y - a.y, 1e-9)
        // Rotating keeps the centre drawing point pinned.
        val centreBefore = v.screenToDrawing(540.0, 900.0)
        val rotated = v.withRotation(-170.0, 540.0, 900.0)
        val centreAfter = rotated.screenToDrawing(540.0, 900.0)
        assertEquals(centreBefore.x, centreAfter.x, 1e-9)
        assertEquals(centreBefore.y, centreAfter.y, 1e-9)
        // Centring the GPS dot works rotated.
        val centred = v.centeredOn(Pt(80.0, 60.0), 1080.0, 1800.0)
        val dot = centred.drawingToScreen(Pt(80.0, 60.0))
        assertEquals(540.0, dot.x, 1e-9)
        assertEquals(900.0, dot.y, 1e-9)
    }

    @Test
    fun headingSmoothingWrapsTheShortWay() {
        assertEquals(0.0, normalizeDeg(360.0), 1e-9)
        assertEquals(350.0, normalizeDeg(-10.0), 1e-9)
        // 359 -> 1 must move +2 worth, not sweep backwards.
        val s = smoothHeadingDeg(359.0, 1.0, 0.5)
        assertEquals(0.0, s, 1e-9)
        val s2 = smoothHeadingDeg(10.0, 350.0, 0.5)
        assertEquals(0.0, s2, 1e-9)
        assertEquals(45.0, smoothHeadingDeg(0.0, 90.0, 0.5), 1e-9)
    }

    @Test
    fun compassBitmapCoversViewportAtEveryHeading() {
        // v0.2.5 phone report: compass on -> drawing disappears,
        // "drawing…" flickers. Tall viewport diagonal exceeds
        // width+55% margin, so coverage never passed and the
        // render loop repeated forever. The compass raster must
        // cover at every heading while rotating around centre,
        // with no re-raster needed for rotation alone.
        val w = 1080.0
        val h = 2400.0
        val scale = 0.01
        // Drawing point pinned at screen centre, large grid coords.
        val centre = Pt(400_000.0, 800_000.0)
        val base = ViewTransform(scale, 0.0, 0.0)
            .centeredOn(centre, w, h)
        val ext = rasterExtent(w, h, 0.55, coverRotation = true)
        var heading = 0.0
        while (heading < 360.0) {
            val v = base.withRotation(-heading, w / 2, h / 2)
            assertTrue(
                "heading=$heading must be covered",
                bitmapCoversViewport(
                    scale, base.ox, base.oy,
                    ext[2], ext[3], ext[0], ext[1],
                    v.scale, v.ox, v.oy, w, h, v.rotationDeg,
                ),
            )
            heading += 7.0
        }
        // Old margin really was insufficient (regression guard).
        val old = rasterExtent(w, h, 0.55, coverRotation = false)
        val sideways = base.withRotation(-90.0, w / 2, h / 2)
        assertTrue(
            !bitmapCoversViewport(
                scale, base.ox, base.oy,
                old[2], old[3], old[0], old[1],
                sideways.scale, sideways.ox, sideways.oy,
                w, h, sideways.rotationDeg,
            ),
        )
        // Zoom with compass: beyond sharpness band needs re-raster,
        // inside it does not (bounded renders, no loop).
        val rot = base.withRotation(-40.0, w / 2, h / 2)
        for ((zoom, covered) in listOf(1.2 to true, 2.0 to false, 0.5 to false)) {
            val z = rot.zoomedAt(w / 2, h / 2, 0.0, 0.0, zoom)
            assertEquals(
                "zoom=$zoom",
                covered,
                bitmapCoversViewport(
                    scale, base.ox, base.oy, ext[2], ext[3], ext[0], ext[1],
                    z.scale, z.ox, z.oy, w, h, z.rotationDeg,
                ),
            )
        }
    }

    @Test
    fun bitmapMatrixKeepsCentrePinnedUnderRotation() {
        // Bitmap pixel at the raster centre must map to the screen
        // centre at any heading/scale, even with huge view offsets
        // (deep zoom on national-grid coordinates).
        val w = 1080.0
        val h = 2400.0
        val scale = 2.0
        val centre = Pt(400_000.0, 800_000.0)
        val base = ViewTransform(scale, 0.0, 0.0)
            .centeredOn(centre, w, h)
        val ext = rasterExtent(w, h, 0.55, coverRotation = true)
        val res = 0.5
        // Bitmap pixel of screen centre at raster time.
        val cu = (w / 2 - ext[2]) * res
        val cv = (h / 2 - ext[3]) * res
        for (heading in listOf(0.0, 37.0, 90.0, 181.0, 359.0)) {
            val v = base.withRotation(-heading, w / 2, h / 2)
            val m = bitmapMatrixValues(
                scale, base.ox, base.oy, ext[2], ext[3], res,
                v.scale, v.ox, v.oy, v.rotationDeg,
            )
            val x = m[0] * cu + m[1] * cv + m[2]
            val y = m[3] * cu + m[4] * cv + m[5]
            assertEquals("heading=$heading x", w / 2, x, 1e-6)
            assertEquals("heading=$heading y", h / 2, y, 1e-6)
        }
    }

    @Test
    fun rasterWhileCompassRotatedKeepsAnchorInsideBitmap() {
        // v0.2.8 screen recording: compass ON -> lines vanish,
        // OFF -> return. The re-raster triggered by compass-on
        // used the rotated view offsets for a north-up bitmap,
        // placing entities outside it (drawn>0, blank screen).
        // Normalised north-up offsets must put the centre anchor
        // at the bitmap centre at every heading, and coverage
        // must then pass with no idle re-raster loop.
        val w = 1080.0
        val h = 2400.0
        val scale = 0.01
        val centre = Pt(400_000.0, 800_000.0)
        val base = ViewTransform(scale, 0.0, 0.0)
            .centeredOn(centre, w, h)
        val ext = rasterExtent(w, h, 0.55, coverRotation = true)
        for (heading in listOf(0.0, 37.0, 90.0, 181.0, 270.0, 359.0)) {
            val v = base.withRotation(-heading, w / 2, h / 2)
            val off = northUpRasterOffset(v, w, h)
            // Anchor in north-up raster layout = screen centre,
            // inside the bitmap rect.
            assertEquals("heading=$heading ox", base.ox, off[0], 1e-6)
            assertEquals("heading=$heading oy", base.oy, off[1], 1e-6)
            assertTrue(
                "heading=$heading anchor outside bitmap",
                w / 2 in ext[2]..(ext[2] + ext[0]) &&
                    h / 2 in ext[3]..(ext[3] + ext[1]),
            )
            // Old behaviour really was broken at sideways
            // headings: rotated offsets put the anchor's
            // north-up position far outside the bitmap.
            if (heading == 90.0) {
                val qx = v.ox + centre.x * scale
                val qy = v.oy - centre.y * scale
                assertTrue(
                    "old offsets unexpectedly inside bitmap",
                    qx !in ext[2]..(ext[2] + ext[0]) ||
                        qy !in ext[3]..(ext[3] + ext[1]),
                )
            }
            // Coverage passes at the raster heading and while
            // rotating further: no ~1/s idle re-renders.
            var h2 = 0.0
            while (h2 < 360.0) {
                val v2 = base.withRotation(-h2, w / 2, h / 2)
                assertTrue(
                    "raster heading=$heading view heading=$h2",
                    bitmapCoversViewport(
                        scale, off[0], off[1],
                        ext[2], ext[3], ext[0], ext[1],
                        v2.scale, v2.ox, v2.oy, w, h, v2.rotationDeg,
                    ),
                )
                h2 += 15.0
            }
        }
    }

    @Test
    fun fitWithCompassRotationCentresWholeDrawing() {
        // Phone report 2026-12-28: compass on, far from site,
        // drawing disappeared and fit did not re-centre it.
        // Fit must centre the robust bounds and keep every
        // corner on screen at any heading.
        val bounds = Bounds(400_000.0, 800_000.0, 401_000.0, 800_400.0)
        val w = 1080.0
        val h = 2400.0
        for (heading in listOf(0.0, 30.0, 90.0, 137.0, 200.0, 359.0)) {
            val v = ViewTransform.fit(bounds, w, h, -heading)
            val centre = v.drawingToScreen(Pt(400_500.0, 800_200.0))
            assertEquals("heading=$heading cx", w / 2, centre.x, 1e-6)
            assertEquals("heading=$heading cy", h / 2, centre.y, 1e-6)
            for (corner in listOf(
                Pt(bounds.minX, bounds.minY), Pt(bounds.maxX, bounds.minY),
                Pt(bounds.minX, bounds.maxY), Pt(bounds.maxX, bounds.maxY),
            )) {
                val s = v.drawingToScreen(corner)
                assertTrue(
                    "heading=$heading corner=$corner screen=$s",
                    s.x in 0.0..w && s.y in 0.0..h,
                )
            }
            // Rotating further around screen centre (compass
            // updates) never moves the centre off screen.
            val turned = v.withRotation(-heading - 45.0, w / 2, h / 2)
            val c2 = turned.drawingToScreen(Pt(400_500.0, 800_200.0))
            assertEquals(w / 2, c2.x, 1e-6)
            assertEquals(h / 2, c2.y, 1e-6)
        }
    }

    @Test
    fun farGpsInsideInflatedFullBoundsIsOutsideRobustBounds() {
        // Same report: full bounds inflated by a far outlier
        // made a distant user count as inside the drawing, so
        // GPS follow flung the view to them (drawn=0) and
        // undid fit. Against robust bounds they are outside,
        // and follow (OffScreen only) never centres on them.
        val robust = Bounds(400_000.0, 800_000.0, 401_000.0, 800_400.0)
        val full = Bounds(0.0, 0.0, 401_000.0, 800_400.0)
        val far = Pt(200_000.0, 400_000.0)
        val view = ViewTransform.fit(robust, 1080.0, 2400.0, -80.0)
        val againstFull = gpsVisibility(far, full, view, 1080.0, 2400.0)
        assertTrue(againstFull is GpsVisibility.OffScreen)
        val againstRobust = gpsVisibility(far, robust, view, 1080.0, 2400.0)
        assertTrue(againstRobust is GpsVisibility.OutsideDrawing)
    }

    @Test
    fun farGpsNeverDragsViewEvenOnExplicitLocate() {
        // v0.2.7 phone report: far from the site, turning GPS on
        // made the drawing vanish; fit only worked with GPS off.
        // Every GPS view move is gated: far = blocked, explicit
        // locate included; near/inside = drag; on screen = stay.
        val robust = Bounds(400_000.0, 800_000.0, 401_000.0, 800_400.0)
        val fit = ViewTransform.fit(robust, 1080.0, 2400.0)
        val far = Pt(200_000.0, 400_000.0)
        assertTrue(
            followDecision(far, robust, fit, 1080.0, 2400.0, explicit = false)
                is FollowDecision.BlockedFar,
        )
        assertTrue(
            followDecision(far, robust, fit, 1080.0, 2400.0, explicit = true)
                is FollowDecision.BlockedFar,
        )
        // Just outside the fence: near enough to centre on.
        val atFence = Pt(400_500.0, 800_430.0)
        assertEquals(
            FollowDecision.Drag,
            followDecision(atFence, robust, fit, 1080.0, 2400.0, explicit = true),
        )
        // Inside and on screen at fit: view stays untouched.
        val inside = Pt(400_500.0, 800_200.0)
        assertEquals(
            FollowDecision.Stay,
            followDecision(inside, robust, fit, 1080.0, 2400.0, explicit = false),
        )
        // Walking: zoomed in, point just off-screen -> follow drags.
        val zoomed = fit.zoomedAt(540.0, 1200.0, 0.0, 0.0, 8.0)
        val nearOffScreen = zoomed.screenToDrawing(540.0, -200.0)
        assertEquals(
            FollowDecision.Drag,
            followDecision(
                nearOffScreen, robust, zoomed, 1080.0, 2400.0,
                explicit = false,
            ),
        )
        // Inside the bounds rectangle but a huge jump from the
        // current view (empty corner): auto follow must not fling
        // the drawing away; explicit locate still may go there.
        val emptyCorner = Pt(400_010.0, 800_390.0)
        val deepZoom = ViewTransform.fit(robust, 1080.0, 2400.0)
            .zoomedAt(540.0, 1200.0, 0.0, 0.0, 40.0)
        assertTrue(
            followDecision(
                emptyCorner, robust, deepZoom, 1080.0, 2400.0,
                explicit = false,
            ) is FollowDecision.BlockedFar,
        )
        assertEquals(
            FollowDecision.Drag,
            followDecision(
                emptyCorner, robust, deepZoom, 1080.0, 2400.0,
                explicit = true,
            ),
        )
        // Compass rotation changes nothing: far stays blocked.
        val rotated = ViewTransform.fit(robust, 1080.0, 2400.0, -80.0)
        assertTrue(
            followDecision(far, robust, rotated, 1080.0, 2400.0, explicit = false)
                is FollowDecision.BlockedFar,
        )
    }

    @Test
    fun downloadProgressPercentMovesAndLabels() {
        // Fake throttled download: percent must move 0 -> 100,
        // never freeze, with MB and speed in the label.
        val total = 4_400_000L
        var last = -1
        for (done in listOf(0L, 440_000L, 2_200_000L, 4_399_999L, total)) {
            val p = DownloadProgress(done, total, 1_048_576.0)
            assertTrue(p.percent!! >= last)
            last = p.percent!!
            assertTrue(p.label().contains("٪"))
            assertTrue(p.label().contains("ميجا"))
        }
        assertEquals(0, DownloadProgress(0, total, 0.0).percent)
        assertEquals(50, DownloadProgress(total / 2, total, 0.0).percent)
        assertEquals(100, DownloadProgress(total, total, 0.0).percent)
        // Unknown size: indeterminate percent, MB still shown.
        val unknown = DownloadProgress(1_048_576, -1, 524_288.0)
        assertEquals(null, unknown.percent)
        assertTrue(unknown.label().contains("1.0 ميجا"))
    }

    @Test
    fun tileCacheEvictsOldestBeyondCapAndExpires() {
        val mb = 1024L * 1024
        val entries = listOf(
            TileCachePolicy.Entry("old", 80 * mb, 1000),
            TileCachePolicy.Entry("mid", 80 * mb, 2000),
            TileCachePolicy.Entry("new", 80 * mb, 3000),
        )
        // 240MB > 200MB cap: only the oldest goes.
        assertEquals(listOf("old"), TileCachePolicy.evictions(entries))
        assertTrue(
            TileCachePolicy.evictions(entries.take(2)).isEmpty(),
        )
        val now = 100L * 24 * 60 * 60 * 1000
        assertTrue(TileCachePolicy.isFresh(now - 1000, now))
        assertTrue(
            !TileCachePolicy.isFresh(
                now - TileCachePolicy.MAX_AGE_MS - 1, now,
            ),
        )
    }

    @Test
    fun updateVersionComparisonAndReleaseParsing() {
        assertTrue(isNewerVersion("0.2.0", "0.1.9"))
        assertTrue(isNewerVersion("v1.0.0", "0.9.9"))
        assertTrue(!isNewerVersion("0.2.0", "0.2.0"))
        assertTrue(!isNewerVersion("0.1.9", "0.2.0"))
        assertEquals(0, compareVersions("v0.2.0", "0.2.0"))
        // Real GitHub shape: each asset nests an "uploader"
        // object between "name" and "browser_download_url".
        // The v0.2.0 parser forbade braces in that gap, so it
        // never matched a real payload and no banner appeared.
        val json = """
            {"tag_name":"v0.3.1","name":"v0.3.1",
             "author":{"login":"someone","id":1,"type":"User"},
             "assets":[
              {"url":"https://api.github.com/x/assets/1","id":1,
               "name":"site-drawing-gps-0.3.1.apk","label":null,
               "uploader":{"login":"someone","id":1,"type":"User"},
               "content_type":"application/vnd.android.package-archive",
               "state":"uploaded","size":123,"download_count":4,
               "browser_download_url":"https://example.invalid/app.apk"},
              {"url":"https://api.github.com/x/assets/2","id":2,
               "name":"site-drawing-gps-0.3.1.apk.sha256","label":null,
               "uploader":{"login":"someone","id":1,"type":"User"},
               "content_type":"application/octet-stream",
               "state":"uploaded","size":90,"download_count":2,
               "browser_download_url":"https://example.invalid/app.apk.sha256"}
            ]}
        """.trimIndent()
        val info = parseReleaseJson(json)
        assertNotNull(info)
        assertEquals("0.3.1", info!!.version)
        assertEquals("https://example.invalid/app.apk", info.apkUrl)
        assertEquals(
            "https://example.invalid/app.apk.sha256", info.sha256Url,
        )
        assertNull(parseReleaseJson("{}"))
        assertNull(parseReleaseJson("not json"))
        assertNull(parseReleaseJson("""{"tag_name":"v1.0.0","assets":[]}"""))
    }

    @Test
    fun updateCheckOutcomesAndThrottle() {
        val body = """
            {"tag_name":"v0.2.1","assets":[
              {"name":"site-drawing-gps-0.2.1.apk",
               "uploader":{"login":"someone","id":1},
               "browser_download_url":"https://example.invalid/a.apk"},
              {"name":"site-drawing-gps-0.2.1.apk.sha256",
               "uploader":{"login":"someone","id":1},
               "browser_download_url":"https://example.invalid/a.apk.sha256"}
            ]}
        """.trimIndent()
        val available = evaluateUpdateCheck(200, body, "0.2.0")
        assertEquals(UpdateCheckOutcome.AVAILABLE, available.outcome)
        assertEquals("available", available.code)
        assertEquals("0.2.1", available.info!!.version)
        assertEquals(
            "https://example.invalid/a.apk.sha256",
            available.info!!.sha256Url,
        )
        val current = evaluateUpdateCheck(200, body, "0.2.1")
        assertEquals(UpdateCheckOutcome.UP_TO_DATE, current.outcome)
        assertEquals("up-to-date", current.code)
        // Every failure is a named outcome, never silence.
        assertEquals(
            "http-403", evaluateUpdateCheck(403, "{}", "0.2.0").code,
        )
        assertEquals(
            UpdateCheckOutcome.FAILED,
            evaluateUpdateCheck(404, null, "0.2.0").outcome,
        )
        assertEquals(
            "parse-failed", evaluateUpdateCheck(200, "{}", "0.2.0").code,
        )
        assertEquals(
            "network-UnknownHostException",
            evaluateUpdateCheck(
                null, null, "0.2.0", "UnknownHostException",
            ).code,
        )
        assertTrue(updateCheckFailureReason("http-403").isNotBlank())
        assertTrue(
            updateCheckFailureReason("network-UnknownHostException")
                .isNotBlank(),
        )
        assertTrue(updateCheckFailureReason("parse-failed").isNotBlank())
        // Automatic recheck throttle: 30 minutes.
        val t0 = 1_000_000L
        assertTrue(shouldAutoCheckUpdates(0L, t0))
        assertTrue(!shouldAutoCheckUpdates(t0, t0 + 60_000))
        assertTrue(!shouldAutoCheckUpdates(t0, t0 + 29 * 60_000))
        assertTrue(shouldAutoCheckUpdates(t0, t0 + 30 * 60_000))
    }

    @Test
    fun updateHashAndSignerVerificationRefuseTampering() {
        val bytes = "fake apk bytes".toByteArray()
        val hex = sha256Hex(bytes)
        assertEquals(hex, parseSha256File("$hex  app.apk\n"))
        assertNull(parseSha256File("not-a-hash  app.apk"))
        assertTrue(verifySha256(bytes, hex))
        assertTrue(!verifySha256(bytes, sha256Hex("other".toByteArray())))
        assertTrue(!verifySha256(bytes, null))
        assertTrue(signerSetsMatch(setOf("aa", "bb"), setOf("bb", "aa")))
        assertTrue(!signerSetsMatch(setOf("aa"), setOf("cc")))
        assertTrue(!signerSetsMatch(emptySet(), setOf("aa")))
        assertTrue(!signerSetsMatch(setOf("aa"), emptySet()))
    }

    @Test
    fun installPermissionGateStates() {
        // v0.2.3: the verified download must not dead-end at the
        // system installer for lack of the unknown-sources
        // allowance; every state is explicit.
        assertEquals(InstallGate.READY, installGate(true))
        assertEquals(InstallGate.NEEDS_PERMISSION, installGate(false))
        assertEquals(
            PendingInstallAction.NONE,
            pendingInstallAction(hasPendingApk = false, canRequestInstalls = true),
        )
        assertEquals(
            PendingInstallAction.NONE,
            pendingInstallAction(hasPendingApk = false, canRequestInstalls = false),
        )
        assertEquals(
            PendingInstallAction.CONTINUE,
            pendingInstallAction(hasPendingApk = true, canRequestInstalls = true),
        )
        assertEquals(
            PendingInstallAction.STILL_BLOCKED,
            pendingInstallAction(hasPendingApk = true, canRequestInstalls = false),
        )
        assertTrue(INSTALL_PERMISSION_EXPLANATION.contains("اسمح بالتثبيت"))
        assertTrue(INSTALL_PERMISSION_STILL_DENIED.contains("لسه السماح"))
    }

    @Test
    fun arabicShxHatchDimensionAttribAndEntityColor() {
        // Synthetic fixture for the 2026-12-28 phone report classes:
        // legacy Arabic SHX key text, HATCH boundaries, DIMENSION
        // anonymous-block graphics, ATTRIB values, entity colour.
        fun dxf(vararg lines: String) = lines.joinToString("\n")
        val text = dxf(
            "0", "SECTION", "2", "TABLES",
            "0", "STYLE", "2", "AR", "3", "xarb.shx",
            "0", "LAYER", "2", "L1", "62", "7", "70", "0",
            "0", "ENDSEC",
            "0", "SECTION", "2", "BLOCKS",
            "0", "BLOCK", "2", "*D1", "10", "0", "20", "0",
            "0", "LINE", "8", "L1", "10", "0", "20", "0", "11", "10", "21", "0",
            "0", "TEXT", "8", "L1", "7", "AR", "10", "1", "20", "1",
            "40", "2", "1", "'vdR fuvQ 12 ljv",
            "0", "ENDBLK",
            "0", "BLOCK", "2", "B1", "10", "0", "20", "0",
            "0", "ATTDEF", "8", "L1", "10", "0", "20", "0", "40", "2",
            "1", "TAG", "2", "TAG",
            "0", "ENDBLK",
            "0", "ENDSEC",
            "0", "SECTION", "2", "ENTITIES",
            "0", "DIMENSION", "8", "L1", "2", "*D1",
            "0", "INSERT", "8", "L1", "2", "B1", "10", "50", "20", "50",
            "0", "ATTRIB", "8", "L1", "7", "AR", "10", "50", "20", "52",
            "40", "2", "1", "jvHS",
            "0", "SEQEND",
            "0", "HATCH", "8", "L1", "62", "1",
            "91", "1", "92", "2", "72", "0", "73", "1", "93", "4",
            "10", "0", "20", "10", "10", "10", "20", "10",
            "10", "10", "20", "20", "10", "0", "20", "20",
            "97", "0", "75", "0",
            "0", "LINE", "8", "L1", "62", "3",
            "10", "0", "20", "30", "11", "5", "21", "30",
            "0", "ENDSEC", "0", "EOF",
        )
        val d = DxfParser.parse(text)
        val texts = d.entities.mapNotNull { it.text }
        assertTrue(texts.any { it == "طريق بعرض 12 متر" })
        assertTrue(texts.any { it == "تراس" })
        assertTrue(texts.none { it == "TAG" })
        // Dimension block line expanded.
        assertTrue(d.entities.any {
            it.type == "line" && it.points == listOf(Pt(0.0, 0.0), Pt(10.0, 0.0))
        })
        // Hatch boundary rendered as closed polyline with entity colour.
        val hatch = d.entities.first { it.closed && it.points.size == 4 }
        assertEquals(10.0, hatch.points.minOf { it.y }, 1e-9)
        assertTrue(hatch.colorArgb != 0L)
        // Entity ACI colour override kept.
        val colored = d.entities.first {
            it.type == "line" && it.points.first() == Pt(0.0, 30.0)
        }
        assertTrue(colored.colorArgb != 0L)
        assertEquals("ممر بعرض 8 م", DxfParser.decodeArabicShx("llv fuvQ 8 L"))
        assertEquals("12.45", DxfParser.decodeArabicShx("12.45"))
    }

    @Test
    fun pickNearestLineRectTextAndMiss() {
        val entities = listOf(
            Entity("line", "ROADS", listOf(Pt(0.0, 0.0), Pt(100.0, 0.0))),
            Entity(
                "polyline", "PLOTS",
                listOf(Pt(10.0, 10.0), Pt(30.0, 10.0), Pt(30.0, 30.0), Pt(10.0, 30.0)),
                closed = true,
            ),
            Entity(
                "text", "NOTES", listOf(Pt(50.0, 50.0)),
                text = "قطعة 5", height = 4.0,
            ),
            Entity(
                "circle", "MARKER",
                listOf(Pt(80.0, 80.0), Pt(90.0, 80.0), Pt(80.0, 90.0)),
                closed = true, center = Pt(80.0, 80.0), radius = 10.0,
            ),
        )
        // Near the line.
        assertEquals(0, pickEntity(entities, null, Pt(50.0, 1.0), 3.0))
        // Inside the square picks the square (user: أي مربع).
        assertEquals(1, pickEntity(entities, null, Pt(20.0, 20.0), 3.0))
        // On the square edge beats the containing fallback.
        assertEquals(1, pickEntity(entities, null, Pt(10.5, 20.0), 3.0))
        // On the text box.
        assertEquals(2, pickEntity(entities, null, Pt(55.0, 52.0), 3.0))
        // Empty space: miss, never a far entity.
        assertEquals(null, pickEntity(entities, null, Pt(200.0, 200.0), 3.0))
        // Hidden layer / hidden element excluded via eligible.
        assertEquals(
            null,
            pickEntity(entities, null, Pt(50.0, 1.0), 3.0) { it != 0 },
        )
        assertEquals("مضلع مغلق", entityTypeArabic(entities[1]))
        assertEquals("نص", entityTypeArabic(entities[2]))
    }

    @Test
    fun pickUnderCompassRotationAndDeepZoom() {
        val entities = listOf(
            Entity("line", "A", listOf(Pt(0.0, 0.0), Pt(100.0, 0.0))),
            Entity("line", "B", listOf(Pt(0.0, 50.0), Pt(100.0, 50.0))),
        )
        // Heading-up rotated view at deep zoom: screen tap on the
        // second line converts back and picks it, tolerance in
        // drawing units shrinks with scale.
        val view = ViewTransform(20.0, 400.0, 800.0, rotationDeg = -137.0)
        val screen = view.drawingToScreen(Pt(40.0, 50.0))
        val back = view.screenToDrawing(screen.x, screen.y)
        assertEquals(
            1,
            pickEntity(entities, null, back, 24.0 / view.scale),
        )
    }

    @Test
    fun manualTwistRotatesAroundCentroid() {
        // Two fingers rotate 30 degrees clockwise on screen.
        val twist = twistDeltaDeg(
            400.0, 800.0, 600.0, 800.0,
            413.4, 750.0, 586.6, 850.0,
        )
        assertEquals(30.0, twist, 0.5)
        // Fingers too close: noise, no rotation.
        assertEquals(
            0.0,
            twistDeltaDeg(0.0, 0.0, 10.0, 0.0, 0.0, 0.0, 0.0, 10.0),
            0.001,
        )
        // Anchor invariant: drawing point under centroid stays
        // under the (moved) centroid after zoom+twist+pan.
        val view = ViewTransform(2.0, 100.0, 200.0, rotationDeg = 10.0)
        val anchor = view.screenToDrawing(500.0, 900.0)
        val v2 = view.transformedAt(500.0, 900.0, 40.0, -25.0, 1.5, twist)
        val back = v2.drawingToScreen(anchor)
        assertEquals(540.0, back.x, 0.001)
        assertEquals(875.0, back.y, 0.001)
        assertEquals(40.0, v2.rotationDeg, 0.5)
        assertEquals(-170.0, normalizeRotDeg(190.0), 0.001)
        assertEquals(180.0, normalizeRotDeg(-180.0), 0.001)
    }

    @Test
    fun tiltProjectionRoundTripsAndCompressesTop() {
        val w = 1080.0
        val h = 2200.0
        val m = tiltHomography(w, h, 50.0)
        val inv = tiltInverseHomography(w, h, 50.0)
        // Corners land on the trapezoid.
        val corners = tiltCorners(w, h, 50.0)
        val tl = applyHomography(m, 0.0, 0.0)
        assertEquals(corners[0].x, tl.x, 0.01)
        assertEquals(corners[0].y, tl.y, 0.01)
        // Tap round-trip anywhere (pick/measure under tilt).
        for ((x, y) in listOf(
            100.0 to 200.0, 540.0 to 1100.0, 900.0 to 2000.0,
            540.0 to 300.0,
        )) {
            val q = applyHomography(m, x, y)
            val back = applyHomography(inv, q.x, q.y)
            assertEquals(x, back.x, 0.01)
            assertEquals(y, back.y, 0.01)
        }
        // Top edge compressed (perspective), bottom widened.
        val topW = corners[1].x - corners[0].x
        val botW = corners[2].x - corners[3].x
        assertTrue(topW < w)
        assertTrue(botW > w)
        assertTrue(corners[0].y > 0.0)
        // Pitch 0 is identity.
        val id = tiltHomography(w, h, 0.0)
        val q = applyHomography(id, 123.0, 456.0)
        assertEquals(123.0, q.x, 0.01)
        assertEquals(456.0, q.y, 0.01)
    }

    @Test
    fun pickUnderTiltAndManualRotation() {
        val entities = listOf(
            Entity(
                "polyline", "PLOTS",
                listOf(
                    Pt(0.0, 0.0), Pt(100.0, 0.0),
                    Pt(100.0, 80.0), Pt(0.0, 80.0),
                ),
                closed = true,
            ),
        )
        val view = ViewTransform(4.0, 300.0, 1200.0, rotationDeg = 35.0)
        val w = 1080.0
        val h = 2200.0
        // Drawing point -> plane -> tilted screen -> inverse tilt
        // -> drawing: the exact onTap path in 3D mode.
        val plane = view.drawingToScreen(Pt(50.0, 40.0))
        val screen = applyHomography(tiltHomography(w, h, 50.0), plane.x, plane.y)
        val planeBack = applyHomography(
            tiltInverseHomography(w, h, 50.0), screen.x, screen.y,
        )
        val back = view.screenToDrawing(planeBack.x, planeBack.y)
        assertEquals(50.0, back.x, 0.01)
        assertEquals(40.0, back.y, 0.01)
        assertEquals(0, pickEntity(entities, null, back, 7.0))
    }

    @Test
    fun extrusionCandidatesBoundedAndSane() {
        val plot = Entity(
            "polyline", "PLOTS",
            listOf(
                Pt(0.0, 0.0), Pt(40.0, 0.0),
                Pt(40.0, 30.0), Pt(0.0, 30.0),
            ),
            closed = true,
        )
        val open = Entity(
            "line", "ROADS", listOf(Pt(0.0, 0.0), Pt(90.0, 0.0)),
        )
        val frame = Entity(
            "polyline", "BORDER",
            listOf(
                Pt(-500.0, -500.0), Pt(500.0, -500.0),
                Pt(500.0, 500.0), Pt(-500.0, 500.0),
            ),
            closed = true,
        )
        val many = List(900) { i ->
            Entity(
                "polyline", "P",
                listOf(
                    Pt(i * 50.0, 0.0), Pt(i * 50.0 + 30.0, 0.0),
                    Pt(i * 50.0 + 30.0, 20.0), Pt(i * 50.0, 20.0),
                ),
                closed = true,
            )
        }
        val sheet = Bounds(-100.0, -100.0, 200.0, 200.0)
        val cands = extrusionCandidates(
            listOf(plot, open, frame), sheet,
        )
        assertEquals(1, cands.size)
        assertEquals(0, cands[0].entityIndex)
        assertTrue(cands[0].heightUnits in 1.0..30.0)
        assertEquals(400, extrusionCandidates(many).size)
    }

    @Test
    fun extrusionPlanSurvivesZoomIn() {
        fun rect(i: Int, x: Double, y: Double, w: Double, h: Double) =
            ExtrusionScreen(
                i,
                listOf(
                    Pt(x, y), Pt(x + w, y),
                    Pt(x + w, y + h), Pt(x, y + h),
                ),
                10.0,
            )
        // Nested plot/building/room stack: only the largest
        // extrudes, the rest stay flat lines (v0.4.1 report).
        val nested = planExtrusions(
            listOf(
                rect(0, 100.0, 100.0, 400.0, 300.0),
                rect(1, 150.0, 150.0, 300.0, 200.0),
                rect(2, 200.0, 200.0, 100.0, 80.0),
            ),
            viewScale = 2.0, canvasW = 1080.0, canvasH = 2000.0,
        )
        assertEquals(listOf(0), nested.map { it.entityIndex })
        // Height is proportional to zoom, then relatively
        // capped — never the old fixed 5..150px distortion.
        val far = planExtrusions(
            listOf(rect(0, 100.0, 100.0, 100.0, 80.0)),
            1.0, 1080.0, 2000.0,
        )
        val near = planExtrusions(
            listOf(rect(0, 100.0, 100.0, 200.0, 160.0)),
            2.0, 1080.0, 2000.0,
        )
        assertEquals(5.0, far[0].heightPx, 0.001)
        assertEquals(10.0, near[0].heightPx, 0.001)
        val deep = planExtrusions(
            listOf(rect(0, 0.0, 0.0, 900.0, 700.0)),
            40.0, 1080.0, 2000.0,
        )
        assertTrue(deep[0].heightPx <= 2000.0 * 0.22)
        // Zoomed inside a footprint bigger than the screen:
        // flat, its walls must not bury the view.
        assertTrue(
            planExtrusions(
                listOf(rect(0, -500.0, -500.0, 3000.0, 3000.0)),
                40.0, 1080.0, 2000.0,
            ).isEmpty(),
        )
        // Too small at this zoom: flat.
        assertTrue(
            planExtrusions(
                listOf(rect(0, 100.0, 100.0, 10.0, 10.0)),
                1.0, 1080.0, 2000.0,
            ).isEmpty(),
        )
        // Painter order far-to-near, cap keeps largest.
        val row = planExtrusions(
            listOf(
                rect(0, 100.0, 800.0, 100.0, 80.0),
                rect(1, 100.0, 200.0, 100.0, 80.0),
                rect(2, 100.0, 500.0, 100.0, 80.0),
            ),
            2.0, 1080.0, 2000.0,
        )
        assertEquals(listOf(1, 2, 0), row.map { it.entityIndex })
    }

    @Test
    fun searchPlotNumberArabicAndLayer() {
        val entities = listOf(
            Entity("text", "PLOTS", listOf(Pt(0.0, 0.0)), text = "12"),
            Entity("text", "PLOTS", listOf(Pt(10.0, 0.0)), text = "123"),
            Entity("text", "NOTES", listOf(Pt(20.0, 0.0)), text = "قطعة تجارية"),
            Entity("line", "ROADS", listOf(Pt(0.0, 0.0), Pt(5.0, 5.0))),
        )
        // Exact plot number first, Arabic-Indic digits normalised.
        assertEquals(listOf(0, 1), searchEntities(entities, "١٢"))
        // ة/ه spelling difference does not hide the result.
        assertEquals(listOf(2), searchEntities(entities, "قطعه تجاريه"))
        // Layer-name match.
        assertEquals(listOf(3), searchEntities(entities, "roads"))
        assertEquals(emptyList<Int>(), searchEntities(entities, "999"))
        assertEquals("قطعه 12", normalizeSearchText("قطعة ١٢"))
    }

    @Test
    fun searchRestrictedToPlotLayerExactNumber() {
        // v0.5.0 phone case: plot-number layer has a cryptic
        // name; searching "30" matched every similar number
        // anywhere. Restricted + exact returns only the plot.
        val entities = listOf(
            Entity("text", "T", listOf(Pt(0.0, 0.0)), text = "30"),
            Entity("text", "T", listOf(Pt(10.0, 0.0)), text = "300"),
            Entity("text", "NOTES", listOf(Pt(20.0, 0.0)), text = "30"),
            Entity("text", "NOTES", listOf(Pt(30.0, 0.0)), text = "130"),
        )
        assertTrue(isPureNumberQuery("٣٠"))
        assertTrue(!isPureNumberQuery("قطعة 30"))
        // Exact + plot layer only: the one true plot number.
        assertEquals(
            listOf(0),
            searchEntities(entities, "30", layers = setOf("T"), exact = true),
        )
        // Layer restriction alone still allows prefix matches.
        assertEquals(
            listOf(0, 1),
            searchEntities(entities, "30", layers = setOf("T")),
        )
        // Exact alone: exact text anywhere, no similars.
        assertEquals(
            listOf(0, 2),
            searchEntities(entities, "30", exact = true),
        )
        // Renamed layer found by its display name.
        assertEquals(
            listOf(0, 1),
            searchEntities(
                entities, "رقم مبنى",
                displayNames = mapOf("T" to "رقم مبنى"),
            ),
        )
    }

    @Test
    fun roadRouteGoesAroundBlocksNotThrough() {
        // U-shaped road around a block: straight line would cut
        // through; route must follow the U.
        fun line(layer: String, vararg pts: Pair<Double, Double>) =
            Entity("line", layer, pts.map { Pt(it.first, it.second) })
        val entities = listOf(
            line("ROADS", 0.0 to 0.0, 100.0 to 0.0),
            line("ROADS", 100.0 to 0.0, 100.0 to 100.0),
            line("ROADS", 100.0 to 100.0, 0.0 to 100.0),
            // Crossing road joins mid-segment (intersection split).
            line("ROADS", 50.0 to -50.0, 50.0 to 0.0),
            line("BUILDINGS", 0.0 to 0.0, 0.0 to 100.0),
        )
        val graph = buildRoadGraph(entities, setOf("ROADS"), snapTol = 1.0)
        val route = findRoute(graph, Pt(0.0, 0.0), Pt(0.0, 100.0))
        assertTrue(route != null)
        route!!
        // Along roads: 100 + 100 + 100, not the 100 straight cut.
        assertEquals(300.0, route.lengthUnits, 1.0)
        assertEquals(100.0, route.straightUnits, 0.01)
        assertTrue(route.points.any { it.x > 99.0 })
        // First turn: left at the far corner after 100 units.
        assertEquals(100.0, route.nextTurnDistanceUnits!!, 1.0)
        assertEquals(-1, route.nextTurnDirection)
        // Crossing segment connects: from south stub to top road.
        val viaCross = findRoute(graph, Pt(50.0, -50.0), Pt(100.0, 100.0))
        assertTrue(viaCross != null)
        assertEquals(200.0, viaCross!!.lengthUnits, 1.0)
        // Road-layer suggestion: name hint first.
        assertEquals(
            listOf("ROADS"),
            roadLayersByName(listOf("BUILDINGS", "ROADS", "T")),
        )
        assertEquals("ROADS", suggestRoadLayers(entities).first())
    }

    @Test
    fun roadRouteDisconnectedFallsBackNull() {
        fun line(vararg pts: Pair<Double, Double>) =
            Entity("line", "ROADS", pts.map { Pt(it.first, it.second) })
        val entities = listOf(
            line(0.0 to 0.0, 50.0 to 0.0),
            line(200.0 to 200.0, 260.0 to 200.0),
        )
        val graph = buildRoadGraph(entities, setOf("ROADS"), snapTol = 1.0)
        // No connected road path: null, caller says so plainly.
        assertEquals(null, findRoute(graph, Pt(0.0, 0.0), Pt(260.0, 200.0)))
        // Empty layer choice: empty graph, null route.
        val empty = buildRoadGraph(entities, emptySet(), snapTol = 1.0)
        assertEquals(null, findRoute(empty, Pt(0.0, 0.0), Pt(50.0, 0.0)))
    }

    @Test
    fun stakeoutGuidanceMath() {
        // Target 30 east, 40 north: 50 units, bearing atan2(30,40).
        val g = stakeoutGuidance(Pt(0.0, 0.0), Pt(30.0, 40.0), 0.0, 1.0)
        assertEquals(50.0, g.distanceUnits, 0.001)
        assertEquals(36.87, g.bearingDeg, 0.01)
        assertEquals(36.87, g.relativeDeg!!, 0.01)
        assertEquals(30.0, g.deviationUnits!!, 0.001) // right of north
        assertTrue(!g.arrived && !g.near)
        // Facing east, target due north = left, deviation -dist.
        val g2 = stakeoutGuidance(Pt(0.0, 0.0), Pt(0.0, 10.0), 90.0, 1.0)
        assertEquals(-90.0, g2.relativeDeg!!, 0.01)
        assertEquals(-10.0, g2.deviationUnits!!, 0.001)
        assertTrue(g2.near && !g2.arrived)
        // Arrival within 2m; no heading = no relative/deviation.
        val g3 = stakeoutGuidance(Pt(0.0, 0.0), Pt(1.0, 1.0), null, 1.0)
        assertTrue(g3.arrived)
        assertEquals(null, g3.relativeDeg)
        assertEquals(null, g3.deviationUnits)
    }

    @Test
    fun searchExactNumberIgnoresLeadingZeros() {
        // v0.5.1 audit: plot written "030" must match "30",
        // while 130/300 still never do.
        val entities = listOf(
            Entity("text", "T", listOf(Pt(0.0, 0.0)), text = "030"),
            Entity("text", "T", listOf(Pt(10.0, 0.0)), text = "130"),
            Entity("text", "T", listOf(Pt(20.0, 0.0)), text = "300"),
            Entity("text", "T", listOf(Pt(30.0, 0.0)), text = "0030"),
        )
        assertEquals(
            listOf(0, 3),
            searchEntities(entities, "30", layers = setOf("T"), exact = true),
        )
        assertEquals(
            listOf(0, 3),
            searchEntities(entities, "٠٣٠", layers = setOf("T"), exact = true),
        )
    }

    @Test
    fun roadGraphConnectsNearTouchAndCollinearOverlap() {
        fun line(vararg pts: Pair<Double, Double>) =
            Entity("line", "ROADS", pts.map { Pt(it.first, it.second) })
        // Near-touch T: branch endpoint stops 0.6 short of the
        // main road (tol 1.0) — used to report no connected road.
        val nearTouch = buildRoadGraph(
            listOf(
                line(0.0 to 0.0, 100.0 to 0.0),
                line(50.0 to 50.0, 50.0 to 0.6),
            ),
            setOf("ROADS"), snapTol = 1.0,
        )
        val r1 = findRoute(nearTouch, Pt(50.0, 50.0), Pt(100.0, 0.0))
        assertTrue(r1 != null)
        assertEquals(100.0, r1!!.lengthUnits, 2.0)
        // Collinear overlapping segments on the same axis.
        val overlap = buildRoadGraph(
            listOf(
                line(0.0 to 0.0, 100.0 to 0.0),
                line(50.0 to 0.0, 150.0 to 0.0),
                line(150.0 to 0.0, 150.0 to 50.0),
            ),
            setOf("ROADS"), snapTol = 1.0,
        )
        val r2 = findRoute(overlap, Pt(0.0, 0.0), Pt(150.0, 50.0))
        assertTrue(r2 != null)
        assertEquals(200.0, r2!!.lengthUnits, 1.0)
        // A real gap beyond tolerance stays disconnected.
        val gap = buildRoadGraph(
            listOf(
                line(0.0 to 0.0, 100.0 to 0.0),
                line(50.0 to 50.0, 50.0 to 5.0),
            ),
            setOf("ROADS"), snapTol = 1.0,
        )
        assertEquals(null, findRoute(gap, Pt(50.0, 50.0), Pt(100.0, 0.0)))
    }

    @Test
    fun routeReportsStraightSnapLegsAndCapsThem() {
        fun line(vararg pts: Pair<Double, Double>) =
            Entity("line", "ROADS", pts.map { Pt(it.first, it.second) })
        val graph = buildRoadGraph(
            listOf(line(0.0 to 0.0, 100.0 to 0.0)),
            setOf("ROADS"), snapTol = 1.0,
        )
        // GPS 30 off-road, target 40 off-road: legs reported,
        // road part separate, total = legs + road.
        val r = findRoute(graph, Pt(0.0, 30.0), Pt(100.0, 40.0))
        assertTrue(r != null)
        r!!
        assertEquals(30.0, r.startLegUnits, 0.01)
        assertEquals(40.0, r.endLegUnits, 0.01)
        assertEquals(100.0, r.roadLengthUnits, 0.01)
        assertEquals(170.0, r.lengthUnits, 0.01)
        assertTrue(r.startSnapPoint != null && r.endSnapPoint != null)
        // Snap beyond the cap: no route labelled on-road.
        assertEquals(
            null,
            findRoute(graph, Pt(0.0, 600.0), Pt(100.0, 0.0), maxSnapUnits = 500.0),
        )
    }

    @Test
    fun routeRecomputeThrottle() {
        // Same key, 1s later, moved 2m: skip (GPS 1/sec spam).
        assertTrue(!shouldRecomputeRoute(true, 1_000, 2_000, 2.0, 1.0))
        // 5s passed: recompute. Moved 10m: recompute.
        assertTrue(shouldRecomputeRoute(true, 1_000, 6_000, 0.0, 1.0))
        assertTrue(shouldRecomputeRoute(true, 1_000, 2_000, 10.0, 1.0))
        // New target/layers or first compute: always.
        assertTrue(shouldRecomputeRoute(false, 1_000, 2_000, 0.0, 1.0))
        assertTrue(shouldRecomputeRoute(true, 0, 2_000, 0.0, 1.0))
    }

    @Test
    fun stateDraftAutosaveSurvivesAndDiscardReverts() {
        val dir = java.nio.file.Files.createTempDirectory("state-test").toFile()
        try {
            val saved = File(dir, "drawing-x.json")
            val draft = File(dir, "drawing-x.draft.json")
            // Nothing yet: no file to load.
            assertEquals(null, chooseStateFile(saved, draft))
            // Saved calibration, then an autosaved draft change:
            // draft wins on reload (process-kill recovery).
            assertTrue(writeStateAtomically(saved, "saved-v1"))
            assertTrue(writeStateAtomically(draft, "draft-v2"))
            assertEquals(draft, chooseStateFile(saved, draft))
            assertEquals("draft-v2", chooseStateFile(saved, draft)!!.readText())
            // Discard = delete draft: last saved is what loads.
            assertTrue(draft.delete())
            assertEquals(saved, chooseStateFile(saved, draft))
            assertEquals("saved-v1", chooseStateFile(saved, draft)!!.readText())
            // Atomic overwrite keeps content exact, no tmp left.
            assertTrue(writeStateAtomically(saved, "saved-v3"))
            assertEquals("saved-v3", saved.readText())
            assertTrue(dir.listFiles()!!.none { it.name.endsWith(".tmp") })
            // Honest failure: parent is a file, write must fail.
            val blocker = File(dir, "blocker").apply { writeText("x") }
            assertTrue(!writeStateAtomically(File(blocker, "s.json"), "y"))
        } finally {
            dir.deleteRecursively()
        }
    }
    @Test
    fun routeSameSegmentGoesDirectNotLoopToEnd() {
        fun line(vararg pts: Pair<Double, Double>) =
            Entity("line", "ROADS", pts.map { Pt(it.first, it.second) })
        // v0.5.2 audit: segment 100, user at 40, target at 60
        // on the SAME street — route is 20 along the segment,
        // not 100 looping to the far end and back.
        val graph = buildRoadGraph(
            listOf(line(0.0 to 0.0, 100.0 to 0.0)),
            setOf("ROADS"), snapTol = 1.0,
        )
        val r = findRoute(graph, Pt(40.0, 0.0), Pt(60.0, 0.0))
        assertTrue(r != null)
        assertEquals(20.0, r!!.roadLengthUnits, 0.01)
        assertEquals(20.0, r.lengthUnits, 0.01)
        assertTrue(r.points.none { it.x > 60.01 || it.x < 39.99 })
        // Reverse direction on the same segment.
        val rev = findRoute(graph, Pt(60.0, 0.0), Pt(40.0, 0.0))
        assertEquals(20.0, rev!!.lengthUnits, 0.01)
        // Long segment, both interior, off-road legs included.
        val long = buildRoadGraph(
            listOf(line(0.0 to 0.0, 2000.0 to 0.0)),
            setOf("ROADS"), snapTol = 1.0,
        )
        val lr = findRoute(long, Pt(400.0, 5.0), Pt(600.0, -5.0))
        assertEquals(200.0, lr!!.roadLengthUnits, 0.01)
        assertEquals(210.0, lr.lengthUnits, 0.01)
        // Same segment with an intersection split between the
        // snap points still routes straight along it.
        val split = buildRoadGraph(
            listOf(
                line(0.0 to 0.0, 100.0 to 0.0),
                line(50.0 to -50.0, 50.0 to 50.0),
            ),
            setOf("ROADS"), snapTol = 1.0,
        )
        val sr = findRoute(split, Pt(40.0, 0.0), Pt(60.0, 0.0))
        assertEquals(20.0, sr!!.lengthUnits, 0.01)
    }

    @Test
    fun corruptDraftFallsBackToSavedState() {
        val dir = java.nio.file.Files.createTempDirectory("state-fallback").toFile()
        try {
            val saved = File(dir, "drawing-x.json")
            val draft = File(dir, "drawing-x.draft.json")
            fun parse(text: String): String {
                if (!text.startsWith("{")) throw IllegalArgumentException("corrupt")
                return text
            }
            // Corrupt draft must not block the saved state.
            saved.writeText("{saved}")
            draft.writeText("not-json{{{")
            val loaded = loadStateWithFallback(saved, draft, parse = ::parse)
            assertEquals("{saved}" to false, loaded)
            // Readable draft still wins and reports fromDraft.
            draft.writeText("{draft}")
            assertEquals(
                "{draft}" to true,
                loadStateWithFallback(saved, draft, parse = ::parse),
            )
            // Discard path (preferDraft=false) ignores the draft.
            assertEquals(
                "{saved}" to false,
                loadStateWithFallback(saved, draft, preferDraft = false, parse = ::parse),
            )
            // Both corrupt: null, caller resets honestly.
            saved.writeText("junk")
            draft.writeText("junk")
            assertEquals(null, loadStateWithFallback(saved, draft, parse = ::parse))
            // Autosave wording: success claimed only on success.
            assertEquals(
                "اتطبقت المعايرة؛ اتحفظت تلقائيًا كمسودة",
                autosavedMessage("اتطبقت المعايرة", true),
            )
            assertEquals(null, autosavedMessage("اتطبقت المعايرة", false))
        } finally {
            dir.deleteRecursively()
        }
    }
}
