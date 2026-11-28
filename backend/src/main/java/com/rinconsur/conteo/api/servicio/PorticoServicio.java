package com.rinconsur.conteo.api.servicio;

import com.rinconsur.conteo.api.dominio.ConteoPortico;
import com.rinconsur.conteo.api.dto.ConteoPorticoDto;
import com.rinconsur.conteo.api.exception.ResourceNotFoundException;
import com.rinconsur.conteo.api.repositorio.ConteoPorticoRepositorio;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * CRUD de las lecturas de pórtico. Un acceso tiene un solo total por día: guardar
 * dos veces el mismo día actualiza el registro en lugar de duplicarlo.
 */
@Service
public class PorticoServicio {

    private final ConteoPorticoRepositorio repositorio;

    public PorticoServicio(ConteoPorticoRepositorio repositorio) {
        this.repositorio = repositorio;
    }

    @Transactional(readOnly = true)
    public List<ConteoPorticoDto> listar(Integer acceso, Long dia) {
        List<ConteoPortico> encontrados;
        if (acceso != null) {
            encontrados = repositorio.findByAccesoIdOrderByFechaMillisDesc(acceso);
        } else if (dia != null) {
            encontrados = repositorio.findByFechaMillisOrderByAccesoIdAsc(dia);
        } else {
            encontrados = repositorio.findAllByOrderByFechaMillisDescAccesoIdAsc();
        }
        return encontrados.stream().map(PorticoServicio::aDto).toList();
    }

    @Transactional(readOnly = true)
    public ConteoPorticoDto obtener(long id) {
        return aDto(buscar(id));
    }

    @Transactional
    public ConteoPorticoDto crear(ConteoPorticoDto dto) {
        long ahora = System.currentTimeMillis();
        ConteoPortico guardado = repositorio
                .findByAccesoIdAndFechaMillis(dto.accesoId(), dto.fechaMillis())
                .map(existente -> {
                    existente.setPersonas(dto.personas());
                    existente.setActualizadoEn(ahora);
                    return existente;
                })
                .orElseGet(() -> new ConteoPortico(
                        dto.accesoId(),
                        dto.fechaMillis(),
                        dto.personas(),
                        ahora
                ));
        return aDto(repositorio.save(guardado));
    }

    @Transactional
    public ConteoPorticoDto actualizar(long id, ConteoPorticoDto dto) {
        ConteoPortico conteo = buscar(id);
        conteo.setAccesoId(dto.accesoId());
        conteo.setFechaMillis(dto.fechaMillis());
        conteo.setPersonas(dto.personas());
        conteo.setActualizadoEn(System.currentTimeMillis());
        return aDto(repositorio.save(conteo));
    }

    @Transactional
    public void eliminar(long id) {
        repositorio.delete(buscar(id));
    }

    private ConteoPortico buscar(long id) {
        return repositorio.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No existe el conteo de pórtico con id " + id));
    }

    private static ConteoPorticoDto aDto(ConteoPortico conteo) {
        return new ConteoPorticoDto(
                conteo.getId(),
                conteo.getAccesoId(),
                conteo.getFechaMillis(),
                conteo.getPersonas(),
                conteo.getActualizadoEn()
        );
    }
}
