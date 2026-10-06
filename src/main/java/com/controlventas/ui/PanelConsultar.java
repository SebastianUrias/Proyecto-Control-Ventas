package com.controlventas.ui;

import com.controlventas.model.Cliente;
import com.controlventas.model.Venta;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.text.Normalizer;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

public class PanelConsultar extends JPanel {
    private static final NumberFormat MONEDA = NumberFormat.getCurrencyInstance(new Locale("es", "MX"));
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final JTextField txtNombre = new JTextField(12);
    private final JTextField txtPaterno = new JTextField(12);
    private final JTextField txtMaterno = new JTextField(12);
    private final DefaultTableModel modelo = new DefaultTableModel(
            new String[]{"Fecha", "Cliente", "Precio unit.", "Cantidad", "Total"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JLabel lblResumen = new JLabel(" ");
    private final List<Venta> ventas;

    public PanelConsultar(List<Venta> ventas) {
        this.ventas = ventas;
        setLayout(new BorderLayout(12, 12));
        setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));

        JPanel fila1 = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 6));
        fila1.add(new JLabel("Nombre:"));
        fila1.add(txtNombre);
        fila1.add(new JLabel("Ap. paterno:"));
        fila1.add(txtPaterno);
        fila1.add(new JLabel("Ap. materno:"));
        fila1.add(txtMaterno);

        JButton btnBuscar = new JButton("Buscar");
        JButton btnLimpiar = new JButton("Limpiar");
        JPanel fila2 = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 6));
        fila2.add(btnBuscar);
        fila2.add(btnLimpiar);

        JPanel filtros = new JPanel(new GridLayout(2, 1));
        filtros.add(fila1);
        filtros.add(fila2);
        add(filtros, BorderLayout.NORTH);

        JTable tabla = new JTable(modelo);
        tabla.setRowHeight(34);
        add(new JScrollPane(tabla), BorderLayout.CENTER);

        lblResumen.setFont(Estilo.TOTAL.deriveFont(28f));
        add(lblResumen, BorderLayout.SOUTH);

        btnBuscar.addActionListener(e -> buscar());
        btnLimpiar.addActionListener(e -> limpiar());
        txtNombre.addActionListener(e -> buscar());
        txtPaterno.addActionListener(e -> buscar());
        txtMaterno.addActionListener(e -> buscar());
    }

    private void buscar() {
        String n = norm(txtNombre.getText());
        String p = norm(txtPaterno.getText());
        String m = norm(txtMaterno.getText());
        if (n.isEmpty() && p.isEmpty() && m.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Escribe al menos un nombre o apellido.",
                    "Falta información", JOptionPane.WARNING_MESSAGE);
            return;
        }

        modelo.setRowCount(0);
        BigDecimal total = BigDecimal.ZERO;
        int cuenta = 0;
        for (Venta v : ventas) {
            Cliente c = v.cliente();
            if (norm(c.nombre()).contains(n)
                    && norm(c.apellidoPaterno()).contains(p)
                    && norm(c.apellidoMaterno()).contains(m)) {
                modelo.addRow(new Object[]{
                        v.fecha().format(FECHA), c,
                        MONEDA.format(v.precioUnitario()), v.cantidad(), MONEDA.format(v.total())});
                total = total.add(v.total());
                cuenta++;
            }
        }
        lblResumen.setText(cuenta == 0
                ? "No se encontraron ventas."
                : cuenta + " venta(s) — Total: " + MONEDA.format(total));
    }

    private void limpiar() {
        txtNombre.setText("");
        txtPaterno.setText("");
        txtMaterno.setText("");
        modelo.setRowCount(0);
        lblResumen.setText(" ");
        txtNombre.requestFocus();
    }

    // ignora mayúsculas, tildes y espacios sobrantes
    private static String norm(String s) {
        return Normalizer.normalize(s.trim(), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").toLowerCase();
    }
}
