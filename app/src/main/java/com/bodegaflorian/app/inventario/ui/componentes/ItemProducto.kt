package com.bodegaflorian.app.inventario.ui.componentes

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.Warning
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
import com.bodegaflorian.app.util.theme.AzulProfundo
import com.bodegaflorian.app.util.theme.Blanco
import com.bodegaflorian.app.util.theme.CelesteClaro
import com.bodegaflorian.app.util.theme.CelesteMuyClaro
import com.bodegaflorian.app.util.theme.CelesteOscuro
import com.bodegaflorian.app.util.theme.GrisClaro
import com.bodegaflorian.app.util.theme.GrisSuave
import com.bodegaflorian.app.util.theme.RojoError
import com.bodegaflorian.app.util.formatearFecha
import com.bodegaflorian.app.util.normalizarFecha
import java.io.File
import java.util.Locale

const val diasParaAlerta = 30L
@Composable
fun ItemProducto(
    producto: ProductoLocal,
    onEliminarClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    val esEstancado = remember(producto) {
        val fechaReferencia = producto.fechaUltimaVenta ?: producto.fechaCreacion
        val diferenciaMillis = System.currentTimeMillis() - fechaReferencia
        val diasSinMovimiento = diferenciaMillis / (1000 * 60 * 60 * 24)
        diasSinMovimiento >= diasParaAlerta
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .shadow(
                elevation = 8.dp,
                shape = RoundedCornerShape(16.dp),
                ambientColor = CelesteOscuro.copy(alpha = 0.1f),
                spotColor = CelesteOscuro.copy(alpha = 0.15f)
            ),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Blanco),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp)
        ) {
            if (esEstancado) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                        .background(Color(0xFFFFE0B2), RoundedCornerShape(8.dp)) // Fondo Naranja Suave
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Warning, null, tint = Color(0xFFF57C00), modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Sin ventas hace +$diasParaAlerta días",
                        color = Color(0xFFE65100),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.Top
            ) {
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

                    Spacer(modifier = Modifier.height(4.dp))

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

                IconButton(
                    onClick = onEliminarClick,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(RojoError.copy(alpha = 0.1f))
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Eliminar",
                        tint = RojoError,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            HorizontalDivider(
                color = CelesteClaro.copy(alpha = 0.5f),
                thickness = 1.dp
            )

            Spacer(modifier = Modifier.height(12.dp))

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
                    valor = producto.fechaVencimiento?.let { formatearFecha(it) } ?: "Sin fecha",
                    colorIcono = colorVencimiento,
                    colorTexto = colorVencimiento
                )

                DetalleItem(
                    icon = Icons.Default.Inventory,
                    etiqueta = "Stock",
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
                    colorIcono = CelesteOscuro
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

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
                PrecioItem(
                    etiqueta = "Compra ($sufijo)",
                    valor = "S/ ${String.format(Locale.getDefault(), "%.2f", producto.precioCompra)}",
                    colorValor = GrisSuave
                )

                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(40.dp)
                        .background(CelesteOscuro.copy(alpha = 0.3f))
                )

                PrecioItem(
                    etiqueta = "Venta ($sufijo)",
                    valor = "S/ ${String.format(Locale.getDefault(), "%.2f", producto.precioVenta)}",
                    colorValor = CelesteOscuro,
                    destacado = true
                )
            }
        }
    }
}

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
            modifier = Modifier.size(14.dp)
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
            modifier = Modifier.size(18.dp)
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
                lineHeight = 12.sp
            )
            Text(
                text = valor,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = colorTexto,
                lineHeight = 14.sp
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
            fontSize = if (destacado) 16.sp else 14.sp,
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
        diferencia <= unaSemanaMillis -> Color(0xFFFBC02D)
        else -> Color(0xFF4CAF50)
    }
}
