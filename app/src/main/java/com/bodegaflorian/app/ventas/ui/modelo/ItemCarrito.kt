package com.bodegaflorian.app.ventas.ui.modelo

import com.bodegaflorian.app.inventario.data.local.entidad.ProductoLocal

data class ItemCarrito(
    val producto: ProductoLocal,
    val cantidad: Double,
    val precioUnitario: Double,
) {
    val subtotal: Double
        get() {
            val cantidadOferta = producto.cantidadOferta
            val precioOferta = producto.precioOferta

            if (cantidadOferta <= 0 || precioOferta <= 0) {
                return cantidad * precioUnitario
            }

            val esMultiploExacto = cantidad > 0 && (cantidad % cantidadOferta == 0.0)

            if (esMultiploExacto) {
                val gruposOferta = (cantidad / cantidadOferta).toInt()
                return gruposOferta * precioOferta
            } else {
                return cantidad * precioUnitario
            }
        }

    val tieneOfertaAplicada: Boolean
        get() {
            val cantidadOferta = producto.cantidadOferta
            val precioOferta = producto.precioOferta

            if (cantidadOferta <= 0 || precioOferta <= 0) return false

            return cantidad > 0 && (cantidad % cantidadOferta == 0.0)
        }

    val gruposDeOferta: Int
        get() {
            if (!tieneOfertaAplicada) return 0
            return (cantidad / producto.cantidadOferta).toInt()
        }
}