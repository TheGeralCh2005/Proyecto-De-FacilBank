package facilbank.model;

import java.math.BigDecimal;

public class ValorEtiqueta {
    private final String etiqueta;
    private final BigDecimal valor;

    public ValorEtiqueta(String etiqueta, BigDecimal valor) {
        this.etiqueta = etiqueta;
        this.valor = valor;
    }

    public String getEtiqueta() { return etiqueta; }
    public BigDecimal getValor() { return valor; }
}
