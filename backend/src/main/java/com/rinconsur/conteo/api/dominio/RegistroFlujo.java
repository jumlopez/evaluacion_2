package com.rinconsur.conteo.api.dominio;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Un registro de flujo: cuántas personas de un movimiento, género y característica
 * etaria cruzaron un acceso. {@code ninosAcompanantes} cuenta niños adicionales al
 * grupo y {@code compro} solo se informa en las salidas.
 */
@Entity
@Table(name = "registros_flujo")
public class RegistroFlujo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Integer accesoId;

    @Column(nullable = false)
    private Long fechaHora;

    @Column(nullable = false, length = 10)
    private String movimiento;

    @Column(nullable = false, length = 20)
    private String genero;

    @Column(nullable = false, length = 20)
    private String rangoEtario;

    @Column(nullable = false)
    private Integer cantidad;

    @Column(nullable = false)
    private Integer ninosAcompanantes;

    /** null = no se informó (siempre en las entradas). */
    private Boolean compro;

    /**
     * Huella del contenido del registro. La app puede reenviar los mismos datos
     * (por ejemplo al pulsar "Sincronizar todo"); con esta clave el servicio
     * devuelve el registro existente en vez de duplicarlo.
     */
    @Column(length = 160)
    private String huella;

    protected RegistroFlujo() {
    }

    public RegistroFlujo(Integer accesoId, Long fechaHora, String movimiento, String genero,
                         String rangoEtario, Integer cantidad, Integer ninosAcompanantes,
                         Boolean compro, String huella) {
        this.accesoId = accesoId;
        this.fechaHora = fechaHora;
        this.movimiento = movimiento;
        this.genero = genero;
        this.rangoEtario = rangoEtario;
        this.cantidad = cantidad;
        this.ninosAcompanantes = ninosAcompanantes;
        this.compro = compro;
        this.huella = huella;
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

    public Long getFechaHora() {
        return fechaHora;
    }

    public void setFechaHora(Long fechaHora) {
        this.fechaHora = fechaHora;
    }

    public String getMovimiento() {
        return movimiento;
    }

    public void setMovimiento(String movimiento) {
        this.movimiento = movimiento;
    }

    public String getGenero() {
        return genero;
    }

    public void setGenero(String genero) {
        this.genero = genero;
    }

    public String getRangoEtario() {
        return rangoEtario;
    }

    public void setRangoEtario(String rangoEtario) {
        this.rangoEtario = rangoEtario;
    }

    public Integer getCantidad() {
        return cantidad;
    }

    public void setCantidad(Integer cantidad) {
        this.cantidad = cantidad;
    }

    public Integer getNinosAcompanantes() {
        return ninosAcompanantes;
    }

    public void setNinosAcompanantes(Integer ninosAcompanantes) {
        this.ninosAcompanantes = ninosAcompanantes;
    }

    public Boolean getCompro() {
        return compro;
    }

    public void setCompro(Boolean compro) {
        this.compro = compro;
    }

    public String getHuella() {
        return huella;
    }

    public void setHuella(String huella) {
        this.huella = huella;
    }
}
