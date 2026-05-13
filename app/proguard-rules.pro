# SMIT Android ProGuard / R8 규칙

# Supabase / kotlinx.serialization
-keep class app.smit.android.** { *; }
-keepattributes *Annotation*
-keepattributes Signature
-keep class kotlinx.serialization.** { *; }
-keepclassmembers class ** {
    @kotlinx.serialization.Serializable *;
}

# Kakao SDK
-keep class com.kakao.sdk.** { *; }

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
