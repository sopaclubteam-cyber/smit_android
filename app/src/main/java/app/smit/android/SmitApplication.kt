package app.smit.android

import android.app.Application
import android.util.Log
import com.kakao.sdk.common.KakaoSdk
import dagger.hilt.android.HiltAndroidApp
import io.sentry.SentryEvent
import io.sentry.SentryOptions
import io.sentry.android.core.SentryAndroid

@HiltAndroidApp
class SmitApplication : Application() {

    override fun onCreate() {
        super.onCreate()

        // Sentry — DSN placeholder/empty 면 init 자체를 skip.
        runCatching {
            val dsn = BuildConfig.SENTRY_DSN
            if (dsn.isNotBlank() && !dsn.contains("placeholder", ignoreCase = true)) {
                SentryAndroid.init(this) { options: SentryOptions ->
                    options.dsn = dsn
                    options.environment = if (BuildConfig.DEBUG) "debug" else "release"
                    options.release =
                        "${BuildConfig.APPLICATION_ID}@${BuildConfig.VERSION_NAME}+${BuildConfig.VERSION_CODE}"
                    options.tracesSampleRate = 0.0
                    options.isSendDefaultPii = false
                    options.beforeSend = SentryOptions.BeforeSendCallback { event: SentryEvent, _ ->
                        event.request?.let { req ->
                            req.headers?.let { headers ->
                                listOf("Authorization", "authorization", "Cookie", "cookie").forEach { k ->
                                    if (headers.containsKey(k)) headers[k] = "***"
                                }
                            }
                            req.url = req.url?.replace(Regex("apikey=[^&]+"), "apikey=***")
                        }
                        event
                    }
                }
            }
        }

        // Kakao SDK — placeholder 일 때도 init 만 호출. graceful fail.
        runCatching {
            KakaoSdk.init(this, BuildConfig.KAKAO_NATIVE_APP_KEY)
        }

        Log.i("SmitApplication", "onCreate — version=${BuildConfig.VERSION_NAME}")
    }
}
