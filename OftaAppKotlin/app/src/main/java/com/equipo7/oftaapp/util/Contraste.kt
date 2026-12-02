package com.equipo7.oftaapp.util

import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/** Cálculos de contraste sRGB sin dependencias de Android ni de Compose. */
object Contraste {

    /** Recibe un RGB empaquetado sin alfa: bits 16..23, 8..15 y 0..7. */
    @JvmStatic
    fun luminancia(rgb: Int): Double {
        require(rgb in 0..16_777_215) { "El RGB empaquetado debe usar 24 bits" }
        return luminancia(
            rojo = (rgb ushr 16) and 255,
            verde = (rgb ushr 8) and 255,
            azul = rgb and 255
        )
    }

    @JvmStatic
    fun luminancia(rojo: Int, verde: Int, azul: Int): Double {
        require(rojo in 0..255 && verde in 0..255 && azul in 0..255) {
            "Los canales RGB deben estar entre 0 y 255"
        }
        val r = canalLineal(rojo)
        val g = canalLineal(verde)
        val b = canalLineal(azul)
        return 0.2126 * r + 0.7152 * g + 0.0722 * b
    }

    @JvmStatic
    fun ratio(primerRgb: Int, segundoRgb: Int): Double =
        ratioDeLuminancias(luminancia(primerRgb), luminancia(segundoRgb))

    @JvmStatic
    fun ratio(
        primerRojo: Int,
        primerVerde: Int,
        primerAzul: Int,
        segundoRojo: Int,
        segundoVerde: Int,
        segundoAzul: Int
    ): Double = ratioDeLuminancias(
        luminancia(primerRojo, primerVerde, primerAzul),
        luminancia(segundoRojo, segundoVerde, segundoAzul)
    )

    private fun canalLineal(canal: Int): Double {
        val normalizado = canal / 255.0
        return if (normalizado <= 0.04045) {
            normalizado / 12.92
        } else {
            ((normalizado + 0.055) / 1.055).pow(2.4)
        }
    }

    private fun ratioDeLuminancias(primera: Double, segunda: Double): Double =
        (max(primera, segunda) + 0.05) / (min(primera, segunda) + 0.05)
}
