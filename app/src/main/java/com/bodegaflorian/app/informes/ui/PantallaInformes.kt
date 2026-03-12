package com.bodegaflorian.app.informes.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.currentStateAsState
import com.bodegaflorian.app.util.theme.AzulProfundo
import com.bodegaflorian.app.util.theme.Blanco
import com.bodegaflorian.app.util.theme.CelesteOscuro
import com.bodegaflorian.app.util.theme.GrisSuave
import com.bodegaflorian.app.util.theme.Verde
import com.patrykandpatrick.vico.compose.axis.horizontal.rememberBottomAxis
import com.patrykandpatrick.vico.compose.axis.vertical.rememberStartAxis
import com.patrykandpatrick.vico.compose.chart.Chart
import com.patrykandpatrick.vico.compose.chart.column.columnChart
import com.patrykandpatrick.vico.compose.m3.style.m3ChartStyle
import com.patrykandpatrick.vico.compose.style.ProvideChartStyle
import com.patrykandpatrick.vico.core.axis.AxisPosition
import com.patrykandpatrick.vico.core.axis.formatter.AxisValueFormatter
import com.patrykandpatrick.vico.core.entry.ChartEntryModelProducer
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaInformes(
    viewModel: InformesViewModel = hiltViewModel(),
    onVolver: () -> Unit
) {
    val state by viewModel.state.collectAsState()

    val lifecycleOwner = LocalLifecycleOwner.current
    val lifecycleState by lifecycleOwner.lifecycle.currentStateAsState()

    LaunchedEffect(lifecycleState) {
        if (lifecycleState == Lifecycle.State.RESUMED) {
            viewModel.refrescarDatos()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Reporte de Ventas", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onVolver) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Blanco,
                    titleContentColor = AzulProfundo
                )
            )
        },
        containerColor = Color(0xFFF5F7FA)
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                RangoTiempo.entries.forEach { rango ->
                    FilterChip(
                        selected = state.rangoSeleccionado == rango,
                        onClick = { viewModel.cambiarRango(rango) },
                        label = { Text(rango.titulo) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CelesteOscuro,
                            selectedLabelColor = Blanco
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(modifier = Modifier.fillMaxWidth()) {
                KpiCard(
                    titulo = "Total Vendido",
                    valor = "S/ ${String.format(Locale.US, "%.2f", state.totalVendido)}",
                    icono = Icons.Default.AttachMoney,
                    colorIcono = CelesteOscuro,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(12.dp))
                KpiCard(
                    titulo = "Ganancia Neta",
                    valor = "S/ ${String.format(Locale.US, "%.2f", state.gananciaTotal)}",
                    icono = Icons.AutoMirrored.Filled.TrendingUp,
                    colorIcono = Verde,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Card(
                colors = CardDefaults.cardColors(containerColor = Blanco),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${state.nroVentas} ventas realizadas",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = AzulProfundo
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                "Tendencia de Ventas",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = AzulProfundo
            )
            Text(
                text = when (state.rangoSeleccionado) {
                    RangoTiempo.HOY -> "Por hora"
                    RangoTiempo.SEMANA -> "Por día de la semana"
                    RangoTiempo.MES -> "Por semana del mes"
                    RangoTiempo.ANIO -> "Por mes"
                },
                fontSize = 12.sp,
                color = GrisSuave
            )
            Spacer(modifier = Modifier.height(8.dp))

            Card(
                colors = CardDefaults.cardColors(containerColor = Blanco),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(4.dp),
                modifier = Modifier.height(300.dp).fillMaxWidth()
            ) {
                Box(Modifier.padding(16.dp)) {
                    when {
                        state.cargando -> {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = CelesteOscuro)
                            }
                        }
                        state.totalVendido == 0.0 -> {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text("No hay datos en este periodo", color = GrisSuave)
                            }
                        }
                        else -> {
                            GraficoVentas(
                                chartEntryModelProducer = viewModel.chartEntryModelProducer,
                                etiquetas = state.etiquetasEjeX
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                "Productos Top (Top 5)",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = AzulProfundo
            )
            Spacer(modifier = Modifier.height(8.dp))

            Card(
                colors = CardDefaults.cardColors(containerColor = Blanco),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(Modifier.padding(16.dp)) {
                    if (state.topProductos.isEmpty()) {
                        Text("Sin ventas registradas", color = GrisSuave)
                    } else {
                        state.topProductos.forEachIndexed { index, prod ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "#${index + 1}",
                                    fontWeight = FontWeight.Bold,
                                    color = CelesteOscuro,
                                    modifier = Modifier.width(30.dp)
                                )
                                Text(
                                    prod.nombreProducto,
                                    modifier = Modifier.weight(1f),
                                    color = AzulProfundo
                                )
                                Text(
                                    "${prod.totalCantidad.toInt()} unids",
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            if (index < state.topProductos.size - 1) {
                                HorizontalDivider(color = Color.LightGray.copy(alpha = 0.3f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun KpiCard(
    titulo: String,
    valor: String,
    icono: ImageVector,
    colorIcono: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = Blanco),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(4.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Icon(icono, null, tint = colorIcono)
            Spacer(modifier = Modifier.height(8.dp))
            Text(titulo, fontSize = 12.sp, color = GrisSuave)
            Text(valor, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = AzulProfundo)
        }
    }
}

@Composable
fun GraficoVentas(
    chartEntryModelProducer: ChartEntryModelProducer,
    etiquetas: Map<Float, String>
) {
    val bottomAxisValueFormatter = AxisValueFormatter<AxisPosition.Horizontal.Bottom> { value, _ ->
        etiquetas[value] ?: ""
    }

    val startAxisValueFormatter = AxisValueFormatter<AxisPosition.Vertical.Start> { value, _ ->
        when {
            value >= 1000 -> String.format(Locale.US, "%.1fk", value / 1000)
            value > 0 -> String.format(Locale.US, "%.0f", value)
            else -> "0"
        }
    }

    ProvideChartStyle(m3ChartStyle()) {
        Chart(
            chart = columnChart(
                spacing = 1.dp
            ),
            chartModelProducer = chartEntryModelProducer,
            startAxis = rememberStartAxis(
                valueFormatter = startAxisValueFormatter
            ),
            bottomAxis = rememberBottomAxis(
                valueFormatter = bottomAxisValueFormatter
            ),
            modifier = Modifier.fillMaxSize(),
            runInitialAnimation = true
        )
    }
}