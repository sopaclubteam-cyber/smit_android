package app.smit.android.di

import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/**
 * Service-layer Hilt module placeholder.
 * EventLogger, PaymentService, SmitRealtimeService 등은 @Inject constructor 로 자동 등록.
 */
@Module
@InstallIn(SingletonComponent::class)
object ServiceModule
