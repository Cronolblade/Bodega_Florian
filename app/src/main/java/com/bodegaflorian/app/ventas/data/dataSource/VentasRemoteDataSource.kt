package com.bodegaflorian.app.ventas.data.dataSource

import android.util.Log
import com.bodegaflorian.app.ventas.data.modelo.DetalleVentaDto
import com.bodegaflorian.app.ventas.data.modelo.VentaCreacionDto
import com.bodegaflorian.app.ventas.data.modelo.VentaDto
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.realtime.PostgresAction
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.realtime.postgresChangeFlow
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

class VentasRemoteDataSource @Inject constructor(
    private val supabase: SupabaseClient
) {
    suspend fun crearVenta(venta: VentaDto, detalles: List<DetalleVentaDto>){
        Log.d("BODEGA_DEBUG", "REMOTE_VENTAS: === Iniciando subida de venta ===")
        Log.d("BODEGA_DEBUG", "REMOTE_VENTAS: ID: ${venta.id}")
        Log.d("BODEGA_DEBUG", "REMOTE_VENTAS: Fecha: ${venta.fecha}")
        Log.d("BODEGA_DEBUG", "REMOTE_VENTAS: Total: ${venta.total}")
        Log.d("BODEGA_DEBUG", "REMOTE_VENTAS: Ganancia: ${venta.gananciaTotal}")
        Log.d("BODEGA_DEBUG", "REMOTE_VENTAS: Detalles: ${detalles.size}")

        val ventaParaSubir = VentaCreacionDto(
            id = venta.id,
            fecha = venta.fecha,
            total = venta.total,
            metodoPago = venta.metodoPago,
            usuarioCorreo = venta.usuarioCorreo,
            nombreVendedor = venta.nombreVendedor,
            gananciaTotal = 0.0  // El trigger de Supabase calculará la ganancia
        )

        Log.d("BODEGA_DEBUG", "REMOTE_VENTAS: Insertando en tabla 'ventas'...")
        supabase.postgrest.from("ventas").insert(ventaParaSubir)
        Log.d("BODEGA_DEBUG", "REMOTE_VENTAS: Venta insertada OK")

        try {
            Log.d("BODEGA_DEBUG", "REMOTE_VENTAS: Insertando ${detalles.size} detalles en tabla 'detalle_ventas'...")
            supabase.postgrest.from("detalle_ventas").insert(detalles)
            Log.d("BODEGA_DEBUG", "REMOTE_VENTAS: Detalles insertados OK")
            Log.d("BODEGA_DEBUG", "REMOTE_VENTAS: === Venta subida con éxito ===")
        } catch (e: Exception) {
            // Si falla la inserción de detalles (ej: trigger de stock), eliminar la venta huérfana
            Log.e("BODEGA_DEBUG", "REMOTE_VENTAS: Error insertando detalles: ${e.message}")
            Log.d("BODEGA_DEBUG", "REMOTE_VENTAS: Eliminando venta huérfana ${venta.id}...")
            try {
                supabase.postgrest.from("ventas").delete {
                    filter { eq("id", venta.id) }
                }
                Log.d("BODEGA_DEBUG", "REMOTE_VENTAS: Venta huérfana eliminada")
            } catch (deleteError: Exception) {
                Log.e("BODEGA_DEBUG", "REMOTE_VENTAS: Error eliminando venta huérfana: ${deleteError.message}")
            }
            // Re-lanzar el error original para que el repositorio lo maneje
            throw e
        }
    }

    suspend fun obtenerTodasLasVentas(): List<VentaDto> {
        return supabase.postgrest.from("ventas")
            .select()
            .decodeList<VentaDto>()
    }

    suspend fun obtenerTodosLosDetalles(): List<DetalleVentaDto> {
        return supabase.postgrest.from("detalle_ventas")
            .select()
            .decodeList<DetalleVentaDto>()
    }
    suspend fun obtenerDetallesRemotos(ventaId: String): List<DetalleVentaDto>{
        return supabase.postgrest.from("detalle_ventas")
            .select{
                filter{
                    eq("venta_id", ventaId)
                }
            }.decodeList<DetalleVentaDto>()
    }

    suspend fun obtenerFlujoVentasRealtime(): Flow<PostgresAction> {
        val channelId = "ventas-${UUID.randomUUID()}"
        Log.d("BODEGA_DEBUG", "DATASOURCE: Preparando canal Ventas: $channelId")

        val canal = supabase.channel(channelId)
        CoroutineScope(Dispatchers.IO).launch {
            canal.status.collect { status ->
                Log.d("BODEGA_DEBUG", "ESTADO CANAL VENTAS ($channelId): $status")
            }
        }
        delay(500)
        return canal.postgresChangeFlow<PostgresAction>(schema = "public") {
            table = "ventas"
        }.onStart {
            Log.d("BODEGA_DEBUG", "DATASOURCE: Flujo iniciado. Suscribiendo al socket...")
            canal.subscribe()
        }
    }
}