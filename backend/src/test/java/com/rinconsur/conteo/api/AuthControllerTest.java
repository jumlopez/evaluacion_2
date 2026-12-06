package com.rinconsur.conteo.api;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Login, token de sesión y permisos por rol. */
@SpringBootTest
@AutoConfigureMockMvc
class AuthControllerTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper json;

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
    @DisplayName("El administrador recibe un token con su rol y la sesión se puede consultar")
    void loginDevuelveTokenYRol() throws Exception {
        String cuerpo = mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"usuario":"admin","clave":"admin123"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.usuario").value("admin"))
                .andExpect(jsonPath("$.rol").value("ADMIN"))
                .andExpect(jsonPath("$.expiraEn").isNumber())
                .andReturn().getResponse().getContentAsString();

        String token = json.readTree(cuerpo).get("token").asText();

        mvc.perform(get("/api/auth/sesion").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.usuario").value("admin"))
                .andExpect(jsonPath("$.rol").value("ADMIN"));
    }

    @Test
    @DisplayName("Una contraseña incorrecta responde 401 con mensaje legible")
    void credencialesInvalidasDevuelven401() throws Exception {
        mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"usuario":"admin","clave":"incorrecta"}
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message").value("Usuario o contraseña incorrectos"));
    }

    @Test
    @DisplayName("Sin token no se puede leer ni modificar las reglas")
    void sinTokenDevuelve401() throws Exception {
        mvc.perform(get("/api/reglas"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Falta el token de sesión"));
    }

    @Test
    @DisplayName("El operador consulta las reglas, pero no puede modificarlas")
    void operadorNoPuedeModificarReglas() throws Exception {
        String tokenOperador = token("operador", "operador123");

        mvc.perform(get("/api/reglas").header("Authorization", "Bearer " + tokenOperador))
                .andExpect(status().isOk());

        mvc.perform(post("/api/reglas")
                        .header("Authorization", "Bearer " + tokenOperador)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"clave":"REGLA_SOLO_ADMIN","valor":"x","tipo":"TEXTO"}
                                """))
                .andExpect(status().isMethodNotAllowed());
    }

    @Test
    @DisplayName("El administrador tampoco modifica el catálogo de reglas")
    void administradorNoModificaReglas() throws Exception {
        String tokenAdmin = token("admin", "admin123");

        mvc.perform(post("/api/reglas")
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"clave":"REGLA_PRUEBA_ADMIN","valor":"ok","tipo":"TEXTO"}
                                """))
                .andExpect(status().isMethodNotAllowed());
    }

    @Test
    @DisplayName("Al cerrar sesión el token deja de servir")
    void logoutInvalidaElToken() throws Exception {
        String token = token("admin", "admin123");
        String cabecera = "Bearer " + token;

        mvc.perform(post("/api/auth/logout").header("Authorization", cabecera))
                .andExpect(status().isNoContent());

        mvc.perform(get("/api/reglas").header("Authorization", cabecera))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("El estado del servidor es público para probar la conexión")
    void estadoEsPublico() throws Exception {
        mvc.perform(get("/api/estado"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("ok"));
    }
}
