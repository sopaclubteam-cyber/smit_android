# SMIT Android ProGuard / R8 규칙

# Supabase / kotlinx.serialization
-keep class app.smit.android.** { *; }
-keepattributes *Annotation*
-keepattributes Signature
-keep class kotlinx.serialization.** { *; }
-keepclassmembers class ** {
    @kotlinx.serialization.Serializable *;
}

# =============================================================================
# CRITICAL — Kakao SDK 내부 Retrofit R8 Signature 스트립 크래시 차단
# 검증 출처: Factter v6 / Stchy v4 Play "손상된 기능 정책" 반려 → 동일 룰로 해소.
# =============================================================================
-keepattributes Signature, Exceptions, InnerClasses, EnclosingMethod, *Annotation*

# Kakao SDK 전 패키지
-keep class com.kakao.sdk.** { *; }
-keep interface com.kakao.sdk.** { *; }
-keepclassmembers class com.kakao.sdk.**$* { *; }
-dontwarn com.kakao.sdk.**

# Retrofit (Kakao 내부 사용)
-keep class retrofit2.** { *; }
-keep interface retrofit2.** { *; }
-keepclasseswithmembers class * { @retrofit2.http.* <methods>; }
-keepclassmembers,allowshrinking,allowobfuscation interface * {
    @retrofit2.http.* <methods>;
}
-keep,allowobfuscation,allowshrinking interface retrofit2.Call
-keep,allowobfuscation,allowshrinking class retrofit2.Response
-keep,allowobfuscation,allowshrinking class kotlin.coroutines.Continuation
-dontwarn retrofit2.**
-dontwarn org.codehaus.mojo.animal_sniffer.IgnoreJRERequirement

# OkHttp
-keep class okhttp3.** { *; }
-keep interface okhttp3.** { *; }
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.conscrypt.**

# Gson
-keep class com.google.gson.** { *; }
-keep class * extends com.google.gson.TypeAdapter
-keep class * implements com.google.gson.TypeAdapterFactory
-dontwarn com.google.gson.**

# Sentry
-dontwarn io.sentry.**
-keep class io.sentry.** { *; }

# Ktor
-dontwarn io.ktor.**

# Google Credential Manager / Identity
-keep class com.google.android.libraries.identity.googleid.** { *; }
-dontwarn com.google.android.libraries.identity.**

# Play Billing
-keep class com.android.billingclient.api.** { *; }

# Firebase
-keep class com.google.firebase.** { *; }
-dontwarn com.google.firebase.**

# Hilt
-keep class dagger.hilt.** { *; }
-keep class **_HiltModules { *; }

# Coil
-dontwarn coil.**
