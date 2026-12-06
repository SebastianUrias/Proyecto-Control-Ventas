package com.controlventas.ui;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Comparator;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;

/** Ordenadores tipados para columnas mostradas como texto formateado en las tablas. */
final class OrdenadoresTabla {
    private static final Pattern SOLO_DIGITOS = Pattern.compile("[0-9]+");
    private static final Pattern NUMERO_DECIMAL = Pattern.compile("-?[0-9]+(?:\\.[0-9]+)?");
    private static final BigDecimal MIL = BigDecimal.valueOf(1000);

    private OrdenadoresTabla() {
    }

    static TableRowSorter<DefaultTableModel> paraReportes(DefaultTableModel modelo) {
        TableRowSorter<DefaultTableModel> sorter = new TableRowSorter<>(modelo);
        sorter.setComparator(0, comparadorRecibo());
        sorter.setComparator(1, comparadorFechaTabla());
        sorter.setComparator(5, comparadorCantidadToneladas());
        sorter.setComparator(6, comparadorMoneda());
        sorter.setComparator(7, comparadorMoneda());
        return sorter;
    }

    static TableRowSorter<DefaultTableModel> paraVentasRecientes(DefaultTableModel modelo) {
        TableRowSorter<DefaultTableModel> sorter = new TableRowSorter<>(modelo);
        sorter.setComparator(0, comparadorRecibo());
        sorter.setComparator(1, comparadorFechaTabla());
        sorter.setComparator(4, comparadorCantidadToneladas());
        sorter.setComparator(5, comparadorMoneda());
        return sorter;
    }

    static Comparator<Object> comparadorRecibo() {
        return (o1, o2) -> {
            String s1 = texto(o1);
            String s2 = texto(o2);
            if (SOLO_DIGITOS.matcher(s1).matches() && SOLO_DIGITOS.matcher(s2).matches()) {
                return new BigInteger(s1).compareTo(new BigInteger(s2));
            }
            return s1.compareToIgnoreCase(s2);
        };
    }

    static Comparator<Object> comparadorFechaTabla() {
        return Comparator.comparing(OrdenadoresTabla::parsearFechaTabla);
    }

    static Comparator<Object> comparadorMoneda() {
        return Comparator.comparing(OrdenadoresTabla::extraerNumero);
    }

    static Comparator<Object> comparadorCantidadToneladas() {
        return Comparator.comparing(OrdenadoresTabla::extraerToneladas);
    }

    private static LocalDate parsearFechaTabla(Object valor) {
        String texto = texto(valor);
        if (texto.isEmpty()) {
            return LocalDate.MIN;
        }
        try {
            return LocalDate.parse(texto, Formatos.FECHA_TABLA);
        } catch (DateTimeParseException e) {
            return LocalDate.MIN;
        }
    }

    private static BigDecimal extraerToneladas(Object valor) {
        BigDecimal cantidad = extraerNumero(valor);
        String minusculas = texto(valor).toLowerCase(Locale.ROOT);
        if (minusculas.endsWith("kg") || minusculas.contains(" kg")) {
            return cantidad.divide(MIL);
        }
        return cantidad;
    }

    private static BigDecimal extraerNumero(Object valor) {
        String limpio = texto(valor).replace(",", "");
        Matcher matcher = NUMERO_DECIMAL.matcher(limpio);
        if (matcher.find()) {
            return new BigDecimal(matcher.group());
        }
        return BigDecimal.ZERO;
    }

    private static String texto(Object valor) {
        return valor == null ? "" : valor.toString().trim();
    }
}
