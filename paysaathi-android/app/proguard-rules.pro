# PaySathi Release ProGuard / R8 Rules
-keepattributes Signature,InnerClasses,EnclosingMethod,SourceFile,LineNumberTable
-keepattributes *Annotation*

# Preserve PaySathi domain models, engines, and Room entities/DAOs
-keep class com.paysaathi.app.domain.model.** { *; }
-keep class com.paysaathi.app.domain.safety.** { *; }
-keep class com.paysaathi.app.domain.upi.** { *; }
-keep class com.paysaathi.app.domain.payment.** { *; }
-keep class com.paysaathi.app.domain.qr.** { *; }
-keep class com.paysaathi.app.domain.validation.** { *; }
-keep class com.paysaathi.app.domain.insights.** { *; }
-keep class com.paysaathi.app.domain.export.** { *; }
-keep class com.paysaathi.app.data.local.**Entity { *; }
-keepclassmembers class * extends androidx.room.RoomDatabase {
    public ** *Dao();
}

# Preserve BuildConfig version fields
-keep class com.paysaathi.app.BuildConfig { *; }

# AndroidX DataStore Preferences, Security Crypto, Biometric & Kotlin Coroutines
-keep class androidx.datastore.preferences.** { *; }
-keep class androidx.security.crypto.** { *; }
-keep class androidx.biometric.** { *; }
-keepclassmembers class kotlinx.coroutines.android.AndroidDispatcherFactory { *; }
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-dontwarn kotlinx.coroutines.**
-dontwarn com.google.crypto.tink.**

# CameraX & ML Kit Barcode Scanning / On-Device Text Recognition
-keep class androidx.camera.** { *; }
-keep class com.google.mlkit.vision.barcode.** { *; }
-keep class com.google.mlkit.vision.text.** { *; }
-dontwarn com.google.mlkit.**
-dontwarn com.google.android.gms.**
-dontwarn com.google.android.datatransport.**
-dontwarn retrofit2.**
-dontwarn okhttp3.**
