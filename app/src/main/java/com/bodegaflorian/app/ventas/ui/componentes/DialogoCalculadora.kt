package com.bodegaflorian.app.ventas.ui.componentes

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Discount
import androidx.compose.material.icons.filled.Scale
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.bodegaflorian.app.inventario.data.local.entidad.ProductoLocal
import com.bodegaflorian.app.inventario.data.local.entidad.TipoUnidad
import com.bodegaflorian.app.util.theme.*
import java.util.Locale

@Composable
fun DialogoCalculadora(
    producto: ProductoLocal,
    onDismiss: () -> Unit,
    onConfirmar: (cantidad: Double) -> Unit
) {
    if (producto.tipoUnidad == TipoUnidad.KILOGRAMO) {
        CalculadoraPeso(producto, onDismiss, onConfirmar)
    } else {
        ContadorUnidades(producto, onDismiss, onConfirmar)
    }
}

@Composable
fun CalculadoraPeso(
    producto: ProductoLocal,
    onDismiss: () -> Unit,
    onConfirmar: (Double) -> Unit
) {
    var esModoPeso by remember { mutableStateOf(true) }

    var pesoInput by remember { mutableStateOf("") }
    var precioInput by remember { mutableStateOf("") }

    val kilosFinales = remember(pesoInput) { pesoInput.toDoubleOrNull() ?: 0.0 }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Blanco),
            modifier = Modifier.shadow(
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
                                colors = listOf(Verde, CelesteOscuro)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Scale,
                        contentDescription = null,
                        tint = Blanco,
                        modifier = Modifier.size(28.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = producto.nombre,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = AzulProfundo
                )

                Spacer(modifier = Modifier.height(4.dp))

                Surface(
                    color = CelesteMuyClaro,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "S/ ${String.format(Locale.US, "%.2f", producto.precioVenta)} x Kg",
                        fontSize = 14.sp,
                        color = CelesteOscuro,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Mostrar stock disponible
                Surface(
                    color = Verde.copy(alpha = 0.15f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "📦 Stock: ${formatearPeso(producto.stock)} Kg",
                        fontSize = 13.sp,
                        color = Verde,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Selector de modo mejorado
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(GrisClaro)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    BotonSelector(
                        texto = "Por Peso",
                        icono = Icons.Default.Scale,
                        seleccionado = esModoPeso,
                        onClick = { esModoPeso = true },
                        modifier = Modifier.weight(1f)
                    )
                    BotonSelector(
                        texto = "Por Precio",
                        icono = Icons.Default.AttachMoney,
                        seleccionado = !esModoPeso,
                        onClick = { esModoPeso = false },
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                if (esModoPeso) {
                    OutlinedTextField(
                        value = pesoInput,
                        onValueChange = { nuevoPeso ->
                            if (esNumeroValido(nuevoPeso)) {
                                pesoInput = nuevoPeso
                                val peso = nuevoPeso.toDoubleOrNull() ?: 0.0
                                val precioEquivalente = peso * producto.precioVenta
                                precioInput = if (nuevoPeso.isNotEmpty()) String.format(
                                    Locale.US,
                                    "%.2f",
                                    precioEquivalente
                                ) else ""
                            }
                        },
                        label = { Text("¿Cuántos Kilos?") },
                        trailingIcon = { Icon(Icons.Default.Scale, null, tint = CelesteOscuro) },
                        suffix = { Text("Kg", color = GrisSuave) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = obtenerColoresInput(false)
                    )

                    if (precioInput.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Surface(
                            color = Verde.copy(alpha = 0.1f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Total: ",
                                    color = AzulProfundo,
                                    fontSize = 16.sp
                                )
                                Text(
                                    text = "S/ $precioInput",
                                    color = Verde,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 20.sp
                                )
                            }
                        }
                    }

                } else {
                    OutlinedTextField(
                        value = precioInput,
                        onValueChange = { nuevoPrecio ->
                            if (esNumeroValido(nuevoPrecio)) {
                                precioInput = nuevoPrecio
                                val dinero = nuevoPrecio.toDoubleOrNull() ?: 0.0
                                if (producto.precioVenta > 0) {
                                    val pesoEquivalente = dinero / producto.precioVenta
                                    pesoInput = if (nuevoPrecio.isNotEmpty()) String.format(
                                        Locale.US,
                                        "%.3f",
                                        pesoEquivalente
                                    ) else ""
                                }
                            }
                        },
                        label = { Text("¿Cuánto quiere pagar?") },
                        trailingIcon = { Icon(Icons.Default.AttachMoney, null, tint = Verde) },
                        prefix = { Text("S/ ", color = GrisSuave) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = obtenerColoresInput(false)
                    )

                    if (pesoInput.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Surface(
                            color = CelesteOscuro.copy(alpha = 0.1f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Peso: ",
                                    color = AzulProfundo,
                                    fontSize = 16.sp
                                )
                                Text(
                                    text = "$pesoInput Kg",
                                    color = CelesteOscuro,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 20.sp
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Botones de acción mejorados
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        border = BorderStroke(1.dp, GrisSuave),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Cancelar", color = GrisSuave)
                    }
                    Button(
                        onClick = {
                            if (kilosFinales > 0) onConfirmar(kilosFinales)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CelesteOscuro),
                        enabled = kilosFinales > 0,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.ShoppingCart, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Agregar")
                    }
                }
            }
        }
    }
}

@Composable
private fun BotonSelector(
    texto: String,
    icono: androidx.compose.ui.graphics.vector.ImageVector,
    seleccionado: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(44.dp),
        color = if (seleccionado) CelesteOscuro else Blanco,
        shape = RoundedCornerShape(10.dp),
        shadowElevation = if (seleccionado) 4.dp else 0.dp
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icono,
                contentDescription = null,
                tint = if (seleccionado) Blanco else GrisSuave,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = texto,
                color = if (seleccionado) Blanco else AzulProfundo,
                fontWeight = if (seleccionado) FontWeight.Bold else FontWeight.Normal,
                fontSize = 13.sp
            )
        }
    }
}

private fun esNumeroValido(texto: String): Boolean {
    return texto.all { it.isDigit() || it == '.' } && texto.count { it == '.' } <= 1
}

private fun formatearPeso(peso: Double): String {
    return when {
        peso == peso.toLong().toDouble() -> peso.toLong().toString() // Entero: 12
        (peso * 10) == (peso * 10).toLong().toDouble() -> String.format(Locale.US, "%.1f", peso) // 1 decimal: 12.5
        (peso * 100) == (peso * 100).toLong().toDouble() -> String.format(Locale.US, "%.2f", peso) // 2 decimales: 12.25
        else -> String.format(Locale.US, "%.3f", peso) // 3 decimales: 12.250
    }
}

@Composable
fun ContadorUnidades(producto: ProductoLocal, onDismiss: () -> Unit, onConfirmar: (Double) -> Unit) {
    var cantidad by remember { mutableStateOf(1) }

    // Calcular precio considerando ofertas (solo para múltiplos exactos)
    val tieneOferta = producto.cantidadOferta > 0 && producto.precioOferta > 0
    val cantidadOfertaInt = producto.cantidadOferta.toInt()
    val esMultiploExacto = tieneOferta && cantidad > 0 && (cantidad % cantidadOfertaInt == 0)
    val gruposOferta = if (esMultiploExacto) cantidad / cantidadOfertaInt else 0

    // Solo aplicar oferta si es múltiplo exacto
    val totalPrecio = if (esMultiploExacto) {
        gruposOferta * producto.precioOferta
    } else {
        cantidad * producto.precioVenta
    }

    val precioSinOferta = cantidad * producto.precioVenta
    val ahorro = if (esMultiploExacto) precioSinOferta - totalPrecio else 0.0

    // Calcular cuántas unidades faltan para la siguiente oferta
    val unidadesParaSiguienteOferta = if (tieneOferta && !esMultiploExacto) {
        cantidadOfertaInt - (cantidad % cantidadOfertaInt)
    } else 0

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Blanco),
            modifier = Modifier.shadow(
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
                                colors = listOf(Verde, CelesteOscuro)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.ShoppingCart,
                        contentDescription = null,
                        tint = Blanco,
                        modifier = Modifier.size(28.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = producto.nombre,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = AzulProfundo
                )

                Spacer(modifier = Modifier.height(4.dp))

                // Precio unitario normal
                Surface(
                    color = CelesteMuyClaro,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "S/ ${String.format(Locale.US, "%.2f", producto.precioVenta)} c/u",
                        fontSize = 14.sp,
                        color = CelesteOscuro,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }

                // Mostrar oferta si existe
                if (tieneOferta) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        color = Verde.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, Verde.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Discount,
                                contentDescription = null,
                                tint = Verde,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Llevando ${producto.cantidadOferta.toInt()} por S/ ${String.format(Locale.US, "%.2f", producto.precioOferta)}",
                                fontSize = 13.sp,
                                color = Verde,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Contador mejorado
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    FilledIconButton(
                        onClick = { if (cantidad > 1) cantidad-- },
                        modifier = Modifier.size(48.dp),
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = GrisClaro
                        ),
                        shape = CircleShape
                    ) {
                        Text("-", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = AzulProfundo)
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 32.dp)
                    ) {
                        Text(
                            "$cantidad",
                            fontSize = 40.sp,
                            fontWeight = FontWeight.Bold,
                            color = AzulProfundo
                        )
                        Text(
                            text = if (cantidad == 1) "unidad" else "unidades",
                            fontSize = 12.sp,
                            color = GrisSuave
                        )
                    }

                    FilledIconButton(
                        onClick = { cantidad++ },
                        modifier = Modifier.size(48.dp),
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = CelesteOscuro
                        ),
                        shape = CircleShape
                    ) {
                        Text("+", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Blanco)
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Total con desglose si hay oferta
                Surface(
                    color = if (esMultiploExacto) Verde.copy(alpha = 0.1f) else CelesteMuyClaro,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Si hay oferta aplicada (múltiplo exacto), mostrar desglose
                        if (esMultiploExacto) {
                            Text(
                                text = "${gruposOferta}x oferta (${gruposOferta * cantidadOfertaInt} und) = S/ ${String.format(Locale.US, "%.2f", totalPrecio)}",
                                fontSize = 11.sp,
                                color = Verde
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                        } else if (tieneOferta && unidadesParaSiguienteOferta > 0) {
                            // Mostrar sugerencia para completar la oferta
                            Text(
                                text = "💡 Agrega $unidadesParaSiguienteOferta más para aplicar oferta",
                                fontSize = 11.sp,
                                color = CelesteOscuro
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                        }

                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Total: ",
                                color = AzulProfundo,
                                fontSize = 16.sp
                            )
                            Text(
                                text = "S/ ${String.format(Locale.US, "%.2f", totalPrecio)}",
                                color = if (esMultiploExacto) Verde else AzulProfundo,
                                fontWeight = FontWeight.Bold,
                                fontSize = 20.sp
                            )
                        }

                        // Mostrar ahorro si aplica
                        if (ahorro > 0.001) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "¡Ahorras S/ ${String.format(Locale.US, "%.2f", ahorro)}!",
                                fontSize = 12.sp,
                                color = Verde,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                Button(
                    onClick = { onConfirmar(cantidad.toDouble()) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CelesteOscuro),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.ShoppingCart, null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Agregar $cantidad al carrito",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }
            }
        }
    }
}