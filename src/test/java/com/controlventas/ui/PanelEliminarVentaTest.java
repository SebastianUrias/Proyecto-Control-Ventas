package com.controlventas.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.awt.Component;
import java.awt.Container;
import java.util.List;

import javax.swing.JTable;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.Test;

class PanelEliminarVentaTest {
    @Test
    void encabezadosUsanTextoAzulOscuroSobreFondoClaro() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            JTable tabla = buscarTabla(new PanelEliminarVenta(List.of(), venta -> { }));
            Component renderizado = tabla.getTableHeader().getDefaultRenderer()
                    .getTableCellRendererComponent(tabla, "Número de recibo", false, false, -1, 0);

            assertEquals(Estilo.AZUL_OSCURO, renderizado.getForeground());
            assertEquals(Estilo.FONDO, renderizado.getBackground());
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
}
