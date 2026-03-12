package com.bodegaflorian.app.inventario.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalFocusManager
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
import com.bodegaflorian.app.inventario.data.modelo.CategoriaDto
import com.bodegaflorian.app.inventario.ui.componentes.FiltroCategoriaAutocompletado
import com.bodegaflorian.app.inventario.ui.componentes.ItemProducto
import com.bodegaflorian.app.util.theme.AzulProfundo
import com.bodegaflorian.app.util.theme.Blanco
import com.bodegaflorian.app.util.theme.CelesteClaro
import com.bodegaflorian.app.util.theme.CelesteOscuro
import com.bodegaflorian.app.util.theme.CelestePrimario
import com.bodegaflorian.app.util.theme.GrisSuave
import com.bodegaflorian.app.util.theme.RojoError
import com.bodegaflorian.app.util.theme.obtenerColoresInput

@Composable
fun PantallaInventario(
    viewModel: InventarioViewModel = hiltViewModel(),
    onVolver: () -> Unit,
    onIrACrearProducto: () -> Unit,
    onIrAEditarProducto: (String) -> Unit,
    onIrAPapelera: () -> Unit,
    onIrAEscaner: () -> Unit
) {
    val productos by viewModel.productosFiltrados.collectAsState()
    val textoBusqueda by viewModel.textoBusqueda.collectAsState()
    val categoriaSeleccionada by viewModel.categoriaSeleccionada.collectAsState()
    val listaCategorias by viewModel.categorias.collectAsState()
    var productoAEliminar by remember{ mutableStateOf<ProductoLocal?>(null)}

    val lifecycleOwner = LocalLifecycleOwner.current
    val lifecycleState by lifecycleOwner.lifecycle.currentStateAsState()
    val estaActiva = lifecycleState.isAtLeast(Lifecycle.State.RESUMED)

    AuthBackground {
        if(productoAEliminar != null){
            AlertDialog(
                onDismissRequest = { productoAEliminar = null},
                icon = { Icon(Icons.Default.Warning, contentDescription = null, tint = RojoError)},
                title = { Text(text = "Mover a la papelera")},
                text= {
                    Text("¿Estás seguro de que deseas eliminar \"${productoAEliminar?.nombre}\"?\n\nPodrás recuperarlo luego desde la papelera.")
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            productoAEliminar?.let { viewModel.eliminarProducto(it.id)}
                            productoAEliminar = null
                        }
                    ){
                        Text("Eliminar", color = RojoError, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { productoAEliminar = null}){
                        Text("Cancelar", color = GrisSuave)
                    }
                },
                containerColor = Blanco,
                titleContentColor = AzulProfundo,
                textContentColor = AzulProfundo
            )
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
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
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(CelesteClaro.copy(alpha = 0.3f))
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Volver",
                        tint = AzulProfundo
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
                                colors = listOf(CelestePrimario, CelesteOscuro)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Inventory2,
                        contentDescription = null,
                        tint = Blanco,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Inventario",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = AzulProfundo
                    )
                    Text(
                        text = "${productos.size} productos",
                        fontSize = 12.sp,
                        color = GrisSuave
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
                        value = textoBusqueda,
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
                                if (textoBusqueda.isNotEmpty()) {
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
                                        Icons.Default.CameraAlt,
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

                    Spacer(modifier = Modifier.height(10.dp))

                    FiltroCategoriaAutocompletado(
                        categorias = listaCategorias,
                        categoriaSeleccionada = categoriaSeleccionada,
                        onCategoriaChange = { viewModel.onCategoriaFiltroChange(it) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(productos, key = { it.id }) { producto ->
                    ItemProducto(
                        producto = producto,
                        onEliminarClick = {
                            if (estaActiva) productoAEliminar = producto
                        },
                        modifier = Modifier.clickable {
                            if (estaActiva) onIrAEditarProducto(producto.id)
                        }
                    )
                }

                if (productos.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 50.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = Icons.Default.Inventory2,
                                    contentDescription = null,
                                    tint = CelesteClaro,
                                    modifier = Modifier.size(64.dp)
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "No se encontraron productos",
                                    color = GrisSuave,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FloatingActionButton(
                    onClick = onIrAPapelera,
                    containerColor = RojoError.copy(alpha = 0.9f),
                    contentColor = Blanco,
                    modifier = Modifier
                        .size(48.dp)
                        .shadow(6.dp, CircleShape)
                ) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = "Papelera",
                        modifier = Modifier.size(22.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                FloatingActionButton(
                    onClick = onIrACrearProducto,
                    containerColor = CelesteOscuro,
                    contentColor = Blanco,
                    modifier = Modifier
                        .size(56.dp)
                        .shadow(8.dp, CircleShape)
                ) {
                    Icon(
                        Icons.Default.Add,
                        contentDescription = "Nuevo producto",
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        }
    }
}
