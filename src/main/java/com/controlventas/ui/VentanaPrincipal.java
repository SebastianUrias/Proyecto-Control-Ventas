package com.controlventas.ui;

import java.util.ArrayList;
import java.util.List;

import javax.swing.JFrame;
import javax.swing.JTabbedPane;

import com.controlventas.model.Cliente;
import com.controlventas.model.Venta;

public class VentanaPrincipal extends JFrame {
    private final List<Cliente> clientes = new ArrayList<>();
    private final List<Venta> ventas = new ArrayList<>();

    public VentanaPrincipal() {
        super("Control de Ventas");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1100, 700);
        setLocationRelativeTo(null);
        setExtendedState(JFrame.MAXIMIZED_BOTH);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Nueva venta", new PanelNuevaVenta(clientes, ventas::add));
        tabs.addTab("Consultar cliente", new PanelConsultar(ventas));
        add(tabs);
    }
}
