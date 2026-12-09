package facilbank.patterns.strategy;

import facilbank.model.Reporte;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

public class ExportadorExcel implements ExportadorReporte {

    private static final DateTimeFormatter FECHA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    @Override
    public String formato() { return "excel"; }

    @Override
    public String extension() { return "xlsx"; }

    @Override
    public String tipoContenido() {
        return "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
    }

    @Override
    public byte[] exportar(Reporte reporte) {
        try (Workbook libro = new XSSFWorkbook(); ByteArrayOutputStream salida = new ByteArrayOutputStream()) {
            Sheet hoja = libro.createSheet("Reporte");
            int columnas = reporte.getEncabezados().size();
            escribirCabecera(libro, hoja, reporte, columnas);
            escribirFilas(libro, hoja, reporte);
            ajustarHoja(hoja, reporte, columnas);
            libro.write(salida);
            return salida.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo generar el archivo de Excel", e);
        }
    }

    private void escribirCabecera(Workbook libro, Sheet hoja, Reporte reporte, int columnas) {
        Cell celdaTitulo = hoja.createRow(0).createCell(0);
        celdaTitulo.setCellValue("FacilBank - " + reporte.getTitulo());
        celdaTitulo.setCellStyle(estiloTitulo(libro));

        Cell celdaSubtitulo = hoja.createRow(1).createCell(0);
        celdaSubtitulo.setCellValue(reporte.getSubtitulo() == null ? "" : reporte.getSubtitulo());
        celdaSubtitulo.setCellStyle(estiloSubtitulo(libro));

        if (columnas > 1) {
            hoja.addMergedRegion(new CellRangeAddress(0, 0, 0, columnas - 1));
            hoja.addMergedRegion(new CellRangeAddress(1, 1, 0, columnas - 1));
        }

        CellStyle estiloEncabezado = estiloEncabezado(libro);
        Row encabezado = hoja.createRow(3);
        for (int i = 0; i < columnas; i++) {
            Cell celda = encabezado.createCell(i);
            celda.setCellValue(reporte.getEncabezados().get(i));
            celda.setCellStyle(estiloEncabezado);
        }
    }

    private void escribirFilas(Workbook libro, Sheet hoja, Reporte reporte) {
        CellStyle estiloMoneda = estiloMoneda(libro);
        CellStyle estiloTexto = estiloTexto(libro);
        int numeroFila = 4;
        for (List<Object> fila : reporte.getFilas()) {
            Row filaExcel = hoja.createRow(numeroFila++);
            for (int i = 0; i < fila.size(); i++) {
                escribirCelda(filaExcel.createCell(i), fila.get(i), estiloMoneda, estiloTexto);
            }
        }
    }

    private void escribirCelda(Cell celda, Object valor, CellStyle estiloMoneda, CellStyle estiloTexto) {
        celda.setCellStyle(estiloTexto);
        if (valor instanceof BigDecimal decimal) {
            celda.setCellValue(decimal.doubleValue());
            celda.setCellStyle(estiloMoneda);
        } else if (valor instanceof Number numero) {
            celda.setCellValue(numero.doubleValue());
        } else if (valor instanceof LocalDateTime fechaHora) {
            celda.setCellValue(fechaHora.format(FECHA_HORA));
        } else if (valor instanceof LocalDate fecha) {
            celda.setCellValue(fecha.format(FECHA));
        } else {
            celda.setCellValue(valor == null ? "" : valor.toString());
        }
    }

    private void ajustarHoja(Sheet hoja, Reporte reporte, int columnas) {
        for (int i = 0; i < columnas; i++) {
            hoja.autoSizeColumn(i);
            hoja.setColumnWidth(i, Math.min(hoja.getColumnWidth(i) + 1200, 12000));
        }
        hoja.createFreezePane(0, 4);
        if (!reporte.getFilas().isEmpty()) {
            hoja.setAutoFilter(new CellRangeAddress(3, 3 + reporte.getFilas().size(), 0, columnas - 1));
        }
    }

    private CellStyle estiloTitulo(Workbook libro) {
        CellStyle estilo = libro.createCellStyle();
        Font fuente = libro.createFont();
        fuente.setBold(true);
        fuente.setFontHeightInPoints((short) 14);
        fuente.setColor(IndexedColors.WHITE.getIndex());
        estilo.setFont(fuente);
        estilo.setFillForegroundColor(IndexedColors.DARK_TEAL.getIndex());
        estilo.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        estilo.setAlignment(HorizontalAlignment.LEFT);
        estilo.setVerticalAlignment(VerticalAlignment.CENTER);
        return estilo;
    }

    private CellStyle estiloSubtitulo(Workbook libro) {
        CellStyle estilo = libro.createCellStyle();
        Font fuente = libro.createFont();
        fuente.setItalic(true);
        fuente.setColor(IndexedColors.GREY_50_PERCENT.getIndex());
        estilo.setFont(fuente);
        return estilo;
    }

    private CellStyle estiloEncabezado(Workbook libro) {
        CellStyle estilo = libro.createCellStyle();
        Font fuente = libro.createFont();
        fuente.setBold(true);
        fuente.setColor(IndexedColors.WHITE.getIndex());
        estilo.setFont(fuente);
        estilo.setFillForegroundColor(IndexedColors.TEAL.getIndex());
        estilo.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        bordes(estilo);
        return estilo;
    }

    private CellStyle estiloTexto(Workbook libro) {
        CellStyle estilo = libro.createCellStyle();
        bordes(estilo);
        return estilo;
    }

    private CellStyle estiloMoneda(Workbook libro) {
        CellStyle estilo = libro.createCellStyle();
        estilo.setDataFormat(libro.createDataFormat().getFormat("#,##0.00"));
        bordes(estilo);
        return estilo;
    }

    private void bordes(CellStyle estilo) {
        estilo.setBorderBottom(BorderStyle.THIN);
        estilo.setBorderTop(BorderStyle.THIN);
        estilo.setBorderLeft(BorderStyle.THIN);
        estilo.setBorderRight(BorderStyle.THIN);
        estilo.setBottomBorderColor(IndexedColors.GREY_25_PERCENT.getIndex());
        estilo.setTopBorderColor(IndexedColors.GREY_25_PERCENT.getIndex());
        estilo.setLeftBorderColor(IndexedColors.GREY_25_PERCENT.getIndex());
        estilo.setRightBorderColor(IndexedColors.GREY_25_PERCENT.getIndex());
    }
}
