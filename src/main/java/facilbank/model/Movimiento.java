package facilbank.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class Movimiento {
    private int idMovimiento;
    private int idCuenta;
    private String numeroCuenta;
    private String tipo;
    private BigDecimal monto;
    private String descripcion;
    private BigDecimal saldoPosterior;
    private String numeroComprobante;
    private Integer idUsuarioRegistra;
    private LocalDateTime fecha;
    private String clienteNombre;
    private String clienteDni;
    private String registradoPor;

    public Movimiento() { }

    public Movimiento(int idCuenta, String tipo, BigDecimal monto, String descripcion) {
        this.idCuenta = idCuenta;
        this.tipo = tipo;
        this.monto = monto;
        this.descripcion = descripcion;
    }

    public boolean isIngreso() {
        return "DEPOSITO".equals(tipo)
                || (descripcion != null && descripcion.startsWith("Transferencia recibida"));
    }

    public String getTipoLegible() {
        switch (tipo) {
            case "DEPOSITO": return "Depósito";
            case "RETIRO": return "Retiro";
            case "TRANSFERENCIA": return "Transferencia";
            case "PAGO_SERVICIO": return "Pago de servicio";
            default: return tipo;
        }
    }

    public BigDecimal getMontoConSigno() {
        return isIngreso() ? monto : monto.negate();
    }

    public int getIdMovimiento() { return idMovimiento; }
    public void setIdMovimiento(int idMovimiento) { this.idMovimiento = idMovimiento; }
    public int getIdCuenta() { return idCuenta; }
    public void setIdCuenta(int idCuenta) { this.idCuenta = idCuenta; }
    public String getNumeroCuenta() { return numeroCuenta; }
    public void setNumeroCuenta(String numeroCuenta) { this.numeroCuenta = numeroCuenta; }
    public String getTipo() { return tipo; }
    public void setTipo(String tipo) { this.tipo = tipo; }
    public BigDecimal getMonto() { return monto; }
    public void setMonto(BigDecimal monto) { this.monto = monto; }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public BigDecimal getSaldoPosterior() { return saldoPosterior; }
    public void setSaldoPosterior(BigDecimal saldoPosterior) { this.saldoPosterior = saldoPosterior; }
    public String getNumeroComprobante() { return numeroComprobante; }
    public void setNumeroComprobante(String numeroComprobante) { this.numeroComprobante = numeroComprobante; }
    public Integer getIdUsuarioRegistra() { return idUsuarioRegistra; }
    public void setIdUsuarioRegistra(Integer idUsuarioRegistra) { this.idUsuarioRegistra = idUsuarioRegistra; }
    public LocalDateTime getFecha() { return fecha; }
    public void setFecha(LocalDateTime fecha) { this.fecha = fecha; }
    public String getClienteNombre() { return clienteNombre; }
    public void setClienteNombre(String clienteNombre) { this.clienteNombre = clienteNombre; }
    public String getClienteDni() { return clienteDni; }
    public void setClienteDni(String clienteDni) { this.clienteDni = clienteDni; }
    public String getRegistradoPor() { return registradoPor; }
    public void setRegistradoPor(String registradoPor) { this.registradoPor = registradoPor; }
}
