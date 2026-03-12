package com.bodegaflorian.app.notificaciones.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.bodegaflorian.app.auth.ui.componentes.AuthBackground
import com.bodegaflorian.app.inventario.data.local.entidad.ProductoLocal
import com.bodegaflorian.app.util.theme.AzulProfundo
import com.bodegaflorian.app.util.theme.Blanco
import com.bodegaflorian.app.util.theme.GrisClaro
import com.bodegaflorian.app.util.theme.GrisSuave
import com.bodegaflorian.app.util.theme.Verde
import com.bodegaflorian.app.util.formatearFecha
import java.io.File


@OptIn(ExperimentalFoundationApi::class, ExperimentalFoundationApi::class)
@Composable
fun PantallaNotificaciones(
    viewModel: NotificacionesViewModel = hiltViewModel(),
    onVolver: () -> Unit
) {
    val listaAlertas by viewModel.listaAlertas.collectAsState()

    AuthBackground {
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
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Volver",
                        tint = AzulProfundo
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Text(
                    text = "Centro de Alertas",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = AzulProfundo
                )
            }

            if (listaAlertas.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = Verde,
                            modifier = Modifier.size(80.dp)
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        Text(
                            text = "¡Todo en orden!",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = AzulProfundo
                        )

                        Text(
                            text = "No tienes alertas pendientes",
                            color = GrisSuave
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(listaAlertas, key = { it.producto.id }) { item ->
                        ItemAlertaUnificado(item)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ItemAlertaUnificado(item: ProductoConAlertas) {
    val context = LocalContext.current
    val producto = item.producto
    val colorPrincipal = item.alertas.first().color

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .shadow(4.dp, RoundedCornerShape(12.dp)),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Blanco)
    ) {
        Box(
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .padding(end = 12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(topStart = 12.dp, bottomStart = 12.dp))
                        .background(colorPrincipal)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Spacer(modifier = Modifier.width(12.dp))

                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(GrisClaro),
                    contentAlignment = Alignment.Center
                ) {
                    val modeloImagen = remember(producto.rutaImagenLocal, producto.imagenUrl) {
                        when {
                            producto.rutaImagenLocal != null && File(producto.rutaImagenLocal).exists() -> File(producto.rutaImagenLocal)
                            producto.imagenUrl != null -> producto.imagenUrl
                            else -> null
                        }
                    }

                    if (modeloImagen != null) {
                        AsyncImage(
                            model = ImageRequest.Builder(context).data(modeloImagen).crossfade(true).build(),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Text(
                            text = producto.nombre.take(1).uppercase(),
                            fontWeight = FontWeight.Bold,
                            color = GrisSuave
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = producto.nombre,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = AzulProfundo,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        item.alertas.forEach { alerta ->
                            ChipAlerta(alerta, producto)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ChipAlerta(alerta: TipoAlerta, producto: ProductoLocal) {

    val diasSinVenta = if (alerta is TipoAlerta.SinMovimiento) {
        val fechaRef = producto.fechaUltimaVenta ?: producto.fechaCreacion
        (System.currentTimeMillis() - fechaRef) / (1000 * 60 * 60 * 24)
    } else 0

    val textoDetalle = when (alerta) {
        is TipoAlerta.Vencido -> "Venció el ${formatearFecha(producto.fechaVencimiento ?: 0)}"
        is TipoAlerta.PorVencer -> "Vence: ${formatearFecha(producto.fechaVencimiento ?: 0)}"
        is TipoAlerta.BajoStock -> "Stock bajo: ${if (producto.stock % 1.0 == 0.0) producto.stock.toInt() else producto.stock}"
        is TipoAlerta.SinMovimiento -> "Sin ventas hace $diasSinVenta días"
    }

    Surface(
        color = alerta.color.copy(alpha = 0.15f),
        shape = RoundedCornerShape(6.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, alerta.color.copy(alpha = 0.3f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Warning,
                contentDescription = null,
                tint = alerta.color,
                modifier = Modifier.size(12.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = textoDetalle,
                color = alerta.color.copy(alpha = 0.9f),
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}