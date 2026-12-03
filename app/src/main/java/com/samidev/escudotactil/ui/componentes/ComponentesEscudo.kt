package com.samidev.escudotactil.ui.componentes

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.samidev.escudotactil.R
import com.samidev.escudotactil.ui.theme.CianNeon
import com.samidev.escudotactil.ui.theme.RosaAlerta
import com.samidev.escudotactil.ui.theme.SuperficieTarjeta
import com.samidev.escudotactil.ui.theme.TextoSecundario
import com.samidev.escudotactil.ui.theme.VerdeOk
import com.samidev.escudotactil.util.CapaOem


@Composable
fun TarjetaEstadoEscudo(
    activo: Boolean,
    habilitado: Boolean,
    segundosDesbloqueo: Int,
    alAlternar: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorBorde = if (activo) RosaAlerta else CianNeon.copy(alpha = 0.45f)

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = SuperficieTarjeta),
        border = BorderStroke(1.dp, colorBorde)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                text = if (activo) stringResource(R.string.estado_escudo_activo) else stringResource(R.string.estado_escudo_espera),
                style = MaterialTheme.typography.labelLarge,
                color = if (activo) RosaAlerta else CianNeon
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = if (activo) {
                    stringResource(R.string.desc_escudo_activo_candado, segundosDesbloqueo)
                } else {
                    stringResource(R.string.desc_escudo_espera)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = TextoSecundario
            )
            Spacer(Modifier.height(18.dp))
            Button(
                onClick = alAlternar,
                enabled = habilitado,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (activo) RosaAlerta else CianNeon
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text(if (activo) stringResource(R.string.btn_desactivar_escudo) else stringResource(R.string.btn_activar_escudo))
            }
        }
    }
}

@Composable
fun FilaPermiso(
    titulo: String,
    descripcion: String,
    concedido: Boolean,
    textoAccion: String,
    alSolicitar: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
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
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = if (concedido) Icons.Default.CheckCircle else Icons.Default.Warning,
                    contentDescription = null,
                    tint = if (concedido) VerdeOk else RosaAlerta
                )
                Column {
                    Text(text = titulo, style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = descripcion,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextoSecundario
                    )
                }
            }
            if (!concedido) {
                OutlinedButton(onClick = alSolicitar) {
                    Text(textoAccion)
                }
            }
        }
    }
}
@Composable
fun TarjetaDiagnosticoOem(
    capa: CapaOem,
    alAbrirFabricante: () -> Unit,
    alAbrirInfoApp: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SuperficieTarjeta),
        border = BorderStroke(1.dp, CianNeon.copy(alpha = 0.25f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = stringResource(R.string.oem_titulo, capa.nombreVisible),
                style = MaterialTheme.typography.titleSmall,
                color = CianNeon
            )
            Text(
                text = stringResource(capa.descripcionRes),
                style = MaterialTheme.typography.bodySmall,
                color = TextoSecundario
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (capa.tieneAccesoDirectoEspecifico) {
                    OutlinedButton(onClick = alAbrirFabricante) {
                        Text(stringResource(R.string.oem_btn_permisos_fabricante))
                    }
                }
                OutlinedButton(onClick = alAbrirInfoApp) {
                    Text(stringResource(R.string.oem_btn_info_app))
                }
            }
        }
    }
}