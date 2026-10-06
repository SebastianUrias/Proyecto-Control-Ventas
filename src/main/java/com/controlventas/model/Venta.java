package com.controlventas.model;

import java.math.BigDecimal;
import java.time.LocalDate;

public record Venta(LocalDate fecha, Cliente cliente, BigDecimal precioUnitario, int cantidad) {
    public BigDecimal total() {
        return precioUnitario.multiply(BigDecimal.valueOf(cantidad));
    }
}
