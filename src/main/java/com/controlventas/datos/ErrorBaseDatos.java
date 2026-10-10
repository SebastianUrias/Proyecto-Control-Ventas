package com.controlventas.datos;

/** Error al leer o escribir la base de datos. Es no verificada para no ensuciar la interfaz. */
public class ErrorBaseDatos extends RuntimeException {
    public ErrorBaseDatos(String mensaje) {
        super(mensaje);
    }

    public ErrorBaseDatos(String mensaje, Throwable causa) {
        super(causa.getMessage() == null ? mensaje : mensaje + " (" + causa.getMessage() + ")", causa);
    }
}
