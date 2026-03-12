package com.bodegaflorian.app.auth.ui.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.border
import androidx.compose.ui.layout.ContentScale
import com.bodegaflorian.app.R
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import com.bodegaflorian.app.auth.ui.componentes.AuthBackground
import com.bodegaflorian.app.auth.ui.login.AutenticacionViewModel
import com.bodegaflorian.app.util.theme.AzulProfundo
import com.bodegaflorian.app.util.theme.Blanco
import com.bodegaflorian.app.util.theme.CelesteOscuro
import com.bodegaflorian.app.util.theme.CelestePrimario
import com.bodegaflorian.app.util.theme.GrisSuave
import com.bodegaflorian.app.util.theme.RojoError
import com.bodegaflorian.app.util.theme.Verde
import com.bodegaflorian.app.notificaciones.ui.NotificacionesViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaHome(
    viewModel: AutenticacionViewModel = hiltViewModel(),
    notificacionesViewModel: NotificacionesViewModel = hiltViewModel(),
    onCerrarSesion: () -> Unit,
    onIrAInventario: () -> Unit,
    onIrAVentas: () -> Unit = {},
    onIrANotificaciones: () -> Unit,
    onIrAInformes: () -> Unit
) {
    val nombreUsuario by viewModel.nombreUsuario.collectAsState()

    val listaAlertas by notificacionesViewModel.listaAlertas.collectAsState()
    val cantidadAlertas = listaAlertas.size

    val lifecycleOwner = LocalLifecycleOwner.current
    val lifecycleState by lifecycleOwner.lifecycle.currentStateAsState()
    val estaActiva = lifecycleState.isAtLeast(Lifecycle.State.RESUMED)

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
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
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
                        imageVector = Icons.Default.Home,
                        contentDescription = null,
                        tint = Blanco,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Bodega Florian",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = AzulProfundo
                    )
                    Text(
                        text = "Menú Principal",
                        fontSize = 12.sp,
                        color = GrisSuave
                    )
                }
                IconButton(onClick = onIrANotificaciones){
                    if(cantidadAlertas > 0){
                        BadgedBox(
                            badge = {
                                Badge(
                                    containerColor = RojoError,
                                    contentColor = Blanco
                                ){
                                    Text(
                                        text = if(cantidadAlertas >99) "99+" else cantidadAlertas.toString(),
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        ){
                            Icon(
                                imageVector = Icons.Default.NotificationsActive,
                                contentDescription = "Alertas",
                                tint = CelesteOscuro
                            )
                        }
                    } else{
                        Icon(
                            imageVector = Icons.Default.NotificationsActive,
                            contentDescription = "Alertas",
                            tint = CelesteOscuro
                        )
                    }
                }
                IconButton(onClick = onCerrarSesion) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                        contentDescription = "Cerrar Sesión",
                        tint = AzulProfundo
                    )
                }
            }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .shadow(
                        elevation = 8.dp,
                        shape = RoundedCornerShape(20.dp),
                        ambientColor = CelesteOscuro.copy(alpha = 0.1f),
                        spotColor = CelesteOscuro.copy(alpha = 0.15f)
                    ),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Blanco),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.pelusa),
                        contentDescription = "Foto de perfil",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .border(1.dp,CelestePrimario,CircleShape)
                    )

                    Spacer(modifier = Modifier.width(16.dp))

                    Column {
                        Text(
                            text = "¡Bienvenido!",
                            fontSize = 14.sp,
                            color = GrisSuave
                        )
                        Text(
                            text = nombreUsuario ?: "Usuario",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = AzulProfundo
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "¿Qué deseas hacer hoy?",
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = AzulProfundo,
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 16.dp)
            )

            LazyVerticalGrid(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 16.dp),
                columns = GridCells.Fixed(2),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    ItemMenu(
                        titulo = "Inventario",
                        descripcion = "Gestiona tus productos",
                        icono = Icons.Default.Inventory,
                        colorFondo = CelestePrimario,
                        onClick = { if (estaActiva) onIrAInventario() }
                    )
                }
                item {
                    ItemMenu(
                        titulo = "Ventas",
                        descripcion = "Registra tus ventas",
                        icono = Icons.Default.PointOfSale,
                        colorFondo = Verde,
                        onClick = { if (estaActiva) onIrAVentas() }
                    )
                }
                item {
                    ItemMenu(
                        titulo = "Informes",
                        descripcion = "Reportes y estadísticas",
                        icono = Icons.Default.BarChart,
                        colorFondo = Color(0xFFFFB300),
                        onClick = { if (estaActiva) onIrAInformes() }
                    )
                }
            }
        }
    }
}

@Composable
fun ItemMenu(
    titulo: String,
    descripcion: String = "",
    icono: ImageVector,
    colorFondo: Color,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .heightIn(min = 150.dp)
            .shadow(
                elevation = 8.dp,
                shape = RoundedCornerShape(20.dp),
                ambientColor = colorFondo.copy(alpha = 0.1f),
                spotColor = colorFondo.copy(alpha = 0.15f)
            )
            .clickable { onClick() },
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        colors = CardDefaults.cardColors(containerColor = Blanco)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(colorFondo.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icono,
                    contentDescription = null,
                    tint = colorFondo,
                    modifier = Modifier.size(30.dp)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = titulo,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = AzulProfundo,
                textAlign = TextAlign.Center
            )
            if (descripcion.isNotEmpty()) {
                Text(
                    text = descripcion,
                    fontSize = 11.sp,
                    color = GrisSuave,
                    textAlign = TextAlign.Center,
                    lineHeight = 14.sp
                )
            }
        }
    }
}