package com.bodegaflorian.app.inventario.ui

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Discount
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.core.net.toUri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bodegaflorian.app.inventario.data.local.entidad.ProductoLocal
import com.bodegaflorian.app.inventario.data.local.entidad.TipoUnidad
import com.bodegaflorian.app.inventario.data.repositorio.RepositorioInventario
import com.bodegaflorian.app.inventario.util.Utilidades
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

data class FormularioProductoState(
    val nombre: String = "",
    val categoria: String = "",
    val precioVenta: String = "",
    val precioCompra: String = "",
    val lotes: List<LoteUiState> = emptyList(),
    val tipoUnidad: String = TipoUnidad.UNIDAD,
    val cantidadOferta: String = "",
    val precioOferta: String = "",
    val codigoBarras: String = "",
    val esSinCodigo: Boolean = false,
    val fechaVencimiento: Long? = null,
    val uriImagen: Uri? = null,
    val seCambioImagen: Boolean = false
)

data class LoteUiState(
    val idTemp: String = UUID.randomUUID().toString(),
    val cantidad: Double,
    val fechaVencimiento: Long?,
    val esNuevo: Boolean = true
)

data class ItemResumen(
    val icono: ImageVector,
    val titulo: String,
    val valorOriginal: String? = null,
    val valorNuevo: String,
    val esDestacado: Boolean = false
)

sealed class EstadoInventario {
    object Inactivo : EstadoInventario()
    object Cargando : EstadoInventario()
    data class Exito(val mensaje: String) : EstadoInventario()
    data class Error(val mensaje: String) : EstadoInventario()
}

@HiltViewModel
class InventarioViewModel @Inject constructor(
    private val repositorio: RepositorioInventario,
    private val utilidades: Utilidades,
    @param:ApplicationContext private val context: Context
) : ViewModel() {
    private val _textoBusqueda = MutableStateFlow("")
    val textoBusqueda = _textoBusqueda.asStateFlow()

    private val _categoriaSeleccionada = MutableStateFlow<String?>(null)
    val categoriaSeleccionada = _categoriaSeleccionada.asStateFlow()

    private val _productosBase = repositorio.productos
    private var productoOriginalSnapshot: ProductoLocal? = null

    private val _mostrarDialogoConfirmacion = MutableStateFlow(false)
    val mostrarDialogoConfirmacion = _mostrarDialogoConfirmacion.asStateFlow()

    private val _listaCambios = MutableStateFlow<List<ItemResumen>>(emptyList())
    val listaCambios = _listaCambios.asStateFlow()

    val categorias = repositorio.categorias.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val productosFiltrados = combine(
        _productosBase,
        _textoBusqueda,
        _categoriaSeleccionada
    ) { lista, busqueda, categoria ->
        lista.filter { producto ->
            val coincideTexto = producto.nombre.contains(busqueda, ignoreCase = true) ||
                    producto.codigoBarras.contains(busqueda, ignoreCase = true)

            val coincideCategoria = categoria == null || producto.categoria == categoria

            coincideTexto && coincideCategoria
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val papelera = repositorio.papelera.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    private val _estado = MutableStateFlow<EstadoInventario>(EstadoInventario.Inactivo)
    val estado = _estado.asStateFlow()

    private val _formState = MutableStateFlow(FormularioProductoState())
    val formState = _formState.asStateFlow()

    private var productoCargadoId: String? = null

    fun onNombreChange(v: String) {
        _formState.update { it.copy(nombre = v) }
    }

    fun onCategoriaChange(v: String) {
        _formState.update { it.copy(categoria = v) }
    }

    fun onPrecioVentaChange(v: String) {
        if (validarNumero(v)) _formState.update { it.copy(precioVenta = v) }
    }

    fun onPrecioCompraChange(v: String) {
        if (validarNumero(v)) _formState.update { it.copy(precioCompra = v) }
    }

    fun onCantidadOfertaChange(v: String) {
        if (validarNumero(v)) _formState.update { it.copy(cantidadOferta = v) }
    }
    fun onPrecioOfertaChange(v: String) {
        if (validarNumero(v)) _formState.update { it.copy(precioOferta = v) }
    }

    fun onTipoUnidadChange(nuevoTipo: String) {
        _formState.update { it.copy(tipoUnidad = nuevoTipo) }
    }

    fun onCodigoBarrasChange(v: String) {
        _formState.update { it.copy(codigoBarras = v) }
    }

    fun onImagenChange(uri: Uri?) {
        _formState.update { it.copy(uriImagen = uri, seCambioImagen = true) }
    }

    fun onBusquedaChange(texto: String) {
        _textoBusqueda.value = texto
    }

    fun onCategoriaFiltroChange(cat: String?) {
        _categoriaSeleccionada.value = cat
    }

    fun onEsSinCodigoChange(activo: Boolean) {
        _formState.update {
            it.copy(
                esSinCodigo = activo,
                codigoBarras = if (activo) "GENERANDO..." else ""
            )
        }
    }

    fun agregarLoteTemporal(cantidad: Double, fechaVencimiento: Long?) {
        val nuevoLote = LoteUiState(
            cantidad = cantidad,
            fechaVencimiento = fechaVencimiento,
            esNuevo = true
        )
        _formState.update { it.copy(lotes = it.lotes + nuevoLote) }
    }

    fun eliminarLoteTemporal(idTemp: String) {
        _formState.update { state ->
            // Solo permitimos borrar lotes que son "Nuevos" en esta sesión.
            // Los existentes requieren lógica de eliminación más compleja (Repository.eliminarLote)
            // Para simplificar, en edición, solo permitimos borrar los que acabas de agregar.
            state.copy(lotes = state.lotes.filter { it.idTemp != idTemp })
        }
    }

    // Eliminar un lote existente (eliminación física)
    fun eliminarLoteExistente(loteId: String, onResultado: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            val resultado = repositorio.eliminarLote(loteId)
            resultado.onSuccess { mensaje ->
                // Eliminar el lote de la lista local
                _formState.update { state ->
                    state.copy(
                        lotes = state.lotes.filter { it.idTemp != loteId }
                    )
                }
                onResultado(true, mensaje)
            }.onFailure { error ->
                onResultado(false, error.message ?: "Error al eliminar lote")
            }
        }
    }


    private fun validarNumero(v: String): Boolean {
        return v.isEmpty() || v.all { char -> char.isDigit() || char == '.' }
    }

    fun cargarProductoParaEdicion(id: String, forzarRecarga: Boolean = false) {
        if (productoCargadoId == id && !forzarRecarga) return

        viewModelScope.launch {
            Log.d("BODEGA_DEBUG", "=== CARGANDO PRODUCTO PARA EDICIÓN ===")
            Log.d("BODEGA_DEBUG", "Producto ID: $id, forzarRecarga: $forzarRecarga")
            val producto = repositorio.obtenerProductoPorId(id)
            Log.d("BODEGA_DEBUG", "Producto obtenido: ${producto?.nombre}")
            // Obtener todos los lotes del producto
            val lotesDb = repositorio.obtenerTodosLotesDeProducto(id)
            Log.d("BODEGA_DEBUG", "Lotes obtenidos de Room: ${lotesDb.size}")
            lotesDb.forEach { l ->
                Log.d("BODEGA_DEBUG", "  -> Lote en edición: id=${l.id}, cantidad=${l.cantidad}")
            }
            producto?.let {
                productoCargadoId = id
                productoOriginalSnapshot = it
                val esCodigoAutomatico = it.codigoBarras.startsWith("INT-")

                val lotesUi = lotesDb.map { lote ->
                    LoteUiState(
                        idTemp = lote.id,
                        cantidad = lote.cantidad,
                        fechaVencimiento = lote.fechaVencimiento,
                        esNuevo = false
                    )
                }

                _formState.value = FormularioProductoState(
                    nombre = it.nombre,
                    categoria = it.categoria,
                    precioVenta = it.precioVenta.toString(),
                    precioCompra = it.precioCompra.toString(),
                    lotes = lotesUi,
                    tipoUnidad = it.tipoUnidad,
                    cantidadOferta = if(it.cantidadOferta > 0)
                        (if(it.tipoUnidad == TipoUnidad.UNIDAD) it.cantidadOferta.toInt().toString() else it.cantidadOferta.toString())
                    else "",
                    precioOferta = if(it.precioOferta > 0) it.precioOferta.toString() else "",
                    codigoBarras = it.codigoBarras,
                    fechaVencimiento = it.fechaVencimiento,
                    uriImagen = (it.rutaImagenLocal ?: it.imagenUrl)?.toUri(),
                    seCambioImagen = false,
                    esSinCodigo = esCodigoAutomatico
                )
            }
        }
    }

    fun limpiarFormulario() {
        productoCargadoId = null
        productoOriginalSnapshot = null
        _formState.value = FormularioProductoState()
    }

    fun solicitarGuardado() {
        val datos = _formState.value

        if (datos.nombre.isBlank()) {
            _estado.value = EstadoInventario.Error("El nombre es obligatorio")
            return
        }
        if (datos.precioCompra.isBlank()) {
            _estado.value = EstadoInventario.Error("El precio de compra es obligatorio")
            return
        }
        if (datos.precioVenta.isBlank()) {
            _estado.value = EstadoInventario.Error("El precio de venta es obligatorio")
            return
        }

        if (!datos.esSinCodigo && datos.codigoBarras.isBlank()) {
            _estado.value = EstadoInventario.Error("Debe escanear un código o marcar 'Sin código'")
            return
        }

        val items = mutableListOf<ItemResumen>()

        if (productoCargadoId == null) {
            items.add(ItemResumen(Icons.Default.Inventory2, "Producto", null, datos.nombre, true))
            items.add(ItemResumen(Icons.Default.Category, "Categoría", null, datos.categoria.ifBlank { "Sin categoría" }))
            items.add(ItemResumen(Icons.Default.AttachMoney, "Precio Venta", null, "S/ ${datos.precioVenta}", true))
            items.add(ItemResumen(Icons.Default.ShoppingCart, "Precio Compra", null, "S/ ${datos.precioCompra}"))
            val stockTotal = datos.lotes.sumOf { it.cantidad }
            if(stockTotal > 0){
                items.add(ItemResumen(Icons.Default.Inventory, "Stock Inicial", null, "$stockTotal (${datos.lotes.size} lotes)"))
            } else {
                items.add(ItemResumen(Icons.Default.Inventory, "Stock Inicial", null, "0 (Sin lotes)"))
            }

            if(datos.cantidadOferta.isNotBlank() && datos.precioOferta.isNotBlank()){
                items.add(ItemResumen(Icons.Default.Discount, "Oferta", null, "Llevando ${datos.cantidadOferta} por S/ ${datos.precioOferta}", true))
            }

            val codigoTexto = if (datos.esSinCodigo) "Automático" else datos.codigoBarras
            items.add(ItemResumen(Icons.Default.QrCode, "Código", null, codigoTexto))

        } else {
            val original = productoOriginalSnapshot!!
            if (original.nombre != datos.nombre) {
                items.add(ItemResumen(Icons.Default.Inventory2, "Nombre", original.nombre, datos.nombre, true))
            }

            val lotesNuevos = datos.lotes.filter { it.esNuevo }
            if(lotesNuevos.isNotEmpty()){
                val sumaNuevos = lotesNuevos.sumOf { it.cantidad }
                items.add(ItemResumen(Icons.Default.Inventory, "Agregar Stock", null, "+$sumaNuevos (${lotesNuevos.size} nuevos lotes)", true))
            }

                if (original.precioVenta.toString() != datos.precioVenta) items.add(ItemResumen(Icons.Default.AttachMoney, "Precio Venta", "S/ ${original.precioVenta}", "S/ ${datos.precioVenta}", true))
                if (original.precioCompra.toString() != datos.precioCompra) items.add(ItemResumen(Icons.Default.ShoppingCart, "Precio Compra", "S/ ${original.precioCompra}", "S/ ${datos.precioCompra}"))

                val cantOfertaOrig = if(original.cantidadOferta > 0) original.cantidadOferta.toString() else ""
                val precOfertaOrig = if(original.precioOferta > 0) original.precioOferta.toString() else ""

                val cantNuevaNorm = if(datos.cantidadOferta.endsWith(".0") && datos.tipoUnidad == TipoUnidad.UNIDAD) datos.cantidadOferta.substringBefore(".") else datos.cantidadOferta
                val cantOrigNorm = if(cantOfertaOrig.endsWith(".0") && original.tipoUnidad == TipoUnidad.UNIDAD) cantOfertaOrig.substringBefore(".") else cantOfertaOrig

                if(cantOrigNorm != cantNuevaNorm || precOfertaOrig != datos.precioOferta){
                    val textoAnt = if(cantOrigNorm.isNotBlank()) "$cantOrigNorm por S/ $precOfertaOrig" else "Sin oferta"
                    val textoNuevo = if(cantNuevaNorm.isNotBlank()) "$cantNuevaNorm por S/ ${datos.precioOferta}" else "Sin oferta"
                    items.add(ItemResumen(Icons.Default.Discount, "Oferta", textoAnt, textoNuevo, true))
                }

                if (original.tipoUnidad != datos.tipoUnidad) {
                    items.add(ItemResumen(Icons.Default.Category, "Tipo Unidad", original.tipoUnidad, datos.tipoUnidad))
                }

                val catActual = datos.categoria.ifBlank { "Sin categoría" }
                if (original.categoria != catActual) {
                    items.add(ItemResumen(Icons.Default.Category, "Categoría", original.categoria, catActual))
                }

                val esOriginalAutomatico = original.codigoBarras.startsWith("INT-")

                if(!esOriginalAutomatico && !datos.esSinCodigo && original.codigoBarras != datos.codigoBarras){
                    items.add(ItemResumen(Icons.Default.QrCode, "Código", original.codigoBarras, datos.codigoBarras))
                }
                else if(esOriginalAutomatico && !datos.esSinCodigo && datos.codigoBarras.isNotBlank()){
                    items.add(
                        ItemResumen(
                            Icons.Default.QrCode,
                            "Código",
                            "Automático",
                            datos.codigoBarras
                        )
                    )
                }
                else if (!esOriginalAutomatico && datos.esSinCodigo) {
                    items.add(
                        ItemResumen(
                            Icons.Default.QrCode,
                            "Código",
                            original.codigoBarras,
                            "Sin código"
                        )
                    )
                }

                val fechaAnt = original.fechaVencimiento?.let { utilidades.formatearFecha(it) }
                val fechaNueva = datos.fechaVencimiento?.let { utilidades.formatearFecha(it) }
                if (fechaAnt != fechaNueva) {
                    items.add(
                        ItemResumen(
                            Icons.Default.CalendarToday,
                            "Vencimiento",
                            fechaAnt ?: "Sin fecha",
                            fechaNueva ?: "Sin fecha"
                        )
                    )
                }

                if (datos.seCambioImagen) {
                    if (datos.uriImagen == null) {
                        items.add(
                            ItemResumen(
                                icono = Icons.Default.DeleteForever,
                                titulo = "Imagen",
                                valorOriginal = "Con imagen",
                                valorNuevo = "Eliminada (Quedará sin foto)",
                                esDestacado = true
                            )
                        )
                    } else {
                        items.add(
                            ItemResumen(
                                icono = Icons.Default.Image,
                                titulo = "Imagen",
                                valorOriginal = "Foto anterior",
                                valorNuevo = "Nueva foto seleccionada",
                                esDestacado = false
                            )
                        )
                    }
                }
        }

        if (items.isEmpty()) {
            _estado.value = EstadoInventario.Error("No has realizado cambios")
            return
        }

        _listaCambios.value = items
        _mostrarDialogoConfirmacion.value = true
    }

    private fun guardarProductoNuevo(datos: FormularioProductoState, cat: String, cod: String, cantOf: Double, precOf: Double) {
        _estado.value = EstadoInventario.Cargando
        viewModelScope.launch {
            try {
                var imagenBytes: ByteArray? = null

                if (datos.uriImagen != null) {
                    try {
                        context.contentResolver.openInputStream(datos.uriImagen)?.use {
                            imagenBytes = it.readBytes()
                        }
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }

                val lotesParaCrear = datos.lotes.filter { it.cantidad > 0 }

                val resultado = repositorio.crearProducto(
                    nombre = datos.nombre,
                    categoria = cat,
                    precioVenta = datos.precioVenta.toDoubleOrNull() ?: 0.0,
                    precioCompra = datos.precioCompra.toDoubleOrNull() ?: 0.0,
                    lotes = lotesParaCrear,
                    tipoUnidad = datos.tipoUnidad,
                    codigoBarras = cod,
                    cantidadOferta = cantOf,
                    precioOferta = precOf,
                    imagenBytes = imagenBytes
                )

                resultado.fold(
                    onSuccess = {
                        limpiarFormulario()
                        _estado.value = EstadoInventario.Exito("Producto guardado correctamente")
                    },
                    onFailure = { _estado.value = EstadoInventario.Error(it.message ?: "Error al guardar") }
                )
            } catch (e: Exception) {
                _estado.value = EstadoInventario.Error("Error: ${e.message}")
            }
        }
    }

    private fun actualizarProductoExistente(id: String, datos: FormularioProductoState, cat: String, cod: String, cantOf: Double, precOf: Double) {
        _estado.value = EstadoInventario.Cargando
        viewModelScope.launch {
            try {
                var imagenBytes: ByteArray? = null

                if (datos.uriImagen != null && datos.seCambioImagen) {
                    context.contentResolver.openInputStream(datos.uriImagen)?.use {
                        imagenBytes = it.readBytes()
                    }
                }

                val resultado = repositorio.actualizarProducto(
                    id = id,
                    nombre = datos.nombre,
                    categoria = cat,
                    precioVenta = datos.precioVenta.toDoubleOrNull() ?: 0.0,
                    precioCompra = datos.precioCompra.toDoubleOrNull() ?: 0.0,
                    tipoUnidad = datos.tipoUnidad,
                    codigoBarras = cod,
                    cantidadOferta = cantOf,
                    precioOferta = precOf,
                    imagenBytes = imagenBytes,
                    mantieneImagenActual = !datos.seCambioImagen && datos.uriImagen != null
                )

                if (resultado.isFailure) {
                    _estado.value = EstadoInventario.Error(resultado.exceptionOrNull()?.message ?: "Error al actualizar")
                    return@launch
                }

                // Agregar lotes nuevos y manejar errores
                val lotesNuevos = datos.lotes.filter { it.esNuevo && it.cantidad > 0 }
                Log.d("BODEGA_DEBUG", "=== AGREGANDO LOTES NUEVOS ===")
                Log.d("BODEGA_DEBUG", "Total lotes en formulario: ${datos.lotes.size}")
                Log.d("BODEGA_DEBUG", "Lotes nuevos a agregar: ${lotesNuevos.size}")
                lotesNuevos.forEach { l ->
                    Log.d("BODEGA_DEBUG", "  -> Lote nuevo: idTemp=${l.idTemp}, cantidad=${l.cantidad}, esNuevo=${l.esNuevo}")
                }

                var erroresLotes = 0
                lotesNuevos.forEach { loteUi ->
                    Log.d("BODEGA_DEBUG", "Llamando repositorio.agregarLote para cantidad=${loteUi.cantidad}")
                    val resultadoLote = repositorio.agregarLote(id, loteUi.cantidad, loteUi.fechaVencimiento)
                    if (resultadoLote.isFailure) {
                        Log.e("BODEGA_DEBUG", "Error al agregar lote: ${resultadoLote.exceptionOrNull()?.message}")
                        erroresLotes++
                    } else {
                        Log.d("BODEGA_DEBUG", "Lote agregado exitosamente: ${resultadoLote.getOrNull()}")
                    }
                }

                limpiarFormulario()
                if (erroresLotes > 0) {
                    _estado.value = EstadoInventario.Exito("Actualizado, pero $erroresLotes lote(s) no se guardaron correctamente")
                } else {
                    _estado.value = EstadoInventario.Exito("Actualizado correctamente")
                }
            } catch (e: Exception) {
                _estado.value = EstadoInventario.Error(e.message ?: "Error desconocido")
            }
        }
    }

    fun cerrarDialogoConfirmacion() {
        _mostrarDialogoConfirmacion.value = false
    }

    fun confirmarGuardadoDefinitivo() {
        _mostrarDialogoConfirmacion.value = false
        val datos = _formState.value

        val categoriaFinal = datos.categoria.ifBlank { "Sin categoría" }
        val codigoFinal = if (datos.esSinCodigo) {
            utilidades.generarCodigoInterno(datos.nombre)
        } else {
            datos.codigoBarras
        }

        val cantOferta = datos.cantidadOferta.toDoubleOrNull() ?: 0.0
        val precOferta = datos.precioOferta.toDoubleOrNull() ?: 0.0

        if (productoCargadoId == null) {
            guardarProductoNuevo(datos, categoriaFinal, codigoFinal, cantOferta, precOferta)
        } else {
            actualizarProductoExistente(productoCargadoId!!, datos, categoriaFinal, codigoFinal, cantOferta, precOferta)
        }
    }

    fun eliminarProducto(id: String) {
        viewModelScope.launch {
            repositorio.eliminarProducto(id)
        }
    }

    fun restaurarProducto(id: String) {
        viewModelScope.launch {
            val resultado = repositorio.restaurarProducto(id)
            resultado.fold(
                onSuccess = {
                    Log.e("BODEGA_DEBUG", "Rest: Restauración exitosa")
                },
                onFailure = {
                    _estado.value = EstadoInventario.Error("Error al restaurar: ${it.message}")
                }
            )
        }
    }



    fun resetearEstado() {
        _estado.value = EstadoInventario.Inactivo
    }
}