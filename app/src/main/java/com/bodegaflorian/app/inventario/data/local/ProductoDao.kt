package com.bodegaflorian.app.inventario.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.bodegaflorian.app.inventario.data.local.entidad.ProductoLocal
import kotlinx.coroutines.flow.Flow

@Dao
interface ProductoDao {

    @Upsert
    suspend fun guardarProducto(producto: ProductoLocal)

    @Upsert
    suspend fun guardarListaProductos(productos: List<ProductoLocal>)

    @Query("SELECT * FROM productos")
    fun obtenerFlujoProductos(): Flow<List<ProductoLocal>>

    @Query("SELECT * FROM productos WHERE eliminado = 0")
    fun obtenerProductosFlow(): Flow<List<ProductoLocal>>

    @Query("SELECT * FROM productos WHERE eliminado = 1")
    fun obtenerProductosEliminadosFlow(): Flow<List<ProductoLocal>>

    @Query("SELECT * FROM productos WHERE sincronizado = 0")
    suspend fun obtenerProductosNoSincronizados(): List<ProductoLocal>

    @Query("UPDATE productos SET eliminado = 1, sincronizado = 0 WHERE id = :id")
    suspend fun marcarComoEliminado(id: String)

    @Query("SELECT * FROM productos WHERE id = :id")
    suspend fun obtenerProductoPorId(id: String): ProductoLocal?

    @Query("DELETE FROM productos WHERE id= :id")
    suspend fun eliminarProducto(id: String)

    @Query("UPDATE productos SET eliminado = 0, sincronizado = 0 WHERE id = :id")
    suspend fun restaurarProducto(id: String)

    @Query("UPDATE productos SET sincronizado = 1 WHERE id = :id")
    suspend fun marcarComoSincronizado(id: String)

    @Query("UPDATE productos SET fechaUltimaVenta = :fecha, stock = stock - :cantidad, sincronizado = 0 WHERE id = :productoId")
    suspend fun registrarVentaProducto(productoId: String, cantidad: Double, fecha: Long)
}