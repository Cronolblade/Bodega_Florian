package com.bodegaflorian.app.ventas.data.local.entidad

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "detalle_ventas",
    foreignKeys = [
        ForeignKey(
            entity = VentaLocal::class,
            parentColumns = ["id"],
            childColumns = ["ventaId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["ventaId"])]
)
data class DetalleVentaLocal(
    @PrimaryKey val id: String,
    val ventaId: String,
    val productoId: String,
    val nombreProducto: String,
    val categoria: String = "General",
    val cantidad: Double,
    val tipoUnidad: String,
    val precioCompra: Double = 0.0,
    val precioUnitario: Double,
    val codigoBarras: String = "",
    val subtotal: Double,
)