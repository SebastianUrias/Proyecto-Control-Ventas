package com.controlventas.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class NumeroAgrupadoTest {

    @Test
    void agregaComasCadaTresDigitosYConservaDecimales() {
        assertEquals("1,234,567.89",
                PanelNuevaVenta.normalizarNumeroAgrupado("1234567.89", 2));
    }

    @Test
    void aceptaComasDeAgrupacionYConservaPuntoDecimal() {
        assertEquals("1,234.5",
                PanelNuevaVenta.normalizarNumeroAgrupado("1,234.5", 2));
    }

    @Test
    void rechazaMasDeDosDecimalesEnElMonto() {
        org.junit.jupiter.api.Assertions.assertNull(
                PanelNuevaVenta.normalizarNumeroAgrupado("1234.567", 2));
    }

    @Test
    void conservaElPuntoMientrasSeCapturanLosDecimales() {
        assertEquals("1,234.",
                PanelNuevaVenta.normalizarNumeroAgrupado("1234.", 2));
    }
}
