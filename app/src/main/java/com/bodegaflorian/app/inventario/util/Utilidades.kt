package com.bodegaflorian.app.inventario.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import androidx.core.graphics.scale
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.text.Normalizer
import javax.inject.Inject

class Utilidades @Inject constructor(){

    companion object {
        private const val TAG = "IMAGEN_COMPRESION"
        private const val ANCHO_MAXIMO = 800
        private const val CALIDAD_INICIAL = 80
        private const val CALIDAD_MINIMA = 40
        private const val TAMANO_OBJETIVO_KB = 150
    }

    fun guardarImagenEnAlmacenamientoInterno(
        bytes: ByteArray,
        nombreArchivo: String,
        context: Context
    ): String? {
        return try {
            val carpeta = File(context.filesDir, "imagenes_productos")
            if (!carpeta.exists()) carpeta.mkdirs()

            val archivo = File(carpeta, nombreArchivo)
            FileOutputStream(archivo).use { stream ->
                stream.write(bytes)
            }
            archivo.absolutePath
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun borrarImagenInterna(ruta: String?) {
        if (ruta == null) return
        try {
            val archivo = File(ruta)
            if (archivo.exists()) archivo.delete()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun comprimirImagen(bytesOriginales: ByteArray): ByteArray {
        val tamanoOriginalKB = bytesOriginales.size / 1024.0
        Log.d(TAG, "=== INICIANDO COMPRESIÓN ===")
        Log.d(TAG, "Tamaño original: ${String.format("%.2f", tamanoOriginalKB)} KB")

        // Decodificar imagen original
        val opciones = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }
        BitmapFactory.decodeByteArray(bytesOriginales, 0, bytesOriginales.size, opciones)

        Log.d(TAG, "Dimensiones originales: ${opciones.outWidth} x ${opciones.outHeight}")

        val escala = calcularEscalaOptima(opciones.outWidth, opciones.outHeight)

        val opcionesDecodificacion = BitmapFactory.Options().apply {
            inSampleSize = escala
            inPreferredConfig = Bitmap.Config.RGB_565
        }

        val bitmap = BitmapFactory.decodeByteArray(
            bytesOriginales, 0, bytesOriginales.size, opcionesDecodificacion
        ) ?: run {
            Log.e(TAG, "Error al decodificar imagen")
            return bytesOriginales
        }

        Log.d(TAG, "Dimensiones después de inSampleSize ($escala): ${bitmap.width} x ${bitmap.height}")

        val bitmapFinal = if (bitmap.width > ANCHO_MAXIMO) {
            val nuevoAncho = ANCHO_MAXIMO
            val nuevoAlto = (bitmap.height * (nuevoAncho.toDouble() / bitmap.width)).toInt()
            Log.d(TAG, "Redimensionando a: $nuevoAncho x $nuevoAlto")
            val escalado = bitmap.scale(nuevoAncho, nuevoAlto, true)
            if (escalado != bitmap) bitmap.recycle()
            escalado
        } else {
            bitmap
        }

        var calidad = CALIDAD_INICIAL
        var resultado: ByteArray
        var intentos = 0

        do {
            val stream = ByteArrayOutputStream()
            bitmapFinal.compress(Bitmap.CompressFormat.JPEG, calidad, stream)
            resultado = stream.toByteArray()

            val tamanoActualKB = resultado.size / 1024.0
            Log.d(TAG, "Intento ${++intentos}: Calidad=$calidad%, Tamaño=${String.format("%.2f", tamanoActualKB)} KB")

            if (tamanoActualKB <= TAMANO_OBJETIVO_KB || calidad <= CALIDAD_MINIMA) {
                break
            }

            calidad -= 10
        } while (calidad >= CALIDAD_MINIMA)

        if (bitmapFinal != bitmap) bitmapFinal.recycle()

        val tamanoFinalKB = resultado.size / 1024.0
        val porcentajeReduccion = ((tamanoOriginalKB - tamanoFinalKB) / tamanoOriginalKB) * 100

        Log.d(TAG, "=== COMPRESIÓN COMPLETADA ===")
        Log.d(TAG, "Tamaño final: ${String.format("%.2f", tamanoFinalKB)} KB")
        Log.d(TAG, "Reducción: ${String.format("%.1f", porcentajeReduccion)}%")
        Log.d(TAG, "De ${String.format("%.2f", tamanoOriginalKB)} KB → ${String.format("%.2f", tamanoFinalKB)} KB")

        return resultado
    }

    private fun calcularEscalaOptima(ancho: Int, alto: Int): Int {
        var escala = 1
        var anchoActual = ancho
        var altoActual = alto

        while (anchoActual / 2 >= ANCHO_MAXIMO && altoActual / 2 >= ANCHO_MAXIMO) {
            escala *= 2
            anchoActual /= 2
            altoActual /= 2
        }

        return escala
    }

    fun generarCodigoInterno(nombre: String): String{
        val normalizado = Normalizer.normalize(nombre, Normalizer.Form.NFD)
        val sinTildes = normalizado.replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")

        return "INT-" + sinTildes.trim().uppercase().replace(Regex("[^A-Z0-9]"), "-")
    }

    fun formatearFecha(timestamp: Long): String {
        val formatter = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
        formatter.timeZone = java.util.TimeZone.getTimeZone("UTC")
        return formatter.format(java.util.Date(timestamp))
    }
}