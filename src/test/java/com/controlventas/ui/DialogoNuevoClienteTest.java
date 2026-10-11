package com.controlventas.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class DialogoNuevoClienteTest {
    @Test
    void normalizaNombreYApellidosEnMayusculas() {
        assertEquals("ANA MARÍA PÉREZ", DialogoNuevoCliente.normalizarNombre("  ana   maría pérez "));
    }
}
