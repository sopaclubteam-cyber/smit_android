import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.hilt)
    alias(libs.plugins.ksp)
    id("com.google.gms.google-services") apply false
}

// ── local.properties 에서 비밀키 로드 ────────────────────────────────────
val localProps = Properties().apply {
    val f = rootProject.file("local.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}
fun secret(key: String, default: String = ""): String =
    (localProps.getProperty(key) ?: System.getenv(key) ?: default).ifBlank { default }

val googleServicesJson = file("google-services.json")
if (googleServicesJson.exists()) {
    apply(plugin = "com.google.gms.google-services")
}

android {
    namespace = "app.smit.android"
    compileSdk = 36

    defaultConfig {
        applicationId = "app.smit.android"
        minSdk = 24
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        buildConfigField("String", "SUPABASE_URL", "\"${secret("SUPABASE_URL", "https://YOUR_PROJECT.supabase.co")}\"")
        buildConfigField("String", "SUPABASE_ANON_KEY", "\"${secret("SUPABASE_ANON_KEY", "PLACEHOLDER_ANON_KEY")}\"")
        buildConfigField("String", "GOOGLE_WEB_CLIENT_ID", "\"${secret("GOOGLE_WEB_CLIENT_ID", "PLACEHOLDER.apps.googleusercontent.com")}\"")
        buildConfigField("String", "KAKAO_NATIVE_APP_KEY", "\"${secret("KAKAO_NATIVE_APP_KEY", "PLACEHOLDER")}\"")
        buildConfigField("String", "PURCHASE_VERIFY_FUNCTION", "\"${secret("PURCHASE_VERIFY_FUNCTION", "purchase-verify")}\"")
        buildConfigField("String", "SENTRY_DSN", "\"${secret("SENTRY_DSN", "")}\"")

        manifestPlaceholders["kakaoNativeAppKey"] = secret("KAKAO_NATIVE_APP_KEY", "PLACEHOLDER")
    }

    signingConfigs {
        create("release") {
            val ciKeystorePath = System.getenv("ANDROID_KEYSTORE_PATH")
            val ksPath = ciKeystorePath ?: secret("KEYSTORE_PATH", "")
            if (ksPath.isNotBlank() && file(ksPath).exists()) {
                storeFile = file(ksPath)
                storePassword = ciKeystorePath?.let { System.getenv("ANDROID_KEYSTORE_PASSWORD") }
                    ?: secret("KEYSTORE_PASSWORD", "")
                keyAlias = ciKeystorePath?.let { System.getenv("ANDROID_KEY_ALIAS") }
                    ?: secret("KEY_ALIAS", "smit-upload")
                keyPassword = ciKeystorePath?.let { System.getenv("ANDROID_KEY_PASSWORD") }
                    ?: secret("KEY_PASSWORD", "")
            }
        }
    }

    buildTypes {
        debug {
            isDebuggable = true
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            val ksPath = System.getenv("ANDROID_KEYSTORE_PATH") ?: secret("KEYSTORE_PATH", "")
            if (ksPath.isNotBlank() && file(ksPath).exists()) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += setOf(
                "META-INF/INDEX.LIST",
                "META-INF/io.netty.versions.properties",
                "META-INF/DEPENDENCIES"
            )
        }
    }
}

dependencies {
    // Core Android
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.activity.compose)

    // Jetpack Compose (BOM pins all compose versions)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.extended)
    implementation(libs.androidx.foundation)
    implementation(libs.material.android)

    // Navigation
    implementation(libs.androidx.navigation.compose)

    // Hilt DI
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.hilt.navigation.compose)

    // Coroutines + Serialization
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinxCoroutinesPlayServices)
    implementation(libs.kotlinx.serialization.json)

    // Supabase (BOM)
    implementation(platform(libs.supabase.bom))
    implementation(libs.supabase.postgrest)
    implementation(libs.supabase.auth)
    implementation(libs.supabase.realtime)
    implementation(libs.supabase.storage)
    implementation(libs.supabase.functions)
    implementation(libs.ktor.client.android)
    implementation(libs.ktor.client.core)

    // Google Sign-In via Credential Manager
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play.services.auth)
    implementation(libs.googleid)

    // Kakao Login
    implementation(libs.kakao.user)

    // CustomTabs — Apple OAuth hosted page (Supabase) open in CustomTabs
    implementation(libs.androidx.browser)

    // Play Billing 7
    implementation(libs.billing.ktx)

    // Firebase FCM
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.messaging)

    // DataStore preferences
    implementation(libs.androidxDatastorePreferences)

    // Image loading
    implementation(libs.coil.compose)

    // Sentry — 에러 캡처 only. DSN placeholder 면 init skip.
    implementation(libs.sentry.android)

    // Debug tools
    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)

    // Unit tests
    testImplementation(libs.junit)

    // Instrumented tests
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.ui.test.junit4)
}
