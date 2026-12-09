package facilbank.service;

import facilbank.model.Estados;

import facilbank.dao.ClienteDAO;
import facilbank.dao.CreditoDAO;
import facilbank.dao.CuentaDAO;
import facilbank.dao.MovimientoDAO;
import facilbank.dao.factory.DAOFactory;
import facilbank.model.Cliente;
import facilbank.model.Credito;
import facilbank.model.Cuenta;
import facilbank.model.Cuota;
import facilbank.model.Filtro;
import facilbank.model.Pagina;
import facilbank.model.ValorEtiqueta;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class AsesorService {

    private final CreditoDAO creditoDAO = DAOFactory.getCreditoDAO();
    private final ClienteDAO clienteDAO = DAOFactory.getClienteDAO();
    private final CuentaDAO cuentaDAO = DAOFactory.getCuentaDAO();
    private final MovimientoDAO movimientoDAO = DAOFactory.getMovimientoDAO();

    public List<Credito> listarPendientes() {
        return creditoDAO.listarPendientes();
    }

    public List<Credito> listarResueltas() {
        return creditoDAO.listarResueltas();
    }

    public List<Credito> listarTodos() {
        return creditoDAO.listarTodos();
    }

    public Pagina<Credito> paginar(List<Credito> creditos, Filtro filtro) {
        List<Credito> filtrados = new ArrayList<>();
        for (Credito c : creditos) {
            if (cumpleFiltro(c, filtro)) {
                filtrados.add(c);
            }
        }
        int desde = Math.min(filtro.getOffset(), filtrados.size());
        int hasta = Math.min(desde + filtro.getTamano(), filtrados.size());
        return new Pagina<>(filtrados.subList(desde, hasta), filtro.getPagina(), filtro.getTamano(),
                filtrados.size());
    }

    private boolean cumpleFiltro(Credito c, Filtro filtro) {
        return coincideTexto(c, filtro) && coincideEstado(c, filtro)
                && dentroDeFechas(c, filtro) && dentroDeMontos(c, filtro);
    }

    private boolean coincideTexto(Credito c, Filtro filtro) {
        if (!filtro.tieneTexto()) {
            return true;
        }
        String base = (c.getClienteNombre() + " " + c.getClienteDni() + " " + c.getIdCredito()).toLowerCase();
        return base.contains(filtro.getTexto().trim().toLowerCase());
    }

    private boolean coincideEstado(Credito c, Filtro filtro) {
        return !filtro.tieneTipo() || filtro.getTipo().equals(c.getEstado());
    }

    private boolean dentroDeFechas(Credito c, Filtro filtro) {
        java.time.LocalDate fecha = c.getFechaSolicitud().toLocalDate();
        boolean despues = filtro.getDesde() == null || !fecha.isBefore(filtro.getDesde());
        boolean antes = filtro.getHasta() == null || !fecha.isAfter(filtro.getHasta());
        return despues && antes;
    }

    private boolean dentroDeMontos(Credito c, Filtro filtro) {
        boolean minimo = filtro.getMontoMinimo() == null || c.getMonto().compareTo(filtro.getMontoMinimo()) >= 0;
        boolean maximo = filtro.getMontoMaximo() == null || c.getMonto().compareTo(filtro.getMontoMaximo()) <= 0;
        return minimo && maximo;
    }

    public List<Credito> filtrar(List<Credito> creditos, Filtro filtro) {
        Filtro completo = new Filtro();
        completo.setTexto(filtro.getTexto());
        completo.setTipo(filtro.getTipo());
        completo.setDesde(filtro.getDesde());
        completo.setHasta(filtro.getHasta());
        completo.setMontoMinimo(filtro.getMontoMinimo());
        completo.setMontoMaximo(filtro.getMontoMaximo());
        completo.setTamano(100);
        return paginar(creditos, completo).getContenido();
    }

    public Credito obtenerCredito(int idCredito) {
        return creditoDAO.buscarPorId(idCredito)
                .orElseThrow(() -> new NegocioException("La solicitud no existe"));
    }

    public HistorialCliente historial(int idCliente) {
        Cliente cliente = clienteDAO.buscarPorId(idCliente)
                .orElseThrow(() -> new NegocioException("El cliente no existe"));
        List<Cuenta> cuentas = cuentaDAO.listarPorCliente(idCliente);
        BigDecimal total = cuentas.stream().map(Cuenta::getSaldo).reduce(BigDecimal.ZERO, BigDecimal::add);
        return new HistorialCliente(cliente, cuentas, total,
                movimientoDAO.listarRecientesPorCliente(idCliente, 10),
                creditoDAO.listarPorCliente(idCliente));
    }

    public List<Cuota> cronograma(Credito credito) {
        if (!Estados.APROBADO.equals(credito.getEstado())) {
            throw new NegocioException("Solo los créditos aprobados tienen cronograma de pagos");
        }
        return credito.generarCronograma();
    }

    public int contarPorEstado(String estado) {
        return creditoDAO.contarPorEstado(estado);
    }

    public BigDecimal montoPorEstado(String estado) {
        return creditoDAO.montoPorEstado(estado);
    }

    public List<ValorEtiqueta> distribucionPorEstado() {
        List<ValorEtiqueta> lista = new ArrayList<>();
        for (String estado : List.of(Estados.SOLICITADO, Estados.EN_EVALUACION, Estados.APROBADO, Estados.RECHAZADO)) {
            lista.add(new ValorEtiqueta(etiqueta(estado),
                    BigDecimal.valueOf(creditoDAO.contarPorEstado(estado))));
        }
        return lista;
    }

    public BigDecimal tasaAprobacion() {
        int aprobados = creditoDAO.contarPorEstado(Estados.APROBADO);
        int rechazados = creditoDAO.contarPorEstado(Estados.RECHAZADO);
        int resueltos = aprobados + rechazados;
        if (resueltos == 0) return BigDecimal.ZERO;
        return BigDecimal.valueOf(aprobados * 100L / resueltos);
    }

    private String etiqueta(String estado) {
        switch (estado) {
            case Estados.SOLICITADO: return "Solicitados";
            case Estados.EN_EVALUACION: return "En evaluación";
            case Estados.APROBADO: return "Aprobados";
            case Estados.RECHAZADO: return "Rechazados";
            default: return estado;
        }
    }
}
