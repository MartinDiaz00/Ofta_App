package com.equipo7.oftafhir.api;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Locale;
import java.util.Set;

public class RolFhirFilter extends OncePerRequestFilter {

    public static final String CABECERA_ROL = "X-User-Role";
    public static final Set<String> ROLES_ESCRITURA = Set.of("TENS", "OFTALMOLOGO", "ADMINISTRADOR");
    private static final Set<String> METODOS_ESCRITURA = Set.of("POST", "PUT", "PATCH", "DELETE");

    @Override
    protected void doFilterInternal(
            HttpServletRequest solicitud,
            HttpServletResponse respuesta,
            FilterChain cadena
    ) throws ServletException, IOException {
        String metodo = solicitud.getMethod().toUpperCase(Locale.ROOT);
        if (METODOS_ESCRITURA.contains(metodo)) {
            String cabecera = solicitud.getHeader(CABECERA_ROL);
            String rol = cabecera == null ? null : cabecera.trim().toUpperCase(Locale.ROOT);
            if (rol == null || !ROLES_ESCRITURA.contains(rol)) {
                respuesta.setStatus(HttpServletResponse.SC_FORBIDDEN);
                respuesta.setContentType("application/json;charset=UTF-8");
                respuesta.getWriter().write(
                        "{\"error\":\"ROL_NO_AUTORIZADO\",\"detalle\":\"Se requiere " + CABECERA_ROL
                                + " con uno de " + ROLES_ESCRITURA + "\"}"
                );
                return;
            }
        }
        cadena.doFilter(solicitud, respuesta);
    }
}
