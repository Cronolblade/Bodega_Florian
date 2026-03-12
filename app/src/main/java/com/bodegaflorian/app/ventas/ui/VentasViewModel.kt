package com.bodegaflorian.app.ventas.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bodegaflorian.app.inventario.data.local.entidad.ProductoLocal
import com.bodegaflorian.app.inventario.data.modelo.CategoriaDto
import com.bodegaflorian.app.inventario.data.repositorio.RepositorioInventario
import com.bodegaflorian.app.ventas.data.local.entidad.DetalleVentaLocal
import com.bodegaflorian.app.ventas.data.local.entidad.VentaLocal
import com.bodegaflorian.app.ventas.data.repositorio.VentasRepository
import com.bodegaflorian.app.ventas.ui.modelo.ItemCarrito
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.Calendar
import javax.inject.Inject

data class VentasState(
    val carrito: List<ItemCarrito> = emptyList(),
    val totalVenta: Double = 0.0,
    val busqueda: String = "",
    val categoriaSeleccionada: String? = null,
    val categorias: List<CategoriaDto> = emptyList(),
    val productosFiltrados: List<ProductoLocal> = emptyList(),

    val historialVentasCompleto: List<VentaLocal> = emptyList(),
    val historialVentasFiltrado: List<VentaLocal> = emptyList(),
    val fechaInicioFiltro: Long? = null,
    val fechaFinFiltro: Long? = null,

    val detalleVentaSeleccionada: List<DetalleVentaLocal>? = null,
    val estaCargando: Boolean = false,
    val mensajeError: String? = null,
    val ventaExitosa: Boolean = false
)

@HiltViewModel
class VentasViewModel @Inject constructor(
    private val repoInventario: RepositorioInventario,
    private val repoVentas: VentasRepository
) : ViewModel() {

    private val _state = MutableStateFlow(VentasState())
    val state = _state.asStateFlow()

    private var listaProductosCompleta: List<ProductoLocal> = emptyList()

    init {
        cargarProductos()
    }

    private fun cargarProductos() {
        viewModelScope.launch {
            combine(
                repoInventario.productos,
                repoInventario.categorias
            ) { productos, todasLasCategorias ->

                val productosActivos = productos.filter { !it.eliminado }
                listaProductosCompleta = productosActivos

                val categoriasUtiles = todasLasCategorias.filter { categoria ->
                    productosActivos.any { prod ->
                        val esProductoManual = prod.codigoBarras.isBlank() ||
                                prod.codigoBarras.startsWith("INT-", ignoreCase = true)

                        prod.categoria == categoria.nombre && esProductoManual
                    }
                }

                _state.update { estadoActual ->
                    if(estadoActual.carrito.isEmpty()){
                        estadoActual
                    } else{
                        var huboCambios = false
                        val mensajesCambios = mutableListOf<String>()

                        val carritoActualizado = estadoActual.carrito.mapNotNull { item ->
                            val productoActualizado = productosActivos.find { it.id == item.producto.id }

                            if(productoActualizado == null){
                                huboCambios = true
                                mensajesCambios.add("\"${item.producto.nombre}\" eliminado del carrito (producto no disponible)")
                                null
                            } else if(productoActualizado.stock <= 0){
                                huboCambios = true
                                mensajesCambios.add("\"${productoActualizado.nombre}\" eliminado del carrito (sin stock)")
                                null
                            } else if(productoActualizado.stock < item.cantidad){
                                huboCambios = true
                                mensajesCambios.add("\"${productoActualizado.nombre}\" ajustado a ${productoActualizado.stock.toInt()} (stock limitado)")
                                item.copy(
                                    producto = productoActualizado,
                                    cantidad = productoActualizado.stock,
                                    precioUnitario = productoActualizado.precioVenta
                                )
                            } else if(productoActualizado.precioVenta != item.precioUnitario ||
                                productoActualizado.nombre != item.producto.nombre){
                                huboCambios = true
                                item.copy(
                                    producto = productoActualizado,
                                    precioUnitario = productoActualizado.precioVenta,
                                )
                            } else{
                                item.copy(producto = productoActualizado)
                            }
                        }

                        if(huboCambios){
                            val nuevoTotal = carritoActualizado.sumOf { it.subtotal }
                            val mensaje = if(mensajesCambios.isNotEmpty()) {
                                mensajesCambios.joinToString(". ")
                            } else {
                                "Precios actualizados por el sistema"
                            }
                            estadoActual.copy(
                                carrito = carritoActualizado,
                                totalVenta = nuevoTotal,
                                mensajeError = mensaje
                            )
                        } else{
                            estadoActual
                        }
                    }
                }
                categoriasUtiles
            }.collect { categoriasFiltradas ->
                _state.update {
                    it.copy(categorias = categoriasFiltradas)
                }
                aplicarFiltros()
            }
        }

        viewModelScope.launch {
            repoVentas.obtenerHistorialVentas().collect { historial ->
                _state.update {
                    it.copy(historialVentasCompleto = historial)
                }
                aplicarFiltroFechas()
            }
        }
    }

    fun onFechaInicioChange(fecha: Long) {
        _state.update { it.copy(fechaInicioFiltro = fecha) }
        aplicarFiltroFechas()
    }

    fun onFechaFinChange(fecha: Long) {
        _state.update { it.copy(fechaFinFiltro = fecha) }
        aplicarFiltroFechas()
    }

    fun limpiarFiltroFechas() {
        _state.update { it.copy(fechaInicioFiltro = null, fechaFinFiltro = null) }
        aplicarFiltroFechas()
    }

    private fun aplicarFiltroFechas() {
        val completo = _state.value.historialVentasCompleto
        val inicio = _state.value.fechaInicioFiltro
        val fin = _state.value.fechaFinFiltro

        val filtrado = if (inicio != null && fin != null) {
            val calendar = Calendar.getInstance().apply { timeInMillis = fin }
            calendar.set(Calendar.HOUR_OF_DAY, 23)
            calendar.set(Calendar.MINUTE, 59)
            calendar.set(Calendar.SECOND, 59)
            calendar.set(Calendar.MILLISECOND, 999)

            val finReal = calendar.timeInMillis

            completo.filter { it.fecha in inicio..finReal }
        } else {
            completo
        }

        _state.update { it.copy(historialVentasFiltrado = filtrado.sortedByDescending { v -> v.fecha }) }
    }

    fun onBusquedaChange(query: String) {
        _state.update { it.copy(busqueda = query) }
        aplicarFiltros()
    }

    fun onCategoriaFilterChange(categoria: String?) {
        val nuevaCategoria = if (_state.value.categoriaSeleccionada == categoria) null else categoria
        _state.update { it.copy(categoriaSeleccionada = nuevaCategoria) }
        aplicarFiltros()
    }

    private fun aplicarFiltros() {
        val query = _state.value.busqueda
        val cat = _state.value.categoriaSeleccionada

        val filtrados = listaProductosCompleta.filter { p ->
            val coincideTexto = if (query.isEmpty()) true else {
                p.nombre.contains(query, ignoreCase = true) ||
                        p.codigoBarras.contains(query, ignoreCase = true)
            }

            val coincideCategoria = if (cat == null) true else {
                p.categoria == cat
            }
            coincideTexto && coincideCategoria
        }
        _state.update { it.copy(productosFiltrados = filtrados) }
    }

    fun seleccionarVentaParaDetalle(ventaId: String) {
        viewModelScope.launch {
            _state.update { it.copy(estaCargando = true) }
            try {
                val detalles = repoVentas.obtenerDetallesVenta(ventaId)
                _state.update { it.copy(detalleVentaSeleccionada = detalles, estaCargando = false) }
            } catch (_: Exception) {
                _state.update { it.copy(mensajeError = "No se pudo cargar el detalle", estaCargando = false) }
            }
        }
    }

    fun cerrarDetalleVenta() {
        _state.update { it.copy(detalleVentaSeleccionada = null) }
    }

    fun agregarProductoAlCarrito(producto: ProductoLocal, cantidad: Double) {
        _state.update { estadoActual ->
            val carritoActual = estadoActual.carrito.toMutableList()

            val indiceExistente = carritoActual.indexOfFirst { it.producto.id == producto.id }

            if (indiceExistente != -1) {
                val itemAntiguo = carritoActual[indiceExistente]
                val nuevaCantidad = itemAntiguo.cantidad + cantidad

                if (nuevaCantidad > producto.stock) {
                    return@update estadoActual.copy(mensajeError = "Stock insuficiente (Máx: ${producto.stock})")
                }

                carritoActual[indiceExistente] = itemAntiguo.copy(cantidad = nuevaCantidad)
            } else {
                if (cantidad > producto.stock) {
                    return@update estadoActual.copy(mensajeError = "Stock insuficiente (Máx: ${producto.stock})")
                }
                carritoActual.add(ItemCarrito(producto, cantidad, producto.precioVenta))
            }

            val nuevoTotal = carritoActual.sumOf { it.subtotal }

            estadoActual.copy(
                carrito = carritoActual,
                totalVenta = nuevoTotal,
                mensajeError = null
            )
        }
    }

    fun actualizarCantidadProducto(productoId: String, nuevaCantidad: Double){
        _state.update{ estadoActual ->
            val carritoActual = estadoActual.carrito.toMutableList()
            val indice = carritoActual.indexOfFirst { it.producto.id == productoId }

            if (indice != -1){
                val item = carritoActual[indice]

                if(nuevaCantidad > item.producto.stock){
                    return@update estadoActual.copy(mensajeError = "Stock insuficiente (Máx: ${item.producto.stock})")
                }

                if(nuevaCantidad <= 0){
                    return@update estadoActual
                }

                carritoActual[indice] = item.copy(cantidad = nuevaCantidad)
                val nuevoTotal = carritoActual.sumOf { it.subtotal }

                estadoActual.copy(
                    carrito = carritoActual,
                    totalVenta = nuevoTotal,
                    mensajeError = null
                )
            } else{
                estadoActual
            }
        }
    }

    fun eliminarDelCarrito(productoId: String) {
        _state.update { estadoActual ->
            val nuevoCarrito = estadoActual.carrito.filterNot { it.producto.id == productoId }
            val nuevoTotal = nuevoCarrito.sumOf { it.subtotal }
            estadoActual.copy(carrito = nuevoCarrito, totalVenta = nuevoTotal)
        }
    }

    fun limpiarCarrito() {
        _state.update { it.copy(carrito = emptyList(), totalVenta = 0.0) }
    }

    fun procesarVenta(metodoPago: String) {
        val items = _state.value.carrito
        val total = _state.value.totalVenta

        if (items.isEmpty()) return

        viewModelScope.launch {
            _state.update { it.copy(estaCargando = true) }

            val resultado = repoVentas.realizarVenta(items, metodoPago, total)

            resultado.fold(
                onSuccess = {
                    _state.update {
                        it.copy(
                            estaCargando = false,
                            ventaExitosa = true,
                            carrito = emptyList(),
                            totalVenta = 0.0
                        )
                    }
                },
                onFailure = { error ->
                    _state.update {
                        it.copy(estaCargando = false, mensajeError = "Error: ${error.message}")
                    }
                }
            )
        }
    }

    fun resetearEstadoVenta() {
        _state.update { it.copy(ventaExitosa = false, mensajeError = null) }
    }
}