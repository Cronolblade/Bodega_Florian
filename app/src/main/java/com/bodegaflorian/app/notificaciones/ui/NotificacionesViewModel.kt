package com.bodegaflorian.app.notificaciones.ui

import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bodegaflorian.app.util.theme.RojoError
import com.bodegaflorian.app.inventario.data.local.entidad.ProductoLocal
import com.bodegaflorian.app.inventario.data.repositorio.RepositorioInventario
import com.bodegaflorian.app.util.normalizarFecha
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

sealed class TipoAlerta(val color: Color, val prioridad: Int) {
    object Vencido : TipoAlerta(RojoError, 1)
    object PorVencer : TipoAlerta(Color(0xFFFBC02D), 2)
    object BajoStock : TipoAlerta(Color(0xFFFF9800), 3)
    object SinMovimiento : TipoAlerta(Color(0xFF607D8B), 4)
}

data class ProductoConAlertas(
    val producto: ProductoLocal,
    val alertas: List<TipoAlerta>
)

@HiltViewModel
class NotificacionesViewModel @Inject constructor(
    repositorio: RepositorioInventario,
) : ViewModel() {
    private val diasPorVencer = 7
    private val stockMinimo = 2.0
    private val diasSinMovimiento = 30

    val listaAlertas: StateFlow<List<ProductoConAlertas>> = repositorio.obtenerProductosEnTiempoReal()
        .map { todosLosProductos ->
            calcularAlertasUnificadas(todosLosProductos)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private fun calcularAlertasUnificadas(productos: List<ProductoLocal>): List<ProductoConAlertas> {
        val hoyNormalizado = normalizarFecha(System.currentTimeMillis())

        val milisegundosEnDia = 24 * 60 * 60 * 1000L
        val margenPorVencer = diasPorVencer * milisegundosEnDia
        val margenSinMovimiento = diasSinMovimiento * milisegundosEnDia
        val ahoraReal = System.currentTimeMillis()

        val activos = productos.filter { !it.eliminado }
        val listaResultado = mutableListOf<ProductoConAlertas>()

        for (producto in activos) {
            val alertasDelProducto = mutableListOf<TipoAlerta>()

            if (producto.fechaVencimiento != null) {
                val vencimientoNormalizado = normalizarFecha(producto.fechaVencimiento)

                if (vencimientoNormalizado < hoyNormalizado) {
                    alertasDelProducto.add(TipoAlerta.Vencido)
                } else if (vencimientoNormalizado <= (hoyNormalizado + margenPorVencer)) {
                    alertasDelProducto.add(TipoAlerta.PorVencer)
                }
            }

            if (producto.stock <= stockMinimo) {
                alertasDelProducto.add(TipoAlerta.BajoStock)
            }

            val fechaReferencia = producto.fechaUltimaVenta ?: producto.fechaCreacion
            val tiempoPasado = ahoraReal - fechaReferencia
            if (tiempoPasado > margenSinMovimiento) {
                alertasDelProducto.add(TipoAlerta.SinMovimiento)
            }

            if (alertasDelProducto.isNotEmpty()) {
                alertasDelProducto.sortBy { it.prioridad }
                listaResultado.add(ProductoConAlertas(producto, alertasDelProducto))
            }
        }
        return listaResultado.sortedBy { it.alertas.first().prioridad }
    }
}