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
import javax.swing.JPanel;

import com.controlventas.datos.RepositorioSqlite;
import com.controlventas.model.Cliente;
import com.controlventas.model.Venta;

public class VentanaPrincipal extends JFrame {
    private final List<Cliente> clientes;
    private final List<Venta> ventas;
    private final JPanel contenido = new JPanel(new BorderLayout());
    private final JPanel vistas = new JPanel(new CardLayout());
    private final Map<String, JButton> botonesNavegacion = new LinkedHashMap<>();
    private final PanelInicio panelInicio;
    private final PanelNuevaVenta nuevaVenta;
    private final PanelClientes panelClientes;
    private final PanelReportes panelReportes;
    private final PanelEliminarVenta eliminarVenta;
    private JPanel avisoRespaldo;

    public VentanaPrincipal(RepositorioSqlite repositorio) {
        super("Control de Ventas");
        clientes = repositorio.cargarClientes();
        ventas = repositorio.cargarVentas();

        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1180, 780);
        setLocationRelativeTo(null);
        setExtendedState(JFrame.MAXIMIZED_BOTH);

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
                    Cliente creado = panelClientes.agregarCliente();
                    mostrarVista("inicio");
                    return creado;
                }, numeroRecibo -> PanelNuevaVenta.numeroReciboRegistrado(ventas, numeroRecibo));

        eliminarVenta = new PanelEliminarVenta(ventas, venta -> {
            repositorio.eliminarVenta(venta);
            ventas.removeIf(v -> v == venta);
        });

        panelReportes = new PanelReportes(ventas);
        panelInicio = new PanelInicio(ventas, clientes, () -> mostrarVista("clientes"), nuevaVenta);
        vistas.add(panelInicio, "inicio");
        vistas.add(panelClientes, "clientes");
        vistas.add(panelReportes, "reportes");
        vistas.add(eliminarVenta, "eliminar");
        mostrarVista("inicio");
    }

    /** Muestra un aviso discreto en la parte inferior cuando el respaldo diario falla. */
    public void mostrarAvisoRespaldo(String mensaje) {
        if (avisoRespaldo != null) {
            contenido.remove(avisoRespaldo);
        }
        JPanel banner = new JPanel(new BorderLayout(12, 0));
        banner.setBackground(new Color(255, 243, 205));
        banner.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(218, 179, 89)),
                BorderFactory.createEmptyBorder(8, 20, 8, 20)));

        JLabel texto = new JLabel(mensaje);
        texto.setForeground(new Color(102, 77, 3));
        texto.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        texto.setToolTipText(mensaje);
        banner.add(texto, BorderLayout.CENTER);

        JButton cerrar = new JButton("Entendido");
        cerrar.setFocusPainted(false);
        cerrar.addActionListener(e -> {
            contenido.remove(banner);
            avisoRespaldo = null;
            contenido.revalidate();
            contenido.repaint();
        });
        banner.add(cerrar, BorderLayout.EAST);

        avisoRespaldo = banner;
        contenido.add(banner, BorderLayout.SOUTH);
        contenido.revalidate();
        contenido.repaint();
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
        agregarBotonNavegacion(navegacion, "Eliminar venta", "eliminar");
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
            boolean seleccionado = id.equals(vista);
            boton.setBackground(seleccionado ? Estilo.AMARILLO : Color.WHITE);
            boton.setForeground(Estilo.AZUL_FUERTE);
        });

        switch (vista) {
            case "inicio" -> panelInicio.refrescar();
            case "venta" -> panelInicio.mostrarFormularioVenta();
            case "clientes" -> panelClientes.refrescar();
            case "reportes" -> panelReportes.refrescar();
            case "eliminar" -> eliminarVenta.refrescar();
            default -> {
                // Sin acción adicional.
            }
        }
    }

    private void refrescarPanelInicio() {
        panelInicio.refrescar();
    }
}
