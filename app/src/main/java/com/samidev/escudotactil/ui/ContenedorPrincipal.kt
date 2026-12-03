package com.samidev.escudotactil.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.samidev.escudotactil.ui.pantallas.PantallaConfiguracion
import com.samidev.escudotactil.ui.pantallas.PantallaInicio
import com.samidev.escudotactil.ui.viewmodel.EscudoViewModel

private enum class PestanaApp(val etiqueta: String, val icono: ImageVector) {
    INICIO("Inicio", Icons.Default.Home),
    AJUSTES("Ajustes", Icons.Default.Settings)
}

@Composable
fun ContenedorPrincipal(viewModel: EscudoViewModel) {
    val contexto = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val estadoUi by viewModel.estadoUi.collectAsState()
    var pestanaActual by rememberSaveable { mutableStateOf(PestanaApp.INICIO) }

    DisposableEffect(lifecycleOwner) {
        val observador = LifecycleEventObserver { _, evento ->
            if (evento == Lifecycle.Event.ON_RESUME) {
                viewModel.refrescarPermisos(contexto)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observador)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observador) }
    }

    Scaffold(
        bottomBar = {
            NavigationBar {
                PestanaApp.entries.forEach { pestana ->
                    NavigationBarItem(
                        selected = pestanaActual == pestana,
                        onClick = { pestanaActual = pestana },
                        icon = { Icon(pestana.icono, contentDescription = pestana.etiqueta) },
                        label = { Text(pestana.etiqueta) }
                    )
                }
            }
        }
    ) { paddingInterno ->
        when (pestanaActual) {
            PestanaApp.INICIO -> PantallaInicio(
                estado = estadoUi,
                alAlternarEscudo = { viewModel.alternarEscudo(contexto) },
                alRefrescarPermisos = { viewModel.refrescarPermisos(contexto) },
                alCambiarTemporizador = viewModel::cambiarTemporizador,
                modifier = Modifier.padding(paddingInterno)
            )

            PestanaApp.AJUSTES -> PantallaConfiguracion(
                configuracion = estadoUi.configuracion,
                tieneAccesibilidad = estadoUi.permisos.tieneAccesibilidad,
                alCambiarMetodo = viewModel::cambiarMetodoDesbloqueo,
                alCambiarSegundos = viewModel::cambiarSegundosDesbloqueo,
                alCambiarEsquina = viewModel::cambiarEsquinaCandado,
                alCambiarPantallaEncendida = viewModel::cambiarPantallaEncendida,
                alCambiarModoSoloAudio = viewModel::cambiarModoSoloAudio,
                alCambiarBloquearVolumen = viewModel::cambiarBloquearVolumen,
                alCambiarComboVolumen = viewModel::cambiarComboVolumen,
                alCambiarVibracion = viewModel::cambiarVibracion,
                alCambiarAtenuacion = viewModel::cambiarAtenuacionProgresiva,
                alCambiarPausarAudio = viewModel::cambiarPausarAudio,
                modifier = Modifier.padding(paddingInterno),
            )
        }
    }
}