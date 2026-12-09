package facilbank.service;

import facilbank.model.Estados;

import facilbank.dao.CuentaDAO;
import facilbank.dao.MovimientoDAO;
import facilbank.dao.NotificacionDAO;
import facilbank.dao.factory.DAOFactory;
import facilbank.model.Cuenta;
import facilbank.model.Movimiento;
import facilbank.model.Notificacion;
import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import org.springframework.stereotype.Service;

@Service
public class OperacionService {

    public static final List<String> SERVICIOS = List.of("Luz", "Agua", "Telefonía", "Internet");

    private final CuentaDAO cuentaDAO = DAOFactory.getCuentaDAO();
    private final MovimientoDAO movimientoDAO = DAOFactory.getMovimientoDAO();
    private final NotificacionDAO notificacionDAO = DAOFactory.getNotificacionDAO();
    private final RegistroActividad registro;

    public OperacionService(RegistroActividad registro) {
        this.registro = registro;
    }

    public void transferir(int idCliente, int idUsuario, String origen, String destino, BigDecimal monto) {
        validarMonto(monto);
        if (origen == null || origen.isBlank() || destino == null || destino.isBlank()) {
            throw new NegocioException("Indique la cuenta de origen y la de destino");
        }
        final String nOrigen = origen.trim();
        final String nDestino = destino.trim();
        if (!nDestino.matches("\\d{3}-\\d{7}")) {
            throw new NegocioException("El número de cuenta destino no tiene un formato válido");
        }
        if (nOrigen.equals(nDestino)) {
            throw new NegocioException("La cuenta destino debe ser distinta a la de origen");
        }

        Transacciones.ejecutar(conn -> {
            String primera = nOrigen.compareTo(nDestino) < 0 ? nOrigen : nDestino;
            String segunda = primera.equals(nOrigen) ? nDestino : nOrigen;
            Optional<Cuenta> c1 = cuentaDAO.buscarPorNumeroBloqueando(conn, primera);
            Optional<Cuenta> c2 = cuentaDAO.buscarPorNumeroBloqueando(conn, segunda);
            Optional<Cuenta> optOrigen = primera.equals(nOrigen) ? c1 : c2;
            Optional<Cuenta> optDestino = primera.equals(nOrigen) ? c2 : c1;

            Cuenta cOrigen = optOrigen.orElseThrow(() -> new NegocioException("La cuenta de origen no existe"));
            Cuenta cDestino = optDestino.orElseThrow(() -> new NegocioException("La cuenta destino no existe"));
            if (cOrigen.getIdCliente() != idCliente) {
                throw new NegocioException("La cuenta de origen no le pertenece");
            }

            cOrigen.retirar(monto);
            cDestino.depositar(monto);

            cuentaDAO.actualizarSaldo(conn, cOrigen.getIdCuenta(), cOrigen.getSaldo());
            cuentaDAO.actualizarSaldo(conn, cDestino.getIdCuenta(), cDestino.getSaldo());

            Movimiento salida = new Movimiento(cOrigen.getIdCuenta(), Estados.TRANSFERENCIA, monto,
                    "Transferencia enviada a " + nDestino);
            salida.setSaldoPosterior(cOrigen.getSaldo());
            salida.setIdUsuarioRegistra(idUsuario);
            movimientoDAO.insertar(conn, salida);

            Movimiento entrada = new Movimiento(cDestino.getIdCuenta(), Estados.TRANSFERENCIA, monto,
                    "Transferencia recibida de " + nOrigen);
            entrada.setSaldoPosterior(cDestino.getSaldo());
            entrada.setIdUsuarioRegistra(idUsuario);
            movimientoDAO.insertar(conn, entrada);

            notificacionDAO.insertar(conn, new Notificacion(cDestino.getIdCliente(),
                    "Recibiste una transferencia de S/ " + formato(monto) + " en la cuenta " + nDestino + ".",
                    "MOVIMIENTO"));
            registro.registrar(conn, idUsuario, Estados.TRANSFERENCIA,
                    "S/ " + formato(monto) + " de " + nOrigen + " a " + nDestino, RegistroActividad.INFO);
        });
    }

    private void validarMonto(BigDecimal monto) {
        if (monto == null || monto.signum() <= 0) {
            throw new NegocioException("El monto debe ser mayor a cero");
        }
        if (monto.stripTrailingZeros().scale() > 2) {
            throw new NegocioException("El monto admite como máximo 2 decimales");
        }
        if (monto.compareTo(new BigDecimal("50000")) > 0) {
            throw new NegocioException("El monto máximo por operación en línea es de S/ 50,000.00");
        }
    }

    private String formato(BigDecimal monto) {
        return String.format(Locale.US, "%,.2f", monto);
    }
}
