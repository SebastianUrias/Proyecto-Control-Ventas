package com.controlventas.ui;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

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
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

import com.controlventas.model.Pago;
import com.controlventas.model.TipoPago;

/** Panel lateral para capturar y administrar los pagos de una venta. */
final class PanelPagosVenta extends JPanel {
    private final JComboBox<TipoPago> cmbTipoPago = new JComboBox<>(TipoPago.values());
    private final JTextField txtMontoPago = new JTextField(12);
    private final DefaultListModel<Pago> modeloPagos = new DefaultListModel<>();
    private final JList<Pago> listaPagos = new JList<>(modeloPagos);
    private final JLabel lblSaldo = new JLabel();
    private final JButton btnAnadirFormaDePago = new JButton("Añadir pago");
    private final JButton btnQuitarPago = new JButton("Quitar pago");

    private final Runnable alCambiarPagos;
    private final Runnable alCompletarTotal;
    private BigDecimal totalActual = BigDecimal.ZERO;
    private boolean totalCalculado;
    private BigDecimal montoSugerido;

    PanelPagosVenta(Runnable alCambiarPagos, Runnable alCompletarTotal) {
        this.alCambiarPagos = alCambiarPagos;
        this.alCompletarTotal = alCompletarTotal;

        FiltrosEntrada.aplicarFiltroAgrupado(txtMontoPago, 2);

        setLayout(new BorderLayout(8, 12));
        setBorder(BorderFactory.createTitledBorder("Pagos"));
        setPreferredSize(new Dimension(360, 420));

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
        mostrarSaldo("Completa cantidad y precio unitario para registrar pagos.");
        captura.add(lblSaldo, g);
        add(captura, BorderLayout.NORTH);

        listaPagos.setFont(Estilo.NORMAL);
        listaPagos.setCellRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> lista, Object valor, int indice,
                                                          boolean seleccionado, boolean enfocado) {
                super.getListCellRendererComponent(lista, valor, indice, seleccionado, enfocado);
                if (valor instanceof Pago pago) {
                    setText(pago.tipo() + " — " + Formatos.moneda(pago.monto()));
                }
                return this;
            }
        });
        JScrollPane pagosScroll = new JScrollPane(listaPagos);
        pagosScroll.setPreferredSize(new Dimension(330, 220));
        add(pagosScroll, BorderLayout.CENTER);

        JPanel resumen = new JPanel(new BorderLayout(8, 8));
        resumen.add(btnQuitarPago, BorderLayout.SOUTH);
        add(resumen, BorderLayout.SOUTH);

        btnAnadirFormaDePago.addActionListener(e -> agregarPago());
        btnQuitarPago.addActionListener(e -> quitarPago());
        listaPagos.addListSelectionListener(e -> alCambiarPagos.run());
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
    }

    JComponent campoTipoPago() {
        return cmbTipoPago;
    }

    JComponent campoMontoPago() {
        return txtMontoPago;
    }

    JComponent botonAnadirPago() {
        return btnAnadirFormaDePago;
    }

    boolean hayPagos() {
        return !modeloPagos.isEmpty();
    }

    void borrarPagos() {
        modeloPagos.clear();
        listaPagos.clearSelection();
        montoSugerido = null;
        txtMontoPago.setText("");
    }

    void limpiar() {
        cmbTipoPago.setSelectedIndex(0);
        borrarPagos();
    }

    void actualizarEstado(BigDecimal totalActual, boolean fechaOk,
                          boolean datosCompletos, boolean totalCalculado) {
        this.totalActual = totalActual;
        this.totalCalculado = totalCalculado;

        BigDecimal pagado = totalPagado();
        BigDecimal saldo = totalActual.subtract(pagado);
        boolean ventaCompleta = datosCompletos && totalCalculado;
        boolean puedeAgregarPago = ventaCompleta && saldo.signum() > 0;
        actualizarMontoSugerido(saldo, ventaCompleta);
        cmbTipoPago.setEnabled(ventaCompleta);
        txtMontoPago.setEnabled(ventaCompleta);
        listaPagos.setEnabled(ventaCompleta);
        btnAnadirFormaDePago.setEnabled(puedeAgregarPago);
        btnQuitarPago.setEnabled(ventaCompleta && listaPagos.getSelectedIndex() >= 0);

        if (!fechaOk) {
            mostrarSaldo("Revisa la fecha: debe ser día-mes-año y no posterior a hoy.");
        } else if (!datosCompletos) {
            mostrarSaldo("Completa los datos de la venta para habilitar los pagos.");
        } else if (!totalCalculado) {
            mostrarSaldo("El total debe ser mayor a $0.00 para registrar pagos.");
        } else if (saldo.signum() < 0) {
            mostrarSaldo("Pagos exceden el total por " + Formatos.moneda(saldo.negate()));
        } else {
            mostrarSaldo("Saldo restante: " + Formatos.moneda(saldo));
        }
    }

    private void mostrarSaldo(String mensaje) {
        lblSaldo.setText("<html><div style='width:260px'>" + mensaje + "</div></html>");
    }

    BigDecimal totalPagado() {
        BigDecimal total = BigDecimal.ZERO;
        for (int i = 0; i < modeloPagos.size(); i++) {
            total = total.add(modeloPagos.get(i).monto());
        }
        return total;
    }

    List<Pago> listaDePagos() {
        List<Pago> pagos = new ArrayList<>(modeloPagos.size());
        for (int i = 0; i < modeloPagos.size(); i++) {
            pagos.add(modeloPagos.get(i));
        }
        return pagos;
    }

    String resumenPagosCapturados() {
        return "Pagos: " + Formatos.resumenPagos(listaDePagos());
    }

    private void actualizarMontoSugerido(BigDecimal saldo, boolean ventaCompleta) {
        BigDecimal montoCapturado = FiltrosEntrada.leerDecimal(txtMontoPago);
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
        BigDecimal monto = FiltrosEntrada.leerDecimal(txtMontoPago);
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
                    "El monto supera el saldo pendiente de " + Formatos.moneda(saldo) + ".",
                    "Monto excedido", JOptionPane.WARNING_MESSAGE);
            txtMontoPago.requestFocusInWindow();
            return;
        }

        modeloPagos.addElement(new Pago((TipoPago) cmbTipoPago.getSelectedItem(), monto));
        txtMontoPago.setText("");
        alCambiarPagos.run();
        if (totalPagado().compareTo(totalActual) == 0) {
            SwingUtilities.invokeLater(alCompletarTotal);
        } else {
            SwingUtilities.invokeLater(() -> cmbTipoPago.requestFocusInWindow());
        }
    }

    private void quitarPago() {
        int seleccionado = listaPagos.getSelectedIndex();
        if (seleccionado >= 0) {
            modeloPagos.remove(seleccionado);
            alCambiarPagos.run();
        }
    }
}
