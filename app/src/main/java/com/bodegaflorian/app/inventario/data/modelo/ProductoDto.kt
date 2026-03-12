package com.bodegaflorian.app.inventario.data.modelo

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ProductoDto(
    val id: String,
    val nombre: String,
    val categoria: String,
    @SerialName("precio_venta") val precioVenta: Double,
    @SerialName("precio_compra") val precioCompra: Double,
    @SerialName("stock") val stock: Double,
    @SerialName("tipo_unidad") val tipoUnidad: String? = "UNIDAD",
    @SerialName("codigo_barras") val codigoBarras: String,
    @SerialName("fecha_vencimiento") val fechaVencimiento: Long?,
    @SerialName("imagen_url") val imagenUrl: String?,
    @SerialName("usuario_correo") val usuarioCorreo: String? = null,
    @SerialName("eliminado") val eliminado: Boolean = false,
    @SerialName("cantidad_oferta") val cantidadOferta: Double = 0.0,
    @SerialName("precio_oferta") val precioOferta: Double = 0.0
    )