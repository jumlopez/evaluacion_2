package com.rinconsur.conteo.api.dominio;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/**
 * Lectura diaria del pórtico de un acceso. Los pórticos solo cuentan personas que
 * transitan: no distinguen si la persona entró o salió, por eso se guarda un único
 * total por acceso y día.
 */
@Entity
@Table(
        name = "conteos_portico",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_portico_acceso_dia",
                columnNames = {"accesoId", "fechaMillis"}
        )
)
public class ConteoPortico {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Integer accesoId;

    @Column(nullable = false)
    private Long fechaMillis;

    @Column(nullable = false)
    private Integer personas;

    @Column(nullable = false)
    private Long actualizadoEn;

    protected ConteoPortico() {
    }

    public ConteoPortico(Integer accesoId, Long fechaMillis, Integer personas, Long actualizadoEn) {
        this.accesoId = accesoId;
        this.fechaMillis = fechaMillis;
        this.personas = personas;
        this.actualizadoEn = actualizadoEn;
    }

    public Long getId() {
        return id;
    }

    public Integer getAccesoId() {
        return accesoId;
    }

    public void setAccesoId(Integer accesoId) {
        this.accesoId = accesoId;
    }

    public Long getFechaMillis() {
        return fechaMillis;
    }

    public void setFechaMillis(Long fechaMillis) {
        this.fechaMillis = fechaMillis;
    }

    public Integer getPersonas() {
        return personas;
    }

    public void setPersonas(Integer personas) {
        this.personas = personas;
    }

    public Long getActualizadoEn() {
        return actualizadoEn;
    }

    public void setActualizadoEn(Long actualizadoEn) {
        this.actualizadoEn = actualizadoEn;
    }
}
