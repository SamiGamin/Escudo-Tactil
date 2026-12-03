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
import androidx.compose.ui.unit.dp
import com.samidev.escudotactil.ui.theme.CianNeon
import com.samidev.escudotactil.ui.theme.RosaAlerta
import com.samidev.escudotactil.ui.theme.SuperficieTarjeta
import com.samidev.escudotactil.ui.theme.TextoSecundario
import com.samidev.escudotactil.ui.theme.VerdeOk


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
                text = if (activo) "ESCUDO ACTIVO" else "ESCUDO EN ESPERA",
                style = MaterialTheme.typography.labelLarge,
                color = if (activo) RosaAlerta else CianNeon
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = if (activo) {
                    "Los toques están bloqueados. Mantén el candado $segundosDesbloqueo s para salir."
                } else {
                    "Listo para activar desde aquí o desde el mosaico de Ajustes Rápidos."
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
                Text(if (activo) "Desactivar escudo" else "Activar escudo ahora")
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