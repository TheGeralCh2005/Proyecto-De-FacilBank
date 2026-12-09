package facilbank.dao;

import facilbank.model.Cuenta;
import facilbank.model.Filtro;
import facilbank.model.ValorEtiqueta;
import java.math.BigDecimal;
import java.sql.Connection;
import java.util.List;
import java.util.Optional;

public interface CuentaDAO {
    void insertar(Cuenta cuenta);
    void insertar(Connection conn, Cuenta cuenta);
    List<Cuenta> listarPorCliente(int idCliente);
    Optional<Cuenta> buscarPorNumero(String numeroCuenta);
    Optional<Cuenta> buscarPorNumeroBloqueando(Connection conn, String numeroCuenta);
    void actualizarSaldo(Connection conn, int idCuenta, BigDecimal nuevoSaldo);
    void actualizarEstado(int idCuenta, String estado);
    String siguienteNumeroCuenta();
    int contarActivas();
    BigDecimal saldoTotalBanco();
    List<Cuenta> buscarGlobal(Filtro filtro);
    int contarGlobal(Filtro filtro);
    List<ValorEtiqueta> conteoPorTipo();
    String siguienteNumeroCuenta(Connection conn);
}
