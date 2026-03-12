package com.bodegaflorian.app.inventario.data.local.entidad

import androidx.room.Entity
import androidx.room.PrimaryKey

object TipoUnidad{
    const val UNIDAD = "UNIDAD"
    const val KILOGRAMO = "KILOGRAMO"
}

@Entity(tableName = "productos")
data class ProductoLocal (
    @PrimaryKey val id: String,
    val nombre: String,
    val categoria: String = "General",
    val precioVenta: Double = 0.0,
    val precioCompra: Double = 0.0,
    val codigoBarras: String = "",
    val stock: Double = 0.0,
    val tipoUnidad: String = TipoUnidad.UNIDAD,
    val fechaVencimiento: Long? = null,
    val cantidadOferta: Double = 0.0,
    val precioOferta: Double = 0.0,
    val fechaUltimaVenta: Long? = null,
    val fechaCreacion: Long = System.currentTimeMillis(),
    val imagenUrl: String? = null,
    val rutaImagenLocal: String? = null,
    val sincronizado: Boolean = true,
    val eliminado: Boolean = false
)