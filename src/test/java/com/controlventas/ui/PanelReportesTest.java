package com.controlventas.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.controlventas.model.Cliente;
import com.controlventas.model.Planta;
import com.controlventas.model.Producto;
import com.controlventas.model.UnidadCantidad;
import com.controlventas.model.Venta;

class PanelReportesTest {

    @Test
    void periodoTodasYValorTodosIncluyeVentasDeTodoElHistorial() {
        List<Venta> ventas = List.of(
                venta("1", LocalDate.of(2020, 3, 10), "Ana"),
                venta("2", LocalDate.of(2023, 8, 21), "Luis"));

        assertEquals(ventas.size(), PanelReportes.filtrarVentas(ventas, "Todas", "Todos").size());
    }

    @Test
    void valorVacioNoAplicaUnFiltroDeCliente() {
        List<Venta> ventas = List.of(venta("1", LocalDate.of(2024, 1, 5), "Ana"));

        assertEquals(ventas.size(), PanelReportes.filtrarVentas(ventas, "Todas", " ").size());
    }

    private static Venta venta(String recibo, LocalDate fecha, String nombreCliente) {
        return new Venta(recibo, fecha, new Cliente(nombreCliente, "Lopez", ""),
                Producto.UREA, Planta.TRINIDAD, BigDecimal.ONE, BigDecimal.ONE,
                UnidadCantidad.TN, List.of());
    }
}
