package io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps

import android.content.Context
import java.io.File

/**
 * Shared DWG conversion files, in a dedicated subdirectory of cacheDir.
 *
 * WebViewAssetLoader.InternalStoragePathHandler refuses to expose the
 * whole cache (or data) directory and throws IllegalArgumentException
 * ("Exposing the entire cache directory is not permitted") — that is
 * exactly what broke v0.1.2 on a real device: the engine died in
 * onCreate before any conversion, for every DWG, instantly. A named
 * subdirectory inside cacheDir is allowed.
 */
object DwgIo {
    fun dir(context: Context): File =
        File(context.cacheDir, "dwg-io").apply { mkdirs() }

    fun input(context: Context): File = File(dir(context), "input.dwg")

    fun output(context: Context): File = File(dir(context), "output.dxf")
}
