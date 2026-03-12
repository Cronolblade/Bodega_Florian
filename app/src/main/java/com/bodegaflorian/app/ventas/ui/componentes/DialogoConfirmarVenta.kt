package com.bodegaflorian.app.ventas.ui.componentes

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.bodegaflorian.app.inventario.data.local.entidad.TipoUnidad
import com.bodegaflorian.app.util.theme.*
import com.bodegaflorian.app.ventas.ui.modelo.ItemCarrito
import java.util.Locale

@Composable
fun DialogoConfirmarVenta(
    carrito: List<ItemCarrito>,
    totalVenta: Double,
    metodoPago: String,
    estaCargando: Boolean,
    onDismiss: () -> Unit,
    onConfirmar: () -> Unit
) {
    Dialog(onDismissRequest = { if (!estaCargando) onDismiss() }) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Blanco),
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = 16.dp,
                    shape = RoundedCornerShape(24.dp),
                    ambientColor = CelesteOscuro.copy(alpha = 0.1f),
                    spotColor = CelesteOscuro.copy(alpha = 0.15f)
                ),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Ícono decorativo
                Box(
                    modifier = Modifier
                        .size(56.dp)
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
                        Icons.Default.Receipt,
                        contentDescription = null,
                        tint = Blanco,
                        modifier = Modifier.size(28.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "Confirmar Venta",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = AzulProfundo
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Método de pago
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = when (metodoPago) {
                            "YAPE" -> Icons.Default.Smartphone
                            "PLIN" -> Icons.Default.CreditCard
                            else -> Icons.Default.AttachMoney
                        },
                        contentDescription = null,
                        tint = CelesteOscuro,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = metodoPago,
                        fontSize = 14.sp,
                        color = CelesteOscuro,
                        fontWeight = FontWeight.Medium
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                HorizontalDivider(color = GrisClaro)

                Spacer(modifier = Modifier.height(12.dp))

                // Lista de productos
                Text(
                    text = "Resumen (${carrito.size} productos)",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = GrisSuave,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 200.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(carrito) { item ->
                        ItemResumenVenta(item)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                HorizontalDivider(color = GrisClaro)

                Spacer(modifier = Modifier.height(16.dp))

                // Total
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "TOTAL A PAGAR",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = AzulProfundo
                    )
                    Text(
                        text = "S/ ${String.format(Locale.US, "%.2f", totalVenta)}",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = Verde
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Botones
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = GrisSuave
                        ),
                        enabled = !estaCargando
                    ) {
                        Text("Cancelar", fontWeight = FontWeight.Medium)
                    }

                    Button(
                        onClick = onConfirmar,
                        modifier = Modifier
                            .weight(1.2f)
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Verde,
                            contentColor = Blanco
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        enabled = !estaCargando
                    ) {
                        if (estaCargando) {
                            CircularProgressIndicator(
                                color = Blanco,
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                Icons.Default.CheckCircle,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Confirmar",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ItemResumenVenta(item: ItemCarrito) {
    val tieneOferta = item.producto.cantidadOferta > 0 && item.producto.precioOferta > 0
    val cantidadOfertaInt = item.producto.cantidadOferta.toInt()
    val esMultiploExacto = tieneOferta && item.cantidad > 0 && (item.cantidad.toInt() % cantidadOfertaInt == 0)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                color = if (esMultiploExacto) Verde.copy(alpha = 0.08f) else GrisClaro.copy(alpha = 0.5f),
                shape = RoundedCornerShape(8.dp)
            )
            .padding(10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.producto.nombre,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = AzulProfundo,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = if (item.producto.tipoUnidad == TipoUnidad.KILOGRAMO) {
                    "${String.format(Locale.US, "%.3f", item.cantidad)} Kg × S/${String.format(Locale.US, "%.2f", item.precioUnitario)}"
                } else {
                    "${item.cantidad.toInt()} × S/${String.format(Locale.US, "%.2f", item.precioUnitario)}"
                },
                fontSize = 11.sp,
                color = GrisSuave
            )
            if (esMultiploExacto) {
                Text(
                    text = "🏷️ Oferta aplicada",
                    fontSize = 10.sp,
                    color = Verde,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        Text(
            text = "S/ ${String.format(Locale.US, "%.2f", item.subtotal)}",
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = if (esMultiploExacto) Verde else CelesteOscuro
        )
    }
}
