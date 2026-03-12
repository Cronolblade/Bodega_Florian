package com.bodegaflorian.app.auth.data.repositorio

import android.content.Context
import com.bodegaflorian.app.auth.data.local.UsuarioDao
import com.bodegaflorian.app.auth.data.local.entidad.UsuarioLocal
import com.bodegaflorian.app.auth.util.NetworkMonitor
import com.bodegaflorian.app.auth.util.SecurityHelper
import com.bodegaflorian.app.auth.util.obtenerMensajeAmigable
import dagger.hilt.android.qualifiers.ApplicationContext
import com.bodegaflorian.app.R
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.Google
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.providers.builtin.IDToken
import io.github.jan.supabase.exceptions.RestException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import javax.inject.Inject

class RepositorioAutenticacion @Inject constructor(
    private val usuarioDao: UsuarioDao,
    private val supabase: SupabaseClient,
    private val networkMonitor: NetworkMonitor,
    private val securityHelper: SecurityHelper,
    @param:ApplicationContext private val context: Context
) {
    val sessionStatus = supabase.auth.sessionStatus

    private suspend fun guardarUsuarioSeguro(usuarioNuevo: UsuarioLocal) {
        val usuarioExistente = usuarioDao.obtenerUsuarioPorCorreo(usuarioNuevo.correo)

        val usuarioFinal = if(usuarioExistente != null){
            usuarioNuevo.copy(
                fechaRegistro = usuarioExistente.fechaRegistro ?: System.currentTimeMillis()
            )
        } else{
            usuarioNuevo.copy(
                fechaRegistro = usuarioNuevo.fechaRegistro ?: System.currentTimeMillis()
            )
        }
        usuarioDao.guardarUsuario(usuarioFinal)
    }

    suspend fun iniciarSesion(correo: String, password: String): Result<String> {
        return withContext(Dispatchers.IO) {
            try {
                if (networkMonitor.hayInternet()) {

                    supabase.auth.signInWith(Email) {
                        this.email = correo
                        this.password = password
                    }
                    val usuarioActual = supabase.auth.currentUserOrNull()

                    if (usuarioActual != null) {
                        val rawMeta = usuarioActual.userMetadata
                        val nombreUsuario = rawMeta?.get("nombre_usuario")?.toString()?.replace("\"", "") ?: ""
                        val nombres = rawMeta?.get("nombres")?.jsonPrimitive?.contentOrNull ?: ""
                        val apellidos = rawMeta?.get("apellidos")?.jsonPrimitive?.contentOrNull ?: ""

                        val usuarioLocal = UsuarioLocal(
                            id = usuarioActual.id,
                            correo = correo,
                            hashPassword = securityHelper.hashearTexto(password),
                            nombreUsuario = nombreUsuario,
                            nombres = nombres,
                            apellidos = apellidos
                        )
                        guardarUsuarioSeguro(usuarioLocal)
                        Result.success(context.getString(R.string.auth_login_exito))
                    } else {
                        Result.failure(Exception(context.getString(R.string.auth_error_desconocido)))
                    }
                } else {
                    val usuarioGuardado = usuarioDao.obtenerUsuarioPorCorreo(correo)
                    if (usuarioGuardado != null) {
                        if (usuarioGuardado.hashPassword == securityHelper.hashearTexto(password)) {
                            Result.success(context.getString(R.string.auth_login_offline_exito))
                        } else {
                            Result.failure(Exception(context.getString(R.string.auth_error_login_offline_pass)))
                        }
                    } else {
                        Result.failure(Exception(context.getString(R.string.auth_error_usuario_no_local)))
                    }
                }
            } catch (e: RestException) {
                Result.failure(Exception(e.obtenerMensajeAmigable()))
            } catch (e: Exception) {
                Result.failure(Exception("${context.getString(R.string.auth_error_desconocido)}: ${e.message}"))
            }
        }
    }

    suspend fun registrarse(
        correo: String,
        password: String,
        nombreUsuario: String,
        nombres: String,
        apellidos: String
    ): Result<String> {
        return withContext(Dispatchers.IO) {
            if (!networkMonitor.hayInternet()) return@withContext Result.failure(Exception(context.getString(R.string.auth_error_internet)))

            try {
                val passwordHasheado = securityHelper.hashearTexto(password)

                supabase.auth.signUpWith(Email) {
                    this.email = correo
                    this.password = password

                    this.data = buildJsonObject {
                        put("nombre_usuario", nombreUsuario)
                        put("nombres", nombres)
                        put("apellidos", apellidos)
                        put("hash_password", passwordHasheado)
                    }
                }

                val usuarioActual = supabase.auth.currentUserOrNull()

                if (usuarioActual != null) {
                    val nuevoUsuario = UsuarioLocal(
                        id = usuarioActual.id,
                        correo = correo,
                        hashPassword = passwordHasheado,
                        nombreUsuario = nombreUsuario,
                        nombres = nombres,
                        apellidos = apellidos,
                        fechaRegistro = System.currentTimeMillis()
                    )

                    guardarUsuarioSeguro(nuevoUsuario)
                    Result.success(context.getString(R.string.auth_registro_exito))
                } else {
                    Result.failure(Exception(context.getString(R.string.auth_error_desconocido)))
                }
            } catch (e: RestException) {
                Result.failure(Exception(e.obtenerMensajeAmigable()))
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }

    suspend fun iniciarSesionConGoogle(idTokenGoogle: String, rawNonce: String): Result<String> {
        return withContext(Dispatchers.IO) {
            if (!networkMonitor.hayInternet()) return@withContext Result.failure(Exception(context.getString(R.string.auth_error_internet)))

            try {
                supabase.auth.signInWith(IDToken) {
                    provider = Google
                    idToken = idTokenGoogle
                    nonce = rawNonce
                }

                val usuarioActual = supabase.auth.currentUserOrNull()

                if (usuarioActual != null) {
                    val rawMeta = usuarioActual.userMetadata
                    val nombreCompleto = rawMeta?.get("full_name")?.toString()?.replace("\"", "") ?: ""

                    var nombreFinal = nombreCompleto
                    var apellidoFinal = ""

                    val givenName = rawMeta?.get("given_name")?.toString()?.replace("\"", "")
                    val familyName = rawMeta?.get("family_name")?.toString()?.replace("\"", "")

                    if (!givenName.isNullOrBlank()) {
                        nombreFinal = givenName
                        apellidoFinal = familyName ?: ""
                    } else if (nombreCompleto.contains(" ")) {
                        nombreFinal = nombreCompleto.substringBefore(" ")
                        apellidoFinal = nombreCompleto.substringAfter(" ")
                    }

                    val correoUsuario = usuarioActual.email ?: ""
                    val usuarioGenerado = correoUsuario.split("@").getOrElse(0) { "user" }

                    val usuarioLocal = UsuarioLocal(
                        id = usuarioActual.id,
                        correo = correoUsuario,
                        nombreUsuario = usuarioGenerado,
                        nombres = nombreFinal,
                        apellidos = apellidoFinal,
                        hashPassword = null
                    )
                    guardarUsuarioSeguro(usuarioLocal)
                    Result.success(context.getString(R.string.auth_google_exito))
                } else {
                    Result.failure(Exception(context.getString(R.string.auth_error_desconocido)))
                }
            } catch (e: RestException) {
                Result.failure(Exception(e.obtenerMensajeAmigable()))
            } catch (e: Exception) {
                Result.failure(Exception("${context.getString(R.string.auth_error_desconocido)}: ${e.message}"))
            }
        }
    }

    suspend fun cambiarPassword(correo: String, nuevoPassword: String): Result<String> {
        return withContext(Dispatchers.IO) {
            if (!networkMonitor.hayInternet()) return@withContext Result.failure(Exception(context.getString(R.string.auth_error_internet)))

            try {
                val fechaActual = System.currentTimeMillis()
                val nuevoHash = securityHelper.hashearTexto(nuevoPassword)

                supabase.auth.updateUser {
                    password = nuevoPassword
                    data = buildJsonObject {
                        put("hash_password", nuevoHash)
                        put("fecha_actualizacion", fechaActual)
                    }
                }

                usuarioDao.actualizarPassword(
                    correo = correo,
                    nuevoPassword = nuevoHash,
                    fecha = fechaActual
                )
                Result.success(context.getString(R.string.auth_pass_actualizado))
            } catch (e: RestException) {
                Result.failure(Exception(e.obtenerMensajeAmigable()))
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }

    suspend fun enviarCorreoRecuperacion(correo: String): Result<String> {
        return withContext(Dispatchers.IO) {
            if (!networkMonitor.hayInternet()) return@withContext Result.failure(Exception(context.getString(R.string.auth_error_internet)))

            try {
                supabase.auth.resetPasswordForEmail(
                    email = correo,
                    redirectUrl = "com.bodegaflorian.app://login-callback"
                )
                Result.success(context.getString(R.string.auth_recuperacion_envio))
            } catch (e: RestException) {
                Result.failure(Exception(e.obtenerMensajeAmigable()))
            } catch (e: Exception) {
                Result.failure(Exception("${context.getString(R.string.auth_error_desconocido)}: ${e.message}"))
            }
        }
    }

    fun obtenerCorreoSesionActual(): String? {
        return supabase.auth.currentUserOrNull()?.email
    }

    suspend fun obtenerUsuarioActual(): UsuarioLocal? {
        val correo = obtenerCorreoSesionActual() ?: return null
        return withContext(Dispatchers.IO) {
            usuarioDao.obtenerUsuarioPorCorreo(correo)
        }
    }

    suspend fun cerrarSesion() {
        try {
            supabase.auth.signOut()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
