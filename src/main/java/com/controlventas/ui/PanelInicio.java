package com.controlventas.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.ContainerAdapter;
import java.awt.event.ContainerEvent;
import java.awt.event.MouseWheelListener;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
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
import javax.swing.SwingUtilities;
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
    private final PanelNuevaVenta panelNuevaVenta;
    private final JScrollPane scrollInicio;
    private final JPanel formularioVenta;
    private final JLabel ventasDia = new JLabel();
    private final JLabel ventasMes = new JLabel();
    private final JLabel ventasTotal = new JLabel();
    private final JLabel conteoClientes = new JLabel();
    private final GraficaProductos grafica = new GraficaProductos();
    private final Font fuenteValorTarjeta = new Font("Segoe UI", Font.BOLD, 18);
    private final DefaultTableModel modeloVentas = new DefaultTableModel(
            new Object[]{"Número de recibo", "Fecha", "Cliente", "Producto", "Cantidad", "Total"}, 0) {
        @Override
        public boolean isCellEditable(int fila, int columna) {
            return false;
        }
    };

    public PanelInicio(List<Venta> ventas, List<Cliente> clientes, Runnable alConsultarClientes,
                       PanelNuevaVenta panelNuevaVenta) {
        this.ventas = ventas;
        this.clientes = clientes;
        this.alConsultarClientes = alConsultarClientes;
        this.panelNuevaVenta = panelNuevaVenta;

        setLayout(new BorderLayout());
        setBackground(Estilo.FONDO);

        JPanel contenido = new JPanel();
        contenido.setLayout(new BoxLayout(contenido, BoxLayout.Y_AXIS));
        contenido.setBackground(Estilo.FONDO);
        contenido.setBorder(BorderFactory.createEmptyBorder(22, 32, 30, 32));

        formularioVenta = crearFormularioVenta();
        contenido.add(formularioVenta);
        contenido.add(Box.createVerticalStrut(20));
        contenido.add(crearTituloResumen());
        contenido.add(Box.createVerticalStrut(12));
        contenido.add(crearResumen());
        contenido.add(Box.createVerticalStrut(20));
        contenido.add(crearPanelCentral());
        contenido.add(Box.createVerticalStrut(20));
        contenido.add(crearVentasRecientes());
        contenido.add(Box.createVerticalStrut(14));
        contenido.add(crearClientes());

        scrollInicio = new JScrollPane(contenido);
        scrollInicio.setBorder(null);
        scrollInicio.getViewport().setBackground(Estilo.FONDO);
        scrollInicio.getVerticalScrollBar().setUnitIncrement(18);
        add(scrollInicio, BorderLayout.CENTER);
        instalarRuedaEnTodaLaPantalla(contenido);
        refrescarContenido();
    }

    public void refrescar() {
        refrescarContenido();
    }

    public void mostrarFormularioVenta() {
        panelNuevaVenta.refrescarClienteSeleccionado();
        SwingUtilities.invokeLater(() -> scrollInicio.getViewport()
                .scrollRectToVisible(formularioVenta.getBounds()));
    }

    private JPanel crearFormularioVenta() {
        JPanel seccion = tarjeta();
        seccion.setLayout(new BorderLayout(0, 10));
        seccion.add(crearTituloSeccion("Registrar nueva venta"), BorderLayout.NORTH);
        seccion.add(panelNuevaVenta, BorderLayout.CENTER);
        seccion.setAlignmentX(LEFT_ALIGNMENT);
        return seccion;
    }

    private JLabel crearTituloResumen() {
        JLabel titulo = new JLabel("Resumen de ventas", JLabel.CENTER);
        titulo.setFont(new Font("Georgia", Font.BOLD, 18));
        titulo.setForeground(Estilo.AZUL_OSCURO);
        titulo.setAlignmentX(LEFT_ALIGNMENT);
        return titulo;
    }

    private void instalarRuedaEnTodaLaPantalla(Component componente) {
        MouseWheelListener desplazarPantalla = evento -> {
            JScrollPane destino = scrollInicio;
            int incremento = destino.getVerticalScrollBar().getUnitIncrement(evento.getWheelRotation());
            destino.getVerticalScrollBar().setValue(
                    destino.getVerticalScrollBar().getValue()
                            + evento.getWheelRotation() * incremento * 3);
            evento.consume();
        };
        instalarRueda(componente, desplazarPantalla);
    }

    private void instalarRueda(Component componente, MouseWheelListener desplazarPantalla) {
        componente.addMouseWheelListener(desplazarPantalla);
        if (componente instanceof Container contenedor) {
            contenedor.addContainerListener(new ContainerAdapter() {
                @Override
                public void componentAdded(ContainerEvent evento) {
                    instalarRueda(evento.getChild(), desplazarPantalla);
                }
            });
            for (Component hijo : contenedor.getComponents()) {
                instalarRueda(hijo, desplazarPantalla);
            }
        }
    }

    private void refrescarContenido() {
        BigDecimal totalDia = BigDecimal.ZERO;
        BigDecimal totalMes = BigDecimal.ZERO;
        BigDecimal totalAcumulado = BigDecimal.ZERO;
        Map<Producto, BigDecimal> volumenPorProducto = new EnumMap<>(Producto.class);
        for (Producto producto : Producto.values()) {
            volumenPorProducto.put(producto, BigDecimal.ZERO);
        }

        LocalDate hoy = LocalDate.now();
        for (Venta venta : ventas) {
            BigDecimal toneladas = venta.toneladas();
            volumenPorProducto.merge(venta.producto(), toneladas, BigDecimal::add);
            totalAcumulado = totalAcumulado.add(venta.total());
            if (venta.fecha().isEqual(hoy)) {
                totalDia = totalDia.add(venta.total());
            }
            if (venta.fecha().getYear() == hoy.getYear()
                    && venta.fecha().getMonth() == hoy.getMonth()) {
                totalMes = totalMes.add(venta.total());
            }
        }

        ventasDia.setText(MONEDA.format(totalDia));
        ventasMes.setText(MONEDA.format(totalMes));
        ventasTotal.setText(MONEDA.format(totalAcumulado));
        conteoClientes.setText(clientes.size()
                + (clientes.size() == 1 ? " cliente registrado." : " clientes registrados."));
        grafica.setVolumenes(volumenPorProducto);
        actualizarVentasRecientes();
        revalidate();
        repaint();
    }

    private JPanel crearResumen() {
        JPanel tarjetas = new JPanel(new java.awt.GridLayout(1, 3, 12, 12));
        tarjetas.setOpaque(false);
        tarjetas.add(crearTarjeta("Ventas del día", ventasDia));
        tarjetas.add(crearTarjeta("Ventas del mes", ventasMes));
        tarjetas.add(crearTarjeta("Venta total", ventasTotal));
        tarjetas.setAlignmentX(LEFT_ALIGNMENT);
        return tarjetas;
    }

    private JPanel crearPanelCentral() {
        JPanel centro = new JPanel(new java.awt.GridLayout(1, 2, 14, 0));
        centro.setOpaque(false);
        centro.setAlignmentX(LEFT_ALIGNMENT);
        centro.setPreferredSize(new Dimension(900, 270));
        centro.setMaximumSize(new Dimension(Integer.MAX_VALUE, 270));
        centro.add(crearGrafica());
        centro.add(crearCatalogo());
        return centro;
    }

    private JPanel crearGrafica() {
        JPanel tarjeta = tarjeta();
        tarjeta.setLayout(new BorderLayout(0, 10));
        tarjeta.add(crearTituloSeccion("Ventas por producto"), BorderLayout.NORTH);
        grafica.setPreferredSize(new Dimension(500, 205));
        tarjeta.add(grafica, BorderLayout.CENTER);
        return tarjeta;
    }

    private JPanel crearCatalogo() {
        JPanel seccion = tarjeta();
        seccion.setLayout(new BorderLayout(0, 10));
        seccion.add(crearTituloSeccion("Productos disponibles"), BorderLayout.NORTH);

        JPanel productos = new JPanel(new java.awt.GridLayout(Producto.values().length, 1, 0, 7));
        productos.setOpaque(false);
        for (Producto producto : Producto.values()) {
            JLabel nombre = new JLabel(producto.toString());
            nombre.setOpaque(true);
            nombre.setBackground(new Color(232, 240, 250));
            nombre.setForeground(Estilo.TEXTO);
            nombre.setFont(new Font("Segoe UI", Font.PLAIN, 13));
            nombre.setBorder(BorderFactory.createEmptyBorder(7, 10, 7, 10));
            productos.add(nombre);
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
        Estilo.estilizarEncabezadoTabla(tabla);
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
        nombre.setForeground(Estilo.AZUL_OSCURO);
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

    private static final int MAX_VENTAS_RECIENTES = 8;

    private void actualizarVentasRecientes() {
        modeloVentas.setRowCount(0);
        List<Venta> recientes = new ArrayList<>(MAX_VENTAS_RECIENTES + 1);
        for (int i = ventas.size() - 1; i >= 0; i--) {
            Venta venta = ventas.get(i);
            int tamano = recientes.size();
            if (tamano == MAX_VENTAS_RECIENTES
                    && !venta.fecha().isAfter(recientes.get(tamano - 1).fecha())) {
                continue;
            }
            int pos = 0;
            while (pos < tamano && !recientes.get(pos).fecha().isBefore(venta.fecha())) {
                pos++;
            }
            recientes.add(pos, venta);
            if (recientes.size() > MAX_VENTAS_RECIENTES) {
                recientes.remove(MAX_VENTAS_RECIENTES);
            }
        }
        for (Venta venta : recientes) {
            modeloVentas.addRow(new Object[]{
                    venta.numeroRecibo(),
                    FECHA.format(venta.fecha()),
                    venta.cliente().toString(),
                    venta.producto().toString(),
                    CANTIDAD.format(venta.cantidad()) + " " + venta.unidadCantidad(),
                    MONEDA.format(venta.total())
            });
        }
    }

    private static class GraficaProductos extends JPanel {
        private static final Producto[] PRODUCTOS = Producto.values();
        private static final Font FUENTE_ETIQUETA = new Font("Segoe UI", Font.PLAIN, 12);
        private static final Color FONDO_BARRA = new Color(226, 235, 246);

        private Map<Producto, BigDecimal> volumenes = Map.of();
        private BigDecimal maximo = BigDecimal.ZERO;

        private GraficaProductos() {
            setOpaque(false);
        }

        private void setVolumenes(Map<Producto, BigDecimal> volumenes) {
            this.volumenes = new EnumMap<>(volumenes);
            BigDecimal max = BigDecimal.ZERO;
            for (BigDecimal valor : volumenes.values()) {
                if (valor.compareTo(max) > 0) {
                    max = valor;
                }
            }
            this.maximo = max;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setFont(FUENTE_ETIQUETA);

            int altoFila = Math.max(28, (getHeight() - 12) / Math.max(1, PRODUCTOS.length));
            int xBarra = Math.min(190, Math.max(140, getWidth() / 4));
            int anchoEtiqueta = 74;
            int anchoDisponible = Math.max(1, getWidth() - xBarra - anchoEtiqueta - 12);
            double maximoDouble = maximo.doubleValue();

            for (int i = 0; i < PRODUCTOS.length; i++) {
                Producto producto = PRODUCTOS[i];
                BigDecimal cantidad = volumenes.getOrDefault(producto, BigDecimal.ZERO);
                int y = 8 + i * altoFila;
                int ancho = maximo.signum() == 0 ? 0
                        : (int) (anchoDisponible * cantidad.doubleValue() / maximoDouble);

                g.setColor(Estilo.TEXTO);
                g.drawString(producto.toString(), 0, y + 15);
                g.setColor(FONDO_BARRA);
                g.fillRoundRect(xBarra, y + 3, anchoDisponible, 12, 8, 8);
                if (ancho > 0) {
                    g.setColor(Estilo.AZUL);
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
