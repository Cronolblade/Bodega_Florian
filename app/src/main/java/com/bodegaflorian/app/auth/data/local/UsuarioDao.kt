package com.bodegaflorian.app.auth.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.bodegaflorian.app.auth.data.local.entidad.UsuarioLocal

@Dao
interface UsuarioDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardarUsuario(usuario: UsuarioLocal)

    @Query("SELECT * FROM usuarios WHERE correo = :correo LIMIT 1")
    suspend fun obtenerUsuarioPorCorreo(correo: String): UsuarioLocal?

    @Query("UPDATE usuarios SET hashPassword = :nuevoPassword, fechaActualizacion = :fecha WHERE correo = :correo")
    suspend fun actualizarPassword(correo: String, nuevoPassword: String, fecha: Long)

    // AL PARECER NO SE UTILIZA
    @Query("DELETE FROM usuarios WHERE correo = :correo")
    suspend fun eliminarUsuarioPorCorreo(correo: String)
}