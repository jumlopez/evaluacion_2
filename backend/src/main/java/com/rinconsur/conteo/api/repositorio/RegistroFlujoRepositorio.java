package com.rinconsur.conteo.api.repositorio;

import com.rinconsur.conteo.api.dominio.RegistroFlujo;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RegistroFlujoRepositorio extends JpaRepository<RegistroFlujo, Long> {

    List<RegistroFlujo> findAllByOrderByFechaHoraDesc();

    List<RegistroFlujo> findByAccesoIdOrderByFechaHoraDesc(Integer accesoId);

    List<RegistroFlujo> findByFechaHoraGreaterThanEqualOrderByFechaHoraDesc(Long desde);

    List<RegistroFlujo> findByAccesoIdAndFechaHoraGreaterThanEqualOrderByFechaHoraDesc(
            Integer accesoId, Long desde);
}
