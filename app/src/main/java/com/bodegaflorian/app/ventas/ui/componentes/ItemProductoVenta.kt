package com.bodegaflorian.app.ventas.ui.componentes

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.bodegaflorian.app.inventario.data.local.entidad.ProductoLocal
import com.bodegaflorian.app.inventario.data.local.entidad.TipoUnidad
import com.bodegaflorian.app.util.theme.*
import com.bodegaflorian.app.util.formatearFecha
import com.bodegaflorian.app.util.normalizarFecha
import java.io.File
import java.util.Locale

@Composable
fun ItemProductoVenta(
    producto: ProductoLocal,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp, horizontal = 4.dp) // Pequeño margen externo
            .shadow(
                elevation = 6.dp,
                shape = RoundedCornerShape(16.dp),
                ambientColor = CelesteOscuro.copy(alpha = 0.1f),
                spotColor = CelesteOscuro.copy(alpha = 0.15f)
            ) ,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Blanco),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp)
        ) {
            // --- SECCIÓN SUPERIOR: IMAGEN Y DATOS BÁSICOS ---
            Row(
                verticalAlignment = Alignment.Top
            ) {
                // Imagen
                Box(
                    modifier = Modifier
                        .size(90.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            brush = Brush.linearGradient(
                                colors = listOf(CelesteMuyClaro, CelesteClaro.copy(alpha = 0.5f))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    val modeloImagen = remember(producto.rutaImagenLocal, producto.imagenUrl) {
                        when {
                            producto.rutaImagenLocal != null && File(producto.rutaImagenLocal).exists() -> {
                                File(producto.rutaImagenLocal)
                            }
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
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Image,
                            contentDescription = "Sin imagen",
                            tint = CelesteOscuro.copy(alpha = 0.5f),
                            modifier = Modifier.size(40.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                // Columna de Info
                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = producto.nombre,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = AzulProfundo,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    InfoChip(
                        icon = Icons.Default.Category,
                        texto = producto.categoria,
                        colorFondo = CelesteMuyClaro,
                        colorTexto = CelesteOscuro
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    if (producto.codigoBarras.isNotBlank()) {
                        InfoChip(
                            icon = Icons.Default.QrCode,
                            texto = producto.codigoBarras,
                            colorFondo = GrisClaro,
                            colorTexto = GrisSuave
                        )
                    }
                }

                // Botón de Acción (Agregar)
                IconButton(
                    onClick = onClick,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Verde.copy(alpha = 0.1f))
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Agregar",
                        tint = Verde,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            HorizontalDivider(
                color = CelesteClaro.copy(alpha = 0.3f),
                thickness = 1.dp
            )

            Spacer(modifier = Modifier.height(12.dp))

            // --- SECCIÓN MEDIA: VENCIMIENTO Y STOCK ---
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val colorVencimiento = if(producto.fechaVencimiento != null){
                    obtenerColorEstadoVencimiento(producto.fechaVencimiento)
                } else{
                    CelesteOscuro
                }
                DetalleItem(
                    icon = Icons.Default.CalendarMonth,
                    etiqueta = "Vencimiento",
                    valor = producto.fechaVencimiento?.let { formatearFecha(it) } ?: "N/A",
                    colorIcono = colorVencimiento,
                    colorTexto = colorVencimiento
                )

                // Lógica visual para Stock (Rojo si es bajo)
                val colorStock = if (producto.stock <= 5) RojoError else CelesteOscuro
                DetalleItem(
                    icon = Icons.Default.Inventory,
                    etiqueta = "Stock Disp.",
                    valor = if (producto.tipoUnidad == TipoUnidad.KILOGRAMO) {
                        "${producto.stock} kg"
                    } else {
                        val cantidad = if (producto.stock % 1.0 == 0.0) {
                            producto.stock.toInt().toString()
                        } else {
                            producto.stock.toString()
                        }
                        "$cantidad und"
                    },
                    colorIcono = colorStock,
                    colorTexto = colorStock
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // --- SECCIÓN INFERIOR: PRECIOS ---
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        brush = Brush.horizontalGradient(
                            colors = listOf(CelesteMuyClaro, CelesteClaro.copy(alpha = 0.3f))
                        )
                    )
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val sufijo = if (producto.tipoUnidad == TipoUnidad.KILOGRAMO) "x Kg" else "x Und"

                // Precio Compra (Informativo)
                PrecioItem(
                    etiqueta = "Compra ($sufijo)",
                    valor = "S/ ${String.format(Locale.US, "%.2f", producto.precioCompra)}",
                    colorValor = GrisSuave
                )

                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(30.dp)
                        .background(CelesteOscuro.copy(alpha = 0.3f))
                )

                // Precio Venta (Destacado)
                PrecioItem(
                    etiqueta = "Venta ($sufijo)",
                    valor = "S/ ${String.format(Locale.US, "%.2f", producto.precioVenta)}",
                    colorValor = CelesteOscuro,
                    destacado = true
                )
            }
        }
    }
}

// --- COMPONENTES AUXILIARES (Copiados de Inventario) ---

@Composable
private fun InfoChip(
    icon: ImageVector,
    texto: String,
    colorFondo: Color,
    colorTexto: Color
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(colorFondo)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colorTexto,
            modifier = Modifier.size(12.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = texto,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = colorTexto,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun DetalleItem(
    icon: ImageVector,
    etiqueta: String,
    valor: String,
    colorIcono: Color,
    colorTexto: Color = AzulProfundo
) {
    Row(
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colorIcono,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Column(
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = etiqueta,
                fontSize = 10.sp,
                color = GrisSuave,
                fontWeight = FontWeight.Medium,
                lineHeight = 10.sp
            )
            Text(
                text = valor,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = colorTexto
            )
        }
    }
}

@Composable
private fun PrecioItem(
    etiqueta: String,
    valor: String,
    colorValor: Color,
    destacado: Boolean = false
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = etiqueta,
            fontSize = 10.sp,
            color = GrisSuave,
            fontWeight = FontWeight.Medium
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = valor,
            fontSize = if (destacado) 18.sp else 14.sp,
            fontWeight = if (destacado) FontWeight.Bold else FontWeight.SemiBold,
            color = colorValor
        )
    }
}

private fun obtenerColorEstadoVencimiento(fechaVencimiento: Long): Color {
    val hoy = normalizarFecha(System.currentTimeMillis())
    val vencimiento = normalizarFecha(fechaVencimiento)
    val diferencia = vencimiento - hoy
    val unaSemanaMillis = 7 * 24 * 60 * 60 * 1000L

    return when {
        vencimiento < hoy -> RojoError
        diferencia <= unaSemanaMillis -> Color(0xFFFBC02D) // Amarillo/Naranja
        else -> Color(0xFF4CAF50) // Verde
    }
}