# Keep Kotlinx Serialization classes & serializers
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.SerializationKt
-keep,includedescriptorclasses class com.attendance.app.data.model.**$$serializer { *; }
-keepclassmembers class com.attendance.app.data.model.** {
    *** Companion;
}
-keepclasseswithmembers class com.attendance.app.data.model.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Keep UpdateManifest serializer
-keep,includedescriptorclasses class com.attendance.app.update.**$$serializer { *; }
-keepclassmembers class com.attendance.app.update.** {
    *** Companion;
}
-keepclasseswithmembers class com.attendance.app.update.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Keep Navigation3 @Serializable keys
-keep,includedescriptorclasses class com.attendance.app.**$$serializer { *; }

# Keep Retrofit service interfaces
-keepattributes Signature, Exceptions
-keep interface com.attendance.app.data.api.AttendanceApi { *; }

# Compile-time ErrorProne annotations referenced by Tink (androidx.security:security-crypto)
-dontwarn com.google.errorprone.annotations.CanIgnoreReturnValue
-dontwarn com.google.errorprone.annotations.CheckReturnValue
-dontwarn com.google.errorprone.annotations.Immutable
-dontwarn com.google.errorprone.annotations.RestrictedApi
