package com.rinconsur.conteo.api.web;

import com.rinconsur.conteo.api.dto.CruceDto;
import com.rinconsur.conteo.api.dto.RegistroDto;
import com.rinconsur.conteo.api.dto.ResumenAccesoDto;
import com.rinconsur.conteo.api.servicio.FlujoServicio;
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
 * CRUD de los registros de flujo, más el resumen y el cruce con pórticos.
 *
 * <pre>
 * GET    /api/flujo?acceso=&amp;desde=  lista filtrada
 * GET    /api/flujo/{id}             un registro
 * POST   /api/flujo                  crea (201 + Location)
 * PUT    /api/flujo/{id}             actualiza
 * DELETE /api/flujo/{id}             elimina (204)
 * GET    /api/flujo/resumen          resumen por acceso
 * GET    /api/flujo/cruce            pórtico vs. registrado
 * </pre>
 */
@RestController
@RequestMapping("/api/flujo")
public class FlujoController {

    private final FlujoServicio servicio;

    public FlujoController(FlujoServicio servicio) {
        this.servicio = servicio;
    }

    @GetMapping
    public List<RegistroDto> listar(@RequestParam(required = false) Integer acceso,
                                    @RequestParam(required = false) Long desde) {
        return servicio.listar(acceso, desde);
    }

    @GetMapping("/resumen")
    public List<ResumenAccesoDto> resumen() {
        return servicio.resumen();
    }

    @GetMapping("/cruce")
    public CruceDto cruce() {
        return servicio.cruce();
    }

    @GetMapping("/{id}")
    public RegistroDto obtener(@PathVariable long id) {
        return servicio.obtener(id);
    }

    @PostMapping
    public ResponseEntity<RegistroDto> crear(@Valid @RequestBody RegistroDto registro) {
        RegistroDto creado = servicio.crear(registro);
        return ResponseEntity
                .created(URI.create("/api/flujo/" + creado.id()))
                .body(creado);
    }

    @PutMapping("/{id}")
    public RegistroDto actualizar(@PathVariable long id,
                                  @Valid @RequestBody RegistroDto registro) {
        return servicio.actualizar(id, registro);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable long id) {
        servicio.eliminar(id);
    }
}
