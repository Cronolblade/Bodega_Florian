package com.bodegaflorian.app.inventario.ui

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Discount
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import coil.compose.AsyncImage
import com.bodegaflorian.app.auth.ui.componentes.AuthBackground
import com.bodegaflorian.app.inventario.data.local.entidad.TipoUnidad
import com.bodegaflorian.app.util.theme.AzulProfundo
import com.bodegaflorian.app.util.theme.Blanco
import com.bodegaflorian.app.util.theme.CelesteClaro
import com.bodegaflorian.app.util.theme.CelesteMuyClaro
import com.bodegaflorian.app.util.theme.CelesteOscuro
import com.bodegaflorian.app.util.theme.GrisSuave
import com.bodegaflorian.app.util.theme.RojoError
import com.bodegaflorian.app.util.theme.Verde
import com.bodegaflorian.app.util.theme.obtenerColoresInput
import androidx.compose.material.icons.filled.Delete
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import com.bodegaflorian.app.inventario.ui.componentes.DialogoAgregarLote
import com.bodegaflorian.app.inventario.ui.componentes.SeccionLotes

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaCrearProducto(
    viewModel: InventarioViewModel = hiltViewModel(),
    idProducto: String? = null,
    onVolver: () -> Unit,
    onIrAEscaner: () -> Unit
) {
    val contexto = LocalContext.current
    val estado by viewModel.estado.collectAsState()

    val formState by viewModel.formState.collectAsState()

    val focusManager = LocalFocusManager.current

    val listaCategorias by viewModel.categorias.collectAsState()
    var expandedCategoria by remember { mutableStateOf(false) }

    val bringIntoViewRequester = remember { BringIntoViewRequester() }

    val lanzadorImagen = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) viewModel.onImagenChange(uri)
    }

    val mostrarDialogo by viewModel.mostrarDialogoConfirmacion.collectAsState()
    val listaCambios by viewModel.listaCambios.collectAsState()

    var mostrarDialogoLote by remember { mutableStateOf(false) }

    var loteAEliminar by remember { mutableStateOf<LoteUiState?>(null) }

    LaunchedEffect(idProducto) {
        if (idProducto != null) {
            viewModel.cargarProductoParaEdicion(idProducto)
        }
    }

    LaunchedEffect(estado) {
        when (estado) {
            is EstadoInventario.Exito -> {
                Toast.makeText(contexto, (estado as EstadoInventario.Exito).mensaje, Toast.LENGTH_SHORT).show()
                viewModel.resetearEstado()
                onVolver()
            }

            is EstadoInventario.Error -> {
                Toast.makeText(contexto, (estado as EstadoInventario.Error).mensaje, Toast.LENGTH_LONG).show()
                viewModel.resetearEstado()
            }

            else -> Unit
        }
    }

    if (mostrarDialogoLote) {
        DialogoAgregarLote(
            tipoUnidad = formState.tipoUnidad,
            onDismiss = { mostrarDialogoLote = false },
            onConfirmar = { cantidad, fecha ->
                viewModel.agregarLoteTemporal(cantidad, fecha)
                mostrarDialogoLote = false
            }
        )
    }

    loteAEliminar?.let { lote ->
        AlertDialog(
            onDismissRequest = { loteAEliminar = null },
            containerColor = Blanco,
            icon = {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = null,
                    tint = RojoError,
                    modifier = Modifier.size(40.dp)
                )
            },
            title = {
                Text(
                    "¿Eliminar lote?",
                    fontWeight = FontWeight.Bold,
                    color = AzulProfundo,
                    textAlign = TextAlign.Center
                )
            },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        "Este lote se eliminará permanentemente y no podrá recuperarse.",
                        fontSize = 14.sp,
                        color = GrisSuave,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "Cantidad: ${if (formState.tipoUnidad == TipoUnidad.KILOGRAMO) "${lote.cantidad} kg" else "${lote.cantidad.toInt()} und"}",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = AzulProfundo
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.eliminarLoteExistente(lote.idTemp) { _, mensaje ->
                            Toast.makeText(contexto, mensaje, Toast.LENGTH_SHORT).show()
                        }
                        loteAEliminar = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RojoError)
                ) {
                    Text("Eliminar", color = Blanco)
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { loteAEliminar = null }) {
                    Text("Cancelar", color = AzulProfundo)
                }
            }
        )
    }


    if (mostrarDialogo) {
        AlertDialog(
            onDismissRequest = { viewModel.cerrarDialogoConfirmacion() },
            containerColor = Blanco,
            title = { Text("Confirmar Guardado", fontWeight = FontWeight.Bold, color = AzulProfundo) },
            text = {
                Column {
                    Text("Resumen de cambios:", fontSize = 13.sp, color = GrisSuave)
                    Spacer(modifier = Modifier.height(8.dp))
                    Column(
                        modifier = Modifier
                            .heightIn(max = 300.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        listaCambios.forEach {
                            FilaCambioResumen(it)
                            HorizontalDivider(thickness = 0.5.dp, color = CelesteClaro.copy(alpha = 0.2f))
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.confirmarGuardadoDefinitivo() },
                    colors = ButtonDefaults.buttonColors(CelesteOscuro),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("Confirmar")
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.cerrarDialogoConfirmacion() }) {
                    Text("Volver", color = GrisSuave)
                }
            }
        )
    }

    AuthBackground {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val screenHeight = maxHeight
            val isSmallScreen = screenHeight < 700.dp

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
                    IconButton(
                        onClick = {
                            viewModel.limpiarFormulario()
                            onVolver()
                        }
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver",
                            tint = AzulProfundo
                        )
                    }
                    Text(
                        text = if (idProducto == null) "Nuevo Producto" else "Editar Producto",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = AzulProfundo
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp)
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = if (isSmallScreen) Arrangement.Top else Arrangement.Center
                ) {
                    if (isSmallScreen) {
                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(
                                elevation = 12.dp,
                                shape = RoundedCornerShape(24.dp),
                                ambientColor = CelesteOscuro.copy(alpha = 0.1f),
                                spotColor = CelesteOscuro.copy(alpha = 0.15f)
                            ),
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = Blanco),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(
                                horizontal = if (isSmallScreen) 16.dp else 20.dp,
                                vertical = if (isSmallScreen) 14.dp else 20.dp
                            ),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            val imageSize = if (isSmallScreen) 100.dp else 120.dp
                            val imageContainerSize = if (isSmallScreen) 110.dp else 130.dp

                            Box(
                                modifier = Modifier.size(imageContainerSize),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(imageSize)
                                        .shadow(8.dp, RoundedCornerShape(20.dp))
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(
                                            brush = Brush.linearGradient(
                                                colors = listOf(CelesteMuyClaro, CelesteClaro.copy(alpha = 0.5f))
                                            )
                                        )
                                        .clickable {
                                            lanzadorImagen.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (formState.uriImagen != null) {
                                        AsyncImage(
                                            model = formState.uriImagen,
                                            contentDescription = "Imagen",
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = ContentScale.Crop
                                        )
                                    } else {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Icon(
                                                Icons.Default.AddAPhoto,
                                                contentDescription = null,
                                                tint = CelesteOscuro,
                                                modifier = Modifier.size(36.dp)
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                "Agregar foto",
                                                fontSize = 11.sp,
                                                color = CelesteOscuro,
                                                fontWeight = FontWeight.Medium
                                            )
                                        }
                                    }
                                }

                                if (formState.uriImagen != null) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .size(28.dp)
                                            .shadow(4.dp, CircleShape)
                                            .clip(CircleShape)
                                            .background(RojoError)
                                            .clickable { viewModel.onImagenChange(null) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Default.Close,
                                            contentDescription = "Eliminar imagen",
                                            tint = Blanco,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(if (isSmallScreen) 14.dp else 20.dp))

                            OutlinedTextField(
                                value = formState.nombre,
                                onValueChange = { viewModel.onNombreChange(it) },
                                label = { Text("Nombre del Producto", color = GrisSuave) },
                                leadingIcon = {
                                    Icon(
                                        Icons.Default.Inventory2,
                                        contentDescription = null,
                                        tint = CelesteOscuro
                                    )
                                },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                colors = obtenerColoresInput(hayError = false)
                            )

                            Spacer(modifier = Modifier.height(if (isSmallScreen) 8.dp else 12.dp))

                            val opcionesFiltradas = remember(formState.categoria, listaCategorias) {
                                if (formState.categoria.isEmpty()) {
                                    listaCategorias
                                } else {
                                    listaCategorias.filter {
                                        it.nombre.contains(formState.categoria, ignoreCase = true)
                                    }
                                }
                            }

                            val existeExacta =
                                listaCategorias.any { it.nombre.equals(formState.categoria, ignoreCase = true) }
                            val mostrarLista = expandedCategoria
                            LaunchedEffect(mostrarLista) {
                                if (mostrarLista) {
                                    kotlinx.coroutines.delay(300)
                                    bringIntoViewRequester.bringIntoView()
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .zIndex(1f)
                                    .bringIntoViewRequester(bringIntoViewRequester)
                            ) {
                                Column {
                                    OutlinedTextField(
                                        value = formState.categoria,
                                        onValueChange = {
                                            viewModel.onCategoriaChange(it)
                                            expandedCategoria = true
                                        },
                                        label = { Text("Categoría", color = GrisSuave) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .onFocusChanged { focusState ->
                                                if (focusState.isFocused && formState.categoria.isNotEmpty()) {
                                                    expandedCategoria = true
                                                }
                                            },
                                        leadingIcon = {
                                            Icon(
                                                Icons.Default.Category,
                                                contentDescription = null,
                                                tint = CelesteOscuro
                                            )
                                        },
                                        trailingIcon = {
                                            if (formState.categoria.isNotEmpty()) {
                                                IconButton(onClick = {
                                                    viewModel.onCategoriaChange("")
                                                    expandedCategoria = true
                                                }) {
                                                    Icon(
                                                        Icons.Default.Clear,
                                                        contentDescription = "Limpiar",
                                                        tint = GrisSuave
                                                    )
                                                }
                                            } else {
                                                IconButton(onClick = { expandedCategoria = !expandedCategoria }) {
                                                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedCategoria)
                                                }
                                            }
                                        },
                                        shape = if (mostrarLista) RoundedCornerShape(
                                            topStart = 14.dp,
                                            topEnd = 14.dp
                                        ) else RoundedCornerShape(14.dp),
                                        colors = obtenerColoresInput(hayError = false),
                                        singleLine = true
                                    )

                                    AnimatedVisibility(
                                        visible = mostrarLista,
                                        enter = expandVertically(),
                                        exit = shrinkVertically()
                                    ) {
                                        Card(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(top = 2.dp),
                                            elevation = CardDefaults.cardElevation(4.dp),
                                            shape = RoundedCornerShape(bottomStart = 14.dp, bottomEnd = 14.dp),
                                            colors = CardDefaults.cardColors(containerColor = Blanco)
                                        ) {
                                            LazyColumn(
                                                modifier = Modifier.heightIn(max = 200.dp)
                                            ) {
                                                items(opcionesFiltradas) { cat ->
                                                    ListItem(
                                                        headlineContent = {
                                                            Text(cat.nombre, color = AzulProfundo)
                                                        },
                                                        leadingContent = {
                                                            Icon(
                                                                Icons.Default.Category,
                                                                contentDescription = null,
                                                                tint = CelesteOscuro
                                                            )
                                                        },
                                                        modifier = Modifier
                                                            .clickable {
                                                                viewModel.onCategoriaChange(cat.nombre)
                                                                expandedCategoria = false
                                                                focusManager.clearFocus()
                                                            }
                                                            .fillMaxWidth()
                                                    )
                                                    HorizontalDivider(
                                                        thickness = 0.5.dp,
                                                        color = CelesteClaro.copy(alpha = 0.5f)
                                                    )
                                                }

                                                if (formState.categoria.isNotEmpty() && !existeExacta) {
                                                    item {
                                                        ListItem(
                                                            headlineContent = {
                                                                Text(
                                                                    "Crear nueva: \"${formState.categoria}\"",
                                                                    color = CelesteOscuro,
                                                                    fontWeight = FontWeight.Bold
                                                                )
                                                            },
                                                            leadingContent = {
                                                                Icon(
                                                                    Icons.Default.Add,
                                                                    contentDescription = null,
                                                                    tint = CelesteOscuro
                                                                )
                                                            },
                                                            modifier = Modifier
                                                                .clickable {
                                                                    expandedCategoria = false
                                                                    focusManager.clearFocus()
                                                                }
                                                                .background(CelesteMuyClaro)
                                                                .fillMaxWidth()
                                                        )
                                                    }
                                                }

                                                if (opcionesFiltradas.isEmpty() && formState.categoria.isEmpty()) {
                                                    item {
                                                        Box(
                                                            modifier = Modifier.padding(16.dp).fillMaxWidth(),
                                                            contentAlignment = Alignment.Center
                                                        ) {
                                                            Text(
                                                                "Escribe para buscar o crear",
                                                                style = MaterialTheme.typography.bodySmall,
                                                                color = GrisSuave
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(if (isSmallScreen) 8.dp else 12.dp))

                            Text(
                                text = "Tipo de Medida:",
                                fontSize = 14.sp,
                                color = GrisSuave,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.align(Alignment.Start)
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { viewModel.onTipoUnidadChange(TipoUnidad.UNIDAD) }
                                ) {
                                    RadioButton(
                                        selected = formState.tipoUnidad == TipoUnidad.UNIDAD,
                                        onClick = { viewModel.onTipoUnidadChange(TipoUnidad.UNIDAD) },
                                        colors = RadioButtonDefaults.colors(selectedColor = CelesteOscuro)
                                    )
                                    Text(text = "Por Unidad", color = AzulProfundo)
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { viewModel.onTipoUnidadChange(TipoUnidad.KILOGRAMO) }
                                ) {
                                    RadioButton(
                                        selected = formState.tipoUnidad == TipoUnidad.KILOGRAMO,
                                        onClick = { viewModel.onTipoUnidadChange(TipoUnidad.KILOGRAMO) },
                                        colors = RadioButtonDefaults.colors(selectedColor = CelesteOscuro)
                                    )
                                    Text(text = "Por Peso (Kg)", color = AzulProfundo)
                                }
                            }

                            Spacer(modifier = Modifier.height(if (isSmallScreen) 8.dp else 12.dp))

                            OutlinedTextField(
                                value = formState.precioCompra,
                                onValueChange = { viewModel.onPrecioCompraChange(it) },
                                label = {
                                    val sufijo = if (formState.tipoUnidad == TipoUnidad.KILOGRAMO) "x Kg" else "x Und"
                                    Text("Precio Compra ($sufijo)", color = GrisSuave)
                                },
                                leadingIcon = {
                                    Icon(
                                        Icons.Default.ShoppingCart,
                                        contentDescription = null,
                                        tint = CelesteOscuro,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                colors = obtenerColoresInput(hayError = false)
                            )

                            Spacer(modifier = Modifier.height(if (isSmallScreen) 8.dp else 12.dp))

                            OutlinedTextField(
                                value = formState.precioVenta,
                                onValueChange = { viewModel.onPrecioVentaChange(it) },
                                label = {
                                    val texto =
                                        if (formState.tipoUnidad == TipoUnidad.KILOGRAMO) "Precio Venta (por 1 Kg)" else "Precio Venta (Unitario)"
                                    Text(texto, color = GrisSuave)
                                },
                                leadingIcon = {
                                    Icon(
                                        Icons.Default.AttachMoney,
                                        contentDescription = null,
                                        tint = CelesteOscuro,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                colors = obtenerColoresInput(hayError = false)
                            )

                            Spacer(modifier = Modifier.height(if (isSmallScreen) 8.dp else 12.dp))

                            val tieneOfertaActiva = formState.cantidadOferta.isNotBlank() &&
                                    formState.cantidadOferta.toDoubleOrNull()?.let { it > 0 } == true
                            var mostrarCamposOferta by remember(tieneOfertaActiva) {
                                mutableStateOf(tieneOfertaActiva)
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(CelesteMuyClaro.copy(alpha = 0.3f))
                                    .clickable { mostrarCamposOferta = !mostrarCamposOferta }
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Default.Discount,
                                        contentDescription = null,
                                        tint = if (mostrarCamposOferta) Verde else GrisSuave,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        "¿Tiene oferta?",
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 14.sp,
                                        color = AzulProfundo
                                    )
                                }
                                Switch(
                                    checked = mostrarCamposOferta,
                                    onCheckedChange = { checked ->
                                        mostrarCamposOferta = checked
                                        if (!checked) {
                                            viewModel.onCantidadOfertaChange("")
                                            viewModel.onPrecioOfertaChange("")
                                        }
                                    },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Blanco,
                                        checkedTrackColor = Verde,
                                        uncheckedThumbColor = Blanco,
                                        uncheckedTrackColor = GrisSuave.copy(alpha = 0.5f)
                                    )
                                )
                            }

                            AnimatedVisibility(
                                visible = mostrarCamposOferta,
                                enter = expandVertically(),
                                exit = shrinkVertically()
                            ) {
                                Column {
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        "Configura el precio especial por cantidad",
                                        fontSize = 12.sp,
                                        color = GrisSuave,
                                        modifier = Modifier.padding(bottom = 8.dp)
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedTextField(
                                            value = formState.cantidadOferta,
                                            onValueChange = { viewModel.onCantidadOfertaChange(it) },
                                            label = { Text("Llevando...", color = GrisSuave, fontSize = 12.sp) },
                                            placeholder = { Text("Ej: 3") },
                                            modifier = Modifier.weight(1f),
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            shape = RoundedCornerShape(14.dp),
                                            colors = obtenerColoresInput(hayError = false)
                                        )

                                        OutlinedTextField(
                                            value = formState.precioOferta,
                                            onValueChange = { viewModel.onPrecioOfertaChange(it) },
                                            label = { Text("Precio total", color = GrisSuave, fontSize = 12.sp) },
                                            placeholder = { Text("Ej: 0.50") },
                                            modifier = Modifier.weight(1f),
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            shape = RoundedCornerShape(14.dp),
                                            colors = obtenerColoresInput(hayError = false)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))
                            HorizontalDivider(thickness = 0.5.dp, color = CelesteClaro.copy(alpha = 0.5f))
                            Spacer(modifier = Modifier.height(16.dp))


                            val esEdicion = idProducto != null

                            Spacer(modifier = Modifier.height(if (isSmallScreen) 4.dp else 6.dp))

                            SeccionLotes(
                                lotes = formState.lotes,
                                tipoUnidad = formState.tipoUnidad,
                                esEdicion = esEdicion,
                                onAgregarLote = { mostrarDialogoLote = true },
                                onEliminarLoteTemporal = { idTemp -> viewModel.eliminarLoteTemporal(idTemp) },
                                onEliminarLoteExistente = { lote -> loteAEliminar = lote }
                            )


                            Spacer(modifier = Modifier.height(if (isSmallScreen) 8.dp else 12.dp))

                            OutlinedTextField(
                                value = if (formState.esSinCodigo) "CÓDIGO AUTOMÁTICO" else formState.codigoBarras,
                                onValueChange = {
                                    if (!formState.esSinCodigo) viewModel.onCodigoBarrasChange(it)
                                },
                                label = { Text("Código de Barras", color = GrisSuave) },
                                enabled = !formState.esSinCodigo,
                                leadingIcon = {
                                    Icon(
                                        Icons.Default.QrCode,
                                        contentDescription = null,
                                        tint = CelesteOscuro
                                    )
                                },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                colors = obtenerColoresInput(hayError = false),
                                trailingIcon = {
                                    if (!formState.esSinCodigo) {
                                        IconButton(onClick = onIrAEscaner) {
                                            Icon(
                                                Icons.Default.CameraAlt,
                                                contentDescription = "Escanear",
                                                tint = CelesteOscuro
                                            )
                                        }
                                    }
                                }
                            )

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = formState.esSinCodigo,
                                    onCheckedChange = { viewModel.onEsSinCodigoChange(it) },
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = CelesteOscuro,
                                        uncheckedColor = GrisSuave,
                                        checkmarkColor = Blanco
                                    )
                                )
                                Text(
                                    text = "Sin código de barras",
                                    fontSize = 14.sp,
                                    color = AzulProfundo,
                                    modifier = Modifier.clickable {
                                        viewModel.onEsSinCodigoChange(!formState.esSinCodigo)
                                    }
                                )
                            }

                            Spacer(modifier = Modifier.height(if (isSmallScreen) 16.dp else 24.dp))

                            val estaCargando = estado is EstadoInventario.Cargando

                            Button(
                                onClick = { viewModel.solicitarGuardado() },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp),
                                enabled = !estaCargando,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = CelesteOscuro,
                                    contentColor = Blanco,
                                    disabledContainerColor = CelesteClaro.copy(alpha = 0.6f),
                                    disabledContentColor = Blanco.copy(alpha = 0.7f)
                                ),
                                elevation = ButtonDefaults.buttonElevation(
                                    defaultElevation = 6.dp,
                                    pressedElevation = 10.dp
                                )
                            ) {
                                if (estaCargando) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(24.dp),
                                        color = Blanco,
                                        strokeWidth = 2.5.dp
                                    )
                                } else {
                                    Text(
                                        text = if (idProducto == null) "Guardar Producto" else "Actualizar Producto",
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        letterSpacing = 0.5.sp
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    }
}

@Composable
fun FilaCambioResumen(item: ItemResumen) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(CelesteMuyClaro),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = item.icono,
                contentDescription = null,
                tint = CelesteOscuro,
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.titulo,
                fontSize = 12.sp,
                color = GrisSuave,
                fontWeight = FontWeight.Medium
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (item.valorOriginal != null) {
                    Text(
                        text = item.valorOriginal,
                        fontSize = 13.sp,
                        color = RojoError.copy(alpha = 0.7f),
                        textDecoration = TextDecoration.LineThrough
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "a",
                        modifier = Modifier.size(16.dp),
                        tint = AzulProfundo
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                }

                Text(
                    text = item.valorNuevo,
                    fontSize = 14.sp,
                    fontWeight = if (item.esDestacado) FontWeight.Bold else FontWeight.SemiBold,
                    color = if (item.esDestacado) CelesteOscuro else AzulProfundo
                )
            }
        }
    }
}
