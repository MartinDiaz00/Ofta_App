package com.equipo7.oftaapp.network

import android.os.Build

/** Selecciona el backend local según el tipo de dispositivo Android. */
internal object FhirEndpoint {
    fun inicial(esEmulador: Boolean, urlEmulador: String, urlLan: String): String =
        if (esEmulador) urlEmulador else urlLan

    /** 10.0.2.2 solo existe en el emulador; un teléfono físico debe usar la IP LAN del PC. */
    fun esEmulador(): Boolean {
        val fingerprint = Build.FINGERPRINT.orEmpty().lowercase()
        val model = Build.MODEL.orEmpty().lowercase()
        val manufacturer = Build.MANUFACTURER.orEmpty().lowercase()
        val brand = Build.BRAND.orEmpty().lowercase()
        val device = Build.DEVICE.orEmpty().lowercase()
        val product = Build.PRODUCT.orEmpty().lowercase()
        val hardware = Build.HARDWARE.orEmpty().lowercase()
        return fingerprint.startsWith("generic") ||
            fingerprint.contains("emulator") ||
            model.contains("google_sdk") ||
            model.contains("emulator") ||
            model.contains("android sdk built for x86") ||
            manufacturer.contains("genymotion") ||
            (brand.startsWith("generic") && device.startsWith("generic")) ||
            product == "sdk" ||
            product.startsWith("sdk_") ||
            product == "vbox86p" ||
            hardware == "goldfish" ||
            hardware == "ranchu"
    }
}
