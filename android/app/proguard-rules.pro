# Plaud SDK
-keep class sdk.** { *; }
-keep class com.tinnotech.** { *; }

# Gson
-keepattributes Signature
-keepattributes *Annotation*
-keep class com.plaud.template.models.** { *; }
# RecordingStore reads generic collections through anonymous TypeTokens in R8 full mode.
-keep,allowobfuscation class * extends com.google.gson.reflect.TypeToken
