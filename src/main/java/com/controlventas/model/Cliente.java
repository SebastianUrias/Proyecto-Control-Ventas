package com.controlventas.model;

public record Cliente(String nombre, String apellidoPaterno, String apellidoMaterno) {
    @Override
    public String toString() {
        return (nombre + " " + apellidoPaterno + " " + apellidoMaterno).trim();
    }
}
