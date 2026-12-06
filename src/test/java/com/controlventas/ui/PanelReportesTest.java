package com.controlventas.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Component;
import java.awt.Container;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.RowSorter;
import javax.swing.SortOrder;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.Test;

import com.controlventas.model.Cliente;
import com.controlventas.model.Pago;
import com.controlventas.model.Planta;
import com.controlventas.model.Producto;
import com.controlventas.model.TipoPago;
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
    void tablaMuestraLasColumnasYDatosDeLaPlantillaDeReporte()
            throws Exception {
        Venta venta = new Venta("1", LocalDate.now(),
                new Cliente("Ana", "Lopez", ""), Producto.UREA, Planta.TRINIDAD,
                new BigDecimal("4500"), new BigDecimal("300"), UnidadCantidad.KG,
                List.of(new Pago(TipoPago.CHEQUE, new BigDecimal("500")),
                        new Pago(TipoPago.TRANSFERENCIA, new BigDecimal("850"))));

        SwingUtilities.invokeAndWait(() -> {
            JTable tabla = buscarTabla(new PanelReportes(List.of(venta)));
            assertEquals("Cantidad", tabla.getColumnName(5));
            assertEquals("Precio unitario", tabla.getColumnName(6));
            assertEquals("Total", tabla.getColumnName(7));
            assertEquals("Método de pago", tabla.getColumnName(8));
            assertEquals(9, tabla.getColumnCount());
            for (int i = 0; i < tabla.getColumnCount(); i++) {
                assertFalse(tabla.getColumnName(i).equals("Teléfono"));
            }
            assertEquals("0.3 Tn", tabla.getValueAt(0, 5));
            NumberFormat moneda = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("es-MX"));
            assertEquals(moneda.format(new BigDecimal("4500")) + " / Tn",
                    tabla.getValueAt(0, 6));
            assertEquals(moneda.format(new BigDecimal("1350")), tabla.getValueAt(0, 7));
            assertEquals("Cheque, Transferencia", tabla.getValueAt(0, 8));
        });
    }

    @Test
    void resumenMuestraTotalVendidoYTotalToneladasEnLugarDeTotalPagado() throws Exception {
        Venta primera = new Venta("1", LocalDate.now(),
                new Cliente("Ana", "Lopez", ""), Producto.UREA, Planta.TRINIDAD,
                new BigDecimal("4500"), new BigDecimal("300"), UnidadCantidad.KG,
                List.of(new Pago(TipoPago.CHEQUE, new BigDecimal("500"))));
        Venta segunda = new Venta("2", LocalDate.now(),
                new Cliente("Luis", "Perez", ""), Producto.AMONIACO, Planta.TRINIDAD,
                new BigDecimal("5000"), new BigDecimal("1.2"), UnidadCantidad.TN,
                List.of(new Pago(TipoPago.TRANSFERENCIA, new BigDecimal("6000"))));

        SwingUtilities.invokeAndWait(() -> {
            PanelReportes panel = new PanelReportes(List.of(primera, segunda));
            JLabel resumen = buscarResumen(panel);
            NumberFormat moneda = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("es-MX"));
            assertTrue(resumen.getText().contains("2 ventas"));
            assertTrue(resumen.getText().contains("Total vendido: " + moneda.format(new BigDecimal("7350"))));
            assertTrue(resumen.getText().contains("Total Toneladas: 1.5 Tn"));
            assertFalse(resumen.getText().contains("Total pagado"));
            assertFalse(resumen.getText().contains("Total Pagado"));
        });
    }

    @Test
    void refrescarIncorporaNuevasVentasYOrdenaCorrectamentePorFechaTotalYCantidad() throws Exception {
        List<Venta> ventas = new ArrayList<>();
        ventas.add(new Venta("10", LocalDate.of(2026, 10, 2),
                new Cliente("Ana", "Lopez", ""), Producto.UREA, Planta.TRINIDAD,
                new BigDecimal("1000"), new BigDecimal("2"), UnidadCantidad.TN, List.of()));
        ventas.add(new Venta("2", LocalDate.of(2026, 1, 5),
                new Cliente("Luis", "Perez", ""), Producto.AMONIACO, Planta.TRINIDAD,
                new BigDecimal("1000"), new BigDecimal("10"), UnidadCantidad.TN, List.of()));

        SwingUtilities.invokeAndWait(() -> {
            PanelReportes panel = new PanelReportes(ventas);
            JComboBox<?> cmbPeriodo = buscarPeriodoCombo(panel);
            cmbPeriodo.setSelectedItem("Todas");
            JTable tabla = buscarTabla(panel);
            assertEquals(2, tabla.getRowCount());

            // Agregar una nueva venta y verificar refrescar()
            ventas.add(new Venta("3", LocalDate.of(2026, 5, 1),
                    new Cliente("Mario", "Diaz", ""), Producto.UREA, Planta.TRINIDAD,
                    new BigDecimal("1000"), new BigDecimal("5"), UnidadCantidad.TN, List.of()));
            panel.refrescar();
            assertEquals(3, tabla.getRowCount());

            // Ordenar por Fecha ascendente: 05/01/2026 debe ir antes que 01/05/2026 y 02/10/2026
            tabla.getRowSorter().setSortKeys(List.of(new RowSorter.SortKey(1, SortOrder.ASCENDING)));
            assertEquals("05/01/2026", tabla.getValueAt(0, 1));
            assertEquals("01/05/2026", tabla.getValueAt(1, 1));
            assertEquals("02/10/2026", tabla.getValueAt(2, 1));

            // Ordenar por Cantidad ascendente: 2 Tn < 5 Tn < 10 Tn
            tabla.getRowSorter().setSortKeys(List.of(new RowSorter.SortKey(5, SortOrder.ASCENDING)));
            assertEquals("2 Tn", tabla.getValueAt(0, 5));
            assertEquals("5 Tn", tabla.getValueAt(1, 5));
            assertEquals("10 Tn", tabla.getValueAt(2, 5));

            // Ordenar por Total ascendente: $2,000.00 < $5,000.00 < $10,000.00
            tabla.getRowSorter().setSortKeys(List.of(new RowSorter.SortKey(7, SortOrder.ASCENDING)));
            assertTrue(tabla.getValueAt(0, 7).toString().contains("2,000"));
            assertTrue(tabla.getValueAt(1, 7).toString().contains("5,000"));
            assertTrue(tabla.getValueAt(2, 7).toString().contains("10,000"));
        });
    }

    private static JComboBox<?> buscarPeriodoCombo(Container contenedor) {
        for (Component componente : contenedor.getComponents()) {
            if (componente instanceof JComboBox<?> combo) {
                return combo;
            }
            if (componente instanceof Container hijo) {
                JComboBox<?> combo = buscarPeriodoCombo(hijo);
                if (combo != null) {
                    return combo;
                }
            }
        }
        return null;
    }

    private static JLabel buscarResumen(Container contenedor) {
        for (Component componente : contenedor.getComponents()) {
            if (componente instanceof JLabel etiqueta && etiqueta.getText().contains("ventas")) {
                return etiqueta;
            }
            if (componente instanceof Container hijo) {
                JLabel etiqueta = buscarResumen(hijo);
                if (etiqueta != null) {
                    return etiqueta;
                }
            }
        }
        return null;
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
