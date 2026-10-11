package com.controlventas.model;

public enum Planta {
    TRINIDAD("Planta Trinidad"),
    PALOS_BLANCOS("Planta Palos Blancos"),
    BURRION("Planta Burrion"),
    CALLEJONES_DE_TAMAZULA("Planta Callejones de Tamazula"),
    CALLE_700("Planta Calle 700"),
    PROGRESO("Planta Progreso"),
    COREREPE("Planta Corerepe"),
    JUAN_JOSE_RIOS("Planta Juan José Ríos"),
    Y("Planta Y");

    private final String nombre;

    Planta(String nombre) {
        this.nombre = nombre;
    }

    @Override
    public String toString() {
        return nombre;
    }
}
