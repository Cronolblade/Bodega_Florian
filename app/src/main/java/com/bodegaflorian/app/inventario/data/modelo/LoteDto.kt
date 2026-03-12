package com.bodegaflorian.app.inventario.data.modelo

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class LoteDto(
    val id: String,
    @SerialName("producto_id") val productoId: String,
    val cantidad: Double,
    @SerialName("fecha_vencimiento") val fechaVencimiento: Long?,
    @SerialName("fecha_ingreso") val fechaIngreso: Long,
    val eliminado: Boolean = false
)