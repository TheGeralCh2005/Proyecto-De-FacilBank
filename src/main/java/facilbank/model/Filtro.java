package facilbank.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;

public class Filtro {
    private String texto;
    private String tipo;
    private String nivel;
    private String cuenta;
    private Integer idCliente;
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate desde;
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate hasta;
    private BigDecimal montoMinimo;
    private BigDecimal montoMaximo;
    private int pagina = 1;
    private int tamano = 10;

    public boolean tieneTexto() { return texto != null && !texto.isBlank(); }
    public String getTextoLike() { return "%" + texto.trim().toLowerCase() + "%"; }
    public boolean tieneTipo() { return tipo != null && !tipo.isBlank(); }
    public boolean tieneNivel() { return nivel != null && !nivel.isBlank(); }
    public boolean tieneCuenta() { return cuenta != null && !cuenta.isBlank(); }

    public int getOffset() { return (Math.max(pagina, 1) - 1) * tamano; }

    public String getTexto() { return texto; }
    public void setTexto(String texto) { this.texto = texto; }
    public String getTipo() { return tipo; }
    public void setTipo(String tipo) { this.tipo = tipo; }
    public String getNivel() { return nivel; }
    public void setNivel(String nivel) { this.nivel = nivel; }
    public String getCuenta() { return cuenta; }
    public void setCuenta(String cuenta) { this.cuenta = cuenta; }
    public Integer getIdCliente() { return idCliente; }
    public void setIdCliente(Integer idCliente) { this.idCliente = idCliente; }
    public LocalDate getDesde() { return desde; }
    public void setDesde(LocalDate desde) { this.desde = desde; }
    public LocalDate getHasta() { return hasta; }
    public void setHasta(LocalDate hasta) { this.hasta = hasta; }
    public BigDecimal getMontoMinimo() { return montoMinimo; }
    public void setMontoMinimo(BigDecimal montoMinimo) { this.montoMinimo = montoMinimo; }
    public BigDecimal getMontoMaximo() { return montoMaximo; }
    public void setMontoMaximo(BigDecimal montoMaximo) { this.montoMaximo = montoMaximo; }
    public int getPagina() { return pagina; }
    public void setPagina(int pagina) { this.pagina = Math.max(pagina, 1); }
    public int getTamano() { return tamano; }
    public void setTamano(int tamano) { this.tamano = (tamano < 5 || tamano > 100) ? 10 : tamano; }
}
