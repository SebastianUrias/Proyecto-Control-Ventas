package com.controlventas.ui;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

import com.controlventas.model.Pago;
import com.controlventas.model.TipoPago;
import com.controlventas.model.Venta;

/** Formateadores compartidos y seguros para uso concurrente en la interfaz y generación de PDF. */
final class Formatos {
    static final Locale LOCALE_MX = Locale.forLanguageTag("es-MX");
    static final DateTimeFormatter FECHA_TABLA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    static final DateTimeFormatter FECHA_ENTRADA = DateTimeFormatter.ofPattern("dd-MM-yyyy");

    private static final ThreadLocal<NumberFormat> MONEDA = ThreadLocal.withInitial(
            () -> NumberFormat.getCurrencyInstance(LOCALE_MX));
    private static final ThreadLocal<DecimalFormat> CANTIDAD = ThreadLocal.withInitial(
            () -> new DecimalFormat("#,##0.##", DecimalFormatSymbols.getInstance(LOCALE_MX)));

    private Formatos() {
    }

    static String moneda(BigDecimal monto) {
        return MONEDA.get().format(monto == null ? BigDecimal.ZERO : monto);
    }

    static String cantidad(BigDecimal valor) {
        return CANTIDAD.get().format(valor == null ? BigDecimal.ZERO : valor);
    }

    static String toneladas(BigDecimal valor) {
        BigDecimal seguro = valor == null ? BigDecimal.ZERO : valor;
        return seguro.stripTrailingZeros().toPlainString() + " Tn";
    }

    static String fechaTabla(LocalDate fecha) {
        return FECHA_TABLA.format(fecha);
    }

    static String fechaEntrada(LocalDate fecha) {
        return FECHA_ENTRADA.format(fecha);
    }

    static String cantidadConUnidad(Venta venta) {
        return cantidad(venta.cantidad()) + " " + venta.unidadCantidad();
    }

    static String metodosDePago(List<Pago> pagos) {
        if (pagos == null || pagos.isEmpty()) {
            return "Sin pago";
        }
        return pagos.stream()
                .map(Pago::tipo)
                .map(TipoPago::toString)
                .distinct()
                .collect(Collectors.joining(", "));
    }

    static String resumenPagos(List<Pago> pagos) {
        if (pagos == null || pagos.isEmpty()) {
            return "Sin pagos";
        }
        return pagos.stream()
                .map(pago -> pago.tipo() + ": " + moneda(pago.monto()))
                .collect(Collectors.joining(", "));
    }
}
