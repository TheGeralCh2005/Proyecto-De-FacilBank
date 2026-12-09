package facilbank.dao;

import facilbank.model.Notificacion;
import java.sql.Connection;
import java.util.List;

public interface NotificacionDAO {
    void insertar(Notificacion notificacion);
    void insertar(Connection conn, Notificacion notificacion);
    List<Notificacion> listarNoLeidas(int idCliente);
    List<Notificacion> listarTodas(int idCliente, int limite);
    int contarNoLeidas(int idCliente);
    void marcarLeidas(int idCliente);
}
