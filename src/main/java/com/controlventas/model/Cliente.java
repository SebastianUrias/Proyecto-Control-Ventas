package com.controlventas.model;

import java.util.Objects;

/**
 * La identidad del cliente es nombre + apellido paterno + apellido materno.
 * El teléfono es un dato de contacto que se puede actualizar.
 */
public final class Cliente {
    private final String nombre;
    private final String apellidoPaterno;
    private final String apellidoMaterno;
    private String telefono;

    public Cliente(String nombre, String apellidoPaterno, String apellidoMaterno) {
        this(nombre, apellidoPaterno, apellidoMaterno, "");
    }

    public Cliente(String nombre, String apellidoPaterno, String apellidoMaterno, String telefono) {
        this.nombre = limpio(nombre);
        this.apellidoPaterno = limpio(apellidoPaterno);
        this.apellidoMaterno = limpio(apellidoMaterno);
        this.telefono = limpio(telefono);
    }

    private static String limpio(String texto) {
        return texto == null ? "" : texto.trim();
    }

    public String nombre() { return nombre; }
    public String apellidoPaterno() { return apellidoPaterno; }
    public String apellidoMaterno() { return apellidoMaterno; }
    public String telefono() { return telefono; }

    public void setTelefono(String telefono) {
        this.telefono = limpio(telefono);
    }

    @Override
    public boolean equals(Object otro) {
        if (this == otro) return true;
        if (!(otro instanceof Cliente c)) return false;
        return nombre.equals(c.nombre)
                && apellidoPaterno.equals(c.apellidoPaterno)
                && apellidoMaterno.equals(c.apellidoMaterno);
    }

    @Override
    public int hashCode() {
        return Objects.hash(nombre, apellidoPaterno, apellidoMaterno);
    }

    @Override
    public String toString() {
        return (nombre + " " + apellidoPaterno + " " + apellidoMaterno).trim();
    }
}
