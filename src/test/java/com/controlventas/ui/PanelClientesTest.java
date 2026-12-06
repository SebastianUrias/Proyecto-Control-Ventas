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
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.Test;

import com.controlventas.model.Cliente;
import com.controlventas.model.Planta;
import com.controlventas.model.Producto;
import com.controlventas.model.UnidadCantidad;
import com.controlventas.model.Venta;

class PanelClientesTest {
    @Test
    void filtraSinAcentosYPorTelefonoYCuentaPendientes() throws Exception {
        Cliente jose = new Cliente("JOSÉ", "LÓPEZ", "", "6671112233");
        Cliente maria = new Cliente("MARÍA", "PÉREZ", "", "");
        List<Cliente> clientes = new ArrayList<>(List.of(jose, maria));
        List<Venta> ventas = new ArrayList<>(List.of(
                new Venta("1", LocalDate.now(), jose, Producto.UREA, Planta.TRINIDAD,
                        new BigDecimal("1000"), BigDecimal.ONE, UnidadCantidad.TN, List.of())));

        PanelClientes[] panel = new PanelClientes[1];
        SwingUtilities.invokeAndWait(() -> panel[0] = new PanelClientes(
                clientes, ventas, c -> { }, (a, b) -> { }, c -> { }));

        JTable tabla = buscarComponente(panel[0], JTable.class);
        JTextField txtBuscar = buscarComponente(panel[0], JTextField.class);

        SwingUtilities.invokeAndWait(() -> {
            assertEquals(2, tabla.getRowCount());
            assertTrue(existeEtiqueta(panel[0], "1 cliente pendiente de teléfono"));

            txtBuscar.setText("jose");
            assertEquals(1, tabla.getRowCount());
            assertEquals("JOSÉ LÓPEZ", tabla.getValueAt(0, 0));
            assertEquals(1L, tabla.getValueAt(0, 2));

            txtBuscar.setText("667111");
            assertEquals(1, tabla.getRowCount());

            txtBuscar.setText("");
            clientes.add(new Cliente("CARLOS", "SOTO", "", ""));
            panel[0].refrescar();
            assertEquals(3, tabla.getRowCount());
            assertTrue(existeEtiqueta(panel[0], "2 clientes pendientes de teléfono"));
        });
    }

    private static <T extends Component> T buscarComponente(Container raiz, Class<T> tipo) {
        for (Component c : raiz.getComponents()) {
            if (tipo.isInstance(c)) {
                return tipo.cast(c);
            }
            if (c instanceof Container hijo) {
                T encontrado = buscarComponente(hijo, tipo);
                if (encontrado != null) {
                    return encontrado;
                }
            }
        }
        return null;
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
}
