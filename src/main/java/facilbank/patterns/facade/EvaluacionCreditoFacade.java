package facilbank.patterns.facade;

import facilbank.dao.CreditoDAO;
import facilbank.dao.CuentaDAO;
import facilbank.dao.MovimientoDAO;
import facilbank.dao.NotificacionDAO;
import facilbank.dao.factory.DAOFactory;
import facilbank.model.Credito;
import facilbank.model.Cuenta;
import facilbank.model.Estados;
import facilbank.model.Movimiento;
import facilbank.model.Notificacion;
import facilbank.patterns.observer.BitacoraObserver;
import facilbank.patterns.observer.CreditoSubject;
import facilbank.patterns.observer.NotificacionClienteObserver;
import facilbank.service.NegocioException;
import facilbank.service.Transacciones;
import facilbank.util.Reloj;
import java.sql.Connection;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import org.springframework.stereotype.Component;

@Component
public class EvaluacionCreditoFacade {
    private static final String CUENTA_ACTIVA = "ACTIVA";

    private final CreditoDAO creditoDAO = DAOFactory.getCreditoDAO();
    private final CuentaDAO cuentaDAO = DAOFactory.getCuentaDAO();
    private final MovimientoDAO movimientoDAO = DAOFactory.getMovimientoDAO();
    private final NotificacionDAO notificacionDAO = DAOFactory.getNotificacionDAO();
    private final CreditoSubject subject = new CreditoSubject();

    public EvaluacionCreditoFacade() {
        subject.agregar(new NotificacionClienteObserver());
        subject.agregar(new BitacoraObserver());
    }

    public Credito iniciarEvaluacion(int idCredito, int idAsesor, String observaciones) {
        return transicionar(idCredito, idAsesor, observaciones, Credito::iniciarEvaluacion);
    }

    public Credito aprobar(int idCredito, int idAsesor, String observaciones, Integer idCuenta) {
        Credito credito = cargar(idCredito);
        String anterior = credito.getEstado();
        try {
            credito.aprobar();
        } catch (IllegalStateException e) {
            throw new NegocioException(e.getMessage());
        }
        Cuenta destino = cuentaDestino(credito, idCuenta);
        credito.setIdAsesor(idAsesor);
        if (observaciones != null && !observaciones.isBlank()) {
            credito.setObservaciones(observaciones.trim());
        }
        credito.setFechaEvaluacion(Reloj.ahora());
        Transacciones.ejecutar(conn -> {
            creditoDAO.actualizarEvaluacion(conn, credito);
            abonar(conn, credito, destino, idAsesor);
        });
        subject.notificar(credito, anterior);
        return credito;
    }

    public Credito desembolsar(int idCredito, int idAsesor, Integer idCuenta) {
        Credito credito = cargar(idCredito);
        if (!credito.isPorDesembolsar()) {
            throw new NegocioException("Este crédito ya fue abonado o todavía no está aprobado");
        }
        Cuenta destino = cuentaDestino(credito, idCuenta);
        Transacciones.ejecutar(conn -> {
            abonar(conn, credito, destino, idAsesor);
            notificacionDAO.insertar(conn, new Notificacion(credito.getIdCliente(), "El dinero de tu crédito de S/ "
                    + String.format(Locale.US, "%,.2f", credito.getMonto()) + " fue abonado en tu cuenta "
                    + credito.getCuentaDesembolso() + ".", "CREDITO"));
        });
        return credito;
    }

    public List<Cuenta> cuentasParaAbono(int idCliente) {
        return cuentaDAO.listarPorCliente(idCliente).stream()
                .filter(c -> CUENTA_ACTIVA.equals(c.getEstado()))
                .toList();
    }

    private Cuenta cuentaDestino(Credito credito, Integer idCuenta) {
        List<Cuenta> activas = cuentasParaAbono(credito.getIdCliente());
        if (activas.isEmpty()) {
            throw new NegocioException("El cliente no tiene una cuenta activa para recibir el dinero del crédito");
        }
        Integer elegida = idCuenta != null ? idCuenta : credito.getIdCuentaDesembolso();
        if (elegida != null) {
            return activas.stream().filter(c -> c.getIdCuenta() == elegida).findFirst()
                    .orElseThrow(() -> new NegocioException("La cuenta elegida no pertenece al cliente o no está activa"));
        }
        return activas.stream().filter(c -> Estados.CUENTA_AHORRO.equals(c.getTipo())).findFirst()
                .orElse(activas.get(0));
    }

    private void abonar(Connection conn, Credito credito, Cuenta destino, int idAsesor) {
        Cuenta cuenta = cuentaDAO.buscarPorNumeroBloqueando(conn, destino.getNumeroCuenta())
                .orElseThrow(() -> new NegocioException("La cuenta de abono no existe"));
        if (!CUENTA_ACTIVA.equals(cuenta.getEstado())) {
            throw new NegocioException("La cuenta " + cuenta.getNumeroCuenta() + " no está activa");
        }
        cuenta.depositar(credito.getMonto());
        cuentaDAO.actualizarSaldo(conn, cuenta.getIdCuenta(), cuenta.getSaldo());
        Movimiento abono = new Movimiento(cuenta.getIdCuenta(), Estados.DEPOSITO, credito.getMonto(),
                "Desembolso del crédito N° " + credito.getIdCredito());
        abono.setSaldoPosterior(cuenta.getSaldo());
        abono.setNumeroComprobante(movimientoDAO.siguienteComprobante());
        abono.setIdUsuarioRegistra(idAsesor);
        movimientoDAO.insertar(conn, abono);
        LocalDateTime ahora = Reloj.ahora();
        creditoDAO.registrarDesembolso(conn, credito.getIdCredito(), cuenta.getIdCuenta(), ahora);
        credito.setIdCuentaDesembolso(cuenta.getIdCuenta());
        credito.setCuentaDesembolso(cuenta.getNumeroCuenta());
        credito.setFechaDesembolso(ahora);
    }

    public Credito rechazar(int idCredito, int idAsesor, String observaciones) {
        if (observaciones == null || observaciones.isBlank()) {
            throw new NegocioException("Indique el motivo del rechazo");
        }
        return transicionar(idCredito, idAsesor, observaciones, Credito::rechazar);
    }

    public Credito registrarObservaciones(int idCredito, int idAsesor, String observaciones) {
        if (observaciones == null || observaciones.isBlank()) {
            throw new NegocioException("Escriba la observación antes de guardar");
        }
        Credito credito = cargar(idCredito);
        if (!"EN_EVALUACION".equals(credito.getEstado())) {
            throw new NegocioException("Solo se registran observaciones en solicitudes en evaluación");
        }
        credito.setObservaciones(observaciones.trim());
        credito.setIdAsesor(idAsesor);
        creditoDAO.actualizarEvaluacion(credito);
        return credito;
    }

    private Credito transicionar(int idCredito, int idAsesor, String observaciones, Consumer<Credito> transicion) {
        Credito credito = cargar(idCredito);
        String anterior = credito.getEstado();
        try {
            transicion.accept(credito);
        } catch (IllegalStateException e) {
            throw new NegocioException(e.getMessage());
        }
        credito.setIdAsesor(idAsesor);
        if (observaciones != null && !observaciones.isBlank()) {
            credito.setObservaciones(observaciones.trim());
        }
        credito.setFechaEvaluacion(Reloj.ahora());
        creditoDAO.actualizarEvaluacion(credito);
        subject.notificar(credito, anterior);
        return credito;
    }

    private Credito cargar(int idCredito) {
        return creditoDAO.buscarPorId(idCredito)
                .orElseThrow(() -> new NegocioException("La solicitud no existe"));
    }
}
