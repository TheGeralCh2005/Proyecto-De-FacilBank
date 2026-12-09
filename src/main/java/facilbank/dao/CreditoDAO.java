package facilbank.dao;

import facilbank.model.Credito;
import java.math.BigDecimal;
import java.sql.Connection;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface CreditoDAO {
    void insertar(Credito credito);
    Optional<Credito> buscarPorId(int idCredito);
    List<Credito> listarPorCliente(int idCliente);
    List<Credito> listarPendientes();
    List<Credito> listarResueltas();
    List<Credito> listarTodos();
    void actualizarEvaluacion(Credito credito);
    void actualizarEvaluacion(Connection conn, Credito credito);
    void registrarDesembolso(Connection conn, int idCredito, int idCuenta, LocalDateTime fecha);
    int contarPorEstado(String estado);
    BigDecimal montoPorEstado(String estado);
}
