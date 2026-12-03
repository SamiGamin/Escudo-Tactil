package com.samidev.escudotactil.util

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.annotation.StringRes
import com.samidev.escudotactil.R

enum class CapaOem(
    val nombreVisible: String,
    @StringRes val descripcionRes: Int,
    val tieneAccesoDirectoEspecifico: Boolean
) {
    XIAOMI_HYPEROS("HyperOS / MIUI", R.string.oem_miui_desc, true),
    SAMSUNG_ONE_UI("Samsung One UI", R.string.oem_samsung_desc, false),
    OPPO_COLOROS("ColorOS / OxygenOS", R.string.oem_coloros_desc, true),
    ANDROID_ESTANDAR("Android", R.string.oem_generico_desc, false)
}

object DiagnosticoOem {

    fun detectarCapa(): CapaOem {
        val fabricante = Build.MANUFACTURER.lowercase()
        val marca = Build.BRAND.lowercase()

        return when {
            fabricante.contains("xiaomi") || marca.contains("poco") || marca.contains("redmi") ->
                CapaOem.XIAOMI_HYPEROS

            fabricante.contains("samsung") ->
                CapaOem.SAMSUNG_ONE_UI

            fabricante.contains("oppo") || fabricante.contains("realme") || fabricante.contains("oneplus") ->
                CapaOem.OPPO_COLOROS

            else -> CapaOem.ANDROID_ESTANDAR
        }
    }

    fun abrirAjustesFabricante(context: Context, capa: CapaOem = detectarCapa()) {
        val candidatos: List<Intent> = when (capa) {
            CapaOem.XIAOMI_HYPEROS -> listOf(
                // Editor de "Otros permisos" (ventanas emergentes en segundo plano)
                Intent("miui.intent.action.APP_PERM_EDITOR").apply {
                    setClassName(
                        "com.miui.securitycenter",
                        "com.miui.permcenter.permissions.PermissionsEditorActivity"
                    )
                    putExtra("extra_pkgname", context.packageName)
                },
                // Fallback a gestión de Inicio automático en HyperOS/MIUI
                Intent().apply {
                    component = ComponentName(
                        "com.miui.securitycenter",
                        "com.miui.permcenter.autostart.AutoStartManagementActivity"
                    )
                }
            )

            CapaOem.OPPO_COLOROS -> listOf(
                Intent().apply {
                    component = ComponentName(
                        "com.coloros.safecenter",
                        "com.coloros.safecenter.permission.startup.StartupAppListActivity"
                    )
                },
                Intent().apply {
                    component = ComponentName(
                        "com.oplus.battery",
                        "com.oplus.powermanager.fuelgaue.PowerUsageModelActivity"
                    )
                }
            )

            CapaOem.SAMSUNG_ONE_UI,
            CapaOem.ANDROID_ESTANDAR -> emptyList()
        }

        for (intent in candidatos) {
            val abierto = runCatching {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                true
            }.getOrDefault(false)

            if (abierto) return
        }

        abrirInfoAplicacion(context)
    }

    fun abrirInfoAplicacion(context: Context) {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", context.packageName, null)
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }
}