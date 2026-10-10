package com.controlventas;

import java.time.LocalDate;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

import com.controlventas.datos.BaseDatos;
import com.controlventas.datos.ErrorBaseDatos;
import com.controlventas.datos.RepositorioSqlite;
import com.controlventas.ui.Estilo;
import com.controlventas.ui.VentanaPrincipal;

public class Main {
    private static final int RESPALDOS_A_CONSERVAR = 30;

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            Estilo.aplicar();

            VentanaPrincipal ventana;
            try {
                BaseDatos baseDatos = BaseDatos.abrir();
                respaldar(baseDatos);
                ventana = new VentanaPrincipal(new RepositorioSqlite(baseDatos));
            } catch (ErrorBaseDatos e) {
                JOptionPane.showMessageDialog(null,
                        "No se pudo abrir la base de datos de ventas.\n\n" + e.getMessage(),
                        "Control de Ventas", JOptionPane.ERROR_MESSAGE);
                System.exit(1);
                return;
            }
            ventana.setVisible(true);
        });
    }

    // Si el respaldo falla, la aplicación sigue funcionando: solo se avisa en la consola.
    private static void respaldar(BaseDatos baseDatos) {
        try {
            baseDatos.respaldarDiario(LocalDate.now(), RESPALDOS_A_CONSERVAR);
        } catch (ErrorBaseDatos e) {
            System.err.println("Respaldo omitido: " + e.getMessage());
        }
    }
}
