package com.bodegaflorian.app.auth.util

import io.github.jan.supabase.exceptions.RestException

fun RestException.obtenerMensajeAmigable(): String {
    val errorRaw = (this.error + " " + (this.description ?: "")).lowercase()

    return when {
        "otp_expired" in errorRaw || "access_denied" in errorRaw || "invalid_grant" in errorRaw ->
            "El enlace ha expirado o ya fue utilizado. Solicita uno nuevo."
        "invalid_login_credentials" in errorRaw || "invalid_credentials" in errorRaw ->
            "Correo o contraseña incorrectos. Por favor verifica."
        "email not confirmed" in errorRaw ->
            "Tu correo no ha sido confirmado. Revisa tu bandeja de entrada."
        "user not found" in errorRaw ->
            "No existe una cuenta con este correo."
        "user already registered" in errorRaw || "already exists" in errorRaw ->
            "Este correo ya está registrado. Intenta iniciar sesión."
        "password should be" in errorRaw ->
            "La contraseña es muy débil (mínimo 6 caracteres)."
        "too many requests" in errorRaw ->
            "Demasiados intentos. Espera unos minutos antes de volver a probar."
        "network request failed" in errorRaw ->
            "Error de conexión. Revisa tu internet."
        else ->
            "Error de autenticación (${this.statusCode}). Inténtalo de nuevo."
    }
}