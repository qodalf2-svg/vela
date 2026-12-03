# Velamare ProGuard / R8 Rules
-keepattributes Signature,InnerClasses,EnclosingMethod

# Kotlinx Serialization
-keepattributes *Annotation*
-dontwarn kotlinx.serialization.**
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.velamare.music.**$$serializer { *; }
-keepclassmembers class com.velamare.music.** {
    *** Companion;
}
-keepclasseswithmembers class com.velamare.music.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Strip debug logs in release
-assumenosideeffects class android.util.Log {
    public static int d(...);
    public static int v(...);
}
