package com.rinconsur.conteo.api;

import com.rinconsur.conteo.api.dto.ReglaNegocioDto;
import com.rinconsur.conteo.api.dominio.TipoRegla;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Pruebas del contrato HTTP de las reglas de negocio: es lo que consume Retrofit
 * desde la app Android.
 */
@SpringBootTest
@AutoConfigureMockMvc
class ReglaNegocioControllerTest {

    @Autowired
    private MockMvc mvc;

    @Test
    @DisplayName("El CRUD de reglas responde 201, 200 y 204 como espera la app")
    void crudCompletoSobreReglas() throws Exception {
        // Al arrancar, el servidor siembra las reglas por defecto.
        mvc.perform(get("/api/reglas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].clave").exists());

        // Crear -> 201 con Location.
        String cuerpo = """
                {"clave":"HORARIO_ATENCION","valor":"10:00 a 21:00","tipo":"TEXTO","activa":true}
                """;
        String location = mvc.perform(post("/api/reglas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.clave").value("HORARIO_ATENCION"))
                .andReturn().getResponse().getHeader("Location");

        long id = Long.parseLong(location.substring(location.lastIndexOf('/') + 1));

        // Leer por id y por clave.
        mvc.perform(get("/api/reglas/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tipo").value(TipoRegla.TEXTO.name()));
        mvc.perform(get("/api/reglas/clave/HORARIO_ATENCION"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valor").value("10:00 a 21:00"));

        // Actualizar -> 200 con el nuevo valor.
        mvc.perform(put("/api/reglas/" + id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"clave":"HORARIO_ATENCION","valor":"11:00 a 20:00","tipo":"TEXTO"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valor").value("11:00 a 20:00"));

        // Eliminar -> 204 y luego 404.
        mvc.perform(delete("/api/reglas/" + id)).andExpect(status().isNoContent());
        mvc.perform(get("/api/reglas/" + id)).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Una regla sin clave responde 400 con el cuerpo de error uniforme")
    void validacionDevuelveErrorLegible() throws Exception {
        mvc.perform(post("/api/reglas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"clave\":\"\",\"valor\":\"x\",\"tipo\":\"TEXTO\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("clave: la clave es obligatoria"))
                .andExpect(jsonPath("$.errors.clave").exists());
    }

    @Test
    @DisplayName("Una clave repetida responde 409 Conflict")
    void claveDuplicadaDevuelveConflicto() throws Exception {
        String cuerpo = """
                {"clave":"MAX_NINOS_ACOMPANANTES","valor":"5","tipo":"ENTERO"}
                """;
        mvc.perform(post("/api/reglas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").exists());
    }
}
