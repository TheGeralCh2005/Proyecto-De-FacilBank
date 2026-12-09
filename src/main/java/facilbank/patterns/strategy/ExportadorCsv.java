package facilbank.patterns.strategy;

import facilbank.model.Reporte;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

public class ExportadorCsv implements ExportadorReporte {

    private static final DateTimeFormatter FECHA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    @Override
    public String formato() { return "csv"; }

    @Override
    public String extension() { return "csv"; }

    @Override
    public String tipoContenido() { return "text/csv; charset=UTF-8"; }

    @Override
    public byte[] exportar(Reporte reporte) {
        StringBuilder texto = new StringBuilder();
        texto.append(escapar("FacilBank - " + reporte.getTitulo())).append('\n');
        texto.append(escapar(reporte.getSubtitulo())).append("\n\n");
        texto.append(String.join(";", reporte.getEncabezados().stream().map(this::escapar).toList()));
        texto.append('\n');
        for (List<Object> fila : reporte.getFilas()) {
            texto.append(String.join(";", fila.stream().map(this::valor).toList())).append('\n');
        }
        return texto.toString().getBytes(StandardCharsets.UTF_8);
    }

    private String valor(Object valor) {
        if (valor == null) return "";
        if (valor instanceof BigDecimal decimal) return String.format(Locale.US, "%.2f", decimal);
        if (valor instanceof LocalDateTime fechaHora) return fechaHora.format(FECHA_HORA);
        if (valor instanceof LocalDate fecha) return fecha.format(FECHA);
        return escapar(valor.toString());
    }

    private String escapar(String texto) {
        if (texto == null) return "";
        String limpio = texto.replace("\"", "\"\"");
        return limpio.contains(";") || limpio.contains("\n") ? "\"" + limpio + "\"" : limpio;
    }
}
