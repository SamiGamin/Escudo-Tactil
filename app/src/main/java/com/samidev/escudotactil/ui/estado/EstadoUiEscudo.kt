package com.samidev.escudotactil.ui.estado

import com.samidev.escudotactil.dominio.modelo.ConfiguracionEscudo
import com.samidev.escudotactil.dominio.modelo.EstadoPermisos

data class EstadoUiEscudo(
    val escudoActivo: Boolean = false,
    val configuracion: ConfiguracionEscudo = ConfiguracionEscudo(),
    val permisos: EstadoPermisos = EstadoPermisos()
)