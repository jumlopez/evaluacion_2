package com.rinconsur.conteo.api.web;

import com.rinconsur.conteo.api.dto.ConteoPorticoDto;
import com.rinconsur.conteo.api.servicio.PorticoServicio;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

/**
 * CRUD de los conteos de pórtico.
 *
 * <pre>
 * GET    /api/porticos?acceso=&amp;dia=  lista filtrada
 * GET    /api/porticos/{id}          un conteo
 * POST   /api/porticos               crea o reemplaza el total del día
 * PUT    /api/porticos/{id}          actualiza
 * DELETE /api/porticos/{id}          elimina (204)
 * </pre>
 */
@RestController
@RequestMapping("/api/porticos")
public class PorticoController {

    private final PorticoServicio servicio;

    public PorticoController(PorticoServicio servicio) {
        this.servicio = servicio;
    }

    @GetMapping
    public List<ConteoPorticoDto> listar(@RequestParam(required = false) Integer acceso,
                                         @RequestParam(required = false) Long dia) {
        return servicio.listar(acceso, dia);
    }

    @GetMapping("/{id}")
    public ConteoPorticoDto obtener(@PathVariable long id) {
        return servicio.obtener(id);
    }

    @PostMapping
    public ResponseEntity<ConteoPorticoDto> crear(@Valid @RequestBody ConteoPorticoDto conteo) {
        ConteoPorticoDto creado = servicio.crear(conteo);
        return ResponseEntity
                .created(URI.create("/api/porticos/" + creado.id()))
                .body(creado);
    }

    @PutMapping("/{id}")
    public ConteoPorticoDto actualizar(@PathVariable long id,
                                       @Valid @RequestBody ConteoPorticoDto conteo) {
        return servicio.actualizar(id, conteo);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable long id) {
        servicio.eliminar(id);
    }
}
