package com.bodegaflorian.app.inventario.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.bodegaflorian.app.inventario.data.local.entidad.LoteLocal
import kotlinx.coroutines.flow.Flow

@Dao
interface LoteDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardarLote(lote: LoteLocal)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardarLotes(lotes: List<LoteLocal>)

    @Query("SELECT * FROM lotes WHERE id = :id")
    suspend fun obtenerLotePorId(id: String): LoteLocal?

    @Query("SELECT * FROM lotes WHERE productoId = :productoId AND eliminado = 0 ORDER BY fechaVencimiento ASC")
    fun obtenerLotesPorProductoFlow(productoId: String): Flow<List<LoteLocal>>

    @Query("SELECT * FROM lotes WHERE productoId = :productoId AND eliminado = 0")
    suspend fun obtenerLotesPorProducto(productoId: String): List<LoteLocal>

    @Query("SELECT * FROM lotes WHERE productoId = :productoId AND eliminado = 0 ORDER BY fechaVencimiento ASC")
    fun obtenerTodosLotesPorProductoFlow(productoId: String): Flow<List<LoteLocal>>

    @Query("SELECT * FROM lotes WHERE productoId = :productoId AND eliminado = 0 ORDER BY fechaVencimiento ASC")
    suspend fun obtenerTodosLotesPorProducto(productoId: String): List<LoteLocal>

    @Query("SELECT * FROM lotes WHERE productoId = :productoId AND eliminado = 1 ORDER BY fechaVencimiento ASC")
    suspend fun obtenerLotesEliminadosPorProducto(productoId: String): List<LoteLocal>

    @Query("SELECT * FROM lotes WHERE sincronizado = 0")
    suspend fun obtenerLotesNoSincronizados(): List<LoteLocal>

    @Query("DELETE FROM lotes WHERE id = :id")
    suspend fun eliminarLoteFisico(id: String)

    @Query("UPDATE lotes SET eliminado = 1, cantidad = 0, sincronizado = 0 WHERE id = :id")
    suspend fun marcarLoteComoEliminado(id: String)

    @Query("UPDATE lotes SET eliminado = 0, sincronizado = 0 WHERE id = :id")
    suspend fun restaurarLote(id: String)
}