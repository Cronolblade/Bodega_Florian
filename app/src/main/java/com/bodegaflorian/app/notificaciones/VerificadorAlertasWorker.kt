package com.bodegaflorian.app.notificaciones

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.bodegaflorian.app.MainActivity
import com.bodegaflorian.app.R // Asegúrate de importar tu R
import com.bodegaflorian.app.inventario.data.local.entidad.ProductoLocal
import com.bodegaflorian.app.inventario.data.repositorio.RepositorioInventario
import com.bodegaflorian.app.util.formatearFecha
import com.bodegaflorian.app.util.normalizarFecha
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.first

@HiltWorker
class VerificadorAlertasWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val repositorio: RepositorioInventario
) : CoroutineWorker(context, params) {

    private val diasPorVencer = 7
    private val stockMinimo = 2.0
    private val diasSinMovimiento = 30

    override suspend fun doWork(): Result {
        return try {
            val productos = repositorio.productos.first()
            val activos = productos.filter { !it.eliminado }
            val alertasEncontradas = mutableListOf<String>()

            activos.forEach { producto ->
                val mensaje = generarMensajeAlerta(producto)
                if (mensaje != null) {
                    alertasEncontradas.add("${producto.nombre}: $mensaje")
                }
            }

            if (alertasEncontradas.isNotEmpty()) {
                mostrarNotificacionSistema(alertasEncontradas)
            }

            Result.success()
        } catch (e: Exception) {
            e.printStackTrace()
            Result.retry()
        }
    }

    private fun generarMensajeAlerta(producto: ProductoLocal): String? {
        val hoyNormalizado = normalizarFecha(System.currentTimeMillis())
        val milisegundosEnDia = 24 * 60 * 60 * 1000L
        val margenPorVencer = diasPorVencer * milisegundosEnDia
        val margenSinMovimiento = diasSinMovimiento * milisegundosEnDia
        val ahoraReal = System.currentTimeMillis()

        if (producto.fechaVencimiento != null) {
            val vencimientoNormalizado = normalizarFecha(producto.fechaVencimiento)
            if (vencimientoNormalizado < hoyNormalizado) {
                return "Venció el ${formatearFecha(producto.fechaVencimiento)}"
            } else if (vencimientoNormalizado <= (hoyNormalizado + margenPorVencer)) {
                return "Vence pronto: ${formatearFecha(producto.fechaVencimiento)}"
            }
        }

        if (producto.stock <= stockMinimo) {
            val stockTexto = if (producto.stock % 1.0 == 0.0) producto.stock.toInt().toString() else producto.stock.toString()
            return "Stock bajo ($stockTexto)"
        }

        val fechaReferencia = producto.fechaUltimaVenta ?: producto.fechaCreacion
        val tiempoPasado = ahoraReal - fechaReferencia
        if (tiempoPasado > margenSinMovimiento) {
            val dias = tiempoPasado / milisegundosEnDia
            return "Sin ventas hace $dias días"
        }
        return null
    }

    private fun mostrarNotificacionSistema(mensajes: List<String>) {
        val channelId = "alertas_inventario"
        val notificationId = 1001

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val name = "Alertas de Inventario"
            val importance = NotificationManager.IMPORTANCE_DEFAULT
            val channel = NotificationChannel(channelId, name, importance).apply {
                description = "Notificaciones de stock y vencimientos"
            }
            val notificationManager: NotificationManager =
                applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }

        val intent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent: PendingIntent = PendingIntent.getActivity(
            applicationContext, 0, intent, PendingIntent.FLAG_IMMUTABLE
        )

        val estilo = NotificationCompat.InboxStyle()
            .setBigContentTitle(
                if (mensajes.size == 1) "1 producto requiere atención"
                else "${mensajes.size} productos requieren atención"
            )

        mensajes.take(5).forEach { estilo.addLine(it) }
        if (mensajes.size > 5) estilo.setSummaryText("+${mensajes.size - 5} más...")

        val textoContenido = if (mensajes.size == 1) "Tienes 1 alerta de inventario"
                            else "Tienes ${mensajes.size} alertas de inventario"

        val builder = NotificationCompat.Builder(applicationContext, channelId)
            .setSmallIcon(R.drawable.ic_notificacion)
            .setContentTitle("Alerta de Bodega")
            .setContentText(textoContenido)
            .setStyle(estilo)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)

        if (ActivityCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            NotificationManagerCompat.from(applicationContext).notify(notificationId, builder.build())
        }
    }
}