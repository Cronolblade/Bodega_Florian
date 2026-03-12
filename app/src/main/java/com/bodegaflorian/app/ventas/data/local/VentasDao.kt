package com.bodegaflorian.app.ventas.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.bodegaflorian.app.ventas.data.local.entidad.DetalleVentaLocal
import com.bodegaflorian.app.ventas.data.local.entidad.VentaLocal
import kotlinx.coroutines.flow.Flow

@Dao
interface VentasDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarVenta(venta: VentaLocal)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarDetalles(detalles: List<DetalleVentaLocal>)

    @Transaction
    suspend fun registrarTransaccionVenta(venta: VentaLocal, detalles: List<DetalleVentaLocal>){
        insertarVenta(venta)
        insertarDetalles(detalles)
    }

    @Query("UPDATE ventas SET sincronizado = 1 WHERE id = :ventaId")
    suspend fun marcarVentaComoSincronizada(ventaId: String)

    @Query("SELECT * FROM ventas ORDER BY fecha DESC")
    fun obtenerHistorialVentas(): Flow<List<VentaLocal>>

    @Query("SELECT * FROM detalle_ventas WHERE ventaId = :ventaId")
    suspend fun obtenerDetallesDeVenta(ventaId: String): List<DetalleVentaLocal>

    @Query("SELECT COUNT(*) FROM ventas WHERE id = :id")
    suspend fun existeVenta(id: String): Int

    // Queries para sincronización offline
    @Query("SELECT * FROM ventas WHERE sincronizado = 0 ORDER BY fecha ASC")
    suspend fun obtenerVentasNoSincronizadas(): List<VentaLocal>

    @Query("SELECT COUNT(*) FROM ventas WHERE sincronizado = 0")
    suspend fun contarVentasPendientes(): Int

    @Query("SELECT * FROM ventas WHERE fecha BETWEEN :inicio AND :fin ORDER BY fecha ASC")
    suspend fun obtenerVentasPorRango(inicio: Long, fin: Long): List<VentaLocal>

    @Query("SELECT * FROM ventas WHERE fecha BETWEEN :inicio AND :fin ORDER BY fecha ASC")
    fun observarVentasPorRango(inicio: Long, fin: Long): Flow<List<VentaLocal>>

    @Query("""
        SELECT d.nombreProducto, SUM(d.cantidad) as totalCantidad 
        FROM detalle_ventas d
        INNER JOIN ventas v ON d.ventaId = v.id
        WHERE v.fecha BETWEEN :inicio AND :fin
        GROUP BY d.productoId, d.nombreProducto
        ORDER BY totalCantidad DESC
        LIMIT 5
    """)
    suspend fun obtenerTopProductos(inicio: Long, fin: Long): List<TopProductoDto>

    @Query("""
        SELECT d.nombreProducto, SUM(d.cantidad) as totalCantidad 
        FROM detalle_ventas d
        INNER JOIN ventas v ON d.ventaId = v.id
        WHERE v.fecha BETWEEN :inicio AND :fin
        GROUP BY d.productoId, d.nombreProducto
        ORDER BY totalCantidad DESC
        LIMIT 5
    """)
    fun observarTopProductos(inicio: Long, fin: Long): Flow<List<TopProductoDto>>

    // Query para calcular ganancia desde los detalles (más confiable que el campo gananciaTotal)
    @Query("""
        SELECT COALESCE(SUM(d.subtotal - (d.precioCompra * d.cantidad)), 0.0) as ganancia
        FROM detalle_ventas d
        INNER JOIN ventas v ON d.ventaId = v.id
        WHERE v.fecha BETWEEN :inicio AND :fin
    """)
    fun observarGananciaEnRango(inicio: Long, fin: Long): Flow<Double>
}

data class TopProductoDto(
    val nombreProducto: String,
    val totalCantidad: Double
)