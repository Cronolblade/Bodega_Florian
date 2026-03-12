package com.bodegaflorian.app.inventario.data.local.entidad

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "lotes",
    foreignKeys = [
        ForeignKey(
            entity = ProductoLocal::class,
            parentColumns = ["id"],
            childColumns = ["productoId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["productoId"])]
)
data class LoteLocal(
    @PrimaryKey val id: String,
    val productoId: String,
    val cantidad: Double,
    val fechaVencimiento: Long?,
    val fechaIngreso: Long,
    val sincronizado: Boolean = true,
    val eliminado: Boolean = false
)