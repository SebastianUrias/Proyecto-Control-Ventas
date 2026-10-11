package com.controlventas.ui;

import java.awt.Font;
import java.awt.Color;

import javax.swing.SwingConstants;
import javax.swing.UIManager;
import javax.swing.UnsupportedLookAndFeelException;
import javax.swing.JTable;
import javax.swing.table.DefaultTableCellRenderer;

public class Estilo {
    public static final Color AZUL_OSCURO = new Color(42, 29, 111);
    public static final Color AZUL = new Color(79, 145, 216);
    public static final Color AZUL_FUERTE = new Color(43, 95, 163);
    public static final Color AMARILLO = new Color(245, 216, 133);
    public static final Color FONDO = new Color(247, 247, 240);
    public static final Color TEXTO = new Color(42, 29, 82);
    public static final Color TEXTO_SECUNDARIO = new Color(101, 119, 143);
    public static final Color BORDE = new Color(218, 226, 237);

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
        UIManager.put("Button.foreground", AZUL_FUERTE);
        UIManager.put("Button.horizontalAlignment", SwingConstants.CENTER);
        UIManager.put("Button.verticalAlignment", SwingConstants.CENTER);
        UIManager.put("TextField.background", Color.WHITE);
        UIManager.put("ComboBox.background", Color.WHITE);
        UIManager.put("Table.background", Color.WHITE);
        UIManager.put("TableHeader.background", AZUL_OSCURO);
        UIManager.put("TableHeader.foreground", Color.WHITE);
        UIManager.put("Table.selectionBackground", new Color(222, 235, 250));
        UIManager.put("Table.selectionForeground", TEXTO);
        for (String k : new String[]{"Label.font", "TextField.font", "ComboBox.font", "Button.font",
                "TabbedPane.font", "Table.font", "TableHeader.font",
                "OptionPane.messageFont", "OptionPane.buttonFont"}) {
            UIManager.put(k, NORMAL);
        }
    }

    public static void estilizarEncabezadoTabla(JTable tabla) {
        estilizarEncabezadoTabla(tabla, AZUL_OSCURO, Color.WHITE);
    }

    public static void estilizarEncabezadoTabla(JTable tabla, Color fondo, Color texto) {
        var encabezado = tabla.getTableHeader();
        encabezado.setOpaque(true);
        encabezado.setBackground(fondo);
        encabezado.setForeground(texto);
        encabezado.setFont(encabezado.getFont().deriveFont(Font.BOLD));
        encabezado.setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override
            public java.awt.Component getTableCellRendererComponent(
                    JTable tabla, Object valor, boolean seleccionado, boolean tieneFoco,
                    int fila, int columna) {
                super.getTableCellRendererComponent(
                        tabla, valor, seleccionado, tieneFoco, fila, columna);
                setOpaque(true);
                setBackground(fondo);
                setForeground(texto);
                setFont(encabezado.getFont().deriveFont(Font.BOLD));
                setHorizontalAlignment(SwingConstants.LEFT);
                setBorder(UIManager.getBorder("TableHeader.cellBorder"));
                return this;
            }
        });
    }
}
