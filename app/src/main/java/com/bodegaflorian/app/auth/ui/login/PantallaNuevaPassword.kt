package com.bodegaflorian.app.auth.ui.login

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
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
fun PantallaNuevaPassword(
    viewModel: AutenticacionViewModel = hiltViewModel(),
    onPasswordCambiada: () -> Unit
) {
    val maxLargoPassword = 30
    val minLargoPassword = 6

    var password by remember { mutableStateOf("") }
    var confirmarPassword by remember { mutableStateOf("") }
    var passwordError by remember { mutableStateOf<String?>(null) }

    val estadoAuth by viewModel.estado.collectAsState()
    val contexto = LocalContext.current

    val passwordsNoCoinciden = password.isNotEmpty() && confirmarPassword.isNotEmpty() && password != confirmarPassword

    LaunchedEffect(estadoAuth) {
        if (estadoAuth is EstadoAuth.Exito) {
            Toast.makeText(contexto, "¡Éxito! Inicia sesión con tu nueva contraseña.", Toast.LENGTH_LONG).show()
            viewModel.resetearEstado()
            onPasswordCambiada()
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
        // Decoración superior
        Box(
            modifier = Modifier
                .size(180.dp)
                .offset(x = (-40).dp, y = (-40).dp)
                .clip(CircleShape)
                .background(CelestePrimario.copy(alpha = 0.2f))
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Icono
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
                    contentDescription = "Nueva Contraseña",
                    modifier = Modifier.size(42.dp),
                    tint = Blanco
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "Nueva Contraseña",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = AzulProfundo
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Ingresa tu nueva contraseña para completar la recuperación de tu cuenta.",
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
                    // Campo nueva contraseña
                    OutlinedTextField(
                        value = password,
                        onValueChange = { input ->
                            val sinEspacios = input.replace(" ", "")
                            if (sinEspacios.length <= maxLargoPassword) {
                                password = sinEspacios
                                if (passwordError != null) passwordError = null
                            }
                        },
                        label = { Text("Nueva contraseña", color = GrisSuave) },
                        visualTransformation = PasswordVisualTransformation(),
                        leadingIcon = {
                            Icon(Icons.Default.Lock, contentDescription = null, tint = CelesteOscuro)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = obtenerColoresInput(false)
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // Campo confirmar contraseña
                    OutlinedTextField(
                        value = confirmarPassword,
                        onValueChange = { input ->
                            val sinEspacios = input.replace(" ", "")
                            if (sinEspacios.length <= maxLargoPassword) {
                                confirmarPassword = sinEspacios
                            }
                        },
                        label = {
                            Text(
                                "Confirmar contraseña",
                                color = if (passwordsNoCoinciden) RojoError else GrisSuave
                            )
                        },
                        visualTransformation = PasswordVisualTransformation(),
                        leadingIcon = {
                            Icon(
                                Icons.Default.Lock,
                                contentDescription = null,
                                tint = if (passwordsNoCoinciden) RojoError else CelesteOscuro
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        isError = passwordsNoCoinciden,
                        supportingText = if (passwordsNoCoinciden) {
                            { Text("Las contraseñas no coinciden", color = RojoError, fontSize = 12.sp) }
                        } else null,
                        colors = obtenerColoresInput(passwordsNoCoinciden)
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Indicador de requisitos
                    Text(
                        text = "Mínimo $minLargoPassword caracteres",
                        fontSize = 12.sp,
                        color = if (password.isNotEmpty() && password.length < minLargoPassword) RojoError else GrisSuave,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    val estaCargando = estadoAuth is EstadoAuth.Cargando
                    val camposValidos = password.length >= minLargoPassword &&
                                       confirmarPassword.isNotEmpty() &&
                                       password == confirmarPassword

                    Button(
                        onClick = {
                            when {
                                password.length < minLargoPassword -> {
                                    passwordError = "La contraseña debe tener al menos $minLargoPassword caracteres"
                                    Toast.makeText(contexto, passwordError, Toast.LENGTH_SHORT).show()
                                }
                                password != confirmarPassword -> {
                                    Toast.makeText(contexto, "Las contraseñas no coinciden", Toast.LENGTH_SHORT).show()
                                }
                                else -> {
                                    viewModel.manejarCambioPassword(password)
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        enabled = !estaCargando && camposValidos,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CelesteOscuro,
                            contentColor = Blanco,
                            disabledContainerColor = CelesteClaro.copy(alpha = 0.6f),
                            disabledContentColor = Blanco.copy(alpha = 0.7f)
                        ),
                        elevation = ButtonDefaults.buttonElevation(6.dp)
                    ) {
                        if (estaCargando) {
                            CircularProgressIndicator(
                                color = Blanco,
                                modifier = Modifier.size(24.dp),
                                strokeWidth = 2.5.dp
                            )
                        } else {
                            Text(
                                text = "Actualizar Contraseña",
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