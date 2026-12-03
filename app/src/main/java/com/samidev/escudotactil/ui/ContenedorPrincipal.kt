package com.samidev.escudotactil.ui

import androidx.annotation.StringRes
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
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.samidev.escudotactil.R
import com.samidev.escudotactil.ui.pantallas.PantallaConfiguracion
import com.samidev.escudotactil.ui.pantallas.PantallaInicio
import com.samidev.escudotactil.ui.viewmodel.EscudoViewModel

private enum class PestanaApp(
    @StringRes val etiquetaRes: Int,
    val icono: ImageVector
) {
    INICIO(R.string.nav_inicio, Icons.Default.Home),
    AJUSTES(R.string.nav_ajustes, Icons.Default.Settings)
}

@Composable
fun ContenedorPrincipal(viewModel: EscudoViewModel) {
    val contexto = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val estadoUi by viewModel.estadoUi.collectAsState()
    var pestanaActual by rememberSaveable { mutableStateOf(PestanaApp.INICIO) }
    val estadoActualizacion by viewModel.estadoActualizacion.collectAsStateWithLifecycle()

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
                    val etiqueta = stringResource(pestana.etiquetaRes)
                    NavigationBarItem(
                        selected = pestanaActual == pestana,
                        onClick = { pestanaActual = pestana },
                        icon = { Icon(pestana.icono, contentDescription = etiqueta) },
                        label = { Text(etiqueta) }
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
                alCambiarModoSigiloso = viewModel::cambiarModoSigiloso,
                alCambiarFiltroCalma = viewModel::cambiarFiltroCalma,
                alCambiarBloquearOrientacion = viewModel::cambiarBloquearOrientacion,
                alCambiarTransicionSoloAudio = viewModel::cambiarTransicionSoloAudio,
                alCambiarDesvanecerAudio = viewModel::cambiarDesvanecerAudio,
                alCambiarLimiteVolumen = viewModel::cambiarLimiteVolumen,
                estadoActualizacion = estadoActualizacion,
                alBuscarActualizacion = viewModel::buscarActualizaciones,
                alDescargarActualizacion = { viewModel.descargarEInstalarActualizacion(contexto) }
            )
        }
    }
}