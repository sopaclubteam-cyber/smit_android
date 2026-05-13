package app.smit.android.data

import app.smit.android.BuildConfig
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.functions.Functions
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.realtime.Realtime
import io.github.jan.supabase.storage.Storage

/**
 * Supabase 단일 클라이언트 — SMIT 의 모든 backend 호출 진입점.
 *
 * Deep link callback: smit://auth/...  (Apple OAuth)
 */
object SupabaseClientProvider {

    val client: SupabaseClient by lazy {
        createSupabaseClient(
            supabaseUrl = BuildConfig.SUPABASE_URL,
            supabaseKey = BuildConfig.SUPABASE_ANON_KEY,
        ) {
            install(Auth) {
                scheme = "smit"
                host = "auth"
            }
            install(Postgrest)
            install(Realtime)
            install(Storage)
            install(Functions)
        }
    }

    /** placeholder 여부 — mock 모드 분기용. */
    val isConfigured: Boolean
        get() = !BuildConfig.SUPABASE_URL.contains("YOUR_PROJECT") &&
            !BuildConfig.SUPABASE_ANON_KEY.contains("PLACEHOLDER")
}
