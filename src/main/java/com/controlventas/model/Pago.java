package com.controlventas.model;

import java.math.BigDecimal;
import java.util.Objects;

public record Pago(TipoPago tipo, BigDecimal monto) {
    public Pago {
        Objects.requireNonNull(tipo, "El tipo de pago es obligatorio.");
        Objects.requireNonNull(monto, "El monto del pago es obligatorio.");
        if (monto.signum() <= 0 || monto.scale() > 2) {
            throw new IllegalArgumentException("El monto debe ser mayor a cero y tener hasta dos decimales.");
        }
    }
}
