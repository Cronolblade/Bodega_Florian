package com.bodegaflorian.app.ventas.data.modelo

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class VentaDto(
    val id: String,
    val fecha: Long,
    val total: Double,
    @SerialName("metodo_pago") val metodoPago: String,
    @SerialName("usuario_correo") val usuarioCorreo: String?,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("nombre_vendedor") val nombreVendedor: String? = null,
    @SerialName("ganancia_total") val gananciaTotal: Double? = 0.0
)

@Serializable
data class VentaCreacionDto(
    val id: String,
    val fecha: Long,
    val total: Double,
    @SerialName("metodo_pago") val metodoPago: String,
    @SerialName("usuario_correo") val usuarioCorreo: String?,
    @SerialName("nombre_vendedor") val nombreVendedor: String? = null,
    @SerialName("ganancia_total") val gananciaTotal: Double = 0.0
)