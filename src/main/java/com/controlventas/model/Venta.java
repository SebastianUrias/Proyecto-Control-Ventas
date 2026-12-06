package com.controlventas.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

public record Venta(String numeroRecibo, LocalDate fecha, Cliente cliente, Producto producto, Planta planta,
                    BigDecimal precioTonelada, BigDecimal cantidad, UnidadCantidad unidadCantidad,
                    List<Pago> pagos) {
    public Venta {
        Objects.requireNonNull(numeroRecibo, "El número de recibo es obligatorio.");
        numeroRecibo = numeroRecibo.trim();
        Objects.requireNonNull(fecha, "La fecha es obligatoria.");
        Objects.requireNonNull(cliente, "El cliente es obligatorio.");
        Objects.requireNonNull(producto, "El producto es obligatorio.");
        Objects.requireNonNull(planta, "La planta es obligatoria.");
        Objects.requireNonNull(precioTonelada, "El precio por tonelada es obligatorio.");
        if (precioTonelada.signum() <= 0) {
            throw new IllegalArgumentException("El precio por tonelada debe ser mayor a cero.");
        }
        Objects.requireNonNull(cantidad, "La cantidad es obligatoria.");
        if (cantidad.signum() <= 0) {
            throw new IllegalArgumentException("La cantidad debe ser mayor a cero.");
        }
        Objects.requireNonNull(unidadCantidad, "La unidad de cantidad es obligatoria.");
        pagos = List.copyOf(Objects.requireNonNull(pagos, "La lista de pagos es obligatoria."));
    }

    public Venta(LocalDate fecha, Cliente cliente, Producto producto, Planta planta,
                 BigDecimal precioTonelada, BigDecimal cantidad, UnidadCantidad unidadCantidad,
                 List<Pago> pagos) {
        this("", fecha, cliente, producto, planta, precioTonelada, cantidad, unidadCantidad, pagos);
    }

    public Venta(LocalDate fecha, Cliente cliente, Producto producto, Planta planta,
                 BigDecimal precioTonelada, BigDecimal kilos, List<Pago> pagos) {
        this(fecha, cliente, producto, planta, precioTonelada, kilos, UnidadCantidad.KG, pagos);
    }

    public Venta(LocalDate fecha, Cliente cliente, Producto producto, Planta planta,
                 BigDecimal precioTonelada, BigDecimal kilos) {
        this(fecha, cliente, producto, planta, precioTonelada, kilos, UnidadCantidad.KG, List.of());
    }

    public static BigDecimal calcularTotal(BigDecimal precioTonelada, BigDecimal cantidad) {
        return calcularTotal(precioTonelada, cantidad, UnidadCantidad.KG);
    }

    public static BigDecimal calcularTotal(BigDecimal precioTonelada, BigDecimal cantidad,
                                          UnidadCantidad unidadCantidad) {
        return precioTonelada.multiply(unidadCantidad.aToneladas(cantidad))
                .setScale(2, RoundingMode.HALF_UP);
    }

    public BigDecimal toneladas() {
        return unidadCantidad.aToneladas(cantidad);
    }

    public BigDecimal total() {
        return calcularTotal(precioTonelada, cantidad, unidadCantidad);
    }

    public BigDecimal totalPagado() {
        return pagos.stream()
                .map(Pago::monto)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
