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
    private static final Locale LOCALE_MX = Locale.forLanguageTag("es-MX");
    private static final NumberFormat MONEDA = NumberFormat.getCurrencyInstance(LOCALE_MX);

    private final JTextField txtNombre = new JTextField(16);
    private final JTextField txtPaterno = new JTextField(16);
    private final JTextField txtMaterno = new JTextField(16);
    private final JTextField txtPrecio = new JTextField(12);
    private final JSpinner spnCantidad = new JSpinner(new SpinnerNumberModel(1, 1, 100000, 1));
    private final JLabel lblTotal = new JLabel(MONEDA.format(0));

    private final List<Cliente> clientes;
    private final List<Cliente> clientes;
    private final Consumer<Venta> alGuardar;
    private final JTextField txtNombre = new JTextField(18);
    private final JTextField txtApellidoPaterno = new JTextField(18);
    private final JTextField txtApellidoMaterno = new JTextField(18);
    private final JTextField txtPrecio = new JTextField(18);
    private final JTextField txtKilos = new JTextField(18);
    private final JLabel lblTotal = new JLabel(MONEDA.format(BigDecimal.ZERO));

    public PanelNuevaVenta(List<Cliente> clientes, Consumer<Venta> alGuardar) {
        this.clientes = clientes;
        this.clientes = clientes;
        this.alGuardar = alGuardar;

        setLayout(new GridBagLayout());
        setBorder(BorderFactory.createEmptyBorder(24, 40, 24, 40));
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(10, 12, 10, 12);
        g.anchor = GridBagConstraints.WEST;
        g.fill = GridBagConstraints.HORIZONTAL;

        fila(g, 0, "Nombre:", txtNombre);
        fila(g, 1, "Apellido paterno:", txtApellidoPaterno);
        fila(g, 2, "Apellido materno:", txtApellidoMaterno);
        fila(g, 3, "Precio por tonelada:", txtPrecio);

        JPanel campoKilos = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        campoKilos.add(txtKilos);
        agregarBotonRapido(campoKilos, "200 kg", "200");
        agregarBotonRapido(campoKilos, "300 kg", "300");
        agregarBotonRapido(campoKilos, "500 kg", "500");
        fila(g, 4, "Kilos vendidos:", campoKilos);

        lblTotal.setFont(Estilo.TOTAL);
        fila(g, 5, "Total:", lblTotal);

        JButton btnGuardar = new JButton("Guardar venta");
        btnGuardar.setPreferredSize(new Dimension(260, 60));
        btnGuardar.addActionListener(e -> guardar());
        g.gridx = 1;
        g.gridy = 6;
        g.weightx = 1;
        g.fill = GridBagConstraints.NONE;
        g.anchor = GridBagConstraints.WEST;
        add(btnGuardar, g);

        DocumentListener listener = new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { recalcular(); }
            @Override public void removeUpdate(DocumentEvent e) { recalcular(); }
            @Override public void changedUpdate(DocumentEvent e) { recalcular(); }
        };
        txtPrecio.getDocument().addDocumentListener(listener);
        txtKilos.getDocument().addDocumentListener(listener);
    }

    private void fila(GridBagConstraints g, int y, String texto, JComponent campo) {
        g.gridy = y;
        g.gridwidth = 1;
        g.gridx = 0;
        g.weightx = 0;
        g.fill = GridBagConstraints.HORIZONTAL;
        add(new JLabel(texto), g);
        g.gridx = 1;
        g.weightx = 1;
        add(campo, g);
    }

    private void agregarBotonRapido(JPanel panel, String etiqueta, String kilos) {
        JButton boton = new JButton(etiqueta);
        boton.addActionListener(e -> txtKilos.setText(kilos));
        panel.add(boton);
    }

    private BigDecimal leerDecimal(JTextField campo) {
        try {
            String texto = campo.getText().trim().replace(',', '.');
            return texto.isEmpty() ? null : new BigDecimal(texto);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private void recalcular() {
        BigDecimal precio = leerDecimal(txtPrecio);
        BigDecimal kilos = leerDecimal(txtKilos);
        BigDecimal total = precio != null && kilos != null && precio.signum() > 0 && kilos.signum() > 0
                ? Venta.calcularTotal(precio, kilos)
                : BigDecimal.ZERO;
        lblTotal.setText(MONEDA.format(total));
    }

    private void guardar() {
        String nombre = normalizarNombre(txtNombre.getText());
        String apellidoPaterno = normalizarNombre(txtApellidoPaterno.getText());
        String apellidoMaterno = normalizarNombre(txtApellidoMaterno.getText());
        BigDecimal precio = leerDecimal(txtPrecio);
        BigDecimal kilos = leerDecimal(txtKilos);

        if (nombre.isEmpty()) {
            aviso("Escribe el nombre del cliente.", txtNombre);
            return;
        }
        if (apellidoPaterno.isEmpty()) {
            aviso("Escribe el apellido paterno del cliente.", txtApellidoPaterno);
            return;
        }
        if (precio == null || precio.signum() <= 0) {
            aviso("Escribe un precio por tonelada válido y mayor a 0.", txtPrecio);
            return;
        }
        if (kilos == null || kilos.signum() <= 0) {
            aviso("Escribe una cantidad de kilos válida y mayor a 0.", txtKilos);
            return;
        }

        Cliente cliente = buscarCliente(nombre, apellidoPaterno, apellidoMaterno);
        if (cliente == null) {
            cliente = new Cliente(nombre, apellidoPaterno, apellidoMaterno);
            clientes.add(cliente);
        }
        alGuardar.accept(new Venta(LocalDate.now(), cliente, precio, kilos));
        JOptionPane.showMessageDialog(this, "Venta guardada para " + cliente + ".");
        limpiarCampos();
        txtNombre.requestFocusInWindow();
    }

    private Cliente buscarCliente(String nombre, String paterno, String materno) {
        String nombreNormalizado = clave(nombre);
        String paternoNormalizado = clave(paterno);
        String maternoNormalizado = clave(materno);
        return clientes.stream()
                .filter(c -> clave(c.nombre()).equals(nombreNormalizado)
                        && clave(c.apellidoPaterno()).equals(paternoNormalizado)
                        && clave(c.apellidoMaterno()).equals(maternoNormalizado))
                .findFirst()
                .orElse(null);
    }

    private String normalizarNombre(String texto) {
        String limpio = texto.trim().replaceAll("\\s+", " ").toLowerCase(LOCALE_MX);
        if (limpio.isEmpty()) return "";
        StringBuilder resultado = new StringBuilder();
        for (String palabra : limpio.split(" ")) {
            if (!resultado.isEmpty()) resultado.append(' ');
            resultado.append(palabra.substring(0, 1).toUpperCase(LOCALE_MX))
                    .append(palabra.substring(1));
        }
        return resultado.toString();
    }

    private String clave(String texto) {
        String sinAcentos = Normalizer.normalize(texto, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        return sinAcentos.trim().replaceAll("\\s+", " ").toLowerCase(LOCALE_MX);
    }

    private void limpiarCampos() {
        txtNombre.setText("");
        txtApellidoPaterno.setText("");
        txtApellidoMaterno.setText("");
        txtPrecio.setText("");
        txtKilos.setText("");
        recalcular();
    }

    private void aviso(String mensaje, JTextField campo) {
        JOptionPane.showMessageDialog(this, mensaje, "Falta información", JOptionPane.WARNING_MESSAGE);
        campo.requestFocusInWindow();
    }
}
