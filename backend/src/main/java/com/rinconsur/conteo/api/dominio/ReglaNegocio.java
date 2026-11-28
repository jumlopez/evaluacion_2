package com.rinconsur.conteo.api.dominio;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/**
 * Regla de negocio configurable desde el servidor.
 *
 * <p>La app no trae los topes escritos en el código: los pide al servidor y el
 * servidor los aplica al validar cada registro de flujo. Así el administrador de la
 * tienda puede cambiar, por ejemplo, el máximo de personas por registro sin publicar
 * una nueva versión de la app.</p>
 */
@Entity
@Table(
        name = "reglas_negocio",
        uniqueConstraints = @UniqueConstraint(name = "uk_regla_clave", columnNames = "clave")
)
public class ReglaNegocio {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 60)
    private String clave;

    @Column(nullable = false, length = 200)
    private String valor;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 12)
    private TipoRegla tipo = TipoRegla.TEXTO;

    @Column(length = 240)
    private String descripcion;

    /** Una regla inactiva se ignora: la app usa su valor por defecto. */
    @Column(nullable = false)
    private boolean activa = true;

    @Column(nullable = false)
    private long actualizadoEn;

    protected ReglaNegocio() {
    }

    public ReglaNegocio(String clave, String valor, TipoRegla tipo, String descripcion) {
        this.clave = clave;
        this.valor = valor;
        this.tipo = tipo;
        this.descripcion = descripcion;
        this.activa = true;
        this.actualizadoEn = System.currentTimeMillis();
    }

    public Long getId() {
        return id;
    }

    public String getClave() {
        return clave;
    }

    public void setClave(String clave) {
        this.clave = clave;
    }

    public String getValor() {
        return valor;
    }

    public void setValor(String valor) {
        this.valor = valor;
    }

    public TipoRegla getTipo() {
        return tipo;
    }

    public void setTipo(TipoRegla tipo) {
        this.tipo = tipo;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public boolean isActiva() {
        return activa;
    }

    public void setActiva(boolean activa) {
        this.activa = activa;
    }

    public long getActualizadoEn() {
        return actualizadoEn;
    }

    public void setActualizadoEn(long actualizadoEn) {
        this.actualizadoEn = actualizadoEn;
    }
}
