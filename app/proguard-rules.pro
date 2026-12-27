# AndroidX test annotations referenced but not packaged (emulator gate).
-dontwarn com.google.errorprone.annotations.**
# JavaScript bridge for the local DWG converter WebView.
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}
-keep class androidx.tracing.** { *; }
-keep class kotlin.** { *; }
-keep class kotlinx.** { *; }
-keep class io.github.ahmedgamalfawzyabdelaziz.sitedrawinggps.** { *; }
