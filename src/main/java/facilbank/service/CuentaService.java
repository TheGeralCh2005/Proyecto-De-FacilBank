package facilbank.service;

import facilbank.dao.CuentaDAO;
import facilbank.dao.MovimientoDAO;
import facilbank.dao.factory.DAOFactory;
import facilbank.model.Cuenta;
import facilbank.model.Filtro;
import facilbank.model.Movimiento;
import facilbank.model.Pagina;
import facilbank.model.SerieMensual;
import facilbank.model.ValorEtiqueta;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class CuentaService {

    private final CuentaDAO cuentaDAO = DAOFactory.getCuentaDAO();
    private final MovimientoDAO movimientoDAO = DAOFactory.getMovimientoDAO();

    public List<Cuenta> listarCuentas(int idCliente) {
        return cuentaDAO.listarPorCliente(idCliente);
    }

    public BigDecimal sumarSaldos(List<Cuenta> cuentas) {
        return cuentas.stream().map(Cuenta::getSaldo).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public Cuenta obtenerCuentaPropia(int idCliente, String numeroCuenta) {
        Cuenta c = cuentaDAO.buscarPorNumero(numeroCuenta)
                .orElseThrow(() -> new NegocioException("La cuenta no existe"));
        if (c.getIdCliente() != idCliente) {
            throw new NegocioException("La cuenta no le pertenece");
        }
        return c;
    }

    public List<Movimiento> listarMovimientos(int idCliente, String numeroCuenta) {
        Cuenta c = obtenerCuentaPropia(idCliente, numeroCuenta);
        return movimientoDAO.listarPorCuenta(c.getIdCuenta());
    }

    public Pagina<Movimiento> buscarMovimientos(int idCliente, Filtro filtro) {
        if (filtro.tieneCuenta()) {
            obtenerCuentaPropia(idCliente, filtro.getCuenta());
        }
        List<Movimiento> contenido = movimientoDAO.buscarPorCliente(idCliente, filtro);
        int total = movimientoDAO.contarPorCliente(idCliente, filtro);
        return new Pagina<>(contenido, filtro.getPagina(), filtro.getTamano(), total);
    }

    public List<Movimiento> listarMovimientosParaReporte(int idCliente, Filtro filtro) {
        Filtro completo = copiar(filtro);
        completo.setPagina(1);
        completo.setTamano(100);
        return movimientoDAO.buscarPorCliente(idCliente, completo);
    }

    public List<SerieMensual> serieMensual(int idCliente) {
        return movimientoDAO.serieMensualPorCliente(idCliente, 6);
    }

    public List<ValorEtiqueta> distribucionPorTipo(int idCliente) {
        return movimientoDAO.totalesPorTipo(idCliente, 90);
    }

    public List<Movimiento> ultimosMovimientos(int idCliente, int limite) {
        return movimientoDAO.listarRecientesPorCliente(idCliente, limite);
    }

    private Filtro copiar(Filtro filtro) {
        Filtro copia = new Filtro();
        copia.setTexto(filtro.getTexto());
        copia.setTipo(filtro.getTipo());
        copia.setCuenta(filtro.getCuenta());
        copia.setDesde(filtro.getDesde());
        copia.setHasta(filtro.getHasta());
        copia.setMontoMinimo(filtro.getMontoMinimo());
        copia.setMontoMaximo(filtro.getMontoMaximo());
        return copia;
    }
}
