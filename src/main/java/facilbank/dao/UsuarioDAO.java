package facilbank.dao;

import facilbank.model.Filtro;
import facilbank.model.Usuario;
import facilbank.model.ValorEtiqueta;
import java.sql.Connection;
import java.util.List;
import java.util.Optional;

public interface UsuarioDAO {
    void insertar(Usuario usuario);
    Optional<Usuario> buscarPorUsername(String username);
    Optional<Usuario> buscarPorId(int idUsuario);
    List<Usuario> listarPorRol(String rol);
    void registrarIntentoFallido(int idUsuario, int maxIntentos);
    void reiniciarIntentos(int idUsuario);
    void registrarAcceso(int idUsuario);
    void actualizarFoto(int idUsuario, String ruta);
    void actualizarDatos(int idUsuario, String nombreCompleto);
    void actualizarPassword(int idUsuario, String passwordHash);
    boolean existeUsername(String username);
    void insertar(Connection conn, Usuario usuario);
    List<Usuario> buscar(Filtro filtro);
    int contar(Filtro filtro);
    void actualizarCuenta(int idUsuario, String nombreCompleto, String rol, boolean activo);
    void cambiarBloqueo(int idUsuario, boolean bloqueado);
    List<ValorEtiqueta> conteoPorRol();
    int contarPorRol(String rol);
}
