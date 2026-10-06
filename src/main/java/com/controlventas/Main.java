package com.controlventas;

import com.controlventas.ui.Estilo;
import com.controlventas.ui.VentanaPrincipal;

import javax.swing.SwingUtilities;

public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            Estilo.aplicar();
            new VentanaPrincipal().setVisible(true);
        });
    }
}
