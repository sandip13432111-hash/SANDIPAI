# ZENO STORE release hardening & keep rules
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
-renamesourcefileattribute SourceFile

# Preserve Firestore data models annotated with @Keep
-keep @androidx.annotation.Keep class * { *; }
-keep class com.example.data.** { *; }

# Keep Firebase Auth & Credential Manager entry points
-keep class com.google.firebase.** { *; }
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }

# Strip verbose/debug/info logs in release builds so internal details aren't leaked
-assumenosideeffects class android.util.Log {
    public static int d(...);
    public static int v(...);
    public static int i(...);
}
