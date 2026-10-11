package com.controlventas.ui;

import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;

final class FechaInputFilter extends DocumentFilter {
    private final JTextField campo;

    FechaInputFilter(JTextField campo) {
        this.campo = campo;
    }

    @Override
    public void insertString(FilterBypass bypass, int offset, String texto, AttributeSet atributos)
            throws BadLocationException {
        replace(bypass, offset, 0, texto, atributos);
    }

    @Override
    public void remove(FilterBypass bypass, int offset, int longitud) throws BadLocationException {
        String actual = bypass.getDocument().getText(0, bypass.getDocument().getLength());
        String eliminado = actual.substring(offset, offset + longitud);
        if (eliminado.indexOf('-') >= 0 && eliminado.chars().noneMatch(Character::isDigit)) {
            int posicion = campo.getCaretPosition();
            if (posicion == offset + longitud && offset > 0) {
                offset--;
                longitud++;
            } else if (posicion == offset && offset + longitud < actual.length()) {
                longitud++;
            }
        }
        replace(bypass, offset, longitud, "", null);
    }

    @Override
    public void replace(FilterBypass bypass, int offset, int longitud, String texto,
                        AttributeSet atributos) throws BadLocationException {
        String actual = bypass.getDocument().getText(0, bypass.getDocument().getLength());
        String insercion = texto == null ? "" : texto;
        int cursorBruto = offset + insercion.length();
        String nuevo = actual.substring(0, offset) + insercion + actual.substring(offset + longitud);
        String formateado = formatear(nuevo);
        int cursor = formatear(nuevo.substring(0, Math.min(cursorBruto, nuevo.length()))).length();

        bypass.replace(0, bypass.getDocument().getLength(), formateado, atributos);
        SwingUtilities.invokeLater(() -> campo.setCaretPosition(Math.min(cursor, formateado.length())));
    }

    static String formatear(String texto) {
        String[] partes = {"", "", ""};
        int parte = 0;
        boolean separadorDia = false;
        boolean separadorMes = false;

        for (int i = 0; i < texto.length(); i++) {
            char caracter = texto.charAt(i);
            if (caracter == '-' || caracter == '/') {
                if (parte == 0 && !partes[0].isEmpty()) {
                    parte = 1;
                    separadorDia = true;
                } else if (parte == 1 && !partes[1].isEmpty()) {
                    parte = 2;
                    separadorMes = true;
                }
                continue;
            }
            if (caracter < '0' || caracter > '9') {
                continue;
            }

            while (parte < 2 && partes[parte].length() == 2) {
                parte++;
                if (parte == 1) {
                    separadorDia = true;
                } else {
                    separadorMes = true;
                }
            }
            if (partes[parte].length() < (parte == 2 ? 4 : 2)) {
                partes[parte] += caracter;
                if (parte < 2 && partes[parte].length() == 2) {
                    parte++;
                    if (parte == 1) {
                        separadorDia = true;
                    } else {
                        separadorMes = true;
                    }
                }
            }
        }

        StringBuilder resultado = new StringBuilder(10);
        resultado.append(partes[0]);
        if (separadorDia) {
            resultado.append('-').append(partes[1]);
        }
        if (separadorMes) {
            resultado.append('-').append(partes[2]);
        }
        return resultado.toString();
    }
}
