package io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.webkit.JavascriptInterface
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.webkit.WebViewAssetLoader
import java.io.BufferedWriter
import java.io.File

/**
 * DWG -> DXF conversion in its own process (android:process=":dwg").
 *
 * v0.1.1 ran the LibreDWG WASM engine in a hidden WebView inside the
 * main process: when the renderer died under the conversion load, the
 * unhandled render-process crash took the whole app down the moment a
 * DWG file was picked. Here a dead engine only ends this activity with
 * a cancelled result, and the main app shows a readable error.
 *
 * Input: cacheDir/dwg-io/input.dwg (written by the main process).
 * Output: cacheDir/dwg-io/output.dxf, streamed to disk chunk by chunk so the
 * converted text is never held whole in memory.
 */
class DwgConverterActivity : Activity() {

    private var webView: WebView? = null
    private var writer: BufferedWriter? = null
    private var writtenChars = 0L
    private var finished = false
    private val handler = Handler(Looper.getMainLooper())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        DiagLog.log(this, "dwg-converter: start")

        val status = TextView(this).apply {
            text = "جاري تحويل DWG داخل الجهاز…\nاللوحة لا تغادر هاتفك."
            textSize = 16f
            gravity = Gravity.CENTER
        }
        val cancel = Button(this).apply {
            text = "إلغاء التحويل"
            setOnClickListener { finishWith(RESULT_CANCELED, "أُلغي التحويل") }
        }
        setContentView(
            LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(48, 48, 48, 48)
                addView(ProgressBar(this@DwgConverterActivity))
                addView(status)
                addView(cancel)
            },
        )

        try {
            val outFile = DwgIo.output(this)
            DiagLog.log(
                this,
                "dwg-converter: stage=prepare inputBytes=" +
                    DwgIo.input(this).length() + " ioDir=" + DwgIo.dir(this).name,
            )
            writer = outFile.bufferedWriter(Charsets.UTF_8)
            webView = buildWebView()
            DiagLog.log(this, "dwg-converter: stage=engine-created")
            // The WebView itself is never shown; only progress above.
            webView?.loadUrl(
                "https://appassets.androidplatform.net/assets/dwg/converter.html",
            )
        } catch (t: Throwable) {
            DiagLog.logThrowable(this, "dwg-converter: stage=engine-start failed", t)
            finishWith(
                RESULT_CANCELED,
                "تعذر بدء محرك DWG: ${t.javaClass.simpleName}: ${t.message}",
            )
            return
        }
        handler.postDelayed(
            { finishWith(RESULT_CANCELED, "انتهت مهلة تحويل DWG") },
            TIMEOUT_MS,
        )
    }

    private fun buildWebView(): WebView {
        val assetLoader = WebViewAssetLoader.Builder()
            .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(this))
            .addPathHandler(
                "/cache/",
                // A subdirectory, never cacheDir itself: exposing the
                // whole cache directory throws IllegalArgumentException.
                WebViewAssetLoader.InternalStoragePathHandler(this, DwgIo.dir(this)),
            )
            .build()
        return WebView(this).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.allowFileAccess = false
            settings.allowContentAccess = false
            webViewClient = object : WebViewClient() {
                override fun shouldInterceptRequest(
                    view: WebView,
                    request: WebResourceRequest,
                ): WebResourceResponse? {
                    // Only local app assets/cache; block all network.
                    return if (request.url.host == "appassets.androidplatform.net") {
                        assetLoader.shouldInterceptRequest(request.url)
                    } else {
                        WebResourceResponse(
                            "text/plain", "utf-8", 403, "Blocked",
                            emptyMap(), "".byteInputStream(),
                        )
                    }
                }

                override fun onReceivedError(
                    view: WebView,
                    request: WebResourceRequest,
                    error: WebResourceError,
                ) {
                    DiagLog.log(
                        this@DwgConverterActivity,
                        "dwg-converter: stage=web-error code=${error.errorCode} " +
                            "mainFrame=${request.isForMainFrame} " +
                            "path=${request.url.path} " +
                            "desc=${error.description?.toString()?.take(160)}",
                    )
                    if (request.isForMainFrame) {
                        finishWith(
                            RESULT_CANCELED,
                            "تعذر تحميل محرك DWG: ${error.description}",
                        )
                    }
                }

                override fun onReceivedHttpError(
                    view: WebView,
                    request: WebResourceRequest,
                    errorResponse: WebResourceResponse,
                ) {
                    DiagLog.log(
                        this@DwgConverterActivity,
                        "dwg-converter: stage=web-http-error " +
                            "status=${errorResponse.statusCode} " +
                            "path=${request.url.path}",
                    )
                }

                override fun onRenderProcessGone(
                    view: WebView,
                    detail: RenderProcessGoneDetail,
                ): Boolean {
                    // Engine died (memory/native). Report, don't crash.
                    DiagLog.log(
                        this@DwgConverterActivity,
                        "dwg-converter: render process gone " +
                            "crashed=${detail.didCrash()}",
                    )
                    finishWith(
                        RESULT_CANCELED,
                        "توقف محرك DWG أثناء التحويل (ذاكرة/حجم اللوحة)",
                    )
                    return true
                }
            }
            addJavascriptInterface(Bridge(), "Android")
        }
    }

    private inner class Bridge {
        @JavascriptInterface
        fun onStage(stage: String) {
            // Stage names and byte counts only; never drawing content.
            val clean = stage.replace(Regex("[^A-Za-z0-9= ._-]"), "?").take(120)
            DiagLog.log(this@DwgConverterActivity, "dwg-converter: stage=$clean")
        }

        @JavascriptInterface
        fun onChunk(chunk: String) {
            synchronized(this@DwgConverterActivity) {
                if (finished) return
                writtenChars += chunk.length
                if (writtenChars > MAX_OUTPUT_CHARS) {
                    runOnUiThread {
                        finishWith(RESULT_CANCELED, "ناتج التحويل أكبر من حد الأمان")
                    }
                    return
                }
                try {
                    writer?.write(chunk)
                } catch (t: Throwable) {
                    DiagLog.logThrowable(
                        this@DwgConverterActivity,
                        "dwg-converter: stage=write-output failed chars=$writtenChars",
                        t,
                    )
                    runOnUiThread {
                        finishWith(
                            RESULT_CANCELED,
                            "تعذر كتابة ناتج التحويل: ${t.javaClass.simpleName}: ${t.message}",
                        )
                    }
                }
            }
        }

        @JavascriptInterface
        fun onDone() {
            runOnUiThread { finishWith(RESULT_OK, null) }
        }

        @JavascriptInterface
        fun onError(message: String) {
            DiagLog.log(
                this@DwgConverterActivity,
                "dwg-converter: stage=js-error " +
                    message.replace('\n', ' ').take(300),
            )
            runOnUiThread { finishWith(RESULT_CANCELED, message) }
        }
    }

    private fun finishWith(result: Int, error: String?) {
        if (finished) return
        finished = true
        handler.removeCallbacksAndMessages(null)
        try {
            writer?.flush()
            writer?.close()
        } catch (_: Throwable) {
        }
        writer = null
        DiagLog.log(
            this,
            "dwg-converter: finish result=$result chars=$writtenChars error=$error",
        )
        setResult(
            result,
            Intent().putExtra(EXTRA_ERROR, error),
        )
        try {
            webView?.destroy()
        } catch (_: Throwable) {
        }
        webView = null
        finish()
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        try {
            writer?.close()
        } catch (_: Throwable) {
        }
        try {
            webView?.destroy()
        } catch (_: Throwable) {
        }
        super.onDestroy()
    }

    companion object {
        const val EXTRA_ERROR = "error"
        private const val TIMEOUT_MS = 180_000L
        private const val MAX_OUTPUT_CHARS = 64L * 1024 * 1024
    }
}
