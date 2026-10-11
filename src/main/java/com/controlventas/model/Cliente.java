package com.controlventas.model;

import java.util.Objects;

/**
 * Un cliente se identifica por nombre + apellido paterno + apellido materno (sin ids visibles).
 * Nombre, apellidos y teléfono se pueden modificar con {@link #modificar}.
 * <p>
 * Ojo: {@code equals} y {@code hashCode} usan los nombres, así que no hay que cambiar un
 * cliente mientras sea la llave de un HashMap o un elemento de un HashSet.
 */
public final class Cliente {
    private String nombre;
    private String apellidoPaterno;
    private String apellidoMaterno;
    private String telefono;

    public Cliente(String nombre, String apellidoPaterno, String apellidoMaterno) {
        this(nombre, apellidoPaterno, apellidoMaterno, "");
    }

    public Cliente(String nombre, String apellidoPaterno, String apellidoMaterno, String telefono) {
        modificar(nombre, apellidoPaterno, apellidoMaterno, telefono);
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

    public void modificar(String nombre, String apellidoPaterno, String apellidoMaterno, String telefono) {
        this.nombre = limpio(nombre);
        this.apellidoPaterno = limpio(apellidoPaterno);
        this.apellidoMaterno = limpio(apellidoMaterno);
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
