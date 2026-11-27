package com.equipo7.oftaapp.model

/**
 * Modos visuales para daltonismo. Son ajustes de acceso, no diagnóstico clínico.
 * La preferencia se guarda por nombre y es independiente del texto grande y TalkBack.
 */
enum class ModoDaltonismo(val etiqueta: String, val descripcion: String) {
    NINGUNO(
        etiqueta = "Normal",
        descripcion = "Mantiene los colores originales de la aplicación."
    ),
    DEUTERANOPIA(
        etiqueta = "Deuteranopia",
        descripcion = "Deficiencia total del cono verde; refuerza contraste rojo-verde."
    ),
    PROTANOPIA(
        etiqueta = "Protanopia",
        descripcion = "Deficiencia total del cono rojo; refuerza contraste rojo-verde."
    ),
    TRITANOPIA(
        etiqueta = "Tritanopia",
        descripcion = "Deficiencia del cono azul; refuerza contraste azul-amarillo."
    ),
    DEUTERANOMALIA(
        etiqueta = "Deuteranomalía",
        descripcion = "Deficiencia parcial del cono verde; ajuste moderado del rojo-verde."
    ),
    PROTANOMALIA(
        etiqueta = "Protanomalía",
        descripcion = "Deficiencia parcial del cono rojo; ajuste moderado del rojo-verde."
    ),
    TRITANOMALIA(
        etiqueta = "Tritanomalía",
        descripcion = "Deficiencia parcial del cono azul; ajuste moderado del azul-amarillo."
    ),
    ACROMATOPSIA(
        etiqueta = "Acromatopsia",
        descripcion = "Visión sin color; conserva luminosidad para mejorar contraste."
    ),
    ACROMATOMALIA(
        etiqueta = "Acromatomalía",
        descripcion = "Visión de color reducida; combina luminosidad con color moderado."
    );

    companion object {
        fun desde(valor: String?): ModoDaltonismo = entries.firstOrNull {
            it.name.equals(valor?.trim(), ignoreCase = true) ||
                it.etiqueta.equals(valor?.trim(), ignoreCase = true)
        } ?: NINGUNO
    }
}
