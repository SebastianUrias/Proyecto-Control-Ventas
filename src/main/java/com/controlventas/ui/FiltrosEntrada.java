package com.controlventas.ui;

import java.math.BigDecimal;
import java.util.regex.Pattern;

import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.text.AbstractDocument;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;

/** Filtros de captura y lectura numérica compartidos entre formularios. */
final class FiltrosEntrada {
    private FiltrosEntrada() {
    }

    static void aplicarFiltroPatron(JTextField campo, Pattern formato) {
        ((AbstractDocument) campo.getDocument()).setDocumentFilter(new DocumentFilter() {
            @Override
            public void insertString(FilterBypass bypass, int offset, String texto, AttributeSet attrs)
                    throws BadLocationException {
                replace(bypass, offset, 0, texto, attrs);
            }

            @Override
            public void replace(FilterBypass bypass, int offset, int longitud, String texto, AttributeSet attrs)
                    throws BadLocationException {
                String actual = bypass.getDocument().getText(0, bypass.getDocument().getLength());
                String insercion = texto == null ? "" : texto;
                String nuevo = actual.substring(0, offset) + insercion
                        + actual.substring(offset + longitud);
                if (formato.matcher(nuevo).matches()) {
                    bypass.replace(offset, longitud, insercion, attrs);
                }
            }
        });
    }

    static void aplicarFiltroAgrupado(JTextField campo, int maxDecimales) {
        ((AbstractDocument) campo.getDocument()).setDocumentFilter(new DocumentFilter() {
            @Override
            public void insertString(FilterBypass bypass, int offset, String texto, AttributeSet attrs)
                    throws BadLocationException {
                replace(bypass, offset, 0, texto, attrs);
            }

            @Override
            public void replace(FilterBypass bypass, int offset, int longitud, String texto,
                                AttributeSet attrs) throws BadLocationException {
                String actual = bypass.getDocument().getText(0, bypass.getDocument().getLength());
                String insercion = texto == null ? "" : texto;
                String nuevo = actual.substring(0, offset) + insercion
                        + actual.substring(offset + longitud);
                String normalizado = normalizarNumeroAgrupado(nuevo, maxDecimales);
                if (normalizado == null) {
                    return;
                }
                int cursorBruto = offset + insercion.length();
                String prefijo = nuevo.substring(0, Math.min(cursorBruto, nuevo.length()));
                int cursor = posicionCursorAgrupado(normalizado, prefijo);
                bypass.replace(0, bypass.getDocument().getLength(), normalizado, attrs);
                SwingUtilities.invokeLater(
                        () -> campo.setCaretPosition(Math.min(cursor, normalizado.length())));
            }
        });
    }

    static String normalizarNumeroAgrupado(String texto, int maxDecimales) {
        StringBuilder entero = new StringBuilder();
        StringBuilder decimales = new StringBuilder();
        boolean puntoDecimal = false;
        for (int i = 0; i < texto.length(); i++) {
            char caracter = texto.charAt(i);
            if (caracter >= '0' && caracter <= '9') {
                if (puntoDecimal) {
                    if (decimales.length() >= maxDecimales) {
                        return null;
                    }
                    decimales.append(caracter);
                } else {
                    entero.append(caracter);
                }
            } else if (caracter == ',') {
                if (puntoDecimal) {
                    return null;
                }
            } else if (caracter == '.' && !puntoDecimal && maxDecimales > 0) {
                puntoDecimal = true;
            } else {
                return null;
            }
        }
        if (entero.length() == 0 && (puntoDecimal || decimales.length() > 0)) {
            entero.append('0');
        }
        StringBuilder resultado = new StringBuilder(entero.length() + decimales.length() + 4);
        for (int i = 0; i < entero.length(); i++) {
            if (i > 0 && (entero.length() - i) % 3 == 0) {
                resultado.append(',');
            }
            resultado.append(entero.charAt(i));
        }
        if (puntoDecimal) {
            resultado.append('.').append(decimales);
        }
        return resultado.toString();
    }

    static BigDecimal leerDecimal(JTextField campo) {
        try {
            String texto = campo.getText().trim().replace(",", "");
            return texto.isEmpty() ? null : new BigDecimal(texto);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static int posicionCursorAgrupado(String textoFormateado, String prefijo) {
        int digitosObjetivo = (int) prefijo.chars().filter(Character::isDigit).count();
        int posicionDecimal = prefijo.indexOf('.');
        int decimalesAntesDelCursor = posicionDecimal < 0 ? -1
                : (int) prefijo.substring(posicionDecimal + 1).chars()
                        .filter(Character::isDigit).count();
        if (decimalesAntesDelCursor == 0) {
            return textoFormateado.indexOf('.') + 1;
        }
        int digitos = 0;
        for (int i = 0; i < textoFormateado.length(); i++) {
            if (Character.isDigit(textoFormateado.charAt(i)) && ++digitos == digitosObjetivo) {
                return i + 1;
            }
        }
        return textoFormateado.length();
    }
}
