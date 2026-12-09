package facilbank.model;

import java.time.LocalDateTime;

public class Solicitud {
    public static final String PENDIENTE = "PENDIENTE";
    public static final String APROBADA = "APROBADA";
    public static final String RECHAZADA = "RECHAZADA";
    public static final String ACTIVA = "ACTIVA";

    private int idSolicitud;
    private String codigo;
    private int idCliente;
    private String tipoCuenta;
    private String estado = PENDIENTE;
    private String motivo;
    private Integer idRevisor;
    private String revisor;
    private Integer idCuenta;
    private String numeroCuenta;
    private LocalDateTime fechaSolicitud;
    private LocalDateTime fechaRevision;
    private LocalDateTime fechaActivacion;
    private Cliente cliente;
    private String reniecNombres;
    private Boolean reniecCoincide;
    private LocalDateTime reniecFecha;

    public boolean isPendiente() { return PENDIENTE.equals(estado); }
    public boolean isAprobada() { return APROBADA.equals(estado); }
    public boolean isRechazada() { return RECHAZADA.equals(estado); }
    public boolean isActiva() { return ACTIVA.equals(estado); }
    public boolean isVerificadaReniec() { return reniecCoincide != null; }
    public boolean isIdentidadConfirmada() { return Boolean.TRUE.equals(reniecCoincide); }

    public String getTipoCuentaLegible() {
        return Estados.CUENTA_CORRIENTE.equals(tipoCuenta) ? "Cuenta corriente" : "Cuenta de ahorro";
    }

    public int getPaso() {
        switch (estado) {
            case APROBADA: return 3;
            case ACTIVA: return 4;
            default: return 2;
        }
    }

    public int getIdSolicitud() { return idSolicitud; }
    public void setIdSolicitud(int idSolicitud) { this.idSolicitud = idSolicitud; }
    public String getCodigo() { return codigo; }
    public void setCodigo(String codigo) { this.codigo = codigo; }
    public int getIdCliente() { return idCliente; }
    public void setIdCliente(int idCliente) { this.idCliente = idCliente; }
    public String getTipoCuenta() { return tipoCuenta; }
    public void setTipoCuenta(String tipoCuenta) { this.tipoCuenta = tipoCuenta; }
    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }
    public String getMotivo() { return motivo; }
    public void setMotivo(String motivo) { this.motivo = motivo; }
    public Integer getIdRevisor() { return idRevisor; }
    public void setIdRevisor(Integer idRevisor) { this.idRevisor = idRevisor; }
    public String getRevisor() { return revisor; }
    public void setRevisor(String revisor) { this.revisor = revisor; }
    public Integer getIdCuenta() { return idCuenta; }
    public void setIdCuenta(Integer idCuenta) { this.idCuenta = idCuenta; }
    public String getNumeroCuenta() { return numeroCuenta; }
    public void setNumeroCuenta(String numeroCuenta) { this.numeroCuenta = numeroCuenta; }
    public LocalDateTime getFechaSolicitud() { return fechaSolicitud; }
    public void setFechaSolicitud(LocalDateTime fechaSolicitud) { this.fechaSolicitud = fechaSolicitud; }
    public LocalDateTime getFechaRevision() { return fechaRevision; }
    public void setFechaRevision(LocalDateTime fechaRevision) { this.fechaRevision = fechaRevision; }
    public LocalDateTime getFechaActivacion() { return fechaActivacion; }
    public void setFechaActivacion(LocalDateTime fechaActivacion) { this.fechaActivacion = fechaActivacion; }
    public Cliente getCliente() { return cliente; }
    public void setCliente(Cliente cliente) { this.cliente = cliente; }
    public String getReniecNombres() { return reniecNombres; }
    public void setReniecNombres(String reniecNombres) { this.reniecNombres = reniecNombres; }
    public Boolean getReniecCoincide() { return reniecCoincide; }
    public void setReniecCoincide(Boolean reniecCoincide) { this.reniecCoincide = reniecCoincide; }
    public LocalDateTime getReniecFecha() { return reniecFecha; }
    public void setReniecFecha(LocalDateTime reniecFecha) { this.reniecFecha = reniecFecha; }
}
