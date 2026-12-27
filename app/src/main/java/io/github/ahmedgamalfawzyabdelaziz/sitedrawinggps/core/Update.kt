package io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core

import java.security.MessageDigest

/**
 * In-app update check against GitHub Releases (modelled on
 * AG-Guard): no token embedded, check on app open only, in-app
 * banner only. Download is verified by mandatory SHA-256 (from
 * the release's .sha256 asset) AND signing-certificate match
 * with the installed app before any install prompt. Pure logic
 * here is unit-tested with fixtures; network/install live in
 * the UI layer. While the repo is private the check fails
 * quietly (404) with no user-facing error.
 */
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
    // Each asset object carries name + browser_download_url.
    val assetPattern = Regex(
        """"name"\s*:\s*"([^"]+)"[^{}]*?"browser_download_url"\s*:\s*"([^"]+)"""",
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
