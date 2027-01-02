# Kotlinx Serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.expressiveaether.app.**$$serializer { *; }
-keepclassmembers class com.expressiveaether.app.** {
    *** Companion;
}
-keepclasseswithmembers class com.expressiveaether.app.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Room (R8 fullMode strips no-arg constructors unless explicitly kept)
-keep class * extends androidx.room.RoomDatabase {
    <init>();
}
-keep class * extends androidx.room.RoomDatabase$Callback { *; }
-dontwarn androidx.room.paging.**

# WorkManager & App Startup (instantiated via reflection)
-keep class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
-keep class * extends androidx.work.InputMerger {
    public <init>();
}
-keep class * implements androidx.startup.Initializer {
    <init>();
}

# ViewModel reflection instantiation
-keep class * extends androidx.lifecycle.ViewModel {
    <init>(...);
}
-keep class * extends androidx.lifecycle.AndroidViewModel {
    <init>(...);
}

# OkHttp
-dontwarn okhttp3.**
-dontwarn okio.**
-keepnames class okhttp3.internal.publicsuffix.PublicSuffixDatabase

# Google Maps / Play Services
-keep class com.google.android.gms.maps.** { *; }

# ML Kit GenAI Prompt API (Android AICore / Gemini Nano) — R8 Full Mode compatibility
# firebase-components:16.1.0 only specifies `-keep class * implements ComponentRegistrar` without `<init>()`,
# causing R8 Full Mode to strip CommonComponentRegistrar.<init>() and break MlKitInitProvider at runtime.
-keep class * implements com.google.firebase.components.ComponentRegistrar {
    <init>();
    public java.util.List getComponents();
}
-keep class * implements com.google.android.datatransport.runtime.backends.BackendFactory {
    <init>();
}
-keep class com.google.mlkit.common.internal.MlKitInitProvider { *; }
-keep class com.google.mlkit.common.internal.MlKitComponentDiscoveryService { *; }
-keep class com.google.mlkit.common.sdkinternal.SharedPrefManager { *; }
-keepclassmembers class * implements android.os.Parcelable {
    public static final ** CREATOR;
}
-keepclassmembers class * extends com.google.android.gms.internal.mlkit_genai_prompt.zzbaa {
    <fields>;
}

# Keep enum names used with valueOf() / .name for SharedPreferences persistence and Intent extras
-keep enum com.expressiveaether.app.ui.components.BentoCardType { *; }
-keep enum com.expressiveaether.app.data.TemperatureUnit { *; }
-keep enum com.expressiveaether.app.data.WindSpeedUnit { *; }
-keep enum com.expressiveaether.app.data.AlertSource { *; }
-keep enum com.expressiveaether.app.data.RainStatus { *; }

# Keep AndroidX NotificationCompat promoted notification reflection targets
-keepclassmembers class androidx.core.app.NotificationCompat$Builder {
    public androidx.core.app.NotificationCompat$Builder setShortCriticalText(java.lang.CharSequence);
    public androidx.core.app.NotificationCompat$Builder setShortCriticalText(java.lang.String);
    public androidx.core.app.NotificationCompat$Builder setRequestPromotedOngoing(boolean);
}

# Shizuku API / Provider / AIDL / UserService — prevent R8 Full Mode from stripping AIDL stubs & binder callbacks
-keep class rikka.shizuku.** { *; }
-keep class moe.shizuku.** { *; }
-keep class com.expressiveaether.app.ui.rear.ShizukuRearUserService { *; }
-keep class com.expressiveaether.app.ui.rear.IShizukuRearService { *; }
-keep class com.expressiveaether.app.ui.rear.IShizukuRearService$** { *; }
-dontwarn rikka.shizuku.**
-dontwarn moe.shizuku.**

# Strip verbose/debug/info logs in release builds to avoid leaking runtime diagnostics or location metadata
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
}

# Masud UI (consumer rules)
-keepnames class androidx.compose.foundation.gestures.ScrollableContainerNode
-keepclassmembers class androidx.compose.foundation.gestures.ScrollableContainerNode {
    public static ** TraverseKey;
}
-keep,allowobfuscation,allowshrinking class androidx.compose.foundation.gestures.ScrollableContainerNode$TraverseKey
-keep,allowobfuscation,allowshrinking class * implements androidx.compose.ui.node.TraversableNode
-dontwarn com.apprichtap.haptic.**
-keep class com.apprichtap.haptic.** { *; }
-dontwarn miui.view.**
-dontwarn miui.util.**
