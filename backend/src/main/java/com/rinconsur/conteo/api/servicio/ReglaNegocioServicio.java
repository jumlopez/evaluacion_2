package com.rinconsur.conteo.api.servicio;

import com.rinconsur.conteo.api.dominio.ReglaNegocio;
import com.rinconsur.conteo.api.dominio.TipoRegla;
import com.rinconsur.conteo.api.dto.ReglaNegocioDto;
import com.rinconsur.conteo.api.exception.ConflictException;
import com.rinconsur.conteo.api.exception.ResourceNotFoundException;
import com.rinconsur.conteo.api.repositorio.ReglaNegocioRepositorio;
import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;

/**
 * CRUD de las reglas de negocio y lectura tipada de sus valores.
 *
 * <p>Los valores por defecto viven aquí, no en el controlador, para que si una regla
 * se desactiva o se borra el sistema siga funcionando con un criterio razonable.</p>
 */
@Service
public class ReglaNegocioServicio {

    public static final String MAX_PERSONAS_POR_REGISTRO = "MAX_PERSONAS_POR_REGISTRO";
    public static final String MAX_NINOS_ACOMPANANTES = "MAX_NINOS_ACOMPANANTES";
    public static final String ACCESOS_HABILITADOS = "ACCESOS_HABILITADOS";
    public static final String CARACTERISTICAS_ETARIAS = "CARACTERISTICAS_ETARIAS";
    public static final String GENEROS_CAPTURABLES = "GENEROS_CAPTURABLES";
    public static final String COMPRA_OBLIGATORIA_EN_SALIDA = "COMPRA_OBLIGATORIA_EN_SALIDA";

    public static final int PERSONAS_POR_DEFECTO = 500;
    public static final int NINOS_POR_DEFECTO = 20;
    public static final List<Integer> ACCESOS_POR_DEFECTO = List.of(1, 2, 3, 4);
    public static final List<String> EDADES_POR_DEFECTO =
            List.of("Joven", "Adulto", "Adulto mayor");
    public static final List<String> GENEROS_POR_DEFECTO = List.of("FEMENINO", "MASCULINO");

    private final ReglaNegocioRepositorio repositorio;

    public ReglaNegocioServicio(ReglaNegocioRepositorio repositorio) {
        this.repositorio = repositorio;
    }

    /** Catálogo inicial: son las reglas que la app ya aplicaba en el código. */
    @PostConstruct
    public void sembrar() {
        sembrarSiFalta(MAX_PERSONAS_POR_REGISTRO, "500", TipoRegla.ENTERO,
                "Tope de personas adultas por registro de captura");
        sembrarSiFalta(MAX_NINOS_ACOMPANANTES, "20", TipoRegla.ENTERO,
                "Tope de niños acompañantes por registro");
        sembrarSiFalta(ACCESOS_HABILITADOS, "1,2,3,4", TipoRegla.TEXTO,
                "Accesos operativos: 1, 2 y 3 en el primer piso; 4 en el segundo piso");
        sembrarSiFalta(CARACTERISTICAS_ETARIAS, "Joven,Adulto,Adulto mayor", TipoRegla.TEXTO,
                "Características etarias que el operador puede elegir");
        sembrarSiFalta(GENEROS_CAPTURABLES, "FEMENINO,MASCULINO", TipoRegla.TEXTO,
                "Géneros que el operador puede contar");
        sembrarSiFalta(COMPRA_OBLIGATORIA_EN_SALIDA, "true", TipoRegla.BOOLEANO,
                "Exige informar si la persona compró al registrar una salida");
    }

    private void sembrarSiFalta(String clave, String valor, TipoRegla tipo, String descripcion) {
        if (!repositorio.existsByClave(clave)) {
            repositorio.save(new ReglaNegocio(clave, valor, tipo, descripcion));
        }
    }

    // ------------------------------------------------------------------ CRUD

    @Transactional(readOnly = true)
    public List<ReglaNegocioDto> listar() {
        return repositorio.findAllByOrderByClaveAsc().stream().map(ReglaNegocioServicio::aDto).toList();
    }

    @Transactional(readOnly = true)
    public ReglaNegocioDto obtener(long id) {
        return aDto(buscar(id));
    }

    @Transactional(readOnly = true)
    public ReglaNegocioDto obtenerPorClave(String clave) {
        return repositorio.findByClave(clave)
                .map(ReglaNegocioServicio::aDto)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No existe la regla con clave " + clave));
    }

    @Transactional
    public ReglaNegocioDto crear(ReglaNegocioDto dto) {
        String clave = dto.clave().trim();
        if (repositorio.existsByClave(clave)) {
            throw new ConflictException("Ya existe una regla con la clave " + clave);
        }
        ReglaNegocio regla = new ReglaNegocio(
                clave,
                dto.valor().trim(),
                dto.tipo() == null ? TipoRegla.TEXTO : dto.tipo(),
                dto.descripcion()
        );
        regla.setActiva(dto.activa() == null || dto.activa());
        return aDto(repositorio.save(regla));
    }

    @Transactional
    public ReglaNegocioDto actualizar(long id, ReglaNegocioDto dto) {
        ReglaNegocio regla = buscar(id);
        String clave = dto.clave().trim();
        if (repositorio.existsByClaveAndIdNot(clave, id)) {
            throw new ConflictException("Ya existe otra regla con la clave " + clave);
        }
        regla.setClave(clave);
        regla.setValor(dto.valor().trim());
        regla.setTipo(dto.tipo() == null ? regla.getTipo() : dto.tipo());
        regla.setDescripcion(dto.descripcion());
        if (dto.activa() != null) {
            regla.setActiva(dto.activa());
        }
        regla.setActualizadoEn(System.currentTimeMillis());
        return aDto(repositorio.save(regla));
    }

    @Transactional
    public void eliminar(long id) {
        repositorio.delete(buscar(id));
    }

    private ReglaNegocio buscar(long id) {
        return repositorio.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No existe la regla con id " + id));
    }

    // ------------------------------------------------- valores tipados

    /** Valor entero de una regla activa; si falta o no es un número usa el respaldo. */
    @Transactional(readOnly = true)
    public int entero(String clave, int porDefecto) {
        return valorActivo(clave)
                .map(texto -> {
                    try {
                        return Integer.parseInt(texto.trim());
                    } catch (NumberFormatException ex) {
                        return porDefecto;
                    }
                })
                .orElse(porDefecto);
    }

    /** Valor booleano de una regla activa ("true"/"false"); si falta usa el respaldo. */
    @Transactional(readOnly = true)
    public boolean booleano(String clave, boolean porDefecto) {
        return valorActivo(clave)
                .map(texto -> Boolean.parseBoolean(texto.trim()))
                .orElse(porDefecto);
    }

    /** Lista de textos separados por coma de una regla activa. */
    @Transactional(readOnly = true)
    public List<String> lista(String clave, List<String> porDefecto) {
        return valorActivo(clave)
                .map(texto -> Arrays.stream(texto.split(","))
                        .map(String::trim)
                        .filter(parte -> !parte.isEmpty())
                        .toList())
                .filter(lista -> !lista.isEmpty())
                .orElse(porDefecto);
    }

    /** Lista de accesos habilitados como números. */
    @Transactional(readOnly = true)
    public List<Integer> accesos() {
        return valorActivo(ACCESOS_HABILITADOS)
                .map(texto -> Arrays.stream(texto.split(","))
                        .map(String::trim)
                        .filter(parte -> parte.matches("\\d+"))
                        .map(Integer::parseInt)
                        .toList())
                .filter(lista -> !lista.isEmpty())
                .orElse(ACCESOS_POR_DEFECTO);
    }

    private java.util.Optional<String> valorActivo(String clave) {
        return repositorio.findByClave(clave)
                .filter(ReglaNegocio::isActiva)
                .map(ReglaNegocio::getValor);
    }

    static ReglaNegocioDto aDto(ReglaNegocio regla) {
        return new ReglaNegocioDto(
                regla.getId(),
                regla.getClave(),
                regla.getValor(),
                regla.getTipo(),
                regla.getDescripcion(),
                regla.isActiva(),
                regla.getActualizadoEn()
        );
    }
}
