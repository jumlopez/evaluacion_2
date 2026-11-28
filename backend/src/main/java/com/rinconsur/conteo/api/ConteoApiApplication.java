package com.rinconsur.conteo.api;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * API de reglas de negocio y flujo de la Tienda Departamental Rincón Sur.
 *
 * <p>La app Android consume estos endpoints con Retrofit. Los datos quedan en SQLite
 * ({@code backend/datos/conteo.db}), igual que en el teléfono.</p>
 */
@SpringBootApplication
public class ConteoApiApplication {

    public static void main(String[] args) throws IOException {
        // SQLite crea el archivo, pero no la carpeta: se asegura antes de levantar Spring.
        Files.createDirectories(Path.of("datos"));
        SpringApplication.run(ConteoApiApplication.class, args);
    }
}
