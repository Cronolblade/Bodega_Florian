package com.bodegaflorian.app.auth.ui.login

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Store
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.bodegaflorian.app.R
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.bodegaflorian.app.auth.ui.componentes.AuthBackground
import com.bodegaflorian.app.auth.ui.componentes.AuthHeader
import com.bodegaflorian.app.util.theme.AzulProfundo
import com.bodegaflorian.app.util.theme.Blanco
import com.bodegaflorian.app.util.theme.CelesteClaro
import com.bodegaflorian.app.util.theme.CelesteOscuro
import com.bodegaflorian.app.util.theme.CelestePrimario
import com.bodegaflorian.app.util.theme.GrisClaro
import com.bodegaflorian.app.util.theme.GrisSuave
import com.bodegaflorian.app.util.theme.RojoError
import com.bodegaflorian.app.util.theme.obtenerColoresInput

@Composable
fun PantallaLogin(
    viewModel: AutenticacionViewModel = hiltViewModel(),
    onLoginExitoso: () -> Unit,
    onIrARegistro: () -> Unit,
    onIrARecuperarPassword: () -> Unit
) {
    val maxLargoCorreo = 50
    val maxLargoPassword = 30

    var correo by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var correoError by remember { mutableStateOf<String?>(null) }

    val estadoAuth by viewModel.estado.collectAsState()
    val contexto = LocalContext.current

    LaunchedEffect(estadoAuth) {
        when (estadoAuth) {
            is EstadoAuth.Exito -> {
                viewModel.resetearEstado()
                onLoginExitoso()
            }
            is EstadoAuth.Error -> {
                Toast.makeText(contexto, (estadoAuth as EstadoAuth.Error).mensaje, Toast.LENGTH_LONG).show()
                viewModel.resetearEstado()
            }
            else -> Unit
        }
    }

    AuthBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 28.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Spacer(modifier = Modifier.heightIn(min = 20.dp, max = 50.dp))

            AuthHeader(icon = Icons.Default.Store)

            Spacer(modifier = Modifier.height(24.dp))

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(
                        elevation = 16.dp,
                        shape = RoundedCornerShape(24.dp),
                        ambientColor = CelesteOscuro.copy(alpha = 0.1f),
                        spotColor = CelesteOscuro.copy(alpha = 0.2f)
                    ),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Blanco),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = stringResource(id = R.string.login_titulo),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AzulProfundo,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )

                    OutlinedTextField(
                        value = correo,
                        onValueChange = { input ->
                            val sinEspacios = input.replace(" ", "")
                            if (sinEspacios.length <= maxLargoCorreo) {
                                correo = sinEspacios
                                if (correoError != null) correoError = null
                            }
                        },
                        label = {
                            Text(
                                stringResource(id = R.string.campo_correo),
                                color = if (correoError != null) RojoError else GrisSuave
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Email,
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
                        colors = obtenerColoresInput(hayError = correoError != null)
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = password,
                        onValueChange = { input ->
                            val sinEspacios = input.replace(" ", "")
                            if (sinEspacios.length <= maxLargoPassword) {
                                password = sinEspacios
                            }
                        },
                        label = { Text(stringResource(id = R.string.campo_password), color = GrisSuave) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = "Contraseña",
                                tint = CelesteOscuro
                            )
                        },
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = obtenerColoresInput(hayError = false)
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.CenterEnd
                    ){
                        TextButton(onClick = onIrARecuperarPassword){
                            Text(
                                text = stringResource(id = R.string.login_olvido_pass),
                                fontSize = 13.sp,
                                color = CelesteOscuro,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    val estaCargando = estadoAuth is EstadoAuth.Cargando
                    val camposValidos = correo.isNotBlank() && password.isNotEmpty() && correoError == null

                    Button(
                        onClick = {
                            viewModel.manejarInicioSesion(correo, password)
                        },
                        enabled = !estaCargando && camposValidos,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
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
                        ),
                        contentPadding = PaddingValues(vertical = 12.dp, horizontal = 16.dp)
                    ) {
                        if (estaCargando) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                color = Blanco,
                                strokeWidth = 2.5.dp
                            )
                        } else {
                            Text(
                                text = stringResource(id = R.string.login_boton),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.5.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedButton(
                        onClick = onIrARegistro,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
                        enabled = !estaCargando,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CelesteOscuro),
                        border = androidx.compose.foundation.BorderStroke(
                            width = 1.5.dp,
                            brush = Brush.horizontalGradient(
                                colors = listOf(CelestePrimario, CelesteOscuro)
                            )
                        ),
                        contentPadding = PaddingValues(vertical = 12.dp, horizontal = 16.dp)
                    ) {
                        Text(
                            text = stringResource(id = R.string.login_crear_cuenta),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Center
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        HorizontalDivider(modifier = Modifier.weight(1f), color = CelesteClaro)
                        Text(
                            text = "o continúa con",
                            modifier = Modifier.padding(horizontal = 14.dp),
                            fontSize = 13.sp,
                            color = GrisSuave
                        )
                        HorizontalDivider(modifier = Modifier.weight(1f), color = CelesteClaro)
                    }

                    OutlinedButton(
                        onClick = { viewModel.manejarLoginGoogle(contexto) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
                        enabled = !estaCargando,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = GrisClaro.copy(alpha = 0.5f),
                            contentColor = AzulProfundo
                        ),
                        border = androidx.compose.foundation.BorderStroke(
                            width = 1.dp,
                            color = CelesteClaro
                        ),
                        contentPadding = PaddingValues(vertical = 8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_google),
                                contentDescription = "Google",
                                modifier = Modifier.size(20.dp),
                                tint = Color.Unspecified
                            )
                            Spacer(modifier = Modifier.size(10.dp))
                            Text(
                                text = stringResource(id = R.string.login_google),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}