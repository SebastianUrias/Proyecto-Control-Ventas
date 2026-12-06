package com.controlventas.ui;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.text.Normalizer;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;

import com.controlventas.model.Venta;

final class ReportePdf {
    private static final Pattern MARCAS_DIACRITICAS = Pattern.compile("\\p{M}+");
    private static final float MARGEN = 36;
    private static final float[] ANCHOS = {80, 66, 95, 90, 70, 60, 80, 74, 105};
    private static final String[] ENCABEZADOS = {
            "Núm. recibo", "Fecha", "Nombre", "Planta", "Producto", "Cantidad",
            "Precio unitario", "Total", "Método de pago"
    };

    private ReportePdf() { }

    static void generar(List<Venta> ventas, Path destino, String periodo, String filtro,
                        String zona, String asesor) throws IOException {
        PDType1Font regular = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
        PDType1Font negrita = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
        Escritor escritor = new Escritor(regular, negrita);
        try (PDDocument documento = new PDDocument()) {
            escritor.documento = documento;
            escritor.nuevaPagina(periodo, filtro, zona, asesor);
            for (Venta venta : ventas) {
                List<String> celdas = List.of(
                        venta.numeroRecibo(),
                        Formatos.fechaTabla(venta.fecha()),
                        venta.cliente().toString(),
                        venta.planta().toString(),
                        venta.producto().toString(),
                        Formatos.toneladas(venta.toneladas()),
                        Formatos.moneda(venta.precioTonelada()) + " / Tn",
                        Formatos.moneda(venta.total()),
                        Formatos.metodosDePago(venta.pagos()));
                escritor.fila(celdas, periodo, filtro, zona, asesor);
            }
            escritor.resumen(ventas, periodo, filtro, zona, asesor);
            escritor.cerrarPagina();
            documento.save(destino.toFile());
        }
    }

    static String sanitizarTexto(String valor, PDType1Font fuente) throws IOException {
        if (valor == null || valor.isEmpty()) {
            return "";
        }
        String normalizado = Normalizer.normalize(valor, Normalizer.Form.NFC)
                .replaceAll("[\\r\\n\\t]+", " ");
        if (esCodificable(normalizado, fuente)) {
            return normalizado;
        }
        StringBuilder limpio = new StringBuilder(normalizado.length());
        int indice = 0;
        while (indice < normalizado.length()) {
            int codigo = normalizado.codePointAt(indice);
            indice += Character.charCount(codigo);
            if (Character.isISOControl(codigo) || Character.getType(codigo) == Character.FORMAT) {
                continue;
            }
            String caracter = new String(Character.toChars(codigo));
            if (esCodificable(caracter, fuente)) {
                limpio.append(caracter);
                continue;
            }
            String sinAcento = MARCAS_DIACRITICAS.matcher(
                    Normalizer.normalize(caracter, Normalizer.Form.NFD)).replaceAll("");
            if (!sinAcento.isEmpty() && esCodificable(sinAcento, fuente)) {
                limpio.append(sinAcento);
            } else {
                limpio.append('?');
            }
        }
        return limpio.toString();
    }

    private static boolean esCodificable(String texto, PDType1Font fuente) throws IOException {
        try {
            fuente.getStringWidth(texto);
            return true;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    private static final class Escritor {
        private final PDType1Font regular;
        private final PDType1Font negrita;
        private PDDocument documento;
        private PDPageContentStream contenido;
        private float y;

        private Escritor(PDType1Font regular, PDType1Font negrita) {
            this.regular = regular;
            this.negrita = negrita;
        }

        private void nuevaPagina(String periodo, String filtro, String zona, String asesor)
                throws IOException {
            cerrarPagina();
            PDPage pagina = new PDPage(new PDRectangle(PDRectangle.LETTER.getHeight(),
                    PDRectangle.LETTER.getWidth()));
            documento.addPage(pagina);
            contenido = new PDPageContentStream(documento, pagina);
            y = pagina.getMediaBox().getHeight() - 38;
            texto("Reporte de ventas", MARGEN, y, negrita, 18);
            y -= 22;
            texto(sanitizarTexto("Periodo: " + periodo, regular), MARGEN, y, regular, 9);
            y -= 14;
            String tipoReporte = sanitizarTexto("Tipo de reporte: " + filtro, regular);
            String etiquetaZona = sanitizarTexto("Zona: " + zona, regular);
            String etiquetaAsesor = sanitizarTexto("Asesor de venta: " + asesor, regular);
            float anchoPagina = pagina.getMediaBox().getWidth();
            float anchoTipo = regular.getStringWidth(tipoReporte) * 9 / 1000;
            float anchoZona = regular.getStringWidth(etiquetaZona) * 9 / 1000;
            float xZona = Math.max(MARGEN + anchoTipo + 14,
                    (anchoPagina - anchoZona) / 2);
            float xAsesor = anchoPagina - MARGEN
                    - regular.getStringWidth(etiquetaAsesor) * 9 / 1000;
            if (xZona + anchoZona + 14 > xAsesor) {
                texto(tipoReporte, MARGEN, y, regular, 9);
                y -= 12;
                texto(etiquetaZona, MARGEN, y, regular, 9);
                texto(etiquetaAsesor, xAsesor, y, regular, 9);
            } else {
                texto(tipoReporte, MARGEN, y, regular, 9);
                texto(etiquetaZona, xZona, y, regular, 9);
                texto(etiquetaAsesor, xAsesor, y, regular, 9);
            }
            y -= 14;
            texto("Generado: " + Formatos.fechaTabla(LocalDate.now()), MARGEN, y, regular, 9);
            y -= 18;
            encabezadoTabla();
        }

        private void encabezadoTabla() throws IOException {
            contenido.setNonStrokingColor(38 / 255f, 70 / 255f, 100 / 255f);
            contenido.addRect(MARGEN, y - 17, suma(ANCHOS), 20);
            contenido.fill();
            contenido.setNonStrokingColor(1f, 1f, 1f);
            float x = MARGEN + 4;
            for (int i = 0; i < ENCABEZADOS.length; i++) {
                texto(ENCABEZADOS[i], x, y - 12, negrita, 8);
                x += ANCHOS[i];
            }
            contenido.setNonStrokingColor(0f, 0f, 0f);
            y -= 23;
        }

        private void fila(List<String> celdas, String periodo, String filtro,
                          String zona, String asesor) throws IOException {
            List<List<String>> lineas = new ArrayList<>();
            int maxLineas = 1;
            for (int i = 0; i < celdas.size(); i++) {
                List<String> ajuste = ajustar(celdas.get(i), regular, 8, ANCHOS[i] - 8);
                lineas.add(ajuste);
                maxLineas = Math.max(maxLineas, ajuste.size());
            }
            float alto = maxLineas * 10 + 5;
            if (y - alto < 43) {
                nuevaPagina(periodo, filtro, zona, asesor);
            }
            float base = y - 10;
            float x = MARGEN + 4;
            for (int i = 0; i < lineas.size(); i++) {
                for (int j = 0; j < lineas.get(i).size(); j++) {
                    texto(lineas.get(i).get(j), x, base - j * 10, regular, 8);
                }
                x += ANCHOS[i];
            }
            y -= alto;
            lineaHorizontal(y, suma(ANCHOS));
        }

        private void resumen(List<Venta> ventas, String periodo, String filtro,
                             String zona, String asesor) throws IOException {
            if (y < 72) {
                nuevaPagina(periodo, filtro, zona, asesor);
            }
            BigDecimal vendido = ventas.stream().map(Venta::total)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal totalToneladas = ventas.stream().map(Venta::toneladas)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            y -= 20;
            texto("Ventas: " + ventas.size(), MARGEN, y, negrita, 10);
            texto("Total vendido: " + Formatos.moneda(vendido), MARGEN + 190, y, negrita, 10);
            texto("Total Toneladas: " + Formatos.toneladas(totalToneladas), MARGEN + 430, y, negrita, 10);
        }

        private List<String> ajustar(String valor, PDType1Font fuente, float tamano, float ancho)
                throws IOException {
            String seguro = sanitizarTexto(valor, fuente);
            List<String> lineas = new ArrayList<>();
            StringBuilder linea = new StringBuilder();
            for (String palabra : seguro.split("\\s+")) {
                String candidata = linea.isEmpty() ? palabra : linea + " " + palabra;
                if (!linea.isEmpty() && fuente.getStringWidth(candidata) * tamano / 1000 > ancho) {
                    lineas.add(linea.toString());
                    linea.setLength(0);
                }
                if (fuente.getStringWidth(palabra) * tamano / 1000 > ancho) {
                    if (!linea.isEmpty()) {
                        lineas.add(linea.toString());
                        linea.setLength(0);
                    }
                    StringBuilder fragmento = new StringBuilder();
                    for (char caracter : palabra.toCharArray()) {
                        if (!fragmento.isEmpty()
                                && fuente.getStringWidth(fragmento.toString() + caracter)
                                        * tamano / 1000 > ancho) {
                            lineas.add(fragmento.toString());
                            fragmento.setLength(0);
                        }
                        fragmento.append(caracter);
                    }
                    linea.append(fragmento);
                } else {
                    if (!linea.isEmpty()) {
                        linea.append(' ');
                    }
                    linea.append(palabra);
                }
            }
            if (!linea.isEmpty()) {
                lineas.add(linea.toString());
            }
            return lineas.isEmpty() ? List.of("") : lineas;
        }

        private void texto(String valor, float x, float y, PDType1Font fuente, float tamano)
                throws IOException {
            String seguro = sanitizarTexto(valor, fuente);
            contenido.beginText();
            contenido.setFont(fuente, tamano);
            contenido.newLineAtOffset(x, y);
            contenido.showText(seguro);
            contenido.endText();
        }

        private void lineaHorizontal(float y, float ancho) throws IOException {
            contenido.setStrokingColor(210 / 255f, 216 / 255f, 222 / 255f);
            contenido.moveTo(MARGEN, y);
            contenido.lineTo(MARGEN + ancho, y);
            contenido.stroke();
        }

        private void cerrarPagina() throws IOException {
            if (contenido != null) {
                contenido.close();
                contenido = null;
            }
        }

        private static float suma(float[] valores) {
            float total = 0;
            for (float valor : valores) {
                total += valor;
            }
            return total;
        }
    }
}
