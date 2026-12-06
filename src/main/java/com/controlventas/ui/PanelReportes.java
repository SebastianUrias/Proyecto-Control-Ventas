package com.controlventas.ui;

import java.awt.BorderLayout;
import java.awt.Cursor;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.io.File;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ExecutionException;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingWorker;
import javax.swing.event.DocumentListener;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;

import com.controlventas.datos.RegistroErrores;
import com.controlventas.model.Cliente;
import com.controlventas.model.Planta;
import com.controlventas.model.Producto;
import com.controlventas.model.Venta;

public class PanelReportes extends JPanel {
    private static final String TODOS = "Todos";
    private static final String[] PERIODOS = {"Últimos 15 días", "Últimos 30 días", "Año actual", "Todas"};
    private static final String[] TIPOS_FILTRO = {"Todas las ventas", "Por planta", "Por producto", "Por cliente"};

    private final List<Venta> ventas;
    private final JComboBox<String> cmbPeriodo = new JComboBox<>(PERIODOS);
    private final JComboBox<String> cmbTipoFiltro = new JComboBox<>(TIPOS_FILTRO);
    private final JComboBox<Object> cmbValorFiltro = new JComboBox<>();
    private final JTextField txtBuscarCliente = new JTextField(20);
    private final JComboBox<String> cmbZona = new JComboBox<>(new String[]{"Guasave"});
    private final JComboBox<String> cmbAsesor =
            new JComboBox<>(new String[]{"Gaspar Angulo Cazarez"});
    private final JButton btnPdf = new JButton("Exportar PDF");
    private final DefaultTableModel modelo = new DefaultTableModel(
            new Object[]{"Núm. recibo", "Fecha", "Nombre", "Planta", "Producto", "Cantidad",
                    "Precio unitario", "Total", "Método de pago"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JTable tabla = new JTable(modelo);
    private final JLabel lblResumen = new JLabel("No hay ventas para mostrar.");
    private List<Venta> resultados = List.of();

    public PanelReportes(List<Venta> ventas) {
        this.ventas = ventas;
        setLayout(new BorderLayout(16, 16));
        setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));

        JPanel filtros = new JPanel(new GridLayout(2, 1, 8, 8));
        JPanel periodo = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 4));
        periodo.add(new JLabel("Periodo:"));
        periodo.add(cmbPeriodo);
        periodo.add(new JLabel("Tipo de reporte:"));
        periodo.add(cmbTipoFiltro);
        periodo.add(new JLabel("Zona:"));
        periodo.add(cmbZona);
        periodo.add(new JLabel("Asesor:"));
        periodo.add(cmbAsesor);
        JPanel seleccion = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 4));
        seleccion.add(new JLabel("Valor:"));
        seleccion.add(cmbValorFiltro);
        seleccion.add(txtBuscarCliente);
        txtBuscarCliente.setToolTipText("Escribe parte del nombre del cliente");
        txtBuscarCliente.setVisible(false);
        JButton btnActualizar = new JButton("Actualizar");
        seleccion.add(btnActualizar);
        seleccion.add(btnPdf);
        filtros.add(periodo);
        filtros.add(seleccion);
        add(filtros, BorderLayout.NORTH);

        tabla.setRowHeight(34);
        tabla.setFillsViewportHeight(true);
        tabla.setRowSorter(OrdenadoresTabla.paraReportes(modelo));
        Estilo.estilizarEncabezadoTabla(tabla);
        add(new JScrollPane(tabla), BorderLayout.CENTER);

        JPanel pie = new JPanel(new BorderLayout());
        lblResumen.setFont(Estilo.TOTAL.deriveFont(24f));
        pie.add(lblResumen, BorderLayout.CENTER);
        add(pie, BorderLayout.SOUTH);

        cmbTipoFiltro.addActionListener(e -> {
            boolean filtroCliente = "Por cliente".equals(cmbTipoFiltro.getSelectedItem());
            txtBuscarCliente.setVisible(filtroCliente);
            cmbValorFiltro.setVisible(!filtroCliente);
            if (filtroCliente) {
                txtBuscarCliente.setText("");
            }
            refrescar();
            seleccion.revalidate();
            seleccion.repaint();
        });
        cmbPeriodo.addActionListener(e -> actualizarReporte());
        cmbValorFiltro.addActionListener(e -> actualizarReporte());
        DocumentListener escuchaBusquedaCliente = AyudasUi.escuchar(this::actualizarReporte);
        txtBuscarCliente.getDocument().addDocumentListener(escuchaBusquedaCliente);
        btnActualizar.addActionListener(e -> refrescar());
        btnPdf.addActionListener(e -> exportarPdf());
        refrescar();
    }

    /** Vuelve a sincronizar filtros y filas con la lista de ventas actual. */
    public void refrescar() {
        actualizarValoresFiltro();
        actualizarReporte();
    }

    private void actualizarValoresFiltro() {
        Object seleccionado = cmbValorFiltro.getSelectedItem();
        String tipo = (String) cmbTipoFiltro.getSelectedItem();
        cmbValorFiltro.removeAllItems();
        cmbValorFiltro.addItem(TODOS);
        switch (tipo) {
            case "Por planta" -> {
                for (Planta planta : Planta.values()) {
                    cmbValorFiltro.addItem(planta);
                }
            }
            case "Por producto" -> {
                for (Producto producto : Producto.values()) {
                    cmbValorFiltro.addItem(producto);
                }
            }
            default -> {
                // "Todas las ventas" no requiere opciones adicionales.
            }
        }
        if (seleccionado != null) {
            for (int i = 0; i < cmbValorFiltro.getItemCount(); i++) {
                if (cmbValorFiltro.getItemAt(i).toString().equals(seleccionado.toString())) {
                    cmbValorFiltro.setSelectedIndex(i);
                    break;
                }
            }
        }
        cmbValorFiltro.setEnabled(!"Todas las ventas".equals(tipo) && !"Por cliente".equals(tipo));
    }

    private void actualizarReporte() {
        Object valorFiltro = "Por cliente".equals(cmbTipoFiltro.getSelectedItem())
                ? txtBuscarCliente.getText().trim()
                : cmbValorFiltro.getSelectedItem();
        if (valorFiltro instanceof String texto && texto.isBlank()) {
            valorFiltro = null;
        }
        resultados = filtrarVentas(ventas, (String) cmbPeriodo.getSelectedItem(),
                valorFiltro);
        modelo.setRowCount(0);
        BigDecimal totalVendido = BigDecimal.ZERO;
        BigDecimal totalToneladas = BigDecimal.ZERO;
        for (Venta venta : resultados) {
            BigDecimal toneladas = venta.toneladas();
            modelo.addRow(new Object[]{
                    venta.numeroRecibo(),
                    Formatos.fechaTabla(venta.fecha()),
                    venta.cliente().toString(),
                    venta.planta().toString(),
                    venta.producto().toString(),
                    Formatos.toneladas(toneladas),
                    Formatos.moneda(venta.precioTonelada()) + " / Tn",
                    Formatos.moneda(venta.total()),
                    Formatos.metodosDePago(venta.pagos())
            });
            totalVendido = totalVendido.add(venta.total());
            totalToneladas = totalToneladas.add(toneladas);
        }
        lblResumen.setText(resultados.size() + (resultados.size() == 1 ? " venta" : " ventas")
                + " — Total vendido: " + Formatos.moneda(totalVendido)
                + " — Total Toneladas: " + Formatos.toneladas(totalToneladas));
    }

    static List<Venta> filtrarVentas(List<Venta> ventas, String periodo, Object valor) {
        LocalDate hoy = LocalDate.now();
        Object valorAplicado = valor instanceof String texto
                && (texto.isBlank() || TODOS.equals(texto)) ? null : valor;
        LocalDate desde = switch (periodo) {
            case "Últimos 15 días" -> hoy.minusDays(14);
            case "Últimos 30 días" -> hoy.minusDays(29);
            case "Año actual" -> hoy.withDayOfYear(1);
            default -> null;
        };
        String filtroCliente = valorAplicado instanceof String clienteBuscado
                ? AyudasUi.clave(clienteBuscado)
                : null;
        List<Venta> filtradas = new ArrayList<>();
        for (Venta venta : ventas) {
            if (desde != null && (venta.fecha().isBefore(desde) || venta.fecha().isAfter(hoy))) {
                continue;
            }
            if (valorAplicado instanceof Planta planta && venta.planta() != planta) {
                continue;
            }
            if (valorAplicado instanceof Producto producto && venta.producto() != producto) {
                continue;
            }
            if (valorAplicado instanceof Cliente cliente && !venta.cliente().equals(cliente)) {
                continue;
            }
            if (filtroCliente != null
                    && !AyudasUi.clave(venta.cliente().toString()).contains(filtroCliente)) {
                continue;
            }
            filtradas.add(venta);
        }
        filtradas.sort(Comparator.comparing(Venta::fecha).reversed());
        return filtradas;
    }

    private List<Venta> resultadosEnOrdenVisible() {
        List<Venta> ordenadas = new ArrayList<>(tabla.getRowCount());
        for (int filaVista = 0; filaVista < tabla.getRowCount(); filaVista++) {
            int filaModelo = tabla.convertRowIndexToModel(filaVista);
            if (filaModelo >= 0 && filaModelo < resultados.size()) {
                ordenadas.add(resultados.get(filaModelo));
            }
        }
        return ordenadas;
    }

    private void exportarPdf() {
        JFileChooser selector = new JFileChooser();
        selector.setDialogTitle("Guardar reporte PDF");
        selector.setSelectedFile(new File("reporte-ventas.pdf"));
        selector.setFileFilter(new FileNameExtensionFilter("Documento PDF (*.pdf)", "pdf"));
        if (selector.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File destino = selector.getSelectedFile();
        if (!destino.getName().toLowerCase(Formatos.LOCALE_MX).endsWith(".pdf")) {
            destino = new File(destino.getParentFile(), destino.getName() + ".pdf");
        }
        if (destino.exists() && JOptionPane.showConfirmDialog(this,
                "El archivo ya existe. ¿Deseas reemplazarlo?", "Confirmar reemplazo",
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE) != JOptionPane.YES_OPTION) {
            return;
        }

        List<Venta> filasPdf = List.copyOf(resultadosEnOrdenVisible());
        Path rutaDestino = destino.toPath();
        String periodoSeleccionado = (String) cmbPeriodo.getSelectedItem();
        String filtroDescripcion = descripcionFiltro();
        String zonaSeleccionada = (String) cmbZona.getSelectedItem();
        String asesorSeleccionado = (String) cmbAsesor.getSelectedItem();

        btnPdf.setEnabled(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));

        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                ReportePdf.generar(filasPdf, rutaDestino, periodoSeleccionado,
                        filtroDescripcion, zonaSeleccionada, asesorSeleccionado);
                return null;
            }

            @Override
            protected void done() {
                btnPdf.setEnabled(true);
                setCursor(Cursor.getDefaultCursor());
                try {
                    get();
                    JOptionPane.showMessageDialog(PanelReportes.this,
                            "Reporte guardado en:\n" + rutaDestino.toAbsolutePath(),
                            "PDF generado", JOptionPane.INFORMATION_MESSAGE);
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException ex) {
                    Throwable causa = ex.getCause() != null ? ex.getCause() : ex;
                    RegistroErrores.registrarError("Exportar reporte PDF", causa);
                    JOptionPane.showMessageDialog(PanelReportes.this,
                            "No se pudo generar el PDF:\n" + causa.getMessage(),
                            "Error al generar reporte", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private String descripcionFiltro() {
        String tipo = (String) cmbTipoFiltro.getSelectedItem();
        Object valor = "Por cliente".equals(tipo)
                ? txtBuscarCliente.getText().trim()
                : cmbValorFiltro.getSelectedItem();
        return "Todas las ventas".equals(tipo) || valor == null || TODOS.equals(valor)
                ? tipo : tipo.substring("Por ".length()) + ": " + valor;
    }
}
