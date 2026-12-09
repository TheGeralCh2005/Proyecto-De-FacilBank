package facilbank.dao;

import facilbank.model.Cliente;
import facilbank.model.Filtro;
import facilbank.model.ValorEtiqueta;
import java.sql.Connection;
import java.util.List;
import java.util.Optional;

public interface ClienteDAO {
    void insertar(Cliente cliente);
    Optional<Cliente> buscarPorUsuario(int idUsuario);
    Optional<Cliente> buscarPorId(int idCliente);
    Optional<Cliente> buscarPorDni(String dni);
    List<Cliente> buscar(Filtro filtro);
    int contar(Filtro filtro);
    int contarTodos();
    void insertar(Connection conn, Cliente cliente);
    boolean existeEmail(String email, int idClienteExcluido);
    void actualizarContacto(int idCliente, String email, String telefono, String direccion);
    List<ValorEtiqueta> nuevosPorMes(int meses);
}
