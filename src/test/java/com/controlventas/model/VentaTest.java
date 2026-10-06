package com.controlventas.model;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;

class VentaTest {
    @Test
    void calculaTotalParaTrescientosKilos() {
        assertEquals(new BigDecimal("1350.00"),
                Venta.calcularTotal(new BigDecimal("4500"), new BigDecimal("300")));
    }

    @Test
    void calculaTotalParaQuinientosKilos() {
        assertEquals(new BigDecimal("2250.00"),
                Venta.calcularTotal(new BigDecimal("4500"), new BigDecimal("500")));
    }

    @Test
    void redondeaTotalConHalfUp() {
        assertEquals(new BigDecimal("937.63"),
                Venta.calcularTotal(new BigDecimal("3750.50"), new BigDecimal("250")));
    }
}
