package com.controlventas.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

import com.controlventas.model.Cliente;
import com.controlventas.model.Venta;

/** Pestaña para agregar, modificar y eliminar clientes. */
public class PanelClientes extends JPanel {
    private final List<Cliente> clientes;
    private final List<Venta> ventas;
    private final Consumer<Cliente> alCrear;
    private final BiConsumer<Cliente, Cliente> alModificar;
    private final Consumer<Cliente> alEliminar;

    private final JTextField txtBuscar = new JTextField(24);
    private final DefaultTableModel modelo = new DefaultTableModel(
            new Object[]{"Cliente", "Teléfono", "Ventas"}, 0) {
        @Override
        public boolean isCellEditable(int fila, int columna) {
            return false;
        }
    };
    private final JTable tabla = new JTable(modelo);
    private final JButton btnAgregar = new JButton("Agregar cliente");
    private final JButton btnModificar = new JButton("Modificar");
    private final JButton btnEliminar = new JButton("Eliminar");
    private final JLabel lblResumen = new JLabel(" ");
    private final List<Cliente> filas = new ArrayList<>();   // el cliente de cada fila de la tabla

    /**
     * @param alCrear     guarda un cliente nuevo
     * @param alModificar recibe (cliente existente, cliente con los datos nuevos) y aplica el cambio
     * @param alEliminar  elimina el cliente
     */
    public PanelClientes(List<Cliente> clientes, List<Venta> ventas, Consumer<Cliente> alCrear,
                         BiConsumer<Cliente, Cliente> alModificar, Consumer<Cliente> alEliminar) {
        this.clientes = clientes;
        this.ventas = ventas;
        this.alCrear = alCrear;
        this.alModificar = alModificar;
        this.alEliminar = alEliminar;

        setLayout(new BorderLayout(16, 16));
        setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));

        JPanel barra = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 4));
        barra.add(new JLabel("Buscar:"));
        barra.add(txtBuscar);
        barra.add(btnAgregar);
        barra.add(btnModificar);
        barra.add(btnEliminar);
        add(barra, BorderLayout.NORTH);

        tabla.setRowHeight(34);
        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabla.getTableHeader().setReorderingAllowed(false);
        Estilo.estilizarEncabezadoTabla(tabla);
        Color fondoPendiente = new Color(255, 246, 220);
        Color textoPendiente = new Color(130, 82, 0);
        DefaultTableCellRenderer renderizador = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable tabla, Object valor,
                    boolean seleccionado, boolean tieneFoco, int filaVista, int columnaVista) {
                super.getTableCellRendererComponent(tabla, valor, seleccionado, tieneFoco,
                        filaVista, columnaVista);
                int filaModelo = tabla.convertRowIndexToModel(filaVista);
                boolean telefonoPendiente = filas.get(filaModelo).telefono().isBlank();
                if (seleccionado) {
                    setBackground(tabla.getSelectionBackground());
                    setForeground(tabla.getSelectionForeground());
                } else if (telefonoPendiente) {
                    setBackground(fondoPendiente);
                    setForeground(textoPendiente);
                } else {
                    setBackground(tabla.getBackground());
                    setForeground(tabla.getForeground());
                }
                return this;
            }
        };
        for (int columna = 0; columna < tabla.getColumnCount(); columna++) {
            tabla.getColumnModel().getColumn(columna).setCellRenderer(renderizador);
        }
        JScrollPane scroll = new JScrollPane(tabla);
        scroll.setPreferredSize(new Dimension(600, 300));
        add(scroll, BorderLayout.CENTER);
        add(lblResumen, BorderLayout.SOUTH);

        txtBuscar.getDocument().addDocumentListener(AyudasUi.escuchar(this::refrescar));
        tabla.getSelectionModel().addListSelectionListener(e -> actualizarBotones());
        tabla.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent evento) {
                if (evento.getClickCount() == 2) {
                    modificar();
                }
            }
        });
        btnAgregar.addActionListener(e -> agregar());
        btnModificar.addActionListener(e -> modificar());
        btnEliminar.addActionListener(e -> eliminar());

        refrescarContenido();
    }

    /** Vuelve a leer la lista de clientes (hay que llamarlo si cambió desde otra pestaña). */
    public void refrescar() {
        refrescarContenido();
    }

    private void refrescarContenido() {
        Cliente seleccionado = clienteSeleccionado();
        String filtro = AyudasUi.clave(txtBuscar.getText());
        Map<Cliente, Long> ventasPorCliente = contarVentasPorCliente();

        record FilaCliente(Cliente cliente, String clave) {}
        List<FilaCliente> visibles = new ArrayList<>(clientes.size());
        long pendientesTelefono = 0;
        for (Cliente cliente : clientes) {
            if (cliente.telefono().isBlank()) {
                pendientesTelefono++;
            }
            String clave = AyudasUi.clave(cliente.toString());
            if (filtro.isEmpty() || clave.contains(filtro) || cliente.telefono().contains(filtro)) {
                visibles.add(new FilaCliente(cliente, clave));
            }
        }
        visibles.sort(Comparator.comparing(FilaCliente::clave));

        filas.clear();
        modelo.setRowCount(0);
        for (FilaCliente fila : visibles) {
            Cliente cliente = fila.cliente();
            filas.add(cliente);
            boolean telefonoPendiente = cliente.telefono().isBlank();
            modelo.addRow(new Object[]{
                    (telefonoPendiente ? "● " : "") + cliente,
                    telefonoPendiente ? "Sin teléfono" : cliente.telefono(),
                    ventasPorCliente.getOrDefault(cliente, 0L)
            });
        }

        if (seleccionado != null) {
            seleccionar(seleccionado);
        }
        lblResumen.setText(clientes.size() + " cliente(s)"
                + (filtro.isEmpty() ? "" : " — mostrando " + filas.size())
                + (pendientesTelefono == 0 ? "" : "    ● " + pendientesTelefono
                        + (pendientesTelefono == 1
                                ? " cliente pendiente de teléfono"
                                : " clientes pendientes de teléfono")));
        actualizarBotones();
    }

    private Map<Cliente, Long> contarVentasPorCliente() {
        Map<Cliente, Long> conteo = new HashMap<>();
        for (Venta venta : ventas) {
            conteo.merge(venta.cliente(), 1L, Long::sum);
        }
        return conteo;
    }

    private void agregar() {
        agregarCliente();
    }

    Cliente agregarCliente() {
        DialogoNuevoCliente dialogo = new DialogoNuevoCliente(
                SwingUtilities.getWindowAncestor(this), clientes, alCrear);
        dialogo.setVisible(true);
        Cliente nuevo = dialogo.clienteCreado();
        refrescar();
        if (nuevo != null) {
            seleccionar(nuevo);
        }
        return nuevo;
    }

    private void modificar() {
        Cliente cliente = clienteSeleccionado();
        if (cliente == null) {
            return;
        }
        DialogoNuevoCliente dialogo = new DialogoNuevoCliente(
                SwingUtilities.getWindowAncestor(this), clientes, cliente,
                propuesto -> alModificar.accept(cliente, propuesto));
        dialogo.setVisible(true);
        refrescar();
        seleccionar(cliente);
    }

    private void eliminar() {
        Cliente cliente = clienteSeleccionado();
        if (cliente == null) {
            return;
        }
        long cantidadVentas = contarVentas(cliente);
        if (cantidadVentas > 0) {
            JOptionPane.showMessageDialog(this,
                    cliente + " tiene " + cantidadVentas + " venta(s) registradas.\n"
                            + "Para eliminarlo, primero elimina esas ventas en la pestaña \"Eliminar venta\".",
                    "No se puede eliminar", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (!AyudasUi.confirmarEliminacion(this,
                "¿Eliminar al cliente " + cliente + "?\n\nEsta acción no se puede deshacer.",
                "Eliminar cliente")) {
            return;
        }
        try {
            alEliminar.accept(cliente);
        } catch (RuntimeException e) {
            JOptionPane.showMessageDialog(this,
                    "No se pudo eliminar el cliente.\n" + e.getMessage(),
                    "Error al eliminar", JOptionPane.ERROR_MESSAGE);
            return;
        }
        refrescar();
    }

    private long contarVentas(Cliente cliente) {
        return ventas.stream().filter(v -> v.cliente() == cliente || v.cliente().equals(cliente)).count();
    }

    private Cliente clienteSeleccionado() {
        int fila = tabla.getSelectedRow();
        return fila >= 0 && fila < filas.size() ? filas.get(fila) : null;
    }

    private void seleccionar(Cliente cliente) {
        for (int i = 0; i < filas.size(); i++) {
            if (filas.get(i) == cliente) {
                tabla.setRowSelectionInterval(i, i);
                tabla.scrollRectToVisible(tabla.getCellRect(i, 0, true));
                return;
            }
        }
    }

    private void actualizarBotones() {
        boolean haySeleccion = clienteSeleccionado() != null;
        btnModificar.setEnabled(haySeleccion);
        btnEliminar.setEnabled(haySeleccion);
    }
}
