package com.bodegaflorian.app.inventario.data.repositorio

import android.util.Log
import android.util.Log.d
import com.bodegaflorian.app.auth.util.NetworkMonitor
import com.bodegaflorian.app.inventario.data.dataSource.InventarioRemoteDataSource
import com.bodegaflorian.app.inventario.data.dataSource.InventarioStorageDataSource
import com.bodegaflorian.app.inventario.data.local.CategoriaDao
import com.bodegaflorian.app.inventario.data.local.LoteDao
import com.bodegaflorian.app.inventario.data.local.ProductoDao
import com.bodegaflorian.app.inventario.data.local.entidad.LoteLocal
import com.bodegaflorian.app.inventario.data.modelo.CategoriaDto
import com.bodegaflorian.app.inventario.data.local.entidad.ProductoLocal
import com.bodegaflorian.app.inventario.data.local.entidad.TipoUnidad
import com.bodegaflorian.app.inventario.data.modelo.LoteDto
import com.bodegaflorian.app.inventario.data.modelo.ProductoDto
import com.bodegaflorian.app.inventario.ui.LoteUiState
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.realtime.PostgresAction
import io.github.jan.supabase.realtime.decodeRecord
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.Flow
import java.util.UUID
import javax.inject.Inject

class RepositorioInventario @Inject constructor(
    private val productoDao: ProductoDao,
    categoriaDao: CategoriaDao,
    private val loteDao: LoteDao,
    private val remoteDataSource: InventarioRemoteDataSource,
    private val storageDataSource: InventarioStorageDataSource,
    private val networkMonitor: NetworkMonitor,
    private val supabaseClient: SupabaseClient
) {

    private var jobRealtime: Job? = null

    private val scopeRepositorio = CoroutineScope(Dispatchers.IO)

    val productos: Flow<List<ProductoLocal>> = productoDao.obtenerProductosFlow()
    val papelera: Flow<List<ProductoLocal>> = productoDao.obtenerProductosEliminadosFlow()
    val categorias: Flow<List<CategoriaDto>> = categoriaDao.obtenerCategorias()

    suspend fun sincronizarProductos(): Result<String> = withContext(Dispatchers.IO) {
        if (!networkMonitor.hayInternet()) return@withContext Result.success("Offline")
        try {
            d("BODEGA_DEBUG", "=== SINCRONIZANDO PRODUCTOS Y LOTES ===")
            val productosRemotos = remoteDataSource.obtenerProductos()
            d("BODEGA_DEBUG", "SYNC: Productos remotos obtenidos: ${productosRemotos.size}")
            val productosLocales = productosRemotos.map { dto ->
                var ruta = productoDao.obtenerProductoPorId(dto.id)?.rutaImagenLocal
                if (ruta == null && dto.imagenUrl != null) {
                    ruta = storageDataSource.descargarImagen(dto.imagenUrl)
                }
                mapearDtoALocal(dto).copy(rutaImagenLocal = ruta)
            }
            productoDao.guardarListaProductos(productosLocales)
            d("BODEGA_DEBUG", "SYNC: Productos guardados en Room")

            val lotesRemotos = remoteDataSource.obtenerLotes()
            d("BODEGA_DEBUG", "SYNC: Lotes remotos obtenidos de Supabase: ${lotesRemotos.size}")
            lotesRemotos.forEach { l ->
                d("BODEGA_DEBUG", "SYNC LOTE REMOTO: id=${l.id}, productoId=${l.productoId}, cantidad=${l.cantidad}")
            }

            val lotesLocalesNoSync = loteDao.obtenerLotesNoSincronizados()
            d("BODEGA_DEBUG", "SYNC: Lotes locales NO sincronizados (a preservar): ${lotesLocalesNoSync.size}")
            val idsLotesNoSync = lotesLocalesNoSync.map { it.id }.toSet()

            val lotesParaGuardar = lotesRemotos
                .filter { it.id !in idsLotesNoSync }
                .map { mapearLoteDtoALocal(it) }

            d("BODEGA_DEBUG", "SYNC: Lotes remotos a guardar (excluyendo pendientes): ${lotesParaGuardar.size}")
            loteDao.guardarLotes(lotesParaGuardar)
            d("BODEGA_DEBUG", "SYNC: Lotes guardados en Room: ${lotesParaGuardar.size}")
            Result.success("Sync completa")
        } catch (e: Exception) {
            Log.e("BODEGA_DEBUG", "SYNC ERROR: ${e.message}")
            Result.failure(e)
        }
    }

    suspend fun crearProducto(
        nombre: String,
        categoria: String,
        precioVenta: Double,
        precioCompra: Double,
        lotes: List<LoteUiState>,
        tipoUnidad: String,
        codigoBarras: String,
        cantidadOferta: Double,
        precioOferta: Double,
        imagenBytes: ByteArray?
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val idProducto = UUID.randomUUID().toString()
            val nombreArchivo = "$idProducto.jpg"
            var rutaLocal: String? = null
            var bytesFinales = imagenBytes

            if (imagenBytes != null) {
                val res = storageDataSource.procesarImagenLocal(imagenBytes, nombreArchivo)
                rutaLocal = res.first
                bytesFinales = res.second
            }

            val stockTotal = lotes.sumOf { it.cantidad }
            val vencimientoProximo = lotes.mapNotNull { it.fechaVencimiento }.minOrNull()

            val nuevoProducto = ProductoLocal(
                id = idProducto,
                nombre = nombre,
                categoria = categoria,
                precioVenta = precioVenta,
                precioCompra = precioCompra,
                stock = stockTotal,
                tipoUnidad = tipoUnidad,
                codigoBarras = codigoBarras,
                fechaVencimiento = vencimientoProximo,
                cantidadOferta = cantidadOferta,
                precioOferta = precioOferta,
                imagenUrl = null,
                rutaImagenLocal = rutaLocal,
                sincronizado = false,
                eliminado = false
            )
            productoDao.guardarProducto(nuevoProducto)
            d("BODEGA_DEBUG", "=== CREAR PRODUCTO: Guardando lotes en Room ===")

            val lotesLocalesParaSubir = mutableListOf<LoteLocal>()
            val timestampIngreso = System.currentTimeMillis()

            lotes.filter { it.cantidad > 0 }.forEach { loteUi ->
                val idLote = UUID.randomUUID().toString()
                d("BODEGA_DEBUG", "CREAR PRODUCTO: Creando lote local id=$idLote, cantidad=${loteUi.cantidad}")
                val loteLocal = LoteLocal(
                    id = idLote,
                    productoId = idProducto,
                    cantidad = loteUi.cantidad,
                    fechaVencimiento = loteUi.fechaVencimiento,
                    fechaIngreso = timestampIngreso,
                    sincronizado = false
                )
                loteDao.guardarLote(loteLocal)
                d("BODEGA_DEBUG", "CREAR PRODUCTO: Lote guardado en Room")
                lotesLocalesParaSubir.add(loteLocal)
            }

            val lotesVerificacion = loteDao.obtenerLotesPorProducto(idProducto)
            d("BODEGA_DEBUG", "CREAR PRODUCTO: Verificación - Lotes en Room para producto $idProducto: ${lotesVerificacion.size}")
            lotesVerificacion.forEach { l ->
                d("BODEGA_DEBUG", "CREAR PRODUCTO:   -> id=${l.id}, cantidad=${l.cantidad}, sincronizado=${l.sincronizado}")
            }

            if (networkMonitor.hayInternet()) {
                var urlImagen: String? = null
                if (bytesFinales != null) {
                    urlImagen = storageDataSource.subirImagen(nombreArchivo, bytesFinales)
                }
                val productoDto = ProductoDto(
                    id = idProducto,
                    nombre = nombre,
                    categoria = categoria,
                    precioVenta = precioVenta,
                    precioCompra = precioCompra,
                    stock = 0.0,
                    tipoUnidad = tipoUnidad,
                    codigoBarras = codigoBarras,
                    fechaVencimiento = vencimientoProximo,
                    cantidadOferta = cantidadOferta,
                    precioOferta = precioOferta,
                    imagenUrl = urlImagen,
                    usuarioCorreo = supabaseClient.auth.currentUserOrNull()?.email
                )

                try {
                    remoteDataSource.crearProducto(productoDto)

                    lotesLocalesParaSubir.forEach { local ->
                        val dto = LoteDto(
                            id = local.id,
                            productoId = idProducto,
                            cantidad = local.cantidad,
                            fechaVencimiento = local.fechaVencimiento,
                            fechaIngreso = local.fechaIngreso
                        )
                        remoteDataSource.crearLote(dto)

                        loteDao.guardarLote(local.copy(sincronizado = true))
                    }
                    productoDao.guardarProducto(nuevoProducto.copy(imagenUrl = urlImagen, sincronizado = true))
                    Result.success("Creado y subido")
                } catch (e: Exception) {
                    val mensajeError = e.message ?: ""
                    if (mensajeError.contains("23505") || mensajeError.contains("unique constraint") || mensajeError.contains(
                            "duplicate key"
                        )
                    ) {
                        return@withContext Result.failure(Exception("Error: Ya existe un producto con el código $codigoBarras"))
                    }
                    throw e
                }
            } else {
                Result.success("Guardado offline")
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun actualizarProducto(
        id: String,
        nombre: String,
        categoria: String,
        precioVenta: Double,
        precioCompra: Double,
        tipoUnidad: String,
        codigoBarras: String,
        cantidadOferta: Double,
        precioOferta: Double,
        imagenBytes: ByteArray?,
        mantieneImagenActual: Boolean
    ): Result<String> = withContext(Dispatchers.IO) {
        val productoOriginal = productoDao.obtenerProductoPorId(id)
            ?: return@withContext Result.failure(Exception("No existe el producto"))
        try {
            var rutaLocal = productoOriginal.rutaImagenLocal
            var urlImagen = productoOriginal.imagenUrl
            var bytesFinales = imagenBytes

            if (imagenBytes != null) {
                storageDataSource.eliminarImagenLocal(productoOriginal.rutaImagenLocal)
                val timestamp = System.currentTimeMillis()
                val nombreArchivo = "${id}_$timestamp.jpg"
                val res = storageDataSource.procesarImagenLocal(imagenBytes, nombreArchivo)
                rutaLocal = res.first
                bytesFinales = res.second
            } else if (!mantieneImagenActual) {
                storageDataSource.eliminarImagenLocal(productoOriginal.rutaImagenLocal)
                rutaLocal = null
                urlImagen = null
            }

            val productoEditado = productoOriginal.copy(
                nombre = nombre,
                categoria = categoria,
                precioVenta = precioVenta,
                precioCompra = precioCompra,
                tipoUnidad = tipoUnidad,
                codigoBarras = codigoBarras,
                cantidadOferta = cantidadOferta,
                precioOferta = precioOferta,
                imagenUrl = urlImagen,
                rutaImagenLocal = rutaLocal,
                sincronizado = false
            )
            productoDao.guardarProducto(productoEditado)

            if (networkMonitor.hayInternet()) {
                if (bytesFinales != null) {
                    storageDataSource.eliminarImagenNube(productoOriginal.imagenUrl)
                    val nombreCloud = rutaLocal!!.substringAfterLast("/")
                    urlImagen = storageDataSource.subirImagen(nombreCloud, bytesFinales)
                } else if (!mantieneImagenActual) {
                    if (productoOriginal.imagenUrl != null) storageDataSource.eliminarImagenNube(productoOriginal.imagenUrl)
                }

                val cambios = mutableMapOf<String, Any?>()

                if (productoOriginal.nombre != nombre) cambios["nombre"] = nombre
                if (productoOriginal.categoria != categoria) cambios["categoria"] = categoria
                if (productoOriginal.precioVenta != precioVenta) cambios["precio_venta"] = precioVenta
                if (productoOriginal.precioCompra != precioCompra) cambios["precio_compra"] = precioCompra
                if (productoOriginal.tipoUnidad != tipoUnidad) cambios["tipo_unidad"] = tipoUnidad
                if (productoOriginal.codigoBarras != codigoBarras) cambios["codigo_barras"] = codigoBarras
                if (productoOriginal.imagenUrl != urlImagen) cambios["imagen_url"] = urlImagen
                if (productoOriginal.cantidadOferta != cantidadOferta) cambios["cantidad_oferta"] = cantidadOferta
                if (productoOriginal.precioOferta != precioOferta) cambios["precio_oferta"] = precioOferta

                if (cambios.isNotEmpty()) {
                    try {
                        d("BODEGA_DEBUG", "REPO: Enviando PATCH parcial: $cambios")
                        remoteDataSource.actualizarProductoParcial(id, cambios)
                    } catch (e: Exception) {
                        val msg = e.message ?: ""

                        if (msg.contains("23505") || msg.contains("unique constraint")) {
                            Log.w("BODEGA_DEBUG", "REPO: Conflicto de duplicado. Revirtiendo cambios locales.")
                            productoDao.guardarProducto(productoOriginal)
                            if (bytesFinales != null && rutaLocal != null && rutaLocal != productoOriginal.rutaImagenLocal) {
                                storageDataSource.eliminarImagenLocal(rutaLocal)
                            }
                            return@withContext Result.failure(Exception("Advertencia: El código de barras ya pertenece a otro producto."))
                        }
                        throw e
                    }
                }
                productoDao.guardarProducto(productoEditado.copy(imagenUrl = urlImagen, sincronizado = true))
                if (bytesFinales != null && productoOriginal.rutaImagenLocal != null) {
                    storageDataSource.eliminarImagenLocal(productoOriginal.rutaImagenLocal)
                }
                Result.success("Actualizado y sincronizado")
            } else {
                Result.success("Actualizado offline")
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun agregarLote(
        productoId: String,
        cantidad: Double,
        fechaVencimiento: Long?
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val idLote = UUID.randomUUID().toString()
            val fechaIngreso = System.currentTimeMillis()

            d("BODEGA_DEBUG", "=== AGREGAR LOTE INICIADO ===")
            d("BODEGA_DEBUG", "Lote ID: $idLote")
            d("BODEGA_DEBUG", "Producto ID: $productoId")
            d("BODEGA_DEBUG", "Cantidad: $cantidad")
            d("BODEGA_DEBUG", "Fecha Vencimiento: $fechaVencimiento")
            d("BODEGA_DEBUG", "Fecha Ingreso: $fechaIngreso")

            val nuevoLote = LoteLocal(
                id = idLote,
                productoId = productoId,
                cantidad = cantidad,
                fechaVencimiento = fechaVencimiento,
                fechaIngreso = System.currentTimeMillis(),
                sincronizado = false
            )

            d("BODEGA_DEBUG", "ROOM: Intentando guardar lote local...")
            loteDao.guardarLote(nuevoLote)
            d("BODEGA_DEBUG", "ROOM: Lote guardado exitosamente en Room")

            val lotesEnRoom = loteDao.obtenerLotesPorProducto(productoId)
            d("BODEGA_DEBUG", "ROOM: Total lotes del producto en Room: ${lotesEnRoom.size}")
            lotesEnRoom.forEach { l ->
                d("BODEGA_DEBUG", "ROOM: - Lote ${l.id}, cantidad=${l.cantidad}, sincronizado=${l.sincronizado}")
            }

            actualizarStockLocal(productoId)

            if (networkMonitor.hayInternet()) {
                d("BODEGA_DEBUG", "SUPABASE: Hay internet, intentando subir a Supabase...")
                val dto = LoteDto(
                    id = idLote,
                    productoId = productoId,
                    cantidad = cantidad,
                    fechaVencimiento = fechaVencimiento,
                    fechaIngreso = fechaIngreso
                )
                d("BODEGA_DEBUG", "SUPABASE: DTO creado - id=${dto.id}, productoId=${dto.productoId}")

                try {
                    remoteDataSource.crearLote(dto)
                    d("BODEGA_DEBUG", "SUPABASE: Lote subido exitosamente")

                    loteDao.guardarLote(nuevoLote.copy(sincronizado = true))
                    d("BODEGA_DEBUG", "ROOM: Lote marcado como sincronizado")

                    Result.success("Lote agregado y subido")
                } catch (e: Exception) {
                    Log.e("BODEGA_DEBUG", "SUPABASE: Error al subir lote: ${e.message}")
                    Log.e("BODEGA_DEBUG", "SUPABASE: Stack trace: ${e.stackTraceToString()}")
                    Result.success("Lote guardado localmente, error al subir: ${e.message}")
                }
            } else {
                d("BODEGA_DEBUG", "SIN INTERNET: Lote guardado solo localmente")
                Result.success("Lote agregado offline")
            }
        } catch (e: Exception) {
            Log.e("BODEGA_DEBUG", "ERROR GENERAL en agregarLote: ${e.message}")
            Log.e("BODEGA_DEBUG", "Stack trace: ${e.stackTraceToString()}")
            Result.failure(e)
        }
    }

    suspend fun eliminarLote(loteId: String): Result<String> = withContext(Dispatchers.IO) {
        try {
            val lote = loteDao.obtenerLotePorId(loteId)
                ?: return@withContext Result.failure(Exception("Lote no encontrado"))

            d("BODEGA_DEBUG", "=== ELIMINAR LOTE (FÍSICO) INICIADO ===")
            d("BODEGA_DEBUG", "Lote ID: $loteId")
            d("BODEGA_DEBUG", "Producto ID: ${lote.productoId}")

            val productoId = lote.productoId

            if (networkMonitor.hayInternet()) {
                loteDao.eliminarLoteFisico(loteId)
                d("BODEGA_DEBUG", "ROOM: Lote eliminado físicamente")

                actualizarStockLocal(productoId)

                try {
                    remoteDataSource.eliminarLoteFisico(loteId)
                    d("BODEGA_DEBUG", "SUPABASE: Lote eliminado físicamente")
                    Result.success("Lote eliminado")
                } catch (e: Exception) {
                    Log.e("BODEGA_DEBUG", "SUPABASE: Error al eliminar lote: ${e.message}")
                    loteDao.guardarLote(lote.copy(eliminado = true, cantidad = 0.0, sincronizado = false))
                    Result.success("Lote eliminado localmente, pendiente de sincronización en nube")
                }
            } else {
                loteDao.marcarLoteComoEliminado(loteId)
                d("BODEGA_DEBUG", "ROOM: Lote marcado como eliminado (pendiente de sync)")

                actualizarStockLocal(productoId)

                d("BODEGA_DEBUG", "SIN INTERNET: Lote marcado para eliminación offline")
                Result.success("Lote eliminado offline")
            }
        } catch (e: Exception) {
            Log.e("BODEGA_DEBUG", "ERROR GENERAL en eliminarLote: ${e.message}")
            Result.failure(e)
        }
    }

    suspend fun obtenerTodosLotesDeProducto(productoId: String): List<LoteLocal> {
        val lotes = loteDao.obtenerTodosLotesPorProducto(productoId)
        d("BODEGA_DEBUG", "obtenerTodosLotesDeProducto($productoId) - Encontrados: ${lotes.size}")
        lotes.forEach { l ->
            d("BODEGA_DEBUG", "  -> Lote: id=${l.id}, cantidad=${l.cantidad}, eliminado=${l.eliminado}")
        }
        return lotes
    }

    private suspend fun actualizarStockLocal(productoId: String) {
        d("BODEGA_DEBUG", "actualizarStockLocal() - Producto: $productoId")

        eliminarLotesVacios(productoId)

        val lotes = loteDao.obtenerLotesPorProducto(productoId)
        d("BODEGA_DEBUG", "actualizarStockLocal() - Lotes encontrados: ${lotes.size}")
        lotes.forEach { l ->
            d("BODEGA_DEBUG", "  -> Lote ${l.id}: cantidad=${l.cantidad}, eliminado=${l.eliminado}")
        }
        val sumaStock = lotes.sumOf { it.cantidad }
        val minFecha = lotes.mapNotNull { it.fechaVencimiento }.minOrNull()
        d("BODEGA_DEBUG", "actualizarStockLocal() - Stock calculado: $sumaStock")

        val producto = productoDao.obtenerProductoPorId(productoId)
        producto?.let {
            d("BODEGA_DEBUG", "actualizarStockLocal() - Actualizando producto con stock=$sumaStock")
            productoDao.guardarProducto(it.copy(stock = sumaStock, fechaVencimiento = minFecha))
        }
    }

    suspend fun eliminarProducto(id: String): Result<String> = withContext(Dispatchers.IO) {
        try {
            val producto = productoDao.obtenerProductoPorId(id) ?: return@withContext Result.success("No existe")
            productoDao.marcarComoEliminado(id)

            if (networkMonitor.hayInternet()) {
                storageDataSource.eliminarImagenNube(producto.imagenUrl)
                remoteDataSource.eliminarProducto(id)
                productoDao.guardarProducto(
                    producto.copy(
                        eliminado = true,
                        sincronizado = true,
                        imagenUrl = null
                    )
                )
                Result.success("Eliminado completo (Imagen local conservada)")
            } else {
                Result.success("Eliminado offline")
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun restaurarProducto(id: String): Result<String> = withContext(Dispatchers.IO) {
        d("BODEGA_DEBUG", "REPO: Iniciando restauración para ID: $id")
        try {
            val productoLocal = productoDao.obtenerProductoPorId(id)
                ?: return@withContext Result.failure(Exception("Producto no encontrado en local"))

            productoDao.restaurarProducto(id)

            if (networkMonitor.hayInternet()) {
                val nuevaUrlNube = if (productoLocal.rutaImagenLocal != null) {
                    storageDataSource.subirImagenDesdeRuta(productoLocal.rutaImagenLocal)
                } else {
                    productoLocal.imagenUrl
                }

                remoteDataSource.restaurarProducto(id, nuevaUrlNube)

                productoDao.guardarProducto(
                    productoLocal.copy(
                        sincronizado = true,
                        imagenUrl = nuevaUrlNube,
                        eliminado = false
                    )
                )
                Result.success("Restaurado sync")
            } else {
                d("BODEGA_DEBUG", "REPO: Sin internet. Restauración guardada localmente para sync futura.")
                Result.success("Restaurado offline")
            }
        } catch (e: Exception) {
            Log.e("BODEGA_DEBUG", "REPO: Excepción al restaurar", e)
            Result.failure(e)
        }
    }

    fun suscribirseACambiosRealtime() {

        if(jobRealtime?.isActive == true){
            d("BODEGA_DEBUG", "Realtime ya estaba activo. Omitiendo.")
            return
        }

        d("BODEGA_DEBUG", "REPO: Iniciando suscripción a cambios Realtime...")
        jobRealtime = scopeRepositorio.launch {
            supervisorScope {
                launch {
                    while (isActive) {
                        try {
                            if (networkMonitor.hayInternet()) subirCambiosPendientes()
                        } catch (e: Exception) {
                            if (e is CancellationException) throw e
                            Log.e("BODEGA_DEBUG", "SYNC: Error subiendo pendientes", e)
                        }
                        delay(10000)
                    }
                }
                launch {
                    while (isActive) {
                        if (!networkMonitor.hayInternet()) {
                            delay(5000)
                            continue
                        }
                        try {
                            remoteDataSource.obtenerFlujoRealtime().collect { cambio ->
                                when (cambio) {
                                    is PostgresAction.Insert -> {
                                        val dto = cambio.decodeRecord<ProductoDto>()
                                        if (!dto.eliminado && productoDao.obtenerProductoPorId(dto.id) == null) {
                                            productoDao.guardarProducto(mapearDtoALocal(dto))
                                            dto.imagenUrl?.let { descargarImagenAsync(dto) }
                                        }
                                    }

                                    is PostgresAction.Update -> {
                                        val dto = cambio.decodeRecord<ProductoDto>()
                                        val local = productoDao.obtenerProductoPorId(dto.id)

                                        d(
                                            "BODEGA_DEBUG",
                                            "REALTIME: UPDATE recibido. Remoto eliminado=${dto.eliminado}"
                                        )

                                        if (dto.eliminado) {
                                            local?.let {
                                                if (!it.sincronizado) {
                                                    Log.w(
                                                        "BODEGA_DEBUG",
                                                        "REALTIME. Ignorando borrado remoto porque tengo cambios pendientes locales."
                                                    )
                                                    return@let
                                                }

                                                if (!it.eliminado) {
                                                    d("BODEGA_DEBUG", "REALTIME: Aplicando borrado remoto.")
                                                    productoDao.guardarProducto(
                                                        it.copy(
                                                            eliminado = true,
                                                            sincronizado = true,
                                                            imagenUrl = null
                                                        )
                                                    )
                                                }
                                            }
                                        } else {
                                            var rutaFinal = local?.rutaImagenLocal

                                            if (dto.imagenUrl == null) {
                                                if (rutaFinal != null) {
                                                    d(
                                                        "BODEGA_DEBUG",
                                                        "REALTIME: Imagen eliminada remotamente. Borrando local."
                                                    )
                                                    storageDataSource.eliminarImagenLocal(rutaFinal)
                                                }
                                                rutaFinal = null
                                            } else if (local?.imagenUrl != dto.imagenUrl) {
                                                d("BODEGA_DEBUG", "REALTIME: Imagen cambió. Iniciando descarga.")
                                                descargarImagenAsync(dto)
                                            }

                                            productoDao.guardarProducto(
                                                mapearDtoALocal(dto).copy(
                                                    rutaImagenLocal = rutaFinal
                                                )
                                            )
                                        }
                                    }

                                    is PostgresAction.Delete -> {
                                        val id = cambio.oldRecord["id"]?.toString()?.replace("\"", "")
                                        id?.let {
                                            val p = productoDao.obtenerProductoPorId(it)
                                            storageDataSource.eliminarImagenLocal(p?.rutaImagenLocal)
                                            productoDao.eliminarProducto(it)
                                        }
                                    }

                                    else -> {}
                                }
                            }
                        } catch (e: Exception) {
                            if (e is CancellationException) {
                                throw e
                            }
                            Log.e("BODEGA_DEBUG", "REALTIME: Error en flujo", e)
                            delay(5000)
                        }
                    }
                }

                launch {
                    while (isActive) {
                        if (!networkMonitor.hayInternet()) {
                            delay(5000)
                            continue
                        }
                        try {
                            remoteDataSource.obtenerFlujoRealtimeLotes().collect { cambio ->
                                when (cambio) {
                                    is PostgresAction.Insert -> {
                                        val dto = cambio.decodeRecord<LoteDto>()
                                        val loteExistente = loteDao.obtenerLotePorId(dto.id)

                                        d("BODEGA_DEBUG", "REALTIME LOTES: INSERT recibido. Lote id=${dto.id}, productoId=${dto.productoId}")

                                        if (loteExistente == null) {
                                            d("BODEGA_DEBUG", "REALTIME LOTES: Guardando lote nuevo en Room")
                                            loteDao.guardarLote(mapearLoteDtoALocal(dto))
                                            actualizarStockLocal(dto.productoId)
                                        } else {
                                            d("BODEGA_DEBUG", "REALTIME LOTES: Lote ya existe localmente, marcando como sincronizado")
                                            if (!loteExistente.sincronizado) {
                                                loteDao.guardarLote(loteExistente.copy(sincronizado = true))
                                            }
                                        }
                                    }

                                    is PostgresAction.Update -> {
                                        val dto = cambio.decodeRecord<LoteDto>()
                                        val local = loteDao.obtenerLotePorId(dto.id)

                                        d("BODEGA_DEBUG", "REALTIME LOTES: UPDATE recibido. Lote id=${dto.id}, cantidad=${dto.cantidad}")

                                        if (local != null) {
                                            if (!local.sincronizado) {
                                                d("BODEGA_DEBUG", "REALTIME LOTES: Ignorando UPDATE porque tenemos cambios locales pendientes")
                                                return@collect
                                            }
                                        }

                                        loteDao.guardarLote(mapearLoteDtoALocal(dto))
                                        actualizarStockLocal(dto.productoId)
                                        d("BODEGA_DEBUG", "REALTIME LOTES: Lote actualizado en Room")
                                    }

                                    is PostgresAction.Delete -> {
                                        val id = cambio.oldRecord["id"]?.toString()?.replace("\"", "")
                                        val productoId = cambio.oldRecord["producto_id"]?.toString()?.replace("\"", "")

                                        d("BODEGA_DEBUG", "REALTIME LOTES: DELETE recibido. Lote id=$id")

                                        id?.let {
                                            val local = loteDao.obtenerLotePorId(it)
                                            if (local != null && local.sincronizado) {
                                                loteDao.eliminarLoteFisico(it)
                                                productoId?.let { pid -> actualizarStockLocal(pid) }
                                                d("BODEGA_DEBUG", "REALTIME LOTES: Lote eliminado de Room")
                                            }
                                        }
                                    }

                                    else -> {}
                                }
                            }
                        } catch (e: Exception) {
                            if (e is CancellationException) {
                                throw e
                            }
                            Log.e("BODEGA_DEBUG", "REALTIME LOTES: Error en flujo", e)
                            delay(5000)
                        }
                    }
                }
            }
        }
    }

    private suspend fun subirCambiosPendientes() {
        val pendientes = productoDao.obtenerProductosNoSincronizados()
        if (pendientes.isNotEmpty()) d("BODEGA_DEBUG", "SYNC: Subiendo ${pendientes.size} pendientes...")

        pendientes.forEach { local ->
            try {
                if (local.eliminado) {
                    storageDataSource.eliminarImagenNube(local.imagenUrl)
                    remoteDataSource.eliminarProducto(local.id)
                    productoDao.guardarProducto(local.copy(sincronizado = true, imagenUrl = null))
                } else {
                    var urlFinal = local.imagenUrl
                    if (local.rutaImagenLocal != null && (local.imagenUrl == null || !local.imagenUrl.contains("supa"))) {
                        urlFinal = storageDataSource.subirImagenDesdeRuta(local.rutaImagenLocal)
                    }

                    d("BODEGA_DEBUG", "SYNC: Procesando pendiente ID: ${local.id}. Intentando CREACIÓN...")

                    val dto = ProductoDto(
                        id = local.id,
                        nombre = local.nombre,
                        categoria = local.categoria,
                        precioVenta = local.precioVenta,
                        precioCompra = local.precioCompra,
                        stock = 0.0,
                        tipoUnidad = local.tipoUnidad,
                        cantidadOferta = local.cantidadOferta,
                        precioOferta = local.precioOferta,
                        codigoBarras = local.codigoBarras,
                        fechaVencimiento = null,
                        imagenUrl = urlFinal,
                        usuarioCorreo = supabaseClient.auth.currentUserOrNull()?.email,
                        eliminado = false
                    )

                    try {
                        remoteDataSource.crearProducto(dto)
                        productoDao.guardarProducto(local.copy(sincronizado = true, imagenUrl = urlFinal))

                    } catch (e: Exception) {
                        val msg = e.message ?: ""

                        if (msg.contains("23505") || msg.contains("duplicate key") || msg.contains("unique constraint")) {

                            d("SYNC", "El producto ya existe (Es edición o restauración). Cambiando a UPDATE...")

                            val mapaCambios = mapOf(
                                "nombre" to local.nombre,
                                "categoria" to local.categoria,
                                "precio_venta" to local.precioVenta,
                                "precio_compra" to local.precioCompra,
                                "tipo_unidad" to local.tipoUnidad,
                                "cantidad_oferta" to local.cantidadOferta,
                                "precio_oferta" to local.precioOferta,
                                "codigo_barras" to local.codigoBarras,
                                "imagen_url" to urlFinal,
                                "eliminado" to false
                            )

                            remoteDataSource.actualizarProductoParcial(local.id, mapaCambios)
                            productoDao.guardarProducto(local.copy(sincronizado = true, imagenUrl = urlFinal))

                        } else {
                            throw e
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e("SYNC", "Error pendiente ${local.id}", e)
            }
        }

        val lotesPendientes = loteDao.obtenerLotesNoSincronizados()
        if (lotesPendientes.isNotEmpty()) d("BODEGA_DEBUG", "SYNC: Subiendo ${lotesPendientes.size} lotes pendientes...")

        lotesPendientes.forEach { local ->
            try {
                if(local.eliminado){
                    // Eliminar FÍSICAMENTE de Supabase y luego de Room
                    remoteDataSource.eliminarLoteFisico(local.id)
                    loteDao.eliminarLoteFisico(local.id)
                    d("BODEGA_DEBUG", "SYNC LOTES: Lote ${local.id} eliminado físicamente de Supabase y Room")
                } else {
                    val dto = LoteDto(
                        id = local.id,
                        productoId = local.productoId,
                        cantidad = local.cantidad,
                        fechaVencimiento = local.fechaVencimiento,
                        fechaIngreso = local.fechaIngreso,
                        eliminado = false
                    )
                    try {
                        remoteDataSource.crearLote(dto)
                    } catch (e: Exception) {
                        val msg = e.message ?: ""
                        if (msg.contains("23505") || msg.contains("duplicate key") || msg.contains("unique constraint")) {
                            d("BODEGA_DEBUG", "SYNC LOTES: Lote ya existe, actualizando con upsert...")
                            remoteDataSource.actualizarLote(dto)
                        } else {
                            throw e
                        }
                    }
                    loteDao.guardarLote(local.copy(sincronizado = true))
                }
            } catch (e: Exception){
                Log.e("SYNC", "Error lote ${local.id}", e)
            }
        }
        d("BODEGA_DEBUG", "SYNC: Lotes sincronizados. El stock se actualiza automáticamente via triggers en Supabase.")
    }

    private fun mapearDtoALocal(dto: ProductoDto): ProductoLocal {
        return ProductoLocal(
            id = dto.id,
            nombre = dto.nombre,
            categoria = dto.categoria,
            precioVenta = dto.precioVenta,
            precioCompra = dto.precioCompra,
            stock = dto.stock,
            tipoUnidad = dto.tipoUnidad ?: TipoUnidad.UNIDAD,
            codigoBarras = dto.codigoBarras,
            fechaVencimiento = dto.fechaVencimiento,
            cantidadOferta = dto.cantidadOferta,
            precioOferta = dto.precioOferta,
            imagenUrl = dto.imagenUrl,
            sincronizado = true,
            eliminado = dto.eliminado
        )
    }

    private fun mapearLoteDtoALocal(dto: LoteDto): LoteLocal {
        return LoteLocal(
            id = dto.id,
            productoId = dto.productoId,
            cantidad = dto.cantidad,
            fechaVencimiento = dto.fechaVencimiento,
            fechaIngreso = dto.fechaIngreso,
            sincronizado = true,
            eliminado = dto.eliminado
        )
    }

    private suspend fun eliminarLotesVacios(productoId: String) {
        val lotesVacios = loteDao.obtenerLotesPorProducto(productoId).filter { it.cantidad <= 0 }

        lotesVacios.forEach { lote ->
            d("BODEGA_DEBUG", "AUTO-DELETE: Eliminando lote vacío ${lote.id} (cantidad=${lote.cantidad})")

            loteDao.eliminarLoteFisico(lote.id)

            if (networkMonitor.hayInternet()) {
                try {
                    remoteDataSource.eliminarLoteFisico(lote.id)
                    d("BODEGA_DEBUG", "AUTO-DELETE: Lote ${lote.id} eliminado de Supabase")
                } catch (e: Exception) {
                    Log.e("BODEGA_DEBUG", "AUTO-DELETE: Error eliminando lote de Supabase: ${e.message}")
                }
            }
        }

        if (lotesVacios.isNotEmpty()) {
            d("BODEGA_DEBUG", "AUTO-DELETE: ${lotesVacios.size} lotes vacíos eliminados del producto $productoId")
        }
    }

    private fun descargarImagenAsync(dto: ProductoDto) {
        CoroutineScope(Dispatchers.IO).launch {
            val ruta = storageDataSource.descargarImagen(dto.imagenUrl!!)
            val local = productoDao.obtenerProductoPorId(dto.id)
            local?.let { productoDao.guardarProducto(it.copy(rutaImagenLocal = ruta)) }
        }
    }

    fun obtenerProductosEnTiempoReal(): Flow<List<ProductoLocal>>{
        return productoDao.obtenerFlujoProductos()
    }

    suspend fun obtenerProductoPorId(id: String): ProductoLocal? {
        return productoDao.obtenerProductoPorId(id)
    }

    fun detenerRealtime() {
        if (jobRealtime != null) {
            d("BODEGA_DEBUG", "REPO: Deteniendo sincronización Realtime global.")
            jobRealtime?.cancel()
            jobRealtime = null
        }
    }
}