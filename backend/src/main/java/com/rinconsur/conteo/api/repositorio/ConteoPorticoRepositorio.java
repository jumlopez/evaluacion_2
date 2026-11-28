package com.rinconsur.conteo.api.repositorio;

import com.rinconsur.conteo.api.dominio.ConteoPortico;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ConteoPorticoRepositorio extends JpaRepository<ConteoPortico, Long> {

    List<ConteoPortico> findAllByOrderByFechaMillisDescAccesoIdAsc();

    List<ConteoPortico> findByAccesoIdOrderByFechaMillisDesc(Integer accesoId);

    List<ConteoPortico> findByFechaMillisOrderByAccesoIdAsc(Long fechaMillis);

    Optional<ConteoPortico> findByAccesoIdAndFechaMillis(Integer accesoId, Long fechaMillis);
}
