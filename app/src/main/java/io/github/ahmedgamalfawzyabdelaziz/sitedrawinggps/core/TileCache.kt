package io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.core

/**
 * Disk-cache policy for satellite tiles the user has actually
 * viewed. Pure math, unit-tested.
 *
 * Why viewed tiles only, never a bulk area download: the imagery
 * provider's terms (Esri) forbid systematically harvesting
 * basemap tiles and taking basemap data offline outside Esri
 * Content Packages. A bounded, expiring cache of tiles already
 * displayed is the transient-caching behaviour every map client
 * does; pre-downloading a whole drawing area is exactly the
 * harvesting the terms prohibit, so the app does not offer it.
 */
object TileCachePolicy {
    /** Hard cap for the on-device tile cache. */
    const val MAX_BYTES: Long = 200L * 1024 * 1024

    /** Tiles older than this are treated as stale and refetched. */
    const val MAX_AGE_MS: Long = 30L * 24 * 60 * 60 * 1000

    data class Entry(val key: String, val bytes: Long, val lastUsedMs: Long)

    fun isFresh(lastUsedMs: Long, nowMs: Long): Boolean =
        nowMs - lastUsedMs in 0..MAX_AGE_MS

    /**
     * Keys to evict (least-recently-used first) so the remaining
     * total fits [maxBytes]. The just-written entry is newest, so
     * it is evicted last.
     */
    fun evictions(entries: List<Entry>, maxBytes: Long = MAX_BYTES): List<String> {
        var total = entries.sumOf { it.bytes }
        if (total <= maxBytes) return emptyList()
        val out = mutableListOf<String>()
        for (e in entries.sortedBy { it.lastUsedMs }) {
            if (total <= maxBytes) break
            out.add(e.key)
            total -= e.bytes
        }
        return out
    }
}
