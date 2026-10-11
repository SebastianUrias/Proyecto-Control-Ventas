package com.controlventas.ui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.Normalizer;
import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

import com.controlventas.model.Cliente;
import com.controlventas.model.Venta;

public class PanelConsultar extends JPanel {
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final NumberFormat MONEDA = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("es-MX"));
    private static final DecimalFormat NUMERO = new DecimalFormat("#,##0.##");
    private final List<Venta> ventas;
    private final JTextField txtNombre = new JTextField(14);
    private final JTextField txtApellidoPaterno = new JTextField(14);
    private final JTextField txtApellidoMaterno = new JTextField(14);
    private final DefaultTableModel modelo = new DefaultTableModel(
            new Object[]{"Número de recibo", "Fecha", "Cliente", "Producto", "Planta",
                    "Precio/ton", "Cantidad", "Total", "Pagos"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JLabel lblResumen = new JLabel("No se encontraron ventas.");
    private final JTable tabla = new JTable(modelo);

    public PanelConsultar(List<Venta> ventas) {
        this.ventas = ventas;
        setLayout(new BorderLayout(16, 16));
        setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));

        JPanel formulario = new JPanel(new GridLayout(2, 1, 8, 8));
        JPanel campos = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 4));
        campos.add(new JLabel("Nombre:"));
        campos.add(txtNombre);
        campos.add(new JLabel("Ap. paterno:"));
        campos.add(txtApellidoPaterno);
        campos.add(new JLabel("Ap. materno:"));
        campos.add(txtApellidoMaterno);

        JPanel acciones = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 4));
        JButton btnBuscar = new JButton("Buscar");
        JButton btnLimpiar = new JButton("Limpiar");
        btnBuscar.addActionListener(e -> buscar());
        btnLimpiar.addActionListener(e -> limpiar());
        acciones.add(btnBuscar);
        acciones.add(btnLimpiar);
        formulario.add(campos);
        formulario.add(acciones);
        add(formulario, BorderLayout.NORTH);

        tabla.setRowHeight(34);
        tabla.setFillsViewportHeight(true);
        tabla.setAutoCreateRowSorter(true);
        add(new JScrollPane(tabla), BorderLayout.CENTER);

        lblResumen.setFont(Estilo.TOTAL.deriveFont(28f));
        add(lblResumen, BorderLayout.SOUTH);
        txtNombre.addActionListener(e -> buscar());
        txtApellidoPaterno.addActionListener(e -> buscar());
        txtApellidoMaterno.addActionListener(e -> buscar());
    }

    private void buscar() {
        String nombre = clave(txtNombre.getText());
        String paterno = clave(txtApellidoPaterno.getText());
        String materno = clave(txtApellidoMaterno.getText());
        if (nombre.isEmpty() && paterno.isEmpty() && materno.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Escribe al menos un dato para buscar.",
                    "Falta información", JOptionPane.WARNING_MESSAGE);
            txtNombre.requestFocusInWindow();
            return;
        }

        List<Venta> resultados = new ArrayList<>();
        for (Venta venta : ventas) {
            Cliente cliente = venta.cliente();
            if (coincide(cliente.nombre(), nombre)
                    && coincide(cliente.apellidoPaterno(), paterno)
                    && coincide(cliente.apellidoMaterno(), materno)) {
                resultados.add(venta);
            }
        }
        mostrarResultados(resultados);
    }

    private boolean coincide(String valor, String filtro) {
        return filtro.isEmpty() || clave(valor).contains(filtro);
    }

    private String clave(String texto) {
        return Normalizer.normalize(texto, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .trim()
                .replaceAll("\\s+", " ")
                .toLowerCase(Locale.forLanguageTag("es-MX"));
    }

    private void mostrarResultados(List<Venta> resultados) {
        modelo.setRowCount(0);
        BigDecimal ToneladasTotales = BigDecimal.ZERO;
        BigDecimal total = BigDecimal.ZERO;
        for (Venta venta : resultados) {
            modelo.addRow(new Object[]{
                    venta.numeroRecibo(),
                    FECHA.format(venta.fecha()),
                    venta.cliente().toString(),
                    venta.producto().toString(),
                    venta.planta().toString(),
                    MONEDA.format(venta.precioTonelada()) + "/Tn",
                    NUMERO.format(venta.cantidad()) + " " + venta.unidadCantidad(),
                    MONEDA.format(venta.total()),
                    resumenPagos(venta)
            });
            ToneladasTotales = ToneladasTotales.add(venta.toneladas());
            total = total.add(venta.total());
        }

        if (resultados.isEmpty()) {
            lblResumen.setText("No se encontraron ventas.");
        } else {
            String cantidad = resultados.size() == 1 ? "1 venta" : resultados.size() + " ventas";
            lblResumen.setText(cantidad + " — " + NUMERO.format(ToneladasTotales)
                    + " toneladas — Total: " + MONEDA.format(total));
        }
    }

    private String resumenPagos(Venta venta) {
        return venta.pagos().stream()
                .map(pago -> pago.tipo() + ": " + MONEDA.format(pago.monto()))
                .collect(java.util.stream.Collectors.joining(", "));
    }

    private void limpiar() {
        txtNombre.setText("");
        txtApellidoPaterno.setText("");
        txtApellidoMaterno.setText("");
        mostrarResultados(List.of());
        txtNombre.requestFocusInWindow();
    }
}
