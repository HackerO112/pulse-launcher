# PULSE Launcher R8 Full-Mode Rules (3GB RAM / Unisoc T603 / Android 16)

# Optimization & smaller DEX bytecode for in-order Cortex-A55 cores
-repackageclasses 'o.p'
-allowaccessmodification

# Strip verbose debug logs in release
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
    public static int i(...);
}

# Room Database & DAO reflection safety
-keep class * extends androidx.room.RoomDatabase
-keepclassmembers class * extends androidx.room.RoomDatabase {
    <init>();
}
-keep @androidx.room.Entity class org.pulse.launcher.data.local.** { *; }
-keep @androidx.room.Dao interface org.pulse.launcher.data.local.** { *; }
-keep class org.pulse.launcher.data.local.** { *; }

# Keep AccessibilityService & Manifest-declared entrypoints
-keep public class org.pulse.launcher.PulseApplication
-keep public class org.pulse.launcher.ui.MainActivity
-keep public class org.pulse.launcher.service.PulseAccessibilityLockService

# Preserve enum values referenced via Enum.valueOf / values() in DataStore settings
-keepclassmembers enum org.pulse.launcher.data.model.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# DataStore & Protobuf Lite
-keepclassmembers class * extends androidx.datastore.preferences.protobuf.GeneratedMessageLite {
    <fields>;
}

# Coroutines & Kotlin
-dontwarn kotlinx.coroutines.**
-dontwarn androidx.compose.**
-dontwarn org.codehaus.mojo.animal_sniffer.IgnoreJRERequirement
