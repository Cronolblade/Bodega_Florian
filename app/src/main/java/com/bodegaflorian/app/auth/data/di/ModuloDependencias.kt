package com.bodegaflorian.app.auth.data.di

import android.content.Context
import androidx.room.Room
import com.bodegaflorian.app.BuildConfig
import com.bodegaflorian.app.core.data.local.BaseDeDatosApp
import com.bodegaflorian.app.auth.data.local.UsuarioDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.annotations.SupabaseInternal
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.realtime.Realtime
import io.github.jan.supabase.serializer.KotlinXSerializer
import io.github.jan.supabase.storage.Storage
import io.ktor.client.plugins.HttpTimeout
import kotlinx.serialization.json.Json
import javax.inject.Singleton
import kotlin.time.Duration.Companion.seconds

@Module
@InstallIn(SingletonComponent::class)
object ModuloDependencias {

    @OptIn(SupabaseInternal::class)
    @Provides
    @Singleton
    fun proveerSupabase(): SupabaseClient{
        return createSupabaseClient(
            supabaseUrl = BuildConfig.SUPABASE_URL,
            supabaseKey = BuildConfig.SUPABASE_KEY
        ) {
            defaultSerializer = KotlinXSerializer(Json{
                ignoreUnknownKeys = true
                encodeDefaults = true
                isLenient = true
            })
            install(Auth)
            install(Postgrest)
            install(Storage)
            install(Realtime){
                heartbeatInterval = 20.seconds
                reconnectDelay = 1.seconds
            }

            httpConfig {
                install(HttpTimeout){
                    requestTimeoutMillis = 60000
                    connectTimeoutMillis = 60000
                    socketTimeoutMillis = 60000
                }
            }
        }
    }

    @Provides
    @Singleton
    fun proveerBaseDeDatos(@ApplicationContext context: Context): BaseDeDatosApp{
        return Room.databaseBuilder(
            context,
            BaseDeDatosApp::class.java,
            "BodegaFlorianDB"
        )
        .fallbackToDestructiveMigration(true)
        .build()
    }

    @Provides
    fun proveerUsuarioDao(db: BaseDeDatosApp): UsuarioDao{
        return db.usuarioDao()
    }
}