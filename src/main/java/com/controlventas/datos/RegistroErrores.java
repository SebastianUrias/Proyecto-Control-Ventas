package com.controlventas.datos;

import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Registro simple de errores a archivo en UTF-8 con rotación automática por tamaño.
 * Nunca lanza excepciones al escribir para no ocultar el fallo original.
 */
public final class RegistroErrores {
    private static final long TAMANO_MAXIMO_DEFECTO = 1024L * 1024L;
    private static final DateTimeFormatter MARCA_TIEMPO =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private static Path archivoLog;
    private static long tamanoMaximoBytes = TAMANO_MAXIMO_DEFECTO;

    private RegistroErrores() {
    }

    public static synchronized void configurar(Path archivo) {
        configurar(archivo, TAMANO_MAXIMO_DEFECTO);
    }

    static synchronized void configurar(Path archivo, long maxBytes) {
        archivoLog = archivo == null ? null : archivo.toAbsolutePath();
        tamanoMaximoBytes = Math.max(1L, maxBytes);
    }

    public static synchronized Path archivoActual() {
        return archivoLog;
    }

    public static synchronized void registrarError(String contexto, Throwable error) {
        String entrada = formatearEntrada(contexto, error);
        if (archivoLog == null) {
            System.err.print(entrada);
            return;
        }
        try {
            Path carpeta = archivoLog.getParent();
            if (carpeta != null) {
                Files.createDirectories(carpeta);
            }
            if (Files.exists(archivoLog) && Files.size(archivoLog) >= tamanoMaximoBytes) {
                Path rotado = archivoLog.resolveSibling(archivoLog.getFileName() + ".1");
                Files.move(archivoLog, rotado, StandardCopyOption.REPLACE_EXISTING);
            }
            Files.writeString(archivoLog, entrada, StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            System.err.print(entrada);
            System.err.println("No se pudo escribir en el archivo de registro: " + e.getMessage());
        }
    }

    private static String formatearEntrada(String contexto, Throwable error) {
        StringBuilder sb = new StringBuilder();
        sb.append('[').append(MARCA_TIEMPO.format(LocalDateTime.now())).append("] ERROR ");
        sb.append(contexto == null || contexto.isBlank() ? "Aplicación" : contexto);
        if (error != null) {
            if (error.getMessage() != null && !error.getMessage().isBlank()) {
                sb.append(": ").append(error.getMessage());
            }
            sb.append(System.lineSeparator());
            StringWriter sw = new StringWriter();
            try (PrintWriter pw = new PrintWriter(sw)) {
                error.printStackTrace(pw);
            }
            sb.append(sw);
        } else {
            sb.append(System.lineSeparator());
        }
        return sb.toString();
    }
}
