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

/**
 * Load state with fallback (v0.5.2 audit): a corrupt draft
 * must not block the last saved state. Candidates are tried
 * draft-first (when [preferDraft]) then saved; [parse] throws
 * on corrupt content and the next candidate is tried.
 * Returns the parsed value and whether it came from the
 * draft, or null when nothing readable exists.
 */
fun <T> loadStateWithFallback(
    saved: File,
    draft: File,
    preferDraft: Boolean = true,
    parse: (String) -> T,
): Pair<T, Boolean>? {
    val candidates = if (preferDraft) {
        listOf(draft to true, saved to false)
    } else {
        listOf(saved to false)
    }
    for ((file, fromDraft) in candidates) {
        if (!file.exists()) continue
        try {
            return parse(file.readText()) to fromDraft
        } catch (_: Exception) {
            // Corrupt candidate: fall through to the next one
            // instead of blocking the saved state.
        }
    }
    return null
}

/**
 * Success wording for an autosaved action, or null when the
 * autosave failed — the «اتحفظت تلقائيًا» claim must never
 * be the last thing shown after a failed write (v0.5.2).
 */
fun autosavedMessage(action: String, autosaveOk: Boolean): String? =
    if (autosaveOk) "$action؛ اتحفظت تلقائيًا كمسودة" else null
