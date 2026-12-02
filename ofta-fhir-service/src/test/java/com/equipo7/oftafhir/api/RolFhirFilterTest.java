package com.equipo7.oftafhir.api;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import jakarta.servlet.FilterChain;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;

class RolFhirFilterTest {

    private final RolFhirFilter filtro = new RolFhirFilter();

    @Test
    void lecturaSinRolPasa() throws Exception {
        MockHttpServletRequest solicitud = new MockHttpServletRequest("GET", "/fhir/Patient");
        MockHttpServletResponse respuesta = new MockHttpServletResponse();
        AtomicBoolean paso = new AtomicBoolean(false);
        FilterChain cadena = (req, res) -> paso.set(true);

        filtro.doFilterInternal(solicitud, respuesta, cadena);

        assertTrue(paso.get());
        assertEquals(200, respuesta.getStatus());
    }

    @Test
    void escrituraSinRolEsRechazada() throws Exception {
        MockHttpServletRequest solicitud = new MockHttpServletRequest("POST", "/fhir/Patient");
        MockHttpServletResponse respuesta = new MockHttpServletResponse();
        AtomicBoolean paso = new AtomicBoolean(false);
        FilterChain cadena = (req, res) -> paso.set(true);

        filtro.doFilterInternal(solicitud, respuesta, cadena);

        assertFalse(paso.get());
        assertEquals(403, respuesta.getStatus());
        assertTrue(respuesta.getContentAsString().contains("ROL_NO_AUTORIZADO"));
    }

    @Test
    void escrituraConRolPacienteEsRechazada() throws Exception {
        MockHttpServletRequest solicitud = new MockHttpServletRequest("POST", "/fhir/Patient");
        solicitud.addHeader("X-User-Role", "PACIENTE");
        MockHttpServletResponse respuesta = new MockHttpServletResponse();
        AtomicBoolean paso = new AtomicBoolean(false);

        filtro.doFilterInternal(solicitud, respuesta, (req, res) -> paso.set(true));

        assertFalse(paso.get());
        assertEquals(403, respuesta.getStatus());
    }

    @Test
    void escrituraConRolTensPasa() throws Exception {
        MockHttpServletRequest solicitud = new MockHttpServletRequest("PUT", "/fhir/Patient/1001");
        solicitud.addHeader("X-User-Role", "tens");
        MockHttpServletResponse respuesta = new MockHttpServletResponse();
        AtomicBoolean paso = new AtomicBoolean(false);

        filtro.doFilterInternal(solicitud, respuesta, (req, res) -> paso.set(true));

        assertTrue(paso.get());
        assertEquals(200, respuesta.getStatus());
    }
}
