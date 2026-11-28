package com.rinconsur.conteo.api.repositorio;

import com.rinconsur.conteo.api.dominio.RegistroFlujo;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RegistroFlujoRepositorio extends JpaRepository<RegistroFlujo, Long> {

    List<RegistroFlujo> findAllByOrderByFechaHoraDesc();

    /** Busca por contenido para que un reenvío no duplique el registro. */
    Optional<RegistroFlujo> findFirstByHuella(String huella);

    List<RegistroFlujo> findByAccesoIdOrderByFechaHoraDesc(Integer accesoId);

    List<RegistroFlujo> findByFechaHoraGreaterThanEqualOrderByFechaHoraDesc(Long desde);

    List<RegistroFlujo> findByAccesoIdAndFechaHoraGreaterThanEqualOrderByFechaHoraDesc(
            Integer accesoId, Long desde);
}
