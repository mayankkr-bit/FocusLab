-keepattributes *Annotation*
-keepattributes Signature
-keepattributes InnerClasses
-keepattributes EnclosingMethod

-keepclassmembers class * {
    @kotlinx.serialization.SerialName <fields>;
}
-keep,allowobfuscation,allowshrinking interface kotlinx.serialization.KSerializer
-keep class com.mayank.focuslab.data.** { *; }
-keep class com.google.android.gms.ads.** { *; }
-dontwarn com.google.errorprone.annotations.**
