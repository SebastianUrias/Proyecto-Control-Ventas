package com.controlventas.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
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
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.Supplier;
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
import com.controlventas.model.UnidadCantidad;
import com.controlventas.model.Venta;

public class PanelNuevaVenta extends JPanel {
    private static final Locale LOCALE_MX = Locale.forLanguageTag("es-MX");
    private static final NumberFormat MONEDA = NumberFormat.getCurrencyInstance(LOCALE_MX);
    private static final Pattern FORMATO_NOMBRE = Pattern.compile("[\\p{L}\\p{M} '\\u2019-]*");
    private static final Pattern FORMATO_NUMERO = Pattern.compile("[0-9]*([.,][0-9]*)?");
    private static final Pattern FORMATO_RECIBO = Pattern.compile("[0-9]*");
    private static final DateTimeFormatter FECHA_SALIDA = DateTimeFormatter.ofPattern("dd-MM-yyyy");
    private static final DateTimeFormatter FECHA_ENTRADA =
            DateTimeFormatter.ofPattern("d-M-uuuu").withResolverStyle(ResolverStyle.STRICT);

    private final List<Cliente> clientes;
    private final Consumer<Venta> alGuardar;
    private final Predicate<String> numeroReciboExiste;
    private final JPanel contenido = new JPanel(new GridBagLayout());
    private final JPanel accionesCliente = new JPanel(new GridLayout(2, 1, 0, 6));
    private final JTextField txtNumeroRecibo = new JTextField(18);
    private final JTextField txtFecha = new JTextField(10);
    private final JTextField txtCliente = new JTextField(24);
    private final JButton btnLimpiar = new JButton("Limpiar");
    private final JButton btnCambiarCliente = new JButton("Cambiar");
    private final DefaultListModel<Object> modeloSugerencias = new DefaultListModel<>();
    private final JList<Object> listaSugerencias = new JList<>(modeloSugerencias);
    private final JPopupMenu popupSugerencias = new JPopupMenu();
    private final Supplier<Cliente> alAgregarCliente;
    private final JComboBox<Producto> cmbProducto = new JComboBox<>();
    private final JComboBox<Planta> cmbPlanta = new JComboBox<>();
    private final JLabel lblAyuda = new JLabel(" ");
    private final JTextField txtPrecio = new JTextField(18);
    private final JTextField txtCantidad = new JTextField(18);
    private final JComboBox<UnidadCantidad> cmbUnidadCantidad = new JComboBox<>(UnidadCantidad.values());
    private final JLabel lblTotal = new JLabel(MONEDA.format(BigDecimal.ZERO));
    private final JComboBox<TipoPago> cmbTipoPago = new JComboBox<>(TipoPago.values());
    private final JTextField txtMontoPago = new JTextField(12);
    private final DefaultListModel<Pago> modeloPagos = new DefaultListModel<>();
    private final JList<Pago> listaPagos = new JList<>(modeloPagos);
    private final JLabel lblSaldo = new JLabel("Completa cantidad y precio unitario para registrar pagos.");
    private final JButton btnAnadirFormaDePago = new JButton("Añadir pago");
    private final JButton btnQuitarPago = new JButton("Quitar pago");
    private final JButton btnGuardar = new JButton("Guardar venta");
    private BigDecimal totalActual = BigDecimal.ZERO;
    private boolean totalCalculado;
    private boolean seleccionandoCliente;
    private Cliente clienteSeleccionado;
    private BigDecimal montoSugerido;

    public PanelNuevaVenta(List<Cliente> clientes, Consumer<Venta> alGuardar) {
        this(clientes, alGuardar, () -> null, numero -> false);
    }

    public PanelNuevaVenta(List<Cliente> clientes, Consumer<Venta> alGuardar,
                           Supplier<Cliente> alAgregarCliente) {
        this(clientes, alGuardar, alAgregarCliente, numero -> false);
    }

    public PanelNuevaVenta(List<Cliente> clientes, Consumer<Venta> alGuardar,
                           Supplier<Cliente> alAgregarCliente,
                           Predicate<String> numeroReciboExiste) {
        this.clientes = clientes;
        this.alGuardar = alGuardar;
        this.alAgregarCliente = alAgregarCliente;
        this.numeroReciboExiste = numeroReciboExiste;

        aplicarFiltro(txtCliente, FORMATO_NOMBRE);
        aplicarFiltro(txtNumeroRecibo, FORMATO_RECIBO);
        ((AbstractDocument) txtFecha.getDocument()).setDocumentFilter(new FechaInputFilter(txtFecha));
        txtFecha.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent evento) {
                txtFecha.setText(FechaInputFilter.prepararEdicion(txtFecha.getText()));
                SwingUtilities.invokeLater(txtFecha::selectAll);
            }

            @Override
            public void focusLost(FocusEvent evento) {
                txtFecha.setText(FechaInputFilter.completarFecha(txtFecha.getText()));
                actualizarEstado();
            }
        });
        txtFecha.setText(fechaDeHoy());
        aplicarFiltroAgrupado(txtPrecio, Integer.MAX_VALUE);
        aplicarFiltro(txtCantidad, FORMATO_NUMERO);
        aplicarFiltroAgrupado(txtMontoPago, 2);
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

        fila(g, 0, "Número de recibo:", txtNumeroRecibo);
        fila(g, 1, "Fecha (día-mes-año):", txtFecha);
        fila(g, 2, "Cliente:", txtCliente);
        accionesCliente.setOpaque(false);
        btnLimpiar.addActionListener(e -> limpiarCampos());
        accionesCliente.add(btnLimpiar);
        btnCambiarCliente.setToolTipText("Quitar el cliente seleccionado y elegir otro");
        btnCambiarCliente.setVisible(false);
        btnCambiarCliente.addActionListener(e -> cambiarClienteSeleccionado());
        accionesCliente.add(btnCambiarCliente);
        g.gridx = 2;
        g.gridy = 2;
        g.weightx = 0;
        g.fill = GridBagConstraints.NONE;
        contenido.add(accionesCliente, g);
        fila(g, 3, "Planta:", cmbPlanta);
        fila(g, 4, "Producto:", cmbProducto);

        GridBagConstraints ayuda = new GridBagConstraints();
        ayuda.gridx = 0;
        ayuda.gridy = 5;
        ayuda.gridwidth = 2;
        ayuda.anchor = GridBagConstraints.WEST;
        ayuda.insets = new Insets(0, 12, 10, 12);
        contenido.add(lblAyuda, ayuda);

        JPanel etiquetaCantidad = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        etiquetaCantidad.add(new JLabel("Cantidad:"));
        etiquetaCantidad.add(cmbUnidadCantidad);
        fila(g, 6, etiquetaCantidad, txtCantidad);
        fila(g, 7, "Precio unitario:", txtPrecio);

        lblTotal.setFont(Estilo.TOTAL);
        fila(g, 8, "Total:", lblTotal);

        btnGuardar.setPreferredSize(new Dimension(260, 60));
        btnGuardar.addActionListener(e -> guardar());
        g.gridx = 1;
        g.gridy = 9;
        g.weightx = 1;
        g.fill = GridBagConstraints.NONE;
        g.anchor = GridBagConstraints.WEST;
        contenido.add(btnGuardar, g);

        DocumentListener calcular = escuchar(this::recalcular);
        txtPrecio.getDocument().addDocumentListener(calcular);
        txtCantidad.getDocument().addDocumentListener(calcular);
        cmbUnidadCantidad.addActionListener(e -> recalcular());
        btnAnadirFormaDePago.addActionListener(e -> agregarPago());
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

        // La selección del cliente, planta y producto habilita la captura de cantidad y precio.
        DocumentListener estado = escuchar(this::actualizarEstado);
        txtCliente.getDocument().addDocumentListener(estado);
        cmbProducto.addActionListener(e -> actualizarEstado());
        cmbPlanta.addActionListener(e -> actualizarEstado());

        txtCliente.getDocument().addDocumentListener(escuchar(this::actualizarSugerencias));
        txtFecha.getDocument().addDocumentListener(escuchar(this::actualizarEstadoPagos));

        configurarNavegacionPorTab();
        actualizarEstado();
    }

    private void fila(GridBagConstraints g, int y, String texto, JComponent campo) {
        fila(g, y, new JLabel(texto), campo);
    }

    private void fila(GridBagConstraints g, int y, JComponent etiqueta, JComponent campo) {
        g.gridy = y;
        g.gridwidth = 1;
        g.gridx = 0;
        g.weightx = 0;
        g.fill = GridBagConstraints.HORIZONTAL;
        contenido.add(etiqueta, g);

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
        captura.add(btnAnadirFormaDePago, g);
        g.gridy = 3;
        captura.add(lblSaldo, g);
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
        resumen.add(btnQuitarPago, BorderLayout.SOUTH);
        panel.add(resumen, BorderLayout.SOUTH);
        return panel;
    }

    private void configurarNavegacionPorTab() {
        List<JComponent> orden = List.of(
                txtNumeroRecibo,
                txtFecha,
                txtCliente,
                btnCambiarCliente,
                cmbPlanta,
                cmbProducto,
                cmbUnidadCantidad,
                txtCantidad,
                txtPrecio,
                cmbTipoPago,
                txtMontoPago,
                btnAnadirFormaDePago,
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

    private static void aplicarFiltroAgrupado(JTextField campo, int maxDecimales) {
        ((AbstractDocument) campo.getDocument()).setDocumentFilter(new DocumentFilter() {
            @Override
            public void insertString(FilterBypass bypass, int offset, String texto, AttributeSet attrs)
                    throws BadLocationException {
                replace(bypass, offset, 0, texto, attrs);
            }

            @Override
            public void replace(FilterBypass bypass, int offset, int longitud, String texto,
                                AttributeSet attrs) throws BadLocationException {
                String actual = bypass.getDocument().getText(0, bypass.getDocument().getLength());
                String insercion = texto == null ? "" : texto;
                String nuevo = actual.substring(0, offset) + insercion
                        + actual.substring(offset + longitud);
                String normalizado = normalizarNumeroAgrupado(nuevo, maxDecimales);
                if (normalizado == null) {
                    return;
                }
                int cursorBruto = offset + insercion.length();
                String prefijo = nuevo.substring(0, Math.min(cursorBruto, nuevo.length()));
                int cursor = posicionCursorAgrupado(normalizado, prefijo);
                bypass.replace(0, bypass.getDocument().getLength(), normalizado, attrs);
                SwingUtilities.invokeLater(
                        () -> campo.setCaretPosition(Math.min(cursor, normalizado.length())));
            }
        });
    }

    static String normalizarNumeroAgrupado(String texto, int maxDecimales) {
        StringBuilder entero = new StringBuilder();
        StringBuilder decimales = new StringBuilder();
        boolean puntoDecimal = false;
        for (int i = 0; i < texto.length(); i++) {
            char caracter = texto.charAt(i);
            if (caracter >= '0' && caracter <= '9') {
                if (puntoDecimal) {
                    if (decimales.length() >= maxDecimales) {
                        return null;
                    }
                    decimales.append(caracter);
                } else {
                    entero.append(caracter);
                }
            } else if (caracter == ',') {
                if (puntoDecimal) {
                    return null;
                }
            } else if (caracter == '.' && !puntoDecimal && maxDecimales > 0) {
                puntoDecimal = true;
            } else {
                return null;
            }
        }
        if (entero.length() == 0 && (puntoDecimal || decimales.length() > 0)) {
            entero.append('0');
        }
        StringBuilder resultado = new StringBuilder(entero.length() + decimales.length() + 4);
        for (int i = 0; i < entero.length(); i++) {
            if (i > 0 && (entero.length() - i) % 3 == 0) {
                resultado.append(',');
            }
            resultado.append(entero.charAt(i));
        }
        if (puntoDecimal) {
            resultado.append('.').append(decimales);
        }
        return resultado.toString();
    }

    private static int posicionCursorAgrupado(String textoFormateado, String prefijo) {
        int digitosObjetivo = (int) prefijo.chars().filter(Character::isDigit).count();
        int posicionDecimal = prefijo.indexOf('.');
        int decimalesAntesDelCursor = posicionDecimal < 0 ? -1
                : (int) prefijo.substring(posicionDecimal + 1).chars()
                        .filter(Character::isDigit).count();
        if (decimalesAntesDelCursor == 0) {
            return textoFormateado.indexOf('.') + 1;
        }
        int digitos = 0;
        for (int i = 0; i < textoFormateado.length(); i++) {
            if (Character.isDigit(textoFormateado.charAt(i)) && ++digitos == digitosObjetivo) {
                return i + 1;
            }
        }
        return textoFormateado.length();
    }

    private void configurarSugerencias() {
        popupSugerencias.setFocusable(false);
        listaSugerencias.setFocusable(false);
        txtCliente.addFocusListener(new FocusAdapter() {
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
                    setText(cliente.toString());
                } else if (valor == OpcionSugerencia.AGREGAR_CLIENTE) {
                    setText("＋ Agregar nuevo cliente...");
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

        txtCliente.getInputMap().put(KeyStroke.getKeyStroke("DOWN"), "siguienteSugerencia");
        txtCliente.getActionMap().put("siguienteSugerencia", new javax.swing.AbstractAction() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent evento) {
                if (popupSugerencias.isVisible() && !modeloSugerencias.isEmpty()) {
                    int siguiente = Math.min(listaSugerencias.getSelectedIndex() + 1,
                            modeloSugerencias.size() - 1);
                    listaSugerencias.setSelectedIndex(siguiente);
                }
            }
        });
        txtCliente.getInputMap().put(KeyStroke.getKeyStroke("UP"), "anteriorSugerencia");
        txtCliente.getActionMap().put("anteriorSugerencia", new javax.swing.AbstractAction() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent evento) {
                if (popupSugerencias.isVisible() && !modeloSugerencias.isEmpty()) {
                    int anterior = Math.max(listaSugerencias.getSelectedIndex() - 1, 0);
                    listaSugerencias.setSelectedIndex(anterior);
                }
            }
        });
        txtCliente.getInputMap().put(KeyStroke.getKeyStroke("ENTER"), "elegirSugerencia");
        txtCliente.getActionMap().put("elegirSugerencia", new javax.swing.AbstractAction() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent evento) {
                if (popupSugerencias.isVisible()) {
                    seleccionarClienteSugerido();
                }
            }
        });
        txtCliente.getInputMap().put(KeyStroke.getKeyStroke("ESCAPE"), "cerrarSugerencias");
        txtCliente.getActionMap().put("cerrarSugerencias", new javax.swing.AbstractAction() {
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
        String prefijo = clave(txtCliente.getText());
        modeloSugerencias.clear();
        if (prefijo.isEmpty()) {
            popupSugerencias.setVisible(false);
            return;
        }

        clientes.stream()
                .filter(cliente -> clave(cliente.toString()).startsWith(prefijo))
                .sorted(Comparator.comparing(Cliente::toString, String.CASE_INSENSITIVE_ORDER))
                .forEach(modeloSugerencias::addElement);

        modeloSugerencias.addElement(OpcionSugerencia.AGREGAR_CLIENTE);
        if (!txtCliente.isShowing()) {
            popupSugerencias.setVisible(false);
            return;
        }
        int altoFila = listaSugerencias.getFontMetrics(listaSugerencias.getFont()).getHeight() + 8;
        int alto = Math.min(modeloSugerencias.size(), 6) * altoFila;
        popupSugerencias.setPreferredSize(new Dimension(Math.max(txtCliente.getWidth(), 320), alto));
        popupSugerencias.show(txtCliente, txtCliente.getWidth(), 0);
    }

    private void seleccionarClienteSugerido() {
        Object sugerencia = listaSugerencias.getSelectedValue();
        if (sugerencia == null && modeloSugerencias.size() == 1) {
            sugerencia = modeloSugerencias.getElementAt(0);
        }
        if (sugerencia == OpcionSugerencia.AGREGAR_CLIENTE) {
            popupSugerencias.setVisible(false);
            Cliente nuevo = alAgregarCliente.get();
            if (nuevo != null) {
                seleccionarCliente(nuevo);
            } else {
                txtCliente.requestFocusInWindow();
            }
            return;
        }
        if (!(sugerencia instanceof Cliente cliente)) {
            return;
        }
        seleccionarCliente(cliente);
    }

    private enum OpcionSugerencia {
        AGREGAR_CLIENTE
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
        txtCliente.setText("");
        modeloPagos.clear();
        montoSugerido = null;
        txtMontoPago.setText("");
        actualizarEstado();
        actualizarEstadoPagos();
        txtCliente.requestFocusInWindow();
    }

    private void establecerIdentidadEditable(boolean editable) {
        txtCliente.setEditable(editable);
        btnCambiarCliente.setVisible(!editable);
        accionesCliente.revalidate();
        accionesCliente.repaint();
    }

    private void seleccionarCliente(Cliente cliente) {
        clienteSeleccionado = cliente;
        seleccionandoCliente = true;
        try {
            txtCliente.setText(cliente.toString());
        } finally {
            seleccionandoCliente = false;
        }
        establecerIdentidadEditable(false);
        popupSugerencias.setVisible(false);
        actualizarEstado();
        cmbPlanta.requestFocusInWindow();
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
        boolean listo = clienteSeleccionado != null
                && cmbProducto.getSelectedItem() != null
                && cmbPlanta.getSelectedItem() != null;
        txtPrecio.setEnabled(listo);
        txtCantidad.setEnabled(listo);
        cmbUnidadCantidad.setEnabled(listo);
        lblAyuda.setText(listo ? " "
                : "Elige un cliente existente, una planta y un producto para capturar la cantidad y el precio.");
        actualizarEstadoPagos();
    }

    private BigDecimal leerDecimal(JTextField campo) {
        try {
            String texto = campo.getText().trim().replace(",", "");
            return texto.isEmpty() ? null : new BigDecimal(texto);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private void recalcular() {
        BigDecimal precio = leerDecimal(txtPrecio);
        BigDecimal cantidad = leerDecimal(txtCantidad);
        UnidadCantidad unidad = (UnidadCantidad) cmbUnidadCantidad.getSelectedItem();
        boolean entradasValidas = precio != null && cantidad != null && unidad != null
                && precio.signum() > 0 && cantidad.signum() > 0;
        totalActual = entradasValidas
                ? Venta.calcularTotal(precio, cantidad, unidad)
                : BigDecimal.ZERO;
        totalCalculado = totalActual.signum() > 0;
        lblTotal.setText(MONEDA.format(totalActual));
        actualizarEstadoPagos();
    }

    private void actualizarEstadoPagos() {
        BigDecimal pagado = totalPagado();
        BigDecimal saldo = totalActual.subtract(pagado);
        boolean ventaCompleta = datosVentaCompletos() && totalCalculado;
        boolean puedeAgregarPago = ventaCompleta && saldo.signum() > 0;
        actualizarMontoSugerido(saldo, ventaCompleta);
        cmbTipoPago.setEnabled(ventaCompleta);
        txtMontoPago.setEnabled(ventaCompleta);
        listaPagos.setEnabled(ventaCompleta);
        btnAnadirFormaDePago.setEnabled(puedeAgregarPago);
        btnQuitarPago.setEnabled(ventaCompleta && listaPagos.getSelectedIndex() >= 0);

        if (!fechaValida()) {
            lblSaldo.setText("Revisa la fecha: debe ser día-mes-año y no posterior a hoy.");
        } else if (!datosVentaCompletos()) {
            lblSaldo.setText("Completa los datos de la venta para habilitar los pagos.");
        } else if (!totalCalculado) {
            lblSaldo.setText("El total debe ser mayor a $0.00 para registrar pagos.");
        } else if (saldo.signum() < 0) {
            lblSaldo.setText("Pagos exceden el total por " + MONEDA.format(saldo.negate()));
        } else {
            lblSaldo.setText("Saldo restante: " + MONEDA.format(saldo));
        }

        btnGuardar.setEnabled(datosVentaCompletos()
                && totalCalculado
                && pagado.compareTo(totalActual) == 0);
    }

    private boolean datosVentaCompletos() {
        BigDecimal precio = leerDecimal(txtPrecio);
        BigDecimal cantidad = leerDecimal(txtCantidad);
        UnidadCantidad unidad = (UnidadCantidad) cmbUnidadCantidad.getSelectedItem();
        return fechaValida()
                && clienteSeleccionado != null
                && cmbProducto.getSelectedItem() != null
                && cmbPlanta.getSelectedItem() != null
                && precio != null && precio.signum() > 0
                && cantidad != null && cantidad.signum() > 0
                && unidad != null;
    }

    private BigDecimal totalPagado() {
        BigDecimal total = BigDecimal.ZERO;
        for (int i = 0; i < modeloPagos.size(); i++) {
            total = total.add(modeloPagos.get(i).monto());
        }
        return total;
    }

    private void actualizarMontoSugerido(BigDecimal saldo, boolean ventaCompleta) {
        BigDecimal montoCapturado = leerDecimal(txtMontoPago);
        boolean campoVacio = txtMontoPago.getText().isBlank();
        boolean sigueSiendoSugerencia = montoSugerido != null && montoCapturado != null
                && montoCapturado.compareTo(montoSugerido) == 0;
        if (!campoVacio && !sigueSiendoSugerencia) {
            montoSugerido = null;
            return;
        }
        if (ventaCompleta && saldo.signum() > 0) {
            montoSugerido = saldo.setScale(2, RoundingMode.HALF_UP);
            txtMontoPago.setText(montoSugerido.toPlainString());
        } else {
            montoSugerido = null;
            if (sigueSiendoSugerencia) {
                txtMontoPago.setText("");
            }
        }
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
        Cliente cliente = clienteSeleccionado;
        Producto producto = (Producto) cmbProducto.getSelectedItem();
        Planta planta = (Planta) cmbPlanta.getSelectedItem();
        BigDecimal precio = leerDecimal(txtPrecio);
        BigDecimal cantidad = leerDecimal(txtCantidad);
        UnidadCantidad unidad = (UnidadCantidad) cmbUnidadCantidad.getSelectedItem();

        String numeroRecibo = txtNumeroRecibo.getText().trim();
        LocalDate fecha = leerFecha();
        if (numeroRecibo.isEmpty()) {
            aviso("Escribe el número de recibo.", txtNumeroRecibo);
            return;
        }
        if (numeroReciboExiste.test(numeroRecibo)) {
            JOptionPane.showMessageDialog(this, "El número de recibo ya existe.",
                    "Número de recibo duplicado", JOptionPane.WARNING_MESSAGE);
            txtNumeroRecibo.requestFocusInWindow();
            txtNumeroRecibo.selectAll();
            return;
        }
        if (fecha == null) {
            aviso("Escribe la fecha como día-mes-año, por ejemplo " + fechaDeHoy() + ".", txtFecha);
            return;
        }
        if (fecha.isAfter(LocalDate.now())) {
            aviso("La fecha de la venta no puede ser posterior a hoy.", txtFecha);
            return;
        }
        if (cliente == null) {
            aviso("Selecciona un cliente existente. Los nuevos se agregan en la pestaña Clientes.", txtCliente);
            return;
        }
        if (planta == null) {
            aviso("Elige la planta.", null);
            cmbPlanta.requestFocusInWindow();
            return;
        }
        if (producto == null) {
            aviso("Elige el producto.", null);
            cmbProducto.requestFocusInWindow();
            return;
        }
        if (cantidad == null || cantidad.signum() <= 0) {
            aviso("Escribe una cantidad válida y mayor a 0.", txtCantidad);
            return;
        }
        if (unidad == null) {
            aviso("Elige la unidad de la cantidad.", null);
            cmbUnidadCantidad.requestFocusInWindow();
            return;
        }
        if (precio == null || precio.signum() <= 0) {
            aviso("Escribe un precio por tonelada válido y mayor a 0.", txtPrecio);
            return;
        }
        BigDecimal montoPagado = totalPagado();
        BigDecimal saldoPendiente = Venta.calcularTotal(precio, cantidad, unidad).subtract(montoPagado);
        if (saldoPendiente.signum() != 0) {
            JOptionPane.showMessageDialog(this,
                    saldoPendiente.signum() > 0
                            ? "No se puede guardar: falta pagar " + MONEDA.format(saldoPendiente) + "."
                            : "No se puede guardar: los pagos exceden el total por "
                                    + MONEDA.format(saldoPendiente.negate()) + ".",
                    "Pago incompleto", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String confirmacion = "¿Confirmas guardar la venta de " + cliente + " por "
                + MONEDA.format(totalActual) + "?\n\n"
                + "Número de recibo: " + numeroRecibo + "\n"
                + "Fecha: " + FECHA_SALIDA.format(fecha) + "\n"
                + resumenPagosCapturados();
        int respuesta = JOptionPane.showConfirmDialog(this, confirmacion,
                "Confirmar venta", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (respuesta != JOptionPane.YES_OPTION) {
            return;
        }

        try {
            alGuardar.accept(new Venta(numeroRecibo, fecha, cliente, producto, planta, precio,
                    cantidad, unidad, listaDePagos()));
        } catch (RuntimeException e) {
            JOptionPane.showMessageDialog(this,
                    "No se pudo guardar la venta. Lo capturado sigue en pantalla.\n" + e.getMessage(),
                    "Error al guardar", JOptionPane.ERROR_MESSAGE);
            return;
        }
        JOptionPane.showMessageDialog(this, "Venta guardada para " + cliente + ".");
        limpiarCampos();
        txtCliente.requestFocusInWindow();
    }

    static boolean numeroReciboRegistrado(List<Venta> ventas, String numeroRecibo) {
        return ventas.stream().anyMatch(venta -> venta.numeroRecibo().equals(numeroRecibo));
    }

    private String resumenPagosCapturados() {
        List<String> resumen = new ArrayList<>(modeloPagos.size());
        for (int i = 0; i < modeloPagos.size(); i++) {
            Pago pago = modeloPagos.get(i);
            resumen.add(pago.tipo() + ": " + MONEDA.format(pago.monto()));
        }
        return "Pagos: " + String.join(", ", resumen);
    }

    private String clave(String texto) {
        String sinAcentos = Normalizer.normalize(texto, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        return sinAcentos.trim().replaceAll("\\s+", " ").toLowerCase(LOCALE_MX);
    }

    private void limpiarCampos() {
        txtNumeroRecibo.setText("");
        txtFecha.setText(fechaDeHoy());
        popupSugerencias.setVisible(false);
        clienteSeleccionado = null;
        montoSugerido = null;
        establecerIdentidadEditable(true);
        txtCliente.setText("");
        cmbProducto.setSelectedIndex(-1);
        cmbPlanta.setSelectedIndex(-1);
        txtPrecio.setText("");
        txtCantidad.setText("");
        cmbUnidadCantidad.setSelectedItem(UnidadCantidad.KG);
        cmbTipoPago.setSelectedIndex(0);
        txtMontoPago.setText("");
        modeloPagos.clear();
        listaPagos.clearSelection();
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

    private String fechaDeHoy() {
        return FECHA_SALIDA.format(LocalDate.now());
    }

    /** La fecha escrita (acepta 9-10-2026, 09-10-2026 y 09/10/2026), o null si no es válida. */
    private LocalDate leerFecha() {
        try {
            String fecha = txtFecha.getText().trim();
            String fechaCompleta = FechaInputFilter.completarAnioCorto(fecha).replace('/', '-');
            LocalDate resultado = LocalDate.parse(fechaCompleta, FECHA_ENTRADA);
            String fechaFormateada = FechaInputFilter.completarFecha(fechaCompleta);
            if (!fechaFormateada.equals(txtFecha.getText())) {
                txtFecha.setText(fechaFormateada);
            }
            return resultado;
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    private boolean fechaValida() {
        LocalDate fecha = leerFecha();
        return fecha != null && !fecha.isAfter(LocalDate.now());
    }

    /**
     * Se llama al volver a esta pestaña: si el cliente elegido se eliminó en la pestaña de
     * Clientes se quita de la venta en curso, y si cambió de nombre se muestra el nombre nuevo.
     */
    public void refrescarClienteSeleccionado() {
        if (clienteSeleccionado == null) {
            return;
        }
        boolean sigueExistiendo = clientes.stream().anyMatch(c -> c == clienteSeleccionado);
        if (!sigueExistiendo) {
            clienteSeleccionado = null;
            establecerIdentidadEditable(true);
            txtCliente.setText("");
            modeloPagos.clear();
            txtMontoPago.setText("");
            actualizarEstado();
            return;
        }
        seleccionandoCliente = true;
        try {
            txtCliente.setText(clienteSeleccionado.toString());
        } finally {
            seleccionandoCliente = false;
        }
    }

    private void aviso(String mensaje, JTextField campo) {
        JOptionPane.showMessageDialog(this, mensaje, "Falta información", JOptionPane.WARNING_MESSAGE);
        if (campo != null) {
            campo.requestFocusInWindow();
        }
    }
}
