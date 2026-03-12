package com.bodegaflorian.app.core.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.bodegaflorian.app.auth.data.local.UsuarioDao
import com.bodegaflorian.app.auth.data.local.entidad.UsuarioLocal
import com.bodegaflorian.app.inventario.data.local.CategoriaDao
import com.bodegaflorian.app.inventario.data.local.LoteDao
import com.bodegaflorian.app.inventario.data.local.ProductoDao
import com.bodegaflorian.app.inventario.data.local.entidad.LoteLocal
import com.bodegaflorian.app.inventario.data.local.entidad.ProductoLocal
import com.bodegaflorian.app.ventas.data.local.VentasDao
import com.bodegaflorian.app.ventas.data.local.entidad.DetalleVentaLocal
import com.bodegaflorian.app.ventas.data.local.entidad.VentaLocal

@Database(entities = [UsuarioLocal::class, ProductoLocal::class, VentaLocal::class, DetalleVentaLocal::class, LoteLocal::class], version = 10, exportSchema = false)
abstract class BaseDeDatosApp : RoomDatabase() {
    abstract fun usuarioDao(): UsuarioDao
    abstract fun productoDao(): ProductoDao
    abstract fun categoriaDao(): CategoriaDao
    abstract fun ventaDao(): VentasDao
    abstract fun loteDao(): LoteDao
}