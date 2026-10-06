package com.controlventas;

import javax.swing.SwingUtilities;

import com.controlventas.ui.Estilo;
import com.controlventas.ui.VentanaPrincipal;

public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            Estilo.aplicar();
            new VentanaPrincipal().setVisible(true);
        });
    }
}
