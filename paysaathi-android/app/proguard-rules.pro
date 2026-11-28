# PaySathi Release ProGuard / R8 Rules
-keepattributes Signature,InnerClasses,EnclosingMethod,SourceFile,LineNumberTable
-keepattributes *Annotation*

# Preserve PaySathi domain models and Room entities/DAOs
-keep class com.paysaathi.app.domain.model.** { *; }
-keep class com.paysaathi.app.domain.safety.** { *; }
-keep class com.paysaathi.app.domain.upi.** { *; }
-keep class com.paysaathi.app.domain.insights.** { *; }
-keep class com.paysaathi.app.data.local.**Entity { *; }
-keepclassmembers class * extends androidx.room.RoomDatabase {
    public ** *Dao();
}

# Preserve BuildConfig version fields
-keep class com.paysaathi.app.BuildConfig { *; }

# AndroidX DataStore Preferences & Kotlin Coroutines
-keep class androidx.datastore.preferences.** { *; }
-keepclassmembers class kotlinx.coroutines.android.AndroidDispatcherFactory { *; }
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-dontwarn kotlinx.coroutines.**

# CameraX & ML Kit Barcode Scanning
-keep class androidx.camera.** { *; }
-keep class com.google.mlkit.vision.barcode.** { *; }
-dontwarn com.google.mlkit.**
-dontwarn com.google.android.gms.**
-dontwarn com.google.android.datatransport.**
-dontwarn retrofit2.**
-dontwarn okhttp3.**
