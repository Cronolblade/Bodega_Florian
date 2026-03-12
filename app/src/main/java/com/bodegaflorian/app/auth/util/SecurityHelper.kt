package com.bodegaflorian.app.auth.util

import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SecurityHelper @Inject constructor(){
    fun hashearTexto(texto: String): String{
        val bytes = texto.toByteArray()
        val md = MessageDigest.getInstance("SHA-256")
        val digest = md.digest(bytes)
        return digest.fold(""){ str, it -> str + "%02x".format(it)}
    }
}