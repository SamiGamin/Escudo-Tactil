package com.samidev.escudotactil.ui.pantallas

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.samidev.escudotactil.dominio.modelo.ConfiguracionEscudo
import com.samidev.escudotactil.dominio.modelo.EsquinaCandado
import com.samidev.escudotactil.dominio.modelo.MetodoDesbloqueo
import com.samidev.escudotactil.ui.theme.SuperficieTarjeta
import com.samidev.escudotactil.ui.theme.TextoSecundario
import kotlin.math.roundToInt
@Composable
fun PantallaConfiguracion(
    configuracion: ConfiguracionEscudo,
    tieneAccesibilidad: Boolean,
    alCambiarMetodo: (MetodoDesbloqueo) -> Unit,
    alCambiarSegundos: (Int) -> Unit,
    alCambiarEsquina: (EsquinaCandado) -> Unit,
    alCambiarPantallaEncendida: (Boolean) -> Unit,
    alCambiarModoSoloAudio: (Boolean) -> Unit,
    alCambiarBloquearVolumen: (Boolean) -> Unit,
    alCambiarComboVolumen: (Boolean) -> Unit,
    alCambiarVibracion: (Boolean) -> Unit,
    alCambiarAtenuacion: (Boolean) -> Unit,
    alCambiarPausarAudio: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "Ajustes del escudo",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.primary
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = SuperficieTarjeta)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(text = "Método de desbloqueo", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MetodoDesbloqueo.entries.forEach { metodo ->
                        FilterChip(
                            selected = configuracion.metodoDesbloqueo == metodo,
                            onClick = { alCambiarMetodo(metodo) },
                            label = { Text(metodo.etiqueta) }
                        )
                    }
                }
                Text(
                    text = configuracion.metodoDesbloqueo.resumen,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextoSecundario
                )
            }
        }

        if (configuracion.metodoDesbloqueo == MetodoDesbloqueo.MANTENER_CANDADO) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = SuperficieTarjeta)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Tiempo para desbloquear: ${configuracion.segundosDesbloqueo} segundos",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = "Duración de la pulsación continua sobre el candado.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextoSecundario
                    )
                    Slider(
                        value = configuracion.segundosDesbloqueo.toFloat(),
                        onValueChange = { alCambiarSegundos(it.roundToInt()) },
                        valueRange = 2f..5f,
                        steps = 2
                    )
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = SuperficieTarjeta)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (configuracion.metodoDesbloqueo == MetodoDesbloqueo.DOS_ESQUINAS) {
                        "Esquina inicial (Paso 1)"
                    } else {
                        "Posición del candado"
                    },
                    style = MaterialTheme.typography.titleSmall
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    EsquinaCandado.entries.forEach { esquina ->
                        FilterChip(
                            selected = configuracion.esquinaCandado == esquina,
                            onClick = { alCambiarEsquina(esquina) },
                            label = { Text(esquina.etiqueta) }
                        )
                    }
                }
            }
        }

        TarjetaSwitch(
            titulo = "Bloquear botones de volumen",
            descripcion = if (tieneAccesibilidad) {
                "Anula Vol+ y Vol- mientras el escudo está activo."
            } else {
                "Activa primero Accesibilidad (Opcional) en la pestaña Inicio."
            },
            activado = configuracion.bloquearBotonesVolumen,
            habilitado = tieneAccesibilidad,
            alCambiar = alCambiarBloquearVolumen
        )

        TarjetaSwitch(
            titulo = "Desbloquear con Vol+ y Vol-",
            descripcion = if (tieneAccesibilidad) {
                "Mantén ambos botones físicos 1,5 s para quitar el escudo."
            } else {
                "Requiere activar Accesibilidad (Opcional) en Inicio."
            },
            activado = configuracion.desbloqueoComboVolumen,
            habilitado = tieneAccesibilidad,
            alCambiar = alCambiarComboVolumen
        )

        TarjetaSwitch(
            titulo = "Modo bolsillo / solo audio",
            descripcion = "Oscurece la pantalla en negro OLED y reduce el brillo al mínimo.",
            activado = configuracion.modoSoloAudio,
            habilitado = true,
            alCambiar = alCambiarModoSoloAudio
        )

        TarjetaSwitch(
            titulo = "Mantener pantalla encendida",
            descripcion = "Evita que el teléfono se suspenda mientras el escudo está activo.",
            activado = configuracion.mantenerPantallaEncendida,
            habilitado = true,
            alCambiar = alCambiarPantallaEncendida
        )

        TarjetaSwitch(
            titulo = "Vibración al desbloquear",
            descripcion = "Confirmación háptica suave al completar el gesto.",
            activado = configuracion.vibrarAlDesbloquear,
            habilitado = true,
            alCambiar = alCambiarVibracion
        )
        TarjetaSwitch(
            titulo = "Atenuación progresiva (30 s)",
            descripcion = "Oscurece gradualmente la pantalla en los últimos 30 segundos del temporizador.",
            activado = configuracion.atenuacionProgresiva,
            habilitado = true,
            alCambiar = alCambiarAtenuacion
        )

        TarjetaSwitch(
            titulo = "Pausar audio al terminar",
            descripcion = "Detiene YouTube u otros reproductores automáticamente al llegar a 00:00.",
            activado = configuracion.pausarAudioAlTerminar,
            habilitado = true,
            alCambiar = alCambiarPausarAudio
        )

        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun TarjetaSwitch(
    titulo: String,
    descripcion: String,
    activado: Boolean,
    habilitado: Boolean,
    alCambiar: (Boolean) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SuperficieTarjeta)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text(text = titulo, style = MaterialTheme.typography.titleSmall)
                Text(
                    text = descripcion,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextoSecundario
                )
            }
            Switch(
                checked = activado,
                enabled = habilitado,
                onCheckedChange = alCambiar
            )
        }
    }
}