package com.bodegaflorian.app.inventario.ui.componentes

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Numbers
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bodegaflorian.app.inventario.data.local.entidad.TipoUnidad
import com.bodegaflorian.app.inventario.ui.LoteUiState // Asegúrate de tener este import o donde definas el estado
import com.bodegaflorian.app.util.theme.* // Tus imports de tema
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SeccionLotes(
    lotes: List<LoteUiState>,
    tipoUnidad: String,
    esEdicion: Boolean,
    onAgregarLote: () -> Unit,
    onEliminarLoteTemporal: (String) -> Unit,
    onEliminarLoteExistente: (LoteUiState) -> Unit
) {
    val stockTotal = lotes.sumOf { it.cantidad }
    val unidadTexto = if (tipoUnidad == TipoUnidad.KILOGRAMO) "kg" else "und"

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(bottom = 8.dp)
        ) {
            Icon(
                Icons.Default.Inventory,
                contentDescription = null,
                tint = CelesteOscuro,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                "Gestión de Lotes",
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = AzulProfundo
            )
        }

        OutlinedButton(
            onClick = onAgregarLote,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, CelesteOscuro),
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(vertical = 10.dp)
        ) {
            Icon(
                Icons.Default.Add,
                contentDescription = null,
                tint = CelesteOscuro,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                "Agregar Lote",
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = CelesteOscuro
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = CelesteMuyClaro.copy(alpha = 0.5f)),
            border = BorderStroke(1.dp, CelesteClaro.copy(alpha = 0.5f))
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            brush = Brush.horizontalGradient(
                                listOf(CelesteOscuro.copy(alpha = 0.1f), CelesteClaro.copy(alpha = 0.1f))
                            ),
                            shape = RoundedCornerShape(8.dp)
                        )
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Stock Total:",
                        fontSize = 13.sp,
                        color = AzulProfundo,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = if (tipoUnidad == TipoUnidad.KILOGRAMO) {
                            "$stockTotal $unidadTexto"
                        } else {
                            "${stockTotal.toInt()} $unidadTexto"
                        },
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = CelesteOscuro
                    )
                }

                if (lotes.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                Icons.Default.Inventory2,
                                contentDescription = null,
                                tint = GrisSuave.copy(alpha = 0.5f),
                                modifier = Modifier.size(40.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                "Sin lotes agregados",
                                color = GrisSuave,
                                fontSize = 13.sp
                            )
                            Text(
                                "Agrega un lote para establecer el stock",
                                color = GrisSuave.copy(alpha = 0.7f),
                                fontSize = 11.sp
                            )
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.height(8.dp))

                    lotes.forEachIndexed { index, lote ->
                        ItemLote(
                            lote = lote,
                            tipoUnidad = tipoUnidad,
                            indice = index + 1,
                            permitirEliminar = lote.esNuevo || esEdicion,
                            onEliminar = {
                                if (lote.esNuevo) {
                                    onEliminarLoteTemporal(lote.idTemp)
                                } else {
                                    onEliminarLoteExistente(lote)
                                }
                            }
                        )
                        if (index < lotes.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 6.dp),
                                thickness = 0.5.dp,
                                color = CelesteClaro.copy(alpha = 0.5f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ItemLote(
    lote: LoteUiState,
    tipoUnidad: String,
    indice: Int,
    permitirEliminar: Boolean,
    onEliminar: () -> Unit
) {
    val formatter = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).apply {
        timeZone = java.util.TimeZone.getTimeZone("UTC")
    }
    val fechaTexto = lote.fechaVencimiento?.let { formatter.format(Date(it)) } ?: "Sin vencimiento"
    val cantidadTexto = if (tipoUnidad == TipoUnidad.KILOGRAMO) {
        "${lote.cantidad} kg"
    } else {
        "${lote.cantidad.toInt()} und"
    }

    val backgroundColor = if (lote.esNuevo) Verde.copy(alpha = 0.1f) else Blanco.copy(alpha = 0.5f)
    val circleColor = if (lote.esNuevo) Verde else CelesteOscuro

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                backgroundColor,
                shape = RoundedCornerShape(8.dp)
            )
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(circleColor),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = indice.toString(),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = Blanco
            )
        }

        Spacer(modifier = Modifier.width(10.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.Numbers,
                    contentDescription = null,
                    tint = CelesteOscuro,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    "Cantidad: ",
                    fontSize = 12.sp,
                    color = GrisSuave
                )
                Text(
                    cantidadTexto,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = AzulProfundo
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.DateRange,
                    contentDescription = null,
                    tint = CelesteOscuro,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    "Vence: ",
                    fontSize = 12.sp,
                    color = GrisSuave
                )
                Text(
                    fechaTexto,
                    fontSize = 12.sp,
                    color = AzulProfundo
                )
            }
        }

        if (permitirEliminar) {
            IconButton(
                onClick = onEliminar,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = "Eliminar lote",
                    tint = RojoError,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}