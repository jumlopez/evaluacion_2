package com.rinconsur.conteo.api;

import com.rinconsur.conteo.api.dto.ConteoPorticoDto;
import com.rinconsur.conteo.api.dto.RegistroDto;
import com.rinconsur.conteo.api.dto.ResumenAccesoDto;
import com.rinconsur.conteo.api.exception.BusinessRuleException;
import com.rinconsur.conteo.api.repositorio.ConteoPorticoRepositorio;
import com.rinconsur.conteo.api.repositorio.RegistroFlujoRepositorio;
import com.rinconsur.conteo.api.servicio.FlujoServicio;
import com.rinconsur.conteo.api.servicio.PorticoServicio;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Pruebas del núcleo: las reglas de negocio del servidor, el aforo y el cruce con
 * los pórticos.
 */
@SpringBootTest
class FlujoServicioTest {

    @Autowired
    private FlujoServicio flujo;

    @Autowired
    private PorticoServicio porticos;

    @Autowired
    private RegistroFlujoRepositorio registros;

    @Autowired
    private ConteoPorticoRepositorio conteos;

    private long ahora;

    @BeforeEach
    void limpiar() {
        registros.deleteAll();
        conteos.deleteAll();
        ahora = System.currentTimeMillis();
    }

    @Test
    @DisplayName("El servidor rechaza lo que las reglas de negocio prohíben")
    void crearAplicaLasReglasDeNegocio() {
        // Acceso inexistente: solo se habilitan los accesos 1 a 4.
        assertThatThrownBy(() -> flujo.crear(entrada(9, "FEMENINO", "Joven", 1, 0)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("no está habilitado");

        // Más personas que el tope de la regla MAX_PERSONAS_POR_REGISTRO (500).
        assertThatThrownBy(() -> flujo.crear(entrada(1, "FEMENINO", "Joven", 501, 0)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("máximo de 500");

        // Característica etaria fuera del catálogo.
        assertThatThrownBy(() -> flujo.crear(entrada(1, "FEMENINO", "18-29", 1, 0)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("característica etaria");

        // La compra solo se informa en las salidas.
        assertThatThrownBy(() -> flujo.crear(new RegistroDto(
                null, 1, ahora, "ENTRADA", "MASCULINO", "Adulto", 2, 0, true)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("solo se informa en las salidas");

        // La regla COMPRA_OBLIGATORIA_EN_SALIDA exige el dato al salir.
        assertThatThrownBy(() -> flujo.crear(new RegistroDto(
                null, 1, ahora, "SALIDA", "MASCULINO", "Adulto", 2, 0, null)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("deben informar si la persona compró");

        // Y un registro que cumple todo se guarda sin problema.
        RegistroDto valido = flujo.crear(entrada(1, "FEMENINO", "Adulto mayor", 3, 2));
        assertThat(valido.id()).isNotNull();
        assertThat(valido.ninosAcompanantes()).isEqualTo(2);
    }

    @Test
    @DisplayName("El aforo neto nunca queda en negativo y la conversión usa las salidas con dato")
    void resumenNoDejaAforoNegativo() {
        flujo.crear(entrada(1, "FEMENINO", "Joven", 1, 0));
        flujo.crear(new RegistroDto(
                null, 1, ahora, "SALIDA", "MASCULINO", "Adulto", 3, 0, true));
        flujo.crear(new RegistroDto(
                null, 1, ahora, "SALIDA", "MASCULINO", "Adulto", 1, 0, false));

        List<ResumenAccesoDto> resumen = flujo.resumen();
        ResumenAccesoDto acceso1 = resumen.stream()
                .filter(fila -> fila.accesoId() == 1)
                .findFirst()
                .orElseThrow();

        assertThat(acceso1.personasEntradas()).isEqualTo(1);
        assertThat(acceso1.personasSalidas()).isEqualTo(4);
        // Salieron más de los que entraron: el aforo se informa como 0, no negativo.
        assertThat(acceso1.aforoNeto()).isZero();
        assertThat(acceso1.compradores()).isEqualTo(3);
        assertThat(acceso1.pctCompra()).isEqualTo(0.75);
    }

    @Test
    @DisplayName("El cruce compara el total del pórtico contra lo registrado, sin separar entrada y salida")
    void cruceComparaPorticoConLoRegistrado() {
        flujo.crear(entrada(1, "FEMENINO", "Joven", 4, 1));
        flujo.crear(new RegistroDto(
                null, 1, ahora, "SALIDA", "MASCULINO", "Adulto", 1, 0, false));
        porticos.crear(new ConteoPorticoDto(null, 1, ahora, 10, null));

        var cruce = flujo.cruce();
        var fila = cruce.filas().stream()
                .filter(f -> f.accesoId() == 1)
                .findFirst()
                .orElseThrow();

        // 5 personas registradas en el acceso (4 + 1 niño) contra 10 del pórtico.
        assertThat(fila.registradoTotal()).isEqualTo(6);
        assertThat(fila.porticoPersonas()).isEqualTo(10);
        assertThat(fila.diferencia()).isEqualTo(4);
        assertThat(cruce.cobertura()).isEqualTo(0.6);
    }

    @Test
    @DisplayName("Reenviar el mismo registro no lo duplica: la sincronización se puede repetir")
    void reenviarElMismoRegistroNoDuplica() {
        RegistroDto primero = flujo.crear(entrada(2, "MASCULINO", "Adulto", 3, 1));
        RegistroDto reenviado = flujo.crear(entrada(2, "MASCULINO", "Adulto", 3, 1));

        assertThat(reenviado.id()).isEqualTo(primero.id());
        assertThat(registros.count()).isEqualTo(1);

        // Un contenido distinto sí es otro registro.
        RegistroDto distinto = flujo.crear(entrada(2, "MASCULINO", "Adulto", 4, 1));
        assertThat(distinto.id()).isNotEqualTo(primero.id());
        assertThat(registros.count()).isEqualTo(2);
    }

    private RegistroDto entrada(int acceso, String genero, String rango, int cantidad, int ninos) {        return new RegistroDto(
                null, acceso, ahora, "ENTRADA", genero, rango, cantidad, ninos, null);
    }
}
