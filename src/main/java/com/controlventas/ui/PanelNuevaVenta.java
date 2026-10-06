package com.controlventas.ui;

import com.controlventas.model.Cliente;
import com.controlventas.model.Venta;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.text.Normalizer;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

public class PanelNuevaVenta extends JPanel {
    private static final NumberFormat MONEDA = NumberFormat.getCurrencyInstance(new Locale("es", "MX"));

    private final JTextField txtNombre = new JTextField(16);
    private final JTextField txtPaterno = new JTextField(16);
    private final JTextField txtMaterno = new JTextField(16);
    private final JTextField txtPrecio = new JTextField(12);
    private final JSpinner spnCantidad = new JSpinner(new SpinnerNumberModel(1, 1, 100000, 1));
    private final JLabel lblTotal = new JLabel(MONEDA.format(0));

    private final List<Cliente> clientes;
    private final Consumer<Venta> alGuardar;

    public PanelNuevaVenta(List<Cliente> clientes, Consumer<Venta> alGuardar) {
        this.clientes = clientes;
        this.alGuardar = alGuardar;

        setLayout(new GridBagLayout());
        setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(10, 12, 10, 12);
        g.anchor = GridBagConstraints.WEST;
        g.fill = GridBagConstraints.HORIZONTAL;

        fila(g, 0, "Nombre:", txtNombre);
        fila(g, 1, "Apellido paterno:", txtPaterno);
        fila(g, 2, "Apellido materno:", txtMaterno);
        fila(g, 3, "Precio unitario:", txtPrecio);
        fila(g, 4, "Cantidad:", spnCantidad);

        lblTotal.setFont(Estilo.TOTAL);
        fila(g, 5, "Total:", lblTotal);

        JButton btnGuardar = new JButton("Guardar venta");
        btnGuardar.setPreferredSize(new Dimension(260, 60));
        btnGuardar.addActionListener(e -> guardar());
        g.gridx = 0; g.gridy = 6; g.gridwidth = 2; g.fill = GridBagConstraints.NONE;
        add(btnGuardar, g);

        txtPrecio.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { recalcular(); }
            public void removeUpdate(DocumentEvent e) { recalcular(); }
            public void changedUpdate(DocumentEvent e) { recalcular(); }
        });
        spnCantidad.addChangeListener(e -> recalcular());
    }

    private void fila(GridBagConstraints g, int y, String texto, JComponent campo) {
        g.gridy = y; g.gridwidth = 1; g.fill = GridBagConstraints.HORIZONTAL;
        g.gridx = 0; g.weightx = 0; add(new JLabel(texto), g);
        g.gridx = 1; g.weightx = 1; add(campo, g);
    }

    private BigDecimal leerPrecio() {
        try {
            BigDecimal p = new BigDecimal(txtPrecio.getText().trim().replace(",", "."));
            return p.signum() > 0 ? p : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private void recalcular() {
        BigDecimal precio = leerPrecio();
        int cant = (int) spnCantidad.getValue();
        BigDecimal total = precio == null ? BigDecimal.ZERO : precio.multiply(BigDecimal.valueOf(cant));
        lblTotal.setText(MONEDA.format(total));
    }

    private void guardar() {
        String n = formatear(txtNombre.getText());
        String p = formatear(txtPaterno.getText());
        String m = formatear(txtMaterno.getText());
        BigDecimal precio = leerPrecio();

        if (n.isEmpty()) { aviso("Escribe el nombre del cliente."); txtNombre.requestFocus(); return; }
        if (p.isEmpty()) { aviso("Escribe el apellido paterno."); txtPaterno.requestFocus(); return; }
        if (precio == null) { aviso("Escribe un precio válido mayor a 0."); txtPrecio.requestFocus(); return; }

        Cliente c = obtenerCliente(n, p, m);
        alGuardar.accept(new Venta(LocalDate.now(), c, precio, (int) spnCantidad.getValue()));
        JOptionPane.showMessageDialog(this, "Venta guardada para " + c + ".");

        txtNombre.setText("");
        txtPaterno.setText("");
        txtMaterno.setText("");
        txtPrecio.setText("");
        spnCantidad.setValue(1);
        txtNombre.requestFocus();
    }

    // reutiliza el cliente si ya existe (ignora tildes y mayúsculas); si no, lo crea
    private Cliente obtenerCliente(String n, String p, String m) {
        String k = clave(n, p, m);
        for (Cliente c : clientes) {
            if (clave(c.nombre(), c.apellidoPaterno(), c.apellidoMaterno()).equals(k)) return c;
        }
        Cliente nuevo = new Cliente(n, p, m);
        clientes.add(nuevo);
        return nuevo;
    }

    private static String clave(String n, String p, String m) {
        return Normalizer.normalize(n + "|" + p + "|" + m, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").toLowerCase();
    }

    // "juan  PEREZ" -> "Juan Perez"
    private static String formatear(String s) {
        StringBuilder sb = new StringBuilder();
        for (String w : s.trim().replaceAll("\\s+", " ").toLowerCase().split(" ")) {
            if (w.isEmpty()) continue;
            if (sb.length() > 0) sb.append(' ');
            sb.append(Character.toUpperCase(w.charAt(0))).append(w.substring(1));
        }
        return sb.toString();
    }

    private void aviso(String msg) {
        JOptionPane.showMessageDialog(this, msg, "Falta información", JOptionPane.WARNING_MESSAGE);
    }
}
