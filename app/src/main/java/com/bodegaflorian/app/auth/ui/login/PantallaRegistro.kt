package com.bodegaflorian.app.auth.ui.login

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.bodegaflorian.app.R
import com.bodegaflorian.app.auth.ui.componentes.AuthBackground
import com.bodegaflorian.app.auth.ui.componentes.AuthHeader
import com.bodegaflorian.app.util.theme.Blanco
import com.bodegaflorian.app.util.theme.CelesteClaro
import com.bodegaflorian.app.util.theme.CelesteOscuro
import com.bodegaflorian.app.util.theme.GrisSuave
import com.bodegaflorian.app.util.theme.RojoError
import com.bodegaflorian.app.util.theme.obtenerColoresInput

@Composable
fun PantallaRegistro(
    viewModel: AutenticacionViewModel = hiltViewModel(),
    onRegistroExitoso: () -> Unit,
    onVolverLogin: () -> Unit
) {
    val maxLargoUsuario = 20
    val maxLargoNombres = 30
    val maxLargoApellidos = 30
    val maxLargoCorreo = 50
    val maxLargoPassword = 30

    var nombreUsuario by remember { mutableStateOf("") }
    var nombres by remember { mutableStateOf("") }
    var apellidos by remember { mutableStateOf("") }
    var correo by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var correoError by remember { mutableStateOf<String?>(null) }

    val estadoAuth by viewModel.estado.collectAsState()
    val contexto = LocalContext.current

    LaunchedEffect(estadoAuth) {
        when (estadoAuth) {
            is EstadoAuth.Exito -> {
                Toast.makeText(contexto, R.string.registro_exito, Toast.LENGTH_SHORT).show()
                viewModel.resetearEstado()
                onRegistroExitoso()
            }

            is EstadoAuth.Error -> {
                Toast.makeText(contexto, (estadoAuth as EstadoAuth.Error).mensaje, Toast.LENGTH_LONG).show()
                viewModel.resetearEstado()
            }

            else -> Unit
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = Color.Transparent
    ) { innerPadding ->
        AuthBackground {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .imePadding()
                    .padding(horizontal = 28.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {

                AuthHeader(
                    icon = Icons.Default.PersonAdd,
                    titulo = stringResource(id = R.string.registro_titulo),
                    subtitulo = stringResource(id = R.string.registro_subtitulo)
                )

                Spacer(modifier = Modifier.height(12.dp))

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
                    colors = CardDefaults.cardColors(
                        containerColor = Blanco
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        OutlinedTextField(
                            value = nombreUsuario,
                            onValueChange = { input ->
                                if (input.length <= maxLargoUsuario) {
                                    nombreUsuario = input
                                }
                            },
                            label = { Text(stringResource(id = R.string.campo_usuario), color = GrisSuave) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Person,
                                    contentDescription = "Usuario",
                                    tint = CelesteOscuro
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                            colors = obtenerColoresInput(hayError = false)
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        OutlinedTextField(
                            value = nombres,
                            onValueChange = { input ->
                                if (input.length <= maxLargoNombres) {
                                    nombres = input
                                }
                            },
                            label = { Text(stringResource(id = R.string.campo_nombres), color = GrisSuave) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Badge,
                                    contentDescription = "Nombres",
                                    tint = CelesteOscuro
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Text,
                                imeAction = ImeAction.Next
                            ),
                            colors = obtenerColoresInput(hayError = false)
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        OutlinedTextField(
                            value = apellidos,
                            onValueChange = { input ->
                                if (input.length <= maxLargoApellidos) {
                                    apellidos = input
                                }
                            },
                            label = { Text(stringResource(id = R.string.campo_apellidos), color = GrisSuave) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Badge,
                                    contentDescription = "Apellidos",
                                    tint = CelesteOscuro
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Text,
                                imeAction = ImeAction.Next
                            ),
                            colors = obtenerColoresInput(hayError = false)
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        OutlinedTextField(
                            value = correo,
                            onValueChange = { input ->
                                val sinEspacios = input.replace(" ", "")
                                if (sinEspacios.length <= maxLargoCorreo) {
                                    correo = sinEspacios
                                    if (correoError != null) {
                                        correoError = null
                                    }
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
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Email,
                                imeAction = ImeAction.Next
                            ),
                            colors = obtenerColoresInput(hayError = correoError != null)
                        )

                        Spacer(modifier = Modifier.height(8.dp))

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
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password,
                                imeAction = ImeAction.Done
                            ),
                            colors = obtenerColoresInput(hayError = false)
                        )

                        Spacer(modifier = Modifier.height(20.dp))

                        val estaCargando = estadoAuth is EstadoAuth.Cargando
                        val camposValidos =
                            correo.isNotBlank() && password.isNotBlank() && nombreUsuario.isNotBlank() && correoError == null

                        Button(
                            onClick = {
                                viewModel.manejarRegistroUsuario(correo, password, nombreUsuario, nombres, apellidos)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp),
                            enabled = !estaCargando && camposValidos,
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
                                    text = stringResource(id = R.string.registro_boton),
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 0.5.sp,
                                    textAlign = TextAlign.Center,
                                    lineHeight = 18.sp
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                TextButton(
                    onClick = onVolverLogin,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(id = R.string.registro_ya_tienes_cuenta),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        color = CelesteOscuro,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}