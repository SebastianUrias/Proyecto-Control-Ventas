package com.controlventas.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

public record Venta(LocalDate fecha, Cliente cliente, Producto producto, Planta planta,
                    BigDecimal precioTonelada, BigDecimal kilos, List<Pago> pagos) {
    public Venta {
        Objects.requireNonNull(fecha, "La fecha es obligatoria.");
        Objects.requireNonNull(cliente, "El cliente es obligatorio.");
        Objects.requireNonNull(producto, "El producto es obligatorio.");
        Objects.requireNonNull(planta, "La planta es obligatoria.");
        Objects.requireNonNull(precioTonelada, "El precio por tonelada es obligatorio.");
        Objects.requireNonNull(kilos, "Los kilos son obligatorios.");
        pagos = List.copyOf(Objects.requireNonNull(pagos, "La lista de pagos es obligatoria."));
    }

    public Venta(LocalDate fecha, Cliente cliente, Producto producto, Planta planta,
                 BigDecimal precioTonelada, BigDecimal kilos) {
        this(fecha, cliente, producto, planta, precioTonelada, kilos, List.of());
    }

    public static BigDecimal calcularTotal(BigDecimal precioTonelada, BigDecimal kilos) {
        return precioTonelada.multiply(kilos)
                .divide(BigDecimal.valueOf(1000), 2, RoundingMode.HALF_UP);
    }

    public BigDecimal total() {
        return calcularTotal(precioTonelada, kilos);
    }

    public BigDecimal totalPagado() {
        return pagos.stream()
                .map(Pago::monto)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
