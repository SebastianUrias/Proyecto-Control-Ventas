package com.controlventas.ui;

import com.controlventas.model.Cliente;
import com.controlventas.model.Venta;

import javax.swing.*;
import java.util.ArrayList;
import java.util.List;

public class VentanaPrincipal extends JFrame {
    private final List<Cliente> clientes = new ArrayList<>(List.of(
            new Cliente("Juan", "Pérez", "López"),
            new Cliente("María", "García", "Ruiz")));
    private final List<Venta> ventas = new ArrayList<>();   // temporal, luego repositorio

    public VentanaPrincipal() {
        super("Control de Ventas");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(900, 600);
        setLocationRelativeTo(null);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Nueva venta", new PanelNuevaVenta(clientes, ventas::add));
        tabs.addTab("Ventas", new JPanel());    // pendiente
        tabs.addTab("Resumen", new JPanel());   // pendiente
        add(tabs);
    }
}