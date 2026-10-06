package com.controlventas.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

public record Venta(LocalDate fecha, Cliente cliente, Producto producto, Planta planta,
                    BigDecimal precioTonelada, BigDecimal kilos) {
    public static BigDecimal calcularTotal(BigDecimal precioTonelada, BigDecimal kilos) {
        return precioTonelada.multiply(kilos)
                .divide(BigDecimal.valueOf(1000), 2, RoundingMode.HALF_UP);
    }

    public BigDecimal total() {
        return calcularTotal(precioTonelada, kilos);
    }
}
