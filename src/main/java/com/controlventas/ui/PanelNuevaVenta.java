package com.controlventas.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.math.BigDecimal;
import java.text.Normalizer;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.regex.Pattern;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.AbstractDocument;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;

import com.controlventas.model.Cliente;
import com.controlventas.model.Planta;
import com.controlventas.model.Producto;
import com.controlventas.model.Venta;

public class PanelNuevaVenta extends JPanel {
    private static final Locale LOCALE_MX = Locale.forLanguageTag("es-MX");
    private static final NumberFormat MONEDA = NumberFormat.getCurrencyInstance(LOCALE_MX);
    private static final Pattern FORMATO_NOMBRE = Pattern.compile("[\\p{L}\\p{M} '\\u2019-]*");
    private static final Pattern FORMATO_TELEFONO = Pattern.compile("[0-9]{0,10}");
    private static final Pattern FORMATO_NUMERO = Pattern.compile("[0-9]*([.,][0-9]*)?");

    private final List<Cliente> clientes;
    private final Consumer<Venta> alGuardar;
    private final JPanel contenido = new JPanel(new GridBagLayout());
    private final JTextField txtNombre = new JTextField(18);
    private final JTextField txtApellidoPaterno = new JTextField(18);
    private final JTextField txtApellidoMaterno = new JTextField(18);
    private final JTextField txtTelefono = new JTextField(18);
    private final JComboBox<Producto> cmbProducto = new JComboBox<>();
    private final JComboBox<Planta> cmbPlanta = new JComboBox<>();
    private final JLabel lblAyuda = new JLabel(" ");
    private final JTextField txtPrecio = new JTextField(18);
    private final JTextField txtKilos = new JTextField(18);
    private final JLabel lblTotal = new JLabel(MONEDA.format(BigDecimal.ZERO));

    public PanelNuevaVenta(List<Cliente> clientes, Consumer<Venta> alGuardar) {
        this.clientes = clientes;
        this.alGuardar = alGuardar;

        aplicarFiltro(txtNombre, FORMATO_NOMBRE);
        aplicarFiltro(txtApellidoPaterno, FORMATO_NOMBRE);
        aplicarFiltro(txtApellidoMaterno, FORMATO_NOMBRE);
        aplicarFiltro(txtTelefono, FORMATO_TELEFONO);
        aplicarFiltro(txtPrecio, FORMATO_NUMERO);
        aplicarFiltro(txtKilos, FORMATO_NUMERO);

        for (Producto producto : Producto.values()) {
            cmbProducto.addItem(producto);
        }
        for (Planta planta : Planta.values()) {
            cmbPlanta.addItem(planta);
        }
        cmbProducto.setSelectedIndex(-1);
        cmbPlanta.setSelectedIndex(-1);
        conTextoGuia(cmbProducto, "Elige un producto");
        conTextoGuia(cmbPlanta, "Elige una planta");
        cmbProducto.setPreferredSize(cmbPlanta.getPreferredSize());

        lblAyuda.setFont(Estilo.NORMAL.deriveFont(Font.ITALIC, 16f));
        lblAyuda.setForeground(new Color(140, 80, 0));

        setLayout(new BorderLayout());
        contenido.setBorder(BorderFactory.createEmptyBorder(24, 40, 24, 40));
        JScrollPane scroll = new JScrollPane(contenido);
        scroll.setBorder(null);
        scroll.getVerticalScrollBar().setUnitIncrement(24);
        add(scroll, BorderLayout.CENTER);

        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(10, 12, 10, 12);
        g.anchor = GridBagConstraints.WEST;
        g.fill = GridBagConstraints.HORIZONTAL;

        fila(g, 0, "Teléfono:", txtTelefono);
        fila(g, 1, "Nombre:", txtNombre);
        fila(g, 2, "Apellido paterno:", txtApellidoPaterno);
        fila(g, 3, "Apellido materno:", txtApellidoMaterno);
        fila(g, 4, "Producto:", cmbProducto);
        fila(g, 5, "Planta:", cmbPlanta);

        GridBagConstraints ayuda = new GridBagConstraints();
        ayuda.gridx = 0;
        ayuda.gridy = 6;
        ayuda.gridwidth = 2;
        ayuda.anchor = GridBagConstraints.WEST;
        ayuda.insets = new Insets(0, 12, 10, 12);
        contenido.add(lblAyuda, ayuda);

        fila(g, 7, "Precio por tonelada:", txtPrecio);
        fila(g, 8, "Kilos vendidos:", txtKilos);

        lblTotal.setFont(Estilo.TOTAL);
        fila(g, 9, "Total:", lblTotal);

        JButton btnGuardar = new JButton("Guardar venta");
        btnGuardar.setPreferredSize(new Dimension(260, 60));
        btnGuardar.addActionListener(e -> guardar());
        g.gridx = 1;
        g.gridy = 10;
        g.weightx = 1;
        g.fill = GridBagConstraints.NONE;
        g.anchor = GridBagConstraints.WEST;
        contenido.add(btnGuardar, g);

        DocumentListener calcular = escuchar(this::recalcular);
        txtPrecio.getDocument().addDocumentListener(calcular);
        txtKilos.getDocument().addDocumentListener(calcular);

        // precio y kilos se habilitan solo con nombre, teléfono, producto y planta
        DocumentListener estado = escuchar(this::actualizarEstado);
        txtNombre.getDocument().addDocumentListener(estado);
        txtTelefono.getDocument().addDocumentListener(estado);
        cmbProducto.addActionListener(e -> actualizarEstado());
        cmbPlanta.addActionListener(e -> actualizarEstado());

        // si el cliente ya existe, se rellena su teléfono
        DocumentListener autocompletar = escuchar(this::autocompletarTelefono);
        txtNombre.getDocument().addDocumentListener(autocompletar);
        txtApellidoPaterno.getDocument().addDocumentListener(autocompletar);
        txtApellidoMaterno.getDocument().addDocumentListener(autocompletar);

        actualizarEstado();
    }

    private void fila(GridBagConstraints g, int y, String texto, JComponent campo) {
        g.gridy = y;
        g.gridwidth = 1;
        g.gridx = 0;
        g.weightx = 0;
        g.fill = GridBagConstraints.HORIZONTAL;
        contenido.add(new JLabel(texto), g);

        g.gridx = 1;
        g.weightx = 1;
        g.fill = GridBagConstraints.HORIZONTAL;
        g.anchor = GridBagConstraints.WEST;
        contenido.add(campo, g);
    }

    private static void aplicarFiltro(JTextField campo, Pattern formato) {
        ((AbstractDocument) campo.getDocument()).setDocumentFilter(new DocumentFilter() {
            @Override
            public void insertString(FilterBypass bypass, int offset, String texto, AttributeSet attrs)
                    throws BadLocationException {
                replace(bypass, offset, 0, texto, attrs);
            }

            @Override
            public void replace(FilterBypass bypass, int offset, int longitud, String texto, AttributeSet attrs)
                    throws BadLocationException {
                String actual = bypass.getDocument().getText(0, bypass.getDocument().getLength());
                String insercion = texto == null ? "" : texto;
                String nuevo = actual.substring(0, offset) + insercion
                        + actual.substring(offset + longitud);
                if (formato.matcher(nuevo).matches()) {
                    bypass.replace(offset, longitud, insercion, attrs);
                }
            }
        });
    }

    private static DocumentListener escuchar(Runnable accion) {
        return new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                accion.run();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                accion.run();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                accion.run();
            }
        };
    }

    // muestra un texto guía mientras no se haya elegido nada
    private static <T> void conTextoGuia(JComboBox<T> combo, String texto) {
        combo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> lista, Object valor, int indice,
                                                          boolean seleccionado, boolean enfocado) {
                super.getListCellRendererComponent(lista, valor, indice, seleccionado, enfocado);
                if (valor == null) {
                    setText(texto);
                }
                return this;
            }
        });
    }

    private void actualizarEstado() {
        boolean listo = !txtNombre.getText().isBlank()
                && !txtTelefono.getText().isBlank()
                && cmbProducto.getSelectedItem() != null
                && cmbPlanta.getSelectedItem() != null;
        txtPrecio.setEnabled(listo);
        txtKilos.setEnabled(listo);
        lblAyuda.setText(listo ? " "
                : "Para capturar precio y kilos, primero pon nombre y teléfono, y elige producto y planta.");
    }

    private void autocompletarTelefono() {
        String nombre = normalizarNombre(txtNombre.getText());
        String paterno = normalizarNombre(txtApellidoPaterno.getText());
        String materno = normalizarNombre(txtApellidoMaterno.getText());
        if (nombre.isEmpty() || paterno.isEmpty()) {
            return;
        }
        Cliente cliente = buscarCliente(nombre, paterno, materno);
        if (cliente != null && txtTelefono.getText().isBlank()) {
            txtTelefono.setText(cliente.telefono());
        }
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
        String telefono = txtTelefono.getText().trim().replaceAll("\\s+", " ");
        Producto producto = (Producto) cmbProducto.getSelectedItem();
        Planta planta = (Planta) cmbPlanta.getSelectedItem();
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
        if (!telefono.matches("[0-9]{10}")) {
            aviso("Escribe un teléfono de exactamente 10 dígitos.", txtTelefono);
            return;
        }
        if (producto == null) {
            aviso("Elige el producto.", null);
            cmbProducto.requestFocusInWindow();
            return;
        }
        if (planta == null) {
            aviso("Elige la planta.", null);
            cmbPlanta.requestFocusInWindow();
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
        cliente.setTelefono(telefono);

        alGuardar.accept(new Venta(LocalDate.now(), cliente, producto, planta, precio, kilos));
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
        if (limpio.isEmpty()) {
            return "";
        }

        StringBuilder resultado = new StringBuilder();
        for (String palabra : limpio.split(" ")) {
            if (!resultado.isEmpty()) {
                resultado.append(' ');
            }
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
        txtTelefono.setText("");
        cmbProducto.setSelectedIndex(-1);
        cmbPlanta.setSelectedIndex(-1);
        txtPrecio.setText("");
        txtKilos.setText("");
        recalcular();
        actualizarEstado();
    }

    private void aviso(String mensaje, JTextField campo) {
        JOptionPane.showMessageDialog(this, mensaje, "Falta información", JOptionPane.WARNING_MESSAGE);
        if (campo != null) {
            campo.requestFocusInWindow();
        }
    }
}
