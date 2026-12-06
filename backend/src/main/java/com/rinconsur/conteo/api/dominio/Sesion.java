package com.rinconsur.conteo.api.dominio;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

/**
 * Token de sesión emitido al iniciar sesión. Se guarda en SQLite para poder
 * invalidarlo al cerrar sesión y para que caduque solo.
 */
@Entity
@Table(
        name = "sesiones",
        indexes = @Index(name = "idx_sesion_expira", columnList = "expiraEn")
)
public class Sesion {

    /** UUID sin guiones: 32 caracteres. */
    @Id
    @Column(length = 64)
    private String token;

    @Column(nullable = false)
    private Long usuarioId;

    @Column(nullable = false)
    private long creadoEn;

    @Column(nullable = false)
    private long expiraEn;

    protected Sesion() {
    }

    public Sesion(String token, Long usuarioId, long creadoEn, long expiraEn) {
        this.token = token;
        this.usuarioId = usuarioId;
        this.creadoEn = creadoEn;
        this.expiraEn = expiraEn;
    }

    public String getToken() {
        return token;
    }

    public Long getUsuarioId() {
        return usuarioId;
    }

    public long getCreadoEn() {
        return creadoEn;
    }

    public long getExpiraEn() {
        return expiraEn;
    }
}
