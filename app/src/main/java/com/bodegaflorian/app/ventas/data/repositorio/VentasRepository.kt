package com.bodegaflorian.app.ventas.data.repositorio

import android.util.Log
import androidx.room.withTransaction
import com.bodegaflorian.app.auth.data.local.UsuarioDao
import com.bodegaflorian.app.auth.util.NetworkMonitor
import com.bodegaflorian.app.core.data.local.BaseDeDatosApp
import com.bodegaflorian.app.inventario.data.local.LoteDao
import com.bodegaflorian.app.inventario.data.local.ProductoDao
import com.bodegaflorian.app.ventas.data.dataSource.VentasRemoteDataSource
import com.bodegaflorian.app.ventas.data.local.VentasDao
import com.bodegaflorian.app.ventas.data.local.entidad.DetalleVentaLocal
import com.bodegaflorian.app.ventas.data.local.entidad.VentaLocal
import com.bodegaflorian.app.ventas.data.modelo.DetalleVentaDto
import com.bodegaflorian.app.ventas.data.modelo.VentaDto
import com.bodegaflorian.app.ventas.ui.modelo.ItemCarrito
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.realtime.PostgresAction
import io.github.jan.supabase.realtime.decodeRecord
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.UUID
import javax.inject.Inject

class VentasRepository @Inject constructor(
    private val ventasDao: VentasDao,
    private val productoDao: ProductoDao,
    private val loteDao: LoteDao,
    private val usuarioDao: UsuarioDao,
    private val db: BaseDeDatosApp,
    private val supabaseClient: SupabaseClient,
    private val remoteDataSource: VentasRemoteDataSource,
    private val networkMonitor: NetworkMonitor
) {

    private var jobRealtime: Job? = null
    private val scopeRepositorio = CoroutineScope(Dispatchers.IO + SupervisorJob())

    fun obtenerHistorialVentas(): Flow<List<VentaLocal>>{
        return ventasDao.obtenerHistorialVentas()
    }

    suspend fun obtenerDetallesVenta(ventaId: String): List<DetalleVentaLocal>{
        return ventasDao.obtenerDetallesDeVenta(ventaId)
    }

    suspend fun realizarVenta(
        items: List<ItemCarrito>,
        metodoPago: String,
        totalVenta: Double
    ): Result<String> = withContext(Dispatchers.IO) {
        val hayInternet = networkMonitor.hayInternet()
        Log.d("BODEGA_DEBUG", "VENTA: === Iniciando venta ===")
        Log.d("BODEGA_DEBUG", "VENTA: Hay internet: $hayInternet")
        Log.d("BODEGA_DEBUG", "VENTA: Items en carrito: ${items.size}")
        Log.d("BODEGA_DEBUG", "VENTA: Total: $totalVenta")

        try {
            for (item in items) {
                val lotesDisponibles = loteDao.obtenerLotesPorProducto(item.producto.id)
                val stockReal = lotesDisponibles.sumOf { it.cantidad }

                if (stockReal < item.cantidad) {
                    val nombreProducto = item.producto.nombre
                    val stockDisponible = if (item.producto.tipoUnidad == "KILOGRAMO") {
                        String.format(Locale.US, "%.3f", stockReal)
                    } else {
                        stockReal.toInt().toString()
                    }
                    return@withContext Result.failure(
                        Exception("Stock insuficiente para \"$nombreProducto\". Disponible: $stockDisponible")
                    )
                }
            }

            val ventaId = UUID.randomUUID().toString()
            val usuarioActualCorreo = supabaseClient.auth.currentUserOrNull()?.email
            val fechaActual = System.currentTimeMillis()

            var nombreVendedor = "Desconocido"
            if(usuarioActualCorreo != null){
                val usuarioLocal = usuarioDao.obtenerUsuarioPorCorreo(usuarioActualCorreo)
                if(usuarioLocal != null){
                    nombreVendedor = usuarioLocal.nombres.trim().uppercase()
                    if(nombreVendedor.isBlank()){
                        nombreVendedor = usuarioLocal.nombreUsuario
                    }
                    if(nombreVendedor.isBlank()){
                        nombreVendedor = usuarioActualCorreo.substringBefore("@")
                    }
                } else{
                    nombreVendedor = usuarioActualCorreo.substringBefore("@")
                }
            }

            val gananciaCalculada = items.sumOf { item ->
                item.subtotal - (item.producto.precioCompra * item.cantidad)
            }

            val ventaNueva = VentaLocal(
                id = ventaId,
                fecha = fechaActual,
                total = totalVenta,
                metodoPago = metodoPago,
                usuarioCorreo = usuarioActualCorreo,
                sincronizado = false,
                nombreVendedor = nombreVendedor,
                gananciaTotal = gananciaCalculada
            )

            val listaDetalles = items.map { item ->
                DetalleVentaLocal(
                    id = UUID.randomUUID().toString(),
                    ventaId = ventaId,
                    productoId = item.producto.id,
                    nombreProducto = item.producto.nombre,
                    categoria = item.producto.categoria,
                    cantidad = item.cantidad,
                    tipoUnidad = item.producto.tipoUnidad,
                    precioCompra = item.producto.precioCompra,
                    precioUnitario = item.precioUnitario,
                    codigoBarras = item.producto.codigoBarras,
                    subtotal = item.subtotal
                )
            }

            if (hayInternet) {
                Log.d("BODEGA_DEBUG", "VENTA: Hay internet, validando stock en servidor...")

                try {
                    subirVentaASupabase(ventaNueva, listaDetalles)
                    Log.d("BODEGA_DEBUG", "VENTA: Venta aceptada por Supabase (stock validado)")

                    db.withTransaction {
                        ventasDao.registrarTransaccionVenta(
                            ventaNueva.copy(sincronizado = true),
                            listaDetalles
                        )

                        items.forEach { item ->
                            var cantidadRestante = item.cantidad
                            val lotesProducto = loteDao.obtenerLotesPorProducto(item.producto.id)

                            Log.d("VENTAS", "Descontando ${item.cantidad} de ${item.producto.nombre}. Lotes disponibles: ${lotesProducto.size}")

                            for (lote in lotesProducto) {
                                if (cantidadRestante <= 0) break

                                val cantidadADescontar = minOf(cantidadRestante, lote.cantidad)
                                val nuevaCantidadLote = lote.cantidad - cantidadADescontar

                                Log.d("VENTAS", "  Lote ${lote.id}: ${lote.cantidad} -> $nuevaCantidadLote (descontado: $cantidadADescontar)")

                                if (nuevaCantidadLote <= 0) {
                                    loteDao.guardarLote(lote.copy(
                                        cantidad = 0.0,
                                        eliminado = true,
                                        sincronizado = true
                                    ))
                                    Log.d("VENTAS", "  Lote ${lote.id} agotado, marcado como eliminado")
                                } else {
                                    loteDao.guardarLote(lote.copy(
                                        cantidad = nuevaCantidadLote,
                                        sincronizado = true
                                    ))
                                }

                                cantidadRestante -= cantidadADescontar
                            }

                            productoDao.registrarVentaProducto(
                                productoId = item.producto.id,
                                cantidad = item.cantidad,
                                fecha = fechaActual
                            )
                        }
                    }

                    Log.d("BODEGA_DEBUG", "VENTA: Venta $ventaId completada y sincronizada")
                    Result.success("Venta realizada con éxito")

                } catch (e: Exception) {
                    val errorMsg = e.message ?: "Error desconocido"
                    Log.e("BODEGA_DEBUG", "VENTA: Supabase rechazó la venta: $errorMsg", e)

                    // Detectar si es error de stock del trigger
                    if (errorMsg.contains("Stock insuficiente", ignoreCase = true)) {
                        Result.failure(Exception("Stock insuficiente. Otro dispositivo ya realizó esta venta."))
                    } else {
                        Result.failure(Exception("Error al procesar venta: $errorMsg"))
                    }
                }

            } else {
                // SIN INTERNET: Guardar localmente como pendiente
                Log.d("BODEGA_DEBUG", "VENTA: SIN INTERNET - Guardando venta offline...")

                db.withTransaction {
                    for (item in items) {
                        val lotesDisponibles = loteDao.obtenerLotesPorProducto(item.producto.id)
                        val stockReal = lotesDisponibles.sumOf { it.cantidad }

                        if (stockReal < item.cantidad) {
                            val stockFormateado = if (item.producto.tipoUnidad == "KILOGRAMO") {
                                String.format(Locale.US, "%.3f", stockReal)
                            } else {
                                stockReal.toInt().toString()
                            }
                            throw Exception("Stock insuficiente para \"${item.producto.nombre}\". Disponible: $stockFormateado")
                        }
                    }

                    ventasDao.registrarTransaccionVenta(ventaNueva, listaDetalles)

                    items.forEach { item ->
                        var cantidadRestante = item.cantidad
                        val lotesProducto = loteDao.obtenerLotesPorProducto(item.producto.id)

                        Log.d("VENTAS", "Descontando ${item.cantidad} de ${item.producto.nombre}. Lotes disponibles: ${lotesProducto.size}")

                        for (lote in lotesProducto) {
                            if (cantidadRestante <= 0) break

                            val cantidadADescontar = minOf(cantidadRestante, lote.cantidad)
                            val nuevaCantidadLote = lote.cantidad - cantidadADescontar

                            Log.d("VENTAS", "  Lote ${lote.id}: ${lote.cantidad} -> $nuevaCantidadLote (descontado: $cantidadADescontar)")

                            if (nuevaCantidadLote <= 0) {
                                loteDao.guardarLote(lote.copy(
                                    cantidad = 0.0,
                                    eliminado = true,
                                    sincronizado = true
                                ))
                                Log.d("VENTAS", "  Lote ${lote.id} agotado, marcado como eliminado")
                            } else {
                                loteDao.guardarLote(lote.copy(
                                    cantidad = nuevaCantidadLote,
                                    sincronizado = true
                                ))
                            }

                            cantidadRestante -= cantidadADescontar
                        }

                        productoDao.registrarVentaProducto(
                            productoId = item.producto.id,
                            cantidad = item.cantidad,
                            fecha = fechaActual
                        )
                    }
                }

                Log.d("BODEGA_DEBUG", "VENTA: Venta $ventaId guardada como PENDIENTE (sincronizado=false)")
                Result.success("Venta realizada (pendiente de sincronización)")
            }

        } catch (e: Exception) {
            Log.e("VENTAS", "Error al procesar venta", e)
            Result.failure(e)
        }
    }

    private suspend fun subirVentaASupabase(venta: VentaLocal, detalles: List<DetalleVentaLocal>){
        Log.d("BODEGA_DEBUG", "SUPABASE_UPLOAD: Preparando venta para subir...")
        Log.d("BODEGA_DEBUG", "SUPABASE_UPLOAD:   ID: ${venta.id}")
        Log.d("BODEGA_DEBUG", "SUPABASE_UPLOAD:   Total: ${venta.total}")
        Log.d("BODEGA_DEBUG", "SUPABASE_UPLOAD:   Ganancia: ${venta.gananciaTotal}")

        val ventaDto = VentaDto(
            id = venta.id,
            fecha = venta.fecha,
            total = venta.total,
            metodoPago = venta.metodoPago,
            usuarioCorreo = venta.usuarioCorreo,
            createdAt = null,
            nombreVendedor = venta.nombreVendedor,
            gananciaTotal = venta.gananciaTotal
        )

        val detallesDto = detalles.map { d ->
            DetalleVentaDto(
                id = d.id,
                ventaId = d.ventaId,
                productoId = d.productoId,
                nombreProducto = d.nombreProducto,
                categoria = d.categoria,
                cantidad = d.cantidad,
                tipoUnidad = d.tipoUnidad,
                precioCompra = d.precioCompra,
                precioUnitario = d.precioUnitario,
                codigoBarras = d.codigoBarras,
                subtotal = d.subtotal
            )
        }

        Log.d("BODEGA_DEBUG", "SUPABASE_UPLOAD:   Detalles preparados: ${detallesDto.size}")
        Log.d("BODEGA_DEBUG", "SUPABASE_UPLOAD: Llamando remoteDataSource.crearVenta()...")

        remoteDataSource.crearVenta(ventaDto, detallesDto)

        Log.d("BODEGA_DEBUG", "SUPABASE_UPLOAD: Venta subida exitosamente a Supabase")
    }

    fun suscribirseAVentasRealtime(){
        if (jobRealtime?.isActive == true) {
            Log.d("BODEGA_DEBUG", "VENTAS: Realtime ya está corriendo. Ignorando solicitud duplicada.")
            return
        }

        Log.d("BODEGA_DEBUG", "VENTAS: Iniciando nueva suscripción Realtime...")

        jobRealtime = scopeRepositorio.launch {
            while (isActive){
                if(!networkMonitor.hayInternet()){
                    delay(5000)
                    continue
                }
                try{
                    val flujo = remoteDataSource.obtenerFlujoVentasRealtime()

                    flujo.collect { cambio ->
                        if(cambio is PostgresAction.Insert){
                            try {
                                val ventaDto = cambio.decodeRecord<VentaDto>()
                                val existe = ventasDao.existeVenta(ventaDto.id) > 0

                                if (!existe) {
                                    Log.d("BODEGA_DEBUG", "REALTIME: Nueva venta detectada: ${ventaDto.id}")

                                    var detallesRemotos: List<DetalleVentaDto> = emptyList()
                                    var intentos = 0

                                    while (detallesRemotos.isEmpty() && intentos < 3) {
                                        if (intentos > 0) {
                                            Log.d(
                                                "BODEGA_DEBUG",
                                                "REALTIME: Detalles vacíos. Reintentando ($intentos/3)..."
                                            )
                                            delay(500)
                                        }
                                        detallesRemotos = remoteDataSource.obtenerDetallesRemotos(ventaDto.id)
                                        intentos++
                                    }

                                    if (detallesRemotos.isNotEmpty()) {
                                        Log.d(
                                            "BODEGA_DEBUG",
                                            "REALTIME: Detalles descargados (${detallesRemotos.size} items). Guardando..."
                                        )

                                        val ventaLocal = VentaLocal(
                                            id = ventaDto.id,
                                            fecha = ventaDto.fecha,
                                            total = ventaDto.total,
                                            metodoPago = ventaDto.metodoPago,
                                            usuarioCorreo = ventaDto.usuarioCorreo,
                                            sincronizado = true,
                                            nombreVendedor = ventaDto.nombreVendedor,
                                            gananciaTotal = ventaDto.gananciaTotal ?: 0.0
                                        )

                                        val detallesLocales = detallesRemotos.map { d ->
                                            DetalleVentaLocal(
                                                id = d.id,
                                                ventaId = d.ventaId,
                                                productoId = d.productoId,
                                                nombreProducto = d.nombreProducto,
                                                categoria = d.categoria,
                                                cantidad = d.cantidad,
                                                tipoUnidad = d.tipoUnidad,
                                                precioCompra = d.precioCompra,
                                                precioUnitario = d.precioUnitario,
                                                codigoBarras = d.codigoBarras,
                                                subtotal = d.subtotal
                                            )
                                        }
                                        ventasDao.registrarTransaccionVenta(ventaLocal, detallesLocales)
                                    } else{
                                        Log.w("BODEGA_DEBUG", "REALTIME: ALERTA - Venta ${ventaDto.id} sin detalles después de 3 intentos.")
                                    }
                                }
                            } catch (e: Exception) {
                                Log.e("BODEGA_DEBUG", "Error procesando venta entrante", e)
                            }
                        }
                    }
                } catch (e: Exception){
                    Log.e("BODEGA_DEBUG", "Error en flujo Realtime Ventas (Reconectando en 5s...)", e)
                    delay(5000)
                }
            }
        }
    }

    suspend fun sincronizarVentasHistoricas() = withContext(Dispatchers.IO) {
        if (!networkMonitor.hayInternet()) return@withContext

        try {
            Log.d("BODEGA_DEBUG", "SYNC: Descargando historial de ventas...")

            val ventasRemotas = remoteDataSource.obtenerTodasLasVentas()

            val detallesRemotos = remoteDataSource.obtenerTodosLosDetalles()

            db.withTransaction {
                ventasRemotas.forEach { vDto ->
                    val vLocal = VentaLocal(
                        id = vDto.id,
                        fecha = vDto.fecha,
                        total = vDto.total,
                        metodoPago = vDto.metodoPago,
                        usuarioCorreo = vDto.usuarioCorreo,
                        sincronizado = true,
                        nombreVendedor = vDto.nombreVendedor,
                        gananciaTotal = vDto.gananciaTotal ?: 0.0
                    )
                    ventasDao.insertarVenta(vLocal)
                }

                val todosDetallesLocales = detallesRemotos.map { dDto ->
                    DetalleVentaLocal(
                        id = dDto.id,
                        ventaId = dDto.ventaId,
                        productoId = dDto.productoId,
                        nombreProducto = dDto.nombreProducto,
                        categoria = dDto.categoria,
                        cantidad = dDto.cantidad,
                        tipoUnidad = dDto.tipoUnidad,
                        precioCompra = dDto.precioCompra,
                        precioUnitario = dDto.precioUnitario,
                        codigoBarras = dDto.codigoBarras,
                        subtotal = dDto.subtotal
                    )
                }
                ventasDao.insertarDetalles(todosDetallesLocales)
            }
            Log.d("BODEGA_DEBUG", "SYNC: Historial sincronizado (${ventasRemotas.size} ventas).")

        } catch (e: Exception) {
            Log.e("BODEGA_DEBUG", "Error sincronizando historial", e)
        }
    }

    suspend fun sincronizarVentasPendientes(): Result<String> = withContext(Dispatchers.IO) {
        Log.d("BODEGA_DEBUG", "SYNC_OFFLINE: ========== INICIO SINCRONIZACIÓN ==========")

        if (!networkMonitor.hayInternet()) {
            Log.d("BODEGA_DEBUG", "SYNC_OFFLINE: Sin conexión a internet, abortando")
            return@withContext Result.failure(Exception("Sin conexión a internet"))
        }

        Log.d("BODEGA_DEBUG", "SYNC_OFFLINE: Conexión a internet OK")

        try {
            Log.d("BODEGA_DEBUG", "SYNC_OFFLINE: Consultando ventas no sincronizadas...")
            val ventasPendientes = ventasDao.obtenerVentasNoSincronizadas()
            Log.d("BODEGA_DEBUG", "SYNC_OFFLINE: Ventas pendientes encontradas: ${ventasPendientes.size}")

            if (ventasPendientes.isEmpty()) {
                Log.d("BODEGA_DEBUG", "SYNC_OFFLINE: No hay ventas pendientes de sincronizar")
                return@withContext Result.success("Todo sincronizado")
            }

            Log.d("BODEGA_DEBUG", "SYNC_OFFLINE: Procesando ${ventasPendientes.size} ventas pendientes...")

            var ventasSincronizadas = 0
            var errores = 0

            for (venta in ventasPendientes) {
                try {
                    Log.d("BODEGA_DEBUG", "SYNC_OFFLINE: --- Procesando venta ${venta.id} ---")
                    Log.d("BODEGA_DEBUG", "SYNC_OFFLINE:   Fecha: ${venta.fecha}")
                    Log.d("BODEGA_DEBUG", "SYNC_OFFLINE:   Total: ${venta.total}")
                    Log.d("BODEGA_DEBUG", "SYNC_OFFLINE:   Método pago: ${venta.metodoPago}")

                    val detalles = ventasDao.obtenerDetallesDeVenta(venta.id)
                    Log.d("BODEGA_DEBUG", "SYNC_OFFLINE:   Detalles encontrados: ${detalles.size}")

                    Log.d("BODEGA_DEBUG", "SYNC_OFFLINE:   Subiendo a Supabase (trigger actualizará lotes)...")
                    subirVentaASupabase(venta, detalles)
                    Log.d("BODEGA_DEBUG", "SYNC_OFFLINE:   Venta subida exitosamente. Lotes actualizados via trigger.")

                    ventasDao.marcarVentaComoSincronizada(venta.id)
                    Log.d("BODEGA_DEBUG", "SYNC_OFFLINE:   Marcada como sincronizada en Room")

                    ventasSincronizadas++

                } catch (e: Exception) {
                    errores++
                    Log.e("BODEGA_DEBUG", "SYNC_OFFLINE: ERROR sincronizando venta ${venta.id}: ${e.message}", e)
                }
            }

            Log.d("BODEGA_DEBUG", "SYNC_OFFLINE: Lotes actualizados via trigger en Supabase (no sincronización manual)")

            val mensaje = buildString {
                append("Sincronización completada: ")
                append("$ventasSincronizadas/${ventasPendientes.size} ventas")
                if (errores > 0) {
                    append(" ($errores errores)")
                }
            }

            Log.d("BODEGA_DEBUG", "SYNC_OFFLINE: $mensaje")
            Result.success(mensaje)

        } catch (e: Exception) {
            Log.e("BODEGA_DEBUG", "SYNC_OFFLINE: Error general en sincronización", e)
            Result.failure(e)
        }
    }
}