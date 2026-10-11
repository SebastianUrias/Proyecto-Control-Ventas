package com.controlventas.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;

import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.text.AbstractDocument;
import javax.swing.text.BadLocationException;

import org.junit.jupiter.api.Test;

class FechaInputFilterTest {
    @Test
    void insertaSeparadoresYLimitaLaFechaAOchoDigitos() throws Exception {
        JTextField[] campo = new JTextField[1];
        SwingUtilities.invokeAndWait(() -> {
            campo[0] = new JTextField();
            ((AbstractDocument) campo[0].getDocument()).setDocumentFilter(new FechaInputFilter(campo[0]));
        });

        escribir(campo[0], "10");
        assertEquals("10-", campo[0].getText());

        escribir(campo[0], "01");
        assertEquals("10-01-", campo[0].getText());

        escribir(campo[0], "2026");
        assertEquals("10-01-2026", campo[0].getText());

        escribir(campo[0], "999");
        assertEquals("10-01-2026", campo[0].getText());
    }

    @Test
    void admiteDiaYMesDeUnDigitoCuandoSeEscribenLosSeparadores() throws Exception {
        JTextField[] campo = new JTextField[1];
        SwingUtilities.invokeAndWait(() -> {
            campo[0] = new JTextField();
            ((AbstractDocument) campo[0].getDocument()).setDocumentFilter(new FechaInputFilter(campo[0]));
        });

        escribir(campo[0], "1-1-2026");

        assertEquals("1-1-2026", campo[0].getText());
    }

    @Test
    void completaElAnioDeDosDigitosSinAlterarElAnioCompleto() {
        assertEquals("10-10-2025", FechaInputFilter.completarAnioCorto("10-10-25"));
        assertEquals("10-10-2026", FechaInputFilter.completarAnioCorto("10-10-2026"));
    }

    @Test
    void completaDiaMesYAnioEnFormatoNumerico() {
        assertEquals("01-03-2026", FechaInputFilter.completarFecha("1-3-26"));
        assertEquals("10-10-2025", FechaInputFilter.completarFecha("10-10-2025"));
    }

    @Test
    void conservaElFormatoNumericoAlVolverAEditarLaFecha() {
        assertEquals("01-03-2026", FechaInputFilter.prepararEdicion("01-03-2026"));
    }

    private static void escribir(JTextField campo, String texto) throws Exception {
        for (char caracter : texto.toCharArray()) {
            SwingUtilities.invokeAndWait(() -> {
                try {
                    campo.getDocument().insertString(campo.getCaretPosition(),
                            String.valueOf(caracter), null);
                } catch (BadLocationException e) {
                    throw new AssertionError(e);
                }
            });
            SwingUtilities.invokeAndWait(() -> { });
        }
    }
}
