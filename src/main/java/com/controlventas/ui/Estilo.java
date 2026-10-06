package com.controlventas.ui;

import java.awt.Font;

import javax.swing.UIManager;
import javax.swing.UnsupportedLookAndFeelException;

public class Estilo {
    public static final Font NORMAL = new Font("Segoe UI", Font.PLAIN, 20);
    public static final Font TOTAL = new Font("Segoe UI", Font.BOLD, 40);

    public static void aplicar() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (ClassNotFoundException | InstantiationException
                 | IllegalAccessException | UnsupportedLookAndFeelException e) {
            throw new IllegalStateException("No se pudo aplicar el estilo del sistema.", e);
        }
        for (String k : new String[]{"Label.font", "TextField.font", "ComboBox.font", "Button.font",
                "TabbedPane.font", "Table.font", "TableHeader.font",
                "OptionPane.messageFont", "OptionPane.buttonFont"}) {
            UIManager.put(k, NORMAL);
        }
    }
}
