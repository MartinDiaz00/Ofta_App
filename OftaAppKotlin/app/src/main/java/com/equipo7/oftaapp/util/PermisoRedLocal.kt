package com.equipo7.oftaapp.util

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.ContextCompat

/**
 * Android 17 (API 37) bloquea por defecto el acceso a la red local.
 * La app necesita ACCESS_LOCAL_NETWORK para hablar con el HAPI de la misma
 * red Wi-Fi y para el autodescubrimiento UDP.
 */
object PermisoRedLocal {
    const val API_ANDROID_17 = 37

    fun requiere(): Boolean = Build.VERSION.SDK_INT >= API_ANDROID_17

    fun concedido(context: Context): Boolean {
        if (!requiere()) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_LOCAL_NETWORK
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun abrirAjustes(context: Context) {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.parse("package:${context.packageName}")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }
}
