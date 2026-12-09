package facilbank.service;

import facilbank.dao.ClienteDAO;
import facilbank.dao.CuentaDAO;
import facilbank.dao.MovimientoDAO;
import facilbank.dao.NotificacionDAO;
import facilbank.dao.ReciboDAO;
import facilbank.dao.factory.DAOFactory;
import facilbank.model.Cliente;
import facilbank.model.Cuenta;
import facilbank.model.Estados;
import facilbank.model.Movimiento;
import facilbank.model.Notificacion;
import facilbank.model.Recibo;
import facilbank.util.Reloj;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.stereotype.Service;

@Service
public class ReciboService {

    public static final Map<String, String> EMPRESAS = Map.of(
            "Luz", "EnerSur Distribución",
            "Agua", "AquaVida Servicios",
            "Telefonía", "Movilnet",
            "Internet", "FibraNet Hogar");
    private static final BigDecimal[] PLANES_TELEFONIA = {
            new BigDecimal("39.90"), new BigDecimal("49.90"), new BigDecimal("69.90"), new BigDecimal("89.90")};
    private static final BigDecimal[] PLANES_INTERNET = {
            new BigDecimal("69.00"), new BigDecimal("89.00"), new BigDecimal("119.00"), new BigDecimal("149.00")};
    private static final int[] VELOCIDADES = {100, 200, 400, 600};

    private final ReciboDAO reciboDAO = DAOFactory.getReciboDAO();
    private final ClienteDAO clienteDAO = DAOFactory.getClienteDAO();
    private final CuentaDAO cuentaDAO = DAOFactory.getCuentaDAO();
    private final MovimientoDAO movimientoDAO = DAOFactory.getMovimientoDAO();
    private final NotificacionDAO notificacionDAO = DAOFactory.getNotificacionDAO();
    private final RegistroActividad registro;

    public ReciboService(RegistroActividad registro) {
        this.registro = registro;
    }

    public List<Recibo> consultar(String servicio, String codigo, int idCliente) {
        String c = validar(servicio, codigo);
        YearMonth ultimo = YearMonth.from(Reloj.hoy()).minusMonths(1);
        String titular = clienteDAO.buscarPorId(idCliente).map(Cliente::getNombreCompleto).orElse("TITULAR")
                .toUpperCase(Locale.forLanguageTag("es-PE"));
        if (reciboDAO.listar(servicio, c).isEmpty()) {
            reciboDAO.insertar(emitir(servicio, c, titular, ultimo.minusMonths(1)));
        }
        if (!reciboDAO.existe(servicio, c, ultimo.toString())) {
            reciboDAO.insertar(emitir(servicio, c, titular, ultimo));
        }
        return reciboDAO.listar(servicio, c);
    }

    public List<Recibo> frecuentes(int idCliente) {
        return reciboDAO.frecuentes(idCliente, 4);
    }

    public BigDecimal pagar(int idCliente, int idUsuario, String servicio, String codigo, List<Integer> ids,
                            String origen) {
        String c = validar(servicio, codigo);
        if (ids == null || ids.isEmpty()) {
            throw new NegocioException("Selecciona al menos un recibo para pagar");
        }
        if (origen == null || origen.isBlank()) {
            throw new NegocioException("Selecciona la cuenta de cargo");
        }
        BigDecimal[] total = {BigDecimal.ZERO};
        Transacciones.ejecutar(conn -> {
            List<Recibo> pendientes = reciboDAO.pendientesBloqueando(conn, servicio, c);
            List<Recibo> elegidos = pendientes.stream().filter(r -> ids.contains(r.getIdRecibo())).toList();
            if (elegidos.size() != ids.size()) {
                throw new NegocioException("Alguno de los recibos ya fue pagado o no pertenece a este suministro");
            }
            if (!pendientes.subList(0, elegidos.size()).equals(elegidos)) {
                throw new NegocioException("Primero debes pagar el recibo más antiguo ("
                        + pendientes.get(0).getPeriodoLegible() + ")");
            }
            Cuenta cuenta = cuentaDAO.buscarPorNumeroBloqueando(conn, origen.trim())
                    .orElseThrow(() -> new NegocioException("La cuenta de cargo no existe"));
            if (cuenta.getIdCliente() != idCliente) {
                throw new NegocioException("La cuenta de cargo no le pertenece");
            }
            if (!"ACTIVA".equals(cuenta.getEstado())) {
                throw new NegocioException("La cuenta " + cuenta.getNumeroCuenta() + " no está activa");
            }
            LocalDateTime ahora = Reloj.ahora();
            for (Recibo r : elegidos) {
                cuenta.retirar(r.getMonto());
                Movimiento pago = new Movimiento(cuenta.getIdCuenta(), Estados.PAGO_SERVICIO, r.getMonto(),
                        "Pago de " + servicio + " " + r.getEmpresa() + " · suministro " + c + " · " + r.getPeriodoLegible());
                pago.setSaldoPosterior(cuenta.getSaldo());
                pago.setNumeroComprobante(movimientoDAO.siguienteComprobante());
                pago.setIdUsuarioRegistra(idUsuario);
                movimientoDAO.insertar(conn, pago);
                reciboDAO.marcarPagado(conn, r.getIdRecibo(), pago.getIdMovimiento(), ahora);
                total[0] = total[0].add(r.getMonto());
            }
            cuentaDAO.actualizarSaldo(conn, cuenta.getIdCuenta(), cuenta.getSaldo());
            String detalle = elegidos.size() + (elegidos.size() == 1 ? " recibo" : " recibos") + " de " + servicio
                    + " (" + EMPRESAS.get(servicio) + ", suministro " + c + ") por S/ " + formato(total[0]);
            notificacionDAO.insertar(conn, new Notificacion(idCliente, "Pagaste " + detalle + ".", "MOVIMIENTO"));
            registro.registrar(conn, idUsuario, Estados.PAGO_SERVICIO, detalle + " desde " + cuenta.getNumeroCuenta(),
                    RegistroActividad.INFO);
        });
        return total[0];
    }

    private String validar(String servicio, String codigo) {
        if (servicio == null || !EMPRESAS.containsKey(servicio)) {
            throw new NegocioException("Selecciona un servicio válido");
        }
        String c = codigo == null ? "" : codigo.trim();
        if (!c.matches("\\d{6,12}")) {
            throw new NegocioException("El código de suministro debe tener entre 6 y 12 dígitos");
        }
        return c;
    }

    private Recibo emitir(String servicio, String codigo, String titular, YearMonth periodo) {
        int semilla = mezclar((servicio + codigo + periodo).hashCode());
        int base = mezclar((servicio + codigo).hashCode());
        int plan = base % 4;
        double factor = 0.85 + (semilla % 3001) / 10000.0;
        Recibo r = new Recibo();
        r.setServicio(servicio);
        r.setEmpresa(EMPRESAS.get(servicio));
        r.setCodigoSuministro(codigo);
        r.setTitular(titular);
        r.setPeriodo(periodo.toString());
        switch (servicio) {
            case "Luz": {
                BigDecimal monto = BigDecimal.valueOf(Math.round((5500 + base % 14000) * factor), 2);
                r.setMonto(monto);
                r.setConsumo(monto.divide(new BigDecimal("0.82"), 0, RoundingMode.HALF_UP) + " kWh");
                break;
            }
            case "Agua": {
                BigDecimal monto = BigDecimal.valueOf(Math.round((2600 + base % 7400) * factor), 2);
                r.setMonto(monto);
                r.setConsumo(monto.divide(new BigDecimal("3.35"), 0, RoundingMode.HALF_UP) + " m³");
                break;
            }
            case "Telefonía":
                r.setMonto(PLANES_TELEFONIA[plan]);
                r.setConsumo("Plan postpago " + (plan + 1) * 10 + " GB");
                break;
            default:
                r.setMonto(PLANES_INTERNET[plan]);
                r.setConsumo("Fibra " + VELOCIDADES[plan] + " Mbps");
                break;
        }
        LocalDate emision = periodo.plusMonths(1).atDay(3);
        r.setFechaEmision(emision);
        r.setFechaVencimiento(periodo.plusMonths(1).atDay(18));
        return r;
    }

    private static int mezclar(int h) {
        h ^= h >>> 16;
        h *= 0x85ebca6b;
        h ^= h >>> 13;
        h *= 0xc2b2ae35;
        h ^= h >>> 16;
        return h & 0x7fffffff;
    }

    private static String formato(BigDecimal monto) {
        return String.format(Locale.US, "%,.2f", monto);
    }
}
