package com.controlventas.ui;

import java.util.List;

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
        // primero se guarda en la base y solo si salió bien se agrega a la lista.
        clientes = repositorio.cargarClientes();
        ventas = repositorio.cargarVentas();

        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1100, 700);
        setLocationRelativeTo(null);
        setExtendedState(JFrame.MAXIMIZED_BOTH);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Nueva venta", new PanelNuevaVenta(clientes,
                venta -> {
                    repositorio.guardarVenta(venta);
                    ventas.add(venta);
                },
                cliente -> {
                    repositorio.guardarCliente(cliente);
                    clientes.add(cliente);
                }));
        tabs.addTab("Reportes", new PanelReportes(ventas));
        add(tabs);
    }
}
