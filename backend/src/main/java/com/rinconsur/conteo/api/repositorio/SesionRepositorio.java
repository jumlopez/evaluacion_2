package com.rinconsur.conteo.api.repositorio;

import com.rinconsur.conteo.api.dominio.Sesion;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SesionRepositorio extends JpaRepository<Sesion, String> {

    void deleteByExpiraEnLessThan(long limite);
}
