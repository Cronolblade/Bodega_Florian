package com.bodegaflorian.app.inventario.data.dataSource

import android.content.Context
import android.util.Log
import com.bodegaflorian.app.inventario.util.Utilidades
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.storage.storage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject

class InventarioStorageDataSource @Inject constructor(
    private val supabase: SupabaseClient,
    private val utilidades: Utilidades,
    @param:ApplicationContext private val context: Context
) {
    private val bucketName = "imagenes_productos"

    suspend fun procesarImagenLocal(bytes: ByteArray, nombreArchivo: String): Pair<String?, ByteArray> {
        return withContext(Dispatchers.IO) {
            try {
                val comprimidos = utilidades.comprimirImagen(bytes)
                val ruta = utilidades.guardarImagenEnAlmacenamientoInterno(comprimidos, nombreArchivo, context)
                Pair(ruta, comprimidos)
            } catch (e: Exception) {
                Log.e("BODEGA_DEBUG", "Error procesando imagen local", e)
                Pair(null, bytes)
            }
        }
    }

    suspend fun subirImagen(nombreArchivo: String, bytes: ByteArray): String? {
        return withContext(Dispatchers.IO) {
            try {
                Log.d("BODEGA_DEBUG", "STORAGE: Subiendo bytes ($nombreArchivo)...")
                val bucket = supabase.storage.from(bucketName)
                bucket.upload(nombreArchivo, bytes) { upsert = true }
                val url = bucket.publicUrl(nombreArchivo)
                Log.d("BODEGA_DEBUG", "STORAGE: Subida exitosa. URL: $url")
                url
            } catch (e: Exception) {
                Log.e("BODEGA_DEBUG", "Error subiendo imagen", e)
                null
            }
        }
    }

    suspend fun subirImagenDesdeRuta(rutaLocal: String): String? {
        return withContext(Dispatchers.IO) {
            try {
                Log.d("BODEGA_DEBUG", "STORAGE: Intentando leer archivo desde ruta: $rutaLocal")
                val file = File(rutaLocal)
                if (file.exists()) {
                    val bytes = file.readBytes()
                    val nombreCloud = rutaLocal.substringAfterLast("/")
                    subirImagen(nombreCloud, bytes)
                } else {
                    Log.e("BODEGA_DEBUG", "STORAGE: El archivo local NO existe: $rutaLocal")
                    null
                }
            } catch (e: Exception) {
                Log.e("BODEGA_DEBUG", "Error al leer/subir desde ruta", e)
                null
            }
        }
    }

    suspend fun eliminarImagenNube(url: String?) {
        if (url == null) return
        withContext(Dispatchers.IO) {
            try {
                val nombre = url.substringAfterLast("/")
                supabase.storage.from(bucketName).delete(listOf(nombre))
            } catch (e: Exception) {
                Log.e("BODEGA_DEBUG", "Error borrando imagen nube", e)
            }
        }
    }

    fun eliminarImagenLocal(ruta: String?) {
        ruta?.let { utilidades.borrarImagenInterna(it) }
    }

    suspend fun descargarImagen(url: String): String? {
        return withContext(Dispatchers.IO) {
            try {
                val nombre = url.substringAfterLast("/")
                val bucket = supabase.storage.from(bucketName)
                val bytes = bucket.downloadPublic(nombre)
                utilidades.guardarImagenEnAlmacenamientoInterno(bytes, nombre, context)
            } catch (_: Exception) {
                null
            }
        }
    }
}