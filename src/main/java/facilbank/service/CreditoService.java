package facilbank.service;

import facilbank.dao.CreditoDAO;
import facilbank.dao.CuentaDAO;
import facilbank.dao.factory.DAOFactory;
import facilbank.model.Credito;
import facilbank.model.Cuenta;
import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Service;

@Service
public class CreditoService {

    public static final BigDecimal TASA_REFERENCIAL = new BigDecimal("18.00");
    public static final BigDecimal MONTO_MIN = new BigDecimal("500");
    public static final BigDecimal MONTO_MAX = new BigDecimal("100000");
    public static final List<Integer> PLAZOS = List.of(6, 12, 24, 36, 48, 60);

    private final CreditoDAO creditoDAO = DAOFactory.getCreditoDAO();
    private final CuentaDAO cuentaDAO = DAOFactory.getCuentaDAO();
    private final RegistroActividad registro;

    public CreditoService(RegistroActividad registro) {
        this.registro = registro;
    }

    public List<Cuenta> cuentasParaAbono(int idCliente) {
        return cuentaDAO.listarPorCliente(idCliente).stream()
                .filter(c -> "ACTIVA".equals(c.getEstado()))
                .toList();
    }

    public Credito solicitar(int idCliente, int idUsuario, BigDecimal monto, int plazoMeses, Integer idCuenta) {
        if (monto == null || monto.compareTo(MONTO_MIN) < 0 || monto.compareTo(MONTO_MAX) > 0) {
            throw new NegocioException("El monto debe estar entre S/ " + MONTO_MIN + " y S/ " + MONTO_MAX);
        }
        if (monto.stripTrailingZeros().scale() > 2) {
            throw new NegocioException("El monto admite como máximo 2 decimales");
        }
        if (!PLAZOS.contains(plazoMeses)) {
            throw new NegocioException("Seleccione un plazo válido");
        }
        for (Credito existente : creditoDAO.listarPorCliente(idCliente)) {
            String estado = existente.getEstado();
            if ("SOLICITADO".equals(estado) || "EN_EVALUACION".equals(estado)) {
                throw new NegocioException("Ya tiene una solicitud de crédito en trámite");
            }
        }
        List<Cuenta> activas = cuentasParaAbono(idCliente);
        if (activas.isEmpty()) {
            throw new NegocioException("Necesitas una cuenta activa para recibir el dinero del crédito");
        }
        if (idCuenta == null || activas.stream().noneMatch(cu -> cu.getIdCuenta() == idCuenta)) {
            throw new NegocioException("Elige la cuenta donde recibirás el dinero");
        }
        Credito c = new Credito();
        c.setIdCliente(idCliente);
        c.setIdCuentaDesembolso(idCuenta);
        c.setMonto(monto);
        c.setPlazoMeses(plazoMeses);
        c.setTasaAnual(TASA_REFERENCIAL);
        creditoDAO.insertar(c);
        registro.registrar(idUsuario, "SOLICITUD_CREDITO",
                "Solicitud #" + c.getIdCredito() + " por S/ " + String.format(Locale.US, "%,.2f", monto)
                        + " a " + plazoMeses + " meses");
        return c;
    }

    public List<Credito> listar(int idCliente) {
        return creditoDAO.listarPorCliente(idCliente);
    }

    public Credito obtenerDelCliente(int idCliente, int idCredito) {
        Credito credito = creditoDAO.buscarPorId(idCredito)
                .orElseThrow(() -> new NegocioException("La solicitud no existe"));
        if (credito.getIdCliente() != idCliente) {
            throw new NegocioException("La solicitud no le pertenece");
        }
        return credito;
    }

    public BigDecimal simularCuota(BigDecimal monto, int plazoMeses) {
        Credito simulado = new Credito();
        simulado.setMonto(monto);
        simulado.setPlazoMeses(plazoMeses);
        simulado.setTasaAnual(TASA_REFERENCIAL);
        return simulado.cuotaMensual();
    }
}
