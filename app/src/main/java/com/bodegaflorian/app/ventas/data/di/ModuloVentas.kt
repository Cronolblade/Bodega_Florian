package com.bodegaflorian.app.ventas.data.di

import com.bodegaflorian.app.core.data.local.BaseDeDatosApp
import com.bodegaflorian.app.ventas.data.local.VentasDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object ModuloVentas {

    @Provides
    @Singleton
    fun proveerVentasDao(db: BaseDeDatosApp): VentasDao{
        return db.ventaDao()
    }
}