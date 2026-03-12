package com.bodegaflorian.app.ventas.data.modelo

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
class DetalleVentaDto(
    val id: String,
    @SerialName("venta_id") val ventaId: String,
    @SerialName("producto_id") val productoId: String,
    @SerialName("nombre_producto") val nombreProducto: String,
    val categoria: String = "General",
    val cantidad: Double,
    @SerialName("tipo_unidad") val tipoUnidad: String,
    @SerialName("precio_compra") val precioCompra: Double = 0.0,
    @SerialName("precio_unitario") val precioUnitario: Double,
    @SerialName("codigo_barras") val codigoBarras: String = "",
    val subtotal: Double
)