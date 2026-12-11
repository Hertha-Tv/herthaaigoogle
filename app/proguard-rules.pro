# German4K keep rules for release shrinking (R8).
-keepattributes Signature,InnerClasses,EnclosingMethod,RuntimeVisibleAnnotations,RuntimeVisibleParameterAnnotations,AnnotationDefault

# libmpv JNI bridge is entered from native code and by class name.
-keep class dev.jdtech.mpv.** { *; }
-dontwarn dev.jdtech.mpv.**

# Room entities and kotlinx.serialization models are accessed reflectively.
-keep @androidx.room.Entity class * { *; }
-keep @kotlinx.serialization.Serializable class * { *; }
-keepclassmembers class * {
    @kotlinx.serialization.Serializable <fields>;
}
