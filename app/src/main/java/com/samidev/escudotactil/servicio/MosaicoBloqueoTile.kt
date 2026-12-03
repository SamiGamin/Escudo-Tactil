package com.samidev.escudotactil.servicio

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import androidx.annotation.RequiresApi
import com.samidev.escudotactil.MainActivity
import com.samidev.escudotactil.R

class MosaicoBloqueoTile : TileService() {


    override fun onStartListening() {
        super.onStartListening()
        sincronizarVisual()
    }

    override fun onClick() {
        super.onClick()

        if (ServicioBloqueoTactil.estaActivo.value) {
            ServicioBloqueoTactil.detener(this)
            actualizarTile(activo = false)
            return
        }

        if (!Settings.canDrawOverlays(this)) {
            abrirPantallaPermisos()
            return
        }

        ServicioBloqueoTactil.iniciar(this)
        actualizarTile(activo = true)
    }

    @SuppressLint("StartActivityAndCollapseDeprecated")
    private fun abrirPantallaPermisos() {
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val pendingIntent = PendingIntent.getActivity(
                this,
                0,
                intent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            startActivityAndCollapse(pendingIntent)
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        }
    }


    private fun sincronizarVisual() {
        actualizarTile(ServicioBloqueoTactil.estaActivo.value)
    }


    private fun actualizarTile(activo: Boolean) {
        qsTile?.apply {
            state = if (activo) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
            subtitle = if (activo) getString(R.string.tile_estado_bloqueado) else getString(R.string.tile_estado_listo)
            updateTile()
        }
    }

    companion object {
        fun actualizarEstado(context: Context) {
            requestListeningState(
                context,
                ComponentName(context, MosaicoBloqueoTile::class.java)
            )
        }
    }
}