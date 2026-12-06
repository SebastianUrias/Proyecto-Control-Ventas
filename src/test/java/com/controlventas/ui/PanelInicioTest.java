package com.controlventas.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Component;
import java.awt.Container;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.RowSorter;
import javax.swing.SortOrder;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.Test;

import com.controlventas.model.Cliente;
import com.controlventas.model.Planta;
import com.controlventas.model.Producto;
import com.controlventas.model.UnidadCantidad;
import com.controlventas.model.Venta;

class PanelInicioTest {
    @Test
    void refrescarActualizaTotalesConteoTablaYClienteSeleccionado() throws Exception {
        Cliente ana = new Cliente("ANA", "RUIZ", "");
        List<Cliente> clientes = new ArrayList<>(List.of(ana));
        List<Venta> ventas = new ArrayList<>();
        ventas.add(new Venta("100", LocalDate.now(), ana, Producto.UREA, Planta.TRINIDAD,
                new BigDecimal("1000"), new BigDecimal("2"), UnidadCantidad.TN, List.of()));
        ventas.add(new Venta("101", LocalDate.of(2025, 1, 10), ana, Producto.AMONIACO, Planta.TRINIDAD,
                new BigDecimal("1000"), new BigDecimal("10"), UnidadCantidad.TN, List.of()));

        PanelInicio[] panel = new PanelInicio[1];
        PanelNuevaVenta[] nuevaVenta = new PanelNuevaVenta[1];
        SwingUtilities.invokeAndWait(() -> {
            nuevaVenta[0] = new PanelNuevaVenta(clientes, v -> { });
            panel[0] = new PanelInicio(ventas, clientes, () -> { }, nuevaVenta[0]);
        });

        var campo = PanelNuevaVenta.class.getDeclaredField("clienteSeleccionado");
        campo.setAccessible(true);

        SwingUtilities.invokeAndWait(() -> {
            try {
                campo.set(nuevaVenta[0], ana);
            } catch (IllegalAccessException e) {
                throw new AssertionError(e);
            }
            ana.modificar("ANA MARÍA", "RUIZ", "", "");
            ventas.add(new Venta("102", LocalDate.now(), ana, Producto.UREA, Planta.TRINIDAD,
                    new BigDecimal("1000"), new BigDecimal("1"), UnidadCantidad.TN, List.of()));
            clientes.add(new Cliente("LUIS", "PÉREZ", ""));

            panel[0].refrescar();

            assertTrue(existeEtiqueta(panel[0], "2 clientes registrados."));
            assertTrue(existeEtiqueta(panel[0], "3,000"));
            assertTrue(existeEtiqueta(panel[0], "13,000"));

            JTextField txtCliente = buscarTextFieldConLongitud(nuevaVenta[0], 24);
            assertEquals("ANA MARÍA RUIZ", txtCliente.getText());

            JTable tabla = buscarTabla(panel[0]);
            assertEquals(3, tabla.getRowCount());
            tabla.getRowSorter().setSortKeys(List.of(new RowSorter.SortKey(5, SortOrder.ASCENDING)));
            assertTrue(tabla.getValueAt(0, 5).toString().contains("1,000"));
            assertTrue(tabla.getValueAt(1, 5).toString().contains("2,000"));
            assertTrue(tabla.getValueAt(2, 5).toString().contains("10,000"));
        });
    }

    private static boolean existeEtiqueta(Container raiz, String fragmento) {
        for (Component c : raiz.getComponents()) {
            if (c instanceof JLabel lbl && lbl.getText() != null && lbl.getText().contains(fragmento)) {
                return true;
            }
            if (c instanceof Container hijo && existeEtiqueta(hijo, fragmento)) {
                return true;
            }
        }
        return false;
    }

    private static JTable buscarTabla(Container raiz) {
        for (Component c : raiz.getComponents()) {
            if (c instanceof JTable tabla) {
                return tabla;
            }
            if (c instanceof Container hijo) {
                JTable tabla = buscarTabla(hijo);
                if (tabla != null) {
                    return tabla;
                }
            }
        }
        return null;
    }

    private static JTextField buscarTextFieldConLongitud(Container raiz, int columnas) {
        for (Component c : raiz.getComponents()) {
            if (c instanceof JTextField tf && tf.getColumns() == columnas) {
                return tf;
            }
            if (c instanceof Container hijo) {
                JTextField tf = buscarTextFieldConLongitud(hijo, columnas);
                if (tf != null) {
                    return tf;
                }
            }
        }
        return null;
    }
}
