package com.controlventas.ui;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.controlventas.model.Cliente;
import com.controlventas.model.Planta;
import com.controlventas.model.Producto;
import com.controlventas.model.UnidadCantidad;
import com.controlventas.model.Venta;

class PanelNuevaVentaTest {
    @Test
    void detectaSiElNumeroDeReciboYaEstaRegistrado() {
        List<Venta> ventas = List.of(new Venta("12345", LocalDate.now(),
                new Cliente("ANA", "RUIZ", ""), Producto.UREA, Planta.TRINIDAD,
                BigDecimal.ONE, BigDecimal.ONE, UnidadCantidad.TN, List.of()));

        assertTrue(PanelNuevaVenta.numeroReciboRegistrado(ventas, "12345"));
        assertFalse(PanelNuevaVenta.numeroReciboRegistrado(ventas, "54321"));
    }
}
