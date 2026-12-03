package com.samidev.escudotactil.ui.pantallas

import android.content.Intent
import android.net.Uri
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
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.samidev.escudotactil.BuildConfig
import com.samidev.escudotactil.R
import com.samidev.escudotactil.dominio.datos.EstadoActualizacion
import com.samidev.escudotactil.dominio.datos.VerificadorActualizaciones
import com.samidev.escudotactil.dominio.modelo.ConfiguracionEscudo
import com.samidev.escudotactil.dominio.modelo.EsquinaCandado
import com.samidev.escudotactil.dominio.modelo.LimiteVolumen
import com.samidev.escudotactil.dominio.modelo.MetodoDesbloqueo
import com.samidev.escudotactil.ui.theme.CianNeon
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
    alCambiarModoSigiloso: (Boolean) -> Unit,
    alCambiarFiltroCalma: (Boolean) -> Unit,
    alCambiarBloquearOrientacion: (Boolean) -> Unit,
    alCambiarTransicionSoloAudio: (Boolean) -> Unit,
    alCambiarDesvanecerAudio: (Boolean) -> Unit,
    alCambiarLimiteVolumen: (LimiteVolumen) -> Unit,
    estadoActualizacion: EstadoActualizacion,
    alBuscarActualizacion: () -> Unit,
    alDescargarActualizacion: () -> Unit,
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
            text = stringResource(R.string.ajustes_titulo),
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
                Text(text = stringResource(R.string.metodo_titulo), style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MetodoDesbloqueo.entries.forEach { metodo ->
                        FilterChip(
                            selected = configuracion.metodoDesbloqueo == metodo,
                            onClick = { alCambiarMetodo(metodo) },
                            label = { Text(text = stringResource(metodo.etiquetaRes)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CianNeon.copy(alpha = 0.20f),
                                selectedLabelColor = CianNeon
                            )
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.metodo_candado_resumen),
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
                        stringResource(R.string.segundos_titulo, configuracion.segundosDesbloqueo),
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = stringResource(R.string.segundos_desc),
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
                        stringResource(R.string.esquina_titulo_paso1)
                    } else {
                        stringResource(R.string.esquina_titulo_candado)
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
                            label = { Text(text = stringResource(esquina.etiquetaRes)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CianNeon.copy(alpha = 0.20f),
                                selectedLabelColor = CianNeon
                            )
                        )
                    }
                }
            }
        }

        TarjetaSwitch(
            titulo = stringResource(R.string.switch_vol_titulo),
            descripcion = if (tieneAccesibilidad) {
                stringResource(R.string.switch_vol_desc_ok)
            } else {
                stringResource(R.string.switch_vol_desc_req)
            },
            activado = configuracion.bloquearBotonesVolumen,
            habilitado = tieneAccesibilidad,
            alCambiar = alCambiarBloquearVolumen
        )

        TarjetaSwitch(
            titulo = stringResource(R.string.switch_combo_titulo),
            descripcion = if (tieneAccesibilidad) {
                stringResource(R.string.switch_combo_desc_ok)
            } else {
                stringResource(R.string.switch_combo_desc_req)
            },
            activado = configuracion.desbloqueoComboVolumen,
            habilitado = tieneAccesibilidad,
            alCambiar = alCambiarComboVolumen
        )

        TarjetaSwitch(
            titulo = stringResource(R.string.switch_audio_titulo),
            descripcion = stringResource(R.string.switch_audio_desc),
            activado = configuracion.modoSoloAudio,
            habilitado = true,
            alCambiar = alCambiarModoSoloAudio
        )

        TarjetaSwitch(
            titulo = stringResource(R.string.switch_pantalla_titulo),
            descripcion = stringResource(R.string.switch_pantalla_desc),
            activado = configuracion.mantenerPantallaEncendida,
            habilitado = true,
            alCambiar = alCambiarPantallaEncendida
        )

        TarjetaSwitch(
            titulo = stringResource(R.string.switch_vibracion_titulo),
            descripcion = stringResource(R.string.switch_vibracion_desc),
            activado = configuracion.vibrarAlDesbloquear,
            habilitado = true,
            alCambiar = alCambiarVibracion
        )
        TarjetaSwitch(
            titulo = stringResource(R.string.switch_atenuacion_titulo),
            descripcion = stringResource(R.string.switch_atenuacion_desc),
            activado = configuracion.atenuacionProgresiva,
            habilitado = true,
            alCambiar = alCambiarAtenuacion
        )

        TarjetaSwitch(
            titulo = stringResource(R.string.switch_pausa_titulo),
            descripcion = stringResource(R.string.switch_pausa_desc),
            activado = configuracion.pausarAudioAlTerminar,
            habilitado = true,
            alCambiar = alCambiarPausarAudio
        )

        Text(
            text = stringResource(R.string.seccion_modo_calma),
            style = MaterialTheme.typography.titleMedium,
            color = CianNeon,
            modifier = Modifier.padding(top = 6.dp)
        )

        TarjetaSwitch(
            titulo = stringResource(R.string.switch_sigiloso_titulo),
            descripcion = stringResource(R.string.switch_sigiloso_desc),
            activado = configuracion.modoSigiloso,
            habilitado = true,
            alCambiar = alCambiarModoSigiloso
        )

        TarjetaSwitch(
            titulo = stringResource(R.string.switch_filtro_calma_titulo),
            descripcion = stringResource(R.string.switch_filtro_calma_desc),
            activado = configuracion.filtroCalma,
            habilitado = true,
            alCambiar = alCambiarFiltroCalma
        )

        TarjetaSwitch(
            titulo = stringResource(R.string.switch_orientacion_titulo),
            descripcion = stringResource(R.string.switch_orientacion_desc),
            activado = configuracion.bloquearOrientacionHorizontal,
            habilitado = true,
            alCambiar = alCambiarBloquearOrientacion
        )

        TarjetaSwitch(
            titulo = stringResource(R.string.switch_transicion_audio_titulo),
            descripcion = stringResource(R.string.switch_transicion_audio_desc),
            activado = configuracion.transicionSoloAudio,
            habilitado = true,
            alCambiar = alCambiarTransicionSoloAudio
        )

        TarjetaSwitch(
            titulo = stringResource(R.string.switch_fade_audio_titulo),
            descripcion = stringResource(R.string.switch_fade_audio_desc),
            activado = configuracion.desvanecerAudioAlTerminar,
            habilitado = true,
            alCambiar = alCambiarDesvanecerAudio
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
                Text(
                    text = stringResource(R.string.volumen_tope_titulo),
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    text = stringResource(R.string.volumen_tope_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextoSecundario
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LimiteVolumen.entries.forEach { limite ->
                        FilterChip(
                            selected = configuracion.limiteVolumen == limite,
                            onClick = { alCambiarLimiteVolumen(limite) },
                            label = { Text(text = stringResource(limite.etiquetaRes)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CianNeon.copy(alpha = 0.20f),
                                selectedLabelColor = CianNeon
                            )
                        )
                    }
                }
            }
        }
        val contexto = LocalContext.current

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = SuperficieTarjeta)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(R.string.act_titulo),
                    style = MaterialTheme.typography.titleSmall,
                    color = CianNeon
                )
                Text(
                    text = stringResource(R.string.act_version_actual, BuildConfig.VERSION_NAME),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextoSecundario
                )

                when (estadoActualizacion) {
                    is EstadoActualizacion.Inactivo -> Unit
                    is EstadoActualizacion.Verificando -> {
                        Text(
                            text = stringResource(R.string.act_verificando),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextoSecundario
                        )
                    }
                    is EstadoActualizacion.Actualizada -> {
                        Text(
                            text = stringResource(R.string.act_al_dia),
                            style = MaterialTheme.typography.bodySmall,
                            color = CianNeon
                        )
                    }
                    is EstadoActualizacion.Error -> {
                        Text(
                            text = stringResource(R.string.act_error),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    is EstadoActualizacion.Disponible -> {
                        Text(
                            text = stringResource(R.string.act_disponible, estadoActualizacion.version),
                            style = MaterialTheme.typography.bodyMedium,
                            color = CianNeon
                        )
                        Button(
                            onClick = {
                                val intent = Intent(
                                    Intent.ACTION_VIEW,
                                    Uri.parse(estadoActualizacion.urlDescarga)
                                )
                                contexto.startActivity(intent)
                            }
                        ) {
                            Text(stringResource(R.string.act_btn_descargar, estadoActualizacion.version))
                        }
                    }

                    is EstadoActualizacion.Descargando -> {
                        val textoProgreso = if (estadoActualizacion.progreso >= 0f) {
                            val porcentaje = (estadoActualizacion.progreso * 100).toInt()
                            stringResource(R.string.act_descargando, estadoActualizacion.version, porcentaje)
                        } else {
                            stringResource(R.string.act_descargando_indeterminado, estadoActualizacion.version)
                        }
                        Text(
                            text = textoProgreso,
                            style = MaterialTheme.typography.bodySmall,
                            color = CianNeon
                        )
                        if (estadoActualizacion.progreso >= 0f) {
                            LinearProgressIndicator(
                                progress = { estadoActualizacion.progreso },
                                modifier = Modifier.fillMaxWidth(),
                                color = CianNeon
                            )
                        } else {
                            LinearProgressIndicator(
                                modifier = Modifier.fillMaxWidth(),
                                color = CianNeon
                            )
                        }
                    }
                    is EstadoActualizacion.ListaParaInstalar -> {
                        Text(
                            text = stringResource(R.string.act_lista_instalar, estadoActualizacion.version),
                            style = MaterialTheme.typography.bodySmall,
                            color = CianNeon
                        )
                        Button(
                            onClick = {
                                VerificadorActualizaciones.instalarApk(contexto, estadoActualizacion.archivoApk)
                            }
                        ) {
                            Text(stringResource(R.string.act_btn_instalar, estadoActualizacion.version))
                        }
                    }
                }

                OutlinedButton(

                    onClick = alBuscarActualizacion,
                    enabled = estadoActualizacion !is EstadoActualizacion.Verificando &&
                            estadoActualizacion !is EstadoActualizacion.Descargando
                ) {
                    Text(stringResource(R.string.act_btn_buscar))
                }
            }
        }
    }
    Spacer(Modifier.height(12.dp))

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