# Android component classes referenced from the manifest are kept automatically by AGP.
# Keep useful stack traces and Kotlin metadata in release builds.
-keepattributes SourceFile,LineNumberTable
-keepattributes *Annotation*
-keepattributes Signature
-keepattributes EnclosingMethod
-keepattributes InnerClasses

# Settings enums are read with enumValueOf when restoring preferences.
-keep class com.poojamic.app.data.AudioRouteMode { *; }
-keep class com.poojamic.app.data.ThemePreference { *; }
-keep class com.poojamic.app.data.PoojaPreset { *; }
