package com.controlventas.ui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.text.DecimalFormat;
import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.stream.Collectors;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;

import com.controlventas.model.Venta;

/** Pestaña para buscar una venta y eliminarla (con sus pagos). */
public class PanelEliminarVenta extends JPanel {
    private static final NumberFormat MONEDA = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("es-MX"));
    private static final DecimalFormat NUMERO = new DecimalFormat("#,##0.##");
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd-MM-yyyy");

    private final List<Venta> ventas;
    private final Consumer<Venta> alEliminar;

    private final JTextField txtBuscar = new JTextField(24);
    private final DefaultTableModel modelo = new DefaultTableModel(
            new Object[]{"Número de recibo", "Fecha", "Cliente", "Producto", "Planta",
                    "Precio/ton", "Cantidad", "Total", "Pagos"}, 0) {
        @Override
        public boolean isCellEditable(int fila, int columna) {
            return false;
        }
    };
    private final JTable tabla = new JTable(modelo);
    private final JButton btnEliminar = new JButton("Eliminar venta");
    private final JLabel lblResumen = new JLabel(" ");
    private final List<Venta> filas = new ArrayList<>();   // la venta de cada fila de la tabla

    /** @param alEliminar elimina la venta (de la base y de la lista) */
    public PanelEliminarVenta(List<Venta> ventas, Consumer<Venta> alEliminar) {
        this.ventas = ventas;
        this.alEliminar = alEliminar;

        setLayout(new BorderLayout(16, 16));
        setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));

        JPanel barra = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 4));
        barra.add(new JLabel("Buscar cliente:"));
        barra.add(txtBuscar);
        barra.add(btnEliminar);
        add(barra, BorderLayout.NORTH);

        tabla.setRowHeight(34);
        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabla.getTableHeader().setReorderingAllowed(false);
        Estilo.estilizarEncabezadoTabla(tabla, Estilo.FONDO, Estilo.AZUL_OSCURO);
        JScrollPane scroll = new JScrollPane(tabla);
        scroll.setPreferredSize(new Dimension(800, 300));
        add(scroll, BorderLayout.CENTER);
        add(lblResumen, BorderLayout.SOUTH);

        txtBuscar.getDocument().addDocumentListener(AyudasUi.escuchar(this::refrescar));
        tabla.getSelectionModel().addListSelectionListener(e -> btnEliminar.setEnabled(ventaSeleccionada() != null));
        btnEliminar.addActionListener(e -> eliminar());

        refrescar(" ");
    }

    /** Vuelve a leer las ventas (hay que llamarlo si cambiaron desde otra pestaña). */
    public void refrescar() {
        refrescar(" ");
    }

    private void refrescar(String mensaje) {
        String filtro = AyudasUi.clave(txtBuscar.getText());

        // más recientes primero; a igual fecha, la última capturada arriba
        List<Venta> ordenadas = new ArrayList<>(ventas);
        Collections.reverse(ordenadas);
        ordenadas.sort(Comparator.comparing(Venta::fecha).reversed());

        filas.clear();
        modelo.setRowCount(0);
        for (Venta venta : ordenadas) {
            if (!filtro.isEmpty() && !AyudasUi.clave(venta.cliente().toString()).contains(filtro)) {
                continue;
            }
            filas.add(venta);
            modelo.addRow(new Object[]{
                    venta.numeroRecibo(),
                    FECHA.format(venta.fecha()),
                    venta.cliente().toString(),
                    venta.producto().toString(),
                    venta.planta().toString(),
                    MONEDA.format(venta.precioTonelada()) + "/Tn",
                    cantidad(venta),
                    MONEDA.format(venta.total()),
                    pagos(venta)});
        }
        btnEliminar.setEnabled(false);
        lblResumen.setText(mensaje.isBlank()
                ? ventas.size() + " venta(s) registradas"
                        + (filtro.isEmpty() ? "" : " — mostrando " + filas.size())
                : mensaje);
    }

    private void eliminar() {
        Venta venta = ventaSeleccionada();
        if (venta == null) {
            return;
        }
        String detalle = """
                ¿Eliminar esta venta?

                Número de recibo: %s
                Fecha: %s
                Cliente: %s
                Producto: %s — %s
                Cantidad: %s
                Total: %s
                Pagos: %s

                Esta acción no se puede deshacer.""".formatted(
                venta.numeroRecibo(),
                FECHA.format(venta.fecha()),
                venta.cliente(),
                venta.producto(),
                venta.planta(),
                cantidad(venta),
                MONEDA.format(venta.total()),
                pagos(venta));
        if (!AyudasUi.confirmarEliminacion(this, detalle, "Eliminar venta")) {
            return;
        }
        try {
            alEliminar.accept(venta);
        } catch (RuntimeException e) {
            JOptionPane.showMessageDialog(this,
                    "No se pudo eliminar la venta.\n" + e.getMessage(),
                    "Error al eliminar", JOptionPane.ERROR_MESSAGE);
            return;
        }
        refrescar("Venta eliminada.");
    }

    private Venta ventaSeleccionada() {
        int fila = tabla.getSelectedRow();
        return fila >= 0 && fila < filas.size() ? filas.get(fila) : null;
    }

    private static String cantidad(Venta venta) {
        return NUMERO.format(venta.cantidad()) + " " + venta.unidadCantidad();
    }

    private static String pagos(Venta venta) {
        if (venta.pagos().isEmpty()) {
            return "Sin pagos";
        }
        return venta.pagos().stream()
                .map(pago -> pago.tipo() + " " + MONEDA.format(pago.monto()))
                .collect(Collectors.joining(", "));
    }
}
