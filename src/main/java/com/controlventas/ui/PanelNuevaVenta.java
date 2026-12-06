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
import java.awt.event.ActionEvent;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.regex.Pattern;

import javax.swing.AbstractAction;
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
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.event.DocumentListener;
import javax.swing.text.AbstractDocument;

import com.controlventas.model.Cliente;
import com.controlventas.model.Planta;
import com.controlventas.model.Producto;
import com.controlventas.model.UnidadCantidad;
import com.controlventas.model.Venta;

public class PanelNuevaVenta extends JPanel {
    private static final Pattern FORMATO_NOMBRE = Pattern.compile("[\\p{L}\\p{M} '\\u2019-]*");
    private static final Pattern FORMATO_RECIBO = Pattern.compile("[0-9]*");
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
    private final AutocompletadoCliente autocompletado;
    private final JComboBox<Producto> cmbProducto = new JComboBox<>();
    private final JComboBox<Planta> cmbPlanta = new JComboBox<>();
    private final JLabel lblAyuda = new JLabel(" ");
    private final JTextField txtPrecio = new JTextField(18);
    private final JTextField txtCantidad = new JTextField(18);
    private final JComboBox<UnidadCantidad> cmbUnidadCantidad = new JComboBox<>(UnidadCantidad.values());
    private final JLabel lblTotal = new JLabel(Formatos.moneda(BigDecimal.ZERO));
    private final PanelPagosVenta panelPagos;
    private final JButton btnGuardar = new JButton("Guardar venta");
    private BigDecimal totalActual = BigDecimal.ZERO;
    private boolean totalCalculado;
    private Cliente clienteSeleccionado;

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
        this.numeroReciboExiste = numeroReciboExiste;

        FiltrosEntrada.aplicarFiltroPatron(txtCliente, FORMATO_NOMBRE);
        FiltrosEntrada.aplicarFiltroPatron(txtNumeroRecibo, FORMATO_RECIBO);
        ((AbstractDocument) txtFecha.getDocument()).setDocumentFilter(new FechaInputFilter(txtFecha));
        txtFecha.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent evento) {
                txtFecha.setText(FechaInputFilter.prepararEdicion(txtFecha.getText()));
                SwingUtilities.invokeLater(txtFecha::selectAll);
            }

            @Override
            public void focusLost(FocusEvent evento) {
                String actual = txtFecha.getText();
                String completada = FechaInputFilter.completarFecha(actual);
                if (!completada.equals(actual)) {
                    txtFecha.setText(completada);
                }
                actualizarEstado();
            }
        });
        txtFecha.setText(fechaDeHoy());
        FiltrosEntrada.aplicarFiltroAgrupado(txtPrecio, Integer.MAX_VALUE);
        FiltrosEntrada.aplicarFiltroAgrupado(txtCantidad, Integer.MAX_VALUE);

        autocompletado = new AutocompletadoCliente(
                txtCliente, clientes, this::seleccionarCliente, alAgregarCliente);
        panelPagos = new PanelPagosVenta(
                this::actualizarEstadoPagos,
                () -> btnGuardar.requestFocusInWindow());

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
        add(panelPagos, BorderLayout.EAST);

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

        DocumentListener calcular = AyudasUi.escuchar(this::recalcular);
        txtPrecio.getDocument().addDocumentListener(calcular);
        txtCantidad.getDocument().addDocumentListener(calcular);
        cmbUnidadCantidad.addActionListener(e -> recalcular());

        // La selección del cliente, planta y producto habilita la captura de cantidad y precio.
        DocumentListener estado = AyudasUi.escuchar(this::actualizarEstado);
        txtCliente.getDocument().addDocumentListener(estado);
        cmbProducto.addActionListener(e -> actualizarEstado());
        cmbPlanta.addActionListener(e -> actualizarEstado());
        txtFecha.getDocument().addDocumentListener(AyudasUi.escuchar(this::actualizarEstadoPagos));

        configurarNavegacionPorTab();
        actualizarEstado();
    }

    static String normalizarNumeroAgrupado(String texto, int maxDecimales) {
        return FiltrosEntrada.normalizarNumeroAgrupado(texto, maxDecimales);
    }

    static boolean numeroReciboRegistrado(List<Venta> ventas, String numeroRecibo) {
        return ventas.stream().anyMatch(venta -> venta.numeroRecibo().equals(numeroRecibo));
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
                panelPagos.campoTipoPago(),
                panelPagos.campoMontoPago(),
                panelPagos.botonAnadirPago(),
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
                public void actionPerformed(ActionEvent evento) {
                    avanzarFoco(orden, indice, 1);
                }
            });
            actual.getInputMap(JComponent.WHEN_FOCUSED)
                    .put(KeyStroke.getKeyStroke(KeyEvent.VK_TAB, InputEvent.SHIFT_DOWN_MASK), "campoAnterior");
            actual.getActionMap().put("campoAnterior", new AbstractAction() {
                @Override
                public void actionPerformed(ActionEvent evento) {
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
                if (destino instanceof JComboBox<?> combo && combo.isPopupVisible()) {
                    combo.hidePopup();
                }
                destino.requestFocusInWindow();
                return;
            }
        }
    }

    private void cambiarClienteSeleccionado() {
        if (panelPagos.hayPagos()) {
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
        panelPagos.borrarPagos();
        actualizarEstado();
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
        autocompletado.setActivo(false);
        try {
            txtCliente.setText(cliente.toString());
        } finally {
            autocompletado.setActivo(true);
        }
        establecerIdentidadEditable(false);
        autocompletado.ocultar();
        actualizarEstado();
        cmbPlanta.requestFocusInWindow();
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

    private void recalcular() {
        BigDecimal precio = FiltrosEntrada.leerDecimal(txtPrecio);
        BigDecimal cantidad = FiltrosEntrada.leerDecimal(txtCantidad);
        UnidadCantidad unidad = (UnidadCantidad) cmbUnidadCantidad.getSelectedItem();
        boolean entradasValidas = precio != null && cantidad != null && unidad != null
                && precio.signum() > 0 && cantidad.signum() > 0;
        totalActual = entradasValidas
                ? Venta.calcularTotal(precio, cantidad, unidad)
                : BigDecimal.ZERO;
        totalCalculado = totalActual.signum() > 0;
        lblTotal.setText(Formatos.moneda(totalActual));
        actualizarEstadoPagos();
    }

    private void actualizarEstadoPagos() {
        boolean fechaOk = fechaValida();
        boolean datosCompletos = fechaOk && camposVentaCompletos();
        panelPagos.actualizarEstado(totalActual, fechaOk, datosCompletos, totalCalculado);
        boolean ventaCompleta = datosCompletos && totalCalculado;
        btnGuardar.setEnabled(ventaCompleta && panelPagos.totalPagado().compareTo(totalActual) == 0);
    }

    private boolean camposVentaCompletos() {
        BigDecimal precio = FiltrosEntrada.leerDecimal(txtPrecio);
        BigDecimal cantidad = FiltrosEntrada.leerDecimal(txtCantidad);
        UnidadCantidad unidad = (UnidadCantidad) cmbUnidadCantidad.getSelectedItem();
        return clienteSeleccionado != null
                && cmbProducto.getSelectedItem() != null
                && cmbPlanta.getSelectedItem() != null
                && precio != null && precio.signum() > 0
                && cantidad != null && cantidad.signum() > 0
                && unidad != null;
    }

    private void guardar() {
        Cliente cliente = clienteSeleccionado;
        Producto producto = (Producto) cmbProducto.getSelectedItem();
        Planta planta = (Planta) cmbPlanta.getSelectedItem();
        BigDecimal precio = FiltrosEntrada.leerDecimal(txtPrecio);
        BigDecimal cantidad = FiltrosEntrada.leerDecimal(txtCantidad);
        UnidadCantidad unidad = (UnidadCantidad) cmbUnidadCantidad.getSelectedItem();

        String numeroRecibo = txtNumeroRecibo.getText().trim();
        LocalDate fecha = parsearFecha(txtFecha.getText());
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
        String fechaFormateada = Formatos.fechaEntrada(fecha);
        if (!fechaFormateada.equals(txtFecha.getText())) {
            txtFecha.setText(fechaFormateada);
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
        BigDecimal montoPagado = panelPagos.totalPagado();
        BigDecimal saldoPendiente = Venta.calcularTotal(precio, cantidad, unidad).subtract(montoPagado);
        if (saldoPendiente.signum() != 0) {
            JOptionPane.showMessageDialog(this,
                    saldoPendiente.signum() > 0
                            ? "No se puede guardar: falta pagar " + Formatos.moneda(saldoPendiente) + "."
                            : "No se puede guardar: los pagos exceden el total por "
                                    + Formatos.moneda(saldoPendiente.negate()) + ".",
                    "Pago incompleto", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String confirmacion = "¿Confirmas guardar la venta de " + cliente + " por "
                + Formatos.moneda(totalActual) + "?\n\n"
                + "Número de recibo: " + numeroRecibo + "\n"
                + "Fecha: " + fechaFormateada + "\n"
                + panelPagos.resumenPagosCapturados();
        int respuesta = JOptionPane.showConfirmDialog(this, confirmacion,
                "Confirmar venta", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (respuesta != JOptionPane.YES_OPTION) {
            return;
        }

        try {
            alGuardar.accept(new Venta(numeroRecibo, fecha, cliente, producto, planta, precio,
                    cantidad, unidad, panelPagos.listaDePagos()));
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

    private void limpiarCampos() {
        txtNumeroRecibo.setText("");
        txtFecha.setText(fechaDeHoy());
        autocompletado.ocultar();
        clienteSeleccionado = null;
        establecerIdentidadEditable(true);
        txtCliente.setText("");
        cmbProducto.setSelectedIndex(-1);
        cmbPlanta.setSelectedIndex(-1);
        txtPrecio.setText("");
        txtCantidad.setText("");
        cmbUnidadCantidad.setSelectedItem(UnidadCantidad.KG);
        panelPagos.limpiar();
        recalcular();
        actualizarEstado();
    }

    private String fechaDeHoy() {
        return Formatos.fechaEntrada(LocalDate.now());
    }

    /** Parsea la fecha sin modificar el campo de texto (seguro dentro de DocumentListener). */
    private static LocalDate parsearFecha(String texto) {
        try {
            String fecha = texto.trim();
            String fechaCompleta = FechaInputFilter.completarAnioCorto(fecha).replace('/', '-');
            return LocalDate.parse(fechaCompleta, FECHA_ENTRADA);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    private boolean fechaValida() {
        LocalDate fecha = parsearFecha(txtFecha.getText());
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
            panelPagos.borrarPagos();
            actualizarEstado();
            return;
        }
        autocompletado.setActivo(false);
        try {
            txtCliente.setText(clienteSeleccionado.toString());
        } finally {
            autocompletado.setActivo(true);
        }
    }

    private void aviso(String mensaje, JTextField campo) {
        JOptionPane.showMessageDialog(this, mensaje, "Falta información", JOptionPane.WARNING_MESSAGE);
        if (campo != null) {
            campo.requestFocusInWindow();
        }
    }
}
