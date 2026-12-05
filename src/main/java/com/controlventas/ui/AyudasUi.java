package com.controlventas.ui;

import java.awt.Component;
import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

import javax.swing.JOptionPane;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

/** Pequeñas utilidades compartidas por las pantallas. */
final class AyudasUi {
    private static final Locale LOCALE_MX = Locale.forLanguageTag("es-MX");
    private static final Pattern MARCAS_DIACRITICAS = Pattern.compile("\\p{M}+");
    private static final Pattern ESPACIOS = Pattern.compile("\\s+");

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

    /** Colapsa espacios repetidos y recorta extremos. */
    static String normalizarEspacios(String texto) {
        if (texto == null || texto.isEmpty()) {
            return "";
        }
        return ESPACIOS.matcher(texto.trim()).replaceAll(" ");
    }

    /** Texto sin tildes, en minúsculas y con espacios normalizados, para comparar y buscar. */
    static String clave(String texto) {
        if (texto == null || texto.isEmpty()) {
            return "";
        }
        String sinAcentos = MARCAS_DIACRITICAS.matcher(
                Normalizer.normalize(texto, Normalizer.Form.NFD)).replaceAll("");
        return normalizarEspacios(sinAcentos).toLowerCase(LOCALE_MX);
    }
}
