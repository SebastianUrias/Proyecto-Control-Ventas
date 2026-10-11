package com.controlventas.ui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.regex.Pattern;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.text.AbstractDocument;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;

import com.controlventas.model.Cliente;

final class DialogoNuevoCliente extends JDialog {
    private static final Locale LOCALE_MX = Locale.forLanguageTag("es-MX");
    private static final Pattern FORMATO_NOMBRE = Pattern.compile("[\\p{L}\\p{M} '\\u2019-]*");
    private static final Pattern FORMATO_CELULAR = Pattern.compile("[0-9]{0,10}");

    private final List<Cliente> clientes;
    private final Consumer<Cliente> alCrear;
    private final Cliente original;   // null si se está agregando uno nuevo
    private final JTextField txtCelular = new JTextField(18);
    private final JTextField txtNombre = new JTextField(18);
    private final JTextField txtApellidoPaterno = new JTextField(18);
    private final JTextField txtApellidoMaterno = new JTextField(18);
    private Cliente clienteCreado;

    DialogoNuevoCliente(Window propietario, List<Cliente> clientes, Consumer<Cliente> alCrear) {
        this(propietario, clientes, null, alCrear);
    }

    /** Si {@code original} no es null, el diálogo sirve para modificar a ese cliente. */
    DialogoNuevoCliente(Window propietario, List<Cliente> clientes, Cliente original,
                        Consumer<Cliente> alCrear) {
        super(propietario, original == null ? "Agregar cliente" : "Modificar cliente",
                ModalityType.APPLICATION_MODAL);
        this.clientes = clientes;
        this.original = original;
        this.alCrear = alCrear;

        aplicarFiltro(txtCelular, FORMATO_CELULAR);
        aplicarFiltro(txtNombre, FORMATO_NOMBRE);
        aplicarFiltro(txtApellidoPaterno, FORMATO_NOMBRE);
        aplicarFiltro(txtApellidoMaterno, FORMATO_NOMBRE);
        if (original != null) {
            txtCelular.setText(original.telefono());
            txtNombre.setText(original.nombre());
            txtApellidoPaterno.setText(original.apellidoPaterno());
            txtApellidoMaterno.setText(original.apellidoMaterno());
        }

        JPanel campos = new JPanel(new GridBagLayout());
        campos.setBorder(BorderFactory.createEmptyBorder(12, 12, 4, 12));
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(6, 6, 6, 6);
        g.anchor = GridBagConstraints.WEST;
        g.fill = GridBagConstraints.HORIZONTAL;
        g.gridx = 0;
        g.gridy = 0;
        campos.add(new JLabel("Telefono: "), g);
        g.gridx = 1;
        g.weightx = 1;
        txtCelular.setToolTipText("Puedes dejarlo vacío y agregarlo después.");
        campos.add(txtCelular, g);
        agregarCampo(campos, g, 1, "Nombre:", txtNombre);
        agregarCampo(campos, g, 2, "Apellido paterno:", txtApellidoPaterno);
        agregarCampo(campos, g, 3, "Apellido materno:", txtApellidoMaterno);

        JButton cancelar = new JButton("Cancelar");
        cancelar.addActionListener(e -> dispose());
        JButton guardar = new JButton("Guardar cliente");
        guardar.addActionListener(e -> guardarCliente());
        JPanel acciones = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        acciones.add(cancelar);
        acciones.add(guardar);

        setLayout(new BorderLayout());
        add(campos, BorderLayout.CENTER);
        add(acciones, BorderLayout.SOUTH);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowOpened(WindowEvent evento) {
                SwingUtilities.invokeLater(() -> txtCelular.requestFocusInWindow());
            }
        });
        getRootPane().setDefaultButton(guardar);
        getRootPane().getInputMap(JPanel.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke("ESCAPE"), "cancelar");
        getRootPane().getActionMap().put("cancelar", new AbstractAction() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent evento) {
                dispose();
            }
        });
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setResizable(false);
        pack();
        setLocationRelativeTo(propietario);
    }

    Cliente clienteCreado() {
        return clienteCreado;
    }

    private static void agregarCampo(JPanel panel, GridBagConstraints g, int fila,
                                     String etiqueta, JTextField campo) {
        g.gridx = 0;
        g.gridy = fila;
        g.weightx = 0;
        panel.add(new JLabel(etiqueta), g);
        g.gridx = 1;
        g.weightx = 1;
        panel.add(campo, g);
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

    private void guardarCliente() {
        String celular = txtCelular.getText().trim();
        String nombre = normalizarNombre(txtNombre.getText());
        String paterno = normalizarNombre(txtApellidoPaterno.getText());
        String materno = normalizarNombre(txtApellidoMaterno.getText());
        if (!celular.isEmpty() && !celular.matches("[0-9]{10}")) {
            JOptionPane.showMessageDialog(this, "Si agregas el celular, debe tener exactamente 10 dígitos.",
                    "Celular inválido", JOptionPane.WARNING_MESSAGE);
            txtCelular.requestFocusInWindow();
            return;
        }
        if (nombre.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Escribe el nombre del cliente.",
                    "Falta información", JOptionPane.WARNING_MESSAGE);
            txtNombre.requestFocusInWindow();
            return;
        }
        if (paterno.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Escribe el apellido paterno del cliente.",
                    "Falta información", JOptionPane.WARNING_MESSAGE);
            txtApellidoPaterno.requestFocusInWindow();
            return;
        }

        String nombreCompleto = (nombre + " " + paterno + " " + materno).trim();
        if (clientes.stream().anyMatch(cliente -> cliente != original
                && clave(cliente.toString()).equals(clave(nombreCompleto)))) {
            JOptionPane.showMessageDialog(this,
                    "Ya existe un cliente con ese nombre. Selecciónalo desde las sugerencias.",
                    "Cliente existente", JOptionPane.WARNING_MESSAGE);
            txtNombre.requestFocusInWindow();
            return;
        }

        Cliente nuevo = new Cliente(nombre, paterno, materno, celular);
        try {
            alCrear.accept(nuevo);
        } catch (RuntimeException e) {
            JOptionPane.showMessageDialog(this,
                    "No se pudo guardar el cliente.\n" + e.getMessage(),
                    "Error al guardar", JOptionPane.ERROR_MESSAGE);
            return;
        }
        clienteCreado = nuevo;
        dispose();
    }

    private static String normalizarNombre(String texto) {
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

    private static String clave(String texto) {
        String sinAcentos = Normalizer.normalize(texto, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        return sinAcentos.trim().replaceAll("\\s+", " ").toLowerCase(LOCALE_MX);
    }
}
