package com.controlventas.ui;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.controlventas.model.Cliente;
import com.controlventas.model.Pago;
import com.controlventas.model.Planta;
import com.controlventas.model.Producto;
import com.controlventas.model.TipoPago;
import com.controlventas.model.UnidadCantidad;
import com.controlventas.model.Venta;

class ReportePdfTest {
    @Test
    void generaPdfConLasColumnasSolicitadasYLosMetodosDePago(@TempDir Path directorio) throws Exception {
        Venta venta = new Venta("20261008",
                LocalDate.of(2026, 10, 8),
                new Cliente("Ana", "López", ""),
                Producto.AMONIACO,
                Planta.TRINIDAD,
                new BigDecimal("4500"),
                new BigDecimal("300"),
                UnidadCantidad.KG,
                List.of(
                        new Pago(TipoPago.CHEQUE, new BigDecimal("500")),
                        new Pago(TipoPago.TRANSFERENCIA, new BigDecimal("850"))));
        Path destino = directorio.resolve("reporte.pdf");

        ReportePdf.generar(List.of(venta), destino, "Todas", "Todas las ventas",
                "Guasave", "Gaspar Angulo Cazarez");

        try (var documento = Loader.loadPDF(destino.toFile())) {
            String texto = new PDFTextStripper().getText(documento);
            assertTrue(texto.contains("20261008"));
            assertTrue(texto.contains("Asesor de venta: Gaspar Angulo Cazarez"));
            assertTrue(texto.contains("Zona: Guasave"));
            assertTrue(texto.contains("Fecha"));
            assertTrue(texto.contains("Nombre"));
            assertTrue(texto.contains("Planta"));
            assertTrue(texto.contains("Producto"));
            assertTrue(texto.contains("Cantidad"));
            assertTrue(texto.contains("Precio unitario"));
            assertTrue(texto.contains("Total"));
            assertTrue(texto.contains("Método de pago"));
            assertTrue(texto.contains("0.3 Tn"));
            assertTrue(texto.contains("Cheque, Transferencia"));
        }
    }
}
