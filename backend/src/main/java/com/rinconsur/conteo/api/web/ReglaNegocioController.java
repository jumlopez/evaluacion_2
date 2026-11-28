package com.rinconsur.conteo.api.web;

import com.rinconsur.conteo.api.dto.ReglaNegocioDto;
import com.rinconsur.conteo.api.servicio.ReglaNegocioServicio;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

/**
 * CRUD de las reglas de negocio.
 *
 * <pre>
 * GET    /api/reglas            lista completa
 * GET    /api/reglas/{id}       una regla
 * GET    /api/reglas/clave/{c}  una regla por clave
 * POST   /api/reglas            crea (201 + Location)
 * PUT    /api/reglas/{id}       actualiza
 * DELETE /api/reglas/{id}       elimina (204)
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

    @PostMapping
    public ResponseEntity<ReglaNegocioDto> crear(@Valid @RequestBody ReglaNegocioDto regla) {
        ReglaNegocioDto creada = servicio.crear(regla);
        return ResponseEntity
                .created(URI.create("/api/reglas/" + creada.id()))
                .body(creada);
    }

    @PutMapping("/{id}")
    public ReglaNegocioDto actualizar(@PathVariable long id,
                                      @Valid @RequestBody ReglaNegocioDto regla) {
        return servicio.actualizar(id, regla);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable long id) {
        servicio.eliminar(id);
    }
}
