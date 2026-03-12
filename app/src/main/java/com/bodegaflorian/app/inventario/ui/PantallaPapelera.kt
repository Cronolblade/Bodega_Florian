package com.bodegaflorian.app.inventario.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.RestoreFromTrash
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.bodegaflorian.app.auth.ui.componentes.AuthBackground
import com.bodegaflorian.app.inventario.data.local.entidad.ProductoLocal
import com.bodegaflorian.app.util.theme.AzulProfundo
import com.bodegaflorian.app.util.theme.Blanco
import com.bodegaflorian.app.util.theme.CelesteClaro
import com.bodegaflorian.app.util.theme.CelesteMuyClaro
import com.bodegaflorian.app.util.theme.CelesteOscuro
import com.bodegaflorian.app.util.theme.GrisClaro
import com.bodegaflorian.app.util.theme.GrisSuave
import com.bodegaflorian.app.util.theme.RojoError
import java.io.File
import java.util.Locale

@Composable
fun PantallaPapelera(
    viewModel: InventarioViewModel = hiltViewModel(),
    onVolver: () -> Unit
) {
    val eliminados by viewModel.papelera.collectAsState(initial = emptyList())
    val context = LocalContext.current

    val matrix = remember { ColorMatrix().apply { setToSaturation(0f) } }

    var productoARestaurar by remember { mutableStateOf<ProductoLocal?>(null) }

    AuthBackground {
        if (productoARestaurar != null) {
            AlertDialog(
                onDismissRequest = { productoARestaurar = null },
                icon = { Icon(Icons.Default.Restore, contentDescription = null, tint = CelesteOscuro) },
                title = { Text(text = "Restaurar producto") },
                text = {
                    Text("¿Deseas restaurar \"${productoARestaurar?.nombre}\" al inventario activo?")
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            productoARestaurar?.let { viewModel.restaurarProducto(it.id) }
                            productoARestaurar = null
                        }
                    ) {
                        Text("Restaurar", color = CelesteOscuro, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { productoARestaurar = null }) {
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
                    .padding(horizontal = 8.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onVolver) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Volver",
                        tint = AzulProfundo
                    )
                }

                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .shadow(4.dp, CircleShape)
                        .clip(CircleShape)
                        .background(
                            brush = Brush.linearGradient(
                                colors = listOf(RojoError.copy(alpha = 0.8f), RojoError)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = null,
                        tint = Blanco,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column {
                    Text(
                        text = "Papelera",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = AzulProfundo
                    )
                    Text(
                        text = "${eliminados.size} productos eliminados",
                        fontSize = 11.sp,
                        color = GrisSuave
                    )
                }
            }

            if (eliminados.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.DeleteForever,
                            contentDescription = null,
                            tint = CelesteClaro,
                            modifier = Modifier.size(80.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Papelera vacía",
                            color = GrisSuave,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Los productos eliminados aparecerán aquí",
                            color = GrisSuave.copy(alpha = 0.7f),
                            fontSize = 13.sp
                        )
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(eliminados, key = { it.id }) { producto ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .shadow(
                                    elevation = 6.dp,
                                    shape = RoundedCornerShape(16.dp),
                                    ambientColor = CelesteOscuro.copy(alpha = 0.08f),
                                    spotColor = CelesteOscuro.copy(alpha = 0.12f)
                                ),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = Blanco),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .padding(12.dp)
                                    .fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(60.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(GrisClaro),
                                    contentAlignment = Alignment.Center
                                ) {
                                    val modeloImagen = remember(producto.rutaImagenLocal, producto.imagenUrl) {
                                        when {
                                            producto.rutaImagenLocal != null && File(producto.rutaImagenLocal).exists() -> File(
                                                producto.rutaImagenLocal
                                            )

                                            producto.imagenUrl != null -> producto.imagenUrl
                                            else -> null
                                        }
                                    }
                                    if (modeloImagen != null) {
                                        AsyncImage(
                                            model = ImageRequest.Builder(context)
                                                .data(modeloImagen)
                                                .crossfade(true)
                                                .build(),
                                            contentDescription = producto.nombre,
                                            contentScale = ContentScale.Crop,
                                            colorFilter = ColorFilter.colorMatrix(matrix),
                                            alpha = 0.6f,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.Image,
                                            contentDescription = "Sin imagen",
                                            tint = GrisSuave,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(14.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = producto.nombre,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        color = AzulProfundo.copy(alpha = 0.8f)
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "S/ ${String.format(Locale.getDefault(), "%.2f", producto.precioVenta)}",
                                        color = GrisSuave,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(CelesteClaro.copy(alpha = 0.1f))
                                            .padding(horizontal = 6.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            tint = CelesteOscuro,
                                            modifier = Modifier.size(10.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "Imagen almacenada",
                                            color = AzulProfundo,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }

                                FilledIconButton(
                                    onClick = { productoARestaurar = producto },
                                    modifier = Modifier.size(44.dp),
                                    colors = IconButtonDefaults.filledIconButtonColors(
                                        containerColor = CelesteMuyClaro,
                                        contentColor = CelesteOscuro
                                    )
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.RestoreFromTrash,
                                        contentDescription = "Restaurar",
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}