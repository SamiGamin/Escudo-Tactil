package com.samidev.escudotactil.ui.estado

import com.samidev.escudotactil.dominio.modelo.ConfiguracionEscudo
import com.samidev.escudotactil.dominio.modelo.EstadoPermisos
import com.samidev.escudotactil.dominio.modelo.EstadoTemporizador

data class EstadoUiEscudo(
    val escudoActivo: Boolean = false,
    val configuracion: ConfiguracionEscudo = ConfiguracionEscudo(),
    val permisos: EstadoPermisos = EstadoPermisos(),
    val temporizador: EstadoTemporizador = EstadoTemporizador(),
    val minutosUsoHoy: Int = 0
)