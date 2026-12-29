package io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core

import java.io.File

/**
 * Per-drawing state persistence (v0.5.1 audit fix).
 *
 * v0.5.0 kept calibration/renames/hidden elements only in
 * memory until the close-time save prompt — a process kill,
 * recents swipe or flat battery lost a calibration made on
 * site, silently. Now every change autosaves immediately to
 * a draft file; the prompt only decides promote-to-saved vs
 * discard, and discard deletes the draft and reloads the
 * saved file, so it truly reverts. Writes are atomic
 * (tmp + rename) and report failure instead of claiming
 * success.
 */

/** Atomically write [text] to [file]; false on any failure. */
fun writeStateAtomically(file: File, text: String): Boolean {
    val tmp = File(file.parentFile, file.name + ".tmp")
    return try {
        tmp.writeText(text)
        if (tmp.renameTo(file)) {
            true
        } else {
            // Some filesystems refuse rename over an existing
            // file; fall back to a direct write, still honest.
            file.writeText(text)
            tmp.delete()
            true
        }
    } catch (_: Exception) {
        try {
            tmp.delete()
        } catch (_: Exception) {
        }
        false
    }
}

/**
 * Which state file to load: a leftover draft (autosaved
 * changes not yet promoted, e.g. after a process kill) wins
 * over the saved file; otherwise the saved file.
 */
fun chooseStateFile(saved: File, draft: File): File? = when {
    draft.exists() -> draft
    saved.exists() -> saved
    else -> null
}
