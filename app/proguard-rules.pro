# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# If your project uses WebView with JS, uncomment the following
# and specify the fully qualified class name to the JavaScript interface
# class:
#-keepclassmembers class fqcn.of.javascript.interface.for.webview {
#   public *;
#}

# Uncomment this to preserve the line number information for
# debugging stack traces.
#-keepattributes SourceFile,LineNumberTable

# If you keep the line number information, uncomment this to
# hide the original source file name.
#-renamesourcefileattribute SourceFile
# ---------------------------------------------------------------------------
# Vitalio rules
# ---------------------------------------------------------------------------

# Readable crash stack traces in Crashlytics (upload mapping.txt is automatic).
-keepattributes SourceFile,LineNumberTable,Signature,InnerClasses,EnclosingMethod,*Annotation*
-renamesourcefileattribute SourceFile

# Gson models are spread across many packages (model/, domain/model/, reminder/,
# viewmodel/, ring/ ...) and are parsed by reflection, so field names must survive.
# Keep all app classes for now; narrow this to the model classes once they are
# consolidated, to also get obfuscation of app code.
-keep class com.critetiontech.ctvitalio.** { *; }
-keep class com.example.vitalio_cis.** { *; }
-keep class com.critetiontech.myapplication.** { *; }
# OMRON Connectivity Library (uses reflection/JNI internally)
-keep class com.omronhealthcare.** { *; }
-keep class jp.co.omron.** { *; }
-dontwarn com.omronhealthcare.**
-dontwarn jp.co.omron.**

# Gson generic type capture (TypeToken<List<...>>)
-keep class com.google.gson.reflect.TypeToken { *; }
-keep class * extends com.google.gson.reflect.TypeToken
-keepclassmembers,allowobfuscation class * {
    @com.google.gson.annotations.SerializedName <fields>;
}

# Strip debug/verbose/info logs and println from release builds so no
# patient data (API bodies, tokens) ends up in logcat.
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
}
-assumenosideeffects class kotlin.io.ConsoleKt {
    public static void println(...);
}

# utils/AppGson.kt reads Kotlin nullability from @kotlin.Metadata at runtime; keep the annotation
# (and the metadata library's own classes) so release builds still fill null non-null Strings.
-keep class kotlin.Metadata { *; }
-keep class kotlin.metadata.** { *; }
-dontwarn kotlin.metadata.**

# SignalR (care-team chat): its hub protocol builds and reads messages with Gson reflection, and it
# logs through slf4j with no binding on Android.
-keep class com.microsoft.signalr.** { *; }
-dontwarn com.microsoft.signalr.**
-dontwarn org.slf4j.**
