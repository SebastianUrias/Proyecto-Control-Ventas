package com.controlventas.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.KeyboardFocusManager;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.Normalizer;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Consumer;
import java.util.regex.Pattern;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.KeyStroke;
import javax.swing.ListSelectionModel;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.AbstractDocument;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;

import com.controlventas.model.Cliente;
import com.controlventas.model.Pago;
import com.controlventas.model.Planta;
import com.controlventas.model.Producto;
import com.controlventas.model.TipoPago;
import com.controlventas.model.Venta;

public class PanelNuevaVenta extends JPanel {
    private static final Locale LOCALE_MX = Locale.forLanguageTag("es-MX");
    private static final NumberFormat MONEDA = NumberFormat.getCurrencyInstance(LOCALE_MX);
    private static final Pattern FORMATO_NOMBRE = Pattern.compile("[\\p{L}\\p{M} '\\u2019-]*");
    private static final Pattern FORMATO_TELEFONO = Pattern.compile("[0-9]{0,10}");
    private static final Pattern FORMATO_NUMERO = Pattern.compile("[0-9]*([.,][0-9]*)?");
    private static final Pattern FORMATO_MONTO = Pattern.compile("[0-9]*([.,][0-9]{0,2})?");

    private final List<Cliente> clientes;
    private final Consumer<Venta> alGuardar;
    private final JPanel contenido = new JPanel(new GridBagLayout());
    private final JTextField txtNombre = new JTextField(18);
    private final JTextField txtApellidoPaterno = new JTextField(18);
    private final JTextField txtApellidoMaterno = new JTextField(18);
    private final JTextField txtTelefono = new JTextField(18);
    private final JButton btnCambiarCliente = new JButton("Cambiar");
    private final DefaultListModel<Cliente> modeloSugerencias = new DefaultListModel<>();
    private final JList<Cliente> listaSugerencias = new JList<>(modeloSugerencias);
    private final JPopupMenu popupSugerencias = new JPopupMenu();
    private final JComboBox<Producto> cmbProducto = new JComboBox<>();
    private final JComboBox<Planta> cmbPlanta = new JComboBox<>();
    private final JLabel lblAyuda = new JLabel(" ");
    private final JTextField txtPrecio = new JTextField(18);
    private final JTextField txtToneladas = new JTextField(18);
    private final JLabel lblTotal = new JLabel(MONEDA.format(BigDecimal.ZERO));
    private final JComboBox<TipoPago> cmbTipoPago = new JComboBox<>(TipoPago.values());
    private final JTextField txtMontoPago = new JTextField(12);
    private final DefaultListModel<Pago> modeloPagos = new DefaultListModel<>();
    private final JList<Pago> listaPagos = new JList<>(modeloPagos);
    private final JLabel lblSaldo = new JLabel("Completa precio y Toneladas para registrar pagos.");
    private final JButton btnAgregarPago = new JButton("Agregar pago");
    private final JButton btnQuitarPago = new JButton("Quitar pago");
    private final JButton btnGuardar = new JButton("Guardar venta");
    private BigDecimal totalActual = BigDecimal.ZERO;
    private boolean totalCalculado;
    private boolean seleccionandoCliente;
    private Cliente clienteSeleccionado;

    public PanelNuevaVenta(List<Cliente> clientes, Consumer<Venta> alGuardar) {
        this.clientes = clientes;
        this.alGuardar = alGuardar;

        aplicarFiltro(txtNombre, FORMATO_NOMBRE);
        aplicarFiltro(txtApellidoPaterno, FORMATO_NOMBRE);
        aplicarFiltro(txtApellidoMaterno, FORMATO_NOMBRE);
        aplicarFiltro(txtTelefono, FORMATO_TELEFONO);
        aplicarFiltro(txtPrecio, FORMATO_NUMERO);
        aplicarFiltro(txtToneladas, FORMATO_NUMERO);
        aplicarFiltro(txtMontoPago, FORMATO_MONTO);
        configurarSugerencias();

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
        add(crearPanelPagos(), BorderLayout.EAST);

        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(10, 12, 10, 12);
        g.anchor = GridBagConstraints.WEST;
        g.fill = GridBagConstraints.HORIZONTAL;

        fila(g, 0, "Teléfono:", txtTelefono);
        fila(g, 1, "Nombre:", txtNombre);
        btnCambiarCliente.setToolTipText("Quitar el cliente seleccionado y elegir otro");
        btnCambiarCliente.setVisible(false);
        btnCambiarCliente.addActionListener(e -> cambiarClienteSeleccionado());
        g.gridx = 2;
        g.gridy = 1;
        g.weightx = 0;
        g.fill = GridBagConstraints.NONE;
        contenido.add(btnCambiarCliente, g);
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
        fila(g, 8, "Toneladas vendidas:", txtToneladas);

        lblTotal.setFont(Estilo.TOTAL);
        fila(g, 9, "Total:", lblTotal);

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
        txtToneladas.getDocument().addDocumentListener(calcular);
        btnAgregarPago.addActionListener(e -> agregarPago());
        btnQuitarPago.addActionListener(e -> quitarPago());
        listaPagos.addListSelectionListener(e -> actualizarEstadoPagos());
        cmbTipoPago.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent evento) {
                SwingUtilities.invokeLater(() -> {
                    if (cmbTipoPago.isEnabled() && cmbTipoPago.isFocusOwner()) {
                        cmbTipoPago.showPopup();
                    }
                });
            }
        });

        // Los datos del cliente y la selección de producto/planta habilitan la captura del monto.
        DocumentListener estado = escuchar(this::actualizarEstado);
        txtNombre.getDocument().addDocumentListener(estado);
        txtApellidoPaterno.getDocument().addDocumentListener(estado);
        txtApellidoMaterno.getDocument().addDocumentListener(estado);
        txtTelefono.getDocument().addDocumentListener(estado);
        cmbProducto.addActionListener(e -> actualizarEstado());
        cmbPlanta.addActionListener(e -> actualizarEstado());

        txtNombre.getDocument().addDocumentListener(escuchar(this::actualizarSugerencias));

        configurarNavegacionPorTab();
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
        g.fill = GridBagConstraints.NONE;
        g.anchor = GridBagConstraints.WEST;
        contenido.add(campo, g);
    }

    private JPanel crearPanelPagos() {
        JPanel panel = new JPanel(new BorderLayout(8, 12));
        panel.setBorder(BorderFactory.createTitledBorder("Pagos"));
        panel.setPreferredSize(new Dimension(360, 420));

        JPanel captura = new JPanel(new GridBagLayout());
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(5, 4, 5, 4);
        g.anchor = GridBagConstraints.WEST;
        g.fill = GridBagConstraints.HORIZONTAL;
        g.gridx = 0;
        g.gridy = 0;
        captura.add(new JLabel("Tipo:"), g);
        g.gridx = 1;
        g.weightx = 1;
        captura.add(cmbTipoPago, g);
        g.gridx = 0;
        g.gridy = 1;
        g.weightx = 0;
        captura.add(new JLabel("Monto:"), g);
        g.gridx = 1;
        g.weightx = 1;
        captura.add(txtMontoPago, g);
        g.gridx = 0;
        g.gridy = 2;
        g.gridwidth = 2;
        g.weightx = 1;
        captura.add(btnAgregarPago, g);
        panel.add(captura, BorderLayout.NORTH);

        listaPagos.setFont(Estilo.NORMAL);
        listaPagos.setCellRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> lista, Object valor, int indice,
                                                          boolean seleccionado, boolean enfocado) {
                super.getListCellRendererComponent(lista, valor, indice, seleccionado, enfocado);
                if (valor instanceof Pago pago) {
                    setText(pago.tipo() + " — " + MONEDA.format(pago.monto()));
                }
                return this;
            }
        });
        JScrollPane pagosScroll = new JScrollPane(listaPagos);
        pagosScroll.setPreferredSize(new Dimension(330, 220));
        panel.add(pagosScroll, BorderLayout.CENTER);

        JPanel resumen = new JPanel(new BorderLayout(8, 8));
        resumen.add(lblSaldo, BorderLayout.CENTER);
        resumen.add(btnQuitarPago, BorderLayout.SOUTH);
        panel.add(resumen, BorderLayout.SOUTH);
        return panel;
    }

    private void configurarNavegacionPorTab() {
        List<JComponent> orden = List.of(
                txtTelefono,
                txtNombre,
                btnCambiarCliente,
                txtApellidoPaterno,
                txtApellidoMaterno,
                cmbProducto,
                cmbPlanta,
                txtPrecio,
                txtToneladas,
                cmbTipoPago,
                txtMontoPago,
                btnAgregarPago,
                btnGuardar);
        for (int i = 0; i < orden.size(); i++) {
            JComponent actual = orden.get(i);
            int indice = i;
            actual.setFocusTraversalKeys(KeyboardFocusManager.FORWARD_TRAVERSAL_KEYS, Set.of());
            actual.setFocusTraversalKeys(KeyboardFocusManager.BACKWARD_TRAVERSAL_KEYS, Set.of());
            actual.getInputMap(JComponent.WHEN_FOCUSED)
                    .put(KeyStroke.getKeyStroke(KeyEvent.VK_TAB, 0), "siguienteCampo");
            actual.getActionMap().put("siguienteCampo", new AbstractAction() {
                @Override
                public void actionPerformed(java.awt.event.ActionEvent evento) {
                    avanzarFoco(orden, indice, 1);
                }
            });
            actual.getInputMap(JComponent.WHEN_FOCUSED)
                    .put(KeyStroke.getKeyStroke(KeyEvent.VK_TAB, InputEvent.SHIFT_DOWN_MASK), "campoAnterior");
            actual.getActionMap().put("campoAnterior", new AbstractAction() {
                @Override
                public void actionPerformed(java.awt.event.ActionEvent evento) {
                    avanzarFoco(orden, indice, -1);
                }
            });
        }
    }

    private void avanzarFoco(List<JComponent> orden, int indiceActual, int direccion) {
        for (int paso = 1; paso <= orden.size(); paso++) {
            int indice = Math.floorMod(indiceActual + paso * direccion, orden.size());
            JComponent destino = orden.get(indice);
            if (destino.isVisible() && destino.isEnabled() && destino.isFocusable()) {
                if (destino == cmbTipoPago && cmbTipoPago.isPopupVisible()) {
                    cmbTipoPago.hidePopup();
                }
                destino.requestFocusInWindow();
                return;
            }
        }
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

    private void configurarSugerencias() {
        popupSugerencias.setFocusable(false);
        listaSugerencias.setFocusable(false);
        txtNombre.addFocusListener(new FocusAdapter() {
            @Override
            public void focusLost(FocusEvent evento) {
                popupSugerencias.setVisible(false);
            }
        });
        listaSugerencias.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        listaSugerencias.setFont(Estilo.NORMAL);
        listaSugerencias.setCellRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> lista, Object valor, int indice,
                                                          boolean seleccionado, boolean enfocado) {
                super.getListCellRendererComponent(lista, valor, indice, seleccionado, enfocado);
                if (valor instanceof Cliente cliente) {
                    setText(cliente + " — " + cliente.telefono());
                }
                return this;
            }
        });

        JScrollPane scroll = new JScrollPane(listaSugerencias);
        scroll.setBorder(null);
        popupSugerencias.add(scroll);
        listaSugerencias.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent evento) {
                if (evento.getClickCount() == 1) {
                    seleccionarClienteSugerido();
                }
            }
        });

        txtNombre.getInputMap().put(KeyStroke.getKeyStroke("DOWN"), "siguienteSugerencia");
        txtNombre.getActionMap().put("siguienteSugerencia", new javax.swing.AbstractAction() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent evento) {
                if (popupSugerencias.isVisible() && !modeloSugerencias.isEmpty()) {
                    int siguiente = Math.min(listaSugerencias.getSelectedIndex() + 1,
                            modeloSugerencias.size() - 1);
                    listaSugerencias.setSelectedIndex(siguiente);
                }
            }
        });
        txtNombre.getInputMap().put(KeyStroke.getKeyStroke("UP"), "anteriorSugerencia");
        txtNombre.getActionMap().put("anteriorSugerencia", new javax.swing.AbstractAction() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent evento) {
                if (popupSugerencias.isVisible() && !modeloSugerencias.isEmpty()) {
                    int anterior = Math.max(listaSugerencias.getSelectedIndex() - 1, 0);
                    listaSugerencias.setSelectedIndex(anterior);
                }
            }
        });
        txtNombre.getInputMap().put(KeyStroke.getKeyStroke("ENTER"), "elegirSugerencia");
        txtNombre.getActionMap().put("elegirSugerencia", new javax.swing.AbstractAction() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent evento) {
                if (popupSugerencias.isVisible()) {
                    seleccionarClienteSugerido();
                }
            }
        });
        txtNombre.getInputMap().put(KeyStroke.getKeyStroke("ESCAPE"), "cerrarSugerencias");
        txtNombre.getActionMap().put("cerrarSugerencias", new javax.swing.AbstractAction() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent evento) {
                popupSugerencias.setVisible(false);
            }
        });
    }

    private void actualizarSugerencias() {
        if (seleccionandoCliente) {
            return;
        }
        String prefijo = clave(txtNombre.getText());
        modeloSugerencias.clear();
        if (prefijo.isEmpty()) {
            popupSugerencias.setVisible(false);
            return;
        }

        clientes.stream()
                .filter(cliente -> clave(cliente.nombre()).startsWith(prefijo))
                .sorted(Comparator.comparing(Cliente::toString, String.CASE_INSENSITIVE_ORDER))
                .forEach(modeloSugerencias::addElement);

        if (modeloSugerencias.isEmpty() || !txtNombre.isShowing()) {
            popupSugerencias.setVisible(false);
            return;
        }
        int altoFila = listaSugerencias.getFontMetrics(listaSugerencias.getFont()).getHeight() + 8;
        int alto = Math.min(modeloSugerencias.size(), 6) * altoFila;
        popupSugerencias.setPreferredSize(new Dimension(Math.max(txtNombre.getWidth(), 320), alto));
        popupSugerencias.show(txtNombre, txtNombre.getWidth(), 0);
    }

    private void seleccionarClienteSugerido() {
        Cliente cliente = listaSugerencias.getSelectedValue();
        if (cliente == null && modeloSugerencias.size() == 1) {
            cliente = modeloSugerencias.getElementAt(0);
        }
        if (cliente == null) {
            return;
        }

        clienteSeleccionado = cliente;
        seleccionandoCliente = true;
        try {
            txtNombre.setText(cliente.nombre());
            txtApellidoPaterno.setText(cliente.apellidoPaterno());
            txtApellidoMaterno.setText(cliente.apellidoMaterno());
            txtTelefono.setText(cliente.telefono());
        } finally {
            seleccionandoCliente = false;
        }
        establecerIdentidadEditable(false);
        popupSugerencias.setVisible(false);
        actualizarEstado();
        cmbProducto.requestFocusInWindow();
    }

    private void cambiarClienteSeleccionado() {
        if (!modeloPagos.isEmpty()) {
            int respuesta = JOptionPane.showConfirmDialog(this,
                    "Al cambiar de cliente se quitarán los pagos capturados. ¿Deseas continuar?",
                    "Cambiar cliente", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (respuesta != JOptionPane.YES_OPTION) {
                return;
            }
        }
        clienteSeleccionado = null;
        establecerIdentidadEditable(true);
        txtNombre.setText("");
        txtApellidoPaterno.setText("");
        txtApellidoMaterno.setText("");
        txtTelefono.setText("");
        modeloPagos.clear();
        txtMontoPago.setText("");
        actualizarEstado();
        actualizarEstadoPagos();
        txtNombre.requestFocusInWindow();
    }

    private void establecerIdentidadEditable(boolean editable) {
        txtNombre.setEditable(editable);
        txtApellidoPaterno.setEditable(editable);
        txtApellidoMaterno.setEditable(editable);
        txtTelefono.setEditable(editable);
        btnCambiarCliente.setVisible(!editable);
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
                && !txtApellidoPaterno.getText().isBlank()
                && txtTelefono.getText().matches("[0-9]{10}")
                && cmbProducto.getSelectedItem() != null
                && cmbPlanta.getSelectedItem() != null;
        txtPrecio.setEnabled(listo);
        txtToneladas.setEnabled(listo);
        lblAyuda.setText(listo ? " "
                : "Completa cliente, teléfono, producto y planta para capturar precio y toneladas.");
        actualizarEstadoPagos();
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
        BigDecimal toneladas = leerDecimal(txtToneladas);
        boolean entradasValidas = precio != null && toneladas != null
                && precio.signum() > 0 && toneladas.signum() > 0;
        totalActual = entradasValidas ? Venta.calcularTotal(precio, toneladas) : BigDecimal.ZERO;
        totalCalculado = totalActual.signum() > 0;
        lblTotal.setText(MONEDA.format(totalActual));
        actualizarEstadoPagos();
    }

    private void actualizarEstadoPagos() {
        BigDecimal pagado = totalPagado();
        BigDecimal saldo = totalActual.subtract(pagado);
        boolean ventaCompleta = datosVentaCompletos() && totalCalculado;
        boolean puedeAgregarPago = ventaCompleta && saldo.signum() > 0;
        cmbTipoPago.setEnabled(ventaCompleta);
        txtMontoPago.setEnabled(ventaCompleta);
        listaPagos.setEnabled(ventaCompleta);
        btnAgregarPago.setEnabled(puedeAgregarPago);
        btnQuitarPago.setEnabled(ventaCompleta && listaPagos.getSelectedIndex() >= 0);

        if (!datosVentaCompletos()) {
            lblSaldo.setText("Completa los datos de la venta para habilitar los pagos.");
        } else if (!totalCalculado) {
            lblSaldo.setText("El total debe ser mayor a $0.00 para registrar pagos.");
        } else if (saldo.signum() < 0) {
            lblSaldo.setText("Pagos exceden el total por " + MONEDA.format(saldo.negate()));
        } else if (saldo.signum() == 0) {
            lblSaldo.setText("Pagado: " + MONEDA.format(totalActual));
        } else {
            lblSaldo.setText("Falta pagar: " + MONEDA.format(saldo));
        }

        btnGuardar.setEnabled(datosVentaCompletos()
                && totalCalculado
                && pagado.compareTo(totalActual) == 0);
    }

    private boolean datosVentaCompletos() {
        BigDecimal precio = leerDecimal(txtPrecio);
        BigDecimal toneladas = leerDecimal(txtToneladas);
        return !txtNombre.getText().isBlank()
                && !txtApellidoPaterno.getText().isBlank()
                && txtTelefono.getText().matches("[0-9]{10}")
                && cmbProducto.getSelectedItem() != null
                && cmbPlanta.getSelectedItem() != null
                && precio != null && precio.signum() > 0
                && toneladas != null && toneladas.signum() > 0;
    }

    private BigDecimal totalPagado() {
        BigDecimal total = BigDecimal.ZERO;
        for (int i = 0; i < modeloPagos.size(); i++) {
            total = total.add(modeloPagos.get(i).monto());
        }
        return total;
    }

    private void agregarPago() {
        if (!totalCalculado) {
            return;
        }
        BigDecimal monto = leerDecimal(txtMontoPago);
        if (monto == null || monto.signum() <= 0) {
            JOptionPane.showMessageDialog(this, "Escribe un monto mayor a cero.",
                    "Monto inválido", JOptionPane.WARNING_MESSAGE);
            txtMontoPago.requestFocusInWindow();
            return;
        }
        monto = monto.setScale(2, RoundingMode.UNNECESSARY);
        BigDecimal saldo = totalActual.subtract(totalPagado());
        if (monto.compareTo(saldo) > 0) {
            JOptionPane.showMessageDialog(this,
                    "El monto supera el saldo pendiente de " + MONEDA.format(saldo) + ".",
                    "Monto excedido", JOptionPane.WARNING_MESSAGE);
            txtMontoPago.requestFocusInWindow();
            return;
        }

        modeloPagos.addElement(new Pago((TipoPago) cmbTipoPago.getSelectedItem(), monto));
        txtMontoPago.setText("");
        actualizarEstadoPagos();
        if (totalPagado().compareTo(totalActual) == 0) {
            SwingUtilities.invokeLater(() -> btnGuardar.requestFocusInWindow());
        } else {
            SwingUtilities.invokeLater(() -> cmbTipoPago.requestFocusInWindow());
        }
    }

    private void quitarPago() {
        int seleccionado = listaPagos.getSelectedIndex();
        if (seleccionado >= 0) {
            modeloPagos.remove(seleccionado);
            actualizarEstadoPagos();
        }
    }

    private void guardar() {
        String nombre = normalizarNombre(txtNombre.getText());
        String apellidoPaterno = normalizarNombre(txtApellidoPaterno.getText());
        String apellidoMaterno = normalizarNombre(txtApellidoMaterno.getText());
        String telefono = txtTelefono.getText().trim().replaceAll("\\s+", " ");
        Producto producto = (Producto) cmbProducto.getSelectedItem();
        Planta planta = (Planta) cmbPlanta.getSelectedItem();
        BigDecimal precio = leerDecimal(txtPrecio);
        BigDecimal toneladas = leerDecimal(txtToneladas);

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
        if (toneladas == null || toneladas.signum() <= 0) {
            aviso("Escribe una cantidad de toneladas válida y mayor a 0.", txtToneladas);
            return;
        }
        BigDecimal montoPagado = totalPagado();
        BigDecimal saldoPendiente = Venta.calcularTotal(precio, toneladas).subtract(montoPagado);
        if (saldoPendiente.signum() != 0) {
            JOptionPane.showMessageDialog(this,
                    saldoPendiente.signum() > 0
                            ? "No se puede guardar: falta pagar " + MONEDA.format(saldoPendiente) + "."
                            : "No se puede guardar: los pagos exceden el total por "
                                    + MONEDA.format(saldoPendiente.negate()) + ".",
                    "Pago incompleto", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String confirmacion = "¿Confirmas guardar la venta de " + clienteParaMostrar(nombre, apellidoPaterno,
                apellidoMaterno) + " por " + MONEDA.format(totalActual) + "?\n\n"
                + resumenPagosCapturados();
        int respuesta = JOptionPane.showConfirmDialog(this, confirmacion,
                "Confirmar venta", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (respuesta != JOptionPane.YES_OPTION) {
            return;
        }

        Cliente cliente = clienteSeleccionado != null
                ? clienteSeleccionado
                : buscarCliente(nombre, apellidoPaterno, apellidoMaterno);
        if (cliente == null) {
            cliente = new Cliente(nombre, apellidoPaterno, apellidoMaterno);
            clientes.add(cliente);
        }
        cliente.setTelefono(telefono);

        alGuardar.accept(new Venta(LocalDate.now(), cliente, producto, planta, precio, toneladas, listaDePagos()));
        JOptionPane.showMessageDialog(this, "Venta guardada para " + cliente + ".");
        limpiarCampos();
        txtNombre.requestFocusInWindow();
    }

    private String clienteParaMostrar(String nombre, String paterno, String materno) {
        return clienteSeleccionado != null
                ? clienteSeleccionado.toString()
                : (nombre + " " + paterno + " " + materno).trim();
    }

    private String resumenPagosCapturados() {
        List<String> resumen = new ArrayList<>(modeloPagos.size());
        for (int i = 0; i < modeloPagos.size(); i++) {
            Pago pago = modeloPagos.get(i);
            resumen.add(pago.tipo() + ": " + MONEDA.format(pago.monto()));
        }
        return "Pagos: " + String.join(", ", resumen);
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
        clienteSeleccionado = null;
        establecerIdentidadEditable(true);
        txtNombre.setText("");
        txtApellidoPaterno.setText("");
        txtApellidoMaterno.setText("");
        txtTelefono.setText("");
        cmbProducto.setSelectedIndex(-1);
        cmbPlanta.setSelectedIndex(-1);
        txtPrecio.setText("");
        txtToneladas.setText("");
        txtMontoPago.setText("");
        modeloPagos.clear();
        recalcular();
        actualizarEstado();
    }

    private List<Pago> listaDePagos() {
        List<Pago> pagos = new ArrayList<>(modeloPagos.size());
        for (int i = 0; i < modeloPagos.size(); i++) {
            pagos.add(modeloPagos.get(i));
        }
        return pagos;
    }

    private void aviso(String mensaje, JTextField campo) {
        JOptionPane.showMessageDialog(this, mensaje, "Falta información", JOptionPane.WARNING_MESSAGE);
        if (campo != null) {
            campo.requestFocusInWindow();
        }
    }
}
