package com.controlventas.model;

import java.math.BigDecimal;

public enum UnidadCantidad {
    KG("Kg", BigDecimal.valueOf(1000)),
    TN("Tn", BigDecimal.ONE);

    private final String etiqueta;
    private final BigDecimal kilogramosPorTonelada;

    UnidadCantidad(String etiqueta, BigDecimal kilogramosPorTonelada) {
        this.etiqueta = etiqueta;
        this.kilogramosPorTonelada = kilogramosPorTonelada;
    }

    public BigDecimal aToneladas(BigDecimal cantidad) {
        return cantidad.divide(kilogramosPorTonelada);
    }

    @Override
    public String toString() {
        return etiqueta;
    }
}
