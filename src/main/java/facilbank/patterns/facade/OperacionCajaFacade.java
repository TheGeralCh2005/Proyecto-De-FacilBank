package facilbank.patterns.facade;

import facilbank.dao.CuentaDAO;
import facilbank.dao.MovimientoDAO;
import facilbank.dao.NotificacionDAO;
import facilbank.dao.factory.DAOFactory;
import facilbank.model.Cuenta;
import facilbank.model.Movimiento;
import facilbank.model.Notificacion;
import facilbank.service.NegocioException;
import facilbank.service.RegistroActividad;
import facilbank.service.Transacciones;
import java.math.BigDecimal;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicReference;
import org.springframework.stereotype.Component;

@Component
public class OperacionCajaFacade {

    private static final BigDecimal LIMITE_VENTANILLA = new BigDecimal("30000");

    private final CuentaDAO cuentaDAO = DAOFactory.getCuentaDAO();
    private final MovimientoDAO movimientoDAO = DAOFactory.getMovimientoDAO();
    private final NotificacionDAO notificacionDAO = DAOFactory.getNotificacionDAO();
    private final RegistroActividad registro;

    public OperacionCajaFacade(RegistroActividad registro) {
        this.registro = registro;
    }

    public Movimiento depositar(int idCajero, String numeroCuenta, BigDecimal monto, String concepto) {
        return registrar(idCajero, numeroCuenta, monto, concepto, true);
    }

    public Movimiento retirar(int idCajero, String numeroCuenta, BigDecimal monto, String concepto) {
        return registrar(idCajero, numeroCuenta, monto, concepto, false);
    }

    private Movimiento registrar(int idCajero, String numeroCuenta, BigDecimal monto,
                                 String concepto, boolean esDeposito) {
        validar(numeroCuenta, monto);
        final String cuenta = numeroCuenta.trim();
        final String detalle = detalleDe(concepto, esDeposito);
        AtomicReference<Movimiento> resultado = new AtomicReference<>();

        Transacciones.ejecutar(conn -> {
            Cuenta c = cuentaDAO.buscarPorNumeroBloqueando(conn, cuenta)
                    .orElseThrow(() -> new NegocioException("La cuenta " + cuenta + " no existe"));
            if (esDeposito) {
                c.depositar(monto);
            } else {
                c.retirar(monto);
            }
            cuentaDAO.actualizarSaldo(conn, c.getIdCuenta(), c.getSaldo());

            Movimiento m = new Movimiento(c.getIdCuenta(), esDeposito ? "DEPOSITO" : "RETIRO", monto, detalle);
            m.setSaldoPosterior(c.getSaldo());
            m.setNumeroComprobante(movimientoDAO.siguienteComprobante());
            m.setIdUsuarioRegistra(idCajero);
            movimientoDAO.insertar(conn, m);
            m.setNumeroCuenta(cuenta);
            resultado.set(m);

            notificacionDAO.insertar(conn, new Notificacion(c.getIdCliente(),
                    (esDeposito ? "Depósito" : "Retiro") + " de S/ " + formato(monto)
                            + " en la cuenta " + cuenta + ". Comprobante " + m.getNumeroComprobante() + ".",
                    "MOVIMIENTO"));
            registro.registrar(conn, idCajero, esDeposito ? "DEPOSITO_CAJA" : "RETIRO_CAJA",
                    "S/ " + formato(monto) + " en " + cuenta + " (" + m.getNumeroComprobante() + ")",
                    monto.compareTo(new BigDecimal("10000")) >= 0
                            ? RegistroActividad.AVISO : RegistroActividad.INFO);
        });
        return resultado.get();
    }

    private String detalleDe(String concepto, boolean esDeposito) {
        if (concepto != null && !concepto.isBlank()) {
            return concepto.trim();
        }
        return esDeposito ? "Depósito en ventanilla" : "Retiro en ventanilla";
    }

    private void validar(String numeroCuenta, BigDecimal monto) {
        if (numeroCuenta == null || numeroCuenta.isBlank()) {
            throw new NegocioException("Indique el número de cuenta");
        }
        if (monto == null || monto.signum() <= 0) {
            throw new NegocioException("El monto debe ser mayor a cero");
        }
        if (monto.stripTrailingZeros().scale() > 2) {
            throw new NegocioException("El monto admite como máximo 2 decimales");
        }
        if (monto.compareTo(LIMITE_VENTANILLA) > 0) {
            throw new NegocioException("El monto máximo por operación en ventanilla es de S/ 30,000.00");
        }
    }

    private String formato(BigDecimal monto) {
        return String.format(Locale.US, "%,.2f", monto);
    }
}
