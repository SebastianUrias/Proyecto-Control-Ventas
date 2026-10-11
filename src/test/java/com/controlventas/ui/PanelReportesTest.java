package com.controlventas.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.awt.Component;
import java.awt.Container;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import javax.swing.JTable;
import javax.swing.SwingUtilities;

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

    @Test
    void tablaMuestraCantidadEnToneladasAntesDelTotalVendidoSinColumnaDePagado()
            throws Exception {
        Venta venta = new Venta("1", LocalDate.now(),
                new Cliente("Ana", "Lopez", ""), Producto.UREA, Planta.TRINIDAD,
                new BigDecimal("4500"), new BigDecimal("300"), UnidadCantidad.KG, List.of());

        SwingUtilities.invokeAndWait(() -> {
            JTable tabla = buscarTabla(new PanelReportes(List.of(venta)));
            assertEquals("Cantidad", tabla.getColumnName(6));
            assertEquals("Total vendido", tabla.getColumnName(7));
            assertEquals(8, tabla.getColumnCount());
            for (int i = 0; i < tabla.getColumnCount(); i++) {
                assertFalse(tabla.getColumnName(i).equals("Pagado"));
            }
            assertEquals("0.3 Tn", tabla.getValueAt(0, 6));
        });
    }

    private static JTable buscarTabla(Container contenedor) {
        for (Component componente : contenedor.getComponents()) {
            if (componente instanceof JTable tabla) {
                return tabla;
            }
            if (componente instanceof Container hijo) {
                JTable tabla = buscarTabla(hijo);
                if (tabla != null) {
                    return tabla;
                }
            }
        }
        return null;
    }

    private static Venta venta(String recibo, LocalDate fecha, String nombreCliente) {
        return new Venta(recibo, fecha, new Cliente(nombreCliente, "Lopez", ""),
                Producto.UREA, Planta.TRINIDAD, BigDecimal.ONE, BigDecimal.ONE,
                UnidadCantidad.TN, List.of());
    }
}
