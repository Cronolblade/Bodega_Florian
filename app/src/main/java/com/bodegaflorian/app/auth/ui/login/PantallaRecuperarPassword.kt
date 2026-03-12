package com.bodegaflorian.app.auth.ui.login

import android.util.Patterns
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.bodegaflorian.app.util.theme.AzulProfundo
import com.bodegaflorian.app.util.theme.Blanco
import com.bodegaflorian.app.util.theme.CelesteClaro
import com.bodegaflorian.app.util.theme.CelesteMuyClaro
import com.bodegaflorian.app.util.theme.CelesteOscuro
import com.bodegaflorian.app.util.theme.CelestePrimario
import com.bodegaflorian.app.util.theme.GrisSuave
import com.bodegaflorian.app.util.theme.RojoError
import com.bodegaflorian.app.util.theme.obtenerColoresInput

@Composable
fun PantallaRecuperarPassword(
    viewModel: AutenticacionViewModel = hiltViewModel(),
    onVolverLogin: () -> Unit
) {
    var correo by remember { mutableStateOf("") }
    var correoError by remember { mutableStateOf<String?>(null) }

    val estadoAuth by viewModel.estado.collectAsState()
    val contexto = LocalContext.current

    LaunchedEffect(estadoAuth) {
        when (val estado = estadoAuth) {
            is EstadoAuth.Exito -> {
                Toast.makeText(contexto, estado.mensaje, Toast.LENGTH_LONG).show()
                viewModel.resetearEstado()
                onVolverLogin()
            }

            is EstadoAuth.Error -> {
                viewModel.resetearEstado()
            }
            else -> Unit
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(CelesteClaro, CelesteMuyClaro, Blanco)
                )
            )
    ) {
        Box(
            modifier = Modifier
                .size(220.dp)
                .offset(x = (-60).dp, y = (-60).dp)
                .clip(CircleShape)
                .background(CelestePrimario.copy(alpha = 0.15f))
        )
        IconButton(
            onClick = onVolverLogin,
            modifier = Modifier
                .padding(top = 40.dp, start = 16.dp)
                .align(Alignment.TopStart)
                .background(Blanco.copy(alpha = 0.7f), CircleShape)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Volver",
                tint = CelesteOscuro
            )
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .shadow(10.dp, CircleShape)
                    .clip(CircleShape)
                    .background(
                        brush = Brush.linearGradient(
                            colors = listOf(CelestePrimario, CelesteOscuro)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.LockReset,
                    contentDescription = "Recuperar",
                    modifier = Modifier.size(42.dp),
                    tint = Blanco
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "Recuperar Contraseña",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = AzulProfundo
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Ingresa tu correo electrónico y te enviaremos un enlace para restablecer tu clave.",
                fontSize = 14.sp,
                color = GrisSuave,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 16.dp)
            )

            Spacer(modifier = Modifier.height(32.dp))

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(16.dp, RoundedCornerShape(24.dp), ambientColor = CelesteOscuro.copy(alpha = 0.1f)),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Blanco)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    OutlinedTextField(
                        value = correo,
                        onValueChange = { input ->
                            if (input.length <= 50) {
                                correo = input.replace(" ", "")
                                correoError = null
                            }
                        },
                        label = {
                            Text("Correo Electrónico", color = if (correoError != null) RojoError else GrisSuave)
                        },
                        leadingIcon = {
                            Icon(
                                Icons.Default.Email,
                                contentDescription = "Correo",
                                tint = if (correoError != null) RojoError else CelesteOscuro
                            )
                        },
                        isError = correoError != null,
                        supportingText = if (correoError != null) {
                            { Text(text = correoError!!, color = RojoError, fontSize = 12.sp) }
                        } else null,
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email,
                            imeAction = ImeAction.Done
                        ),
                        colors = obtenerColoresInput(hayError = correoError != null)
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    val estaCargando = estadoAuth is EstadoAuth.Cargando

                    Button(
                        onClick = {
                            if (!Patterns.EMAIL_ADDRESS.matcher(correo).matches()) {
                                correoError = "Ingresa un correo válido"
                            } else {
                                viewModel.activarModoRecuperacion()
                                viewModel.manejarRecuperacionPassword(correo)
                            }
                        },
                        enabled = !estaCargando && correo.isNotBlank(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CelesteOscuro,
                            contentColor = Blanco,
                            disabledContentColor = CelesteClaro.copy(alpha = 0.6f)
                        ),
                        elevation = ButtonDefaults.buttonElevation(6.dp)
                    ) {
                        if (estaCargando) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                color = Blanco,
                                strokeWidth = 2.5.dp
                            )
                        } else {
                            Text(
                                text = "Enviar Correo",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    if (estadoAuth is EstadoAuth.Error) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = (estadoAuth as EstadoAuth.Error).mensaje,
                            color = RojoError,
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}