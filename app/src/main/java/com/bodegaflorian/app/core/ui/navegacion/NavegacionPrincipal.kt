package com.bodegaflorian.app.core.ui.navegacion

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.remember
import androidx.lifecycle.Lifecycle
import androidx.navigation.NavController
import androidx.navigation.NavType
import androidx.navigation.navArgument
import androidx.navigation.navigation
import com.bodegaflorian.app.auth.ui.home.PantallaHome
import com.bodegaflorian.app.auth.ui.login.AutenticacionViewModel
import com.bodegaflorian.app.auth.ui.navegacion.grafoAutenticacion
import com.bodegaflorian.app.informes.ui.PantallaInformes
import com.bodegaflorian.app.inventario.ui.InventarioViewModel
import com.bodegaflorian.app.inventario.ui.PantallaCrearProducto
import com.bodegaflorian.app.inventario.ui.PantallaEscaner
import com.bodegaflorian.app.inventario.ui.PantallaInventario
import com.bodegaflorian.app.inventario.ui.PantallaPapelera
import com.bodegaflorian.app.notificaciones.ui.PantallaNotificaciones
import com.bodegaflorian.app.ventas.ui.PantallaCarrito
import com.bodegaflorian.app.ventas.ui.PantallaHistorialVentas
import com.bodegaflorian.app.ventas.ui.PantallaVentas
import com.bodegaflorian.app.ventas.ui.VentasViewModel
import io.github.jan.supabase.auth.status.SessionStatus

fun NavController.popBackStackSafe(): Boolean {
    return if (currentBackStackEntry?.lifecycle?.currentState == Lifecycle.State.RESUMED) {
        popBackStack()
    } else {
        false
    }
}

@Composable
fun NavegacionPrincipal() {
    val navController = rememberNavController()
    val authViewModel: AutenticacionViewModel = hiltViewModel()

    val sessionStatus by authViewModel.sessionStatus.collectAsState(initial = null)
    val esRecuperacion by authViewModel.esRecuperacion.collectAsState()
    val splashTerminado by authViewModel.splashTerminado.collectAsState()

    LaunchedEffect(sessionStatus, esRecuperacion, splashTerminado) {
        if (!splashTerminado) return@LaunchedEffect

        val status = sessionStatus

        if (status is SessionStatus.Authenticated) {
            authViewModel.iniciarSincronizacionGlobal()
            if (esRecuperacion) {
                navController.navigate(Rutas.NUEVA_PASSWORD) {
                    popUpTo(0) { inclusive = true }
                }
            } else if (navController.currentDestination?.route == Rutas.LOGIN || navController.currentDestination?.route == Rutas.SPLASH) {
                navController.navigate(Rutas.HOME) {
                    popUpTo(0) { inclusive = true }
                }
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = Rutas.SPLASH
    ) {
        grafoAutenticacion(navController, authViewModel)

        composable(Rutas.HOME) {
            PantallaHome(
                onCerrarSesion = {
                    authViewModel.cerrarSesion()
                    navController.navigate(Rutas.LOGIN) {
                        popUpTo(0) { inclusive = true }
                    }
                },
                onIrAInventario = {
                    navController.navigate(Rutas.INVENTARIO)
                },
                onIrANotificaciones = {
                    navController.navigate(Rutas.NOTIFICACIONES)
                },
                onIrAVentas = {
                    navController.navigate(Rutas.MODULO_VENTAS)
                },
                onIrAInformes = {
                    navController.navigate(Rutas.INFORMES)
                }
            )
        }


        navigation(
            startDestination = Rutas.VENTAS,
            route = Rutas.MODULO_VENTAS
        ) {
            composable(Rutas.VENTAS) { entry ->
                val parentEntry = remember(entry) { navController.getBackStackEntry(Rutas.MODULO_VENTAS) }
                val ventasViewModel: VentasViewModel = hiltViewModel(parentEntry)

                val codigoLeido = entry.savedStateHandle.getLiveData<String>("codigo_venta").observeAsState()

                LaunchedEffect(codigoLeido.value) {
                    codigoLeido.value?.let { codigo ->
                        ventasViewModel.onBusquedaChange(codigo)
                        entry.savedStateHandle.remove<String>("codigo_venta")
                    }
                }

                PantallaVentas(
                    viewModel = ventasViewModel,
                    onVolver = { navController.popBackStackSafe() },
                    onIrAlCarrito = { navController.navigate(Rutas.CARRITO) },
                    onIrAEscaner = {navController.navigate(Rutas.ESCANER)},
                    onIrAHistorial = {navController.navigate(Rutas.HISTORIAL)}
                )
            }

            composable(Rutas.CARRITO) { entry ->
                // Recuperamos LA MISMA instancia del ViewModel
                val parentEntry = remember(entry) { navController.getBackStackEntry(Rutas.MODULO_VENTAS) }
                val ventasViewModel: VentasViewModel = hiltViewModel(parentEntry)

                PantallaCarrito(
                    viewModel = ventasViewModel,
                    onVolver = { navController.popBackStackSafe() },
                    onVentaTerminada = {
                        navController.popBackStack(Rutas.VENTAS, inclusive = false)
                    }
                )
            }

            composable(Rutas.HISTORIAL) { entry ->
                val parentEntry = remember(entry) { navController.getBackStackEntry(Rutas.MODULO_VENTAS)}
                val ventasViewModel: VentasViewModel = hiltViewModel(parentEntry)

                PantallaHistorialVentas(
                    viewModel = ventasViewModel,
                    onVolver = { navController.popBackStackSafe() }
                )
            }
        }

        composable(Rutas.INVENTARIO) { entry ->
            val viewModel: InventarioViewModel = hiltViewModel()
            val codigoLeido = entry.savedStateHandle.getLiveData<String>("codigo_busqueda").observeAsState()

            LaunchedEffect(codigoLeido.value) {
                codigoLeido.value?.let { codigo ->
                    viewModel.onBusquedaChange(codigo)
                    entry.savedStateHandle.remove<String>("codigo_busqueda")
                }
            }
            PantallaInventario(
                viewModel = viewModel,
                onVolver = {
                    navController.popBackStackSafe()
                },
                onIrACrearProducto = {
                    navController.navigate(Rutas.CREAR_PRODUCTO)
                },
                onIrAEditarProducto = { idProducto ->
                    navController.navigate("crear_producto?id=$idProducto")
                },
                onIrAPapelera = {
                    navController.navigate(Rutas.PAPELERA)
                },
                onIrAEscaner = {
                    navController.navigate(Rutas.ESCANER)
                }
            )
        }

        composable(
            route = Rutas.CREAR_PRODUCTO_CON_ARGUMENTO,
            arguments = listOf(
                navArgument("id") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                }
            )
        ) { entry ->
            val id = entry.arguments?.getString("id")

            val viewModel: InventarioViewModel = hiltViewModel()

            val codigoLeido = entry.savedStateHandle.getLiveData<String>("codigo_escaneado").observeAsState()

            LaunchedEffect(codigoLeido.value) {
                codigoLeido.value?.let { codigo ->
                    viewModel.onCodigoBarrasChange(codigo)
                    entry.savedStateHandle.remove<String>("codigo_escaneado")
                }
            }

            PantallaCrearProducto(
                viewModel = viewModel,
                idProducto = id,
                onVolver = {
                    navController.popBackStackSafe()
                },
                onIrAEscaner = {
                    navController.navigate(Rutas.ESCANER)
                }
            )
        }

        composable(Rutas.PAPELERA) {
            PantallaPapelera(
                onVolver = { navController.popBackStackSafe() }
            )
        }

        composable(Rutas.ESCANER) {
            PantallaEscaner(
                onVolver = { navController.popBackStackSafe() },
                onCodigoLeido = { codigo ->
                    navController.previousBackStackEntry?.let { previo ->
                        val rutaDestino = previo.destination.route
                        when (rutaDestino) {
                            Rutas.INVENTARIO -> {
                                previo.savedStateHandle["codigo_busqueda"] = codigo
                            }

                            Rutas.CREAR_PRODUCTO_CON_ARGUMENTO -> {
                                previo.savedStateHandle["codigo_escaneado"] = codigo
                            }

                            Rutas.VENTAS -> {
                                previo.savedStateHandle["codigo_venta"] = codigo
                            }

                            else -> {
                                previo.savedStateHandle["codigo_escaneado"] = codigo
                            }
                        }
                    }
                    navController.popBackStackSafe()
                }
            )
        }

        composable(Rutas.NOTIFICACIONES) {
            PantallaNotificaciones(
                onVolver = {
                    navController.popBackStackSafe()
                }
            )
        }

        composable(Rutas.INFORMES) {
            PantallaInformes(
                onVolver = { navController.popBackStackSafe() }
            )
        }
    }
}