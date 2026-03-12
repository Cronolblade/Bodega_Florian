package com.bodegaflorian.app.informes.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bodegaflorian.app.informes.data.InformesRepository
import com.bodegaflorian.app.ventas.data.local.TopProductoDto
import com.bodegaflorian.app.ventas.data.local.entidad.VentaLocal
import com.patrykandpatrick.vico.core.entry.ChartEntryModelProducer
import com.patrykandpatrick.vico.core.entry.FloatEntry
import com.patrykandpatrick.vico.core.entry.entryOf
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Calendar
import javax.inject.Inject

enum class RangoTiempo(val titulo: String) {
    HOY("Hoy"),
    SEMANA("Semana"),
    MES("Mes"),
    ANIO("Año") }

data class InformesState(
    val rangoSeleccionado: RangoTiempo = RangoTiempo.HOY,
    val fechaInicio: Long = 0,
    val fechaFin: Long = 0,
    val totalVendido: Double = 0.0,
    val gananciaTotal: Double = 0.0,
    val nroVentas: Int = 0,
    val topProductos: List<TopProductoDto> = emptyList(),
    val etiquetasEjeX: Map<Float, String> = emptyMap(),
    val cargando: Boolean = false
)

@HiltViewModel
class InformesViewModel @Inject constructor(
    private val repo: InformesRepository
) : ViewModel() {

    private val _state = MutableStateFlow(InformesState())
    val state = _state.asStateFlow()

    val chartEntryModelProducer = ChartEntryModelProducer()

    private var jobObservacion: Job? = null

    init {
        cambiarRango(RangoTiempo.HOY)
    }

    fun refrescarDatos() {
        cambiarRango(_state.value.rangoSeleccionado)
    }

    fun cambiarRango(rango: RangoTiempo) {
        val calendar = Calendar.getInstance()

        val finDelDia = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }
        val fin = finDelDia.timeInMillis

        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)

        when (rango) {
            RangoTiempo.HOY -> { }
            RangoTiempo.SEMANA -> calendar.set(Calendar.DAY_OF_WEEK, calendar.firstDayOfWeek)
            RangoTiempo.MES -> calendar.set(Calendar.DAY_OF_MONTH, 1)
            RangoTiempo.ANIO -> calendar.set(Calendar.DAY_OF_YEAR, 1)
        }
        val inicio = calendar.timeInMillis

        _state.update { it.copy(rangoSeleccionado = rango, fechaInicio = inicio, fechaFin = fin) }
        iniciarObservacionEnTiempoReal(inicio, fin, rango)
    }

    private fun iniciarObservacionEnTiempoReal(inicio: Long, fin: Long, rango: RangoTiempo) {
        jobObservacion?.cancel()

        _state.update { it.copy(cargando = true) }

        jobObservacion = viewModelScope.launch {
            combine(
                repo.observarVentasEnRango(inicio, fin),
                repo.observarProductosMasVendidos(inicio, fin),
                repo.observarGananciaEnRango(inicio, fin)
            ) { ventas, topProductos, gananciaCalculada ->
                Triple(ventas, topProductos, gananciaCalculada)
            }.collect { (ventas, topProductos, gananciaCalculada) ->
                procesarDatos(ventas, topProductos, gananciaCalculada, rango)
            }
        }
    }

    private fun procesarDatos(
        ventas: List<VentaLocal>,
        topProductos: List<TopProductoDto>,
        gananciaCalculada: Double,
        rango: RangoTiempo
    ) {
        val total = ventas.sumOf { it.total }

        val (entradas, etiquetas) = procesarDatosParaGrafico(ventas, rango)

        chartEntryModelProducer.setEntries(entradas)

        _state.update {
            it.copy(
                totalVendido = total,
                gananciaTotal = gananciaCalculada,
                nroVentas = ventas.size,
                topProductos = topProductos,
                etiquetasEjeX = etiquetas,
                cargando = false
            )
        }
    }

    private fun procesarDatosParaGrafico(
        ventas: List<VentaLocal>,
        rango: RangoTiempo
    ): Pair<List<FloatEntry>, Map<Float, String>> {
        val mapaAgrupado = mutableMapOf<Float, Double>()
        val etiquetas = mutableMapOf<Float, String>()
        val cal = Calendar.getInstance()

        when (rango) {
            RangoTiempo.HOY -> {
                for (i in 6..23) {
                    mapaAgrupado[i.toFloat()] = 0.0
                    if (i % 3 == 0 || i == 23) {
                        etiquetas[i.toFloat()] = "${i}h"
                    } else {
                        etiquetas[i.toFloat()] = ""
                    }
                }
                ventas.forEach { venta ->
                    cal.timeInMillis = venta.fecha
                    val hora = cal.get(Calendar.HOUR_OF_DAY).toFloat()
                    mapaAgrupado[hora] = (mapaAgrupado[hora] ?: 0.0) + venta.total
                }
            }
            RangoTiempo.SEMANA -> {
                val diasStr = listOf("", "Dom", "Lun", "Mar", "Mié", "Jue", "Vie", "Sáb")
                for (i in 1..7) {
                    mapaAgrupado[i.toFloat()] = 0.0
                    etiquetas[i.toFloat()] = diasStr.getOrElse(i) { "" }
                }
                ventas.forEach { venta ->
                    cal.timeInMillis = venta.fecha
                    val dia = cal.get(Calendar.DAY_OF_WEEK).toFloat()
                    mapaAgrupado[dia] = (mapaAgrupado[dia] ?: 0.0) + venta.total
                }
            }
            RangoTiempo.MES -> {
                for (i in 1..5) {
                    mapaAgrupado[i.toFloat()] = 0.0
                    etiquetas[i.toFloat()] = "Sem $i"
                }
                ventas.forEach { venta ->
                    cal.timeInMillis = venta.fecha
                    val semanaDelMes = cal.get(Calendar.WEEK_OF_MONTH).toFloat()
                    mapaAgrupado[semanaDelMes] = (mapaAgrupado[semanaDelMes] ?: 0.0) + venta.total
                }
            }
            RangoTiempo.ANIO -> {
                val meses = listOf("Ene", "Feb", "Mar", "Abr", "May", "Jun", "Jul", "Ago", "Sep", "Oct", "Nov", "Dic")
                for (i in 0..11) {
                    mapaAgrupado[i.toFloat()] = 0.0
                    etiquetas[i.toFloat()] = meses.getOrElse(i) { "" }
                }
                ventas.forEach { venta ->
                    cal.timeInMillis = venta.fecha
                    val mes = cal.get(Calendar.MONTH).toFloat()
                    mapaAgrupado[mes] = (mapaAgrupado[mes] ?: 0.0) + venta.total
                }
            }
        }

        val entries = mapaAgrupado.map { (x, y) -> entryOf(x, y.toFloat()) }.sortedBy { it.x }
        return Pair(entries, etiquetas)
    }

    override fun onCleared() {
        super.onCleared()
        jobObservacion?.cancel()
    }
}