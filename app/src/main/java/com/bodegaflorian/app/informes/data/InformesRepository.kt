package com.bodegaflorian.app.informes.data

import com.bodegaflorian.app.ventas.data.local.TopProductoDto
import com.bodegaflorian.app.ventas.data.local.VentasDao
import com.bodegaflorian.app.ventas.data.local.entidad.VentaLocal
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class InformesRepository @Inject constructor(
    private val ventasDao: VentasDao
) {
    fun observarVentasEnRango(inicio: Long, fin: Long): Flow<List<VentaLocal>> {
        return ventasDao.observarVentasPorRango(inicio, fin)
    }

    fun observarProductosMasVendidos(inicio: Long, fin: Long): Flow<List<TopProductoDto>> {
        return ventasDao.observarTopProductos(inicio, fin)
    }

    fun observarGananciaEnRango(inicio: Long, fin: Long): Flow<Double> {
        return ventasDao.observarGananciaEnRango(inicio, fin)
    }
}