package com.controlventas.ui;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Component;
import java.awt.Container;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import javax.swing.JLabel;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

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

    @Test
    void escribirFechaCortaNoLanzaExcepcionEnDocumentListener() throws Exception {
        List<Cliente> clientes = new ArrayList<>();
        PanelNuevaVenta[] panel = new PanelNuevaVenta[1];
        SwingUtilities.invokeAndWait(() -> panel[0] = new PanelNuevaVenta(clientes, v -> { }));

        JTextField txtFecha = buscarTextFieldConLongitud(panel[0], 10);
        assertDoesNotThrow(() -> {
            SwingUtilities.invokeAndWait(() -> {
                txtFecha.setText("1-1-2026");
                txtFecha.setText("10-10-25");
            });
            SwingUtilities.invokeAndWait(() -> { });
        });
    }

    @Test
    void cantidadFormateaMilesYNoAceptaComaComoDecimalEnganoso() throws Exception {
        Cliente ana = new Cliente("ANA", "RUIZ", "");
        List<Cliente> clientes = new ArrayList<>(List.of(ana));
        PanelNuevaVenta[] panel = new PanelNuevaVenta[1];
        SwingUtilities.invokeAndWait(() -> panel[0] = new PanelNuevaVenta(clientes, v -> { }));

        List<JTextField> campos18 = buscarTextFieldsConLongitud(panel[0], 18);
        // orden de creación en PanelNuevaVenta: recibo(0), precio(1), cantidad(2)
        JTextField txtPrecio = campos18.get(1);
        JTextField txtCantidad = campos18.get(2);

        SwingUtilities.invokeAndWait(() -> {
            txtCantidad.setText("1,5");
        });
        SwingUtilities.invokeAndWait(() -> { });
        assertEquals("15", txtCantidad.getText());

        SwingUtilities.invokeAndWait(() -> {
            txtPrecio.setText("4500");
            txtCantidad.setText("1500");
        });
        SwingUtilities.invokeAndWait(() -> { });
        assertEquals("1,500", txtCantidad.getText());
        JLabel total = buscarEtiquetaConTexto(panel[0], "6,750");
        assertTrue(total != null && total.getText().contains("6,750"));
    }

    @Test
    void refrescarClienteSeleccionadoActualizaRenombreOEliminacion() throws Exception {
        Cliente ana = new Cliente("ANA", "RUIZ", "");
        List<Cliente> clientes = new ArrayList<>(List.of(ana));
        PanelNuevaVenta[] panel = new PanelNuevaVenta[1];
        SwingUtilities.invokeAndWait(() -> panel[0] = new PanelNuevaVenta(clientes, v -> { }));

        JTextField txtCliente = buscarTextFieldConLongitud(panel[0], 24);
        // Simular selección invocando método interno vía autocompletado o reflexión de paquete:
        // usamos reflejo de campo solo para fijar clienteSeleccionado y validar refrescarClienteSeleccionado
        var campo = PanelNuevaVenta.class.getDeclaredField("clienteSeleccionado");
        campo.setAccessible(true);
        SwingUtilities.invokeAndWait(() -> {
            try {
                campo.set(panel[0], ana);
            } catch (IllegalAccessException e) {
                throw new AssertionError(e);
            }
            ana.modificar("ANA MARÍA", "RUIZ", "", "");
            panel[0].refrescarClienteSeleccionado();
            assertEquals("ANA MARÍA RUIZ", txtCliente.getText());

            clientes.clear();
            panel[0].refrescarClienteSeleccionado();
            assertEquals("", txtCliente.getText());
            assertTrue(txtCliente.isEditable());
        });
    }

    private static JTextField buscarTextFieldConLongitud(Container raiz, int columnas) {
        return buscarTextFieldsConLongitud(raiz, columnas).get(0);
    }

    private static List<JTextField> buscarTextFieldsConLongitud(Container raiz, int columnas) {
        List<JTextField> encontrados = new ArrayList<>();
        recolectarTextFields(raiz, columnas, encontrados);
        return encontrados;
    }

    private static void recolectarTextFields(Container raiz, int columnas, List<JTextField> destino) {
        for (Component c : raiz.getComponents()) {
            if (c instanceof JTextField tf && tf.getColumns() == columnas) {
                destino.add(tf);
            }
            if (c instanceof Container hijo) {
                recolectarTextFields(hijo, columnas, destino);
            }
        }
    }

    private static JLabel buscarEtiquetaConTexto(Container raiz, String fragmento) {
        for (Component c : raiz.getComponents()) {
            if (c instanceof JLabel lbl && lbl.getText() != null && lbl.getText().contains(fragmento)) {
                return lbl;
            }
            if (c instanceof Container hijo) {
                JLabel encontrada = buscarEtiquetaConTexto(hijo, fragmento);
                if (encontrada != null) {
                    return encontrada;
                }
            }
        }
        return null;
    }
}
