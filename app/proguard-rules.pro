# Add project specific ProGuard rules here.
-keepattributes *Annotation*
-dontwarn androidx.media3.**
-keep class com.google.mlkit.vision.face.** { *; }
-dontwarn com.google.mlkit.**
