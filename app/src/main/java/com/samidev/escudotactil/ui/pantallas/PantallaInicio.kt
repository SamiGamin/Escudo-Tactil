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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.samidev.escudotactil.dominio.modelo.PerfilTemporizador
import com.samidev.escudotactil.ui.componentes.FilaPermiso
import com.samidev.escudotactil.ui.componentes.TarjetaEstadoEscudo
import com.samidev.escudotactil.ui.estado.EstadoUiEscudo
import com.samidev.escudotactil.ui.theme.SuperficieTarjeta
import com.samidev.escudotactil.ui.theme.TextoSecundario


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
            text = "Escudo Táctil",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.primary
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
                    "Temporizador finalizado · Reproducción pausada"
                } else {
                    "Cierre suave en: $textoRestante"
                },
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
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
                    text = "Temporizador de cierre suave",
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    text = "Atenúa la pantalla al final y pausa el video automáticamente.",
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
                            label = { Text(perfil.etiqueta) }
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(4.dp))

        Text(
            text = "Permisos del sistema",
            style = MaterialTheme.typography.titleMedium
        )

        FilaPermiso(
            titulo = "Superposición sobre apps",
            descripcion = "Obligatorio para bloquear toques sobre YouTube",
            concedido = estado.permisos.tieneOverlay,
            textoAccion = "Activar",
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
                titulo = "Notificaciones del servicio",
                descripcion = "Mantiene estable el bloqueo en primer plano",
                concedido = estado.permisos.tieneNotificaciones,
                textoAccion = "Permitir",
                alSolicitar = {
                    lanzadorNotificaciones.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            )
        }

        FilaPermiso(
            titulo = "Batería sin restricciones",
            descripcion = "Evita que el sistema cierre el escudo en segundo plano",
            concedido = estado.permisos.bateriaSinRestricciones,
            textoAccion = "Ajustar",
            alSolicitar = {
                contexto.startActivity(
                    Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                )
            }
        )
        FilaPermiso(
            titulo = "Accesibilidad (Opcional)",
            descripcion = "Bloquea botones de volumen y habilita desbloqueo Vol+ / Vol-",
            concedido = estado.permisos.tieneAccesibilidad,
            textoAccion = "Configurar",
            alSolicitar = {
                contexto.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
        )

        Spacer(Modifier.height(4.dp))

        Text(
            text = "Tip: agrega el mosaico 'Escudo Táctil' en tus Ajustes Rápidos para blindar la pantalla sin salir del video.",
            style = MaterialTheme.typography.bodySmall,
            color = TextoSecundario
        )
    }
}