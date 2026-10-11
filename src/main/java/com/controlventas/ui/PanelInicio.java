package com.controlventas.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.DayOfWeek;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;

import com.controlventas.model.Cliente;
import com.controlventas.model.Producto;
import com.controlventas.model.Venta;

/** Portada con un resumen visual de los datos que ya administra la aplicación. */
public class PanelInicio extends JPanel {
    private static final Locale LOCALE_MX = Locale.forLanguageTag("es-MX");
    private static final NumberFormat MONEDA = NumberFormat.getCurrencyInstance(LOCALE_MX);
    private static final DecimalFormat CANTIDAD = new DecimalFormat("#,##0.##");
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final List<Venta> ventas;
    private final List<Cliente> clientes;
    private final Runnable alConsultarClientes;
    private final JLabel ventasDia = new JLabel();
    private final JLabel ventasSemana = new JLabel();
    private final JLabel ventasMes = new JLabel();
    private final JLabel productoMasVendido = new JLabel();
    private final JLabel conteoClientes = new JLabel();
    private final GraficaProductos grafica = new GraficaProductos();
    private final Font fuenteValorTarjeta = new Font("Segoe UI", Font.BOLD, 18);
    private final DefaultTableModel modeloVentas = new DefaultTableModel(
            new Object[]{"Fecha", "Cliente", "Producto", "Cantidad", "Total"}, 0) {
        @Override
        public boolean isCellEditable(int fila, int columna) {
            return false;
        }
    };

    public PanelInicio(List<Venta> ventas, List<Cliente> clientes, Runnable alConsultarClientes) {
        this.ventas = ventas;
        this.clientes = clientes;
        this.alConsultarClientes = alConsultarClientes;

        setLayout(new BorderLayout());
        setBackground(Estilo.FONDO);

        JPanel contenido = new JPanel();
        contenido.setLayout(new BoxLayout(contenido, BoxLayout.Y_AXIS));
        contenido.setBackground(Estilo.FONDO);
        contenido.setBorder(BorderFactory.createEmptyBorder(22, 32, 30, 32));

        contenido.add(crearTituloSeccion("Resumen de ventas"));
        contenido.add(Box.createVerticalStrut(12));
        contenido.add(crearResumen());
        contenido.add(Box.createVerticalStrut(20));
        contenido.add(crearPanelCentral());
        contenido.add(Box.createVerticalStrut(20));
        contenido.add(crearCatalogo());
        contenido.add(Box.createVerticalStrut(20));
        contenido.add(crearVentasRecientes());
        contenido.add(Box.createVerticalStrut(14));
        contenido.add(crearClientes());

        JScrollPane scroll = new JScrollPane(contenido);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(Estilo.FONDO);
        scroll.getVerticalScrollBar().setUnitIncrement(18);
        add(scroll, BorderLayout.CENTER);
        refrescar();
    }

    public void refrescar() {
        BigDecimal totalDia = BigDecimal.ZERO;
        BigDecimal totalSemana = BigDecimal.ZERO;
        BigDecimal totalMes = BigDecimal.ZERO;
        Map<Producto, BigDecimal> volumenPorProducto = new EnumMap<>(Producto.class);
        for (Producto producto : Producto.values()) {
            volumenPorProducto.put(producto, BigDecimal.ZERO);
        }

        LocalDate hoy = LocalDate.now();
        LocalDate inicioSemana = hoy.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        for (Venta venta : ventas) {
            BigDecimal toneladas = venta.toneladas();
            volumenPorProducto.merge(venta.producto(), toneladas, BigDecimal::add);
            if (venta.fecha().isEqual(hoy)) {
                totalDia = totalDia.add(venta.total());
            }
            if (!venta.fecha().isBefore(inicioSemana) && !venta.fecha().isAfter(hoy)) {
                totalSemana = totalSemana.add(venta.total());
            }
            if (venta.fecha().getYear() == hoy.getYear()
                    && venta.fecha().getMonth() == hoy.getMonth()) {
                totalMes = totalMes.add(venta.total());
            }
        }

        Producto masVendido = null;
        BigDecimal mayorVolumen = BigDecimal.ZERO;
        for (Producto producto : Producto.values()) {
            BigDecimal cantidad = volumenPorProducto.get(producto);
            if (cantidad.compareTo(mayorVolumen) > 0) {
                mayorVolumen = cantidad;
                masVendido = producto;
            }
        }

        ventasDia.setText(MONEDA.format(totalDia));
        ventasSemana.setText(MONEDA.format(totalSemana));
        ventasMes.setText(MONEDA.format(totalMes));
        productoMasVendido.setText(masVendido == null ? "Sin ventas" : masVendido.toString());
        conteoClientes.setText(clientes.size()
                + (clientes.size() == 1 ? " cliente registrado." : " clientes registrados."));
        grafica.setVolumenes(volumenPorProducto);
        actualizarVentasRecientes();
        revalidate();
        repaint();
    }

    private JPanel crearResumen() {
        JPanel tarjetas = new JPanel(new java.awt.GridLayout(1, 4, 12, 12));
        tarjetas.setOpaque(false);
        tarjetas.add(crearTarjeta("Ventas del día", ventasDia));
        tarjetas.add(crearTarjeta("Ventas de la semana", ventasSemana));
        tarjetas.add(crearTarjeta("Ventas del mes", ventasMes));
        tarjetas.add(crearTarjeta("Producto más vendido", productoMasVendido));
        tarjetas.setAlignmentX(LEFT_ALIGNMENT);
        return tarjetas;
    }

    private JPanel crearPanelCentral() {
        JPanel graficaProductos = crearGrafica();
        graficaProductos.setAlignmentX(LEFT_ALIGNMENT);
        graficaProductos.setPreferredSize(new Dimension(900, 265));
        return graficaProductos;
    }

    private JPanel crearGrafica() {
        JPanel tarjeta = tarjeta();
        tarjeta.setLayout(new BorderLayout(0, 10));
        tarjeta.add(crearTituloSeccion("Ventas por producto"), BorderLayout.NORTH);
        grafica.setPreferredSize(new Dimension(900, 190));
        tarjeta.add(grafica, BorderLayout.CENTER);
        return tarjeta;
    }

    private JPanel crearCatalogo() {
        JPanel seccion = new JPanel(new BorderLayout(0, 10));
        seccion.setOpaque(false);
        seccion.setAlignmentX(LEFT_ALIGNMENT);
        seccion.add(crearTituloSeccion("Catálogo de productos"), BorderLayout.NORTH);

        JPanel productos = new JPanel(new java.awt.GridLayout(1, Producto.values().length, 10, 0));
        productos.setOpaque(false);
        for (Producto producto : Producto.values()) {
            JPanel item = tarjeta();
            item.setLayout(new BorderLayout(0, 8));
            JLabel marca = new JLabel("PRODUCTO");
            marca.setForeground(Estilo.VERDE);
            marca.setFont(new Font("Segoe UI", Font.BOLD, 10));
            JLabel nombre = new JLabel(producto.toString());
            nombre.setFont(new Font("Segoe UI", Font.PLAIN, 14));
            item.add(marca, BorderLayout.NORTH);
            item.add(nombre, BorderLayout.CENTER);
            productos.add(item);
        }
        seccion.add(productos, BorderLayout.CENTER);
        return seccion;
    }

    private JPanel crearVentasRecientes() {
        JPanel tarjeta = tarjeta();
        tarjeta.setLayout(new BorderLayout(0, 10));
        tarjeta.add(crearTituloSeccion("Ventas recientes"), BorderLayout.NORTH);

        JTable tabla = new JTable(modeloVentas);
        tabla.setRowHeight(32);
        tabla.setFillsViewportHeight(true);
        tabla.setAutoCreateRowSorter(true);
        tabla.getTableHeader().setReorderingAllowed(false);
        JScrollPane scroll = new JScrollPane(tabla);
        scroll.setBorder(BorderFactory.createLineBorder(Estilo.BORDE));
        tarjeta.add(scroll, BorderLayout.CENTER);
        tarjeta.setPreferredSize(new Dimension(900, 220));
        tarjeta.setAlignmentX(LEFT_ALIGNMENT);
        return tarjeta;
    }

    private JPanel crearClientes() {
        JPanel tarjeta = tarjeta();
        tarjeta.setLayout(new BorderLayout(14, 0));
        JPanel textos = new JPanel(new BorderLayout(0, 5));
        textos.setOpaque(false);
        JLabel titulo = new JLabel("Clientes");
        titulo.setFont(new Font("Georgia", Font.BOLD, 19));
        conteoClientes.setForeground(Estilo.TEXTO_SECUNDARIO);
        textos.add(titulo, BorderLayout.NORTH);
        textos.add(conteoClientes, BorderLayout.CENTER);
        tarjeta.add(textos, BorderLayout.CENTER);

        JButton consultar = new JButton("Consultar clientes");
        consultar.setFocusPainted(false);
        consultar.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        consultar.setVerticalAlignment(javax.swing.SwingConstants.CENTER);
        consultar.addActionListener(e -> alConsultarClientes.run());
        tarjeta.add(consultar, BorderLayout.EAST);
        tarjeta.setAlignmentX(LEFT_ALIGNMENT);
        return tarjeta;
    }

    private JPanel crearTarjeta(String titulo, JLabel valor) {
        JPanel tarjeta = tarjeta();
        tarjeta.setLayout(new java.awt.GridLayout(2, 1, 0, 7));
        tarjeta.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Estilo.BORDE),
                BorderFactory.createEmptyBorder(13, 15, 13, 15)));
        JLabel etiqueta = new JLabel(titulo);
        etiqueta.setForeground(Estilo.TEXTO_SECUNDARIO);
        etiqueta.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        valor.setFont(fuenteValorTarjeta);
        valor.setForeground(Estilo.TEXTO);
        valor.setVerticalAlignment(JLabel.CENTER);
        valor.setToolTipText(valor.getText());
        valor.addPropertyChangeListener("text",
                evento -> ajustarTamanoValor(valor));
        valor.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent evento) {
                ajustarTamanoValor(valor);
            }
        });
        tarjeta.add(etiqueta);
        tarjeta.add(valor);
        tarjeta.setPreferredSize(new Dimension(170, 102));
        return tarjeta;
    }

    private void ajustarTamanoValor(JLabel valor) {
        int disponible = Math.max(40, valor.getWidth() - valor.getInsets().left - valor.getInsets().right);
        int tamano = fuenteValorTarjeta.getSize();
        while (tamano > 9
                && valor.getFontMetrics(fuenteValorTarjeta.deriveFont((float) tamano))
                        .stringWidth(valor.getText()) > disponible) {
            tamano--;
        }
        valor.setFont(fuenteValorTarjeta.deriveFont((float) tamano));
        valor.setToolTipText(valor.getText());
    }

    private JPanel crearTituloSeccion(String titulo) {
        JPanel panel = new JPanel(new BorderLayout(0, 4));
        panel.setOpaque(false);
        JLabel nombre = new JLabel(titulo);
        nombre.setFont(new Font("Georgia", Font.BOLD, 18));
        nombre.setForeground(Estilo.VERDE_OSCURO);
        panel.add(nombre, BorderLayout.NORTH);
        return panel;
    }

    private JPanel tarjeta() {
        JPanel tarjeta = new JPanel();
        tarjeta.setBackground(Color.WHITE);
        tarjeta.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Estilo.BORDE),
                BorderFactory.createEmptyBorder(16, 16, 16, 16)));
        return tarjeta;
    }

    private void actualizarVentasRecientes() {
        modeloVentas.setRowCount(0);
        List<Venta> recientes = new ArrayList<>(ventas);
        java.util.Collections.reverse(recientes);
        recientes.sort(Comparator.comparing(Venta::fecha).reversed());
        int limite = Math.min(8, recientes.size());
        for (int i = 0; i < limite; i++) {
            Venta venta = recientes.get(i);
            modeloVentas.addRow(new Object[]{
                    FECHA.format(venta.fecha()),
                    venta.cliente().toString(),
                    venta.producto().toString(),
                    CANTIDAD.format(venta.cantidad()) + " " + venta.unidadCantidad(),
                    MONEDA.format(venta.total())
            });
        }
    }

    private static class GraficaProductos extends JPanel {
        private Map<Producto, BigDecimal> volumenes = Map.of();

        private GraficaProductos() {
            setOpaque(false);
        }

        private void setVolumenes(Map<Producto, BigDecimal> volumenes) {
            this.volumenes = new EnumMap<>(volumenes);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setFont(new Font("Segoe UI", Font.PLAIN, 12));

            BigDecimal maximo = volumenes.values().stream()
                    .max(BigDecimal::compareTo).orElse(BigDecimal.ZERO);
            int altoFila = Math.max(28, (getHeight() - 12) / Math.max(1, Producto.values().length));
            int xBarra = Math.min(190, Math.max(140, getWidth() / 4));
            int anchoEtiqueta = 74;
            int anchoDisponible = Math.max(1, getWidth() - xBarra - anchoEtiqueta - 12);

            for (int i = 0; i < Producto.values().length; i++) {
                Producto producto = Producto.values()[i];
                BigDecimal cantidad = volumenes.getOrDefault(producto, BigDecimal.ZERO);
                int y = 8 + i * altoFila;
                int ancho = maximo.signum() == 0 ? 0
                        : (int) (anchoDisponible * cantidad.doubleValue() / maximo.doubleValue());

                g.setColor(Estilo.TEXTO);
                g.drawString(producto.toString(), 0, y + 15);
                g.setColor(new Color(235, 240, 232));
                g.fillRoundRect(xBarra, y + 3, anchoDisponible, 12, 8, 8);
                if (ancho > 0) {
                    g.setColor(Estilo.VERDE);
                    g.fillRoundRect(xBarra, y + 3, ancho, 12, 8, 8);
                }
                g.setColor(Estilo.TEXTO_SECUNDARIO);
                String valor = CANTIDAD.format(cantidad) + " Tn";
                int anchoTexto = g.getFontMetrics().stringWidth(valor);
                g.drawString(valor, getWidth() - anchoTexto, y + 14);
            }
            g.dispose();
        }
    }
}
