package app.smit.android.service

import android.content.Context
import android.net.Uri
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.storage.storage
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Duration.Companion.seconds

/**
 * 프로필 사진 업로드 — Storage `profile` 버킷.
 * 룩팅/AFTER 패턴 mirror. 성공 시 signed URL 반환.
 */
@Singleton
class PhotoUploadService @Inject constructor(
    @ApplicationContext private val context: Context,
    private val supabase: SupabaseClient,
) {
    suspend fun uploadProfilePhoto(uri: Uri): Result<String> = runCatching {
        val uid = supabase.auth.currentUserOrNull()?.id
            ?: error("로그인이 필요해요")
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: error("사진을 읽을 수 없어요")
        val path = "$uid/profile.jpg"
        supabase.storage.from("profile").upload(path = path, data = bytes) { upsert = true }
        supabase.storage.from("profile").createSignedUrl(path, 3600.seconds)
    }
}
