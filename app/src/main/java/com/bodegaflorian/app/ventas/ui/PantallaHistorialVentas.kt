package com.bodegaflorian.app.ventas.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.bodegaflorian.app.auth.ui.componentes.AuthBackground
import com.bodegaflorian.app.inventario.data.local.entidad.TipoUnidad
import com.bodegaflorian.app.util.formatearFecha
import com.bodegaflorian.app.util.formatearFechaHora
import com.bodegaflorian.app.util.theme.*
import com.bodegaflorian.app.ventas.data.local.entidad.DetalleVentaLocal
import com.bodegaflorian.app.ventas.data.local.entidad.VentaLocal
import android.app.DatePickerDialog
import android.widget.DatePicker
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Close
import java.util.Calendar
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaHistorialVentas(
    viewModel: VentasViewModel,
    onVolver: () -> Unit
) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current

    fun mostrarDatePicker(
        fechaInicial: Long?,
        minDate: Long? = null,
        maxDate: Long? = null,
        onFechaSeleccionada: (Long) -> Unit
    ) {
        val calendario = Calendar.getInstance()
        if (fechaInicial != null) {
            calendario.timeInMillis = fechaInicial
        }
        val datePickerDialog = DatePickerDialog(
            context,
            { _: DatePicker, anio: Int, mes: Int, dia: Int ->
                val calendarSelect = Calendar.getInstance()
                calendarSelect.set(anio, mes, dia)
                calendarSelect.set(Calendar.HOUR_OF_DAY, 0)
                calendarSelect.set(Calendar.MINUTE, 0)
                calendarSelect.set(Calendar.SECOND, 0)
                calendarSelect.set(Calendar.MILLISECOND, 0)
                onFechaSeleccionada(calendarSelect.timeInMillis)
            },
            calendario.get(Calendar.YEAR),
            calendario.get(Calendar.MONTH),
            calendario.get(Calendar.DAY_OF_MONTH)
        )
        if (minDate != null) {
            datePickerDialog.datePicker.minDate = minDate
        }
        if (maxDate != null) {
            datePickerDialog.datePicker.maxDate = maxDate
        }
        datePickerDialog.show()
    }

    if (state.detalleVentaSeleccionada != null) {
        val ventaCabecera = state.historialVentasCompleto.find {
            state.detalleVentaSeleccionada!!.firstOrNull()?.ventaId == it.id
        }

        Dialog(onDismissRequest = { viewModel.cerrarDetalleVenta() }) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Blanco),
                modifier = Modifier.fillMaxWidth().heightIn(max = 700.dp)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.AutoMirrored.Filled.ReceiptLong, null, tint = CelesteOscuro)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Resumen de Venta",
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            color = AzulProfundo
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    if (ventaCabecera != null) {
                        InfoVentaGeneral(
                            venta = ventaCabecera,
                            detalles = state.detalleVentaSeleccionada ?: emptyList()
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        HorizontalDivider(color = GrisClaro)
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                    Text("Productos Vendidos", fontWeight = FontWeight.SemiBold, color = GrisSuave, fontSize = 14.sp)
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyColumn(
                        modifier = Modifier.weight(1f, fill = false),
                        contentPadding = PaddingValues(bottom = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(state.detalleVentaSeleccionada ?: emptyList()) { detalle ->
                            ItemDetalleExtendido(detalle)
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = { viewModel.cerrarDetalleVenta() },
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CelesteOscuro),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Cerrar", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    Scaffold(
        topBar = {
            Column(modifier = Modifier.background(Blanco)) {
                TopAppBar(
                    title = { Text("Historial de Ventas", fontWeight = FontWeight.Bold, color = AzulProfundo) },
                    navigationIcon = {
                        IconButton(onClick = onVolver) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, "Volver", tint = AzulProfundo)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Blanco)
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SelectorFecha(
                        label = "Desde",
                        fecha = state.fechaInicioFiltro,
                        onClick = {
                            mostrarDatePicker(
                                fechaInicial = state.fechaInicioFiltro,
                                maxDate = state.fechaFinFiltro
                            ) { fecha ->
                                viewModel.onFechaInicioChange(fecha)
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )

                    SelectorFecha(
                        label = "Hasta",
                        fecha = state.fechaFinFiltro,
                        onClick = {
                            mostrarDatePicker(
                                fechaInicial = state.fechaFinFiltro,
                                minDate = state.fechaInicioFiltro
                            ) { fecha ->
                                viewModel.onFechaFinChange(fecha)
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                    if (state.fechaInicioFiltro != null || state.fechaFinFiltro != null) {
                        IconButton(onClick = { viewModel.limpiarFiltroFechas() }) {
                            Icon(Icons.Default.Close, null, tint = RojoError)
                        }
                    }
                }

                if (state.historialVentasFiltrado.isNotEmpty()) {
                    val totalPeriodo = state.historialVentasFiltrado.sumOf { it.total }
                    val ventasPeriodo = state.historialVentasFiltrado.size

                    Surface(
                        color = CelesteMuyClaro,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "$ventasPeriodo ventas",
                                fontSize = 12.sp,
                                color = CelesteOscuro,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "Total: S/ ${String.format(Locale.US, "%.2f", totalPeriodo)}",
                                fontSize = 12.sp,
                                color = CelesteOscuro,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                HorizontalDivider(color = GrisClaro.copy(alpha = 0.5f))
            }
        }
    ) { padding ->
        AuthBackground {
            if (state.historialVentasFiltrado.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.DateRange, null, tint = GrisClaro, modifier = Modifier.size(64.dp))
                        Spacer(modifier = Modifier.height(16.dp))
                        Text("No hay ventas en este periodo", color = GrisSuave)
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(
                        top = padding.calculateTopPadding() + 16.dp,
                        bottom = 16.dp, start = 16.dp, end = 16.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(state.historialVentasFiltrado) { venta ->
                        ItemHistorialVenta(venta = venta) {
                            viewModel.seleccionarVentaParaDetalle(venta.id)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SelectorFecha(
    label: String,
    fecha: Long?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, if (fecha != null) CelesteOscuro else GrisClaro),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = if (fecha != null) CelesteMuyClaro else Blanco
        ),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Column(horizontalAlignment = Alignment.Start) {
            Text(label, fontSize = 10.sp, color = GrisSuave)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.CalendarToday,
                    null,
                    modifier = Modifier.size(14.dp),
                    tint = if (fecha != null) CelesteOscuro else GrisSuave
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = if (fecha != null) formatearFecha(fecha) else "Seleccionar",
                    fontSize = 13.sp,
                    color = if (fecha != null) AzulProfundo else GrisSuave,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
fun ItemHistorialVenta(venta: VentaLocal, onClick: () -> Unit) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Blanco),
        elevation = CardDefaults.cardElevation(4.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.CalendarToday, null, tint = GrisSuave, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = formatearFechaHora(venta.fecha),
                        fontWeight = FontWeight.Medium,
                        color = GrisSuave,
                        fontSize = 12.sp
                    )
                }

                Surface(
                    color = if (venta.sincronizado) Verde.copy(alpha = 0.1f) else RojoError.copy(alpha = 0.1f),
                    shape = RoundedCornerShape(50),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            if (venta.sincronizado) Icons.Default.CloudQueue else Icons.Default.CloudOff,
                            null,
                            tint = if (venta.sincronizado) Verde else RojoError,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (venta.sincronizado) "Sincronizado" else "Pendiente",
                            fontSize = 10.sp,
                            color = if (venta.sincronizado) Verde else RojoError,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Total Venta", fontSize = 11.sp, color = GrisSuave)
                    Text(
                        text = "S/ ${String.format(Locale.US, "%.2f", venta.total)}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        color = AzulProfundo
                    )
                }

                Surface(
                    color = CelesteMuyClaro,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = venta.metodoPago.uppercase(),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        color = CelesteOscuro,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = GrisClaro.copy(alpha = 0.5f))
            Spacer(modifier = Modifier.height(12.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Person, null, tint = GrisSuave, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Vendedor: ${venta.nombreVendedor ?: venta.usuarioCorreo?.substringBefore("@") ?: "Desconocido"}",
                    fontSize = 12.sp,
                    color = AzulProfundo,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
fun InfoVentaGeneral(venta: VentaLocal, detalles: List<DetalleVentaLocal>) {
    // Calcular ganancia desde los detalles para mostrar siempre el valor correcto
    val gananciaCalculada = detalles.sumOf { detalle ->
        detalle.subtotal - (detalle.precioCompra * detalle.cantidad)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(GrisClaro.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
            .padding(14.dp)
    ) {
        DatoResumenResponsive(
            icon = Icons.Default.Person,
            label = "Vendedor",
            valor = venta.nombreVendedor ?: venta.usuarioCorreo?.substringBefore("@") ?: "-"
        )

        Spacer(modifier = Modifier.height(10.dp))

        DatoResumenResponsive(
            icon = Icons.Default.AttachMoney,
            label = "Método Pago",
            valor = venta.metodoPago.uppercase()
        )

        Spacer(modifier = Modifier.height(10.dp))

        DatoResumenResponsive(
            icon = Icons.Default.CalendarToday,
            label = "Fecha",
            valor = formatearFechaHora(venta.fecha)
        )

        Spacer(modifier = Modifier.height(10.dp))

        DatoResumenResponsive(
            icon = Icons.Default.ShoppingCart,
            label = "Total Venta",
            valor = "S/ ${String.format(Locale.US, "%.2f", venta.total)}",
            colorValor = CelesteOscuro,
            destacado = true
        )

        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(color = GrisSuave.copy(alpha = 0.3f))
        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.AutoMirrored.Filled.TrendingUp,
                    null,
                    tint = Verde,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    "Ganancia Neta:",
                    fontWeight = FontWeight.Medium,
                    color = AzulProfundo,
                    fontSize = 14.sp
                )
            }
            Text(
                text = "S/ ${String.format(Locale.US, "%.2f", gananciaCalculada)}",
                fontWeight = FontWeight.Bold,
                color = Verde,
                fontSize = 16.sp
            )
        }
    }
}

@Composable
fun DatoResumenResponsive(
    icon: ImageVector,
    label: String,
    valor: String,
    colorValor: Color = AzulProfundo,
    destacado: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f, fill = false)
        ) {
            Icon(
                icon,
                null,
                tint = CelesteOscuro,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                "$label:",
                fontWeight = FontWeight.Medium,
                color = GrisSuave,
                fontSize = 13.sp
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        Text(
            text = valor,
            fontWeight = if (destacado) FontWeight.Bold else FontWeight.SemiBold,
            color = colorValor,
            fontSize = if (destacado) 15.sp else 13.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun ItemDetalleExtendido(detalle: DetalleVentaLocal) {
    val ganancia = detalle.subtotal - (detalle.precioCompra * detalle.cantidad)
    val gananciaFormateada = String.format(Locale.US, "%.2f", ganancia)
    val unidad = if (detalle.tipoUnidad == TipoUnidad.KILOGRAMO) "Kg" else "Und"
    val cantidadFormateada = if (detalle.tipoUnidad == TipoUnidad.KILOGRAMO) {
        String.format(Locale.US, "%.3f", detalle.cantidad)
    } else {
        detalle.cantidad.toInt().toString()
    }

    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Blanco),
        elevation = CardDefaults.cardElevation(1.dp),
        border = BorderStroke(1.dp, GrisClaro.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    text = detalle.nombreProducto,
                    fontWeight = FontWeight.Bold,
                    color = AzulProfundo,
                    fontSize = 14.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                    color = CelesteOscuro,
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = "$cantidadFormateada $unidad",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Blanco,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Category, null, tint = GrisSuave, modifier = Modifier.size(12.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        detalle.categoria,
                        fontSize = 11.sp,
                        color = GrisSuave
                    )
                }

                if (detalle.codigoBarras.isNotBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.QrCodeScanner, null, tint = GrisSuave, modifier = Modifier.size(12.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            detalle.codigoBarras,
                            fontSize = 11.sp,
                            color = GrisSuave,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = 100.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = GrisClaro.copy(alpha = 0.4f))
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("P. Compra", fontSize = 10.sp, color = GrisSuave)
                    Text(
                        "S/ ${String.format(Locale.US, "%.2f", detalle.precioCompra)}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = GrisSuave
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("P. Venta", fontSize = 10.sp, color = GrisSuave)
                    Text(
                        "S/ ${String.format(Locale.US, "%.2f", detalle.precioUnitario)}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = AzulProfundo
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text("Subtotal", fontSize = 10.sp, color = GrisSuave)
                    Text(
                        "S/ ${String.format(Locale.US, "%.2f", detalle.subtotal)}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = CelesteOscuro
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Surface(
                color = Verde.copy(alpha = 0.1f),
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.AutoMirrored.Filled.TrendingUp,
                            null,
                            tint = Verde,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            "Ganancia:",
                            fontSize = 11.sp,
                            color = Verde,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Text(
                        "S/ $gananciaFormateada",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Verde
                    )
                }
            }
        }
    }
}