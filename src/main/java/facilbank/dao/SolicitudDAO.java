package facilbank.dao;

import facilbank.model.Filtro;
import facilbank.model.Solicitud;
import facilbank.model.ValorEtiqueta;
import java.sql.Connection;
import java.util.List;
import java.util.Optional;

public interface SolicitudDAO {
    void insertar(Connection conn, Solicitud solicitud);
    Optional<Solicitud> buscarPorId(int idSolicitud);
    Optional<Solicitud> buscarPorIdBloqueando(Connection conn, int idSolicitud);
    Optional<Solicitud> buscarPorCodigo(String codigo);
    Optional<Solicitud> buscarUltimaDeCliente(int idCliente);
    List<Solicitud> buscar(Filtro filtro);
    int contar(Filtro filtro);
    int contarPorEstado(String estado);
    List<ValorEtiqueta> conteoPorEstado();
    void registrarRevision(Connection conn, int idSolicitud, String estado, String motivo, int idRevisor);
    void registrarVerificacion(int idSolicitud, String nombresReniec, boolean coincide, int idUsuario);
    void registrarActivacion(Connection conn, int idSolicitud, int idCuenta, int idRevisor);
}
