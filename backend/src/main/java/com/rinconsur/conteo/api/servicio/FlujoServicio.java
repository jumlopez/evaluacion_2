package com.rinconsur.conteo.api.servicio;

import com.rinconsur.conteo.api.dominio.RegistroFlujo;
import com.rinconsur.conteo.api.dto.CruceDto;
import com.rinconsur.conteo.api.dto.RegistroDto;
import com.rinconsur.conteo.api.dto.ResumenAccesoDto;
import com.rinconsur.conteo.api.exception.BusinessRuleException;
import com.rinconsur.conteo.api.exception.ResourceNotFoundException;
import com.rinconsur.conteo.api.repositorio.ConteoPorticoRepositorio;
import com.rinconsur.conteo.api.repositorio.RegistroFlujoRepositorio;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Registro de flujo: CRUD, resumen por acceso y cruce con los pórticos.
 *
 * <p>Antes de guardar se aplican las reglas de negocio que viven en la base de datos,
 * de modo que cambiarlas en el servidor cambia lo que la app puede registrar.</p>
 */
@Service
public class FlujoServicio {

    private static final String ENTRADA = "ENTRADA";
    private static final String SALIDA = "SALIDA";

    private final RegistroFlujoRepositorio registros;
    private final ConteoPorticoRepositorio porticos;
    private final ReglaNegocioServicio reglas;

    public FlujoServicio(RegistroFlujoRepositorio registros,
                         ConteoPorticoRepositorio porticos,
                         ReglaNegocioServicio reglas) {
        this.registros = registros;
        this.porticos = porticos;
        this.reglas = reglas;
    }

    // ------------------------------------------------------------------ CRUD

    @Transactional(readOnly = true)
    public List<RegistroDto> listar(Integer acceso, Long desde) {
        List<RegistroFlujo> encontrados;
        if (acceso != null && desde != null) {
            encontrados = registros
                    .findByAccesoIdAndFechaHoraGreaterThanEqualOrderByFechaHoraDesc(acceso, desde);
        } else if (acceso != null) {
            encontrados = registros.findByAccesoIdOrderByFechaHoraDesc(acceso);
        } else if (desde != null) {
            encontrados = registros.findByFechaHoraGreaterThanEqualOrderByFechaHoraDesc(desde);
        } else {
            encontrados = registros.findAllByOrderByFechaHoraDesc();
        }
        return encontrados.stream().map(FlujoServicio::aDto).toList();
    }

    @Transactional(readOnly = true)
    public RegistroDto obtener(long id) {
        return aDto(buscar(id));
    }

    @Transactional
    public RegistroDto crear(RegistroDto dto) {
        validarContraReglas(dto);
        String huella = huella(dto);
        return registros.findFirstByHuella(huella)
                .map(FlujoServicio::aDto)
                .orElseGet(() -> aDto(registros.save(desdeDto(dto, huella))));
    }

    @Transactional
    public RegistroDto actualizar(long id, RegistroDto dto) {
        validarContraReglas(dto);
        RegistroFlujo registro = buscar(id);
        registro.setAccesoId(dto.accesoId());
        registro.setFechaHora(fecha(dto));
        registro.setMovimiento(dto.movimiento());
        registro.setGenero(dto.genero());
        registro.setRangoEtario(dto.rangoEtario());
        registro.setCantidad(dto.cantidad());
        registro.setNinosAcompanantes(ninos(dto));
        registro.setCompro(dto.compro());
        registro.setHuella(huella(dto));
        return aDto(registros.save(registro));
    }

    @Transactional
    public void eliminar(long id) {
        registros.delete(buscar(id));
    }

    // --------------------------------------------------------------- resumen

    /**
     * Resumen por acceso. Las personas incluyen a los niños acompañantes porque el
     * pórtico también los cuenta, y el aforo neto nunca es negativo.
     */
    @Transactional(readOnly = true)
    public List<ResumenAccesoDto> resumen() {
        List<RegistroFlujo> todos = registros.findAll();
        return ReglaNegocioServicio.ACCESOS_POR_DEFECTO.stream()
                .map(acceso -> resumenDe(acceso, todos))
                .toList();
    }

    private ResumenAccesoDto resumenDe(int acceso, List<RegistroFlujo> todos) {
        List<RegistroFlujo> delAcceso = todos.stream()
                .filter(registro -> registro.getAccesoId() == acceso)
                .toList();
        int entradas = sumarPersonas(delAcceso, ENTRADA);
        int salidas = sumarPersonas(delAcceso, SALIDA);
        int compradores = delAcceso.stream()
                .filter(registro -> SALIDA.equals(registro.getMovimiento()))
                .filter(registro -> Boolean.TRUE.equals(registro.getCompro()))
                .mapToInt(RegistroFlujo::getCantidad)
                .sum();
        int salidasConDato = delAcceso.stream()
                .filter(registro -> SALIDA.equals(registro.getMovimiento()))
                .filter(registro -> registro.getCompro() != null)
                .mapToInt(RegistroFlujo::getCantidad)
                .sum();
        int ninosEntradas = delAcceso.stream()
                .filter(registro -> ENTRADA.equals(registro.getMovimiento()))
                .mapToInt(RegistroFlujo::getNinosAcompanantes)
                .sum();
        int ninosSalidas = delAcceso.stream()
                .filter(registro -> SALIDA.equals(registro.getMovimiento()))
                .mapToInt(RegistroFlujo::getNinosAcompanantes)
                .sum();
        double pctCompra = salidasConDato == 0 ? 0.0 : (double) compradores / salidasConDato;
        return new ResumenAccesoDto(
                acceso,
                entradas,
                salidas,
                Math.max(entradas - salidas, 0),
                compradores,
                ninosEntradas,
                ninosSalidas,
                pctCompra
        );
    }

    private int sumarPersonas(List<RegistroFlujo> registros, String movimiento) {
        return registros.stream()
                .filter(registro -> movimiento.equals(registro.getMovimiento()))
                .mapToInt(registro -> registro.getCantidad() + registro.getNinosAcompanantes())
                .sum();
    }

    /**
     * Cruce por acceso: el pórtico solo informa cuántas personas transitaron, sin
     * separar entrada de salida, por eso se compara contra el total registrado.
     */
    @Transactional(readOnly = true)
    public CruceDto cruce() {
        List<ResumenAccesoDto> resumen = resumen();
        List<CruceDto.FilaCruceDto> filas = resumen.stream()
                .map(acceso -> {
                    int portico = porticos
                            .findByAccesoIdOrderByFechaMillisDesc(acceso.accesoId()).stream()
                            .mapToInt(porticoDto -> porticoDto.getPersonas())
                            .sum();
                    int registrado = acceso.personasEntradas() + acceso.personasSalidas();
                    return new CruceDto.FilaCruceDto(
                            acceso.accesoId(),
                            portico,
                            acceso.personasEntradas(),
                            acceso.personasSalidas(),
                            registrado,
                            portico - registrado
                    );
                })
                .toList();

        int totalPortico = filas.stream().mapToInt(CruceDto.FilaCruceDto::porticoPersonas).sum();
        int totalRegistrado = filas.stream().mapToInt(CruceDto.FilaCruceDto::registradoTotal).sum();
        Double cobertura = totalPortico == 0 ? null : (double) totalRegistrado / totalPortico;
        return new CruceDto(
                filas,
                totalPortico,
                totalRegistrado,
                totalPortico - totalRegistrado,
                cobertura
        );
    }

    // ------------------------------------------------------- reglas y ayudas

    /** Aplica las reglas activas del servidor sobre el registro recibido. */
    private void validarContraReglas(RegistroDto dto) {
        if (!reglas.accesos().contains(dto.accesoId())) {
            throw new BusinessRuleException(
                    "El acceso " + dto.accesoId() + " no está habilitado en las reglas de negocio");
        }
        int maxPersonas = reglas.entero(
                ReglaNegocioServicio.MAX_PERSONAS_POR_REGISTRO,
                ReglaNegocioServicio.PERSONAS_POR_DEFECTO);
        if (dto.cantidad() > maxPersonas) {
            throw new BusinessRuleException(
                    "La cantidad supera el máximo de " + maxPersonas + " personas por registro");
        }
        int maxNinos = reglas.entero(
                ReglaNegocioServicio.MAX_NINOS_ACOMPANANTES,
                ReglaNegocioServicio.NINOS_POR_DEFECTO);
        if (ninos(dto) > maxNinos) {
            throw new BusinessRuleException(
                    "Los niños acompañantes superan el máximo de " + maxNinos + " por registro");
        }
        if (!reglas.lista(ReglaNegocioServicio.GENEROS_CAPTURABLES,
                ReglaNegocioServicio.GENEROS_POR_DEFECTO).contains(dto.genero())) {
            throw new BusinessRuleException("El género " + dto.genero() + " no está permitido");
        }
        if (!reglas.lista(ReglaNegocioServicio.CARACTERISTICAS_ETARIAS,
                ReglaNegocioServicio.EDADES_POR_DEFECTO).contains(dto.rangoEtario())) {
            throw new BusinessRuleException(
                    "La característica etaria " + dto.rangoEtario() + " no está permitida");
        }
        boolean compraObligatoria = reglas.booleano(
                ReglaNegocioServicio.COMPRA_OBLIGATORIA_EN_SALIDA, false);
        if (SALIDA.equals(dto.movimiento()) && compraObligatoria && dto.compro() == null) {
            throw new BusinessRuleException(
                    "Las salidas deben informar si la persona compró");
        }
        if (ENTRADA.equals(dto.movimiento()) && dto.compro() != null) {
            throw new BusinessRuleException(
                    "La compra solo se informa en las salidas");
        }
    }

    private RegistroFlujo buscar(long id) {
        return registros.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No existe el registro con id " + id));
    }

    private static int ninos(RegistroDto dto) {
        return dto.ninosAcompanantes() == null ? 0 : dto.ninosAcompanantes();
    }

    /** La fecha la puede enviar el cliente; si no llega, se marca con la hora del servidor. */
    private static long fecha(RegistroDto dto) {
        return dto.fechaHora() == null ? System.currentTimeMillis() : dto.fechaHora();
    }

    /**
     * Identifica el contenido del registro. Es lo que permite que la app reenvíe
     * la misma captura (sincronización manual) sin crear filas repetidas: si la
     * huella ya existe, el registro se considera enviado.
     */
    private static String huella(RegistroDto dto) {
        return String.join("|",
                String.valueOf(dto.accesoId()),
                String.valueOf(fecha(dto)),
                String.valueOf(dto.movimiento()),
                String.valueOf(dto.genero()),
                String.valueOf(dto.rangoEtario()),
                String.valueOf(dto.cantidad()),
                String.valueOf(ninos(dto)),
                String.valueOf(dto.compro()));
    }

    private static RegistroFlujo desdeDto(RegistroDto dto, String huella) {
        return new RegistroFlujo(
                dto.accesoId(),
                fecha(dto),
                dto.movimiento(),
                dto.genero(),
                dto.rangoEtario(),
                dto.cantidad(),
                ninos(dto),
                dto.compro(),
                huella
        );
    }

    private static RegistroDto aDto(RegistroFlujo registro) {
        return new RegistroDto(
                registro.getId(),
                registro.getAccesoId(),
                registro.getFechaHora(),
                registro.getMovimiento(),
                registro.getGenero(),
                registro.getRangoEtario(),
                registro.getCantidad(),
                registro.getNinosAcompanantes(),
                registro.getCompro()
        );
    }
}
