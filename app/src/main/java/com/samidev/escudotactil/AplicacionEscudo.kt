package com.samidev.escudotactil

import android.app.Application
import com.samidev.escudotactil.datos.RepositorioEscudo

class AplicacionEscudo : Application() {
    val repositorioEscudo: RepositorioEscudo by lazy {
        RepositorioEscudo(this)
    }
}