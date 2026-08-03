# Android Studio Projects Builder ProGuard rules.
# Keep public Compose / Retrofit / Kotlinx Serialization symbols.

-keepattributes Signature
-keepattributes *Annotation*
-keepattributes Exceptions
-keepattributes StackTrace

# Retrofit
-keep,allowobfuscation,allowshrinking interface retrofit2.Call
-keep,allowobfuscation,allowshrinking class retrofit2.Response
-keepclasseswithmembers interface * {
    @retrofit2.http.* <methods>;
}

# Kotlinx Serialization
-keepclassmembers class kotlinx.** {
    *;
}
-keepclasseswithmembers class * {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.genspark.androidbuilder.**$$serializer { *; }
-keepclassmembers class * {
    @kotlinx.serialization.Serializable *;
}

# OkHttp / Okio (most rules ship inside the jars, but be defensive)
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.conscrypt.**

# Hilt
-keep class dagger.hilt.** { *; }
-keep class * extends dagger.hilt.android.lifecycle.HiltViewModel
-keep,allowobfuscation,allowshrinking @dagger.hilt.android.HiltAndroidApp class *
-keep,allowobfuscation,allowshrinking @dagger.hilt.android.AndroidEntryPoint class *

# AppAuth
-keep class net.openid.appauth.** { *; }
