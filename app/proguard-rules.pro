# Keep Kotlinx Serialization classes & serializers
-keepattributes *Annotation*, InnerClasses, Signature, Exceptions
-dontnote kotlinx.serialization.SerializationKt
-keep,includedescriptorclasses class com.attendance.app.data.model.** { *; }
-keep,includedescriptorclasses class com.attendance.app.update.** { *; }

# Keep Navigation3 @Serializable keys (both data classes and data objects)
-keep,includedescriptorclasses class * implements androidx.navigation3.runtime.NavKey { *; }
-keep,includedescriptorclasses class com.attendance.app.**$$serializer { *; }

# Keep Retrofit service interfaces and response types
-keep interface com.attendance.app.data.api.AttendanceApi { *; }
-keep class retrofit2.Response { *; }
-keep class okhttp3.ResponseBody { *; }

# Keep Glance widget ActionCallbacks & receivers for reflective instantiation under R8
-keep class * implements androidx.glance.appwidget.action.ActionCallback { <init>(); *; }
-keep class com.attendance.app.widget.** { *; }

# Keep WorkManager HiltWorker & Room WorkDatabase_Impl constructors
-keep class com.attendance.app.worker.** { *; }
-keep class * extends androidx.room.RoomDatabase { <init>(); }
-keep class androidx.work.impl.WorkDatabase_Impl { <init>(); }
-keep class androidx.work.impl.workers.** { *; }

# Keep EncryptedSharedPreferences & Tink crypto classes under R8 full mode
-keep class androidx.security.crypto.** { *; }
-keep class com.google.crypto.tink.proto.** { *; }

# Compile-time ErrorProne annotations referenced by Tink (androidx.security:security-crypto)
-dontwarn com.google.errorprone.annotations.CanIgnoreReturnValue
-dontwarn com.google.errorprone.annotations.CheckReturnValue
-dontwarn com.google.errorprone.annotations.Immutable
-dontwarn com.google.errorprone.annotations.RestrictedApi
