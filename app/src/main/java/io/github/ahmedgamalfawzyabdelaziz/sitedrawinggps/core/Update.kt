package io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core

import java.security.MessageDigest

/**
 * In-app update check against GitHub Releases (modelled on
 * AG-Guard): no token embedded, automatic check on open/resume
 * (throttled) plus a manual check button in Tools, in-app
 * banner only. Download is verified by mandatory SHA-256 (from
 * the release's .sha256 asset) AND signing-certificate match
 * with the installed app before any install prompt. Pure logic
 * here is unit-tested with fixtures; network/install live in
 * the UI layer. Automatic failures stay quiet (log only);
 * a manual check always reports its outcome to the user.
 */
/**
 * Live download progress for the updater (user request: a moving
 * percentage, never a frozen spinner). [percent] is null only
 * when the server gave no total size; text always shows MB
 * downloaded and, once measurable, speed.
 */
data class DownloadProgress(
    val downloadedBytes: Long,
    val totalBytes: Long,
    val bytesPerSecond: Double,
) {
    val percent: Int?
        get() = if (totalBytes > 0) {
            (downloadedBytes * 100 / totalBytes).toInt().coerceIn(0, 100)
        } else {
            null
        }

    fun label(): String {
        fun mb(b: Long) = "%.1f".format(b / 1_048_576.0)
        val speed = if (bytesPerSecond > 0) {
            " • ${"%.1f".format(bytesPerSecond / 1_048_576.0)} ميجا/ث"
        } else {
            ""
        }
        return if (percent != null) {
            "جاري تنزيل التحديث… $percent٪ " +
                "(${mb(downloadedBytes)} من ${mb(totalBytes)} ميجا)$speed"
        } else {
            "جاري تنزيل التحديث… ${mb(downloadedBytes)} ميجا$speed"
        }
    }
}

data class ReleaseInfo(
    val version: String,
    val apkUrl: String,
    val sha256Url: String?,
)

/** Compare dotted versions: negative if a<b, 0 if equal. */
fun compareVersions(a: String, b: String): Int {
    fun parts(v: String) = v.trim().removePrefix("v")
        .split(".").map { it.takeWhile { c -> c.isDigit() }.toIntOrNull() ?: 0 }
    val pa = parts(a)
    val pb = parts(b)
    for (i in 0 until maxOf(pa.size, pb.size)) {
        val d = (pa.getOrElse(i) { 0 }) - (pb.getOrElse(i) { 0 })
        if (d != 0) return d
    }
    return 0
}

fun isNewerVersion(candidate: String, current: String): Boolean =
    compareVersions(candidate, current) > 0

/**
 * Minimal GitHub release JSON extraction (tag + asset URLs)
 * without a JSON dependency in core. Returns null on anything
 * unexpected — the caller treats that as "no update info".
 */
fun parseReleaseJson(json: String): ReleaseInfo? {
    val tag = Regex(""""tag_name"\s*:\s*"([^"]+)"""")
        .find(json)?.groupValues?.get(1) ?: return null
    val version = tag.removePrefix("v")
    if (version.isBlank()) return null
    // Each asset object carries name + browser_download_url, but
    // the real GitHub payload nests an "uploader" object (braces
    // and all) between the two, so the gap must be allowed to
    // cross nested objects. Restricting the name to .apk /
    // .apk.sha256 keeps the lazy gap anchored to the right asset:
    // the first download URL after an asset's name is its own.
    // (v0.2.0/v0.2.1 used [^{}]*? here, which never matched the
    // real payload, so the banner silently never appeared.)
    val assetPattern = Regex(
        """"name"\s*:\s*"([^"]+\.apk(?:\.sha256)?)"[\s\S]*?""" +
            """"browser_download_url"\s*:\s*"([^"]+)"""",
    )
    var apkUrl: String? = null
    var shaUrl: String? = null
    for (m in assetPattern.findAll(json)) {
        val name = m.groupValues[1]
        val url = m.groupValues[2]
        when {
            name.endsWith(".apk") -> apkUrl = url
            name.endsWith(".apk.sha256") -> shaUrl = url
        }
    }
    val apk = apkUrl ?: return null
    return ReleaseInfo(version, apk, shaUrl)
}

enum class UpdateCheckOutcome { AVAILABLE, UP_TO_DATE, FAILED }

/**
 * Outcome of one update check. [code] is a stable machine code
 * for the diagnostics log ("available", "up-to-date",
 * "http-403", "network-UnknownHostException", "parse-failed");
 * [info] is set whenever a release was parsed, newer or not.
 */
data class UpdateCheckResult(
    val outcome: UpdateCheckOutcome,
    val code: String,
    val info: ReleaseInfo? = null,
)

/** Classify a finished check; never throws, never silent. */
fun evaluateUpdateCheck(
    httpCode: Int?,
    body: String?,
    currentVersion: String,
    errorName: String? = null,
): UpdateCheckResult {
    if (errorName != null) {
        return UpdateCheckResult(
            UpdateCheckOutcome.FAILED, "network-$errorName",
        )
    }
    if (httpCode != 200) {
        return UpdateCheckResult(
            UpdateCheckOutcome.FAILED, "http-${httpCode ?: "none"}",
        )
    }
    val info = body?.let { parseReleaseJson(it) }
        ?: return UpdateCheckResult(UpdateCheckOutcome.FAILED, "parse-failed")
    return if (isNewerVersion(info.version, currentVersion)) {
        UpdateCheckResult(UpdateCheckOutcome.AVAILABLE, "available", info)
    } else {
        UpdateCheckResult(UpdateCheckOutcome.UP_TO_DATE, "up-to-date", info)
    }
}

/** Plain-Arabic reason for a failed check code, for the user. */
fun updateCheckFailureReason(code: String): String = when {
    code == "http-403" || code == "http-429" ->
        "GitHub حدّد عدد الطلبات مؤقتًا"
    code.startsWith("http-") -> "GitHub رد بخطأ (${code.removePrefix("http-")})"
    code == "parse-failed" -> "رد GitHub مش مفهوم"
    code.startsWith("network-") -> "مفيش اتصال بـGitHub، اتأكد من الإنترنت"
    else -> "حصلت مشكلة غير متوقعة"
}

const val AUTO_UPDATE_CHECK_INTERVAL_MS = 30L * 60 * 1000

/** Automatic checks at most once per interval; manual always. */
fun shouldAutoCheckUpdates(
    lastCheckMs: Long,
    nowMs: Long,
    intervalMs: Long = AUTO_UPDATE_CHECK_INTERVAL_MS,
): Boolean =
    lastCheckMs <= 0L || nowMs - lastCheckMs >= intervalMs

/** Parse a sha256sum file body: "<hex>  <filename>". */
fun parseSha256File(body: String): String? {
    val hex = body.trim().split(Regex("\\s+")).firstOrNull() ?: return null
    return hex.lowercase().takeIf {
        it.length == 64 && it.all { c -> c in '0'..'9' || c in 'a'..'f' }
    }
}

fun sha256Hex(bytes: ByteArray): String =
    MessageDigest.getInstance("SHA-256").digest(bytes)
        .joinToString("") { "%02x".format(it) }

/** True only when the downloaded bytes match the published hash. */
fun verifySha256(bytes: ByteArray, expectedHex: String?): Boolean {
    if (expectedHex == null) return false
    return sha256Hex(bytes).equals(expectedHex, ignoreCase = true)
}

/**
 * Signing-certificate sets must match exactly (full set compare,
 * like AG-Guard's updater): an APK signed by anyone else is
 * refused even if its hash matches a tampered release.
 */
fun signerSetsMatch(installed: Set<String>, candidate: Set<String>): Boolean =
    installed.isNotEmpty() && installed == candidate

/**
 * Install-permission gate (v0.2.3): Android blocks any app from
 * installing another package until the user allows installs
 * from this app once (unknown sources). v0.2.2 declared no
 * REQUEST_INSTALL_PACKAGES and never checked, so the verified
 * download would have dead-ended at the system installer.
 */
enum class InstallGate { READY, NEEDS_PERMISSION }

fun installGate(canRequestInstalls: Boolean): InstallGate =
    if (canRequestInstalls) {
        InstallGate.READY
    } else {
        InstallGate.NEEDS_PERMISSION
    }

enum class PendingInstallAction { NONE, CONTINUE, STILL_BLOCKED }

/** What to do when returning to the app with a verified APK
 *  waiting on the install permission. */
fun pendingInstallAction(
    hasPendingApk: Boolean,
    canRequestInstalls: Boolean,
): PendingInstallAction = when {
    !hasPendingApk -> PendingInstallAction.NONE
    canRequestInstalls -> PendingInstallAction.CONTINUE
    else -> PendingInstallAction.STILL_BLOCKED
}

const val INSTALL_PERMISSION_EXPLANATION =
    "التحديث اتنزّل واتحقق منه. أندرويد محتاج سماح مرة واحدة " +
        "عشان «أنا فين؟» يثبّت التحديث: دوس «اسمح بالتثبيت» " +
        "وفعّل «السماح بالتثبيت من هذا المصدر»، وبعدين ارجع هنا " +
        "وهيكمل التثبيت لوحده"

const val INSTALL_PERMISSION_STILL_DENIED =
    "لسه السماح مش مفعّل؛ التحديث متحمّل ومتحقق منه ومستني. " +
        "دوس «اسمح بالتثبيت» وفعّل «السماح بالتثبيت من هذا المصدر»"
