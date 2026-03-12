package com.bodegaflorian.app.auth.ui.login

import android.content.Context
import android.util.Log
import android.util.Patterns
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bodegaflorian.app.BuildConfig
import com.bodegaflorian.app.auth.data.repositorio.RepositorioAutenticacion
import com.bodegaflorian.app.auth.util.GoogleAuthHelper
import com.bodegaflorian.app.auth.util.NetworkMonitor
import com.bodegaflorian.app.inventario.data.repositorio.RepositorioInventario
import com.bodegaflorian.app.ventas.data.repositorio.VentasRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed class EstadoAuth {
    object Inactivo : EstadoAuth()
    object Cargando : EstadoAuth()
    data class Exito(val mensaje: String) : EstadoAuth()
    data class Error(val mensaje: String) : EstadoAuth()
}

@HiltViewModel
class AutenticacionViewModel @Inject constructor(
    private val repositorio: RepositorioAutenticacion,
    private val googleAuthHelper: GoogleAuthHelper,
    private val inventarioRepo: RepositorioInventario,
    private val ventasRepo: VentasRepository,
    private val networkMonitor: NetworkMonitor
) : ViewModel() {

    private val _estado = MutableStateFlow<EstadoAuth>(EstadoAuth.Inactivo)
    val estado = _estado.asStateFlow()

    val sessionStatus = repositorio.sessionStatus

    private val _esRecuperacion = MutableStateFlow(false)
    val esRecuperacion = _esRecuperacion.asStateFlow()

    private val _splashTerminado = MutableStateFlow(false)
    val splashTerminado = _splashTerminado.asStateFlow()

    private val _nombreUsuario = MutableStateFlow<String?>(null)
    val nombreUsuario = _nombreUsuario.asStateFlow()

    private var jobObservadorConectividad: Job? = null

    init {
        cargarInformacionUsuario()
    }

    fun marcarSplashTerminado() {
        _splashTerminado.value = true
    }

    fun cargarInformacionUsuario() {
        viewModelScope.launch {
            val usuario = repositorio.obtenerUsuarioActual()
            _nombreUsuario.value = usuario?.let {
                when {
                    it.nombres.isNotBlank() -> it.nombres.uppercase()
                    it.nombreUsuario.isNotBlank() -> it.nombreUsuario
                    else -> it.correo.substringBefore("@")
                }
            }
        }
    }

    fun activarModoRecuperacion() {
        _esRecuperacion.value = true
    }

    fun desactivarModoRecuperacion() {
        _esRecuperacion.value = false
    }

    fun manejarInicioSesion(correo: String, password: String) {
        if (correo.isBlank() || password.isBlank()) {
            _estado.value = EstadoAuth.Error("Por favor complete todos los campos")
            return
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(correo).matches()) {
            _estado.value = EstadoAuth.Error("Formato de correo inválido")
            return
        }
        _estado.value = EstadoAuth.Cargando
        viewModelScope.launch {
            val resultado = repositorio.iniciarSesion(correo, password)
            resultado.fold(
                onSuccess = {
                    _estado.value = EstadoAuth.Exito(it)
                    sincronizarDatosPendientes()
                },
                onFailure = { _estado.value = EstadoAuth.Error(it.message ?: "Error desconocido") }
            )
        }
    }

    private suspend fun sincronizarDatosPendientes() {
        try {
            Log.d("BODEGA_DEBUG", "AUTH: Iniciando sincronización de datos pendientes...")
            val resultado = ventasRepo.sincronizarVentasPendientes()
            resultado.fold(
                onSuccess = { mensaje ->
                    Log.d("BODEGA_DEBUG", "AUTH: Sincronización exitosa - $mensaje")
                },
                onFailure = { error ->
                    Log.e("BODEGA_DEBUG", "AUTH: Error en sincronización - ${error.message}", error)
                }
            )
        } catch (e: Exception) {
            Log.e("BODEGA_DEBUG", "AUTH: Excepción en sincronización", e)
        }
    }

    fun manejarRegistroUsuario(
        correo: String,
        password: String,
        nombreUsuario: String,
        nombres: String,
        apellidos: String
    ) {
        if (correo.isBlank() || password.isBlank() || nombreUsuario.isBlank()) {
            _estado.value = EstadoAuth.Error("Campos obligatorios vacíos")
            return
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(correo).matches()) {
            _estado.value = EstadoAuth.Error("Formato de correo inválido")
            return
        }
        if (password.length < 6) {
            _estado.value = EstadoAuth.Error("La contraseña debe tener al menos 6 caracteres")
            return
        }
        _estado.value = EstadoAuth.Cargando
        viewModelScope.launch {
            val resultado = repositorio.registrarse(correo, password, nombreUsuario, nombres, apellidos)
            resultado.fold(
                onSuccess = { _estado.value = EstadoAuth.Exito(it) },
                onFailure = { _estado.value = EstadoAuth.Error(it.message ?: "Error al registrar") }
            )
        }
    }

    fun manejarLoginGoogle(context: Context) {
        _estado.value = EstadoAuth.Cargando
        viewModelScope.launch {
            val webClientId = BuildConfig.WEBIDCLIENT
            val resultadoGoogle = googleAuthHelper.obtenerIdTokenGoogle(context, webClientId)

            resultadoGoogle.fold(
                onSuccess = { (token, hashedNonce) ->
                    val resultadoSupabase = repositorio.iniciarSesionConGoogle(token, hashedNonce)
                    resultadoSupabase.fold(
                        onSuccess = {
                            _estado.value = EstadoAuth.Exito(it)
                            sincronizarDatosPendientes()
                        },
                        onFailure = { error -> _estado.value = EstadoAuth.Error(error.message ?: "Error desconocido") }
                    )
                },
                onFailure = { e ->
                    if (e is GetCredentialCancellationException || e.message?.contains(
                            "cancelled",
                            ignoreCase = true
                        ) == true
                    ) {
                        _estado.value = EstadoAuth.Inactivo
                    } else {
                        _estado.value = EstadoAuth.Error("Error Google: ${e.message}")
                    }
                }
            )
        }
    }

    fun manejarRecuperacionPassword(correo: String) {
        _estado.value = EstadoAuth.Cargando
        viewModelScope.launch {
            val resultado = repositorio.enviarCorreoRecuperacion(correo)
            resultado.fold(
                onSuccess = { _estado.value = EstadoAuth.Exito(it) },
                onFailure = { _estado.value = EstadoAuth.Error(it.message ?: "Error al enviar correo") }
            )
        }
    }

    fun manejarCambioPassword(nuevoPassword: String) {
        _estado.value = EstadoAuth.Cargando
        viewModelScope.launch {
            val correoActual = repositorio.obtenerCorreoSesionActual() ?: ""
            val resultado = repositorio.cambiarPassword(correoActual, nuevoPassword)

            resultado.fold(
                onSuccess = {
                    repositorio.cerrarSesion()
                    _estado.value = EstadoAuth.Exito(it)
                },
                onFailure = { _estado.value = EstadoAuth.Error(it.message ?: "Error") }
            )
        }
    }

    fun resetearEstado() {
        _estado.value = EstadoAuth.Inactivo
    }

    fun cerrarSesion() {
        viewModelScope.launch {
            detenerSincronizacion()
            repositorio.cerrarSesion()
            desactivarModoRecuperacion()
        }
    }

    fun iniciarSincronizacionGlobal() {
        Log.d("BODEGA_DEBUG", "AuthVM: === SECUENCIA DE ARRANQUE ===")

        viewModelScope.launch {
            Log.d("BODEGA_DEBUG", "Paso 1: Fetch Inventario")
            inventarioRepo.sincronizarProductos()

            Log.d("BODEGA_DEBUG", "Paso 2: Fetch Historial Ventas")
            ventasRepo.sincronizarVentasHistoricas()

            Log.d("BODEGA_DEBUG", "Paso 2.5: Sincronizar ventas pendientes (offline)")
            sincronizarDatosPendientes()

            Log.d("BODEGA_DEBUG", "Paso 3: Realtime Inventario (productos + lotes)")
            inventarioRepo.suscribirseACambiosRealtime()

            Log.d("BODEGA_DEBUG", "Paso 4: Espera...")
            delay(2000)

            Log.d("BODEGA_DEBUG", "Paso 5: Realtime Ventas")
            ventasRepo.suscribirseAVentasRealtime()

            Log.d("BODEGA_DEBUG", "Paso 6: Iniciando observador de conectividad")
            iniciarObservadorConectividad()
        }
    }

    private fun iniciarObservadorConectividad() {
        jobObservadorConectividad?.cancel()

        jobObservadorConectividad = viewModelScope.launch {
            networkMonitor.estadoConectividad.drop(1).collect { hayInternet ->
                if (hayInternet) {
                    Log.d("BODEGA_DEBUG", "NETWORK: Internet recuperado! Iniciando sincronización automática...")

                    delay(1000)

                    sincronizarDatosPendientes()
                    inventarioRepo.sincronizarProductos()

                    Log.d("BODEGA_DEBUG", "NETWORK: Sincronización automática completada")
                }
            }
        }
    }

    fun detenerSincronizacion(){
        jobObservadorConectividad?.cancel()
        inventarioRepo.detenerRealtime()
    }
}