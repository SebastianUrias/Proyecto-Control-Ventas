package com.controlventas.ui;

import java.awt.Component;
import java.awt.Dimension;
import java.awt.event.ActionEvent;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

import javax.swing.AbstractAction;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JList;
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.ListSelectionModel;

import com.controlventas.model.Cliente;

/** Popup de sugerencias de clientes acoplado a un campo de texto. */
final class AutocompletadoCliente {
    private enum OpcionSugerencia {
        AGREGAR_CLIENTE
    }

    private final JTextField campoCliente;
    private final List<Cliente> clientes;
    private final Consumer<Cliente> alSeleccionar;
    private final Supplier<Cliente> alAgregarCliente;
    private final DefaultListModel<Object> modeloSugerencias = new DefaultListModel<>();
    private final JList<Object> listaSugerencias = new JList<>(modeloSugerencias);
    private final JPopupMenu popupSugerencias = new JPopupMenu();
    private boolean activo = true;

    AutocompletadoCliente(JTextField campoCliente, List<Cliente> clientes,
                          Consumer<Cliente> alSeleccionar, Supplier<Cliente> alAgregarCliente) {
        this.campoCliente = campoCliente;
        this.clientes = clientes;
        this.alSeleccionar = alSeleccionar;
        this.alAgregarCliente = alAgregarCliente;
        configurar();
    }

    void setActivo(boolean activo) {
        this.activo = activo;
    }

    void ocultar() {
        popupSugerencias.setVisible(false);
    }

    private void configurar() {
        popupSugerencias.setFocusable(false);
        listaSugerencias.setFocusable(false);
        campoCliente.addFocusListener(new FocusAdapter() {
            @Override
            public void focusLost(FocusEvent evento) {
                popupSugerencias.setVisible(false);
            }
        });
        listaSugerencias.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        listaSugerencias.setFont(Estilo.NORMAL);
        listaSugerencias.setCellRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> lista, Object valor, int indice,
                                                          boolean seleccionado, boolean enfocado) {
                super.getListCellRendererComponent(lista, valor, indice, seleccionado, enfocado);
                if (valor instanceof Cliente cliente) {
                    setText(cliente.toString());
                } else if (valor == OpcionSugerencia.AGREGAR_CLIENTE) {
                    setText("＋ Agregar nuevo cliente...");
                }
                return this;
            }
        });

        JScrollPane scroll = new JScrollPane(listaSugerencias);
        scroll.setBorder(null);
        popupSugerencias.add(scroll);
        listaSugerencias.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent evento) {
                if (evento.getClickCount() == 1) {
                    seleccionarClienteSugerido();
                }
            }
        });

        campoCliente.getInputMap().put(KeyStroke.getKeyStroke("DOWN"), "siguienteSugerencia");
        campoCliente.getActionMap().put("siguienteSugerencia", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent evento) {
                if (popupSugerencias.isVisible() && !modeloSugerencias.isEmpty()) {
                    int siguiente = Math.min(listaSugerencias.getSelectedIndex() + 1,
                            modeloSugerencias.size() - 1);
                    listaSugerencias.setSelectedIndex(siguiente);
                }
            }
        });
        campoCliente.getInputMap().put(KeyStroke.getKeyStroke("UP"), "anteriorSugerencia");
        campoCliente.getActionMap().put("anteriorSugerencia", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent evento) {
                if (popupSugerencias.isVisible() && !modeloSugerencias.isEmpty()) {
                    int anterior = Math.max(listaSugerencias.getSelectedIndex() - 1, 0);
                    listaSugerencias.setSelectedIndex(anterior);
                }
            }
        });
        campoCliente.getInputMap().put(KeyStroke.getKeyStroke("ENTER"), "elegirSugerencia");
        campoCliente.getActionMap().put("elegirSugerencia", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent evento) {
                if (popupSugerencias.isVisible()) {
                    seleccionarClienteSugerido();
                }
            }
        });
        campoCliente.getInputMap().put(KeyStroke.getKeyStroke("ESCAPE"), "cerrarSugerencias");
        campoCliente.getActionMap().put("cerrarSugerencias", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent evento) {
                popupSugerencias.setVisible(false);
            }
        });

        campoCliente.getDocument().addDocumentListener(AyudasUi.escuchar(this::actualizarSugerencias));
    }

    private void actualizarSugerencias() {
        if (!activo) {
            return;
        }
        String prefijo = AyudasUi.clave(campoCliente.getText());
        modeloSugerencias.clear();
        if (prefijo.isEmpty()) {
            popupSugerencias.setVisible(false);
            return;
        }

        clientes.stream()
                .filter(cliente -> AyudasUi.clave(cliente.toString()).startsWith(prefijo))
                .sorted(Comparator.comparing(Cliente::toString, String.CASE_INSENSITIVE_ORDER))
                .forEach(modeloSugerencias::addElement);

        modeloSugerencias.addElement(OpcionSugerencia.AGREGAR_CLIENTE);
        if (!campoCliente.isShowing()) {
            popupSugerencias.setVisible(false);
            return;
        }
        int altoFila = listaSugerencias.getFontMetrics(listaSugerencias.getFont()).getHeight() + 8;
        int alto = Math.min(modeloSugerencias.size(), 6) * altoFila;
        popupSugerencias.setPreferredSize(new Dimension(Math.max(campoCliente.getWidth(), 320), alto));
        popupSugerencias.show(campoCliente, campoCliente.getWidth(), 0);
    }

    private void seleccionarClienteSugerido() {
        Object sugerencia = listaSugerencias.getSelectedValue();
        if (sugerencia == null && modeloSugerencias.size() == 1) {
            sugerencia = modeloSugerencias.getElementAt(0);
        }
        if (sugerencia == OpcionSugerencia.AGREGAR_CLIENTE) {
            popupSugerencias.setVisible(false);
            Cliente nuevo = alAgregarCliente.get();
            if (nuevo != null) {
                alSeleccionar.accept(nuevo);
            } else {
                campoCliente.requestFocusInWindow();
            }
            return;
        }
        if (sugerencia instanceof Cliente cliente) {
            alSeleccionar.accept(cliente);
        }
    }
}
