package com.controlventas.ui;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Insets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;

import com.controlventas.datos.RepositorioSqlite;
import com.controlventas.model.Cliente;
import com.controlventas.model.Venta;

public class VentanaPrincipal extends JFrame {
    private final List<Cliente> clientes;
    private final List<Venta> ventas;
    private final JPanel vistas = new JPanel(new CardLayout());
    private final Map<String, JButton> botonesNavegacion = new LinkedHashMap<>();
    private final PanelInicio panelInicio;
    private final PanelNuevaVenta nuevaVenta;
    private final PanelClientes panelClientes;
    private final PanelEliminarVenta eliminarVenta;

    public VentanaPrincipal(RepositorioSqlite repositorio) {
        super("Control de Ventas");
        clientes = repositorio.cargarClientes();
        ventas = repositorio.cargarVentas();

        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1180, 780);
        setLocationRelativeTo(null);
        setExtendedState(JFrame.MAXIMIZED_BOTH);

        JPanel contenido = new JPanel(new BorderLayout());
        contenido.setBackground(Estilo.FONDO);
        contenido.add(crearEncabezado(), BorderLayout.NORTH);
        contenido.add(vistas, BorderLayout.CENTER);
        setContentPane(contenido);

        Consumer<Cliente> crearCliente = cliente -> {
            repositorio.guardarCliente(cliente);
            clientes.add(cliente);
        };

        panelClientes = new PanelClientes(clientes, ventas, crearCliente,
                (existente, propuesto) -> repositorio.modificarCliente(existente,
                        propuesto.nombre(), propuesto.apellidoPaterno(),
                        propuesto.apellidoMaterno(), propuesto.telefono()),
                cliente -> {
                    repositorio.eliminarCliente(cliente);
                    clientes.removeIf(c -> c == cliente);
                });

        nuevaVenta = new PanelNuevaVenta(clientes,
                venta -> {
                    repositorio.guardarVenta(venta);
                    ventas.add(venta);
                    refrescarPanelInicio();
                }, () -> {
                    mostrarVista("clientes");
                    return panelClientes.agregarCliente();
                });

        eliminarVenta = new PanelEliminarVenta(ventas, venta -> {
            repositorio.eliminarVenta(venta);
            ventas.removeIf(v -> v == venta);
        });

        panelInicio = new PanelInicio(ventas, clientes, () -> mostrarVista("clientes"), nuevaVenta);
        vistas.add(panelInicio, "inicio");
        vistas.add(panelClientes, "clientes");
        vistas.add(new PanelReportes(ventas), "reportes");
        vistas.add(eliminarVenta, "eliminar");
        mostrarVista("inicio");
    }

    private JPanel crearEncabezado() {
        JPanel encabezado = new JPanel(new BorderLayout(0, 22));
        encabezado.setBackground(Estilo.AZUL_OSCURO);
        encabezado.setBorder(BorderFactory.createEmptyBorder(14, 34, 24, 34));

        JPanel barra = new JPanel(new BorderLayout());
        barra.setOpaque(false);

        JPanel navegacion = new JPanel(new FlowLayout(FlowLayout.RIGHT, 7, 0));
        navegacion.setOpaque(false);
        agregarBotonNavegacion(navegacion, "Inicio", "inicio");
        agregarMenuVentas(navegacion);
        agregarBotonNavegacion(navegacion, "Clientes", "clientes");
        agregarBotonNavegacion(navegacion, "Reportes", "reportes");
        barra.add(navegacion, BorderLayout.EAST);
        encabezado.add(barra, BorderLayout.NORTH);

        JPanel hero = new JPanel(new BorderLayout());
        hero.setOpaque(false);
        JLabel titulo = new JLabel("Control de ventas");
        titulo.setForeground(Color.WHITE);
        titulo.setFont(new Font("Georgia", Font.BOLD, 36));
        hero.add(titulo, BorderLayout.CENTER);
        encabezado.add(hero, BorderLayout.CENTER);
        return encabezado;
    }

    private void agregarMenuVentas(JPanel barra) {
        JButton boton = new JButton("Venta \u25be");
        boton.setForeground(Estilo.AZUL_FUERTE);
        boton.setBackground(Color.WHITE);
        boton.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        boton.setBorder(BorderFactory.createEmptyBorder(8, 6, 8, 6));
        boton.setMargin(new Insets(0, 0, 0, 0));
        boton.setFocusPainted(false);
        boton.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        boton.setVerticalAlignment(javax.swing.SwingConstants.CENTER);

        JPopupMenu menu = new JPopupMenu();
        JMenuItem nuevaVentaItem = new JMenuItem("Nueva venta");
        nuevaVentaItem.addActionListener(e -> mostrarVista("venta"));
        JMenuItem eliminarVentaItem = new JMenuItem("Eliminar venta");
        eliminarVentaItem.addActionListener(e -> mostrarVista("eliminar"));
        menu.add(nuevaVentaItem);
        menu.add(eliminarVentaItem);
        boton.addActionListener(e -> menu.show(boton, 0, boton.getHeight()));

        botonesNavegacion.put("ventas", boton);
        barra.add(boton);
    }

    private void agregarBotonNavegacion(JPanel barra, String titulo, String vista) {
        JButton boton = new JButton(titulo);
        boton.setForeground(Estilo.AZUL_FUERTE);
        boton.setBackground(Color.WHITE);
        boton.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        boton.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
        boton.setMargin(new Insets(0, 0, 0, 0));
        boton.setFocusPainted(false);
        boton.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        boton.setVerticalAlignment(javax.swing.SwingConstants.CENTER);
        boton.addActionListener(e -> mostrarVista(vista));
        botonesNavegacion.put(vista, boton);
        barra.add(boton);
    }

    private void mostrarVista(String vista) {
        String vistaContenedor = "venta".equals(vista) ? "inicio" : vista;
        ((CardLayout) vistas.getLayout()).show(vistas, vistaContenedor);
        botonesNavegacion.forEach((id, boton) -> {
            boolean seleccionado = id.equals(vista)
                    || id.equals("ventas") && ("venta".equals(vista) || "eliminar".equals(vista));
            boton.setBackground(seleccionado ? Estilo.AMARILLO : Color.WHITE);
            boton.setForeground(Estilo.AZUL_FUERTE);
        });

        switch (vista) {
            case "inicio" -> panelInicio.refrescar();
            case "venta" -> panelInicio.mostrarFormularioVenta();
            case "clientes" -> panelClientes.refrescar();
            case "eliminar" -> eliminarVenta.refrescar();
            default -> {
                // Los reportes consultan la misma lista de ventas en memoria.
            }
        }
    }

    private void refrescarPanelInicio() {
        panelInicio.refrescar();
    }
}
