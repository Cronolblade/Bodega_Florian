package com.bodegaflorian.app.inventario.data.dataSource

import android.util.Log
import com.bodegaflorian.app.inventario.data.modelo.LoteDto
import com.bodegaflorian.app.inventario.data.modelo.ProductoDto
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.realtime.PostgresAction
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.realtime.postgresChangeFlow
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import java.util.UUID
import javax.inject.Inject

class InventarioRemoteDataSource @Inject constructor(
    private val supabase: SupabaseClient
) {
    suspend fun obtenerProductos(): List<ProductoDto> {
        return supabase.postgrest.from("productos")
            .select()
            .decodeList()
    }

    suspend fun crearProducto(dto: ProductoDto) {
        supabase.postgrest.from("productos").insert(dto)
    }

    suspend fun actualizarProductoParcial(id: String, cambios: Map<String, Any?>){
        val idLimpio = id.trim()
        Log.d("BODEGA_DEBUG", "Remote: Aplicando PATCH a ID='$idLimpio'. Campos ${cambios.keys}")

        val jsonBody = buildJsonObject {
            cambios.forEach { (clave, valor) ->
                when(valor){
                    is String -> put(clave, JsonPrimitive(valor))
                    is Number -> put(clave, JsonPrimitive(valor))
                    is Boolean -> put(clave, JsonPrimitive(valor))
                    null -> put(clave, JsonPrimitive(null as String?))

                }
            }
        }
        Log.d("BODEGA_DEBUG", "Remote: JSON Generado -> $jsonBody")
        supabase.postgrest.from("productos").update(jsonBody) {
            filter { eq("id", idLimpio) }
        }
    }

    suspend fun restaurarProducto(id: String, imagenUrl: String?) {
        val idLimpio = id.trim()

        val jsonBody = buildJsonObject {
            put("eliminado", JsonPrimitive(false))
            if (imagenUrl != null) {
                put("imagen_url", JsonPrimitive(imagenUrl))
            }
        }

        val resultado = supabase.postgrest.from("productos").update(jsonBody) {
            filter { eq("id", idLimpio) }
            select()
        }.decodeList<ProductoDto>()

        if (resultado.isNotEmpty()) {
            Log.d("BODEGA_DEBUG", "Remote: ÉXITO. Producto restaurado en nube.")
        } else {
            Log.e("BODEGA_DEBUG", "Remote: FALLO. No se actualizó ninguna fila.")
        }
    }

    suspend fun eliminarProducto(id: String) {
        Log.d("BODEGA_DEBUG", "Remote: Eliminando producto $id")
        supabase.postgrest.from("productos").update(
            buildJsonObject {
                put("eliminado", JsonPrimitive(true))
                put("imagen_url", JsonPrimitive(null as String?))
            }
        ) {
            filter { eq("id", id) }
        }
    }

    suspend fun obtenerLotes(): List<LoteDto>{
        Log.d("BODEGA_DEBUG", "RemoteDataSource.obtenerLotes() - Consultando Supabase...")
        val lotes = supabase.postgrest.from("lotes")
            .select()
            .decodeList<LoteDto>()
        Log.d("BODEGA_DEBUG", "RemoteDataSource.obtenerLotes() - Recibidos ${lotes.size} lotes de Supabase")
        lotes.forEach { l ->
            Log.d("BODEGA_DEBUG", "  -> Lote remoto: id=${l.id}, productoId=${l.productoId}, cantidad=${l.cantidad}")
        }
        return lotes
    }

    suspend fun crearLote(dto: LoteDto) {
        Log.d("BODEGA_DEBUG", "RemoteDataSource.crearLote() - Enviando a Supabase:")
        Log.d("BODEGA_DEBUG", "  -> id: ${dto.id}")
        Log.d("BODEGA_DEBUG", "  -> producto_id: ${dto.productoId}")
        Log.d("BODEGA_DEBUG", "  -> cantidad: ${dto.cantidad}")
        Log.d("BODEGA_DEBUG", "  -> fecha_vencimiento: ${dto.fechaVencimiento}")
        Log.d("BODEGA_DEBUG", "  -> fecha_ingreso: ${dto.fechaIngreso}")
        supabase.postgrest.from("lotes").insert(dto)
        Log.d("BODEGA_DEBUG", "RemoteDataSource.crearLote() - INSERT completado")
    }

    suspend fun eliminarLote(id: String) {
        Log.d("BODEGA_DEBUG", "RemoteDataSource.eliminarLote() - Marcando como eliminado: $id")
        supabase.postgrest.from("lotes").update(
            buildJsonObject {
                put("eliminado", JsonPrimitive(true))
                put("cantidad", JsonPrimitive(0))
            }
        ) {
            filter { eq("id", id) }
        }
        Log.d("BODEGA_DEBUG", "RemoteDataSource.eliminarLote() - Soft delete completado (eliminado=true, cantidad=0)")
    }

    suspend fun eliminarLoteFisico(id: String) {
        Log.d("BODEGA_DEBUG", "RemoteDataSource.eliminarLoteFisico() - Eliminando físicamente: $id")
        supabase.postgrest.from("lotes").delete {
            filter { eq("id", id) }
        }
        Log.d("BODEGA_DEBUG", "RemoteDataSource.eliminarLoteFisico() - DELETE completado")
    }

    suspend fun actualizarLote(dto: LoteDto) {
        Log.d("BODEGA_DEBUG", "REMOTE_LOTE: === Actualizando lote en Supabase ===")
        Log.d("BODEGA_DEBUG", "REMOTE_LOTE:   ID: ${dto.id}")
        Log.d("BODEGA_DEBUG", "REMOTE_LOTE:   Producto ID: ${dto.productoId}")
        Log.d("BODEGA_DEBUG", "REMOTE_LOTE:   Cantidad: ${dto.cantidad}")
        Log.d("BODEGA_DEBUG", "REMOTE_LOTE:   Eliminado: ${dto.eliminado}")
        Log.d("BODEGA_DEBUG", "REMOTE_LOTE: Ejecutando UPSERT...")
        supabase.postgrest.from("lotes").upsert(dto)
        Log.d("BODEGA_DEBUG", "REMOTE_LOTE: === UPSERT completado ===")
    }

    suspend fun obtenerFlujoRealtime(): Flow<PostgresAction> {
        val canalId = "inventario-${UUID.randomUUID()}"
        Log.d("BODEGA_DEBUG", "Remote: Iniciando suscripción Realtime en canal: $canalId")

        val canal = supabase.channel(canalId)
        val flujo = canal.postgresChangeFlow<PostgresAction>(schema = "public") {
            table = "productos"
        }
        CoroutineScope(Dispatchers.IO).launch {
            canal.status.collect { status ->
                Log.d("BODEGA_DEBUG", "Remote: Estado de conexión ($canalId): $status")
            }
        }
        canal.subscribe()
        return flujo
    }

    suspend fun obtenerFlujoRealtimeLotes(): Flow<PostgresAction> {
        val canalId = "lotes-${UUID.randomUUID()}"
        Log.d("BODEGA_DEBUG", "Remote: Iniciando suscripción Realtime LOTES en canal: $canalId")

        val canal = supabase.channel(canalId)
        val flujo = canal.postgresChangeFlow<PostgresAction>(schema = "public") {
            table = "lotes"
        }
        CoroutineScope(Dispatchers.IO).launch {
            canal.status.collect { status ->
                Log.d("BODEGA_DEBUG", "Remote: Estado de conexión LOTES ($canalId): $status")
            }
        }
        canal.subscribe()
        return flujo
    }
}