package com.bodegaflorian.app.auth.data.local.entidad

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "usuarios",
    indices = [Index(value = ["correo"], unique = true)]
)
data class UsuarioLocal (
    @PrimaryKey val id: String,
    val nombreUsuario: String = "",
    val nombres: String = "",
    val apellidos: String = "",
    val correo: String,
    val hashPassword: String? = null,
    val fechaRegistro: Long? = null,
    val fechaActualizacion: Long? = null
)
