package com.controlventas.datos;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class RegistroErroresTest {
    @AfterEach
    void limpiarConfiguracion() {
        RegistroErrores.configurar(null);
    }

    @Test
    void escribeContextoYStacktraceEnArchivoUtf8(@TempDir Path directorio) throws IOException {
        Path log = directorio.resolve("logs").resolve("controlventas.log");
        RegistroErrores.configurar(log);

        RegistroErrores.registrarError("Respaldo diario", new IllegalStateException("Fallo de prueba"));

        assertTrue(Files.exists(log));
        String contenido = Files.readString(log, StandardCharsets.UTF_8);
        assertTrue(contenido.contains("ERROR Respaldo diario: Fallo de prueba"));
        assertTrue(contenido.contains("IllegalStateException"));
    }

    @Test
    void rotaElArchivoCuandoSuperaElTamanoMaximo(@TempDir Path directorio) throws IOException {
        Path log = directorio.resolve("controlventas.log");
        RegistroErrores.configurar(log, 120L);

        RegistroErrores.registrarError("Primer error", new RuntimeException("Detalle largo 1"));
        RegistroErrores.registrarError("Segundo error", new RuntimeException("Detalle largo 2"));

        Path rotado = directorio.resolve("controlventas.log.1");
        assertTrue(Files.exists(rotado));
        assertTrue(Files.exists(log));
        String actual = Files.readString(log, StandardCharsets.UTF_8);
        String anterior = Files.readString(rotado, StandardCharsets.UTF_8);
        assertTrue(anterior.contains("Primer error"));
        assertFalse(actual.contains("Primer error"));
        assertTrue(actual.contains("Segundo error"));
    }
}
