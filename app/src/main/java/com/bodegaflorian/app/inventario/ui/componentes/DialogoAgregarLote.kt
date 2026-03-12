package com.bodegaflorian.app.inventario.ui.componentes

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.bodegaflorian.app.inventario.data.local.entidad.TipoUnidad
import com.bodegaflorian.app.util.theme.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DialogoAgregarLote(
    tipoUnidad: String,
    onDismiss: () -> Unit,
    onConfirmar: (cantidad: Double, fechaVencimiento: Long?) -> Unit
) {
    var cantidad by remember { mutableStateOf("") }
    var fechaVencimiento by remember { mutableStateOf<Long?>(null) }
    var mostrarDatePicker by remember { mutableStateOf(false) }
    val datePickerState = rememberDatePickerState()

    val formatter = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).apply {
        timeZone = java.util.TimeZone.getTimeZone("UTC")
    }

    if (mostrarDatePicker) {
        DatePickerDialog(
            onDismissRequest = { mostrarDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let {
                            fechaVencimiento = it
                        }
                        mostrarDatePicker = false
                    }
                ) {
                    Text("Aceptar", color = CelesteOscuro)
                }
            },
            dismissButton = {
                TextButton(onClick = { mostrarDatePicker = false }) {
                    Text("Cancelar", color = GrisSuave)
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Blanco),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(
                            brush = Brush.linearGradient(
                                listOf(CelesteOscuro, CelesteClaro)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Add,
                        contentDescription = null,
                        tint = Blanco,
                        modifier = Modifier.size(28.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    "Agregar Nuevo Lote",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = AzulProfundo
                )

                Text(
                    "Ingresa la cantidad y fecha de vencimiento",
                    fontSize = 12.sp,
                    color = GrisSuave,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                )

                Spacer(modifier = Modifier.height(20.dp))

                OutlinedTextField(
                    value = cantidad,
                    onValueChange = { valor ->
                        val esValido = if (tipoUnidad == TipoUnidad.KILOGRAMO) {
                            valor.isEmpty() || valor.matches(Regex("^\\d*\\.?\\d*$"))
                        } else {
                            valor.isEmpty() || valor.all { it.isDigit() }
                        }
                        if (esValido) cantidad = valor
                    },
                    label = {
                        Text(
                            if (tipoUnidad == TipoUnidad.KILOGRAMO) "Cantidad (Kg)"
                            else "Cantidad (Unds)",
                            color = GrisSuave
                        )
                    },
                    leadingIcon = {
                        Icon(
                            Icons.Default.Inventory,
                            contentDescription = null,
                            tint = CelesteOscuro
                        )
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = obtenerColoresInput(hayError = false)
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = fechaVencimiento?.let { formatter.format(Date(it)) } ?: "",
                    onValueChange = {},
                    label = { Text("Fecha Vencimiento", color = GrisSuave) },
                    leadingIcon = {
                        Icon(
                            Icons.Default.CalendarToday,
                            contentDescription = null,
                            tint = CelesteOscuro
                        )
                    },
                    trailingIcon = {
                        if (fechaVencimiento != null) {
                            IconButton(onClick = { fechaVencimiento = null }) {
                                Icon(
                                    Icons.Default.Clear,
                                    contentDescription = "Limpiar fecha",
                                    tint = GrisSuave
                                )
                            }
                        } else {
                            IconButton(onClick = { mostrarDatePicker = true }) {
                                Icon(
                                    Icons.Default.DateRange,
                                    contentDescription = "Seleccionar fecha",
                                    tint = CelesteOscuro
                                )
                            }
                        }
                    },
                    readOnly = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { mostrarDatePicker = true },
                    shape = RoundedCornerShape(12.dp),
                    colors = obtenerColoresInput(hayError = false)
                )

                Spacer(modifier = Modifier.height(24.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, GrisSuave.copy(alpha = 0.5f))
                    ) {
                        Text("Cancelar", color = GrisSuave)
                    }

                    Button(
                        onClick = {
                            val cantidadDouble = cantidad.toDoubleOrNull() ?: 0.0
                            if (cantidadDouble > 0) {
                                onConfirmar(cantidadDouble, fechaVencimiento)
                            }
                        },
                        modifier = Modifier.weight(1f),
                        enabled = cantidad.isNotEmpty() && (cantidad.toDoubleOrNull() ?: 0.0) > 0,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CelesteOscuro,
                            disabledContainerColor = CelesteClaro.copy(alpha = 0.5f)
                        )
                    ) {
                        Text("Agregar", color = Blanco)
                    }
                }
            }
        }
    }
}