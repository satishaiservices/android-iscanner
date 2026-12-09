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

# Google ML Kit Text Recognition (bundled offline)
-keep class com.google.mlkit.** { *; }
-dontwarn com.google.mlkit.**
-keep class com.google.android.gms.internal.mlkit_vision_text.** { *; }
-dontwarn com.google.android.gms.internal.mlkit_vision_text.**

# PdfBox-Android & BouncyCastle (AES-128/256 PDF encryption)
-keep class com.tom_roush.pdfbox.** { *; }
-dontwarn com.tom_roush.pdfbox.**
-keep class org.bouncycastle.** { *; }
-dontwarn org.bouncycastle.**
-keep class org.spongycastle.** { *; }
-dontwarn org.spongycastle.**
-dontwarn com.gemalto.**
-dontwarn java.awt.**
-dontwarn javax.imageio.**
-dontnote sun.java2d.cmm.kcms.KcmsServiceProvider

# Remove debug logging in release builds
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
    public static int i(...);
}
