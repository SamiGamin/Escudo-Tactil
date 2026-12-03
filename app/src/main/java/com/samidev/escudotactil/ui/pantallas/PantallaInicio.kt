package com.samidev.escudotactil.ui.pantallas

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.samidev.escudotactil.R
import com.samidev.escudotactil.dominio.modelo.PerfilTemporizador
import com.samidev.escudotactil.ui.componentes.FilaPermiso
import com.samidev.escudotactil.ui.componentes.TarjetaDiagnosticoOem
import com.samidev.escudotactil.ui.componentes.TarjetaEstadoEscudo
import com.samidev.escudotactil.ui.estado.EstadoUiEscudo
import com.samidev.escudotactil.ui.theme.CianNeon
import com.samidev.escudotactil.ui.theme.SuperficieTarjeta
import com.samidev.escudotactil.ui.theme.TextoSecundario
import com.samidev.escudotactil.util.DiagnosticoOem


@Composable
fun PantallaInicio(
    estado: EstadoUiEscudo,
    alAlternarEscudo: () -> Unit,
    alRefrescarPermisos: () -> Unit,
    alCambiarTemporizador: (PerfilTemporizador) -> Unit,
    modifier: Modifier = Modifier
) {
    val contexto = LocalContext.current
    val textoRestante = estado.temporizador.textoFormateado()
    val capaOem = remember { DiagnosticoOem.detectarCapa() }

    val lanzadorNotificaciones = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        alRefrescarPermisos()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = stringResource(R.string.tile_etiqueta),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = stringResource(R.string.uso_diario_hoy, estado.minutosUsoHoy),
            style = MaterialTheme.typography.bodySmall,
            color = TextoSecundario
        )

        TarjetaEstadoEscudo(
            activo = estado.escudoActivo,
            habilitado = estado.permisos.listoParaActivar,
            segundosDesbloqueo = estado.configuracion.segundosDesbloqueo,
            alAlternar = alAlternarEscudo
        )
        if (estado.escudoActivo && textoRestante != null) {
            Text(
                text = if (estado.temporizador.finalizado) {
                    stringResource(R.string.temp_restante, textoRestante)
                } else {
                    stringResource(R.string.temp_fase_solo_audio, textoRestante)
                },
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }
        TarjetaDiagnosticoOem(
            capa = capaOem,
            alAbrirFabricante = { DiagnosticoOem.abrirAjustesFabricante(contexto, capaOem) },
            alAbrirInfoApp = { DiagnosticoOem.abrirInfoAplicacion(contexto) }
        )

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
                    text = stringResource(R.string.temp_titulo),
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    text = stringResource(R.string.temp_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextoSecundario
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PerfilTemporizador.entries.forEach { perfil ->
                        FilterChip(
                            selected = estado.configuracion.perfilTemporizador == perfil,
                            onClick = { alCambiarTemporizador(perfil) },
                            label = { Text(text = stringResource(perfil.etiquetaRes)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CianNeon.copy(alpha = 0.20f),
                                selectedLabelColor = CianNeon
                            )
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(4.dp))

        Text(
            text = stringResource(R.string.permisos_titulo),
            style = MaterialTheme.typography.titleMedium
        )

        FilaPermiso(
            titulo = stringResource(R.string.permiso_overlay_titulo),
            descripcion = stringResource(R.string.permiso_overlay_desc),
            concedido = estado.permisos.tieneOverlay,
            textoAccion = stringResource(R.string.permiso_overlay_accion),
            alSolicitar = {
                val intent = Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    "package:${contexto.packageName}".toUri()
                )
                contexto.startActivity(intent)
            }
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            FilaPermiso(
                titulo = stringResource(R.string.permiso_notif_titulo),
                descripcion = stringResource(R.string.permiso_notif_desc),
                concedido = estado.permisos.tieneNotificaciones,
                textoAccion = stringResource(R.string.permiso_notif_accion),
                alSolicitar = {
                    lanzadorNotificaciones.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            )
        }

        FilaPermiso(
            titulo = stringResource(R.string.permiso_bateria_titulo),
            descripcion = stringResource(R.string.permiso_bateria_desc),
            concedido = estado.permisos.bateriaSinRestricciones,
            textoAccion = stringResource(R.string.permiso_bateria_accion),
            alSolicitar = {
                contexto.startActivity(
                    Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                )
            }
        )
        FilaPermiso(
            titulo = stringResource(R.string.permiso_accesibilidad_titulo),
            descripcion = stringResource(R.string.permiso_accesibilidad_desc),
            concedido = estado.permisos.tieneAccesibilidad,
            textoAccion = stringResource(R.string.permiso_accesibilidad_accion),
            alSolicitar = {
                contexto.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
        )

        Spacer(Modifier.height(4.dp))

        Text(
            text = stringResource(
                R.string.tip_mosaico,
                stringResource(R.string.tile_etiqueta)
            ),
            style = MaterialTheme.typography.bodySmall,
            color = TextoSecundario
        )
        val textoRestante = estado.temporizador.textoFormateado()
        if (estado.escudoActivo && textoRestante != null) {
            val etiquetaTemporizador = when {
                estado.temporizador.finalizado -> stringResource(R.string.temp_finalizado)
                estado.temporizador.enFaseSoloAudio -> stringResource(R.string.temp_fase_solo_audio, textoRestante)
                else -> stringResource(R.string.temp_restante, textoRestante)
            }
            Text(
                text = etiquetaTemporizador,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}