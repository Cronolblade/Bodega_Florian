package com.bodegaflorian.app.ventas.ui

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bodegaflorian.app.auth.ui.componentes.AuthBackground
import com.bodegaflorian.app.inventario.data.local.entidad.ProductoLocal
import com.bodegaflorian.app.inventario.data.local.entidad.TipoUnidad
import com.bodegaflorian.app.util.theme.*
import com.bodegaflorian.app.ventas.ui.componentes.DialogoCalculadora
import com.bodegaflorian.app.ventas.ui.componentes.DialogoConfirmarVenta
import com.bodegaflorian.app.ventas.ui.modelo.ItemCarrito
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaCarrito(
    viewModel: VentasViewModel,
    onVolver: () -> Unit,
    onVentaTerminada: () -> Unit
) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    var metodoPagoSeleccionado by remember { mutableStateOf("EFECTIVO") }

    var productoAEditar by remember{ mutableStateOf<ProductoLocal?>(null) }
    var mostrarDialogoConfirmacion by remember { mutableStateOf(false) }

    LaunchedEffect(state.ventaExitosa, state.mensajeError) {
        if (state.ventaExitosa) {
            Toast.makeText(context, "¡Venta registrada con éxito!", Toast.LENGTH_LONG).show()
            viewModel.resetearEstadoVenta()
            onVentaTerminada()
        }
        if (state.mensajeError != null) {
            Toast.makeText(context, state.mensajeError, Toast.LENGTH_LONG).show()
            viewModel.resetearEstadoVenta()
        }
    }

    if (productoAEditar != null){
        DialogoCalculadora(
            producto =productoAEditar!!,
            onDismiss = {productoAEditar = null},
            onConfirmar = {nuevaCantidad ->
                viewModel.actualizarCantidadProducto(productoAEditar!!.id, nuevaCantidad)
                productoAEditar = null
            }
        )
    }

    if (mostrarDialogoConfirmacion) {
        DialogoConfirmarVenta(
            carrito = state.carrito,
            totalVenta = state.totalVenta,
            metodoPago = metodoPagoSeleccionado,
            estaCargando = state.estaCargando,
            onDismiss = { mostrarDialogoConfirmacion = false },
            onConfirmar = {
                viewModel.procesarVenta(metodoPagoSeleccionado)
            }
        )
    }

    // Cerrar diálogo cuando la venta sea exitosa
    LaunchedEffect(state.ventaExitosa) {
        if (state.ventaExitosa) {
            mostrarDialogoConfirmacion = false
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Detalle de Venta", color = AzulProfundo, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onVolver) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = AzulProfundo)
                    }
                },
                actions = {
                    if (state.carrito.isNotEmpty()) {
                        TextButton(onClick = { viewModel.limpiarCarrito() }) {
                            Text("Limpiar", color = RojoError)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Blanco)
            )
        },
        bottomBar = {
            if (state.carrito.isNotEmpty()) {
                Surface(
                    color = Blanco,
                    shadowElevation = 16.dp,
                    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .padding(20.dp)
                            .navigationBarsPadding()
                    ) {
                        Text("Método de Pago", fontWeight = FontWeight.Bold, color = AzulProfundo)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            ItemMetodoPago("Efectivo", Icons.Default.AttachMoney, metodoPagoSeleccionado == "EFECTIVO") {
                                metodoPagoSeleccionado = "EFECTIVO"
                            }
                            ItemMetodoPago("Yape", Icons.Default.Smartphone, metodoPagoSeleccionado == "YAPE") {
                                metodoPagoSeleccionado = "YAPE"
                            }
                            ItemMetodoPago("Plin", Icons.Default.CreditCard, metodoPagoSeleccionado == "PLIN") {
                                metodoPagoSeleccionado = "PLIN"
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Column {
                                Text("Total a Pagar", color = GrisSuave, fontSize = 14.sp)
                                Text(
                                    "S/ ${String.format(Locale.US, "%.2f", state.totalVenta)}",
                                    fontSize = 28.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AzulProfundo
                                )
                            }

                            Button(
                                onClick = { mostrarDialogoConfirmacion = true },
                                modifier = Modifier
                                    .height(56.dp)
                                    .width(160.dp),
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = CelesteOscuro),
                                elevation = ButtonDefaults.buttonElevation(8.dp)
                            ) {
                                Text("COBRAR", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    ) { padding ->
        AuthBackground {
            if (state.carrito.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Default.ShoppingCart,
                            contentDescription = null,
                            tint = GrisClaro,
                            modifier = Modifier.size(80.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text("El carrito está vacío", color = GrisSuave, fontSize = 18.sp)
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(
                        top = padding.calculateTopPadding() + 16.dp,
                        bottom = padding.calculateBottomPadding() + 16.dp,
                        start = 16.dp,
                        end = 16.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(state.carrito, key = { it.producto.id }) { item ->
                        ItemCarritoDetalle(
                            item = item,
                            stockDisponible = item.producto.stock,
                            onEliminar = { viewModel.eliminarDelCarrito(item.producto.id) },
                            onAumentarUnd = {
                                viewModel.actualizarCantidadProducto(item.producto.id, item.cantidad + 1)
                            },
                            onDisminuirUnd = {
                                if (item.cantidad > 1) {
                                    viewModel.actualizarCantidadProducto(item.producto.id, item.cantidad - 1)
                                }
                            },
                            onEditarPeso = {
                                productoAEditar = item.producto
                            },
                            onLimiteStock = {
                                Toast.makeText(
                                    context,
                                    "Stock máximo alcanzado para ${item.producto.nombre}",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ItemCarritoDetalle(
    item: ItemCarrito,
    stockDisponible: Double,
    onEliminar: () -> Unit,
    onAumentarUnd: () -> Unit,
    onDisminuirUnd: () -> Unit,
    onEditarPeso: () -> Unit,
    onLimiteStock: () -> Unit
) {
    val tieneOferta = item.producto.cantidadOferta > 0 && item.producto.precioOferta > 0
    val cantidadOfertaInt = item.producto.cantidadOferta.toInt()
    val esMultiploExacto = tieneOferta && item.cantidad > 0 && (item.cantidad.toInt() % cantidadOfertaInt == 0)
    val gruposOferta = if (esMultiploExacto) (item.cantidad / item.producto.cantidadOferta).toInt() else 0
    val llegoAlLimite = item.cantidad >= stockDisponible

    Card(
        colors = CardDefaults.cardColors(containerColor = Blanco),
        elevation = CardDefaults.cardElevation(4.dp),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .padding(12.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.producto.nombre,
                    fontWeight = FontWeight.Bold,
                    color = AzulProfundo,
                    fontSize = 15.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Unit: S/ ${String.format(Locale.US, "%.2f", item.precioUnitario)}",
                    color = GrisSuave,
                    fontSize = 12.sp
                )
                if (esMultiploExacto) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Surface(
                        color = Verde.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = "🏷️ ${gruposOferta}x oferta aplicada",
                            fontSize = 10.sp,
                            color = Verde,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                } else if (tieneOferta) {
                    val unidadesParaOferta = cantidadOfertaInt - (item.cantidad.toInt() % cantidadOfertaInt)
                    if (unidadesParaOferta < cantidadOfertaInt) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "💡 +$unidadesParaOferta para oferta",
                            fontSize = 10.sp,
                            color = CelesteOscuro
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            if (item.producto.tipoUnidad == TipoUnidad.UNIDAD) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .background(GrisClaro, RoundedCornerShape(50))
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    IconButton(
                        onClick = onDisminuirUnd,
                        enabled = item.cantidad > 1,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            Icons.Default.Remove,
                            null,
                            modifier = Modifier.size(16.dp),
                            tint = if (item.cantidad > 1) AzulProfundo else GrisSuave
                        )
                    }

                    Text(
                        text = item.cantidad.toInt().toString(),
                        fontWeight = FontWeight.Bold,
                        color = AzulProfundo,
                        fontSize = 14.sp,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )

                    IconButton(
                        onClick = {
                            if (llegoAlLimite) {
                                onLimiteStock()
                            } else {
                                onAumentarUnd()
                            }
                        },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            Icons.Default.Add,
                            null,
                            modifier = Modifier.size(16.dp),
                            tint = if (llegoAlLimite) GrisSuave else AzulProfundo
                        )
                    }
                }
            } else {
                Surface(
                    onClick = onEditarPeso,
                    color = CelesteMuyClaro,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, CelesteClaro)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${String.format(Locale.US, "%.3f", item.cantidad)} Kg",
                            color = CelesteOscuro,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            Icons.Default.Edit,
                            null,
                            tint = CelesteOscuro,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "S/ ${String.format(Locale.US, "%.2f", item.subtotal)}",
                    fontWeight = FontWeight.Bold,
                    color = if (esMultiploExacto) Verde else CelesteOscuro,
                    fontSize = 15.sp
                )

                IconButton(
                    onClick = onEliminar,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = "Eliminar",
                        tint = RojoError.copy(alpha = 0.8f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun ItemMetodoPago(
    nombre: String,
    icono: ImageVector,
    seleccionado: Boolean,
    onClick: () -> Unit
) {
    val colorFondo = if (seleccionado) CelesteOscuro else Blanco
    val colorBorde = if (seleccionado) CelesteOscuro else GrisClaro
    val colorIcono = if (seleccionado) Blanco else CelesteOscuro
    val elevation = if (seleccionado) 8.dp else 0.dp

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(
            onClick = onClick,
            modifier = Modifier.size(60.dp),
            shape = RoundedCornerShape(16.dp),
            color = colorFondo,
            border = BorderStroke(1.dp, colorBorde),
            shadowElevation = elevation
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icono,
                    contentDescription = nombre,
                    tint = colorIcono,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = nombre,
            fontSize = 12.sp,
            color = if (seleccionado) AzulProfundo else GrisSuave,
            fontWeight = if (seleccionado) FontWeight.Bold else FontWeight.Medium
        )
    }
}