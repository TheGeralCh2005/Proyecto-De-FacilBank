package facilbank.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.Locale;

public class Recibo {
    private int idRecibo;
    private String servicio;
    private String empresa;
    private String codigoSuministro;
    private String titular;
    private String periodo;
    private String consumo;
    private BigDecimal monto;
    private LocalDate fechaEmision;
    private LocalDate fechaVencimiento;
    private String estado = "PENDIENTE";
    private Integer idMovimiento;
    private LocalDateTime fechaPago;

    public boolean isPagado() { return "PAGADO".equals(estado); }

    public boolean isVencido() {
        return !isPagado() && fechaVencimiento != null && fechaVencimiento.isBefore(facilbank.util.Reloj.hoy());
    }

    public String getPeriodoLegible() {
        YearMonth ym = YearMonth.parse(periodo);
        String mes = ym.getMonth().getDisplayName(TextStyle.FULL, Locale.forLanguageTag("es-PE"));
        return Character.toUpperCase(mes.charAt(0)) + mes.substring(1) + " " + ym.getYear();
    }

    public int getIdRecibo() { return idRecibo; }
    public void setIdRecibo(int idRecibo) { this.idRecibo = idRecibo; }
    public String getServicio() { return servicio; }
    public void setServicio(String servicio) { this.servicio = servicio; }
    public String getEmpresa() { return empresa; }
    public void setEmpresa(String empresa) { this.empresa = empresa; }
    public String getCodigoSuministro() { return codigoSuministro; }
    public void setCodigoSuministro(String codigoSuministro) { this.codigoSuministro = codigoSuministro; }
    public String getTitular() { return titular; }
    public void setTitular(String titular) { this.titular = titular; }
    public String getPeriodo() { return periodo; }
    public void setPeriodo(String periodo) { this.periodo = periodo; }
    public String getConsumo() { return consumo; }
    public void setConsumo(String consumo) { this.consumo = consumo; }
    public BigDecimal getMonto() { return monto; }
    public void setMonto(BigDecimal monto) { this.monto = monto; }
    public LocalDate getFechaEmision() { return fechaEmision; }
    public void setFechaEmision(LocalDate fechaEmision) { this.fechaEmision = fechaEmision; }
    public LocalDate getFechaVencimiento() { return fechaVencimiento; }
    public void setFechaVencimiento(LocalDate fechaVencimiento) { this.fechaVencimiento = fechaVencimiento; }
    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }
    public Integer getIdMovimiento() { return idMovimiento; }
    public void setIdMovimiento(Integer idMovimiento) { this.idMovimiento = idMovimiento; }
    public LocalDateTime getFechaPago() { return fechaPago; }
    public void setFechaPago(LocalDateTime fechaPago) { this.fechaPago = fechaPago; }
}
