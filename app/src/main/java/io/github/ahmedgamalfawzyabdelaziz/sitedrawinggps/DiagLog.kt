package io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps

import android.content.Context
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Local diagnostics for file-open failures. Records stages, sizes and
 * error classes only — never drawing content or coordinates — so the
 * user can share it when an open fails instead of the app dying silently.
 */
object DiagLog {
    private const val MAX_BYTES = 128 * 1024

    @Synchronized
    fun log(context: Context, message: String) {
        try {
            val file = File(context.filesDir, "diagnostics.txt")
            if (file.exists() && file.length() > MAX_BYTES) {
                // Keep the recent tail; deleting the whole log threw
                // away exactly the stages leading to a failure.
                file.writeText(file.readText().takeLast(MAX_BYTES / 2))
            }
            val ts = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
            file.appendText("$ts $message\n")
        } catch (_: Throwable) {
            // Diagnostics must never break the app.
        }
    }

    /**
     * Log a failure with its stage, exception class, message, cause
     * chain and top stack frames. v0.1.2 logged only the class name,
     * which made an instantly reproducible engine-start failure
     * undiagnosable from the shared log. Messages are truncated and
     * single-lined; no drawing content or coordinates are recorded.
     */
    fun logThrowable(context: Context, stage: String, t: Throwable) {
        val sb = StringBuilder()
        sb.append(stage).append(": ")
        var cur: Throwable? = t
        var depth = 0
        while (cur != null && depth < 4) {
            if (depth > 0) sb.append(" <- caused by ")
            sb.append(cur.javaClass.name)
            cur.message?.let { sb.append(": ").append(it.replace('\n', ' ').take(300)) }
            cur = cur.cause
            depth++
        }
        t.stackTrace.take(6).forEach { frame ->
            sb.append("\n  at ").append(frame.className).append('.')
                .append(frame.methodName).append(':').append(frame.lineNumber)
        }
        log(context, sb.toString())
    }

    fun read(context: Context): String = try {
        val file = File(context.filesDir, "diagnostics.txt")
        if (file.exists()) file.readText().takeLast(32 * 1024) else "لا سجل بعد"
    } catch (_: Throwable) {
        "تعذر قراءة السجل"
    }
}

/**
 * Write the diagnostics log to a shareable .txt file and return it.
 * Stages, sizes and errors only — no drawing content or coordinates.
 */
fun diagnosticsShareFile(context: Context): File {
    val dir = File(context.cacheDir, "diagnostics-share").apply { mkdirs() }
    val ts = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())
    val file = File(dir, "site-drawing-gps-diagnostics-$ts.txt")
    file.writeText("site-drawing-gps diagnostics\n" + DiagLog.read(context))
    return file
}

/**
 * Log text carried inside the share intent itself (EXTRA_TEXT), in
 * addition to the .txt attachment: some receivers (reported on
 * phone: "Ask Muse") accept the share but silently drop the
 * EXTRA_STREAM attachment even with a correct read grant, so the
 * content must also travel as plain text. Capped well under the
 * Binder transaction limit, keeping the most recent tail with an
 * explicit truncation note — never silently cut.
 */
fun diagnosticsShareText(log: String, maxChars: Int = 48_000): String {
    val header = "site-drawing-gps diagnostics\n"
    if (header.length + log.length <= maxChars) return header + log
    val note = "[... truncated: older log lines omitted, " +
        "full log in the attached .txt / save-to-file ...]\n"
    val keep = (maxChars - header.length - note.length).coerceAtLeast(0)
    // Start at a line boundary so the tail is not a partial line.
    val tail = log.takeLast(keep).substringAfter('\n', log.takeLast(keep))
    return header + note + tail
}
