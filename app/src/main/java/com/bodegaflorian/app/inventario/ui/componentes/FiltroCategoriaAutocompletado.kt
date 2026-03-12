package com.bodegaflorian.app.inventario.ui.componentes

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bodegaflorian.app.inventario.data.modelo.CategoriaDto
import com.bodegaflorian.app.util.theme.AzulProfundo
import com.bodegaflorian.app.util.theme.Blanco
import com.bodegaflorian.app.util.theme.CelesteClaro
import com.bodegaflorian.app.util.theme.CelesteOscuro
import com.bodegaflorian.app.util.theme.GrisSuave
import com.bodegaflorian.app.util.theme.obtenerColoresInput

@Composable
fun FiltroCategoriaAutocompletado(
    categorias: List<CategoriaDto>,
    categoriaSeleccionada: String?,
    onCategoriaChange: (String?) -> Unit
) {
    var textoFiltro by remember { mutableStateOf("") }
    var expandido by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current

    LaunchedEffect(categoriaSeleccionada) {
        textoFiltro = categoriaSeleccionada ?: ""
    }

    val opciones = remember(textoFiltro, categorias) {
        if (textoFiltro.isEmpty()) categorias
        else categorias.filter { it.nombre.contains(textoFiltro, ignoreCase = true) }
    }

    Box(modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = textoFiltro,
            onValueChange = {
                textoFiltro = it
                expandido = true
                if (it.isEmpty()) onCategoriaChange(null)
            },
            label = { Text("Categoría", color = GrisSuave) },
            modifier = Modifier.fillMaxWidth(),
            leadingIcon = {
                Icon(
                    Icons.Default.FilterList,
                    contentDescription = null,
                    tint = CelesteOscuro
                )
            },
            trailingIcon = {
                if (textoFiltro.isNotEmpty()) {
                    IconButton(onClick = {
                        textoFiltro = ""
                        onCategoriaChange(null)
                    }) {
                        Icon(
                            Icons.Default.Clear,
                            contentDescription = "Limpiar filtro",
                            tint = GrisSuave
                        )
                    }
                } else {
                    IconButton(onClick = { expandido = !expandido }) {
                        Icon(
                            Icons.Default.ArrowDropDown,
                            contentDescription = "Ver lista",
                            tint = CelesteOscuro
                        )
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = obtenerColoresInput(hayError = false)
        )

        AnimatedVisibility(
            visible = expandido,
            enter = expandVertically(),
            exit = shrinkVertically()
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 60.dp)
                    .heightIn(max = 200.dp),
                elevation = CardDefaults.cardElevation(8.dp),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = Blanco)
            ) {
                LazyColumn {
                    items(opciones) { cat ->
                        ListItem(
                            headlineContent = {
                                Text(
                                    cat.nombre,
                                    color = AzulProfundo,
                                    fontWeight = FontWeight.Medium
                                )
                            },
                            modifier = Modifier
                                .clickable {
                                    onCategoriaChange(cat.nombre)
                                    expandido = false
                                    focusManager.clearFocus()
                                }
                                .fillMaxWidth()
                        )
                        HorizontalDivider(color = CelesteClaro.copy(alpha = 0.5f))
                    }
                    if (opciones.isEmpty()) {
                        item {
                            Text(
                                "Sin coincidencias",
                                modifier = Modifier.padding(16.dp),
                                color = GrisSuave
                            )
                        }
                    }
                }
            }
        }
    }
}