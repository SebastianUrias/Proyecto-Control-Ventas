package com.controlventas.model;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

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

    @Test
    void calculaTotalEnKilogramosConPrecioPorTonelada() {
        assertEquals(new BigDecimal("1350.00"),
                Venta.calcularTotal(new BigDecimal("4500"), new BigDecimal("300"), UnidadCantidad.KG));
    }

    @Test
    void calculaTotalMultiplicandoPrecioPorTonelada() {
        assertEquals(new BigDecimal("1350.00"),
                Venta.calcularTotal(new BigDecimal("4500"), new BigDecimal("0.3"), UnidadCantidad.TN));
    }

    @Test
    void ventaConConstructorAnteriorInterpretaCantidadComoKilogramos() {
        Venta venta = new Venta(LocalDate.now(), new Cliente("Ana", "López", ""),
                Producto.values()[0], Planta.values()[0], new BigDecimal("4500"),
                new BigDecimal("300"));

        assertEquals(new BigDecimal("1350.00"), venta.total());
        assertEquals(new BigDecimal("0.3"), venta.toneladas());
    }

    @Test
    void rechazaPrecioOCantidadNoPositivos() {
        Cliente cliente = new Cliente("Ana", "López", "");
        assertThrows(IllegalArgumentException.class,
                () -> new Venta(LocalDate.now(), cliente, Producto.UREA, Planta.TRINIDAD,
                        BigDecimal.ZERO, new BigDecimal("100")));
        assertThrows(IllegalArgumentException.class,
                () -> new Venta(LocalDate.now(), cliente, Producto.UREA, Planta.TRINIDAD,
                        new BigDecimal("-10"), new BigDecimal("100")));
        assertThrows(IllegalArgumentException.class,
                () -> new Venta(LocalDate.now(), cliente, Producto.UREA, Planta.TRINIDAD,
                        new BigDecimal("4500"), BigDecimal.ZERO));
        assertThrows(IllegalArgumentException.class,
                () -> new Venta(LocalDate.now(), cliente, Producto.UREA, Planta.TRINIDAD,
                        new BigDecimal("4500"), new BigDecimal("-5")));
    }
}
