package com.rinconsur.conteo.api.servicio;

import com.rinconsur.conteo.api.dominio.RolUsuario;
import com.rinconsur.conteo.api.dominio.Sesion;
import com.rinconsur.conteo.api.dominio.Usuario;
import com.rinconsur.conteo.api.dto.LoginDto;
import com.rinconsur.conteo.api.dto.SesionDto;
import com.rinconsur.conteo.api.exception.NoAutorizadoException;
import com.rinconsur.conteo.api.repositorio.SesionRepositorio;
import com.rinconsur.conteo.api.repositorio.UsuarioRepositorio;
import com.rinconsur.conteo.api.seguridad.HashClave;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Login con token de sesión.
 *
 * <p>Las contraseñas se guardan con PBKDF2. Al iniciar sesión se crea un token
 * aleatorio en la tabla {@code sesiones}; la app lo envía como
 * {@code Authorization: Bearer <token>} en cada petición. El token caduca a las
 * horas configuradas y se borra al cerrar sesión.</p>
 */
@Service
public class AuthServicio {

    public static final String CABECERA = "Authorization";
    public static final String PREFIJO_BEARER = "Bearer ";
    public static final String ATRIBUTO_SESION = "sesion";

    private final UsuarioRepositorio usuarios;
    private final SesionRepositorio sesiones;

    private final String adminUsuario;
    private final String adminClave;
    private final String operadorUsuario;
    private final String operadorClave;
    private final long horasSesion;

    public AuthServicio(
            UsuarioRepositorio usuarios,
            SesionRepositorio sesiones,
            @Value("${app.auth.admin.usuario:admin}") String adminUsuario,
            @Value("${app.auth.admin.clave:admin123}") String adminClave,
            @Value("${app.auth.operador.usuario:operador}") String operadorUsuario,
            @Value("${app.auth.operador.clave:operador123}") String operadorClave,
            @Value("${app.auth.sesion.horas:12}") long horasSesion) {
        this.usuarios = usuarios;
        this.sesiones = sesiones;
        this.adminUsuario = adminUsuario;
        this.adminClave = adminClave;
        this.operadorUsuario = operadorUsuario;
        this.operadorClave = operadorClave;
        this.horasSesion = horasSesion;
    }

    /** Crea los dos usuarios de arranque si la base está vacía. */
    @PostConstruct
    public void sembrar() {
        sembrarSiFalta(adminUsuario, "Administrador", adminClave, RolUsuario.ADMIN);
        sembrarSiFalta(operadorUsuario, "Operador de cámaras", operadorClave, RolUsuario.OPERADOR);
    }

    private void sembrarSiFalta(String usuario, String nombre, String clave, RolUsuario rol) {
        if (!usuarios.existsByUsuario(usuario)) {
            usuarios.save(new Usuario(usuario, nombre, HashClave.crear(clave), rol));
        }
    }

    @Transactional
    public SesionDto iniciarSesion(LoginDto credenciales) {
        Usuario usuario = usuarios.findByUsuario(credenciales.usuario().trim())
                .filter(Usuario::isActivo)
                .orElseThrow(() -> new NoAutorizadoException("Usuario o contraseña incorrectos"));

        if (!HashClave.verificar(credenciales.clave(), usuario.getClaveHash())) {
            throw new NoAutorizadoException("Usuario o contraseña incorrectos");
        }

        long ahora = System.currentTimeMillis();
        sesiones.deleteByExpiraEnLessThan(ahora);

        String token = UUID.randomUUID().toString().replace("-", "");
        long expiraEn = ahora + horasSesion * 3_600_000L;
        sesiones.save(new Sesion(token, usuario.getId(), ahora, expiraEn));
        return aDto(token, usuario, expiraEn);
    }

    /** Devuelve la sesión vigente o lanza 401 si el token no existe o caducó. */
    @Transactional
    public SesionDto validar(String token) {
        long ahora = System.currentTimeMillis();
        Sesion sesion = sesiones.findById(token)
                .orElseThrow(() -> new NoAutorizadoException("Sesión inválida o vencida"));

        if (sesion.getExpiraEn() <= ahora) {
            sesiones.delete(sesion);
            throw new NoAutorizadoException("Sesión inválida o vencida");
        }

        Usuario usuario = usuarios.findById(sesion.getUsuarioId())
                .filter(Usuario::isActivo)
                .orElseThrow(() -> new NoAutorizadoException("Sesión inválida o vencida"));

        return aDto(sesion.getToken(), usuario, sesion.getExpiraEn());
    }

    @Transactional
    public void cerrarSesion(String token) {
        if (token != null && !token.isBlank()) {
            sesiones.deleteById(token);
        }
    }

    private static SesionDto aDto(String token, Usuario usuario, long expiraEn) {
        return new SesionDto(
                token,
                usuario.getUsuario(),
                usuario.getNombre(),
                usuario.getRol(),
                expiraEn
        );
    }
}
