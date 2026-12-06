package com.rinconsur.conteo.api.web;

import com.rinconsur.conteo.api.dto.EstadoDto;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Comprobación pública de que el backend está en marcha (pantalla Perfil). */
@RestController
@RequestMapping("/api/estado")
public class EstadoController {

    @GetMapping
    public EstadoDto estado() {
        return new EstadoDto("ok", System.currentTimeMillis());
    }
}
