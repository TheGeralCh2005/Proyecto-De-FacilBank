package facilbank.model;

import java.math.BigDecimal;

public class SerieMensual {
    private final String etiqueta;
    private final BigDecimal ingresos;
    private final BigDecimal egresos;

    public SerieMensual(String etiqueta, BigDecimal ingresos, BigDecimal egresos) {
        this.etiqueta = etiqueta;
        this.ingresos = ingresos;
        this.egresos = egresos;
    }

    public String getEtiqueta() { return etiqueta; }
    public BigDecimal getIngresos() { return ingresos; }
    public BigDecimal getEgresos() { return egresos; }
}
