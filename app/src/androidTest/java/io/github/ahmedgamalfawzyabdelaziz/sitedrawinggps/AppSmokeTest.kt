package io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps

import android.content.Intent
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.Bounds
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.DxfDrawing
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.DxfParser
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.DxfStats
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.Entity
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.EntityIndex
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.LayerInfo
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.Calibration
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.LatLon
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.Pt
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.Formats
import io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core.ViewTransform
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import java.io.File

@RunWith(AndroidJUnit4::class)
class AppSmokeTest {

    @Before
    fun grantLocation() {
        val device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
        val pkg = InstrumentationRegistry.getInstrumentation().targetContext.packageName
        device.executeShellCommand("input keyevent 224")
        device.executeShellCommand("wm dismiss-keyguard")
        device.executeShellCommand("svc power stayon true")
        device.executeShellCommand("pm grant $pkg android.permission.ACCESS_FINE_LOCATION")
        device.executeShellCommand("pm grant $pkg android.permission.ACCESS_COARSE_LOCATION")
    }

    @Test
    fun launcherIconResolves() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val info = context.packageManager.getApplicationInfo(context.packageName, 0)
        assertTrue("launcher icon missing", info.icon != 0)
        assertTrue(
            "adaptive icon drawable missing",
            context.getDrawable(info.icon) != null,
        )
    }

    @Test
    fun activityLaunches() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            assertTrue(scenario.state.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED))
        }
    }

    private fun shot(scenario: ActivityScenario<MainActivity>, name: String) {
        // The headless CI emulator has no real display (screencap is
        // black), so render the activity window directly to a bitmap.
        val dir = File("/sdcard/Pictures/sitegps-screenshots").apply { mkdirs() }
        val f = File(dir, name)
        scenario.onActivity { activity ->
            val view = activity.window.decorView
            val bmp = android.graphics.Bitmap.createBitmap(
                view.width.coerceAtLeast(1), view.height.coerceAtLeast(1),
                android.graphics.Bitmap.Config.ARGB_8888,
            )
            view.draw(android.graphics.Canvas(bmp))
            f.outputStream().use { bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
        }
        assertTrue("screenshot $name missing or blank (${f.length()} bytes)", f.length() > 20_000)
    }

    /** Direction B: sample lives in Tools panel / empty card. */
    private fun openSample(device: UiDevice) {
        device.findObject(By.text("عينة"))?.click()
            ?: run {
                device.findObject(By.desc("الأدوات"))?.click()
                Thread.sleep(600)
                device.findObject(By.text("عينة"))?.click()
            }
        Thread.sleep(2_500)
        // Close any panel so gestures reach the canvas.
        device.findObject(By.text("إغلاق"))?.click()
        Thread.sleep(600)
    }

    @Test
    fun uiScreenshotsAndSingleLineButtons() {
        val device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
        val pkg = "io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps"
        // Arabic RTL first, then English LTR, then large font.
        for ((tag, locale, font) in listOf(
            Triple("ar", "ar-EG", "1.0"),
            Triple("en", "en-US", "1.0"),
            Triple("ar-largefont", "ar-EG", "1.3"),
        )) {
            device.executeShellCommand("cmd locale set-app-locales $pkg --locales $locale")
            device.executeShellCommand("settings put system font_scale $font")
            ActivityScenario.launch(MainActivity::class.java).use { scenario ->
                assertTrue(device.wait(Until.hasObject(By.text("افتح لوحة")), 10_000))
                Thread.sleep(800)
                shot(scenario, "$tag-empty.png")
                // Rail: full names as descriptions, >=48dp targets.
                val locate = device.findObject(By.desc("حدّد مكاني"))
                assertTrue("locate rail item missing", locate != null)
                assertTrue(
                    "locate target too small: ${locate.visibleBounds}",
                    locate.visibleBounds.height() >= 120,
                )
                assertTrue(
                    "satellite rail item missing",
                    device.findObject(By.desc("قمر صناعي")) != null,
                )
                assertTrue(
                    "log button missing",
                    device.findObject(By.desc("السجل")) != null,
                )
                openSample(device)
                shot(scenario, "$tag-sample.png")
                // Layers panel: search + rapid switch toggling.
                device.findObject(By.desc("الطبقات"))?.click()
                Thread.sleep(800)
                assertTrue(
                    "layers panel missing",
                    device.wait(Until.hasObject(By.text("الطبقات")), 5_000),
                )
                shot(scenario, "$tag-layers.png")
                val switches = device.findObjects(By.checkable(true))
                assertTrue("layer switches missing", switches.isNotEmpty())
                repeat(6) { i ->
                    device.findObjects(By.checkable(true))
                        .getOrNull(i % switches.size)?.click()
                    Thread.sleep(150)
                }
                shot(scenario, "$tag-layers-toggled.png")
                device.findObject(By.text("إغلاق"))?.click()
                Thread.sleep(600)
                // Tools panel holds every secondary control.
                device.findObject(By.desc("الأدوات"))?.let {
                    device.click(it.visibleBounds.centerX(), it.visibleBounds.centerY())
                }
                Thread.sleep(1_000)
                shot(scenario, "$tag-tools-before.png")
                assertTrue(
                    "tools panel did not open",
                    device.wait(Until.hasObject(By.text("وضع اللمس")), 5_000),
                )
                assertTrue(
                    "extract chip missing in tools",
                    device.wait(Until.hasObject(By.text("استخراج نقطة")), 5_000),
                )
                val extract = device.findObject(By.text("استخراج نقطة"))
                assertTrue("extract chip missing in tools", extract != null)
                assertTrue(
                    "extract chip wrapped: ${extract.visibleBounds}",
                    extract.visibleBounds.height() < 220,
                )
                shot(scenario, "$tag-tools.png")
            }
        }
        device.executeShellCommand("settings put system font_scale 1.0")
    }

    @Test
    fun bundledSampleParses() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val text = context.assets.open("sample.dxf").bufferedReader().use { it.readText() }
        val drawing = DxfParser.parse(text)
        assertEquals(3, drawing.layers.size)
        assertTrue(drawing.entities.isNotEmpty())
    }

    private fun runConverter(context: android.content.Context): String {
        val diag = java.io.File(context.filesDir, "diagnostics.txt")
        diag.delete()
        val intent = android.content.Intent(context, DwgConverterActivity::class.java)
            .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        val deadline = System.currentTimeMillis() + 180_000
        var log = ""
        while (System.currentTimeMillis() < deadline) {
            log = if (diag.exists()) diag.readText() else ""
            if (log.contains("dwg-converter: finish")) break
            Thread.sleep(500)
        }
        assertTrue("converter never finished; log=$log", log.contains("dwg-converter: finish"))
        return log
    }

    @Test
    fun realLargeDwgConvertsInSeparateProcess() {
        // Regression for v0.1.2 on a real device: every DWG failed
        // instantly with IllegalArgumentException because the whole
        // cacheDir was exposed to WebViewAssetLoader, which forbids
        // that. The corrupt-file test below could not see it (any
        // failure looked like success). This drives a real, large
        // synthetic DWG (60k entities, ~2.8MB, verified convertible
        // by the bundled WASM engine itself) through the same path
        // the file picker uses and requires actual conversion.
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val testContext = InstrumentationRegistry.getInstrumentation().context
        val bytes = testContext.assets.open("big-synthetic.dwg").use { it.readBytes() }
        assertTrue("synthetic DWG too small: ${bytes.size}", bytes.size > 500_000)
        DwgIo.input(context).writeBytes(bytes)
        DwgIo.output(context).delete()
        val log = runConverter(context)
        assertTrue(
            "real DWG must convert; log=$log",
            log.contains("result=-1"),
        )
        assertTrue(
            "engine must start; log=$log",
            !log.contains("IllegalArgumentException"),
        )
        assertTrue(
            "conversion stages must be logged; log=$log",
            log.contains("stage=wasm-ready") &&
                log.contains("stage=input-read") &&
                log.contains("stage=converted"),
        )
        val out = DwgIo.output(context)
        assertTrue("output missing/small: ${out.length()}", out.length() > 1_000_000)
        val drawing = out.bufferedReader(Charsets.UTF_8).use { DxfParser.parse(it) }
        assertTrue(
            "parsed entities ${drawing.entities.size}",
            drawing.entities.size > 10_000,
        )
    }

    @Test
    fun corruptDwgConverterFailsWithoutCrashingApp() {
        // Conversion runs in its own process; a corrupt DWG must come
        // back as a cancelled result and the main app stays alive.
        // It must fail in conversion, not at engine start.
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        DwgIo.input(context)
            .writeBytes("AC1032".toByteArray() + ByteArray(4096))
        val log = runConverter(context)
        assertTrue("corrupt DWG must not succeed; log=$log", !log.contains("result=-1"))
        assertTrue(
            "engine must start before failing; log=$log",
            log.contains("stage=engine-created") &&
                !log.contains("stage=engine-start failed"),
        )
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            assertTrue(scenario.state.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED))
        }
    }

    @Test
    fun dwgEngineAssetsBundled() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val wasm = context.assets.open("wasm/libredwg-web.wasm").use { it.readBytes() }
        assertTrue("wasm size ${wasm.size}", wasm.size > 1_000_000)
        // WASM magic bytes.
        assertEquals(0x00.toByte(), wasm[0])
        assertEquals('a'.code.toByte(), wasm[1])
        assertEquals('s'.code.toByte(), wasm[2])
        assertEquals('m'.code.toByte(), wasm[3])
        assertEquals(
            Formats.Kind.DWG,
            Formats.sniff("AC1032".toByteArray()),
        )
    }

    @Test
    fun largeDrawingRendersOffscreenAndPansSmoothly() {
        // Regression for the v0.1.3 ANR on a real very large drawing: conversion and parsing succeeded, then
        // per-frame main-thread drawing froze the UI ("isn't
        // responding", and still very slow after Wait). Rendering
        // must happen offscreen in the background and pan/zoom must
        // only transform the bitmap, with a measured frame time.
        val entities = ArrayList<Entity>(130_000)
        for (i in 0 until 130_000) {
            val x = (i % 400) * 2.5
            val y = (i / 400) * 3.0
            val layer = "L${i % 600}"
            when (i % 10) {
                0 -> entities.add(
                    Entity(
                        "text", layer, listOf(Pt(x, y)),
                        text = "T$i", height = 1.5,
                    ),
                )
                1 -> entities.add(
                    // Sub-pixel at fit zoom: LOD must skip these.
                    Entity("line", layer, listOf(Pt(x, y), Pt(x + 0.1, y + 0.1))),
                )
                else -> entities.add(
                    Entity("line", layer, listOf(Pt(x, y), Pt(x + 2.0, y + 1.0))),
                )
            }
        }
        val layers = (0 until 600).map { LayerInfo("L$it", 0xFFE8E8ED, true) }
        val drawing = DxfDrawing(
            entities, layers, Bounds(0.0, 0.0, 1000.0, 975.0),
            null, null, DxfStats(emptyMap(), 0, false),
        )
        val index = EntityIndex(drawing)
        val visible = BooleanArray(layers.size) { true }
        val canvasW = 1080f
        val canvasH = 1600f
        val fitScale = minOf(canvasW / 1000.0, canvasH / 975.0) * 0.95
        val ox = canvasW / 2 - 500 * fitScale
        val oy = canvasH / 2 + 487.5 * fitScale

        // Render on a background thread; the main looper must stay
        // responsive throughout (that is the no-ANR guarantee).
        var rendered: RenderedVector? = null
        var failure: Throwable? = null
        val worker = Thread {
            try {
                rendered = renderVector(
                    index, visible, "synthetic", 0, 1f,
                    fitScale, ox, oy, canvasW, canvasH,
                )
            } catch (t: Throwable) {
                failure = t
            }
        }
        worker.start()
        val latch = java.util.concurrent.CountDownLatch(1)
        android.os.Handler(android.os.Looper.getMainLooper()).post { latch.countDown() }
        assertTrue(
            "main thread blocked during render",
            latch.await(2, java.util.concurrent.TimeUnit.SECONDS),
        )
        worker.join(60_000)
        assertTrue("render failed: $failure", failure == null)
        val r = rendered!!
        android.util.Log.i(
            "RenderPerf",
            "fit render entities=${index.size} drawn=${r.drawn} " +
                "lodSkipped=${r.lodSkipped} culled=${r.culled} ms=${r.renderMs}",
        )
        assertTrue("drawn ${r.drawn}", r.drawn > 50_000)
        assertTrue("lodSkipped ${r.lodSkipped}", r.lodSkipped > 5_000)
        assertTrue("renderMs ${r.renderMs}", r.renderMs < 30_000)
        // Bitmap must actually contain drawing pixels.
        var nonBlank = 0
        var px = 0
        while (px < r.bitmap.width) {
            var py = 0
            while (py < r.bitmap.height) {
                if (r.bitmap.getPixel(px, py) != 0) nonBlank++
                py += 7
            }
            px += 7
        }
        assertTrue("bitmap blank", nonBlank > 100)

        // Pan/zoom frame time: transforming the bitmap is all a
        // gesture frame does now. Measure 60 frames.
        val frame = android.graphics.Bitmap.createBitmap(
            canvasW.toInt(), canvasH.toInt(), android.graphics.Bitmap.Config.ARGB_8888,
        )
        val frameCanvas = android.graphics.Canvas(frame)
        // Warm up, then measure.
        repeat(5) { i ->
            frameCanvas.drawBitmap(r.bitmap, r.matrix(fitScale, ox + i * 3, oy), null)
        }
        val frameTimes = LongArray(60)
        for (i in frameTimes.indices) {
            val t0 = System.nanoTime()
            frameCanvas.drawColor(android.graphics.Color.BLACK)
            frameCanvas.drawBitmap(
                r.bitmap,
                r.matrix(fitScale * (1.0 + i * 0.005), ox + i * 4.0, oy - i * 2.0),
                null,
            )
            frameTimes[i] = (System.nanoTime() - t0) / 1_000_000
        }
        val avgFrame = frameTimes.average()
        val maxFrame = frameTimes.max()
        android.util.Log.i(
            "RenderPerf",
            "pan/zoom frame avgMs=$avgFrame maxMs=$maxFrame",
        )
        assertTrue("avg frame ${avgFrame}ms", avgFrame < 50.0)
        assertTrue("max frame ${maxFrame}ms", maxFrame < 250)

        // Zoomed-in render must cull almost everything.
        val zoomScale = fitScale * 20
        val zoomed = renderVector(
            index, visible, "synthetic", 0, 1f,
            zoomScale, canvasW / 2 - 500 * zoomScale,
            canvasH / 2 + 487.5 * zoomScale, canvasW, canvasH,
        )!!
        android.util.Log.i(
            "RenderPerf",
            "zoom render drawn=${zoomed.drawn} culled=${zoomed.culled} " +
                "ms=${zoomed.renderMs}",
        )
        assertTrue("zoom culled ${zoomed.culled}", zoomed.culled > 100_000)
        assertTrue("zoom drawn ${zoomed.drawn}", zoomed.drawn < 20_000)
    }

    @Test
    fun supersededRendersAbortInsteadOfPilingUp() {
        // Rapid layer toggles supersede pending renders; a superseded
        // render must abort cooperatively, not run to completion in
        // parallel with its replacement (zombie renders).
        val entities = ArrayList<Entity>(130_000)
        for (i in 0 until 130_000) {
            val x = (i % 400) * 2.5
            val y = (i / 400) * 3.0
            entities.add(
                Entity("line", "L${i % 600}", listOf(Pt(x, y), Pt(x + 2.0, y + 1.0))),
            )
        }
        val layers = (0 until 600).map { LayerInfo("L$it", 0xFFE8E8ED, true) }
        val drawing = DxfDrawing(
            entities, layers, Bounds(0.0, 0.0, 1000.0, 975.0),
            null, null, DxfStats(emptyMap(), 0, false),
        )
        val index = EntityIndex(drawing)
        val visible = BooleanArray(layers.size) { true }
        val canvasW = 1080f
        val canvasH = 1600f
        val fitScale = minOf(canvasW / 1000.0, canvasH / 975.0) * 0.95
        val ox = canvasW / 2 - 500 * fitScale
        val oy = canvasH / 2 + 487.5 * fitScale

        // Already-superseded render returns null immediately.
        val stale = renderVector(
            index, visible, "synthetic", 0, 1f,
            fitScale, ox, oy, canvasW, canvasH,
            isCurrent = { false },
        )
        assertTrue("stale render not aborted", stale == null)

        // Superseded mid-render (after a few thousand entities) also
        // aborts and returns null instead of a finished bitmap.
        var checks = 0
        val midStale = renderVector(
            index, visible, "synthetic", 0, 1f,
            fitScale, ox, oy, canvasW, canvasH,
            isCurrent = { ++checks < 4 },
        )
        assertTrue("mid-render supersede not aborted", midStale == null)

        // Current render still completes normally.
        val current = renderVector(
            index, visible, "synthetic", 0, 1f,
            fitScale, ox, oy, canvasW, canvasH,
            isCurrent = { true },
        )
        assertTrue("current render failed", current != null && current.drawn > 50_000)
    }

    // --- v0.1.7 regressions: log share payload, gestures, GPS dot ---

    @Test
    fun diagnosticsShareIntentCarriesReadableTxt() {
        // User report: share sheet appeared but picking a target
        // delivered no file. The Uri must be in ClipData with a read
        // grant so it survives the chooser, and be readable.
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        DiagLog.log(context, "test: diagnostics share probe")
        val chooser = diagnosticsShareIntent(context)
        assertTrue(
            "chooser grant flag missing",
            chooser.flags and android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION != 0,
        )
        @Suppress("DEPRECATION")
        val send = chooser.getParcelableExtra<android.content.Intent>(
            android.content.Intent.EXTRA_INTENT,
        )
        assertTrue("send intent missing", send != null)
        assertEquals("text/plain", send!!.type)
        assertTrue(
            "send grant flag missing",
            send.flags and android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION != 0,
        )
        @Suppress("DEPRECATION")
        val stream = send.getParcelableExtra<android.net.Uri>(
            android.content.Intent.EXTRA_STREAM,
        )
        assertTrue("EXTRA_STREAM missing", stream != null)
        val clip = send.clipData
        assertTrue("ClipData missing (grant would not reach target)", clip != null)
        assertEquals(1, clip!!.itemCount)
        assertEquals(stream, clip.getItemAt(0).uri)
        val text = context.contentResolver.openInputStream(stream!!)
            ?.bufferedReader()?.use { it.readText() } ?: ""
        assertTrue("shared txt empty/unreadable", text.contains("diagnostics"))
        assertTrue(
            "shared txt lacks recent stages",
            text.contains("diagnostics share probe"),
        )
        // v0.1.8: receivers that drop EXTRA_STREAM (reported: Ask
        // Muse) must still receive the log as EXTRA_TEXT.
        val extraText = send.getStringExtra(
            android.content.Intent.EXTRA_TEXT,
        ) ?: ""
        assertTrue("EXTRA_TEXT empty", extraText.isNotEmpty())
        assertTrue(
            "EXTRA_TEXT lacks recent stages",
            extraText.contains("diagnostics share probe"),
        )
        assertTrue(
            "EXTRA_TEXT too large for Binder: ${extraText.length}",
            extraText.length <= 48_000,
        )
    }

    private fun capture(scenario: ActivityScenario<MainActivity>): android.graphics.Bitmap {
        lateinit var bmp: android.graphics.Bitmap
        scenario.onActivity { activity ->
            val view = activity.window.decorView
            bmp = android.graphics.Bitmap.createBitmap(
                view.width.coerceAtLeast(1), view.height.coerceAtLeast(1),
                android.graphics.Bitmap.Config.ARGB_8888,
            )
            view.draw(android.graphics.Canvas(bmp))
        }
        return bmp
    }

    private fun pixelDiff(
        a: android.graphics.Bitmap,
        b: android.graphics.Bitmap,
    ): Int {
        var diff = 0
        var x = 0
        while (x < minOf(a.width, b.width)) {
            var y = 0
            while (y < minOf(a.height, b.height)) {
                if (a.getPixel(x, y) != b.getPixel(x, y)) diff++
                y += 6
            }
            x += 6
        }
        return diff
    }

    private fun sendTouch(
        action: Int,
        points: List<Pair<Float, Float>>,
        downTime: Long,
    ) {
        val props = points.indices.map { i ->
            android.view.MotionEvent.PointerProperties().apply {
                id = i
                toolType = android.view.MotionEvent.TOOL_TYPE_FINGER
            }
        }.toTypedArray()
        val coords = points.map { (x, y) ->
            android.view.MotionEvent.PointerCoords().apply {
                this.x = x
                this.y = y
                pressure = 1f
                size = 1f
            }
        }.toTypedArray()
        val event = android.view.MotionEvent.obtain(
            downTime, android.os.SystemClock.uptimeMillis(), action,
            points.size, props, coords, 0, 0, 1f, 1f, 0, 0,
            android.view.InputDevice.SOURCE_TOUCHSCREEN, 0,
        )
        InstrumentationRegistry.getInstrumentation().sendPointerSync(event)
        event.recycle()
    }

@Test
    fun satelliteChipTogglesInAppUnderlay() {
        // User request: the visible satellite button must show the
        // in-app underlay directly, not open an external Maps app
        // and not require Tools. Tile download is not asserted
        // (emulator network); state/UI toggle is.
        val device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val diag = File(context.filesDir, "diagnostics.txt")
        // Seed a calibration (10 m per drawing unit) so satellite
        // tiles render and zoom level starts below the cap.
        val sampleBytes = context.assets.open("sample.dxf").use { it.readBytes() }
        val fp = java.security.MessageDigest.getInstance("SHA-256")
            .digest(sampleBytes).joinToString("") { "%02x".format(it) }.take(16)
        val cal = Calibration.fromLatLon(
            listOf(Pt(0.0, 0.0), Pt(100.0, 0.0), Pt(0.0, 100.0)),
            listOf(
                LatLon(30.0, 31.0),
                LatLon(30.0, 31.0104),
                LatLon(30.009, 31.0),
            ),
        )!!
        File(context.filesDir, "drawing-$fp.json").writeText(
            org.json.JSONObject().put(
                "calibration",
                org.json.JSONObject()
                    .put("originLat", cal.origin.lat)
                    .put("originLon", cal.origin.lon)
                    .put("a", cal.matrix.a).put("b", cal.matrix.b)
                    .put("c", cal.matrix.c).put("d", cal.matrix.d)
                    .put("e", cal.matrix.e).put("f", cal.matrix.f)
                    .put("maxResidual", 0.0)
                    .put("note", "ربط العينة التجريبية"),
            ).toString(),
        )
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            assertTrue(device.wait(Until.hasObject(By.text("افتح لوحة")), 10_000))
            openSample(device)
            diag.delete()
            shot(scenario, "satellite-before.png")
            // Chip sits in a horizontally scrollable row; swipe it
            // into view if needed (RTL overflow goes left).
            val chip = device.findObject(By.desc("قمر صناعي"))
            assertTrue("satellite rail item missing", chip != null)
            val chipX = chip.visibleBounds.centerX()
            val chipY = chip.visibleBounds.centerY()
            var turnedOn = false
            repeat(3) {
                if (!turnedOn) {
                    // Log is ground truth; the accessibility tree
                    // sometimes lags the dynamic description.
                    if (diag.exists() &&
                        diag.readText().contains("satellite: on=true")
                    ) {
                        turnedOn = true
                    } else {
                        device.click(chipX, chipY)
                        turnedOn = device.wait(
                            Until.hasObject(By.desc("قمر صناعي ✓")), 3_000,
                        ) || (diag.exists() &&
                            diag.readText().contains("satellite: on=true"))
                    }
                }
            }
            assertTrue(
                "satellite did not turn on; chip=$chipX,$chipY " +
                    "log=${if (diag.exists()) diag.readText() else ""}",
                turnedOn,
            )
            Thread.sleep(500)
            var log = if (diag.exists()) diag.readText() else ""
            assertTrue("satellite on not logged; log=$log", log.contains("satellite: on=true"))
            // Pinch zoom in: sharper tile zoom must be requested
            // (state asserted; tile download not required here).
            fun satZoom(l: String) = Regex("satellite: z=(\\d+)")
                .findAll(l).lastOrNull()?.groupValues?.get(1)?.toIntOrNull() ?: -1
            val zBefore = satZoom(log)
            assertTrue("tile zoom not logged; log=$log", zBefore in 1..18)
            val w = device.displayWidth.toFloat()
            val h = device.displayHeight.toFloat()
            val cx = w * 0.5f
            val cy = h * 0.55f
            val t0 = android.os.SystemClock.uptimeMillis()
            sendTouch(android.view.MotionEvent.ACTION_DOWN, listOf(cx - 60f to cy), t0)
            sendTouch(
                android.view.MotionEvent.ACTION_POINTER_DOWN or
                    (1 shl android.view.MotionEvent.ACTION_POINTER_INDEX_SHIFT),
                listOf(cx - 60f to cy, cx + 60f to cy), t0,
            )
            for (i in 1..10) {
                val spread = 60f + i * 30f
                sendTouch(
                    android.view.MotionEvent.ACTION_MOVE,
                    listOf(cx - spread to cy, cx + spread to cy), t0,
                )
                Thread.sleep(30)
            }
            sendTouch(
                android.view.MotionEvent.ACTION_POINTER_UP or
                    (1 shl android.view.MotionEvent.ACTION_POINTER_INDEX_SHIFT),
                listOf(cx - 360f to cy, cx + 360f to cy), t0,
            )
            sendTouch(android.view.MotionEvent.ACTION_UP, listOf(cx - 360f to cy), t0)
            Thread.sleep(1_000)
            log = if (diag.exists()) diag.readText() else ""
            assertTrue(
                "tile zoom did not sharpen on zoom-in: $zBefore -> ${satZoom(log)}; log=$log",
                satZoom(log) > zBefore,
            )
            var turnedOff = false
            repeat(3) {
                if (!turnedOff) {
                    if (diag.exists() &&
                        diag.readText().contains("satellite: on=false")
                    ) {
                        turnedOff = true
                    } else {
                        Thread.sleep(600)
                        device.click(chipX, chipY)
                        turnedOff = device.wait(
                            Until.hasObject(By.desc("قمر صناعي")), 3_000,
                        ) || (diag.exists() &&
                            diag.readText().contains("satellite: on=false"))
                    }
                }
            }
            assertTrue("satellite did not turn off", turnedOff)
            Thread.sleep(500)
            log = if (diag.exists()) diag.readText() else ""
            assertTrue("satellite off not logged; log=$log", log.contains("satellite: on=false"))
        }
    }

    @Test
    fun oneFingerPanAndPinchZoomMoveDrawing() {
        val device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val diag = File(context.filesDir, "diagnostics.txt")
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            assertTrue(device.wait(Until.hasObject(By.text("افتح لوحة")), 10_000))
            openSample(device)
            Thread.sleep(500)
            val w = device.displayWidth.toFloat()
            val h = device.displayHeight.toFloat()
            val cy = h * 0.55f
            val before = capture(scenario)
            // One-finger drag rightwards across the canvas.
            diag.delete()
            val t0 = android.os.SystemClock.uptimeMillis()
            sendTouch(android.view.MotionEvent.ACTION_DOWN, listOf(w * 0.25f to cy), t0)
            for (i in 1..10) {
                sendTouch(
                    android.view.MotionEvent.ACTION_MOVE,
                    listOf((w * 0.25f + w * 0.045f * i) to cy), t0,
                )
                Thread.sleep(30)
            }
            sendTouch(android.view.MotionEvent.ACTION_UP, listOf(w * 0.70f to cy), t0)
            Thread.sleep(800)
            val afterPan = capture(scenario)
            assertTrue(
                "drawing did not move on one-finger pan (diff=${pixelDiff(before, afterPan)})",
                pixelDiff(before, afterPan) > 80,
            )
            var log = if (diag.exists()) diag.readText() else ""
            assertTrue("pan gesture not logged; log=$log", log.contains("gesture: panPx="))
            // Pinch out around canvas centre: zoom must engage.
            diag.delete()
            val t1 = android.os.SystemClock.uptimeMillis()
            val cx = w * 0.5f
            sendTouch(android.view.MotionEvent.ACTION_DOWN, listOf(cx - 80f to cy), t1)
            sendTouch(
                android.view.MotionEvent.ACTION_POINTER_DOWN or
                    (1 shl android.view.MotionEvent.ACTION_POINTER_INDEX_SHIFT),
                listOf(cx - 80f to cy, cx + 80f to cy), t1,
            )
            for (i in 1..10) {
                val spread = 80f + i * 22f
                sendTouch(
                    android.view.MotionEvent.ACTION_MOVE,
                    listOf(cx - spread to cy, cx + spread to cy), t1,
                )
                Thread.sleep(30)
            }
            sendTouch(
                android.view.MotionEvent.ACTION_POINTER_UP or
                    (1 shl android.view.MotionEvent.ACTION_POINTER_INDEX_SHIFT),
                listOf(cx - 300f to cy, cx + 300f to cy), t1,
            )
            sendTouch(android.view.MotionEvent.ACTION_UP, listOf(cx - 300f to cy), t1)
            Thread.sleep(800)
            val afterPinch = capture(scenario)
            assertTrue(
                "drawing did not change on pinch (diff=${pixelDiff(afterPan, afterPinch)})",
                pixelDiff(afterPan, afterPinch) > 80,
            )
            log = if (diag.exists()) diag.readText() else ""
            val zoom = Regex("zoom=([0-9.]+)").find(log)
                ?.groupValues?.get(1)?.toDoubleOrNull() ?: 0.0
            assertTrue("pinch zoom not logged/applied; log=$log", zoom > 1.5)
            shot(scenario, "ar-gestures.png")
        }
    }

    @Test
    fun gpsDotVisibleWithFixAndExplainedWhenOutside() {
        val device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        // Seed a calibration for the bundled sample (same fingerprint
        // the app computes) mapping drawing metres to a synthetic
        // origin, so an injected fix lands inside the sample bounds.
        val sampleBytes = context.assets.open("sample.dxf").use { it.readBytes() }
        val fp = java.security.MessageDigest.getInstance("SHA-256")
            .digest(sampleBytes).joinToString("") { "%02x".format(it) }.take(16)
        val cal = Calibration.fromLatLon(
            listOf(Pt(0.0, 0.0), Pt(100.0, 0.0), Pt(0.0, 100.0)),
            listOf(
                LatLon(30.0, 31.0),
                LatLon(30.0, 31.001),
                LatLon(30.001, 31.0),
            ),
        )!!
        val stateFile = File(context.filesDir, "drawing-$fp.json")
        val root = org.json.JSONObject().put(
            "calibration",
            org.json.JSONObject()
                .put("originLat", cal.origin.lat)
                .put("originLon", cal.origin.lon)
                .put("a", cal.matrix.a).put("b", cal.matrix.b)
                .put("c", cal.matrix.c).put("d", cal.matrix.d)
                .put("e", cal.matrix.e).put("f", cal.matrix.f)
                .put("maxResidual", 0.0)
                .put("note", "ربط العينة التجريبية"),
        )
        stateFile.writeText(root.toString())
        val testPkg = InstrumentationRegistry.getInstrumentation()
            .context.packageName
        device.executeShellCommand(
            "appops set $testPkg android:mock_location allow",
        )
        device.executeShellCommand(
            "appops set ${context.packageName} android:mock_location allow",
        )
        val lm = context.getSystemService(
            android.content.Context.LOCATION_SERVICE,
        ) as android.location.LocationManager
        fun inject(lat: Double, lon: Double) {
            try {
                lm.addTestProvider(
                    android.location.LocationManager.GPS_PROVIDER,
                    false, true, false, false, true, true, true,
                    android.location.provider.ProviderProperties.POWER_USAGE_LOW,
                    android.location.provider.ProviderProperties.ACCURACY_FINE,
                )
            } catch (_: IllegalArgumentException) {
                // Already added by an earlier injection.
            }
            lm.setTestProviderEnabled(
                android.location.LocationManager.GPS_PROVIDER, true,
            )
            val loc = android.location.Location(
                android.location.LocationManager.GPS_PROVIDER,
            ).apply {
                latitude = lat
                longitude = lon
                accuracy = 5f
                time = System.currentTimeMillis()
                elapsedRealtimeNanos =
                    android.os.SystemClock.elapsedRealtimeNanos()
            }
            lm.setTestProviderLocation(
                android.location.LocationManager.GPS_PROVIDER, loc,
            )
        }
        try {
            ActivityScenario.launch(MainActivity::class.java).use { scenario ->
                assertTrue(device.wait(Until.hasObject(By.text("افتح لوحة")), 10_000))
                openSample(device)
                val inside = cal.drawingToLatLon(50.0, 25.0)
                // Re-inject so the fix stays fresh while we look.
                var blue = 0
                repeat(6) {
                    inject(inside.lat, inside.lon)
                    Thread.sleep(1_200)
                    val bmp = capture(scenario)
                    blue = 0
                    var x = 0
                    while (x < bmp.width) {
                        var y = 0
                        // Canvas only: exclude the blue GPS button bar.
                        while (y < bmp.height * 3 / 4) {
                            val px = bmp.getPixel(x, y)
                            val r = android.graphics.Color.red(px)
                            val g = android.graphics.Color.green(px)
                            val b = android.graphics.Color.blue(px)
                            // GPS blue 0x1D9BF0 (allow anti-aliasing).
                            if (b > 200 && g in 120..190 && r < 90) blue++
                            y += 2
                        }
                        x += 2
                    }
                    if (blue > 5) return@repeat
                }
                shot(scenario, "ar-gps-dot.png")
                assertTrue("GPS dot pixels not found (blue=$blue)", blue > 5)
                // Emulator default fix may race the injected one;
                // keep injecting inside until the banner clears.
                // Alternate two inside points: the app requests
                // updates with a 0.5 m min-distance, so re-injecting
                // identical coordinates can be filtered out while
                // the emulator default fix wins the race.
                val insideB = cal.drawingToLatLon(54.0, 29.0)
                var insideOk = false
                repeat(30) {
                    if (!insideOk) {
                        inject(inside.lat, inside.lon)
                        Thread.sleep(500)
                        inject(insideB.lat, insideB.lon)
                        Thread.sleep(500)
                        insideOk = device.findObject(
                            By.descContains("بره حدود اللوحة"),
                        ) == null && device.findObject(
                            By.textContains("بره حدود اللوحة"),
                        ) == null
                    }
                }
                assertTrue(
                    "injected inside fix reported outside drawing",
                    insideOk,
                )
                // Fix far outside the drawing: plain explanation.
                // Keep re-injecting while checking: the emulator
                // default fix races the injected one and can
                // clear the banner during a passive wait (the
                // screenshot showed the banner while the wait
                // still timed out).
                val outside = cal.drawingToLatLon(5000.0, 5000.0)
                val outsideB = cal.drawingToLatLon(5012.0, 5012.0)
                var outsideOk = false
                repeat(12) {
                    if (!outsideOk) {
                        inject(outside.lat, outside.lon)
                        Thread.sleep(700)
                        inject(outsideB.lat, outsideB.lon)
                        Thread.sleep(700)
                        outsideOk = device.findObject(
                            By.descContains("بره حدود اللوحة"),
                        ) != null || device.findObject(
                            By.textContains("بره حدود اللوحة"),
                        ) != null
                    }
                }
                shot(scenario, "ar-gps-outside.png")
                assertTrue("outside-drawing explanation missing", outsideOk)
                // v0.2.7 report: far fix must never drag the view
                // off the drawing. The gate logs its decision and
                // the drawing keeps rendering (drawn > 0).
                val logAfterFar = DiagLog.read(context)
                assertTrue(
                    "far fix not blocked by follow gate",
                    logAfterFar.contains("view: follow-blocked-far"),
                )
                val lastDrawn = Regex("drawn=(\\d+)")
                    .findAll(logAfterFar).lastOrNull()
                    ?.groupValues?.get(1)?.toIntOrNull() ?: 0
                assertTrue(
                    "drawing vanished under far fix (drawn=$lastDrawn)",
                    lastDrawn > 0,
                )
                // Fit with GPS still on far away: centres the
                // drawing, logs the decision, and the next far
                // fix must not undo it.
                device.findObject(By.desc("ملاءمة الشاشة"))?.click()
                Thread.sleep(800)
                inject(outside.lat, outside.lon)
                Thread.sleep(1_200)
                inject(outsideB.lat, outsideB.lon)
                Thread.sleep(1_200)
                val logAfterFit = DiagLog.read(context)
                assertTrue(
                    "fit decision not logged",
                    logAfterFit.contains("view: fit"),
                )
                val drawnAfterFit = Regex("drawn=(\\d+)")
                    .findAll(logAfterFit).lastOrNull()
                    ?.groupValues?.get(1)?.toIntOrNull() ?: 0
                assertTrue(
                    "fit undone by far fix (drawn=$drawnAfterFit)",
                    drawnAfterFit > 0,
                )
            }
        } finally {
            stateFile.delete()
            try {
                lm.setTestProviderEnabled(
                    android.location.LocationManager.GPS_PROVIDER, false,
                )
                lm.removeTestProvider(
                    android.location.LocationManager.GPS_PROVIDER,
                )
            } catch (_: Exception) {
            }
        }
    }

    @Test
    fun measureAndTrackingToggleOffAndCompassMode() {
        val device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            assertTrue(device.wait(Until.hasObject(By.text("افتح لوحة")), 10_000))
            openSample(device)
            Thread.sleep(800)

            // Measure: on, then tap again must turn it OFF
            // (v0.2.0 report: it cycled distance/area forever).
            fun tapDesc(desc: String) {
                // Click the semantics node itself, not raw screen
                // coordinates: coordinate taps on the rail were
                // landing on a neighbouring item when the layout
                // shifted under the tap (banner/strip reflow),
                // which flaked this gate repeatedly. Node click
                // dispatches to the exact item regardless.
                val obj = device.wait(Until.findObject(By.desc(desc)), 5_000)
                assertTrue("rail item $desc missing", obj != null)
                obj.click()
                device.waitForIdle(2_000)
            }
            fun modePill(): String =
                device.findObject(By.textContains("الوضع:"))?.text ?: ""
            fun waitMode(substr: String): Boolean {
                repeat(20) {
                    if (modePill().contains(substr)) return true
                    Thread.sleep(400)
                }
                return modePill().contains(substr)
            }
            tapDesc("قياس")
            if (!waitMode("قياس")) {
                // Flaky rail tap on the headless emulator (seen
                // before with satellite/tools): retry once, but
                // only while still off so we never toggle it off.
                tapDesc("قياس")
            }
            shot(scenario, "ar-measure-on.png")
            assertTrue(
                "measure mode did not turn on; pill=${modePill()}",
                waitMode("قياس"),
            )
            repeat(6) {
                if (!modePill().contains("إحداثيات")) {
                    tapDesc("قياس")
                    waitMode("إحداثيات")
                }
            }
            assertTrue(
                "measure mode did not turn off on second tap; pill=${modePill()}",
                modePill().contains("إحداثيات"),
            )
            shot(scenario, "ar-measure-off.png")

            // Tracking: GPS auto-starts (permission granted in
            // @Before) with follow on; tapping locate must stop
            // it for real, and tapping again restarts it.
            Thread.sleep(1_500)
            var stopped = false
            repeat(6) {
                if (!stopped &&
                    device.findObject(By.text("GPS متوقف")) == null
                ) {
                    tapDesc("حدّد مكاني")
                    stopped = device.wait(
                        Until.hasObject(By.text("GPS متوقف")), 3_000,
                    )
                }
            }
            assertTrue("tracking did not stop on locate tap", stopped)
            // Restart: tap only while the stopped state is
            // actually showing, then wait for that exact state
            // to clear. State-guarded retries can never toggle
            // it back off, and each attempt re-finds the node.
            // Restarted state signal: the strip leaves
            // «GPS متوقف» for «جارٍ التحديد…»/accuracy. Accept
            // either positive signal; screenshots showed
            // tracking back on while a gone-only wait timed
            // out on a stale node.
            fun trackingOn(): Boolean =
                device.findObject(By.textContains("جارٍ التحديد")) != null ||
                    device.findObject(By.textContains("دقة")) != null
            var restarted = trackingOn()
            repeat(6) {
                if (!restarted) {
                    if (device.findObject(By.text("GPS متوقف")) != null) {
                        tapDesc("حدّد مكاني")
                    }
                    device.wait(
                        Until.hasObject(By.textContains("جارٍ التحديد")),
                        2_000,
                    )
                    restarted = trackingOn() &&
                        device.findObject(By.text("GPS متوقف")) == null
                }
            }
            shot(scenario, "ar-tracking-restarted.png")
            assertTrue("tracking did not restart", restarted)

            // Compass heading-up toggle + north indicator.
            repeat(6) {
                if (device.findObject(
                        By.desc("الشمال — دوس للرجوع لوضع الشمال"),
                    ) == null &&
                    device.findObject(By.desc("بوصلة ✓")) == null
                ) {
                    tapDesc("بوصلة")
                    Thread.sleep(800)
                }
            }
            shot(scenario, "ar-compass.png")
            val north = device.findObject(
                By.desc("الشمال — دوس للرجوع لوضع الشمال"),
            )
            assertTrue(
                "compass mode / north indicator missing",
                north != null ||
                    device.findObject(By.desc("بوصلة ✓")) != null,
            )
            north?.click()
            Thread.sleep(600)
            assertTrue(
                "north tap did not return to north-up",
                device.findObject(By.desc("بوصلة")) != null,
            )

            // Satellite disk-cache UI in Tools (viewed tiles only,
            // with the provider-terms explanation).
            // Open Tools robustly: tap the rail node only while
            // a panel-only label («وضع اللمس», the same state
            // signal the other tools test asserts) is absent,
            // so retries can never toggle the panel closed.
            // The panel title text node is not reliably exposed
            // to UiAutomator, which flaked this gate.
            var toolsOpen = false
            repeat(6) {
                if (!toolsOpen) {
                    if (device.findObject(By.text("وضع اللمس")) == null) {
                        tapDesc("الأدوات")
                    }
                    toolsOpen = device.wait(
                        Until.hasObject(By.text("وضع اللمس")), 3_000,
                    )
                }
            }
            shot(scenario, "ar-tools-open-check.png")
            assertTrue("tools panel did not open", toolsOpen)
            var cacheText = device.findObject(
                By.textContains("صور القمر المحفوظة"),
            )
            repeat(12) {
                if (cacheText == null) {
                    device.swipe(
                        device.displayWidth / 3, device.displayHeight * 3 / 4,
                        device.displayWidth / 3, device.displayHeight / 3, 20,
                    )
                    Thread.sleep(500)
                    cacheText = device.findObject(
                        By.textContains("صور القمر المحفوظة"),
                    )
                }
            }
            shot(scenario, "ar-satellite-cache.png")
            assertTrue("satellite cache UI missing in tools", cacheText != null)
        }
    }

    @Test
    fun deepZoomLargeCoordinatesKeepLinesVisible() {
        // v0.2.0 phone report: zooming past a certain scale made
        // the drawing cut away, leaving only the plot number.
        // Real drawings sit on a national grid (coordinates in
        // the hundreds of thousands); rasterising those raw
        // values through float Path/Matrix math at deep zoom
        // lost the stroked geometry. Same case here: synthetic
        // plot at large coordinates, deep zoom, lines must be
        // present in the raster; zooming back out must too.
        val ox0 = 500_000.0
        val oy0 = 700_000.0
        val entities = listOf(
            Entity(
                "polyline", "L",
                listOf(
                    Pt(ox0, oy0), Pt(ox0 + 30, oy0),
                    Pt(ox0 + 30, oy0 + 20), Pt(ox0, oy0 + 20),
                ),
                closed = true,
            ),
            Entity("line", "L", listOf(Pt(ox0, oy0), Pt(ox0 + 30, oy0 + 20))),
            Entity("line", "L", listOf(Pt(ox0, oy0 + 20), Pt(ox0 + 30, oy0))),
            Entity(
                "text", "L", listOf(Pt(ox0 + 12, oy0 + 8)),
                text = "119", height = 6.0,
            ),
        )
        val layers = listOf(LayerInfo("L", 0xFFF2F2F7, true))
        val drawing = DxfDrawing(
            entities, layers,
            Bounds(ox0 - 20, oy0 - 20, ox0 + 50, oy0 + 40),
            null, null, DxfStats(emptyMap(), 0, false),
        )
        val index = EntityIndex(drawing)
        val visible = BooleanArray(1) { true }
        val canvasW = 1080f
        val canvasH = 1600f
        fun renderAt(scale: Double): RenderedVector {
            val viewOx = canvasW / 2 - (ox0 + 15) * scale
            val viewOy = canvasH / 2 + (oy0 + 10) * scale
            return renderVector(
                index, visible, "synthetic-deep", 0, 1f,
                scale, viewOx, viewOy, canvasW, canvasH,
            )!!
        }
        fun brightPixels(r: RenderedVector): Int {
            var n = 0
            var x = 0
            while (x < r.bitmap.width) {
                var y = 0
                while (y < r.bitmap.height) {
                    if (r.bitmap.getPixel(x, y) != 0) n++
                    y += 2
                }
                x += 2
            }
            return n
        }
        val deep = renderAt(34.0)
        assertTrue("deep zoom drew nothing", deep.drawn >= 3)
        val deepBright = brightPixels(deep)
        assertTrue(
            "deep zoom lines vanished (bright=$deepBright drawn=${deep.drawn})",
            deepBright > 400,
        )
        // Left plot boundary must rasterise near its true screen
        // position (x = centre - 15m * 34px/m), not collapse.
        val boundaryScreenX = canvasW / 2 - 15 * 34.0
        val bxPx = ((boundaryScreenX - deep.bx) * deep.res).toInt()
        var boundaryBright = 0
        for (x in (bxPx - 6)..(bxPx + 6)) {
            if (x !in 0 until deep.bitmap.width) continue
            var y = 0
            while (y < deep.bitmap.height) {
                if (deep.bitmap.getPixel(x, y) != 0) boundaryBright++
                y += 2
            }
        }
        assertTrue(
            "plot boundary missing at deep zoom (bright=$boundaryBright)",
            boundaryBright > 50,
        )
        val out = renderAt(2.0)
        assertTrue(
            "zoomed-out render blank",
            brightPixels(out) > 100,
        )
    }

    @Test
    fun compassRotationKeepsBitmapCoveringViewport() {
        // v0.2.5 phone report: compass on -> drawing disappears,
        // "drawing…" flickers. Simulated continuous heading
        // rotation on a tall viewport: one compass raster must
        // cover every heading (no re-raster loop), and its matrix
        // must keep the centre pinned.
        val ox0 = 400_000.0
        val oy0 = 800_000.0
        val entities = listOf(
            Entity(
                "polyline", "L",
                listOf(
                    Pt(ox0, oy0), Pt(ox0 + 100, oy0),
                    Pt(ox0 + 100, oy0 + 100), Pt(ox0, oy0 + 100),
                ),
                closed = true,
            ),
            Entity(
                "line", "L",
                listOf(Pt(ox0, oy0), Pt(ox0 + 100, oy0 + 100)),
            ),
        )
        val drawing = DxfDrawing(
            entities,
            listOf(LayerInfo("L", 0xFFF2F2F7, true)),
            Bounds(ox0, oy0, ox0 + 100, oy0 + 100),
            null, null, DxfStats(emptyMap(), 0, false),
        )
        val index = EntityIndex(drawing)
        val w = 1080f
        val h = 2400f
        val scale = 8.0
        val base = ViewTransform(scale, 0.0, 0.0)
            .centeredOn(Pt(ox0 + 50, oy0 + 50), w.toDouble(), h.toDouble())
        val r = renderVector(
            index, BooleanArray(1) { true }, "synthetic-compass",
            0, 1f, scale, base.ox, base.oy, w, h,
            rotationDeg = 0.0, marginFrac = 0.55,
            coverRotation = true,
        )!!
        assertTrue("compass raster drew nothing", r.drawn >= 1)
        var heading = 0.0
        while (heading < 360.0) {
            val v = base.withRotation(
                -heading, w / 2.0, h / 2.0,
            )
            assertTrue(
                "heading=$heading not covered",
                r.covers(v.scale, v.ox, v.oy, w, h, v.rotationDeg),
            )
            // Centre bitmap pixel maps to screen centre.
            val cu = (w / 2 - r.bx) * r.res
            val cv = (h / 2 - r.by) * r.res
            val pts = floatArrayOf(cu.toFloat(), cv.toFloat())
            r.matrix(v.scale, v.ox, v.oy, v.rotationDeg)
                .mapPoints(pts)
            assertEquals(w / 2.0, pts[0].toDouble(), 1.0)
            assertEquals(h / 2.0, pts[1].toDouble(), 1.0)
            heading += 5.0
        }
        // Zoom in/out with compass still bounded: inside the
        // sharpness band covered, outside needs one re-raster.
        val rot = base.withRotation(-40.0, w / 2.0, h / 2.0)
        val zin = rot.zoomedAt(w / 2.0, h / 2.0, 0.0, 0.0, 1.2)
        assertTrue(r.covers(zin.scale, zin.ox, zin.oy, w, h, -40.0))
        val zbig = rot.zoomedAt(w / 2.0, h / 2.0, 0.0, 0.0, 2.0)
        assertTrue(!r.covers(zbig.scale, zbig.ox, zbig.oy, w, h, -40.0))
        val zout = rot.zoomedAt(w / 2.0, h / 2.0, 0.0, 0.0, 0.5)
        assertTrue(!r.covers(zout.scale, zout.ox, zout.oy, w, h, -40.0))
    }

    @Test
    fun rasterWhileCompassRotatedHasVisiblePixels() {
        // v0.2.8 screen recording: compass ON -> drawing lines
        // vanish (empty grid / satellite only), OFF -> return.
        // The compass-on re-raster ran with rotated view offsets
        // into a north-up bitmap, so entities landed outside it
        // while drawn>0. Rasterise exactly like the real path
        // (rotated offsets + rotationDeg) and assert pixels.
        val ox0 = 400_000.0
        val oy0 = 800_000.0
        val entities = listOf(
            Entity(
                "polyline", "L",
                listOf(
                    Pt(ox0, oy0), Pt(ox0 + 100, oy0),
                    Pt(ox0 + 100, oy0 + 100), Pt(ox0, oy0 + 100),
                ),
                closed = true,
            ),
            Entity(
                "line", "L",
                listOf(Pt(ox0, oy0), Pt(ox0 + 100, oy0 + 100)),
            ),
            Entity(
                "line", "L",
                listOf(Pt(ox0 + 100, oy0), Pt(ox0, oy0 + 100)),
            ),
        )
        val drawing = DxfDrawing(
            entities,
            listOf(LayerInfo("L", 0xFFF2F2F7, true)),
            Bounds(ox0, oy0, ox0 + 100, oy0 + 100),
            null, null, DxfStats(emptyMap(), 0, false),
        )
        val index = EntityIndex(drawing)
        val w = 1080f
        val h = 2400f
        val scale = 8.0
        val base = ViewTransform(scale, 0.0, 0.0)
            .centeredOn(Pt(ox0 + 50, oy0 + 50), w.toDouble(), h.toDouble())
        for (heading in listOf(37.0, 90.0, 181.0, 270.0, 359.0)) {
            val v = base.withRotation(-heading, w / 2.0, h / 2.0)
            val r = renderVector(
                index, BooleanArray(1) { true }, "synthetic-compass-rot",
                0, 1f, scale, v.ox, v.oy, w, h,
                rotationDeg = v.rotationDeg, marginFrac = 0.55,
                coverRotation = true,
            )!!
            assertTrue("heading=$heading drew nothing", r.drawn >= 1)
            var bright = 0
            val bmp = r.bitmap
            var y = 0
            while (y < bmp.height) {
                var x = 0
                while (x < bmp.width) {
                    if (android.graphics.Color.alpha(
                            bmp.getPixel(x, y),
                        ) > 0
                    ) bright++
                    x += 2
                }
                y += 2
            }
            assertTrue(
                "heading=$heading bitmap blank (bright=$bright)",
                bright > 100,
            )
            // Display matrix keeps centre pinned and coverage
            // passes, so no idle re-raster loop while rotating.
            assertTrue(
                "heading=$heading not covered",
                r.covers(v.scale, v.ox, v.oy, w, h, v.rotationDeg),
            )
            val cu = (w / 2 - r.bx) * r.res
            val cv = (h / 2 - r.by) * r.res
            val pts = floatArrayOf(cu.toFloat(), cv.toFloat())
            r.matrix(v.scale, v.ox, v.oy, v.rotationDeg).mapPoints(pts)
            assertEquals(w / 2.0, pts[0].toDouble(), 1.0)
            assertEquals(h / 2.0, pts[1].toDouble(), 1.0)
        }
    }

    @Test
    fun drawingNeverPaintsOverHeader() {
        // v0.2.0 phone report: drawing/satellite lines spilled
        // over the top bar and warning banner, worst rotated or
        // zoomed. Compose drawing is not clipped to layout
        // bounds by default; the viewer must clip explicitly.
        val device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
        device.executeShellCommand(
            "cmd locale set-app-locales " +
                "io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps --locales ar-EG",
        )
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            assertTrue(device.wait(Until.hasObject(By.text("افتح لوحة")), 10_000))
            openSample(device)
            val w = device.displayWidth.toFloat()
            val h = device.displayHeight.toFloat()
            val cx = w * 0.5f
            val cy = h * 0.55f
            // Pinch-zoom deep twice so drawing content fills the
            // canvas and its margin would cross the header.
            repeat(2) {
                val t0 = android.os.SystemClock.uptimeMillis()
                sendTouch(android.view.MotionEvent.ACTION_DOWN, listOf(cx - 60f to cy), t0)
                sendTouch(
                    android.view.MotionEvent.ACTION_POINTER_DOWN or
                        (1 shl android.view.MotionEvent.ACTION_POINTER_INDEX_SHIFT),
                    listOf(cx - 60f to cy, cx + 60f to cy), t0,
                )
                for (i in 1..10) {
                    val spread = 60f + i * 30f
                    sendTouch(
                        android.view.MotionEvent.ACTION_MOVE,
                        listOf(cx - spread to cy, cx + spread to cy), t0,
                    )
                    Thread.sleep(30)
                }
                sendTouch(
                    android.view.MotionEvent.ACTION_POINTER_UP or
                        (1 shl android.view.MotionEvent.ACTION_POINTER_INDEX_SHIFT),
                    listOf(cx - 360f to cy, cx + 360f to cy), t0,
                )
                sendTouch(android.view.MotionEvent.ACTION_UP, listOf(cx - 360f to cy), t0)
                Thread.sleep(700)
            }
            // Pan the drawing up against the header.
            val t1 = android.os.SystemClock.uptimeMillis()
            sendTouch(android.view.MotionEvent.ACTION_DOWN, listOf(cx to cy), t1)
            for (i in 1..10) {
                sendTouch(
                    android.view.MotionEvent.ACTION_MOVE,
                    listOf(cx to (cy - i * 40f)), t1,
                )
                Thread.sleep(30)
            }
            sendTouch(android.view.MotionEvent.ACTION_UP, listOf(cx to (cy - 400f)), t1)
            Thread.sleep(900)
            shot(scenario, "ar-header-clip.png")
            val bmp = capture(scenario)
            // Top rows of the header must stay header-navy: no
            // bright drawing/satellite pixels may cross them.
            var spill = 0
            var x = 0
            while (x < bmp.width) {
                for (y in 0..10) {
                    val px = bmp.getPixel(x, y)
                    val r = android.graphics.Color.red(px)
                    val g = android.graphics.Color.green(px)
                    val b = android.graphics.Color.blue(px)
                    if (r > 70 || g > 110 || b > 150) spill++
                }
                x += 3
            }
            assertTrue(
                "drawing painted over header (spill pixels=$spill)",
                spill == 0,
            )
            // And the canvas below must still show the drawing.
            var canvasBright = 0
            x = 0
            while (x < bmp.width) {
                var y = bmp.height / 4
                while (y < bmp.height * 3 / 4) {
                    val px = bmp.getPixel(x, y)
                    if (android.graphics.Color.red(px) > 120 &&
                        android.graphics.Color.green(px) > 120
                    ) canvasBright++
                    y += 4
                }
                x += 4
            }
            assertTrue(
                "canvas blank after zoom/pan (bright=$canvasBright)",
                canvasBright > 20,
            )
        }
    }

    @Test
    fun manualUpdateCheckInToolsShowsOutcome() {
        // v0.2.2: «تحقق من التحديثات» lives in Tools (the
        // settings home) and a manual check always shows an
        // outcome — checking / up-to-date / available / failed
        // with a reason — never silence. CI network may or may
        // not reach GitHub; either outcome must be visible.
        val device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
        device.executeShellCommand(
            "cmd locale set-app-locales " +
                "io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps --locales ar-EG",
        )
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            assertTrue(device.wait(Until.hasObject(By.text("افتح لوحة")), 10_000))
            var toolsOpen = false
            repeat(6) {
                if (!toolsOpen) {
                    if (device.findObject(By.text("وضع اللمس")) == null) {
                        device.findObject(By.desc("الأدوات"))?.click()
                    }
                    toolsOpen = device.wait(
                        Until.hasObject(By.text("وضع اللمس")), 3_000,
                    )
                }
            }
            assertTrue("tools panel did not open", toolsOpen)
            assertTrue(
                "updates section missing",
                device.wait(Until.hasObject(By.text("التحديثات")), 5_000),
            )
            assertTrue(
                "current version missing",
                device.findObject(By.textContains("النسخة الحالية")) != null,
            )
            val check = device.findObject(By.text("تحقق من التحديثات"))
            assertTrue("manual update check button missing", check != null)
            shot(scenario, "ar-tools-updates.png")
            check.click()
            val outcomes = listOf(
                "جاري التحقق من التحديثات",
                "أنت على أحدث نسخة",
                "في تحديث جديد",
                "تعذر التحقق من التحديثات",
            )
            var seen: String? = null
            val deadline = System.currentTimeMillis() + 30_000
            while (System.currentTimeMillis() < deadline && seen == null) {
                seen = outcomes.firstOrNull {
                    device.findObject(By.textContains(it)) != null
                }
                if (seen == null) Thread.sleep(500)
            }
            shot(scenario, "ar-tools-updates-result.png")
            assertTrue(
                "manual check showed no outcome state", seen != null,
            )
        }
    }

    @Test
    fun satelliteOpacitySliderInTools() {
        // v0.2.1 request: satellite opacity slider mirroring the
        // drawing-opacity one, persisted, applied live.
        val device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val diag = File(context.filesDir, "diagnostics.txt")
        device.executeShellCommand(
            "cmd locale set-app-locales " +
                "io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps --locales ar-EG",
        )
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            assertTrue(device.wait(Until.hasObject(By.text("افتح لوحة")), 10_000))
            openSample(device)
            diag.delete()
            // Coordinate tap + diagnostics log as ground truth,
            // same de-flaked pattern as satelliteChipToggles:
            // node clicks on the rail intermittently miss.
            val chip = device.findObject(By.desc("قمر صناعي"))
            assertTrue("satellite rail item missing", chip != null)
            val chipX = chip.visibleBounds.centerX()
            val chipY = chip.visibleBounds.centerY()
            var turnedOn = false
            repeat(6) {
                if (!turnedOn) {
                    if (diag.exists() &&
                        diag.readText().contains("satellite: on=true")
                    ) {
                        turnedOn = true
                    } else {
                        device.click(chipX, chipY)
                        turnedOn = device.wait(
                            Until.hasObject(By.desc("قمر صناعي ✓")), 3_000,
                        ) || (diag.exists() &&
                            diag.readText().contains("satellite: on=true"))
                    }
                }
            }
            assertTrue(
                "satellite did not turn on; log=" +
                    if (diag.exists()) diag.readText() else "",
                turnedOn,
            )
            var toolsOpen = false
            repeat(6) {
                if (!toolsOpen) {
                    if (device.findObject(By.text("وضع اللمس")) == null) {
                        device.findObject(By.desc("الأدوات"))?.click()
                    }
                    toolsOpen = device.wait(
                        Until.hasObject(By.text("وضع اللمس")), 3_000,
                    )
                }
            }
            assertTrue("tools panel did not open", toolsOpen)
            // Scroll the panel with UiScrollable's own search,
            // which walks the semantics tree instead of guessing
            // swipe distances (manual swipes kept overshooting
            // to the panel bottom, past the slider).
            val scroller = androidx.test.uiautomator.UiScrollable(
                androidx.test.uiautomator.UiSelector().scrollable(true),
            )
            scroller.setAsVerticalList()
            val found = try {
                scroller.scrollTextIntoView("شفافية القمر الصناعي")
            } catch (_: Exception) {
                false
            }
            Thread.sleep(600)
            // scrollTextIntoView can report false even after
            // scrolling the slider into view (screenshot
            // evidence), so always search, with the raw
            // hierarchy dump as fallback evidence.
            val slider = device.findObject(By.textContains("شفافية القمر"))
                ?: device.findObject(By.descContains("شفافية القمر"))
            val hierarchy = java.io.ByteArrayOutputStream().also {
                device.dumpWindowHierarchy(it)
            }.toString("UTF-8")
            shot(scenario, "ar-satellite-opacity.png")
            assertTrue(
                "satellite opacity slider missing found=$found",
                slider != null || hierarchy.contains("شفافية القمر"),
            )
            assertTrue(
                "drawing opacity slider missing",
                device.findObject(By.descContains("شفافية اللوحة")) != null ||
                    device.findObject(By.textContains("شفافية اللوحة")) != null ||
                    hierarchy.contains("شفافية اللوحة"),
            )
        }
    }

    @Test
    fun installPermissionGateDeniedThenGranted() {
        // v0.2.3 install path itself: with the unknown-sources
        // allowance denied, a verified pending APK must show
        // the plain explanation + «اسمح بالتثبيت» routing to
        // system settings, and returning still denied must say
        // so; once granted (appops), returning must continue
        // to the system installer with the pending APK.
        val device = UiDevice.getInstance(
            InstrumentationRegistry.getInstrumentation(),
        )
        val context =
            InstrumentationRegistry.getInstrumentation().targetContext
        val pkg = context.packageName
        device.executeShellCommand(
            "cmd locale set-app-locales $pkg --locales ar-EG",
        )
        // Manifest must declare the install permission.
        val requested = context.packageManager
            .getPackageInfo(pkg, android.content.pm.PackageManager.GET_PERMISSIONS)
            .requestedPermissions?.toList() ?: emptyList()
        assertTrue(
            "REQUEST_INSTALL_PACKAGES not declared: $requested",
            requested.contains(
                "android.permission.REQUEST_INSTALL_PACKAGES",
            ),
        )
        // Intent builders are well-formed (AG-Guard pattern).
        val unknown = unknownSourcesIntent(context)
        assertEquals(
            android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            unknown.action,
        )
        assertEquals("package:$pkg", unknown.data.toString())
        val dir = File(context.cacheDir, "update").apply { mkdirs() }
        val probe = File(dir, "probe.apk").apply {
            writeBytes(byteArrayOf(0))
        }
        val install = installerIntent(context, probe)
        assertEquals(Intent.ACTION_VIEW, install.action)
        assertEquals(
            "application/vnd.android.package-archive", install.type,
        )
        assertTrue(
            "installer uri missing", install.data != null,
        )
        assertTrue(
            install.flags and
                Intent.FLAG_GRANT_READ_URI_PERMISSION != 0,
        )
        assertTrue(
            "no system installer resolves",
            context.packageManager.resolveActivity(install, 0) != null,
        )

        fun setInstallAppOp(mode: String) {
            device.executeShellCommand(
                "appops set --uid $pkg REQUEST_INSTALL_PACKAGES $mode",
            )
            Thread.sleep(500)
        }
        try {
            setInstallAppOp("ignore")
            assertTrue(
                "appop ignore did not deny install permission",
                !canInstallUpdates(context),
            )
            val intent = Intent(context, MainActivity::class.java)
                .putExtra("debug_install_gate", true)
            ActivityScenario.launch<MainActivity>(intent).use { scenario ->
                assertTrue(
                    device.wait(
                        Until.hasObject(By.textContains("اسمح بالتثبيت")),
                        10_000,
                    ),
                )
                assertTrue(
                    "permission explanation missing",
                    device.findObject(
                        By.textContains("سماح مرة واحدة"),
                    ) != null,
                )
                shot(scenario, "ar-install-permission-needed.png")
                // Route to system settings. Compose merged
                // semantics: tap the button node by description,
                // retrying with a coordinate tap at its centre
                // (node clicks intermittently miss on this gate).
                // The google_atd emulator image ships no Settings
                // app at all, so no unknown-sources activity
                // resolves there: then the honest outcome is the
                // manual-route message, asserted instead. On a
                // real device the settings screen exists.
                val settingsResolves = context.packageManager
                    .resolveActivity(unknown, 0) != null
                var leftApp = false
                var manualRouteShown = false
                val deadline = System.currentTimeMillis() + 30_000
                while (
                    System.currentTimeMillis() < deadline &&
                    !leftApp && !manualRouteShown
                ) {
                    val btn = device.findObject(By.desc("اسمح بالتثبيت"))
                        ?: device.findObject(By.text("اسمح بالتثبيت"))
                    if (btn != null) {
                        val b = btn.visibleBounds
                        device.click(b.centerX(), b.centerY())
                    }
                    val waitUntil = System.currentTimeMillis() + 4_000
                    while (
                        System.currentTimeMillis() < waitUntil &&
                        !leftApp && !manualRouteShown
                    ) {
                        leftApp = device.currentPackageName != pkg
                        manualRouteShown = device.findObject(
                            By.textContains("تعذر فتح شاشة السماح"),
                        ) != null
                        if (!leftApp && !manualRouteShown) {
                            Thread.sleep(400)
                        }
                    }
                }
                val gateLog = File(context.filesDir, "diagnostics.txt")
                    .takeIf { it.exists() }?.readText() ?: ""
                if (settingsResolves) {
                    assertTrue(
                        "allow button did not open system settings " +
                            "(foreground=${device.currentPackageName})",
                        leftApp,
                    )
                    device.pressBack()
                    assertTrue(
                        "still-denied state not shown after return",
                        device.wait(
                            Until.hasObject(
                                By.textContains("لسه السماح مش مفعّل"),
                            ),
                            10_000,
                        ),
                    )
                } else {
                    assertTrue(
                        "no settings activity on this image and no " +
                            "manual-route message shown; log=" +
                            gateLog.lineSequence()
                                .filter {
                                    it.contains("permission-settings")
                                }
                                .take(3).joinToString(" | "),
                        manualRouteShown,
                    )
                }
                shot(scenario, "ar-install-permission-denied.png")
                // Granted state: changing the appop live kills
                // the app process (Android behaviour, seen in
                // logcat), so relaunch with the debug-only
                // granted extra standing in for the system
                // grant; the installer intent itself is real.
                device.pressHome()
                Thread.sleep(1_000)
                device.executeShellCommand(
                    "am start --activity-clear-top " +
                        "-n $pkg/.MainActivity " +
                        "--ez debug_install_gate true " +
                        "--ez debug_install_gate_granted true",
                )
                assertTrue(
                    "granted state did not show install button",
                    device.wait(
                        Until.hasObject(By.text("نزّل وثبّت")),
                        15_000,
                    ),
                )
                val installBtn = device.findObject(
                    By.desc("نزّل وثبّت"),
                ) ?: device.findObject(By.text("نزّل وثبّت"))
                val ib = installBtn!!.visibleBounds
                device.click(ib.centerX(), ib.centerY())
                var log = ""
                val deadline2 = System.currentTimeMillis() + 20_000
                while (System.currentTimeMillis() < deadline2) {
                    log = File(context.filesDir, "diagnostics.txt")
                        .takeIf { it.exists() }?.readText() ?: ""
                    if (log.contains("installer-opened")) break
                    Thread.sleep(500)
                }
                assertTrue(
                    "installer-opened not logged after grant; " +
                        "foreground=${device.currentPackageName}",
                    log.contains("installer-opened"),
                )
                // Dismiss the installer prompt so scenario close
                // does not race it.
                device.pressBack()
                device.wait(Until.hasObject(By.pkg(pkg)), 10_000)
            }
        } finally {
            setInstallAppOp("default")
        }
    }

    @Test
    fun everyRailButtonAndToolResponds() {
        // Full-path sweep (user request 2026-12-28: test every
        // button/tool end to end): sample open, every rail item
        // toggles, layers panel, tools panel sections, fit, log.
        val device = UiDevice.getInstance(
            InstrumentationRegistry.getInstrumentation(),
        )
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            assertTrue(device.wait(Until.hasObject(By.text("افتح لوحة")), 10_000))
            openSample(device)
            // Nodes go stale while the viewer recomposes (render
            // loop); every tap re-finds and retries instead of
            // trusting one accessibility snapshot.
            fun safeTap(find: () -> androidx.test.uiautomator.UiObject2?): Boolean {
                repeat(4) {
                    try {
                        val obj = find() ?: return false
                        val b = obj.visibleBounds
                        device.click(b.centerX(), b.centerY())
                        Thread.sleep(700)
                        return true
                    } catch (
                        _: androidx.test.uiautomator.StaleObjectException
                    ) {
                        Thread.sleep(400)
                    }
                }
                return false
            }
            fun tapDesc(desc: String) {
                val ok = safeTap {
                    device.wait(Until.findObject(By.desc(desc)), 5_000)
                }
                assertTrue("rail item missing: $desc", ok)
            }
            // Satellite on/off; log is ground truth (the
            // accessibility tree lags the dynamic description).
            val diag = File(
                InstrumentationRegistry.getInstrumentation()
                    .targetContext.filesDir,
                "diagnostics.txt",
            )
            diag.delete()
            var satOn = false
            repeat(3) {
                if (!satOn) {
                    safeTap { device.findObject(By.desc("قمر صناعي")) }
                    Thread.sleep(800)
                    satOn = device.findObject(
                        By.desc("قمر صناعي ✓"),
                    ) != null || (diag.exists() &&
                        diag.readText().contains("satellite: on=true"))
                }
            }
            assertTrue("satellite did not toggle on", satOn)
            if (!safeTap { device.findObject(By.desc("قمر صناعي ✓")) }) {
                safeTap { device.findObject(By.desc("قمر صناعي")) }
            }
            // Measure on/off.
            tapDesc("قياس")
            tapDesc("قياس")
            // Compass on/off (emulator sensor may be absent; the
            // toggle must still respond without crashing).
            tapDesc("بوصلة")
            safeTap { device.findObject(By.desc("بوصلة ✓")) }
            // Fit + locate respond.
            tapDesc("ملاءمة الشاشة")
            tapDesc("حدّد مكاني")
            // Layers panel opens and closes.
            tapDesc("الطبقات")
            assertTrue(
                "layers panel missing",
                device.wait(Until.hasObject(By.text("الطبقات")), 5_000),
            )
            safeTap { device.findObject(By.text("إغلاق")) }
            Thread.sleep(600)
            // Tools panel: touch modes + update check present.
            tapDesc("الأدوات")
            assertTrue(
                "tools panel missing",
                device.wait(Until.hasObject(By.text("وضع اللمس")), 5_000),
            )
            var foundUpdate = false
            repeat(8) {
                if (device.findObject(By.text("تحقق من التحديثات")) != null) {
                    foundUpdate = true
                }
                device.swipe(500, 1600, 500, 700, 20)
                Thread.sleep(400)
            }
            assertTrue("update check missing in tools", foundUpdate)
            shot(scenario, "all-tools.png")
            safeTap { device.findObject(By.text("إغلاق")) }
            Thread.sleep(600)
            // Log button present in bottom strip.
            assertTrue(
                "log button missing",
                device.findObject(By.desc("السجل")) != null,
            )
        }
    }

    @Test
    fun pickElementCardHideDeleteRestore() {
        // v0.3.0 identify: tap an element, card shows layer/type,
        // hide layer, delete element from view, restore all.
        val device = UiDevice.getInstance(
            InstrumentationRegistry.getInstrumentation(),
        )
        // Isolate from earlier tests: autosaved draft state
        // (v0.5.1) can carry hidden elements/renames for the
        // sample into this test and empty the tap grid.
        InstrumentationRegistry.getInstrumentation().targetContext
            .filesDir.listFiles()
            ?.filter { it.name.startsWith("drawing-") }
            ?.forEach { it.delete() }
        ActivityScenario.launch(MainActivity::class.java).use {
            assertTrue(device.wait(Until.hasObject(By.text("افتح لوحة")), 10_000))
            openSample(device)
            fun safeTapText(text: String): Boolean {
                repeat(4) {
                    try {
                        val obj = device.findObject(By.text(text))
                            ?: return false
                        val b = obj.visibleBounds
                        device.click(b.centerX(), b.centerY())
                        Thread.sleep(700)
                        return true
                    } catch (_: androidx.test.uiautomator.StaleObjectException) {
                        Thread.sleep(400)
                    }
                }
                return false
            }
            val rail = device.wait(
                Until.findObject(By.desc("تحديد عنصر")), 5_000,
            )
            assertTrue("pick rail item missing", rail != null)
            device.click(
                rail.visibleBounds.centerX(), rail.visibleBounds.centerY(),
            )
            Thread.sleep(800)
            if (device.findObject(
                    By.textContains("الوضع: تحديد عنصر"),
                ) == null
            ) {
                device.findObject(By.desc("تحديد عنصر"))?.let {
                    device.click(
                        it.visibleBounds.centerX(),
                        it.visibleBounds.centerY(),
                    )
                }
                Thread.sleep(800)
            }
            assertTrue(
                "pick mode not active",
                device.wait(
                    Until.hasObject(By.textContains("الوضع: تحديد عنصر")),
                    5_000,
                ),
            )
            // Fit first: a persisted manual rotation from an
            // earlier test can tilt the sample off the tap grid.
            device.findObject(By.desc("ملاءمة الشاشة"))?.let {
                device.click(it.visibleBounds.centerX(), it.visibleBounds.centerY())
            }
            Thread.sleep(800)
            // Tap a grid over the fitted sample until an element
            // is picked (plots/roads/text cover most of it).
            val w = device.displayWidth
            val h = device.displayHeight
            var picked = false
            // Two grid rounds (v0.5.1 CI flake: one round picked
            // nothing on a slow emulator); refit between rounds.
            outer@ for (round in 0..1) {
              if (round > 0) {
                device.findObject(By.desc("ملاءمة الشاشة"))?.let {
                    device.click(it.visibleBounds.centerX(), it.visibleBounds.centerY())
                }
                Thread.sleep(900)
              }
              for (fy in listOf(0.35f, 0.45f, 0.55f, 0.65f, 0.30f, 0.75f, 0.25f, 0.80f)) {
                for (fx in listOf(0.55f, 0.45f, 0.65f, 0.35f, 0.75f)) {
                    // input tap: a short tap the gesture detector
                    // accepts (<400ms, no move); UiAutomator click
                    // can hold too long on a slow emulator.
                    device.executeShellCommand(
                        "input tap ${(w * fx).toInt()} ${(h * fy).toInt()}",
                    )
                    Thread.sleep(600)
                    if (device.findObject(
                            By.textContains("العنصر المحدد"),
                        ) != null
                    ) {
                        picked = true
                        break@outer
                    }
                }
              }
            }
            assertTrue("no element picked on sample", picked)
            assertTrue(
                "layer line missing on pick card",
                device.findObject(By.textContains("الطبقة (Layer)")) != null,
            )
            // Delete from view, then restore via card.
            assertTrue(
                "delete chip missing",
                safeTapText("حذف العنصر من العرض"),
            )
            assertTrue(
                "restore chip missing after delete",
                device.wait(
                    Until.hasObject(By.text("استرجاع العنصر")), 5_000,
                ),
            )
            assertTrue(safeTapText("استرجاع العنصر"))
            // Hide its layer, then show it again from the card.
            assertTrue(safeTapText("إخفاء الطبقة"))
            assertTrue(
                "show-layer chip missing",
                device.wait(
                    Until.hasObject(By.text("إظهار الطبقة")), 5_000,
                ),
            )
            assertTrue(safeTapText("إظهار الطبقة"))
            assertTrue(safeTapText("إغلاق"))
        }
    }

    @Test
    fun manualTwistRotationAnd3dMode() {
        // v0.4.0: two-finger twist rotates by hand (GPS/compass
        // off), north indicator shows angle and resets; 3D tilt
        // toggle + extrusion chip; pick still works under tilt.
        val device = UiDevice.getInstance(
            InstrumentationRegistry.getInstrumentation(),
        )
        val diag = File(
            InstrumentationRegistry.getInstrumentation()
                .targetContext.filesDir,
            "diagnostics.txt",
        )
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            assertTrue(device.wait(Until.hasObject(By.text("افتح لوحة")), 10_000))
            openSample(device)
            diag.delete()
            val w = device.displayWidth.toFloat()
            val h = device.displayHeight.toFloat()
            val cx = w * 0.45f
            val cy = h * 0.55f
            val r = 260f
            fun dispatch(
                action: Int, pts: List<Pair<Float, Float>>, t: Long,
            ) {
                val props = pts.mapIndexed { i, _ ->
                    android.view.MotionEvent.PointerProperties().apply {
                        id = i
                        toolType = android.view.MotionEvent.TOOL_TYPE_FINGER
                    }
                }.toTypedArray()
                val coords = pts.map { (x, y) ->
                    android.view.MotionEvent.PointerCoords().apply {
                        this.x = x
                        this.y = y
                        pressure = 1f
                        size = 1f
                    }
                }.toTypedArray()
                val ev = android.view.MotionEvent.obtain(
                    t, t, action, pts.size, props, coords,
                    0, 0, 1f, 1f, 0, 0, 0, 0,
                )
                scenario.onActivity { it.dispatchTouchEvent(ev) }
                ev.recycle()
            }
            val t0 = android.os.SystemClock.uptimeMillis()
            fun pt(deg: Double, sign: Double): Pair<Float, Float> {
                val rad = Math.toRadians(deg)
                return (cx + sign * r * kotlin.math.cos(rad)).toFloat() to
                    (cy + sign * r * kotlin.math.sin(rad)).toFloat()
            }
            dispatch(
                android.view.MotionEvent.ACTION_DOWN,
                listOf(pt(0.0, 1.0)), t0,
            )
            dispatch(
                android.view.MotionEvent.ACTION_POINTER_DOWN or
                    (1 shl android.view.MotionEvent.ACTION_POINTER_INDEX_SHIFT),
                listOf(pt(0.0, 1.0), pt(0.0, -1.0)), t0 + 50,
            )
            for (step in 1..8) {
                val deg = step * 5.0
                dispatch(
                    android.view.MotionEvent.ACTION_MOVE,
                    listOf(pt(deg, 1.0), pt(deg, -1.0)),
                    t0 + 50 + step * 40L,
                )
                Thread.sleep(60)
            }
            dispatch(
                android.view.MotionEvent.ACTION_POINTER_UP or
                    (1 shl android.view.MotionEvent.ACTION_POINTER_INDEX_SHIFT),
                listOf(pt(40.0, 1.0), pt(40.0, -1.0)), t0 + 450,
            )
            dispatch(
                android.view.MotionEvent.ACTION_UP,
                listOf(pt(40.0, 1.0)), t0 + 500,
            )
            Thread.sleep(900)
            assertTrue(
                "north indicator missing after manual twist",
                device.wait(
                    Until.hasObject(
                        By.desc("الشمال — دوس للرجوع لوضع الشمال"),
                    ),
                    5_000,
                ),
            )
            assertTrue(
                "manual-rotate not logged",
                diag.exists() &&
                    diag.readText().contains("view: manual-rotate"),
            )
            shot(scenario, "manual-rotate.png")
            // North tap resets to north-up.
            device.findObject(
                By.desc("الشمال — دوس للرجوع لوضع الشمال"),
            )?.click()
            Thread.sleep(800)
            // 3D on: chip + screenshot + pick under tilt.
            val rail3d = device.wait(
                Until.findObject(By.desc("وضع ثلاثي الأبعاد")), 5_000,
            )
            assertTrue("3D rail item missing", rail3d != null)
            device.click(
                rail3d.visibleBounds.centerX(),
                rail3d.visibleBounds.centerY(),
            )
            Thread.sleep(1_200)
            assertTrue(
                "extrusion chip missing in 3D",
                device.wait(
                    Until.hasObject(By.textContains("المجسمات")), 5_000,
                ),
            )
            assertTrue(
                "3d on not logged",
                diag.exists() && diag.readText().contains("3d: on=true"),
            )
            shot(scenario, "tilt-3d.png")
            // v0.4.1: zoom IN while extrusions are on (phone
            // report: blocks broke into each other), screenshot,
            // zoom back out, extrusions still alive.
            fun pinch3d(from: Float, to: Float) {
                val tp = android.os.SystemClock.uptimeMillis()
                dispatch(
                    android.view.MotionEvent.ACTION_DOWN,
                    listOf(cx - from to cy), tp,
                )
                dispatch(
                    android.view.MotionEvent.ACTION_POINTER_DOWN or
                        (1 shl android.view.MotionEvent.ACTION_POINTER_INDEX_SHIFT),
                    listOf(cx - from to cy, cx + from to cy), tp + 40,
                )
                for (step in 1..8) {
                    val spread = from + (to - from) * step / 8f
                    dispatch(
                        android.view.MotionEvent.ACTION_MOVE,
                        listOf(cx - spread to cy, cx + spread to cy),
                        tp + 40 + step * 35L,
                    )
                    Thread.sleep(50)
                }
                dispatch(
                    android.view.MotionEvent.ACTION_POINTER_UP or
                        (1 shl android.view.MotionEvent.ACTION_POINTER_INDEX_SHIFT),
                    listOf(cx - to to cy, cx + to to cy), tp + 400,
                )
                dispatch(
                    android.view.MotionEvent.ACTION_UP,
                    listOf(cx - to to cy), tp + 450,
                )
                Thread.sleep(900)
            }
            pinch3d(70f, 280f)
            shot(scenario, "tilt-3d-zoom.png")
            assertTrue(
                "extrusion chip lost after 3D zoom-in",
                device.findObject(By.textContains("المجسمات")) != null,
            )
            pinch3d(280f, 70f)
            shot(scenario, "tilt-3d-zoom-out.png")
            // Pick under tilt: tap grid until an element card shows.
            device.findObject(By.desc("تحديد عنصر"))?.click()
            Thread.sleep(700)
            var picked = false
            outer@ for (fy in listOf(0.55f, 0.65f, 0.45f, 0.75f, 0.38f)) {
                for (fx in listOf(0.45f, 0.55f, 0.35f, 0.65f)) {
                    device.executeShellCommand(
                        "input tap ${(w * fx).toInt()} ${(h * fy).toInt()}",
                    )
                    Thread.sleep(600)
                    if (device.findObject(
                            By.textContains("العنصر المحدد"),
                        ) != null
                    ) {
                        picked = true
                        break@outer
                    }
                }
            }
            assertTrue("no element picked under 3D tilt", picked)
            device.findObject(By.text("إغلاق"))?.click()
            Thread.sleep(500)
            // 3D off again.
            val rail3dOn = device.findObject(By.desc("وضع ثلاثي الأبعاد ✓"))
            assertTrue("3D on state missing", rail3dOn != null)
            device.click(
                rail3dOn!!.visibleBounds.centerX(),
                rail3dOn.visibleBounds.centerY(),
            )
            Thread.sleep(800)
        }
    }

    @Test
    fun searchStakeoutAndSunMode() {
        // v0.4.0: search plot number on sample, card opens,
        // «وديني ليها» sets stakeout pill; sun mode toggles.
        val device = UiDevice.getInstance(
            InstrumentationRegistry.getInstrumentation(),
        )
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            assertTrue(device.wait(Until.hasObject(By.text("افتح لوحة")), 10_000))
            openSample(device)
            val rail = device.wait(
                Until.findObject(By.desc("بحث في اللوحة")), 5_000,
            )
            assertTrue("search rail missing", rail != null)
            device.click(
                rail.visibleBounds.centerX(), rail.visibleBounds.centerY(),
            )
            Thread.sleep(900)
            val field = device.wait(
                Until.findObject(By.desc("خانة البحث في اللوحة")), 5_000,
            )
            assertTrue("search field missing", field != null)
            field.click()
            Thread.sleep(600)
            device.executeShellCommand("input text 12")
            Thread.sleep(1_200)
            // Result row "12 — طبقة ..." (exact plot first).
            val result = device.wait(
                Until.findObject(By.textContains("12 — طبقة")), 5_000,
            )
            assertTrue("search result missing", result != null)
            result.click()
            Thread.sleep(1_000)
            assertTrue(
                "pick card missing after search",
                device.wait(
                    Until.hasObject(By.textContains("العنصر المحدد")),
                    5_000,
                ),
            )
            val go = device.wait(
                Until.findObject(By.text("وديني ليها")), 5_000,
            )
            assertTrue("stakeout chip missing", go != null)
            go.click()
            Thread.sleep(900)
            assertTrue(
                "stakeout pill missing",
                device.wait(
                    Until.hasObject(By.textContains("الهدف")), 5_000,
                ) || device.findObject(By.text("إلغاء الهدف")) != null,
            )
            shot(scenario, "stakeout.png")
            device.findObject(By.text("إلغاء الهدف"))?.click()
            Thread.sleep(600)
            // Sun mode on/off (retry: rail may be scrolled).
            val diagFile = File(
                InstrumentationRegistry.getInstrumentation()
                    .targetContext.filesDir,
                "diagnostics.txt",
            )
            var sunOn = false
            repeat(4) {
                if (!sunOn) {
                    val sun = device.findObject(By.desc("وضع الشمس"))
                    if (sun != null) {
                        device.click(
                            sun.visibleBounds.centerX(),
                            sun.visibleBounds.centerY(),
                        )
                    }
                    Thread.sleep(1_000)
                    sunOn = device.findObject(
                        By.desc("وضع الشمس ✓"),
                    ) != null || (diagFile.exists() &&
                        diagFile.readText().contains("sun: on=true"))
                }
            }
            assertTrue("sun on state missing", sunOn)
            shot(scenario, "sun-mode.png")
            device.findObject(By.desc("وضع الشمس ✓"))?.click()
            Thread.sleep(800)
        }
    }

    @Test
    fun renameLayerPlotSearchAndSavePrompt() {
        // v0.5.0 same case: cryptic number layer renamed,
        // marked plot layer, exact search "1" must not return
        // "12"; back with unsaved changes asks to save.
        val device = UiDevice.getInstance(
            InstrumentationRegistry.getInstrumentation(),
        )
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            assertTrue(device.wait(Until.hasObject(By.text("افتح لوحة")), 10_000))
            openSample(device)
            device.findObject(By.desc("الطبقات"))?.click()
            Thread.sleep(900)
            // Filter to the number layer so its chips are
            // unambiguous among the other rows.
            val layerField = device.wait(
                Until.findObject(By.desc("خانة بحث الطبقات")), 5_000,
            )
            assertTrue("layer search field missing", layerField != null)
            layerField.click()
            Thread.sleep(600)
            device.executeShellCommand("input text NOTES")
            Thread.sleep(900)
            // Filter must narrow to one row: one plot chip.
            // (Suggested-road chips may still name other layers.)
            var plotChips = device.findObjects(By.text("رقم قطعة/مبنى"))
            repeat(5) {
                if (plotChips.size != 1) {
                    Thread.sleep(800)
                    plotChips = device.findObjects(By.text("رقم قطعة/مبنى"))
                }
            }
            assertTrue(
                "layer filter did not narrow: ${plotChips.size} rows",
                plotChips.size == 1,
            )
            val rename = device.wait(
                Until.findObject(By.desc("تسمية طبقة NOTES")), 5_000,
            )
            assertTrue("rename chip missing", rename != null)
            device.click(
                rename.visibleBounds.centerX(), rename.visibleBounds.centerY(),
            )
            Thread.sleep(900)
            val nameField = device.wait(
                Until.findObject(By.desc("خانة اسم الطبقة الجديد")), 5_000,
            )
            assertTrue("rename field missing", nameField != null)
            nameField.click()
            Thread.sleep(500)
            // ASCII name keeps shell input reliable; Arabic
            // display names are unit-tested in core search.
            device.executeShellCommand("input text BuildingNumber")
            Thread.sleep(700)
            device.findObject(By.text("حفظ الاسم"))?.click()
            Thread.sleep(900)
            assertTrue(
                "renamed layer not shown",
                device.wait(
                    Until.hasObject(By.textContains("BuildingNumber")),
                    5_000,
                ),
            )
            var plotChip = device.findObject(By.text("رقم قطعة/مبنى"))
            repeat(5) {
                if (plotChip == null) {
                    device.swipe(300, 1400, 300, 700, 20)
                    Thread.sleep(700)
                    plotChip = device.findObject(By.text("رقم قطعة/مبنى"))
                }
            }
            assertTrue("plot chip missing", plotChip != null)
            plotChip = plotChip!!
            device.click(
                plotChip.visibleBounds.centerX(),
                plotChip.visibleBounds.centerY(),
            )
            Thread.sleep(700)
            // Re-filter to the roads layer for its chip.
            val roadField = device.findObject(By.desc("خانة بحث الطبقات"))
            roadField?.click()
            Thread.sleep(500)
            repeat(5) { device.pressDelete() }
            device.executeShellCommand("input text ROADS")
            Thread.sleep(900)
            var roadChip = device.findObject(By.text("طريق"))
            repeat(5) {
                if (roadChip == null) {
                    device.swipe(300, 1400, 300, 700, 20)
                    Thread.sleep(700)
                    roadChip = device.findObject(By.text("طريق"))
                }
            }
            if (roadChip != null) {
                device.click(
                    roadChip.visibleBounds.centerX(),
                    roadChip.visibleBounds.centerY(),
                )
                Thread.sleep(700)
            }
            device.findObject(By.text("إغلاق"))?.click()
            Thread.sleep(700)
            // Search exact "1" inside plot layer only.
            val rail = device.wait(
                Until.findObject(By.desc("بحث في اللوحة")), 5_000,
            )
            assertTrue("search rail missing", rail != null)
            device.click(rail.visibleBounds.centerX(), rail.visibleBounds.centerY())
            Thread.sleep(900)
            val field = device.wait(
                Until.findObject(By.desc("خانة البحث في اللوحة")), 5_000,
            )
            assertTrue("search field missing", field != null)
            field.click()
            Thread.sleep(500)
            device.executeShellCommand("input text 1")
            Thread.sleep(1_200)
            // Scope chips make the panel tall; result may sit
            // below the fold/keyboard: scroll panel up.
            repeat(3) {
                if (device.findObject(
                        By.textContains("1 — طبقة BuildingNumber"),
                    ) == null
                ) {
                    device.swipe(400, 1100, 400, 500, 20)
                    Thread.sleep(700)
                }
            }
            shot(scenario, "plot-search-debug.png")
            val visibleTexts = device.findObjects(By.textContains("طبقة"))
                .mapNotNull { it.text }
            assertTrue(
                "exact plot result missing; visible=$visibleTexts",
                device.wait(
                    Until.hasObject(By.textContains("1 — طبقة BuildingNumber")),
                    5_000,
                ),
            )
            assertTrue(
                "similar number leaked into exact search",
                device.findObject(By.textContains("12 — طبقة")) == null,
            )
            shot(scenario, "plot-search-exact.png")
            device.findObject(By.text("إغلاق البحث"))?.click()
            Thread.sleep(700)
            // Unsaved renames: back must ask, cancel keeps app.
            device.pressBack()
            Thread.sleep(900)
            assertTrue(
                "save prompt missing",
                device.wait(
                    Until.hasObject(By.textContains("حفظ التغييرات")),
                    5_000,
                ),
            )
            shot(scenario, "save-prompt.png")
            device.findObject(By.text("إلغاء"))?.click()
            Thread.sleep(700)
            // Save explicitly from layers panel.
            device.findObject(By.desc("الطبقات"))?.click()
            Thread.sleep(900)
            val saveChip = device.wait(
                Until.findObject(By.text("حفظ التغييرات")), 5_000,
            )
            assertTrue("save chip missing", saveChip != null)
            saveChip.click()
            Thread.sleep(700)
        }
    }
}
