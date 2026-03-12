package com.bodegaflorian.app.inventario.data.local

import androidx.room.Dao
import androidx.room.Query
import com.bodegaflorian.app.inventario.data.modelo.CategoriaDto
import kotlinx.coroutines.flow.Flow

@Dao
interface CategoriaDao {
    @Query("SELECT DISTINCT categoria AS nombre FROM productos WHERE eliminado = 0 ORDER BY categoria ASC")
    fun obtenerCategorias(): Flow<List<CategoriaDto>>
}