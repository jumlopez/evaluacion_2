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
 * Usuario que inicia sesión en la app. La contraseña nunca se guarda en claro:
 * {@link #claveHash} contiene el resultado de PBKDF2 con sal aleatoria.
 */
@Entity
@Table(
        name = "usuarios",
        uniqueConstraints = @UniqueConstraint(name = "uk_usuario_login", columnNames = "usuario")
)
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 60)
    private String usuario;

    @Column(nullable = false, length = 120)
    private String nombre;

    @Column(nullable = false, length = 240)
    private String claveHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 12)
    private RolUsuario rol = RolUsuario.OPERADOR;

    @Column(nullable = false)
    private boolean activo = true;

    @Column(nullable = false)
    private long creadoEn;

    protected Usuario() {
    }

    public Usuario(String usuario, String nombre, String claveHash, RolUsuario rol) {
        this.usuario = usuario;
        this.nombre = nombre;
        this.claveHash = claveHash;
        this.rol = rol;
        this.activo = true;
        this.creadoEn = System.currentTimeMillis();
    }

    public Long getId() {
        return id;
    }

    public String getUsuario() {
        return usuario;
    }

    public String getNombre() {
        return nombre;
    }

    public String getClaveHash() {
        return claveHash;
    }

    public RolUsuario getRol() {
        return rol;
    }

    public boolean isActivo() {
        return activo;
    }

    public void setActivo(boolean activo) {
        this.activo = activo;
    }

    public long getCreadoEn() {
        return creadoEn;
    }
}
