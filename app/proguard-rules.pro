# Keep JNI bridges for sherpa-onnx and NeuTTS native runtimes
-keep class com.k2fsa.sherpa.onnx.** { *; }
-keepclassmembers class com.k2fsa.sherpa.onnx.** {
    native <methods>;
    <fields>;
    <init>(...);
}
-keep class com.example.tts.NeuTtsNativeBridge { *; }
-keepclassmembers class com.example.tts.NeuTtsNativeBridge {
    native <methods>;
}
-keep class com.example.asr.** { *; }
-keep class com.example.tts.** { *; }

# Keep Moshi models & generated adapters
-keepclassmembers class * {
    @com.squareup.moshi.Json <fields>;
}
-keep @com.squareup.moshi.JsonClass class * { *; }

# Keep Room entities
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class * { *; }

-dontwarn com.k2fsa.sherpa.onnx.**
