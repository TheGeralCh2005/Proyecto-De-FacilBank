package facilbank.dao;

import facilbank.model.Filtro;
import facilbank.model.Movimiento;
import facilbank.model.SerieMensual;
import facilbank.model.ValorEtiqueta;
import java.math.BigDecimal;
import java.sql.Connection;
import java.util.List;
import java.util.Optional;

public interface MovimientoDAO {
    void insertar(Movimiento movimiento);
    void insertar(Connection conn, Movimiento movimiento);
    Optional<Movimiento> buscarPorId(int idMovimiento);
    List<Movimiento> listarPorCuenta(int idCuenta);
    List<Movimiento> listarRecientesPorCliente(int idCliente, int limite);
    List<Movimiento> buscarPorCliente(int idCliente, Filtro filtro);
    int contarPorCliente(int idCliente, Filtro filtro);
    List<Movimiento> buscarGlobal(Filtro filtro);
    int contarGlobal(Filtro filtro);
    List<Movimiento> listarDelDiaPorUsuario(int idUsuario);
    List<SerieMensual> serieMensualPorCliente(int idCliente, int meses);
    List<SerieMensual> serieMensualGlobal(int meses);
    List<ValorEtiqueta> totalesPorTipo(Integer idCliente, int dias);
    BigDecimal totalDelDia(String tipo, Integer idUsuario);
    int contarDelDia(Integer idUsuario);
    String siguienteComprobante();
}
