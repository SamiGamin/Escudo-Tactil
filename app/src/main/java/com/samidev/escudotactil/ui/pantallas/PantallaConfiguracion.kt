package com.samidev.escudotactil.ui.pantallas

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.samidev.escudotactil.ui.theme.SuperficieTarjeta
import com.samidev.escudotactil.ui.theme.TextoSecundario
import kotlin.math.roundToInt


@Composable
fun PantallaConfiguracion(
    configuracion: ConfiguracionEscudo,
    alCambiarSegundos: (Int) -> Unit,
    alCambiarEsquina: (EsquinaCandado) -> Unit,
    alCambiarPantallaEncendida: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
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
                    text = "Posición del candado",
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Mantener pantalla encendida",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = "Evita que el teléfono se suspenda mientras el escudo está activo.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextoSecundario
                    )
                }
                Switch(
                    checked = configuracion.mantenerPantallaEncendida,
                    onCheckedChange = alCambiarPantallaEncendida
                )
            }
        }
    }
}