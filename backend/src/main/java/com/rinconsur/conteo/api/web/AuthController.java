package com.rinconsur.conteo.api.web;

import com.rinconsur.conteo.api.dto.LoginDto;
import com.rinconsur.conteo.api.dto.SesionDto;
import com.rinconsur.conteo.api.servicio.AuthServicio;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Login de la app.
 *
 * <pre>
 * POST /api/auth/login    credenciales -> token de sesión
 * GET  /api/auth/sesion   valida el token y devuelve el usuario
 * POST /api/auth/logout   invalida el token (204)
 * </pre>
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthServicio servicio;

    public AuthController(AuthServicio servicio) {
        this.servicio = servicio;
    }

    @PostMapping("/login")
    public SesionDto iniciarSesion(@Valid @RequestBody LoginDto credenciales) {
        return servicio.iniciarSesion(credenciales);
    }

    @GetMapping("/sesion")
    public SesionDto sesionActual(HttpServletRequest peticion) {
        return (SesionDto) peticion.getAttribute(AuthServicio.ATRIBUTO_SESION);
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cerrarSesion(HttpServletRequest peticion) {
        SesionDto sesion = (SesionDto) peticion.getAttribute(AuthServicio.ATRIBUTO_SESION);
        if (sesion != null) {
            servicio.cerrarSesion(sesion.token());
        }
    }
}
