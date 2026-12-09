package facilbank.service;

import facilbank.dao.BitacoraDAO;
import facilbank.dao.ClienteDAO;
import facilbank.dao.CreditoDAO;
import facilbank.dao.CuentaDAO;
import facilbank.dao.MovimientoDAO;
import facilbank.dao.factory.DAOFactory;
import facilbank.model.Alerta;
import facilbank.model.Bitacora;
import facilbank.model.Filtro;
import facilbank.model.Movimiento;
import facilbank.model.Pagina;
import facilbank.model.SerieMensual;
import facilbank.model.ValorEtiqueta;
import facilbank.patterns.strategy.ReglaHorarioInusual;
import facilbank.patterns.strategy.ReglaMontoElevado;
import facilbank.patterns.strategy.ReglaOperacionesFrecuentes;
import facilbank.patterns.strategy.ReglaRiesgo;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class AuditoriaService {

    private final BitacoraDAO bitacoraDAO = DAOFactory.getBitacoraDAO();
    private final MovimientoDAO movimientoDAO = DAOFactory.getMovimientoDAO();
    private final CuentaDAO cuentaDAO = DAOFactory.getCuentaDAO();
    private final ClienteDAO clienteDAO = DAOFactory.getClienteDAO();
    private final CreditoDAO creditoDAO = DAOFactory.getCreditoDAO();

    private final List<ReglaRiesgo> reglas = List.of(
            new ReglaMontoElevado(new BigDecimal("10000")),
            new ReglaOperacionesFrecuentes(4),
            new ReglaHorarioInusual(22, 6));

    public Pagina<Bitacora> buscarBitacora(Filtro filtro) {
        return new Pagina<>(bitacoraDAO.buscar(filtro), filtro.getPagina(), filtro.getTamano(),
                bitacoraDAO.contar(filtro));
    }

    public List<Bitacora> bitacoraParaReporte(Filtro filtro) {
        Filtro completo = copiar(filtro);
        completo.setTamano(100);
        return bitacoraDAO.buscar(completo);
    }

    public Pagina<Movimiento> buscarTransacciones(Filtro filtro) {
        return new Pagina<>(movimientoDAO.buscarGlobal(filtro), filtro.getPagina(), filtro.getTamano(),
                movimientoDAO.contarGlobal(filtro));
    }

    public List<Movimiento> transaccionesParaReporte(Filtro filtro) {
        Filtro completo = copiar(filtro);
        completo.setTamano(100);
        return movimientoDAO.buscarGlobal(completo);
    }

    public List<Alerta> evaluarRiesgos(Filtro filtro) {
        List<Movimiento> movimientos = transaccionesParaReporte(filtro);
        List<Alerta> alertas = new ArrayList<>();
        for (ReglaRiesgo regla : reglas) {
            alertas.addAll(regla.evaluar(movimientos));
        }
        alertas.sort(Comparator.comparingInt(this::prioridad));
        return alertas;
    }

    private int prioridad(Alerta alerta) {
        return "ALERTA".equals(alerta.getNivel()) ? 0 : 1;
    }

    public List<String> nombresDeReglas() {
        List<String> nombres = new ArrayList<>();
        for (ReglaRiesgo regla : reglas) {
            nombres.add(regla.nombre());
        }
        return nombres;
    }

    public List<Bitacora> actividadReciente(int limite) {
        return bitacoraDAO.listarRecientes(limite);
    }

    public List<ValorEtiqueta> conteoPorNivel() {
        return bitacoraDAO.conteoPorNivel(30);
    }

    public List<SerieMensual> movimientosPorMes() {
        return movimientoDAO.serieMensualGlobal(6);
    }

    public List<ValorEtiqueta> totalesPorTipo() {
        return movimientoDAO.totalesPorTipo(null, 90);
    }

    public int registrosDelDia() {
        return bitacoraDAO.contarDelDia();
    }

    public int operacionesDelDia() {
        return movimientoDAO.contarDelDia(null);
    }

    public int cuentasActivas() {
        return cuentaDAO.contarActivas();
    }

    public int totalClientes() {
        return clienteDAO.contarTodos();
    }

    public BigDecimal saldoTotalBanco() {
        return cuentaDAO.saldoTotalBanco();
    }

    public int creditosPorEstado(String estado) {
        return creditoDAO.contarPorEstado(estado);
    }

    private Filtro copiar(Filtro filtro) {
        Filtro copia = new Filtro();
        copia.setTexto(filtro.getTexto());
        copia.setTipo(filtro.getTipo());
        copia.setNivel(filtro.getNivel());
        copia.setCuenta(filtro.getCuenta());
        copia.setIdCliente(filtro.getIdCliente());
        copia.setDesde(filtro.getDesde());
        copia.setHasta(filtro.getHasta());
        copia.setMontoMinimo(filtro.getMontoMinimo());
        copia.setMontoMaximo(filtro.getMontoMaximo());
        copia.setPagina(1);
        return copia;
    }
}
