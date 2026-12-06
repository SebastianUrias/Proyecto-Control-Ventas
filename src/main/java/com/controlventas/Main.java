package com.controlventas;

import java.time.LocalDate;
import java.util.concurrent.ExecutionException;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;

import com.controlventas.datos.BaseDatos;
import com.controlventas.datos.ErrorBaseDatos;
import com.controlventas.datos.RegistroErrores;
import com.controlventas.datos.RepositorioSqlite;
import com.controlventas.ui.Estilo;
import com.controlventas.ui.VentanaPrincipal;

public class Main {
    private static final int RESPALDOS_A_CONSERVAR = 30;

    public static void main(String[] args) {
        RegistroErrores.configurar(BaseDatos.rutaPorDefecto().getParent().resolve("controlventas.log"));
        Thread.setDefaultUncaughtExceptionHandler((hilo, error) ->
                RegistroErrores.registrarError("Excepción no controlada en " + hilo.getName(), error));

        SwingUtilities.invokeLater(() -> {
            Estilo.aplicar();

            BaseDatos baseDatos;
            VentanaPrincipal ventana;
            try {
                baseDatos = BaseDatos.abrir();
                RegistroErrores.configurar(baseDatos.carpetaDatos().resolve("controlventas.log"));
                ventana = new VentanaPrincipal(new RepositorioSqlite(baseDatos));
            } catch (ErrorBaseDatos e) {
                RegistroErrores.registrarError("Apertura de base de datos", e);
                JOptionPane.showMessageDialog(null,
                        "No se pudo abrir la base de datos de ventas.\n\n" + e.getMessage(),
                        "Control de Ventas", JOptionPane.ERROR_MESSAGE);
                System.exit(1);
                return;
            }
            ventana.setVisible(true);
            respaldarEnSegundoPlano(baseDatos, ventana);
        });
    }

    private static void respaldarEnSegundoPlano(BaseDatos baseDatos, VentanaPrincipal ventana) {
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                baseDatos.respaldarDiario(LocalDate.now(), RESPALDOS_A_CONSERVAR);
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    Throwable causa = e.getCause() != null ? e.getCause() : e;
                    RegistroErrores.registrarError("Respaldo diario automático", causa);
                    ventana.mostrarAvisoRespaldo(
                            "No se pudo crear el respaldo automático de hoy (" + causa.getMessage()
                                    + "). Consulta " + RegistroErrores.archivoActual() + ".");
                }
            }
        }.execute();
    }
}
