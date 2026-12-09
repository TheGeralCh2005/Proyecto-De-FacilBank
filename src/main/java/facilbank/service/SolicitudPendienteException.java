package facilbank.service;

public class SolicitudPendienteException extends NegocioException {

    private final String codigo;

    public SolicitudPendienteException(String codigo) {
        super("Tu cuenta aún no está activa. Revisa el estado de tu solicitud.");
        this.codigo = codigo;
    }

    public String getCodigo() { return codigo; }
}
