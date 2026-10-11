package com.controlventas.ui;

import java.awt.Component;
import java.util.List;
import java.util.function.Consumer;

import javax.swing.JFrame;
import javax.swing.JTabbedPane;

import com.controlventas.datos.RepositorioSqlite;
import com.controlventas.model.Cliente;
import com.controlventas.model.Venta;

public class VentanaPrincipal extends JFrame {
    private final List<Cliente> clientes;
    private final List<Venta> ventas;

    public VentanaPrincipal(RepositorioSqlite repositorio) {
        super("Control de Ventas");
        // Las listas en memoria se llenan desde la base y se mantienen al día:
        // primero se cambia la base y solo si salió bien se cambia la lista.
        clientes = repositorio.cargarClientes();
        ventas = repositorio.cargarVentas();

        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1100, 700);
        setLocationRelativeTo(null);
        setExtendedState(JFrame.MAXIMIZED_BOTH);

        Consumer<Cliente> crearCliente = cliente -> {
            repositorio.guardarCliente(cliente);
            clientes.add(cliente);
        };

        PanelNuevaVenta nuevaVenta = new PanelNuevaVenta(clientes,
                venta -> {
                    repositorio.guardarVenta(venta);
                    ventas.add(venta);
                });

        PanelClientes panelClientes = new PanelClientes(clientes, ventas, crearCliente,
                (existente, propuesto) -> repositorio.modificarCliente(existente,
                        propuesto.nombre(), propuesto.apellidoPaterno(),
                        propuesto.apellidoMaterno(), propuesto.telefono()),
                cliente -> {
                    repositorio.eliminarCliente(cliente);
                    clientes.removeIf(c -> c == cliente);
                });

        PanelEliminarVenta eliminarVenta = new PanelEliminarVenta(ventas, venta -> {
            repositorio.eliminarVenta(venta);
            ventas.removeIf(v -> v == venta);
        });

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Nueva venta", nuevaVenta);
        tabs.addTab("Clientes", panelClientes);
        tabs.addTab("Reportes", new PanelReportes(ventas));
        tabs.addTab("Eliminar venta", eliminarVenta);
        // Al entrar a una pestaña se vuelve a leer lo que pudo cambiar en otra.
        tabs.addChangeListener(e -> {
            Component activa = tabs.getSelectedComponent();
            if (activa == nuevaVenta) {
                nuevaVenta.refrescarClienteSeleccionado();
            } else if (activa == panelClientes) {
                panelClientes.refrescar();
            } else if (activa == eliminarVenta) {
                eliminarVenta.refrescar();
            }
        });
        add(tabs);
    }
}
