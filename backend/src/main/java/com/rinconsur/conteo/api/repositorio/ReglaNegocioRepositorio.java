package com.rinconsur.conteo.api.repositorio;

import com.rinconsur.conteo.api.dominio.ReglaNegocio;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ReglaNegocioRepositorio extends JpaRepository<ReglaNegocio, Long> {

    List<ReglaNegocio> findAllByOrderByClaveAsc();

    Optional<ReglaNegocio> findByClave(String clave);

    boolean existsByClave(String clave);

    boolean existsByClaveAndIdNot(String clave, Long id);
}
