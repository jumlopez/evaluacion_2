package com.rinconsur.conteo.api.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.rinconsur.conteo.api.dto.SesionDto;
import com.rinconsur.conteo.api.exception.NoAutorizadoException;
import com.rinconsur.conteo.api.servicio.AuthServicio;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Exige token en todo {@code /api/**} salvo login y estado. Las reglas de negocio
 * son de solo lectura para todos los roles; el CRUD está en los registros de flujo.
 */
@Component
public class AuthInterceptor implements HandlerInterceptor {

    private final AuthServicio auth;
    private final ObjectMapper json;

    public AuthInterceptor(AuthServicio auth, ObjectMapper json) {
        this.auth = auth;
        this.json = json;
    }

    @Override
    public boolean preHandle(HttpServletRequest peticion,
                             HttpServletResponse respuesta,
                             Object handler) throws Exception {
        if ("OPTIONS".equalsIgnoreCase(peticion.getMethod())) {
            return true;
        }

        String token = leerToken(peticion);
        if (token == null) {
            escribirError(respuesta, HttpServletResponse.SC_UNAUTHORIZED,
                    "Falta el token de sesión");
            return false;
        }

        SesionDto sesion;
        try {
            sesion = auth.validar(token);
        } catch (NoAutorizadoException ex) {
            escribirError(respuesta, HttpServletResponse.SC_UNAUTHORIZED, ex.getMessage());
            return false;
        }

        peticion.setAttribute(AuthServicio.ATRIBUTO_SESION, sesion);
        return true;
    }

    private static String leerToken(HttpServletRequest peticion) {
        String cabecera = peticion.getHeader(AuthServicio.CABECERA);
        if (cabecera == null || !cabecera.startsWith(AuthServicio.PREFIJO_BEARER)) {
            return null;
        }
        String token = cabecera.substring(AuthServicio.PREFIJO_BEARER.length()).trim();
        return token.isEmpty() ? null : token;
    }

    private void escribirError(HttpServletResponse respuesta, int estado, String mensaje)
            throws java.io.IOException {
        Map<String, Object> cuerpo = new LinkedHashMap<>();
        cuerpo.put("timestamp", LocalDateTime.now().toString());
        cuerpo.put("status", estado);
        cuerpo.put("message", mensaje);

        respuesta.setStatus(estado);
        respuesta.setCharacterEncoding("UTF-8");
        respuesta.setContentType("application/json");
        json.writeValue(respuesta.getWriter(), cuerpo);
    }
}
