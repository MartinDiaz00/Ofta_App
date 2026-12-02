package com.equipo7.oftaapp

import com.equipo7.oftaapp.util.Fechas
import com.equipo7.oftaapp.util.Validadores
import java.time.LocalDate
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FechasValidacionTest {
    private val hoy = LocalDate.of(2026, 12, 2)

    @Test fun nacimientoEsObligatorioNoFuturoYAdmiteHastaCientoVeinteAnios() {
        assertTrue(Validadores.fechaNacimientoValida("02/12/2026", hoy))
        assertTrue(Validadores.fechaNacimientoValida("02/12/1906", hoy))
        assertFalse(Validadores.fechaNacimientoValida("01/12/1905", hoy))
        assertFalse(Validadores.fechaNacimientoValida("03/12/2026", hoy))
        assertFalse(Validadores.fechaNacimientoValida("", hoy))
        assertFalse(Validadores.fechaNacimientoValida("31/02/2000", hoy))
        assertNotNull(Validadores.errorFechaNacimiento(null, hoy))
        assertNotNull(Validadores.errorFechaNacimiento("03/12/2026", hoy))
        assertNull(Validadores.errorFechaNacimiento("02/12/1906", hoy))
    }

    @Test fun examenEsObligatorioPermiteFuturoYNoAnteriorAlNacimiento() {
        val nacimiento = "10/01/2000"
        assertTrue(Validadores.fechaExamenValida("02/12/2026", nacimiento, hoy))
        assertTrue(Validadores.fechaExamenValida("10/01/2000", nacimiento, hoy))
        // Se permite agendar días futuros (no solo hoy/ayer).
        assertTrue(Validadores.fechaExamenValida("03/12/2026", nacimiento, hoy))
        assertTrue(Validadores.fechaExamenValida("01/01/2027", nacimiento, hoy))
        // No puede ser anterior al nacimiento.
        assertFalse(Validadores.fechaExamenValida("09/01/2000", nacimiento, hoy))
        assertFalse(Validadores.fechaExamenValida("", nacimiento, hoy))
        assertFalse(Validadores.fechaExamenValida("31/02/2020", nacimiento, hoy))
        assertNotNull(Validadores.errorFechaExamen(null, nacimiento, hoy))
        assertNotNull(Validadores.errorFechaExamen("09/01/2000", nacimiento, hoy))
        assertNull(Validadores.errorFechaExamen("02/12/2026", nacimiento, hoy))
        assertNull(Validadores.errorFechaExamen("03/12/2026", nacimiento, hoy))
    }

    @Test fun horaEsEstrictamenteHhMm() {
        assertTrue(Validadores.horaValida("00:00"))
        assertTrue(Validadores.horaValida("23:59"))
        assertTrue(Validadores.horaValida("09:30"))
        assertFalse(Validadores.horaValida("24:00"))
        assertFalse(Validadores.horaValida("12:60"))
        assertFalse(Validadores.horaValida("9:00"))
        assertFalse(Validadores.horaValida("12:5"))
        assertFalse(Validadores.horaValida("12:00:00"))
        assertFalse(Validadores.horaValida("abc"))
        assertFalse(Validadores.horaValida(""))
        assertNull(Validadores.errorHora("00:00"))
        assertNotNull(Validadores.errorHora("24:00"))
        assertNotNull(Fechas.errorHora(null))
    }
}
