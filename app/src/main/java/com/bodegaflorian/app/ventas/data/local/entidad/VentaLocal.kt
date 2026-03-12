package com.bodegaflorian.app.ventas.data.local.entidad

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "ventas")
data class VentaLocal(
    @PrimaryKey val id: String,
    val fecha: Long,
    val total: Double,
    val metodoPago: String,
    val usuarioCorreo: String?,
    val sincronizado: Boolean = false,
    val nombreVendedor: String? = null,
    val gananciaTotal: Double = 0.0
)