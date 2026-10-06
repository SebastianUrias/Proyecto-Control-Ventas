package com.controlventas.ui;

import java.awt.Font;

import javax.swing.UIManager;

public class Estilo {
    public static final Font NORMAL = new Font("Segoe UI", Font.PLAIN, 20);
    public static final Font TOTAL = new Font("Segoe UI", Font.BOLD, 40);

    public static void aplicar() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {}
        for (String k : new String[]{"Label.font", "TextField.font", "ComboBox.font",
                "Button.font", "Spinner.font", "TabbedPane.font", "Table.font",
                "TableHeader.font", "OptionPane.messageFont", "OptionPane.buttonFont"}) {
            UIManager.put(k, NORMAL);
        }
    }
}