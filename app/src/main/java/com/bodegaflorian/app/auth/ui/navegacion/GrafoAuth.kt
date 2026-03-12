package com.bodegaflorian.app.auth.ui.navegacion

import androidx.lifecycle.Lifecycle
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.bodegaflorian.app.auth.ui.PantallaSplash
import com.bodegaflorian.app.auth.ui.login.AutenticacionViewModel
import com.bodegaflorian.app.auth.ui.login.PantallaLogin
import com.bodegaflorian.app.auth.ui.login.PantallaNuevaPassword
import com.bodegaflorian.app.auth.ui.login.PantallaRecuperarPassword
import com.bodegaflorian.app.auth.ui.login.PantallaRegistro
import com.bodegaflorian.app.core.ui.navegacion.Rutas
import io.github.jan.supabase.auth.status.SessionStatus

private fun NavController.popBackStackSafe(): Boolean {
    return if (currentBackStackEntry?.lifecycle?.currentState == Lifecycle.State.RESUMED) {
        popBackStack()
    } else {
        false
    }
}

fun NavGraphBuilder.grafoAutenticacion(
    navController: NavController,
    authViewModel: AutenticacionViewModel
) {
    composable(Rutas.SPLASH) {
        PantallaSplash(
            onAnimacionTerminada = {
                authViewModel.marcarSplashTerminado()

                val status = authViewModel.sessionStatus.value
                val enRecuperacion = authViewModel.esRecuperacion.value

                if (status is SessionStatus.Authenticated) {
                    if (enRecuperacion) {
                        navController.navigate(Rutas.NUEVA_PASSWORD) {
                            popUpTo(Rutas.SPLASH) { inclusive = true }
                        }
                    } else {
                        navController.navigate(Rutas.HOME) {
                            popUpTo(Rutas.SPLASH) { inclusive = true }
                        }
                    }
                } else {
                    navController.navigate(Rutas.LOGIN) {
                        popUpTo(Rutas.SPLASH) { inclusive = true }
                    }
                }
            }
        )
    }

    composable(Rutas.LOGIN) {
        PantallaLogin(
            onLoginExitoso = {
                navController.navigate(Rutas.HOME) {
                    popUpTo(Rutas.LOGIN) { inclusive = true }
                }
            },
            onIrARegistro = { navController.navigate(Rutas.REGISTRO) },
            onIrARecuperarPassword = { navController.navigate(Rutas.RECUPERAR_PASSWORD) }
        )
    }

    composable(Rutas.REGISTRO) {
        PantallaRegistro(
            onRegistroExitoso = {
                navController.navigate(Rutas.HOME) {
                    popUpTo(Rutas.LOGIN) { inclusive = true }
                }
            },
            onVolverLogin = { navController.popBackStackSafe() }
        )
    }

    composable(Rutas.RECUPERAR_PASSWORD) {
        PantallaRecuperarPassword(onVolverLogin = { navController.popBackStackSafe() })
    }

    composable(Rutas.NUEVA_PASSWORD) {
        PantallaNuevaPassword(
            onPasswordCambiada = {
                authViewModel.desactivarModoRecuperacion()
                authViewModel.cerrarSesion()
                navController.navigate(Rutas.LOGIN) {
                    popUpTo(0) { inclusive = true }
                }
            }
        )
    }
}