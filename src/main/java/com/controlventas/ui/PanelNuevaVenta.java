package com.controlventas.ui;

import com.controlventas.model.Cliente;
import com.controlventas.model.Venta;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

public class PanelNuevaVenta extends JPanel {
    private static final NumberFormat MONEDA = NumberFormat.getCurrencyInstance(new Locale("es", "MX"));

    private final JComboBox<Cliente> cmbCliente = new JComboBox<>();
    private final JTextField txtPrecio = new JTextField(12);
    private final JSpinner spnCantidad = new JSpinner(new SpinnerNumberModel(1, 1, 100000, 1));
    private final JLabel lblTotal = new JLabel(MONEDA.format(0));
    private final Consumer<Venta> alGuardar;

    public PanelNuevaVenta(List<Cliente> clientes, Consumer<Venta> alGuardar) {
        this.alGuardar = alGuardar;
        clientes.forEach(cmbCliente::addItem);

        setLayout(new GridBagLayout());
        setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(12, 12, 12, 12);
        g.anchor = GridBagConstraints.WEST;
        g.fill = GridBagConstraints.HORIZONTAL;

        fila(g, 0, "Cliente:", cmbCliente);
        fila(g, 1, "Precio unitario:", txtPrecio);
        fila(g, 2, "Cantidad:", spnCantidad);

        lblTotal.setFont(Estilo.TOTAL);
        fila(g, 3, "Total:", lblTotal);

        JButton btnGuardar = new JButton("Guardar venta");
        btnGuardar.setPreferredSize(new Dimension(260, 60));
        btnGuardar.addActionListener(e -> guardar());
        g.gridx = 0; g.gridy = 4; g.gridwidth = 2; g.fill = GridBagConstraints.NONE;
        add(btnGuardar, g);

        txtPrecio.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { recalcular(); }
            public void removeUpdate(DocumentEvent e) { recalcular(); }
            public void changedUpdate(DocumentEvent e) { recalcular(); }
        });
        spnCantidad.addChangeListener(e -> recalcular());
    }

    private void fila(GridBagConstraints g, int y, String texto, JComponent campo) {
        g.gridy = y; g.gridwidth = 1;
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
        Cliente c = (Cliente) cmbCliente.getSelectedItem();
        BigDecimal precio = leerPrecio();
        if (c == null) { aviso("Elige un cliente."); return; }
        if (precio == null) { aviso("Escribe un precio válido mayor a 0."); txtPrecio.requestFocus(); return; }

        alGuardar.accept(new Venta(LocalDate.now(), c, precio, (int) spnCantidad.getValue()));
        JOptionPane.showMessageDialog(this, "Venta guardada.");
        txtPrecio.setText("");
        spnCantidad.setValue(1);
        txtPrecio.requestFocus();
    }

    private void aviso(String msg) {
        JOptionPane.showMessageDialog(this, msg, "Falta información", JOptionPane.WARNING_MESSAGE);
    }
}
