package com.controlventas.ui;

import java.awt.Component;
import java.text.Normalizer;
import java.util.Locale;

import javax.swing.JOptionPane;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

/** Pequeñas utilidades compartidas por las pantallas. */
final class AyudasUi {
    private static final Locale LOCALE_MX = Locale.forLanguageTag("es-MX");

    private AyudasUi() {
    }

    static DocumentListener escuchar(Runnable accion) {
        return new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                accion.run();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                accion.run();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                accion.run();
            }
        };
    }

    /** Pide confirmación para borrar. El botón marcado por defecto es "Cancelar". */
    static boolean confirmarEliminacion(Component padre, String mensaje, String titulo) {
        int respuesta = JOptionPane.showOptionDialog(padre, mensaje, titulo,
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE, null,
                new Object[]{"Sí, eliminar", "Cancelar"}, "Cancelar");
        return respuesta == 0;
    }

    /** Texto sin tildes, en minúsculas y con espacios normalizados, para comparar y buscar. */
    static String clave(String texto) {
        String sinAcentos = Normalizer.normalize(texto, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return sinAcentos.trim().replaceAll("\\s+", " ").toLowerCase(LOCALE_MX);
    }
}
