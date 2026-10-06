package com.controlventas.model;

public enum TipoPago {
    CHEQUE("Cheque"),
    TRANSFERENCIA("Transferencia"),
    TERMINAL("Terminal"),
    EFECTIVO("Efectivo");

    private final String etiqueta;

    TipoPago(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    @Override
    public String toString() {
        return etiqueta;
    }
}
