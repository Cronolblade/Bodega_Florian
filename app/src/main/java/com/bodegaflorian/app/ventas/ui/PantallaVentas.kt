package com.bodegaflorian.app.ventas.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import com.bodegaflorian.app.auth.ui.componentes.AuthBackground
import com.bodegaflorian.app.inventario.data.local.entidad.ProductoLocal
import com.bodegaflorian.app.inventario.data.local.entidad.TipoUnidad
import com.bodegaflorian.app.util.theme.*
import com.bodegaflorian.app.ventas.ui.componentes.DialogoCalculadora
import com.bodegaflorian.app.ventas.ui.componentes.ItemProductoVenta
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaVentas(
    viewModel: VentasViewModel = hiltViewModel(),
    onVolver: () -> Unit,
    onIrAlCarrito: () -> Unit,
    onIrAEscaner: () -> Unit,
    onIrAHistorial: () -> Unit
) {
    val state by viewModel.state.collectAsState()
    var productoSeleccionadoParaCalculo by remember { mutableStateOf<ProductoLocal?>(null) }

    val lifecycleOwner = LocalLifecycleOwner.current
    val lifecycleState by lifecycleOwner.lifecycle.currentStateAsState()
    val estaActiva = lifecycleState.isAtLeast(Lifecycle.State.RESUMED)

    if (productoSeleccionadoParaCalculo != null) {
        DialogoCalculadora(
            producto = productoSeleccionadoParaCalculo!!,
            onDismiss = { productoSeleccionadoParaCalculo = null },
            onConfirmar = { cantidad ->
                viewModel.agregarProductoAlCarrito(productoSeleccionadoParaCalculo!!, cantidad)
                productoSeleccionadoParaCalculo = null
            }
        )
    }

    Scaffold(
        topBar = { },
        bottomBar = {
            if (state.carrito.isNotEmpty()) {
                Surface(
                    color = AzulProfundo,
                    shadowElevation = 16.dp,
                    shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(16.dp)
                            .clickable { onIrAlCarrito() },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Blanco.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${state.carrito.size}",
                                    color = Blanco,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Total a Cobrar", color = Blanco.copy(alpha = 0.7f), fontSize = 12.sp)
                                Text(
                                    text = "S/ ${String.format(Locale.US, "%.2f", state.totalVenta)}",
                                    color = Blanco,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp
                                )
                            }
                        }

                        Button(
                            onClick = onIrAlCarrito,
                            colors = ButtonDefaults.buttonColors(containerColor = Verde),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(Icons.Default.ShoppingCart, null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Carrito")
                        }
                    }
                }
            }
        }
    ) { paddingValues ->
        AuthBackground {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onVolver,
                        modifier = Modifier
                            .size(42.dp)
                            .shadow(6.dp, CircleShape)
                            .clip(CircleShape)
                            .background(Blanco)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            "Volver",
                            tint = AzulProfundo,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .shadow(6.dp, CircleShape)
                            .clip(CircleShape)
                            .background(
                                brush = Brush.linearGradient(
                                    colors = listOf(Verde, CelesteOscuro)
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.PointOfSale,
                            contentDescription = null,
                            tint = Blanco,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Venta",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = AzulProfundo
                        )
                        Text(
                            text = "${state.productosFiltrados.size} productos disponibles",
                            fontSize = 12.sp,
                            color = GrisSuave
                        )
                    }
                    IconButton(
                        onClick = onIrAHistorial,
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(CelesteMuyClaro)
                    ) {
                        Icon(
                            Icons.Default.History,
                            "Historial",
                            tint = CelesteOscuro,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .shadow(
                            elevation = 8.dp,
                            shape = RoundedCornerShape(20.dp),
                            ambientColor = CelesteOscuro.copy(alpha = 0.1f),
                            spotColor = CelesteOscuro.copy(alpha = 0.15f)
                        )
                        .zIndex(1f),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Blanco),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        OutlinedTextField(
                            value = state.busqueda,
                            onValueChange = { viewModel.onBusquedaChange(it) },
                            label = { Text("Buscar producto", color = GrisSuave) },
                            modifier = Modifier.fillMaxWidth(),
                            leadingIcon = {
                                Icon(
                                    Icons.Default.Search,
                                    contentDescription = null,
                                    tint = CelesteOscuro
                                )
                            },
                            trailingIcon = {
                                Row {
                                    if (state.busqueda.isNotEmpty()) {
                                        IconButton(onClick = { viewModel.onBusquedaChange("") }) {
                                            Icon(
                                                Icons.Default.Close,
                                                contentDescription = "Borrar",
                                                tint = GrisSuave
                                            )
                                        }
                                    }
                                    IconButton(onClick = onIrAEscaner) {
                                        Icon(
                                            Icons.Default.QrCodeScanner,
                                            contentDescription = "Escanear",
                                            tint = CelesteOscuro
                                        )
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = obtenerColoresInput(hayError = false)
                        )

                        if (state.categorias.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(12.dp))
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                item {
                                    FilterChip(
                                        selected = state.categoriaSeleccionada == null,
                                        onClick = { viewModel.onCategoriaFilterChange(null) },
                                        label = { Text("Todas", fontSize = 12.sp) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = CelesteOscuro,
                                            selectedLabelColor = Blanco,
                                            containerColor = GrisClaro,
                                            labelColor = AzulProfundo
                                        ),
                                        shape = RoundedCornerShape(20.dp)
                                    )
                                }
                                items(state.categorias) { cat ->
                                    FilterChip(
                                        selected = state.categoriaSeleccionada == cat.nombre,
                                        onClick = { viewModel.onCategoriaFilterChange(cat.nombre) },
                                        label = { Text(cat.nombre, fontSize = 12.sp) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = CelesteOscuro,
                                            selectedLabelColor = Blanco,
                                            containerColor = GrisClaro,
                                            labelColor = AzulProfundo
                                        ),
                                        shape = RoundedCornerShape(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (state.productosFiltrados.isEmpty() && state.busqueda.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                Icons.Default.Search,
                                contentDescription = null,
                                tint = GrisSuave,
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                "No se encontraron productos",
                                color = GrisSuave,
                                fontSize = 14.sp
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(
                            top = 8.dp,
                            bottom = if (state.carrito.isNotEmpty()) 100.dp else 16.dp,
                            start = 16.dp,
                            end = 16.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .weight(1f)
                    ) {
                        items(state.productosFiltrados, key = { it.id }) { producto ->
                            ItemProductoVenta(
                                producto = producto,
                                onClick = {
                                    if (estaActiva) {
                                        if (producto.tipoUnidad == TipoUnidad.UNIDAD) {
                                            viewModel.agregarProductoAlCarrito(producto, 1.0)
                                        } else {
                                            productoSeleccionadoParaCalculo = producto
                                        }
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}