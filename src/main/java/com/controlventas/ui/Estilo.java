package com.controlventas.ui;

import java.awt.Font;
import java.awt.Color;

import javax.swing.SwingConstants;
import javax.swing.UIManager;
import javax.swing.UnsupportedLookAndFeelException;

public class Estilo {
    public static final Color VERDE_OSCURO = new Color(22, 62, 48);
    public static final Color VERDE = new Color(53, 112, 79);
    public static final Color VERDE_FUERTE = new Color(28, 105, 57);
    public static final Color AMARILLO = new Color(245, 216, 133);
    public static final Color FONDO = new Color(247, 247, 240);
    public static final Color TEXTO = new Color(37, 65, 53);
    public static final Color TEXTO_SECUNDARIO = new Color(105, 121, 111);
    public static final Color BORDE = new Color(225, 230, 221);

    public static final Font NORMAL = new Font("Segoe UI", Font.PLAIN, 16);
    public static final Font TOTAL = new Font("Segoe UI", Font.BOLD, 34);

    public static void aplicar() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (ClassNotFoundException | InstantiationException
                 | IllegalAccessException | UnsupportedLookAndFeelException e) {
            throw new IllegalStateException("No se pudo aplicar el estilo del sistema.", e);
        }
        UIManager.put("Panel.background", FONDO);
        UIManager.put("Label.foreground", TEXTO);
        UIManager.put("Button.foreground", VERDE_FUERTE);
        UIManager.put("Button.horizontalAlignment", SwingConstants.CENTER);
        UIManager.put("Button.verticalAlignment", SwingConstants.CENTER);
        UIManager.put("TextField.background", Color.WHITE);
        UIManager.put("ComboBox.background", Color.WHITE);
        UIManager.put("Table.background", Color.WHITE);
        UIManager.put("TableHeader.background", VERDE_OSCURO);
        UIManager.put("TableHeader.foreground", Color.WHITE);
        UIManager.put("Table.selectionBackground", new Color(220, 237, 224));
        UIManager.put("Table.selectionForeground", TEXTO);
        for (String k : new String[]{"Label.font", "TextField.font", "ComboBox.font", "Button.font",
                "TabbedPane.font", "Table.font", "TableHeader.font",
                "OptionPane.messageFont", "OptionPane.buttonFont"}) {
            UIManager.put(k, NORMAL);
        }
    }
}
