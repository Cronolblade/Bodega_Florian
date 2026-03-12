package com.bodegaflorian.app.util.theme

import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable

@Composable
fun obtenerColoresInput(hayError: Boolean): TextFieldColors {
    return OutlinedTextFieldDefaults.colors(
        // Estados normales
        focusedBorderColor = if (hayError) RojoError else CelestePrimario,
        unfocusedBorderColor = if (hayError) RojoError else CelesteClaro,
        focusedLabelColor = if (hayError) RojoError else CelesteOscuro,

        // Estados de error
        errorBorderColor = RojoError,
        errorLabelColor = RojoError,
        errorCursorColor = RojoError,

        // Comunes
        cursorColor = CelesteOscuro,
        focusedContainerColor = CelesteMuyClaro.copy(alpha = 0.3f),
        unfocusedContainerColor = GrisClaro.copy(alpha = 0.5f)
    )
}