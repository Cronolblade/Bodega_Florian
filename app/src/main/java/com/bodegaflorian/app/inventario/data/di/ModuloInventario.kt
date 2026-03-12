package com.bodegaflorian.app.inventario.data.di

import com.bodegaflorian.app.core.data.local.BaseDeDatosApp
import com.bodegaflorian.app.inventario.data.local.CategoriaDao
import com.bodegaflorian.app.inventario.data.local.LoteDao
import com.bodegaflorian.app.inventario.data.local.ProductoDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
object ModuloInventario {

    @Provides
    fun proveerProductoDao(db: BaseDeDatosApp): ProductoDao{
        return db.productoDao()
    }

    @Provides
    fun proveerCategoriaDao(db: BaseDeDatosApp): CategoriaDao{
        return db.categoriaDao()
    }

    @Provides
    fun proveerLoteDao(db: BaseDeDatosApp): LoteDao {
        return db.loteDao()
    }
}