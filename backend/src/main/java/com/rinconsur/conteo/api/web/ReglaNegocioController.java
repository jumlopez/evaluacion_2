package com.rinconsur.conteo.api.web;

import com.rinconsur.conteo.api.dto.ReglaNegocioDto;
import com.rinconsur.conteo.api.servicio.ReglaNegocioServicio;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Catálogo de solo lectura de las reglas de negocio. Las reglas las define el
 * negocio y el servidor las siembra al arrancar; ninguna app ni usuario las
 * modifica por HTTP. El CRUD completo queda reservado a los registros de flujo.
 *
 * <pre>
 * GET /api/reglas            lista completa
 * GET /api/reglas/{id}       una regla
 * GET /api/reglas/clave/{c}  una regla por clave
 * </pre>
 */
@RestController
@RequestMapping("/api/reglas")
public class ReglaNegocioController {

    private final ReglaNegocioServicio servicio;

    public ReglaNegocioController(ReglaNegocioServicio servicio) {
        this.servicio = servicio;
    }

    @GetMapping
    public List<ReglaNegocioDto> listar() {
        return servicio.listar();
    }

    @GetMapping("/{id}")
    public ReglaNegocioDto obtener(@PathVariable long id) {
        return servicio.obtener(id);
    }

    @GetMapping("/clave/{clave}")
    public ReglaNegocioDto obtenerPorClave(@PathVariable String clave) {
        return servicio.obtenerPorClave(clave);
    }
}
