package com.controlventas.model;

public enum Producto {
    AMONIACO("Amoniaco"),
    TRIPLE_16("Triple 16"),
    UREA("Urea"),
    FOSFORO("Fósforo"),
    SULFATO_DE_AMONIO("Sulfato de Amonio");

    private final String nombre;

    Producto(String nombre) {
        this.nombre = nombre;
    }

    @Override
    public String toString() {
        return nombre;
    }
}
