package com.rinconsur.conteo.api;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Pruebas del contrato HTTP de las reglas de negocio: el catálogo es de solo
 * lectura y ninguna app ni usuario lo modifica por HTTP.
 */
@SpringBootTest
@AutoConfigureMockMvc
class ReglaNegocioControllerTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper json;

    private String autorizacion;

    @BeforeEach
    void iniciarSesionComoAdministrador() throws Exception {
        autorizacion = "Bearer " + token("admin", "admin123");
    }

    private String token(String usuario, String clave) throws Exception {
        String cuerpo = mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"usuario":"%s","clave":"%s"}
                                """.formatted(usuario, clave)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return json.readTree(cuerpo).get("token").asText();
    }

    @Test
    @DisplayName("El catálogo devuelve las reglas que siembra el servidor")
    void listarReglasSembradas() throws Exception {
        mvc.perform(get("/api/reglas").header("Authorization", autorizacion))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].clave").exists())
                .andExpect(jsonPath("$[?(@.clave == 'MAX_PERSONAS_POR_REGISTRO')]").exists())
                .andExpect(jsonPath("$[?(@.clave == 'COMPRA_OBLIGATORIA_EN_SALIDA')]").exists());
    }

    @Test
    @DisplayName("Una regla se puede leer por id y por clave")
    void obtenerPorIdYClave() throws Exception {
        String cuerpo = mvc.perform(get("/api/reglas/clave/MAX_NINOS_ACOMPANANTES")
                        .header("Authorization", autorizacion))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valor").value("20"))
                .andReturn().getResponse().getContentAsString();

        long id = json.readTree(cuerpo).get("id").asLong();

        mvc.perform(get("/api/reglas/" + id).header("Authorization", autorizacion))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.clave").value("MAX_NINOS_ACOMPANANTES"))
                .andExpect(jsonPath("$.tipo").value("ENTERO"));
    }

    @Test
    @DisplayName("Crear, editar o borrar una regla responde 405: el catálogo es fijo")
    void escrituraDeReglasNoPermitida() throws Exception {
        mvc.perform(post("/api/reglas")
                        .header("Authorization", autorizacion)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"clave":"HORARIO_ATENCION","valor":"10:00 a 21:00","tipo":"TEXTO"}
                                """))
                .andExpect(status().isMethodNotAllowed());

        mvc.perform(put("/api/reglas/1")
                        .header("Authorization", autorizacion)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"clave":"MAX_NINOS_ACOMPANANTES","valor":"99","tipo":"ENTERO"}
                                """))
                .andExpect(status().isMethodNotAllowed());

        mvc.perform(delete("/api/reglas/1").header("Authorization", autorizacion))
                .andExpect(status().isMethodNotAllowed());
    }
}
