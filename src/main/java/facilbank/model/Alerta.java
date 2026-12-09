package facilbank.model;

public class Alerta {
    private final String nivel;
    private final String titulo;
    private final String detalle;
    private final String referencia;

    public Alerta(String nivel, String titulo, String detalle, String referencia) {
        this.nivel = nivel;
        this.titulo = titulo;
        this.detalle = detalle;
        this.referencia = referencia;
    }

    public String getNivel() { return nivel; }
    public String getTitulo() { return titulo; }
    public String getDetalle() { return detalle; }
    public String getReferencia() { return referencia; }
}
