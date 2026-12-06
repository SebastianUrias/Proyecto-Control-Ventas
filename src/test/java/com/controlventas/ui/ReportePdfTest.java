package com.controlventas.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.pdfbox.text.TextPosition;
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
            assertTrue(texto.contains("Total Toneladas: 0.3 Tn"));
            assertFalse(texto.contains("Total pagado"));
            assertFalse(texto.contains("Total Pagado"));
        }
    }

    @Test
    void resumenSumaToneladasEnLugarDeTotalPagado(@TempDir Path directorio) throws Exception {
        Venta primera = new Venta("20261008",
                LocalDate.of(2026, 10, 8),
                new Cliente("Ana", "López", ""),
                Producto.AMONIACO,
                Planta.TRINIDAD,
                new BigDecimal("4500"),
                new BigDecimal("300"),
                UnidadCantidad.KG,
                List.of(new Pago(TipoPago.CHEQUE, new BigDecimal("500"))));
        Venta segunda = new Venta("20261009",
                LocalDate.of(2026, 10, 9),
                new Cliente("Luis", "Pérez", ""),
                Producto.UREA,
                Planta.TRINIDAD,
                new BigDecimal("5000"),
                new BigDecimal("1.2"),
                UnidadCantidad.TN,
                List.of(new Pago(TipoPago.TRANSFERENCIA, new BigDecimal("6000"))));
        Path destino = directorio.resolve("resumen-toneladas.pdf");

        ReportePdf.generar(List.of(primera, segunda), destino, "Todas", "Todas las ventas",
                "Guasave", "Gaspar Angulo Cazarez");

        try (var documento = Loader.loadPDF(destino.toFile())) {
            String texto = new PDFTextStripper().getText(documento);
            assertTrue(texto.contains("Ventas: 2"));
            assertTrue(texto.contains("Total vendido:"));
            assertTrue(texto.contains("Total Toneladas: 1.5 Tn"));
            assertFalse(texto.contains("Total pagado"));
            assertFalse(texto.contains("Total Pagado"));
        }
    }

    @Test
    void alineaAsesorALaDerechaDeLaPaginaHorizontal(@TempDir Path directorio) throws Exception {
        Venta venta = new Venta("20261010",
                LocalDate.of(2026, 10, 10),
                new Cliente("Ana", "López", ""),
                Producto.AMONIACO,
                Planta.TRINIDAD,
                new BigDecimal("4500"),
                new BigDecimal("1"),
                UnidadCantidad.TN,
                List.of(new Pago(TipoPago.EFECTIVO, new BigDecimal("4500"))));
        Path destino = directorio.resolve("alineacion.pdf");

        ReportePdf.generar(List.of(venta), destino, "Todas", "Todas las ventas",
                "Guasave", "Gaspar Angulo Cazarez");

        try (var documento = Loader.loadPDF(destino.toFile())) {
            assertEquals(792f, documento.getPage(0).getMediaBox().getWidth(), 1f);
            AtomicReference<Float> xAsesor = new AtomicReference<>();
            PDFTextStripper buscador = new PDFTextStripper() {
                @Override
                protected void writeString(String text, List<TextPosition> textPositions)
                        throws IOException {
                    if (text.contains("Asesor de venta:") && !textPositions.isEmpty()) {
                        xAsesor.set(textPositions.get(0).getXDirAdj());
                    }
                    super.writeString(text, textPositions);
                }
            };
            buscador.getText(documento);
            assertTrue(xAsesor.get() != null && xAsesor.get() > 550f,
                    "Asesor debería ubicarse en el extremo derecho del formato horizontal, x=" + xAsesor.get());
        }
    }

    @Test
    void sanitizaTextoNfdYCaracteresFueraDeWinAnsiSinFallar(@TempDir Path directorio) throws Exception {
        Venta venta = new Venta("20261011",
                LocalDate.of(2026, 10, 11),
                new Cliente("Jos\u0065\u0301", "P\u0065\u0301rez", "\uD83D\uDE80"),
                Producto.UREA,
                Planta.TRINIDAD,
                new BigDecimal("5000"),
                new BigDecimal("1"),
                UnidadCantidad.TN,
                List.of(new Pago(TipoPago.EFECTIVO, new BigDecimal("5000"))));
        Path destino = directorio.resolve("unicode.pdf");

        ReportePdf.generar(List.of(venta), destino, "Todas", "Cliente: \u0141\u00F3d\u017A",
                "Guasave", "Gaspar");

        try (var documento = Loader.loadPDF(destino.toFile())) {
            String texto = new PDFTextStripper().getText(documento);
            assertTrue(texto.contains("JOSÉ PÉREZ") || texto.contains("José Pérez")
                    || texto.contains("JOSÉ"));
        }
    }
}
