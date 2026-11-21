package com.equipo7.oftafhir;

import com.equipo7.oftafhir.api.EstadoMicroservicioController;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class EstadoMicroservicioControllerTest {

    @Test
    void statusDevuelveServicioOperativoYRutaFhir() {
        EstadoMicroservicioController controller = new EstadoMicroservicioController();
        ResponseEntity<Map<String, Object>> response = controller.status();
        assertEquals(200, response.getStatusCode().value());
        assertNotNull(response.getBody());
        assertEquals("UP", response.getBody().get("status"));
        assertEquals("/fhir", response.getBody().get("fhirBasePath"));
        assertEquals("R4", response.getBody().get("fhirVersion"));
        assertEquals("ofta-fhir-service", response.getBody().get("service"));
        assertNotNull(response.getBody().get("timestamp"));
    }

    @Test
    void politicaRolesExponeCabeceraYRolesAutorizados() {
        EstadoMicroservicioController controller = new EstadoMicroservicioController();
        ResponseEntity<Map<String, Object>> response = controller.politicaRoles();
        assertEquals(200, response.getStatusCode().value());
        assertNotNull(response.getBody());
        assertEquals("X-User-Role", response.getBody().get("cabecera"));
        assertTrue(response.getBody().get("rolesEscritura") instanceof java.util.Set);
        assertTrue(((java.util.Set<?>) response.getBody().get("rolesEscritura")).contains("TENS"));
        assertTrue(((java.util.Set<?>) response.getBody().get("rolesEscritura")).contains("OFTALMOLOGO"));
        assertTrue(((java.util.Set<?>) response.getBody().get("rolesEscritura")).contains("ADMINISTRADOR"));
    }
}
