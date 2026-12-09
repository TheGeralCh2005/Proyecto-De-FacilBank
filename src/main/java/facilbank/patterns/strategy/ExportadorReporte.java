package facilbank.patterns.strategy;

import facilbank.model.Reporte;

public interface ExportadorReporte {
    String formato();
    String extension();
    String tipoContenido();
    byte[] exportar(Reporte reporte);
}
