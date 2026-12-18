# Keep Room entities
-keep class com.code2video.studio.data.** { *; }

# Keep Gson models
-keepattributes Signature
-keepattributes *Annotation*
-keep class com.google.gson.** { *; }
