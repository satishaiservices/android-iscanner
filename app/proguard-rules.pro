# ProGuard / R8 rules for iScanner (in.satishyadav.iscanner)

# Keep kotlinx.serialization generated serializers and descriptors
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt

-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}

-keep,includedescriptorclasses class in.satishyadav.iscanner.**$$serializer { *; }
-keepclassmembers class in.satishyadav.iscanner.** {
    *** Companion;
}
-keepclasseswithmembers class in.satishyadav.iscanner.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Remove debug logging in release builds
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
    public static int i(...);
}
