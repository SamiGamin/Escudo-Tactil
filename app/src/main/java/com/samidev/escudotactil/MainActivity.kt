package com.samidev.escudotactil

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.samidev.escudotactil.ui.ContenedorPrincipal
import com.samidev.escudotactil.ui.theme.EscudoTactilTheme
import com.samidev.escudotactil.ui.viewmodel.EscudoViewModel


class MainActivity : ComponentActivity() {
    private val viewModel: EscudoViewModel by viewModels {
        val app = application as AplicacionEscudo
        EscudoViewModel.crearFactory(app.repositorioEscudo)
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            EscudoTactilTheme {
                ContenedorPrincipal(viewModel = viewModel)
            }
        }
    }
}

