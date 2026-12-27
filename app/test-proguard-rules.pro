# Compile-time annotations referenced by AndroidX test libraries.
-dontwarn com.google.errorprone.annotations.**
-dontwarn javax.lang.model.**
-keep class androidx.tracing.** { *; }
-keep class kotlin.** { *; }
-keep class kotlinx.** { *; }
